package com.quranapp.android.api

import com.quranapp.android.api.models.AppUpdate
import com.quranapp.android.api.models.AppUrls
import com.quranapp.android.api.models.ResourcesVersions
import com.quranapp.android.api.models.tafsir.ChapterInfoApiResponse
import com.quranapp.android.api.models.tafsir.TafsirResponseModel
import com.quranapp.android.api.models.fonts.AvailableFontsInfoModel
import com.quranapp.android.api.models.wbw.AvailableWbwInfoModel
import com.quranapp.android.utils.app.APP_VERSION_CODE
import com.quranapp.android.utils.app.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.coroutines.CancellationException
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okio.Path
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalSerializationApi::class)
object ApiClient {
    var githubProxyBaseUrl: String = ApiConfig.GH_PROXY_BASE_URL
    var githubLikeProxyBaseUrl: String = ApiConfig.GH_PROXY_ROOT

    internal val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(5, 2, TimeUnit.MINUTES))
        .build()

    internal val client: HttpClient = createApiHttpClient(
        OkHttp.create {
            preconfigured = okHttpClient
        }
    )


    suspend fun getAppUpdates(): List<AppUpdate> {
        return try {
            getJson(ghRepoUrl("inventory/versions/app_updates_v2.json"))
        } catch (e: ProxyHttpException) {
            if (e.code == 404) {
                getJson(ghRepoUrl("inventory/versions/app_updates.json"))
            } else {
                throw e
            }
        }
    }

    suspend fun getResourcesVersions(): ResourcesVersions =
        getJson(ghRepoUrl("inventory/versions/resources_versions.json"))

    suspend fun getAppUrls(): AppUrls =
        getJson(ghRepoUrl("inventory/other/urls.json"))

    suspend fun getAvailableWbwInfo(): AvailableWbwInfoModel =
        getJson(ghRepoUrl("inventory/wbw/available_wbw_info_v2.json"))

    suspend fun getAvailableFontsInfo(): AvailableFontsInfoModel =
        getJson(ghRepoUrl("inventory/fonts/available_fonts_info.json"))

    suspend fun getAvailableTranslations(): String =
        getText(ghRepoUrl("inventory/translations/available_translations_info.json"))

    suspend fun getAvailableRecitations(): String =
        getText(ghRepoUrl("inventory/recitations/available_recitations_info_v2.json"))

    suspend fun getAvailableRecitationTranslations(): String =
        getText(ghRepoUrl("inventory/recitations/available_recitation_translations_info_v2.json"))

    suspend fun getChapterInfo(
        chapterNo: Int,
        language: String,
        id: Int?,
    ): ChapterInfoApiResponse {
        val idQuery = if (id == null) "" else "&id=$id"
        return getJson(
            "${ApiConfig.ALFAAZPLUS_API_ROOT_URL}/quran/chapters/$chapterNo/info?language=${language.encodeURLParameter()}$idQuery",
        )
    }

    suspend fun getAvailableTafsirs(): String =
        getText("${ApiConfig.ALFAAZPLUS_API_ROOT_URL}/quran/tafsirs")

    suspend fun getTafsirsByVerse(
        tafsirKeys: String,
        verseKey: String,
    ): TafsirResponseModel = getJson(
        "${ApiConfig.ALFAAZPLUS_API_ROOT_URL}/quran/tafsirs/by_verse?ids=${tafsirKeys.encodeURLParameter()}&verse_key=${verseKey.encodeURLParameter()}",
    )

    fun tafsirsByChapterUrl(
        tafsirKey: String,
        surahRange: String,
    ): String =
        "${ApiConfig.ALFAAZPLUS_API_ROOT_URL}/quran/tafsirs/by_surah?id=${tafsirKey.encodeURLParameter()}&surahs=${surahRange.encodeURLParameter()}"

    fun ghRepoUrl(path: String): String {
        val base = githubProxyBaseUrl.trimEnd('/')
        return "$base/${path.trimStart('/')}"
    }

    private suspend inline fun <reified T> getJson(url: String): T {
        return JsonHelper.json.decodeFromString(getText(url))
    }

    private suspend fun getText(url: String): String {
        return SmartProxySwitcher.executeText(url) { resolvedUrl ->
            Logger.d(resolvedUrl)
            try {
                val response = client.get(resolvedUrl) {
                    header("X-QuranApp-Version", APP_VERSION_CODE)
                }
                if (!response.status.isSuccess()) {
                    throw ProxyHttpException(response.status.value)
                }
                response.bodyAsText()
            } catch (e: Throwable) {
                if (e is CancellationException || e is ProxyHttpException) throw e
                throw ProxyTransportException(e)
            }
        }
    }

    suspend fun <T> withStream(url: String, block: suspend (HttpBody) -> T): T {
        return SmartProxySwitcher.executeStream(url) { resolvedUrl ->
            Logger.d(resolvedUrl)

            var consumerFailure: Throwable? = null
            try {
                client.prepareGet(resolvedUrl) {
                    header("X-QuranApp-Version", APP_VERSION_CODE)
                    timeout {
                        connectTimeoutMillis = 7_000L
                    }
                }.execute { response ->
                    val body = HttpBody(
                        code = response.status.value,
                        contentLength = response.contentLength(),
                        channel = response.bodyAsChannel(),
                        response = response,
                    )

                    if (!body.isSuccessful && body.code != 404) {
                        body.cancel()
                        throw ProxyHttpException(body.code)
                    }

                    try {
                        block(body)
                    } catch (e: Throwable) {
                        consumerFailure = e
                        throw e
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException || e is ProxyHttpException ||
                    e is ProxyTransportException || consumerFailure === e
                ) throw e
                throw ProxyTransportException(e)
            }
        }
    }

    suspend fun downloadTo(
        url: String,
        path: Path,
        onFailed: ((HttpBody) -> Unit) = {
            throw Exception("Download failed: HTTP ${it.code}")
        },
        onProgress: (suspend (downloaded: Long, total: Long?) -> Unit)? = null,
        validate: ((Path) -> Unit)? = null,
    ) {
        withStream(url) { body ->
            body.downloadTo(path, onFailed = onFailed, onProgress = onProgress)
            validate?.invoke(path)
        }
    }
}
