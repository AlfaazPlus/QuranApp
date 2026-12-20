package com.quranapp.android.db.quran

import com.quranapp.android.db.ExternalQuranDatabase
import com.quranapp.android.db.entities.quran.ScriptKeyEntity
import com.quranapp.android.utils.reader.FontsManifestManager
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

/**
 * Auto-assigns compact integer keys for [script_id] + variant.
 * Word rows use an empty variant; mushaf maps use the layout variant.
 *
 * Reader queries hit the in-memory resolved ids. SQLite is used only on a miss
 * or after an import invalidates the mushaf cache.
 */
class ScriptRegistry(
    private val db: ExternalQuranDatabase,
) {
    private val lock = Mutex()
    private val keys = HashMap<String, Int>(16)
    private val wordKeyByScript = HashMap<String, Int>(8)
    private val mushafIdByLayout = HashMap<String, Int>(8)
    private val wordsPresent = HashMap<Int, Boolean>(8)
    private val mapsPresent = HashMap<Int, Boolean>(8)
    private var keysLoaded = false

    @Volatile
    private var lastWord: CachedId? = null

    @Volatile
    private var lastMushaf: CachedId? = null

    suspend fun preload() {
        val rows = db.scriptKeyDao().getAll()

        lock.withLock {
            keys.clear()
            wordKeyByScript.clear()
            mushafIdByLayout.clear()
            wordsPresent.clear()
            mapsPresent.clear()
            for (row in rows) {
                keys[cacheKey(row.scriptId, row.variant)] = row.scriptKey
            }
            keysLoaded = true
        }

        lastWord = null
        lastMushaf = null
    }

    suspend fun wordKey(scriptId: String, create: Boolean): Int? {
        if (scriptId.isEmpty()) return null

        if (!create) {
            lastWord?.let { cached ->
                if (cached.key == scriptId) return cached.id
            }

            lock.withLock { wordKeyByScript[scriptId] }?.let { cached ->
                rememberWordKey(scriptId, cached)
                return cached
            }
        }

        val resolved = key(
            scriptId = FontsManifestManager.wordScriptId(scriptId),
            variant = "",
            create = create,
        ) ?: return null

        if (!create) {
            lock.withLock { wordKeyByScript[scriptId] = resolved }
            rememberWordKey(scriptId, resolved)
        }

        return resolved
    }

    suspend fun ensureMushafId(scriptId: String, variant: String?): Int? =
        key(scriptId, variant.orEmpty(), create = true)

    suspend fun mushafId(scriptId: String, variant: String?, create: Boolean = false): Int? {
        if (scriptId.isEmpty()) return null
        return mushafIdForLayoutKey(layoutKey(scriptId, variant), create)
    }

    suspend fun mushafIdForLayoutKey(layoutKey: String, create: Boolean = false): Int? {
        if (layoutKey.isEmpty()) return null

        if (!create) {
            lastMushaf?.let { cached ->
                if (cached.key == layoutKey) return cached.id
            }

            lock.withLock { mushafIdByLayout[layoutKey] }?.let { cached ->
                rememberMushafId(layoutKey, cached)
                return cached
            }
        }

        val scriptId = layoutKey.substringBefore(':')
        val variant = if (':' in layoutKey) layoutKey.substringAfter(':') else ""
        val resolved = resolveMushafId(scriptId, variant, create) ?: return null

        if (!create) {
            lock.withLock { mushafIdByLayout[layoutKey] = resolved }
            rememberMushafId(layoutKey, resolved)
        }

        return resolved
    }

    suspend fun hasWords(scriptId: String): Boolean {
        val key = wordKey(scriptId, create = false) ?: return false

        lock.withLock { wordsPresent[key] }?.let { return it }

        val present = db.ayahWordDao().hasWords(key)
        
        lock.withLock { wordsPresent[key] = present }
        
        return present
    }

    suspend fun hasMap(scriptId: String, variant: String? = null): Boolean =
        mushafId(scriptId, variant, create = false) != null

    suspend fun hasExactMap(scriptId: String, variant: String? = null): Boolean {
        val existing = key(scriptId, variant.orEmpty(), create = false) ?: return false

        lock.withLock { mapsPresent[existing] }?.let { return it }

        val present = db.mushafDao().hasMap(existing)
        
        lock.withLock { mapsPresent[existing] = present }
        
        return present
    }

    suspend fun hasAnyMap(scriptId: String): Boolean {
        if (hasMap(scriptId)) return true

        val variants = FontsManifestManager.getCachedFontInfo(scriptId)?.variants.orEmpty()
        for (variant in variants) {
            if (hasMap(scriptId, variant.id)) return true
        }

        return false
    }

    suspend fun invalidateWordPresence() {
        lock.withLock { wordsPresent.clear() }
    }

    suspend fun invalidateMushafCache() {
        lock.withLock {
            mushafIdByLayout.clear()
            mapsPresent.clear()
        }
        lastMushaf = null
    }

    suspend fun invalidateLookupCaches() {
        lock.withLock {
            wordKeyByScript.clear()
            mushafIdByLayout.clear()
            wordsPresent.clear()
            mapsPresent.clear()
        }
        lastWord = null
        lastMushaf = null
    }

    private suspend fun resolveMushafId(
        scriptId: String,
        variant: String,
        create: Boolean,
    ): Int? {
        existingMapKey(scriptId, variant)?.let { return it }

        if (variant.isNotEmpty()) {
            existingMapKey(scriptId, variant = "")?.let { return it }
        } else {
            // Variant packs ship maps under variant ids. A blank stored variant
            // still needs a layout when the legacy default map was never copied.
            val variants = FontsManifestManager.getCachedFontInfo(scriptId)?.variants.orEmpty()
            for (entry in variants) {
                existingMapKey(scriptId, entry.id)?.let { return it }
            }
        }

        val parentId = FontsManifestManager.wordScriptId(scriptId)
        if (parentId != scriptId) {
            existingMapKey(parentId, variant)?.let { return it }
            if (variant.isNotEmpty()) {
                existingMapKey(parentId, variant = "")?.let { return it }
            } else {
                val variants = FontsManifestManager.getCachedFontInfo(parentId)?.variants.orEmpty()
                for (entry in variants) {
                    existingMapKey(parentId, entry.id)?.let { return it }
                }
            }
        }

        return if (create) key(scriptId, variant, create = true) else null
    }

    private suspend fun existingMapKey(scriptId: String, variant: String): Int? {
        val existing = key(scriptId, variant, create = false) ?: return null
        lock.withLock { mapsPresent[existing] }?.let { present ->
            return existing.takeIf { present }
        }

        val present = db.mushafDao().hasMap(existing)
        lock.withLock { mapsPresent[existing] = present }
        return existing.takeIf { present }
    }

    private suspend fun key(scriptId: String, variant: String, create: Boolean): Int? {
        if (scriptId.isEmpty()) return null

        val cacheKey = cacheKey(scriptId, variant)

        lock.withLock {
            keys[cacheKey]?.let { return it }
        }

        if (!keysLoaded) preload()

        var loaded = false
        lock.withLock {
            loaded = keysLoaded
            keys[cacheKey]?.let { return it }
        }

        if (loaded && !create) return null

        val dao = db.scriptKeyDao()
        dao.getKey(scriptId, variant)?.let { existing ->
            lock.withLock { keys[cacheKey] = existing }
            return existing
        }

        if (!create) return null

        dao.insertIgnore(ScriptKeyEntity(scriptId = scriptId, variant = variant))
        val created = dao.getKey(scriptId, variant) ?: return null
        lock.withLock { keys[cacheKey] = created }
        return created
    }

    private fun rememberWordKey(scriptId: String, key: Int) {
        lastWord = CachedId(scriptId, key)
    }

    private fun rememberMushafId(layoutKey: String, mushafId: Int) {
        lastMushaf = CachedId(layoutKey, mushafId)
    }

    private class CachedId(
        val key: String,
        val id: Int,
    )

    private fun cacheKey(scriptId: String, variant: String): String =
        if (variant.isEmpty()) scriptId else "$scriptId\u0000$variant"

    private fun layoutKey(scriptId: String, variant: String?): String {
        val resolved = variant?.takeIf { it.isNotEmpty() } ?: return scriptId
        return "$scriptId:$resolved"
    }
}
