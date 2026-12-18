package com.example.aibuild;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAIClientPromptTest {

    @Test
    void testStructurePromptContainsPass1Constraints() {
        OpenAIClient client = new OpenAIClient("sk-test-key", "gpt-4o-mini", 10000);
        String instructions = client.buildInstructionsForTest(
                1000,
                Set.of(Material.STONE, Material.OAK_PLANKS),
                OpenAIClient.GenerationPhase.STRUCTURE,
                "balanced silhouette",
                null
        );

        assertTrue(instructions.contains("Pass 1 (structure phase)"));
        assertTrue(instructions.contains("layer values: 0=foundation/frame"));
        assertTrue(instructions.contains("b.length <= 1000"));
    }

    @Test
    void testDetailPromptContainsEnvelopeAndStyle() {
        OpenAIClient client = new OpenAIClient("sk-test-key", "gpt-4o-mini", 10000);
        String instructions = client.buildInstructionsForTest(
                600,
                Set.of(Material.STONE, Material.OAK_PLANKS),
                OpenAIClient.GenerationPhase.DETAIL,
                "facade depth and trim rhythm",
                "20x16x20 blocks"
        );

        assertTrue(instructions.contains("Pass 2 (detail phase)"));
        assertTrue(instructions.contains("Envelope: 20x16x20 blocks"));
        assertTrue(instructions.contains("Style rubric: facade depth and trim rhythm"));
    }
}
