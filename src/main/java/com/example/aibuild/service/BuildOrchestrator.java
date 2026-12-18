package com.example.aibuild.service;

import com.example.aibuild.AIBuildPlugin;
import com.example.aibuild.BlockPlacer;
import com.example.aibuild.BuildHistory;
import com.example.aibuild.BuildValidator;
import com.example.aibuild.OpenAIClient;
import com.example.aibuild.exception.BuildValidationException;
import com.example.aibuild.exception.OpenAIException;
import com.example.aibuild.exception.PlanParseException;
import com.example.aibuild.model.BuildPlan;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class BuildOrchestrator {
    private final AIBuildPlugin plugin;
    private final OpenAIClient client;
    private final BuildHistory history;
    private final ConfigService config;
    private final PlanParser planParser;
    private final Logger logger;

    public BuildOrchestrator(
            AIBuildPlugin plugin,
            OpenAIClient client,
            BuildHistory history,
            ConfigService config,
            PlanParser planParser,
            Logger logger
    ) {
        this.plugin = plugin;
        this.client = client;
        this.history = history;
        this.config = config;
        this.planParser = planParser;
        this.logger = logger;
    }

    public void startBuild(Player player, String userPrompt, Location origin, BlockFace facing) {
        int maxBlocks = config.getMaxBlocks();
        double structureRatio = config.getStructureRatio();
        int structureBudget = Math.max(1, (int) Math.round(maxBlocks * structureRatio));
        int detailBudget = Math.max(0, maxBlocks - structureBudget);
        boolean expectDetail = structureRatio < 0.999 && detailBudget >= 50;
        Set<Material> allowed = config.getAllowedMaterials();

        if (allowed.isEmpty()) {
            sendErrorSync(player, "No valid allowed materials configured");
            return;
        }

        String styleRubric = inferStyleRubric(userPrompt);
        player.sendMessage(ChatColor.GRAY + "⚒ Generating structure phase...");

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> runBuildFlow(
                player,
                userPrompt,
                origin,
                facing,
                allowed,
                styleRubric,
                structureBudget,
                detailBudget,
                expectDetail
        ));
    }

    private void runBuildFlow(
            Player player,
            String userPrompt,
            Location origin,
            BlockFace facing,
            Set<Material> allowed,
            String styleRubric,
            int structureBudget,
            int detailBudget,
            boolean expectDetail
    ) {
        String[] matArray = allowed.stream().map(Enum::name).sorted().toArray(String[]::new);
        CompletableFuture<BlockPlacer.BuildSession> sessionFuture = new CompletableFuture<>();

        try {
            String structureJson = client.generateBuildPlanJsonStreaming(
                    userPrompt,
                    structureBudget,
                    allowed,
                    OpenAIClient.GenerationPhase.STRUCTURE,
                    styleRubric,
                    null,
                    config.getModelStructure(),
                    config.getStructureTimeoutMs(),
                    msg -> sendSync(player, ChatColor.AQUA + msg)
            );

            BuildPlan structurePlan = parseAndValidate(structureJson, matArray, allowed, "structure");
            if (structurePlan == null) {
                sendErrorSync(player, "AI returned invalid structure plan");
                return;
            }

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                BlockPlacer.BuildSession session = BlockPlacer.placeAdaptive(
                        plugin,
                        origin,
                        facing,
                        structurePlan,
                        allowed,
                        config.getPlacePerTickBase(),
                        config.getPlacePerTickMin(),
                        config.getPlacePerTickMax(),
                        config.getTargetTps(),
                        config.getProgressIntervalMs(),
                        config.isReplaceOnlyAir(),
                        config.isAllowSelfOverwriteInDetail(),
                        expectDetail,
                        player,
                        history
                );
                sessionFuture.complete(session);
            });

            BlockPlacer.BuildSession session = sessionFuture.get(5, TimeUnit.SECONDS);
            if (!expectDetail) return;

            sendSync(player, ChatColor.GRAY + "⚒ Structure queued. Generating detail phase...");
            runDetailPhase(player, userPrompt, allowed, styleRubric, detailBudget, matArray, structurePlan, session);
        } catch (OpenAIException e) {
            logger.severe("OpenAI API error: " + e.getMessage());
            sendErrorSync(player, userMessageFromOpenAiError(e));
        } catch (Exception e) {
            logger.severe("Unexpected build error: " + e.getMessage());
            e.printStackTrace();
            sendErrorSync(player, "Build generation failed");
        }
    }

    private void runDetailPhase(
            Player player,
            String userPrompt,
            Set<Material> allowed,
            String styleRubric,
            int detailBudget,
            String[] matArray,
            BuildPlan structurePlan,
            BlockPlacer.BuildSession session
    ) {
        String envelopeHint = structurePlan.size.x + "x" + structurePlan.size.y + "x" + structurePlan.size.z +
                ", structure blocks=" + structurePlan.blocks.size();

        String detailPrompt = userPrompt + "\nRefine the existing structure with tasteful details while keeping " +
                "the same footprint and envelope.";

        try {
            String detailJson = client.generateBuildPlanJsonStreaming(
                    detailPrompt,
                    detailBudget,
                    allowed,
                    OpenAIClient.GenerationPhase.DETAIL,
                    styleRubric,
                    envelopeHint,
                    config.getModelDetail(),
                    config.getDetailTimeoutMs(),
                    msg -> sendSync(player, ChatColor.AQUA + msg)
            );

            BuildPlan detailPlan = parseAndValidate(detailJson, matArray, allowed, "detail");
            if (detailPlan == null) {
                sendErrorSync(player, "Detail pass returned invalid plan; finishing structure only");
                sendDetailComplete(session, false);
                return;
            }

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                session.enqueueDetailPhase(detailPlan);
                session.markDetailComplete(true);
                player.sendMessage(ChatColor.GRAY + "⚒ Detail phase queued: " + detailPlan.blocks.size() + " blocks");
            });
        } catch (Exception e) {
            logger.warning("Detail phase failed: " + e.getMessage());
            sendErrorSync(player, "Detail pass skipped; finishing structure phase only");
            sendDetailComplete(session, false);
        }
    }

    private BuildPlan parseAndValidate(
            String json,
            String[] materialNames,
            Set<Material> allowed,
            String phase
    ) {
        try {
            BuildPlan plan = planParser.parse(json, materialNames);
            BuildValidator.validate(plan, allowed);
            return plan;
        } catch (PlanParseException e) {
            logger.warning("Failed to parse " + phase + " plan: " + e.getMessage());
            if (e.getJsonSnippet() != null && !e.getJsonSnippet().isBlank()) {
                logger.warning("Parse snippet: " + e.getJsonSnippet());
            }
            return null;
        } catch (BuildValidationException e) {
            logger.warning("Failed to validate " + phase + " plan: " + e.getMessage());
            return null;
        }
    }

    private void sendDetailComplete(BlockPlacer.BuildSession session, boolean success) {
        plugin.getServer().getScheduler().runTask(plugin, () -> session.markDetailComplete(success));
    }

    private String inferStyleRubric(String prompt) {
        String p = prompt.toLowerCase();
        if (p.contains("castle") || p.contains("fortress") || p.contains("medieval")) {
            return "medieval massing, buttresses, crenellations, layered stone/wood contrast";
        }
        if (p.contains("modern") || p.contains("villa") || p.contains("minimal")) {
            return "clean geometry, balanced glazing rhythm, controlled accents and lighting";
        }
        if (p.contains("japanese") || p.contains("pagoda") || p.contains("temple")) {
            return "tiered rooflines, timber rhythm, calm proportions, lantern accents";
        }
        if (p.contains("tower") || p.contains("spire")) {
            return "strong vertical silhouette, tapering mass, ring details, articulated crown";
        }
        return "balanced silhouette, coherent roofline, facade depth, selective lighting accents";
    }

    private String userMessageFromOpenAiError(OpenAIException e) {
        if (e.isAuthError()) return "API authentication failed - check server configuration";
        if (e.isRateLimited()) return "Rate limited - try again later";
        if (e.isTimeout()) return "Request timed out - try a smaller build";
        return "AI service error - try again";
    }

    private void sendSync(Player player, String message) {
        plugin.getServer().getScheduler().runTask(plugin, () -> player.sendMessage(message));
    }

    private void sendErrorSync(Player player, String message) {
        sendSync(player, ChatColor.DARK_RED + "[AIBuild] " + ChatColor.RED + message);
    }
}
