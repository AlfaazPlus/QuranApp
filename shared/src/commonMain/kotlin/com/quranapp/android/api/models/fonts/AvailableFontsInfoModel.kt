package com.quranapp.android.api.models.fonts

import com.quranapp.android.locale.appFallbackLanguageCodes
import com.quranapp.android.utils.miscellenous.toFormatted
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

private val URL_SCALE_PATTERN = Regex("""\{scale:(.*?)\}""", RegexOption.IGNORE_CASE)

@Serializable
data class AvailableFontsInfoModel(
    val fonts: List<FontResourceInfo> = emptyList(),
)

@Serializable
data class FontTextSizeSp(
    val small: Float,
    val medium: Float,
)

@Serializable
data class FontVariantInfo(
    val id: String,
    val name: String = "",
    val translations: Map<String, String> = emptyMap(),
) {
    fun localizedName(): String =
        appFallbackLanguageCodes().firstNotNullOfOrNull { code ->
            translations[code]?.takeIf { it.isNotBlank() }
        } ?: name.ifBlank { id }
}

sealed interface FontBundleInfo {
    val url: String
    val downloadSizeKb: Int?
    val installedSizeKb: Int?
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed class FontResourceInfo {
    abstract val id: String
    abstract val name: String
    abstract val version: Int
    abstract val prebuilt: Boolean
    abstract val parent: String?
    abstract val variants: List<FontVariantInfo>
    abstract val bundle: FontBundleInfo
    abstract val translations: Map<String, String>
    abstract val textSizeSp: FontTextSizeSp?
    abstract val ruledPage: Boolean?
    abstract val previewLightUrl: String?
    abstract val previewDarkUrl: String?
    abstract val tajweed: Boolean

    fun hasDarkTheme(): Boolean =
        this is PageTtf && "dark" in bundle.themes

    fun hasDarkPreview(): Boolean =
        !previewDarkUrl.isNullOrBlank()

    fun withPrebuilt(prebuilt: Boolean): FontResourceInfo = when (this) {
        is Atlas -> copy(prebuilt = prebuilt)
        is PageTtf -> copy(prebuilt = prebuilt)
    }

    fun preferredScale(density: Float): Int? =
        (this as? Atlas)?.bundle?.preferredScale(density)

    fun pageCount(): Int =
        (bundle as? PageTtfBundleInfo)?.pageCount?.takeIf { it > 0 } ?: 604

    fun packSizeKb(): Pair<Int, Int>? {
        val download = bundle.downloadSizeKb ?: return null
        val installed = bundle.installedSizeKb ?: download
        return download to installed
    }

    fun previewUrl(isDark: Boolean): String? =
        if (isDark) {
            previewDarkUrl?.takeIf { it.isNotBlank() }
                ?: previewLightUrl?.takeIf { it.isNotBlank() }
        } else {
            previewLightUrl?.takeIf { it.isNotBlank() }
        }

    fun localizedName(): String =
        appFallbackLanguageCodes().firstNotNullOfOrNull { code ->
            translations[code]?.takeIf { it.isNotBlank() }
        } ?: name.ifBlank { id }

    @Serializable
    @SerialName("atlas")
    data class Atlas(
        override val id: String,
        override val name: String = "",
        override val version: Int = 1,
        override val prebuilt: Boolean = false,
        override val parent: String? = null,
        override val variants: List<FontVariantInfo> = emptyList(),
        override val bundle: AtlasBundleInfo,
        override val translations: Map<String, String> = emptyMap(),
        @SerialName("text_size_sp")
        override val textSizeSp: FontTextSizeSp? = null,
        @SerialName("ruled_page")
        override val ruledPage: Boolean? = null,
        @SerialName("preview_light_url")
        override val previewLightUrl: String? = null,
        @SerialName("preview_dark_url")
        override val previewDarkUrl: String? = null,
        override val tajweed: Boolean = false,
    ) : FontResourceInfo()

    @Serializable
    @SerialName("page_ttf")
    data class PageTtf(
        override val id: String,
        override val name: String = "",
        override val version: Int = 1,
        override val prebuilt: Boolean = false,
        override val parent: String? = null,
        override val variants: List<FontVariantInfo> = emptyList(),
        override val bundle: PageTtfBundleInfo,
        override val translations: Map<String, String> = emptyMap(),
        @SerialName("text_size_sp")
        override val textSizeSp: FontTextSizeSp? = null,
        @SerialName("ruled_page")
        override val ruledPage: Boolean? = null,
        @SerialName("preview_light_url")
        override val previewLightUrl: String? = null,
        @SerialName("preview_dark_url")
        override val previewDarkUrl: String? = null,
        override val tajweed: Boolean = false,
    ) : FontResourceInfo()
}

@Serializable
data class AtlasBundleInfo(
    override val url: String,
    val scales: List<Int> = emptyList(),
    @SerialName("download_size_kb")
    override val downloadSizeKb: Int? = null,
    @SerialName("installed_size_kb")
    override val installedSizeKb: Int? = null,
) : FontBundleInfo {
    fun resolveUrl(scale: Int): String? = try {
        URL_SCALE_PATTERN.replace(url) { matchResult ->
            matchResult.groupValues[1].toFormatted(null, scale)
        }
    } catch (_: Exception) {
        null
    }

    fun preferredScale(density: Float): Int? {
        val available = scales.filter { it > 0 }.distinct().sorted()
        if (available.isEmpty()) return null

        val target = kotlin.math.ceil(density.toDouble()).toInt().coerceAtLeast(1)
        return available.firstOrNull { it >= target } ?: available.last()
    }
}

@Serializable
data class PageTtfBundleInfo(
    override val url: String,
    val themes: List<String> = emptyList(),
    @SerialName("page_count")
    val pageCount: Int? = null,
    @SerialName("download_size_kb")
    override val downloadSizeKb: Int? = null,
    @SerialName("installed_size_kb")
    override val installedSizeKb: Int? = null,
) : FontBundleInfo
