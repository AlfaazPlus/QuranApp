package com.quranapp.android.api.models.recitation2

import com.quranapp.android.locale.appFallbackLanguageCodes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecitationMetaSchema(
    val label: Map<String, String> = emptyMap(),
    val values: Map<String, Map<String, String>> = emptyMap(),
) {
    fun getLabel(fallback: String): String {
        if (label.isEmpty()) return fallback

        return appFallbackLanguageCodes(default = "en")
            .firstNotNullOfOrNull { langCode -> label[langCode]?.takeIf { it.isNotBlank() } }
            ?: label.values.firstOrNull { it.isNotBlank() }
            ?: fallback
    }

    fun getValueLabel(valueId: String): String {
        val translations = values[valueId] ?: return valueId
        if (translations.isEmpty()) return valueId

        return appFallbackLanguageCodes(default = "ar")
            .firstNotNullOfOrNull { langCode -> translations[langCode]?.takeIf { it.isNotBlank() } }
            ?: translations.values.firstOrNull { it.isNotBlank() }
            ?: valueId
    }
}

@Serializable
data class AvailableRecitationsModel(
    @SerialName("meta_schema")
    val metaSchema: Map<String, RecitationMetaSchema> = emptyMap(),
    @SerialName("reciters")
    val reciters: List<RecitationQuranModel>,
)
