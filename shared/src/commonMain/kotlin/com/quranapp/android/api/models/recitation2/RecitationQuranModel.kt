package com.quranapp.android.api.models.recitation2

import com.quranapp.android.locale.appFallbackLanguageCodes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecitationMeta(
    val id: String = "",
    val label: Map<String, String> = emptyMap(),
) {
    fun getLabel(): String? {
        if (label.isEmpty()) return null

        return appFallbackLanguageCodes(default = "ar")
            .firstNotNullOfOrNull { langCode -> label[langCode]?.takeIf { it.isNotBlank() } }
            ?: label.values.firstOrNull { it.isNotBlank() }
    }
}

@Serializable
data class RecitationQuranModel(
    val style: String? = null,
    @SerialName("style_translations")
    val styleTranslations: Map<String, String> = mapOf(),
    val meta: Map<String, RecitationMeta> = emptyMap(),
) : RecitationModelBase() {
    companion object {
        const val META_STYLE = "style"
        private const val SUBTITLE_SEPARATOR = " • "
    }

    fun getStyleName(): String? {
        meta[META_STYLE]?.getLabel()?.let { return it }

        return appFallbackLanguageCodes(default = "")
            .firstNotNullOfOrNull { langCode -> styleTranslations[langCode]?.takeIf { it.isNotBlank() } }
            ?: style?.takeIf { it.isNotBlank() }
    }

    fun getSubtitle(): String? {
        val styleName = getStyleName()
        if (meta.isEmpty()) return styleName

        var first: String? = styleName
        var builder: StringBuilder? = null

        for ([key, item] in meta) {
            if (key == META_STYLE) continue

            val label = item.getLabel() ?: continue
            if (first == null) {
                first = label
            } else {
                val sb = builder ?: StringBuilder(first).also { builder = it }
                sb.append(SUBTITLE_SEPARATOR).append(label)
            }
        }

        return builder?.toString() ?: first
    }

    fun matchesSearch(query: String): Boolean {
        if (matchesQuery(query)) return true

        if (meta[META_STYLE] == null &&
            getStyleName()?.contains(query, ignoreCase = true) == true
        ) {
            return true
        }

        if (meta.isEmpty()) return false

        return meta.values.any { item ->
            item.id.contains(query, ignoreCase = true) ||
                    item.getLabel()?.contains(query, ignoreCase = true) == true
        }
    }

    override fun toString(): String {
        return "RecitationQuranModel(${super.toString()})"
    }
}
