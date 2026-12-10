package com.quranapp.android.api.models.translation

import com.quranapp.android.utils.miscellenous.HYPHEN
import kotlinx.serialization.Serializable

/**
 * Holds information about a translation book.
 * e.g., information about Sahih International
 * */

@Serializable
class TranslationBookInfoModel(val slug: String) {
    companion object {
        const val DISPLAY_NAME_DEFAULT_WITHOUT_HYPHEN = false
    }

    var bookName = ""
    var authorName = ""
    var displayName = ""
    var langName = ""
    var langCode = ""
    var lastUpdated: Long = -1
    var version: Long = -1
    var downloadPath = ""
    var downloadUrl = ""

    val isUrdu get() = langCode == "ur"

    fun getDisplayName(withoutHyphen: Boolean = DISPLAY_NAME_DEFAULT_WITHOUT_HYPHEN): String {
        return if (withoutHyphen) displayName else "${HYPHEN} $displayName"
    }

    fun getDisplayNameWithHyphen(): String {
        return getDisplayName(false)
    }

    override fun toString(): String {
        return "QuranTranslBookInfo(slug='$slug', langCode='$langCode'"
    }

    override fun equals(other: Any?): Boolean {
        if (other !is TranslationBookInfoModel) return false

        if (slug != other.slug) return false

        return true
    }

    override fun hashCode(): Int {
        var result = slug.hashCode()
        result = 31 * result + bookName.hashCode()
        result = 31 * result + authorName.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + langName.hashCode()
        result = 31 * result + langCode.hashCode()
        result = 31 * result + version.hashCode()
        result = 31 * result + isUrdu.hashCode()
        return result
    }
}
