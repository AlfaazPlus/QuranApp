import groovy.json.JsonGenerator
import groovy.json.JsonSlurper
import java.net.HttpURLConnection
import java.net.URI
import java.util.Properties

// inventory/fonts/available_fonts_info.json is the catalog source of truth.
// The APK copy includes every script so first launch and offline use do not need
// the network. `prebuilt` is derived from packaged atlas zips under
// composeResources/files/atlas/<scriptId>/. Preview images are cached under
// composeResources/files/fonts/previews/<scriptId>[_dark].webp (downloaded from
// preview_*_url when missing or when the URL changes).
val inventoryCatalog = rootProject.layout.projectDirectory.file(
    "inventory/fonts/available_fonts_info.json",
)
val packagedCatalog = layout.projectDirectory.file(
    "src/commonMain/composeResources/files/fonts/available_fonts_info.json",
)
val packagedAtlasDir = layout.projectDirectory.dir(
    "src/commonMain/composeResources/files/atlas",
)
val packagedPreviewsDir = layout.projectDirectory.dir(
    "src/commonMain/composeResources/files/fonts/previews",
)
val previewUrlsCacheFile = layout.buildDirectory.file(
    "tmp/packaged-fonts-catalog/preview-urls.properties",
)

fun resolvePreviewUrl(rawUrl: String): String =
    if (rawUrl.startsWith("ghraw://")) {
        "https://raw.githubusercontent.com/" + rawUrl.removePrefix("ghraw://").trimStart('/')
    } else {
        rawUrl
    }

fun downloadPreviewIfNeeded(
    cacheKey: String,
    rawUrl: String,
    targetFile: File,
    previousUrls: Properties,
    updatedUrls: Properties,
    logger: Logger,
) {
    if (rawUrl.isBlank()) return

    val previousUrl = previousUrls.getProperty(cacheKey)
    val hasCachedFile = targetFile.isFile && targetFile.length() > 0L

    if (hasCachedFile && (previousUrl == null || previousUrl == rawUrl)) {
        updatedUrls.setProperty(cacheKey, rawUrl)
        return
    }

    val resolvedUrl = resolvePreviewUrl(rawUrl)
    val tempFile = targetFile.resolveSibling("${targetFile.name}.tmp")
    targetFile.parentFile?.mkdirs()

    try {
        val connection = (URI(resolvedUrl).toURL().openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            instanceFollowRedirects = true
        }

        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }

            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } finally {
            connection.disconnect()
        }

        if (tempFile.length() <= 0L) {
            throw IllegalStateException("empty response")
        }

        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }

        updatedUrls.setProperty(cacheKey, rawUrl)
        logger.lifecycle("Cached font preview: ${targetFile.name} <- $resolvedUrl")
    } catch (e: Exception) {
        tempFile.delete()
        if (hasCachedFile) {
            logger.warn("Failed to refresh font preview $cacheKey ($resolvedUrl): ${e.message}; keeping cached copy")
            updatedUrls.setProperty(cacheKey, previousUrl ?: rawUrl)
        } else {
            logger.warn("Failed to download font preview $cacheKey ($resolvedUrl): ${e.message}")
        }
    }
}

val syncPackagedFontsCatalog = tasks.register("syncPackagedFontsCatalog") {
    inputs.file(inventoryCatalog).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(packagedAtlasDir).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(packagedPreviewsDir).withPathSensitivity(PathSensitivity.RELATIVE).optional()
    outputs.file(packagedCatalog)

    doLast {
        val inventoryFile = inventoryCatalog.asFile
        if (!inventoryFile.isFile) {
            throw GradleException("Missing fonts catalog: ${inventoryFile.path}")
        }

        val parsed = JsonSlurper().parse(inventoryFile) as? Map<*, *>
            ?: throw GradleException("Fonts catalog must be a JSON object: ${inventoryFile.path}")
        val fonts = parsed["fonts"] as? List<*>
            ?: throw GradleException("Fonts catalog must contain a fonts array")
        if (fonts.isEmpty()) {
            throw GradleException("Fonts catalog must contain at least one script")
        }

        val atlasRoot = packagedAtlasDir.asFile
        val packagedIds = LinkedHashSet<String>()
        if (atlasRoot.isDirectory) {
            atlasRoot.listFiles()?.forEach { scriptDir ->
                if (!scriptDir.isDirectory) return@forEach
                val hasZip = scriptDir.listFiles()?.any { file ->
                    file.isFile && file.name.endsWith(".zip", ignoreCase = true)
                } == true
                if (hasZip) packagedIds += scriptDir.name
            }
        }

        val previewsRoot = packagedPreviewsDir.asFile
        val urlsCacheFile = previewUrlsCacheFile.get().asFile
        val previousUrls = Properties().apply {
            if (urlsCacheFile.isFile) {
                urlsCacheFile.inputStream().use(::load)
            }
        }
        val updatedUrls = Properties()

        val seenIds = HashSet<String>()
        val manipulatedFonts = fonts.map { entry ->
            val font = (entry as? Map<*, *>)?.entries
                ?.associate { it.key.toString() to it.value }
                ?.toMutableMap()
                ?: throw GradleException("Each fonts catalog entry must be a JSON object")

            val id = font["id"]?.toString()?.trim().orEmpty()
            if (id.isEmpty()) {
                throw GradleException("Each fonts catalog entry must have a non-empty id")
            }
            if (!seenIds.add(id)) {
                throw GradleException("Duplicate fonts catalog id: $id")
            }

            val packaged = id in packagedIds
            if (font["prebuilt"] == true && !packaged) {
                throw GradleException(
                    "Catalog marks '$id' as prebuilt, but no atlas zip is packaged under " +
                            "composeResources/files/atlas/$id/",
                )
            }

            font["prebuilt"] = packaged

            val lightUrl = font["preview_light_url"]?.toString()?.trim().orEmpty()
            downloadPreviewIfNeeded(
                cacheKey = "${id}_light",
                rawUrl = lightUrl,
                targetFile = previewsRoot.resolve("$id.webp"),
                previousUrls = previousUrls,
                updatedUrls = updatedUrls,
                logger = logger,
            )

            val darkUrl = font["preview_dark_url"]?.toString()?.trim().orEmpty()
            downloadPreviewIfNeeded(
                cacheKey = "${id}_dark",
                rawUrl = darkUrl,
                targetFile = previewsRoot.resolve("${id}_dark.webp"),
                previousUrls = previousUrls,
                updatedUrls = updatedUrls,
                logger = logger,
            )

            font
        }

        if (packagedIds.any { it !in seenIds }) {
            val missing = packagedIds.filter { it !in seenIds }
            throw GradleException(
                "Packaged atlas scripts missing from inventory catalog: ${missing.joinToString()}",
            )
        }

        urlsCacheFile.parentFile?.mkdirs()
        urlsCacheFile.outputStream().use { updatedUrls.store(it, null) }

        val output = packagedCatalog.asFile
        output.parentFile.mkdirs()

        val generator = JsonGenerator.Options()
            .disableUnicodeEscaping()
            .build()
        output.writeText(generator.toJson(mapOf("fonts" to manipulatedFonts)) + "\n")
    }
}

tasks.configureEach {
    val isComposeResourceTask =
        name.contains("ComposeResources") ||
                name.startsWith("copyNonXmlValueResources") ||
                name.startsWith("prepareComposeResources") ||
                name.startsWith("convertXmlValueResources")

    if (isComposeResourceTask) {
        dependsOn(syncPackagedFontsCatalog)
    }
}
