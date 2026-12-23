package com.sammwy.peralove.ai;

import net.minecraft.nbt.CompoundTag;

public class LlmConfig {

    private static final LlmConfig INSTANCE = new LlmConfig();

    public static LlmConfig get() {
        return INSTANCE;
    }

    public LlmProvider provider = LlmProvider.OFFLINE;
    public String apiKey = "";
    public String model = "gemini-1.5-flash";
    public String customEndpoint = "";
    public float temperature = 0.75f;
    public int maxTokens = 150;

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("provider", provider.name());
        tag.putString("apiKey", apiKey != null ? apiKey : "");
        tag.putString("model", model != null ? model : "gemini-1.5-flash");
        tag.putString("customEndpoint", customEndpoint != null ? customEndpoint : "");
        tag.putFloat("temperature", temperature);
        tag.putInt("maxTokens", maxTokens);
        return tag;
    }

    public void fromNbt(CompoundTag tag) {
        if (tag.contains("provider")) {
            try {
                this.provider = LlmProvider.valueOf(tag.getString("provider"));
            } catch (Exception ignored) {
                this.provider = LlmProvider.OFFLINE;
            }
        }
        this.apiKey = tag.getString("apiKey");
        this.model = tag.contains("model") ? tag.getString("model") : "gemini-1.5-flash";
        this.customEndpoint = tag.getString("customEndpoint");
        if (tag.contains("temperature")) this.temperature = tag.getFloat("temperature");
        if (tag.contains("maxTokens")) this.maxTokens = tag.getInt("maxTokens");
    }
}

