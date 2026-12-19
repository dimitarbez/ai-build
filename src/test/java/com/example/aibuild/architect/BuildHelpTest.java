package com.example.aibuild.architect;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BuildHelpTest {
    @Test void presetsAndSiteContainUsableAdvice(){
        assertTrue(BuildHelp.page("presets",false,false,false).stream()
            .anyMatch(h->h.example().equals("/aibuild Christmas village 70x70x48")));
        assertTrue(BuildHelp.page("presets",false,false,false).stream()
            .anyMatch(h->h.example().equals("/aibuild Christmas village 100x100x48")));
        assertTrue(BuildHelp.page("site",false,false,false).stream()
            .anyMatch(h->h.detail().contains("entrance faces back toward you")));
    }
    @Test void restrictedModesDoNotAppearForUnprivilegedPlayers(){
        assertFalse(BuildHelp.topics(false,false).contains("ai"));
        assertFalse(BuildHelp.topics(false,false).contains("replace"));
        assertTrue(BuildHelp.page("AI",false,false,true).get(0).detail().contains("permission"));
        assertTrue(BuildHelp.topics(false,false).contains("confirm"));
        assertTrue(BuildHelp.topics(false,false).contains("preview"));
        assertTrue(BuildHelp.page("preview",false,false,false).stream().anyMatch(h->h.detail().contains("60 seconds")));
    }
    @Test void aiHintsDistinguishProviderAvailability(){
        assertTrue(BuildHelp.page("ai",true,false,false).get(0).detail().contains("not configured"));
        assertTrue(BuildHelp.page("ai",true,false,true).get(0).detail().contains("original design"));
    }
}
