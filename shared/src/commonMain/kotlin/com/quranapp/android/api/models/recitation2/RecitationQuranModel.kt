package com.quranapp.android.api.models.recitation2

import com.quranapp.android.locale.appFallbackLanguageCodes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecitationQuranModel(
    val style: String? = null,
    @SerialName("style_translations")
    val styleTranslations: Map<String, String> = mapOf(),
    val meta: Map<String, String> = emptyMap(),
) : RecitationModelBase() {
    companion object {
        private const val SUBTITLE_SEPARATOR = " • "
    }

    fun getSubtitle(metaSchema: Map<String, RecitationMetaSchema> = emptyMap()): String? {
        if (meta.isEmpty()) return legacyStyleName()

        var first: String? = null
        var builder: StringBuilder? = null

        for ([metaKey, valueId] in meta) {
            if (valueId.isBlank()) continue
            val label = metaSchema[metaKey]?.getValueLabel(valueId) ?: valueId

            if (first == null) {
                first = label
            } else {
                val sb = builder ?: StringBuilder(first).also { builder = it }
                sb.append(SUBTITLE_SEPARATOR).append(label)
            }
        }

        return builder?.toString() ?: first
    }

    fun matchesSearch(
        query: String,
        metaSchema: Map<String, RecitationMetaSchema> = emptyMap(),
    ): Boolean {
        if (matchesQuery(query)) return true

        if (meta.isEmpty()) {
            return legacyStyleName()?.contains(query, ignoreCase = true) == true
        }

        return meta.any { (metaKey, valueId) ->
            valueId.contains(query, ignoreCase = true) ||
                    metaSchema[metaKey]?.values?.get(valueId)?.values?.any {
                        it.contains(query, ignoreCase = true)
                    } == true
        }
    }

    private fun legacyStyleName(): String? {
        return appFallbackLanguageCodes(default = "")
            .firstNotNullOfOrNull { langCode -> styleTranslations[langCode]?.takeIf { it.isNotBlank() } }
            ?: style?.takeIf { it.isNotBlank() }
    }

    override fun toString(): String {
        return "RecitationQuranModel(${super.toString()})"
    }
}
