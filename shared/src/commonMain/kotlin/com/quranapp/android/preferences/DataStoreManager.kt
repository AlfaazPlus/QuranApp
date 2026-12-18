package com.quranapp.android.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quranapp.android.platform.platformSynchronized
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.Path

private const val DATASTORE_NAME = "app_preferences"

data class PrefKey<T>(
    val key: Preferences.Key<T>,
    val default: T,
)

class PrefResult(private val map: Map<PrefKey<*>, Any?>) {
    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: PrefKey<T>): T {
        return map[key] as T
    }

    fun toKey(): String {
        return map.values.joinToString("|") { it?.toString() ?: "" }
    }
}

object DataStoreManager {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val initLock = Any()
    private val cachedPreferences = MutableStateFlow<Preferences?>(null)
    @Volatile
    private lateinit var preferences: DataStore<Preferences>
    @Volatile
    private var initialLoadDeferred: CompletableDeferred<Preferences>? = null
    private var collectorStarted = false

    fun init(storageDirectory: Path) {
        initAsync(storageDirectory)
        awaitLoaded()
    }

    /**
     * Creates the DataStore and starts loading initial preferences on [Dispatchers.IO]
     * without blocking the calling thread.
     */
    fun initAsync(storageDirectory: Path) {
        val dataStore = platformSynchronized(initLock) {
            if (!::preferences.isInitialized) {
                val path = storageDirectory / "datastore" / "$DATASTORE_NAME.preferences_pb"
                preferences = PreferenceDataStoreFactory.createWithPath(
                    scope = scope,
                    produceFile = { path },
                )
            }

            preferences
        }

        val deferred = platformSynchronized(initLock) {
            if (cachedPreferences.value != null) return@platformSynchronized null

            initialLoadDeferred ?: CompletableDeferred<Preferences>().also {
                initialLoadDeferred = it
            }
        }

        platformSynchronized(initLock) {
            if (!collectorStarted) {
                collectorStarted = true

                scope.launch {
                    try {
                        dataStore.data.collect { prefs ->
                            cachedPreferences.value = prefs
                            deferred?.complete(prefs)
                        }
                    } catch (error: Throwable) {
                        deferred?.completeExceptionally(error)
                        throw error
                    }
                }
            }
        }
    }

    /**
     * Blocks only if the initial DataStore read has not completed yet.
     */
    fun awaitLoaded() {
        if (cachedPreferences.value != null) return
        val deferred = initialLoadDeferred ?: return
        val loaded = runBlocking { deferred.await() }
        cachedPreferences.compareAndSet(null, loaded)
    }

    /**
     * Suspends until the initial DataStore read has completed.
     */
    suspend fun awaitLoadedAsync() {
        if (cachedPreferences.value != null) return
        val deferred = initialLoadDeferred ?: return
        val loaded = deferred.await()
        cachedPreferences.compareAndSet(null, loaded)
    }

    private val dataFlow by lazy {
        cachedPreferences
            .filterNotNull()
            .distinctUntilChanged()
            .shareIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(5000),
                replay = 1,
            )
    }

    /**
     * Returns the most recently loaded value without blocking the caller. Until DataStore has
     * completed its first read, the supplied default is returned. Use [readFirst] when a
     * background operation must wait for the persisted value.
     */
    fun <T> read(prefKey: PrefKey<T>): T {
        return read(prefKey.key, prefKey.default)
    }

    /**
     * See [read]. This deliberately never performs disk I/O on the calling thread.
     */
    fun <T> read(key: Preferences.Key<T>, defaultValue: T): T {
        return cachedPreferences.value?.get(key) ?: defaultValue
    }

    suspend fun <T> readFirst(prefKey: PrefKey<T>): T {
        return readFirst(prefKey.key, prefKey.default)
    }

    suspend fun <T> readFirst(key: Preferences.Key<T>, defaultValue: T): T {
        val preferences = preferences.data.first()
        return preferences[key] ?: defaultValue
    }

    suspend fun <T> write(prefKey: PrefKey<T>, value: T) {
        write(prefKey.key, value)
    }

    suspend fun <T> write(key: Preferences.Key<T>, value: T) {
        preferences.edit { preferences ->
            preferences[key] = value
            cachedPreferences.value = preferences.toPreferences()
        }
    }

    /**
     * Single DataStore transaction — observers (e.g. [flowMultiple]) emit once with all keys updated.
     */
    suspend fun edit(transform: suspend MutablePreferences.() -> Unit) {
        preferences.edit { preferences ->
            preferences.transform()
            cachedPreferences.value = preferences.toPreferences()
        }
    }

    suspend fun <T> remove(prefKey: PrefKey<T>) {
        remove(prefKey.key)
    }

    suspend fun <T> remove(key: Preferences.Key<T>) {
        preferences.edit { preferences ->
            preferences.remove(key)
            cachedPreferences.value = preferences.toPreferences()
        }
    }

    suspend fun removeAll(vararg keys: Preferences.Key<*>) {
        preferences.edit { preferences ->
            keys.forEach {
                preferences.remove(it)
            }
            cachedPreferences.value = preferences.toPreferences()
        }
    }

    suspend fun <T> contains(key: Preferences.Key<T>): Boolean {
        val current = cachedPreferences.value ?: preferences.data.first()
        return current.contains(key)
    }

    @Composable
    fun <T> observe(prefKey: PrefKey<T>): T = observe(prefKey.key, prefKey.default)

    @Composable
    fun <T> observe(
        key: Preferences.Key<T>,
        defaultValue: T,
    ): T {
        val flow = remember(key) { flow(key, defaultValue) }
        val initialValue = remember(key) { read(key, defaultValue) }
        val value by flow.collectAsStateWithLifecycle(initialValue = initialValue)
        return value
    }

    fun <T> flow(prefKey: PrefKey<T>): Flow<T> {
        return flow(prefKey.key, prefKey.default)
    }

    fun <T> flow(
        key: Preferences.Key<T>,
        defaultValue: T,
    ): Flow<T> {
        return dataFlow
            .map { it[key] ?: defaultValue }
            .distinctUntilChanged()
    }

    fun flowMultiple(vararg keys: PrefKey<*>): Flow<PrefResult> {
        return dataFlow
            .map { preferences ->
                val map = keys.associateWith { prefKey ->
                    preferences[prefKey.key] ?: prefKey.default
                }
                PrefResult(map)
            }
            .distinctUntilChanged()
    }
}
