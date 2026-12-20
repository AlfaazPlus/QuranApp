package com.quranapp.android.utils.reader

import androidx.datastore.preferences.core.stringPreferencesKey
import com.quranapp.android.api.JsonHelper
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.PrefKey
import com.quranapp.android.utils.app.Logger
import kotlinx.serialization.Serializable
import kotlin.concurrent.Volatile

@Serializable
data class FontVersionEntry(
    val version: Int = 0,
)

object FontVersionStore {
    internal val KEY = PrefKey(stringPreferencesKey("font_versions"), "")

    @Volatile
    private var cached: Map<String, FontVersionEntry>? = null

    suspend fun loadAll(): MutableMap<String, FontVersionEntry> {
        cached?.let { return it.toMutableMap() }

        val raw = DataStoreManager.readFirst(KEY)
        if (raw.isEmpty()) {
            cached = emptyMap()
            return mutableMapOf()
        }

        val loaded = try {
            JsonHelper.json.decodeFromString<Map<String, FontVersionEntry>>(raw)
        } catch (e: Exception) {
            Logger.saveError(e, "FontVersionStore.loadAll")
            emptyMap()
        }

        cached = loaded
        return loaded.toMutableMap()
    }

    suspend fun saveAll(data: Map<String, FontVersionEntry>) {
        cached = data.toMap()
        DataStoreManager.write(KEY, JsonHelper.json.encodeToString(data))
    }
}
