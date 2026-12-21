import groovy.json.JsonGenerator
import groovy.json.JsonSlurper

// inventory/fonts/available_fonts_info.json is the catalog metadata source of truth.
// Display names come from i18n/catalog/*.json and are assembled into that JSON first.
// The APK copy includes every script so first launch and offline use do not need
// the network. `prebuilt` is derived from packaged atlas zips under
// composeResources/files/atlas/<scriptId>/.
val inventoryCatalog = rootProject.layout.projectDirectory.file(
    "inventory/fonts/available_fonts_info.json",
)
val packagedCatalog = layout.projectDirectory.file(
    "src/commonMain/composeResources/files/fonts/available_fonts_info.json",
)
val packagedAtlasDir = layout.projectDirectory.dir(
    "src/commonMain/composeResources/files/atlas",
)

val syncPackagedFontsCatalog = tasks.register("syncPackagedFontsCatalog") {
    inputs.file(inventoryCatalog).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(packagedAtlasDir).withPathSensitivity(PathSensitivity.RELATIVE)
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
            font
        }

        if (packagedIds.any { it !in seenIds }) {
            val missing = packagedIds.filter { it !in seenIds }
            throw GradleException(
                "Packaged atlas scripts missing from inventory catalog: ${missing.joinToString()}",
            )
        }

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
