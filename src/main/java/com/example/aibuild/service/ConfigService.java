package com.example.aibuild.service;

import com.example.aibuild.EnvConfig;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service for accessing plugin configuration with defaults and validation
 */
public class ConfigService {
    private final FileConfiguration config;
    
    public ConfigService(FileConfiguration config) {
        this.config = config;
    }
    
    public int getMaxBlocks() {
        return config.getInt("openai.max_blocks", 1800);
    }

    public double getStructureRatio() {
        double ratio = config.getDouble("openai.structure_ratio", 0.60);
        return Math.max(0.0, Math.min(1.0, ratio));
    }
    
    public int getPlacePerTick() {
        return getPlacePerTickBase();
    }

    public int getPlacePerTickBase() {
        return config.getInt("build.place_per_tick_base", config.getInt("build.place_per_tick", 300));
    }

    public int getPlacePerTickMin() {
        return config.getInt("build.place_per_tick_min", 80);
    }

    public int getPlacePerTickMax() {
        return config.getInt("build.place_per_tick_max", 600);
    }

    public double getTargetTps() {
        return config.getDouble("build.target_tps", 19.2);
    }

    public long getProgressIntervalMs() {
        return config.getLong("build.progress_interval_ms", 2000L);
    }

    public boolean isAllowSelfOverwriteInDetail() {
        return config.getBoolean("build.allow_self_overwrite_in_detail", true);
    }
    
    public int getCooldownSeconds() {
        return config.getInt("build.cooldown_seconds", 30);
    }
    
    public int getForwardOffset() {
        return config.getInt("build.forward_offset_blocks", 3);
    }
    
    public boolean isReplaceOnlyAir() {
        return config.getBoolean("build.replace_only_air", true);
    }
    
    public Set<Material> getAllowedMaterials() {
        return config.getStringList("build.allowed_materials").stream()
                .map(name -> {
                    try { 
                        return Material.valueOf(name.toUpperCase()); 
                    } catch (IllegalArgumentException e) { 
                        return null; 
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
    
    public String getApiKey() {
        return config.getString("openai.api_key");
    }
    
    public String getModel() {
        return config.getString("openai.model", "gpt-4o-mini");
    }

    public String getModelStructure() {
        return config.getString("openai.model_structure", getModel());
    }

    public String getModelDetail() {
        return config.getString("openai.model_detail", getModel());
    }

    public int getStructureTimeoutMs() {
        return config.getInt("openai.structure_timeout_ms", 15000);
    }

    public int getDetailTimeoutMs() {
        return config.getInt("openai.detail_timeout_ms", 20000);
    }
    
    public int getTimeoutMs() {
        Integer envTimeout = EnvConfig.getOpenAiTimeoutMs();
        if (envTimeout != null) return envTimeout;
        return config.getInt("openai.timeout_ms", 120000);
    }
    
    public boolean isDebugLoggingEnabled() {
        return config.getBoolean("debug.enabled", false);
    }
}
