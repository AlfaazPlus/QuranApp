package com.quranapp.android.utils.translation

import com.quranapp.android.api.ApiClient
import com.quranapp.android.api.models.translation.TranslationBookInfoModel
import com.quranapp.android.utils.miscellenous.readTextMaybeGzipped
import com.quranapp.android.utils.workers.resolveTranslationDownloadUrl
import kotlinx.serialization.json.Json
import okio.Buffer
import okio.GzipSink
import okio.Source
import okio.buffer
import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationCompressionTest {
    @Test
    fun `readTextMaybeGzipped reads plain utf8 source`() {
        val json = """{"suras":[{"index":1,"ayas":[{"index":1,"translation":"بِسْمِ اللَّهِ"}]}]}"""
        val source: Source = Buffer().writeUtf8(json)

        assertEquals(json, source.readTextMaybeGzipped())
    }

    @Test
    fun `readTextMaybeGzipped reads gzipped utf8 source`() {
        val json = """{"suras":[{"index":1,"ayas":[{"index":1,"translation":"In the name of Allah — بِسْمِ اللَّهِ"}]}]}"""
        val compressed = Buffer()
        GzipSink(compressed).buffer().use { sink ->
            sink.writeUtf8(json)
        }

        assertEquals(json, (compressed as Source).readTextMaybeGzipped())
    }

    @Test
    fun `resolveTranslationDownloadUrl prefers downloadUrl and falls back to downloadPath`() {
        val withNewSource = TranslationBookInfoModel("en_hilali-khan").apply {
            downloadPath = "inventory/translations/en/en_hilali-khan.json"
            downloadUrl = "https://example.com/translations/en/en_hilali-khan.json.gz"
        }
        assertEquals(
            "https://example.com/translations/en/en_hilali-khan.json.gz",
            resolveTranslationDownloadUrl(withNewSource),
        )

        val legacyOnly = TranslationBookInfoModel("en_hilali-khan").apply {
            downloadPath = "inventory/translations/en/en_hilali-khan.json"
            downloadUrl = ""
        }
        assertEquals(
            ApiClient.ghRepoUrl("inventory/translations/en/en_hilali-khan.json"),
            resolveTranslationDownloadUrl(legacyOnly),
        )
    }

    @Test
    fun `TranslationBookInfoModel round trips downloadUrl and tolerates missing field`() {
        val model = TranslationBookInfoModel("en_pickthall").apply {
            downloadPath = "inventory/translations/en/en_pickthall.json"
            downloadUrl = "ghraw://AlfaazPlus/QuranAppInventory/master/translations/en/en_pickthall.json.gz"
        }
        val encoded = Json.encodeToString(model)
        val decoded = Json.decodeFromString<TranslationBookInfoModel>(encoded)

        assertEquals(model.downloadPath, decoded.downloadPath)
        assertEquals(model.downloadUrl, decoded.downloadUrl)

        val legacyJson = """{"slug":"en_pickthall","downloadPath":"inventory/translations/en/en_pickthall.json"}"""
        val legacyDecoded = Json.decodeFromString<TranslationBookInfoModel>(legacyJson)
        assertEquals("inventory/translations/en/en_pickthall.json", legacyDecoded.downloadPath)
        assertEquals("", legacyDecoded.downloadUrl)
    }
}
