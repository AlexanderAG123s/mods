package com.sammwy.peralove.ai;

public enum LlmProvider {
    GEMINI("Google Gemini Flash", "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"),
    OPENAI("OpenAI ChatGPT", "https://api.openai.com/v1/chat/completions"),
    OLLAMA_LOCAL("Ollama Local LLM", "http://localhost:11434/api/generate"),
    OFFLINE("Modo Offline (Sin Conexión)", "");

    public final String label;
    public final String defaultEndpoint;

    LlmProvider(String label, String defaultEndpoint) {
        this.label = label;
        this.defaultEndpoint = defaultEndpoint;
    }
}

