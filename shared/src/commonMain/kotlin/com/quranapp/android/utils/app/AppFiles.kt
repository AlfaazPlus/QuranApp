package com.quranapp.android.utils.app

import com.quranapp.android.platform.Platform
import okio.FileSystem
import okio.GzipSource
import okio.IOException
import okio.Path
import okio.buffer

object AppFiles {
    private const val SAVED_DATA_ROOT = "downloaded/saved_data"
    private const val LOGS_ROOT = "logs"

    private val files get() = Platform.files

    fun savedDir(name: String, vararg nested: String, create: Boolean = true): Path {
        val rel = relative(SAVED_DATA_ROOT, name, *nested)
        return files.resourceDirectory(rel, create)
    }

    fun savedFile(dirName: String, vararg relativeParts: String, createDirs: Boolean = true): Path {
        require(relativeParts.isNotEmpty())
        return files.resourceDirectory(
            savedParentRelative(dirName, relativeParts),
            create = createDirs
        ) / relativeParts.last()
    }

    private fun savedParentRelative(dirName: String, relativeParts: Array<out String>): String {
        val parentParts = ArrayList<String>(relativeParts.size + 1)
        parentParts.add(SAVED_DATA_ROOT)
        parentParts.add(dirName)
        for (index in 0 until relativeParts.lastIndex) {
            parentParts.add(relativeParts[index])
        }
        return parentParts.joinToString("/")
    }

    fun logDir(name: String): Path {
        return files.resourceDirectory(relative(LOGS_ROOT, name))
    }

    fun createFile(path: Path): Boolean {
        val fs = FileSystem.SYSTEM

        return try {
            if (fs.exists(path)) return true

            path.parent?.let { fs.createDirectories(it) }

            fs.sink(path, mustCreate = true).close()
            true
        } catch (_: IOException) {
            false
        }
    }

    fun readText(path: Path): String {
        return FileSystem.SYSTEM.source(path).buffer().use { source ->
            source.readUtf8()
        }
    }

    fun readTextGzipped(path: Path): String {
        return FileSystem.SYSTEM.source(path).buffer().use { source ->
            GzipSource(source).buffer().use { it.readUtf8() }
        }
    }

    fun writeText(path: Path, text: String) {
        path.parent?.let { FileSystem.SYSTEM.createDirectories(it) }

        FileSystem.SYSTEM.write(path) {
            writeUtf8(text)
        }
    }

    fun writeTextAtomic(path: Path, text: String) {
        val parent = path.parent
        parent?.let { FileSystem.SYSTEM.createDirectories(it) }

        val temp = if (parent != null) {
            parent / "${path.name}.tmp"
        } else {
            path
        }

        FileSystem.SYSTEM.write(temp) {
            writeUtf8(text)
        }

        if (temp != path) {
            move(temp, path)
        }
    }

    fun deleteRecursively(path: Path) {
        if (metadata(path) == null) return
        FileSystem.SYSTEM.deleteRecursively(path, mustExist = false)
    }

    fun delete(path: Path) {
        if (metadata(path) == null) return
        FileSystem.SYSTEM.delete(path, mustExist = false)
    }

    fun move(src: Path, dst: Path) {
        dst.parent?.let { FileSystem.SYSTEM.createDirectories(it) }

        try {
            FileSystem.SYSTEM.atomicMove(src, dst)
        } catch (e: Exception) {
            FileSystem.SYSTEM.copy(src, dst)
            delete(src)
        }
    }

    fun exists(path: Path): Boolean = metadata(path) != null

    fun isRegularFile(path: Path): Boolean = metadata(path)?.isRegularFile == true

    fun size(path: Path): Long = metadata(path)?.size ?: 0L

    fun treeSize(path: Path): Long {
        val meta = metadata(path) ?: return 0L

        if (meta.isRegularFile) return meta.size ?: 0L
        if (!meta.isDirectory) return 0L

        var total = 0L

        for (child in FileSystem.SYSTEM.listRecursively(path)) {
            val childMeta = metadata(child) ?: continue
            if (childMeta.isRegularFile) {
                total += childMeta.size ?: 0L
            }
        }

        return total
    }

    fun metadata(path: Path) = FileSystem.SYSTEM.metadataOrNull(path)

    private fun relative(vararg parts: String): String {
        return parts.filter { it.isNotEmpty() }.joinToString("/")
    }
}
