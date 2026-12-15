package com.quranapp.android.preferences

import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.quranapp.android.locale.LOCALE_DEFAULT
import com.quranapp.android.navigation.HomeTab
import com.quranapp.android.utils.app.ResourceDownloadProxy

object AppPreferences {
    val KEY_LAST_CRASH_LOG_FILENAME = PrefKey(stringPreferencesKey("last_crash_log_filename"), "")
    val KEY_DEVELOPER_MODE = PrefKey(booleanPreferencesKey("developer_mode"), false)
    val KEY_DOWNLOAD_PROXY = PrefKey(
        stringPreferencesKey("resource_download_proxy"),
        ResourceDownloadProxy.DEFAULT.value,
    )
    val KEY_ACTIVE_DOWNLOAD_PROXY = PrefKey(
        stringPreferencesKey("resource_download_active_proxy"),
        "",
    )
    val KEY_PROXY_FALLBACK_REASON = PrefKey(
        stringPreferencesKey("resource_download_proxy_fallback_reason"),
        "",
    )
    val KEY_APP_LANGUAGE = PrefKey(stringPreferencesKey("app_language"), LOCALE_DEFAULT)
    val KEY_NUMERAL_SYSTEM = PrefKey(stringPreferencesKey("app_numeral_system"), "")
    val KEY_LEGACY_APP_CONFIGS_MIGRATED =
        PrefKey(booleanPreferencesKey("app_configs.legacy_migrated_v1"), false)
    val KEY_START_HOME_TAB = PrefKey(
        stringPreferencesKey("app.start_home_tab"),
        HomeTab.DEFAULT.key,
    )
    val KEY_LAST_SEEN_APP_VERSION = PrefKey(intPreferencesKey("app.last_seen_version"), -1)
    val KEY_DISMISSED_FEATURES = PrefKey(stringSetPreferencesKey("app.dismissed_features"), emptySet())
    val KEY_DISMISSED_DYNAMIC_FEATURES =
        PrefKey(stringSetPreferencesKey("app.dismissed_dynamic_features"), emptySet())

    fun getLastCrashLogFilename(): String? {
        return DataStoreManager.read(KEY_LAST_CRASH_LOG_FILENAME).takeIf { it.isNotEmpty() }
    }

    suspend fun setLastCrashLogFileName(filename: String) {
        DataStoreManager.write(KEY_LAST_CRASH_LOG_FILENAME, filename)
    }

    suspend fun removeLastCrashLogFilename() {
        DataStoreManager.remove(KEY_LAST_CRASH_LOG_FILENAME)
    }

    fun getDeveloperModeEnabled(): Boolean {
        return DataStoreManager.read(KEY_DEVELOPER_MODE)
    }

    suspend fun setDeveloperModeEnabled(enabled: Boolean) {
        DataStoreManager.write(KEY_DEVELOPER_MODE, enabled)
    }

    fun getResourceDownloadProxy(): ResourceDownloadProxy {
        return DataStoreManager.read(KEY_DOWNLOAD_PROXY).let { ResourceDownloadProxy.fromValue(it) }
    }

    suspend fun setResourceDownloadProxy(src: ResourceDownloadProxy) {
        DataStoreManager.write(KEY_DOWNLOAD_PROXY, src.value)
    }

    fun getActiveResourceDownloadProxy(): ResourceDownloadProxy? {
        return DataStoreManager.read(KEY_ACTIVE_DOWNLOAD_PROXY)
            .let { ResourceDownloadProxy.fromConcreteValue(it) }
    }

    suspend fun setActiveResourceDownloadProxy(src: ResourceDownloadProxy?) {
        DataStoreManager.write(KEY_ACTIVE_DOWNLOAD_PROXY, src?.value.orEmpty())
    }

    fun getProxyFallbackReason(): String? {
        return DataStoreManager.read(KEY_PROXY_FALLBACK_REASON).takeIf { it.isNotEmpty() }
    }

    suspend fun setProxyFallbackReason(reason: String?) {
        DataStoreManager.write(KEY_PROXY_FALLBACK_REASON, reason.orEmpty())
    }

    fun getLocale(): String {
        return DataStoreManager.read(KEY_APP_LANGUAGE)
    }

    suspend fun setLocale(locale: String) {
        DataStoreManager.write(KEY_APP_LANGUAGE, locale)
    }

    fun getNumeralSystem(): String? {
        return DataStoreManager.read(KEY_NUMERAL_SYSTEM).takeIf { it.isNotEmpty() }
    }

    suspend fun setNumeralSystem(systemKey: String?) {
        if (systemKey.isNullOrEmpty()) {
            DataStoreManager.remove(KEY_NUMERAL_SYSTEM)
        } else {
            DataStoreManager.write(KEY_NUMERAL_SYSTEM, systemKey)
        }
    }

    @Composable
    fun observeDeveloperModeEnabled(): Boolean {
        return DataStoreManager.observe(KEY_DEVELOPER_MODE)
    }

    @Composable
    fun observeResourceDownloadProxy(): ResourceDownloadProxy {
        return DataStoreManager.observe(KEY_DOWNLOAD_PROXY)
            .let { ResourceDownloadProxy.fromValue(it) }
    }

    @Composable
    fun observeActiveResourceDownloadProxy(): ResourceDownloadProxy? {
        return DataStoreManager.observe(KEY_ACTIVE_DOWNLOAD_PROXY)
            .let { ResourceDownloadProxy.fromConcreteValue(it) }
    }

    @Composable
    fun observeProxyFallbackReason(): String? {
        return DataStoreManager.observe(KEY_PROXY_FALLBACK_REASON).takeIf { it.isNotEmpty() }
    }

    @Composable
    fun observeEffectiveResourceDownloadProxy(): ResourceDownloadProxy {
        val primary = observeResourceDownloadProxy()
        val active = observeActiveResourceDownloadProxy()
        return active ?: primary.takeIf { it.isConcrete } ?: ResourceDownloadProxy.ALFAAZ_PLUS
    }

    fun getStartHomeTab(): HomeTab {
        return HomeTab.fromKey(DataStoreManager.read(KEY_START_HOME_TAB))
    }

    suspend fun setStartHomeTab(tab: HomeTab) {
        DataStoreManager.write(KEY_START_HOME_TAB, tab.key)
    }

    @Composable
    fun observeStartHomeTab(): HomeTab {
        return HomeTab.fromKey(DataStoreManager.observe(KEY_START_HOME_TAB))
    }
}
