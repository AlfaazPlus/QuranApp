package com.quranapp.android.utils.wbw

import androidx.datastore.preferences.core.intPreferencesKey
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.PrefKey

object WbwVersionStore {
    internal const val KEY_PREFIX = "wbw.item.version."

    fun getItemVersion(id: String): Int {
        return DataStoreManager.read(versionKey(id))
    }

    suspend fun setItemVersion(id: String, version: Int) {
        DataStoreManager.write(versionKey(id), version)
    }

    private fun versionKey(id: String): PrefKey<Int> {
        return PrefKey(intPreferencesKey(KEY_PREFIX + id), 0)
    }
}
