package com.quranapp.android.study

import org.json.JSONArray
import org.json.JSONObject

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
    NANO("Gemini Nano · on this device", null, defaultModel = "gemini-nano"),
    ZIKRIFY("Zikrify Gemma 4 E2B · on this phone", null, defaultModel = "zikrify-gemma-4-E2B-it"),
    LFM3("LFM3 1.7B · on this phone", null, defaultModel = "LFM3-1.7B-Q4_K_M"),
    OCC_RAG("OCC-RAG 0.6B · on this phone", null, defaultModel = "OCC-RAG-0.6B-Q4_K_M"),
    FRECHAT("FreeChat · no key", "chatplus.com", keyless = true, defaultModel = "freechat-v1"),
    CUSTOM("Custom endpoint", null);

    val allowModelPicker get() = this != NANO && this != ZIKRIFY && this != LFM3 && this != OCC_RAG && this != FRECHAT
    val needsKey get() = this != MLC && this != NANO && this != ZIKRIFY && this != LFM3 && this != OCC_RAG && this != FRECHAT
    val isRouter get() = this == FREELLMAPI || this == OMNIROUTE
    val usesEndpoint get() = this == CUSTOM || this == MLC || isRouter
}

class StudyAiConfig(val provider: StudyProvider, val model: String, val key: String, val endpoint: String = "") {
    val effectiveModel: String get() = model.ifBlank { provider.defaultModel }
    override fun toString(): String = "StudyAiConfig(provider=$provider, model=$model, key=<redacted>)"
}
/** A verified answer: every cited id is guaranteed to come from the fetched packet. */
data class StudyExplanation(
    val summary: String,
    val citations: List<StudyEvidence>,
    val limitations: String,
    val grounding: String,
    val steps: List<StudyStep> = emptyList(),
    /** True when this came from the phone instead of a new request. */
    val saved: Boolean = false,
)

internal fun StudyExplanation.toJson(): JSONObject = JSONObject()
    .put("summary", summary).put("limitations", limitations).put("grounding", grounding)
    .put("steps", JSONArray(steps.map { JSONObject().put("label", it.label).put("body", it.body) }))
    .put("citations", JSONArray(citations.map {
        JSONObject().put("id", it.id).put("edition", it.edition).put("verseKey", it.verseKey)
            .put("kind", it.kind).put("text", it.text).put("url", it.url)
    }))

internal fun explanationFromJson(json: JSONObject): StudyExplanation {
    fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
    return StudyExplanation(
        summary = json.getString("summary"),
        citations = json.getJSONArray("citations").objects().map {
            StudyEvidence(it.getString("id"), it.getString("edition"), it.getString("verseKey"), it.getString("kind"), it.getString("text"), it.getString("url"))
        },
        limitations = json.getString("limitations"), grounding = json.getString("grounding"),
        steps = json.getJSONArray("steps").objects().map { StudyStep(it.getString("label"), it.getString("body")) },
        saved = true,
    )
}
