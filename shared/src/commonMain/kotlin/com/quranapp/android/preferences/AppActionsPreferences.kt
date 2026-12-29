package com.quranapp.android.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey

object AppActionsPreferences {
    val KEY_TRANSLATIONS_FETCH_FORCE =
        PrefKey(booleanPreferencesKey("app.action.translations.fetch_force"), false)
    val KEY_RECITATIONS_FETCH_FORCE =
        PrefKey(booleanPreferencesKey("app.action.recitations.fetch_force"), false)
    val KEY_RECITATION_TRANSLATIONS_FETCH_FORCE =
        PrefKey(booleanPreferencesKey("app.action.recitation_translations.fetch_force"), false)
    val KEY_TAFSIRS_FETCH_FORCE =
        PrefKey(booleanPreferencesKey("app.action.tafsirs.fetch_force"), false)
    val KEY_URLS_FETCH_FORCE =
        PrefKey(booleanPreferencesKey("app.action.urls.fetch_force"), false)
    val KEY_ONBOARDING_REQUIRED =
        PrefKey(booleanPreferencesKey("app.action.onboarding_required"), true)
    val KEY_LEGACY_MIGRATED =
        PrefKey(booleanPreferencesKey("app_actions.legacy_migrated_v1"), false)
    val KEY_APP_UPDATES_LAST_CHECKED_AT =
        PrefKey(longPreferencesKey("app_updates.last_checked_at"), 0L)
    val KEY_RESOURCE_VERSIONS_LAST_CHECKED_AT =
        PrefKey(longPreferencesKey("resource_versions.last_checked_at"), 0L)

    fun getFetchTranslationsForce(): Boolean {
        return DataStoreManager.read(KEY_TRANSLATIONS_FETCH_FORCE)
    }

    suspend fun setFetchTranslationsForce(fetchForce: Boolean) {
        DataStoreManager.write(KEY_TRANSLATIONS_FETCH_FORCE, fetchForce)
    }

    fun getFetchRecitationsForce(): Boolean {
        return DataStoreManager.read(KEY_RECITATIONS_FETCH_FORCE)
    }

    suspend fun setFetchRecitationsForce(fetchForce: Boolean) {
        DataStoreManager.write(KEY_RECITATIONS_FETCH_FORCE, fetchForce)
    }

    fun getFetchRecitationTranslationsForce(): Boolean {
        return DataStoreManager.read(KEY_RECITATION_TRANSLATIONS_FETCH_FORCE)
    }

    suspend fun setFetchRecitationTranslationsForce(fetchForce: Boolean) {
        DataStoreManager.write(KEY_RECITATION_TRANSLATIONS_FETCH_FORCE, fetchForce)
    }

    fun getFetchTafsirsForce(): Boolean {
        return DataStoreManager.read(KEY_TAFSIRS_FETCH_FORCE)
    }

    suspend fun setFetchTafsirsForce(fetchForce: Boolean) {
        DataStoreManager.write(KEY_TAFSIRS_FETCH_FORCE, fetchForce)
    }

    fun getFetchUrlsForce(): Boolean {
        return DataStoreManager.read(KEY_URLS_FETCH_FORCE)
    }

    suspend fun setFetchUrlsForce(fetchForce: Boolean) {
        DataStoreManager.write(KEY_URLS_FETCH_FORCE, fetchForce)
    }

    fun getRequireOnboarding(): Boolean {
        return DataStoreManager.read(KEY_ONBOARDING_REQUIRED)
    }

    suspend fun setRequireOnboarding(require: Boolean) {
        DataStoreManager.write(KEY_ONBOARDING_REQUIRED, require)
    }

    fun getAppUpdatesLastCheckedAt(): Long {
        return DataStoreManager.read(KEY_APP_UPDATES_LAST_CHECKED_AT)
    }

    suspend fun setAppUpdatesLastCheckedAt(timestampMs: Long) {
        DataStoreManager.write(KEY_APP_UPDATES_LAST_CHECKED_AT, timestampMs)
    }

    fun getResourceVersionsLastCheckedAt(): Long {
        return DataStoreManager.read(KEY_RESOURCE_VERSIONS_LAST_CHECKED_AT)
    }

    suspend fun setResourceVersionsLastCheckedAt(timestampMs: Long) {
        DataStoreManager.write(KEY_RESOURCE_VERSIONS_LAST_CHECKED_AT, timestampMs)
    }
}
