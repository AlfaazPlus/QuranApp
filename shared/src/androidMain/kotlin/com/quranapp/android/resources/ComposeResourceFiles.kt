package com.quranapp.android.resources

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import kotlinx.coroutines.runBlocking
import okio.Source
import okio.source
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.jetbrains.compose.resources.setResourceReaderAndroidContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Reads compose resources for Android APIs that still need a file, typeface, stream, or bitmap.
 * Font files are extracted once into the app cache and parsed typefaces are cached in memory by [FontResource].
 */
object ComposeResourceFiles {
    @Volatile
    private lateinit var appContext: Context
    private val fontFiles = ConcurrentHashMap<FontResource, File>()
    private val typefaces = ConcurrentHashMap<FontResource, Typeface>()
    private val fontWriteLock = Any()

    @OptIn(ExperimentalResourceApi::class)
    fun install(context: Context) {
        appContext = context.applicationContext ?: context
        setResourceReaderAndroidContext(appContext)
    }

    fun fontBytes(resource: FontResource): ByteArray = runBlocking {
        getFontResourceBytes(getSystemResourceEnvironment(), resource)
    }

    fun fontFile(resource: FontResource, @Suppress("UNUSED_PARAMETER") name: String = ""): File {
        fontFiles[resource]?.let { cached ->
            if (cached.exists() && cached.length() > 0L) return cached
        }

        synchronized(fontWriteLock) {
            fontFiles[resource]?.let { cached ->
                if (cached.exists() && cached.length() > 0L) return cached
            }

            val dir = File(appContext.cacheDir, "compose-fonts")
            val cacheName = "${resource.hashCode().toUInt().toString(16)}.ttf"
            val file = File(dir, cacheName)
            if (!file.exists() || file.length() == 0L) {
                val bytes = fontBytes(resource)
                dir.mkdirs()
                val tmp = File(dir, "$cacheName.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(file)) {
                    file.writeBytes(bytes)
                    tmp.delete()
                }
            }
            fontFiles[resource] = file
            return file
        }
    }

    fun fontSource(resource: FontResource, @Suppress("UNUSED_PARAMETER") name: String = ""): Source =
        ByteArrayInputStream(fontBytes(resource)).source()

    fun fontStream(resource: FontResource, @Suppress("UNUSED_PARAMETER") name: String = ""): InputStream =
        ByteArrayInputStream(fontBytes(resource))

    fun typeface(resource: FontResource, @Suppress("UNUSED_PARAMETER") name: String = ""): Typeface {
        return typefaces.getOrPut(resource) {
            Typeface.createFromFile(fontFile(resource))
        }
    }

    fun drawableBytes(resource: DrawableResource): ByteArray = runBlocking {
        getDrawableResourceBytes(getSystemResourceEnvironment(), resource)
    }

    fun drawableStream(resource: DrawableResource): InputStream =
        ByteArrayInputStream(drawableBytes(resource))

    fun drawableBitmap(resource: DrawableResource): Bitmap? {
        val bytes = drawableBytes(resource)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
}
