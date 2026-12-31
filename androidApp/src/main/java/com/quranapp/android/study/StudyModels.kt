package com.quranapp.android.study

enum class StudyProvider(val label: String, val host: String?, val defaultModel: String = "") {
    ANTHROPIC("Anthropic", "api.anthropic.com"),
    OPENAI("OpenAI", "api.openai.com"),
    GEMINI("Google Gemini", "generativelanguage.googleapis.com"),
    LIQUID("Liquid AI", "api.liquid.ai", defaultModel = "lfm3-1.7b"),
    PUTER("Puter AI · account token", "api.puter.com", defaultModel = "gpt-5.4-nano"),
    G4F("gpt4free · free account key", "g4f.space", defaultModel = "auto"),
    FREELLMAPI("FreeLLMAPI · your own router", null, defaultModel = "auto"),
    OMNIROUTE("OmniRoute · your own router", null, defaultModel = "auto"),
    MLC("MLC LLM / llama.cpp server", null),
    CUSTOM("Custom endpoint", null);

    val allowModelPicker get() = true
    val needsKey get() = this != MLC
    val isRouter get() = this == FREELLMAPI || this == OMNIROUTE
    val usesEndpoint get() = this == CUSTOM || this == MLC || isRouter
}

class StudyAiConfig(val provider: StudyProvider, val model: String, val key: String, val endpoint: String = "") {
    val effectiveModel: String get() = model.ifBlank { provider.defaultModel }
    override fun toString(): String = "StudyAiConfig(provider=$provider, model=$model, key=<redacted>)"
}
