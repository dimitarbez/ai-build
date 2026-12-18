package com.example.aibuild;

import com.example.aibuild.exception.OpenAIException;
import com.google.gson.Gson;
import okhttp3.*;
import okhttp3.sse.EventSource;
import okhttp3.sse.EventSourceListener;
import okhttp3.sse.EventSources;
import org.bukkit.Material;

import java.time.Duration;
import java.util.*;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class OpenAIClient {
    public enum GenerationPhase {
        STRUCTURE,
        DETAIL
    }

    private static final String RESPONSES_URL = "https://api.openai.com/v1/responses";
    private final OkHttpClient http;
    private final Gson gson = new Gson();
    private final String apiKey;
    private final String defaultModel;
    private final int defaultTimeoutMs;

    public OpenAIClient(String apiKey, String model, int timeoutMs) {
        this.apiKey = apiKey;
        this.defaultModel = model;
        this.defaultTimeoutMs = timeoutMs;

        int connectTimeoutMs = 120000;
        int writeTimeoutMs = 120000;
        int readTimeoutMs = defaultTimeoutMs;
        int callTimeoutMs = defaultTimeoutMs;

        this.http = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .readTimeout(Duration.ofMillis(readTimeoutMs))
                .writeTimeout(Duration.ofMillis(writeTimeoutMs))
                .callTimeout(Duration.ofMillis(callTimeoutMs))
                .build();
    }

    public String generateBuildPlanJson(String userPrompt, int maxBlocks, Set<Material> allowed) throws OpenAIException {
        return generateBuildPlanJsonStreaming(userPrompt, maxBlocks, allowed, msg -> {});
    }

    public String generateBuildPlanJsonStreaming(
            String userPrompt,
            int maxBlocks,
            Set<Material> allowed,
            Consumer<String> onProgress
    ) throws OpenAIException {
        return generateBuildPlanJsonStreaming(
                userPrompt,
                maxBlocks,
                allowed,
                GenerationPhase.STRUCTURE,
                null,
                null,
                defaultModel,
                defaultTimeoutMs,
                onProgress
        );
    }

    public String generateBuildPlanJsonStreaming(
            String userPrompt,
            int maxBlocks,
            Set<Material> allowed,
            GenerationPhase phase,
            String styleRubric,
            String envelopeHint,
            String modelOverride,
            Integer timeoutOverrideMs,
            Consumer<String> onProgress
    ) throws OpenAIException {
        if (apiKey == null || apiKey.isBlank() || apiKey.contains("PUT_YOUR_KEY")) {
            throw new OpenAIException("OpenAI API key not set in plugins/AIBuild/config.yml");
        }

        String allowedList = allowed.stream().map(Enum::name).sorted().collect(Collectors.joining(", "));
        String instructions = buildInstructions(maxBlocks, allowedList, phase, styleRubric, envelopeHint);
        String model = (modelOverride == null || modelOverride.isBlank()) ? defaultModel : modelOverride;
        int timeoutMs = (timeoutOverrideMs == null || timeoutOverrideMs <= 0) ? defaultTimeoutMs : timeoutOverrideMs;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("instructions", instructions);
        payload.put("input", userPrompt);
        payload.put("stream", true);

        RequestBody body = RequestBody.create(gson.toJson(payload), MediaType.parse("application/json"));
        Request req = new Request.Builder()
                .url(RESPONSES_URL)
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "text/event-stream")
                .addHeader("Authorization", "Bearer " + apiKey)
                .post(body)
                .build();

        OkHttpClient streamClient = http.newBuilder()
                .readTimeout(Duration.ofMillis(timeoutMs))
                .callTimeout(Duration.ofMillis(timeoutMs))
                .build();

        CountDownLatch done = new CountDownLatch(1);
        StringBuilder text = new StringBuilder();
        AtomicReference<OpenAIException> error = new AtomicReference<>(null);
        AtomicInteger animFrame = new AtomicInteger(0);
        AtomicReference<Boolean> started = new AtomicReference<>(false);

        String[] animMessages = phase == GenerationPhase.DETAIL
                ? new String[]{
                    "⚒ Planning facade details...",
                    "⚒ Refining roof and trims...",
                    "⚒ Adding lighting and decor..."
                }
                : new String[]{
                    "⚒ Laying foundation...",
                    "⚒ Framing structure...",
                    "⚒ Finalizing shell..."
                };
        Consumer<String> progress = onProgress != null ? onProgress : msg -> {};

        // Recurring animation timer
        Timer animTimer = new Timer(true);
        animTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (started.get()) {
                    int frame = animFrame.getAndIncrement();
                    progress.accept(animMessages[frame % animMessages.length]);
                }
            }
        }, 0, 3000); // Update every 3 seconds

        EventSourceListener listener = new EventSourceListener() {
            @Override
            public void onOpen(EventSource eventSource, Response response) {
                // Connection established - stream is starting
            }

            @Override
            public void onEvent(EventSource eventSource, String id, String type, String data) {
                if (data == null || data.isBlank() || "[DONE]".equals(data)) {
                    if ("[DONE]".equals(data)) {
                        eventSource.cancel();
                        animTimer.cancel();
                        done.countDown();
                    }
                    return;
                }

                // Start animation on first data
                if (!started.get()) {
                    started.set(true);
                }

                // Extract content delta from Responses API streaming format
                String delta = extractDeltaText(data);
                if (delta != null && !delta.isEmpty()) {
                    text.append(delta);
                }

                if ("response.output_text.done".equals(type) || "response.completed".equals(type)) {
                    eventSource.cancel();
                    animTimer.cancel();
                    done.countDown();
                }
            }

            @Override
            public void onClosed(EventSource eventSource) {
                // Stream closed normally - finish processing
                animTimer.cancel();
                done.countDown();
            }

            @Override
            public void onFailure(EventSource eventSource, Throwable t, Response response) {
                animTimer.cancel();
                String msg = t != null ? t.getMessage() : "Unknown streaming error";
                int code = -1;
                if (response != null) {
                    code = response.code();
                    try {
                        String body = response.body() != null ? response.body().string() : "";
                        msg = (body.isBlank() ? response.message() : body);
                    } catch (Exception e) {
                        msg = response.message();
                    }
                }
                error.set(new OpenAIException("OpenAI stream error: " + msg, code));
                done.countDown();
            }
        };

        EventSource.Factory factory = EventSources.createFactory(streamClient);
        EventSource es = factory.newEventSource(req, listener);

        boolean finished;
        try {
            finished = done.await(timeoutMs + 5000L, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            es.cancel();
            throw new OpenAIException("OpenAI stream interrupted", e);
        }

        // Close the EventSource proactively as soon as we're done to speed up shutdown
        es.cancel();

        if (!finished) {
            throw new OpenAIException("OpenAI stream timed out");
        }
        if (error.get() != null) throw error.get();

        String extracted = text.toString().trim();
        if (extracted.isBlank()) {
            throw new OpenAIException("OpenAI returned empty streaming output.");
        }
        return extracted;
    }

    String buildInstructionsForTest(
            int maxBlocks,
            Set<Material> allowed,
            GenerationPhase phase,
            String styleRubric,
            String envelopeHint
    ) {
        String allowedList = allowed.stream().map(Enum::name).sorted().collect(Collectors.joining(", "));
        return buildInstructions(maxBlocks, allowedList, phase, styleRubric, envelopeHint);
    }

    private String buildInstructions(
            int maxBlocks,
            String allowedList,
            GenerationPhase phase,
            String styleRubric,
            String envelopeHint
    ) {
        // Create material ID mapping for compact protocol
        String[] mats = allowedList.split(", ");
        StringBuilder matMapping = new StringBuilder();
        for (int i = 0; i < mats.length; i++) {
            matMapping.append(i).append("=").append(mats[i]);
            if (i < mats.length - 1) matMapping.append(", ");
        }

        String phaseRules = phase == GenerationPhase.DETAIL
                ? "Pass 2 (detail phase):\n" +
                  "- Add visual depth with trims, window rhythm, roof detail, and tasteful lighting.\n" +
                  "- Keep footprint and envelope compatible with pass 1.\n" +
                  "- Prefer layer 2 for decor and layer 1 for shell refinements.\n" +
                  "- Do not remove foundational support blocks.\n"
                : "Pass 1 (structure phase):\n" +
                  "- Prioritize solid foundation, framing, walls, and roof silhouette.\n" +
                  "- Keep output compact and structurally coherent.\n" +
                  "- Use mostly layer 0/1 blocks.\n";

        String envelopeLine = (envelopeHint == null || envelopeHint.isBlank())
                ? ""
                : "- Envelope: " + envelopeHint + "\n";

        String styleLine = (styleRubric == null || styleRubric.isBlank())
                ? "- Style: balanced Minecraft architecture with coherent material palette.\n"
                : "- Style rubric: " + styleRubric + "\n";

        return "You generate Minecraft building plans as STRICT JSON only.\n" +
                "COMPACT PROTOCOL V2:\n" +
                "{\n" +
                "  \"s\": [x, y, z],\n" +
                "  \"st\": [\"[facing=north]\", \"[half=top]\"], // optional state table\n" +
                "  \"b\": [[x,y,z,m], [x,y,z,m,layer], [x,y,z,m,state_id,layer], ...]\n" +
                "}\n" +
                "Where:\n" +
                "- s = size [width, height, depth]\n" +
                "- st = optional block-state table (index by state_id)\n" +
                "- b = blocks array with material_id and optional state_id/layer\n" +
                "- Material IDs: " + matMapping + "\n" +
                "Rules:\n" +
                "- b.length <= " + maxBlocks + "\n" +
                "- x in [0..s[0]-1], y in [0..s[1]-1], z in [0..s[2]-1]\n" +
                "- Include foundation blocks at y=0 where structure touches ground\n" +
                "- Use material IDs only (integers 0-" + (mats.length - 1) + ")\n" +
                "- state_id is optional. Use -1 or omit when no state is needed\n" +
                "- layer values: 0=foundation/frame, 1=shell/roof, 2=decor/lighting\n" +
                styleLine +
                envelopeLine +
                phaseRules +
                "- Output JSON only. No markdown, no commentary.";
    }

    @SuppressWarnings("unchecked")
    private String extractDeltaText(String rawJson) {
        Object rootObj = gson.fromJson(rawJson, Object.class);
        if (!(rootObj instanceof Map<?, ?> root)) return null;

        // Responses API streaming format: {"type":"response.output_text.delta","delta":"..."}
        Object type = root.get("type");
        if ("response.output_text.delta".equals(type)) {
            Object delta = root.get("delta");
            if (delta instanceof String s) return s;
        }

        if ("response.output_text.done".equals(type)) {
            Object text = root.get("text");
            if (text instanceof String s) return s;
        }

        Object delta = root.get("delta");
        if (delta instanceof String s) return s;

        return null;
    }

    @SuppressWarnings("unchecked")
    private String extractTextFromChatApi(String rawJson) {
        Object rootObj = gson.fromJson(rawJson, Object.class);
        if (!(rootObj instanceof Map<?, ?> root)) return null;

        // Responses API format: {"response":{"output":[{"content":[{"text":"..."}]}]}}
        Object response = root.get("response");
        if (response instanceof Map<?, ?> responseMap) {
            Object output = responseMap.get("output");
            if (output instanceof List<?> outputList && !outputList.isEmpty()) {
                Object firstOutput = outputList.get(0);
                if (firstOutput instanceof Map<?, ?> outputItem) {
                    Object content = outputItem.get("content");
                    if (content instanceof List<?> contentList && !contentList.isEmpty()) {
                        Object firstContent = contentList.get(0);
                        if (firstContent instanceof Map<?, ?> contentItem) {
                            Object text = contentItem.get("text");
                            if (text instanceof String s && !s.isBlank()) return s;
                        }
                    }
                }
            }
        }

        return null;
    }
}
