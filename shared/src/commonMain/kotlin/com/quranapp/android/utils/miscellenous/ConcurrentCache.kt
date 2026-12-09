import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ConcurrentCache<K, V>(
    private val maxSize: Int = DEFAULT_MAX_SIZE,
) {
    companion object {
        const val DEFAULT_MAX_SIZE = 256
    }

    private val cache = mutableMapOf<K, V>()
    private val mutex = Mutex()

    suspend fun get(key: K): V? = mutex.withLock {
        val value = cache.remove(key) ?: return null
        cache[key] = value
        value
    }

    suspend fun put(key: K, value: V): V? = mutex.withLock {
        val previous = cache.remove(key)

        cache[key] = value

        if (maxSize > 0) {
            while (cache.size > maxSize) {
                val eldestKey = cache.keys.firstOrNull() ?: break
                cache.remove(eldestKey)
            }
        }

        previous
    }

    suspend fun remove(key: K): V? = mutex.withLock {
        cache.remove(key)
    }

    suspend fun containsKey(key: K): Boolean = mutex.withLock {
        cache.containsKey(key)
    }

    suspend fun clear() = mutex.withLock {
        cache.clear()
    }

    suspend fun size(): Int = mutex.withLock {
        cache.size
    }

    suspend fun isEmpty(): Boolean = mutex.withLock {
        cache.isEmpty()
    }

    suspend fun entries(): List<Pair<K, V>> = mutex.withLock {
        cache.map { (key, value) -> key to value }
    }

    suspend fun keys(): List<K> = mutex.withLock {
        cache.keys.toList()
    }

    suspend fun values(): List<V> = mutex.withLock {
        cache.values.toList()
    }
}
