import groovy.json.JsonSlurper

// i18n/config.json declares domains, inventory catalogs, and language aliases.
// Add a language by dropping {lang}.json files. Add an asset collection by
// creating i18n/<domain>/<collection>/ with those language files.
val i18nDir = rootProject.layout.projectDirectory.dir("i18n")
val i18nConfigFile = i18nDir.file("config.json")
val sourceComposeResourcesDir = layout.projectDirectory.dir("src/commonMain/composeResources")
val generatedAssetDir = layout.buildDirectory.dir("generated/i18n/assets")
val generatedComposeResourcesDir = layout.buildDirectory.dir("generated/composeResources/commonMain")
val assembleStamp = layout.buildDirectory.file("i18n/assembled.stamp")

private fun loadI18nConfig(): I18nConfig = loadI18nConfig(i18nConfigFile.asFile)

val assembleI18n = tasks.register("assembleI18n") {
    val config = loadI18nConfig()

    inputs.dir(i18nDir).withPathSensitivity(PathSensitivity.RELATIVE)
    config.inventoryCatalogs.forEach { catalog ->
        inputs.file(rootProject.layout.projectDirectory.file(catalog.file))
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }
    outputs.file(assembleStamp)
    outputs.dir(generatedAssetDir)

    doLast {
        assembleConfiguredI18n(writeCatalogs = true)
        val stamp = assembleStamp.get().asFile
        stamp.parentFile.mkdirs()
        stamp.writeText("assembled\n")
    }
}

val prepareI18nResources = tasks.register<Sync>("prepareI18nResources") {
    val config = loadI18nConfig()

    dependsOn(assembleI18n)
    dependsOn("syncPackagedFontsCatalog")
    from(sourceComposeResourcesDir) {
        config.assetDomains.forEach { domain ->
            exclude("${domain.output}/**/lang_*.json")
        }
    }
    from(generatedAssetDir)
    into(generatedComposeResourcesDir)
}

val checkI18n = tasks.register("checkI18n") {
    val config = loadI18nConfig()

    inputs.file(i18nConfigFile).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(i18nDir.dir(config.inventorySource)).withPathSensitivity(PathSensitivity.RELATIVE)
    config.inventoryCatalogs.forEach { catalog ->
        inputs.file(rootProject.layout.projectDirectory.file(catalog.file))
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }

    doLast {
        assembleConfiguredI18n(writeCatalogs = false)
    }
}

tasks.register("assembleInventoryCatalogTranslations") {
    dependsOn(assembleI18n)
}

tasks.register("checkInventoryCatalogTranslations") {
    dependsOn(checkI18n)
}

tasks.configureEach {
    val isComposeResourceTask =
        name.contains("ComposeResources") ||
            name.startsWith("copyNonXmlValueResources") ||
            name.startsWith("prepareComposeResources") ||
            name.startsWith("convertXmlValueResources")

    if (isComposeResourceTask) {
        dependsOn(prepareI18nResources)
    }
    if (name == "syncPackagedFontsCatalog") {
        dependsOn(assembleI18n)
    }
}

private fun assembleConfiguredI18n(writeCatalogs: Boolean) {
    val config = loadI18nConfig()
    val translations = loadCatalogTranslations(
        i18nDir.dir(config.inventorySource).asFile,
        config,
    )
    val stale = mutableListOf<String>()
    val usedKeys = linkedSetOf<String>()

    config.inventoryCatalogs.forEach { catalog ->
        assembleInventoryCatalog(
            rootProject.layout.projectDirectory.file(catalog.file).asFile,
            catalog,
            translations,
            config,
            usedKeys,
            writeCatalogs,
            stale,
        )
    }

    translations.requireKnownKeys(usedKeys)

    if (!writeCatalogs && stale.isNotEmpty()) {
        throw GradleException(
            "Generated inventory catalog translations are stale. Run ./gradlew :shared:assembleI18n " +
                "and commit the updated files:\n" +
                stale.joinToString("\n") { "  $it" },
        )
    }

    if (writeCatalogs) {
        assembleAssetDomains(config)
    }
}

private fun assembleInventoryCatalog(
    file: File,
    catalog: InventoryCatalog,
    translations: CatalogTranslations,
    config: I18nConfig,
    usedKeys: MutableSet<String>,
    write: Boolean,
    stale: MutableList<String>,
) {
    val root = readJsonObject(file)
    catalog.collections.forEach { collection ->
        assembleCollection(root, collection, translations, config, usedKeys, file)
    }
    writeOrCheckJson(file, root, write, stale)
}

private fun assembleCollection(
    parent: MutableMap<String, Any?>,
    collection: InventoryCollection,
    translations: CatalogTranslations,
    config: I18nConfig,
    usedKeys: MutableSet<String>,
    file: File,
) {
    val items = parent[collection.items] as? List<*>
        ?: throw GradleException("${file.path} must contain a ${collection.items} array")

    parent[collection.items] = items.map { entry ->
        val item = asMutableMap(entry, "Each ${collection.items} entry must be a JSON object")
        val id = requiredId(item, collection.items)
        val key = collection.keyPrefix + id
        usedKeys += key
        item["translations"] = translations.assembledMap(key, item["translations"], config)

        collection.children?.let { children ->
            assembleCollection(item, children, translations, config, usedKeys, file)
        }
        item
    }
}

private fun assembleAssetDomains(config: I18nConfig) {
    val outputRoot = generatedAssetDir.get().asFile
    outputRoot.deleteRecursively()

    config.assetDomains.forEach { domain ->
        val sourceRoot = i18nDir.dir(domain.id).asFile
        if (!sourceRoot.isDirectory) {
            throw GradleException("Missing i18n asset domain: ${sourceRoot.path}")
        }

        val collections = sourceRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedBy { it.name }
            .orEmpty()
        if (collections.isEmpty()) {
            throw GradleException("i18n asset domain '${domain.id}' has no collections")
        }

        collections.forEach { collectionDir ->
            assembleAssetCollection(domain, collectionDir, config, outputRoot)
        }
    }
}

private fun assembleAssetCollection(
    domain: AssetDomain,
    collectionDir: File,
    config: I18nConfig,
    outputRoot: File,
) {
    val englishFile = collectionDir.resolve("${config.defaultLanguage}.json")
    val english = readStringKeyedJson(englishFile)
    val outputDir = outputRoot.resolve(domain.output).resolve(collectionDir.name)

    languageFiles(collectionDir).forEach { langFile ->
        val lang = langFile.name.removeSuffix(".json")
        val translations = if (lang == config.defaultLanguage) {
            english
        } else {
            readStringKeyedJson(langFile)
        }
        translations.keys.forEach { key ->
            if (key !in english) {
                throw GradleException(
                    "Unknown ${domain.id}/${collectionDir.name} key '$key' in ${langFile.path}",
                )
            }
        }
        writeJson(outputDir.resolve("lang_$lang.json"), translations)
    }
}

private fun languageFiles(dir: File): List<File> {
    return dir.listFiles()
        ?.filter { it.isFile && it.extension == "json" }
        ?.sortedBy { it.name }
        .orEmpty()
}

private fun readJsonObject(file: File): MutableMap<String, Any?> {
    if (!file.isFile) {
        throw GradleException("Missing JSON file: ${file.path}")
    }

    val parsed = JsonSlurper().parse(file) as? Map<*, *>
        ?: throw GradleException("JSON file must be an object: ${file.path}")
    return asMutableMap(parsed, "JSON file must be an object: ${file.path}")
}

private fun readStringKeyedJson(file: File): LinkedHashMap<String, Any?> {
    return LinkedHashMap(readJsonObject(file))
}

private fun asMutableMap(value: Any?, error: String): MutableMap<String, Any?> {
    val map = value as? Map<*, *> ?: throw GradleException(error)
    return map.entries.associate { it.key.toString() to it.value }.toMutableMap()
}

private fun requiredId(entry: Map<String, Any?>, label: String): String {
    val id = entry["id"]?.toString()?.trim().orEmpty()
    if (id.isEmpty()) {
        throw GradleException("Each $label catalog entry must have a non-empty id")
    }
    return id
}

private fun writeJson(file: File, value: Any?) {
    val text = prettyJson(value) + "\n"
    if (file.isFile && file.readText() == text) {
        return
    }
    file.parentFile.mkdirs()
    file.writeText(text)
}

private fun writeOrCheckJson(
    file: File,
    value: Any?,
    write: Boolean,
    stale: MutableList<String>,
) {
    val text = prettyJson(value) + "\n"
    val current = if (file.isFile) file.readText() else ""
    if (current == text) {
        return
    }
    if (write) {
        writeJson(file, value)
    } else {
        stale += file.path
    }
}

private fun prettyJson(value: Any?, indent: Int = 0): String {
    val pad = "  ".repeat(indent)
    val childPad = "  ".repeat(indent + 1)

    return when (value) {
        null -> "null"
        is String -> jsonString(value)
        is Boolean, is Number -> value.toString()
        is Map<*, *> -> {
            if (value.isEmpty()) {
                "{}"
            } else {
                value.entries.joinToString(
                    separator = ",\n",
                    prefix = "{\n",
                    postfix = "\n$pad}",
                ) { (key, child) ->
                    "$childPad${jsonString(key.toString())}: ${prettyJson(child, indent + 1)}"
                }
            }
        }
        is Iterable<*> -> {
            val items = value.toList()
            if (items.isEmpty()) {
                "[]"
            } else {
                items.joinToString(
                    separator = ",\n",
                    prefix = "[\n",
                    postfix = "\n$pad]",
                ) { child ->
                    "$childPad${prettyJson(child, indent + 1)}"
                }
            }
        }
        else -> throw GradleException("Unsupported JSON value: ${value::class.java.name}")
    }
}

private fun jsonString(value: String): String {
    val out = StringBuilder(value.length + 2)
    out.append('"')
    value.forEach { ch ->
        when (ch) {
            '\\' -> out.append("\\\\")
            '"' -> out.append("\\\"")
            '\n' -> out.append("\\n")
            '\r' -> out.append("\\r")
            '\t' -> out.append("\\t")
            else -> out.append(ch)
        }
    }
    out.append('"')
    return out.toString()
}

private class I18nConfig(
    val defaultLanguage: String,
    val languageAliases: Map<String, List<String>>,
    val assetDomains: List<AssetDomain>,
    val inventorySource: String,
    val inventoryCatalogs: List<InventoryCatalog>,
)

private fun loadI18nConfig(file: File): I18nConfig {
    val root = readJsonObject(file)
    val defaultLanguage = root["defaultLanguage"]?.toString()?.trim().orEmpty()
    if (defaultLanguage.isEmpty()) {
        throw GradleException("i18n/config.json must set defaultLanguage")
    }

    val aliases = linkedMapOf<String, List<String>>()
    (root["languageAliases"] as? Map<*, *>)?.forEach { (rawLang, rawAliases) ->
        val lang = rawLang.toString()
        val values = (rawAliases as? List<*>)?.map { it.toString() }.orEmpty()
        aliases[lang] = values
    }

    val assetDomains = (root["assetDomains"] as? List<*>)?.map { entry ->
        val item = asMutableMap(entry, "Each asset domain must be a JSON object")
        val id = item["id"]?.toString()?.trim().orEmpty()
        val output = item["output"]?.toString()?.trim().orEmpty()
        if (id.isEmpty() || output.isEmpty()) {
            throw GradleException("Each asset domain needs id and output")
        }
        AssetDomain(id, output)
    }.orEmpty()

    val inventorySource = root["inventorySource"]?.toString()?.trim().orEmpty()
    if (inventorySource.isEmpty()) {
        throw GradleException("i18n/config.json must set inventorySource")
    }

    val inventoryCatalogs = (root["inventoryCatalogs"] as? List<*>)?.map { entry ->
        val item = asMutableMap(entry, "Each inventory catalog must be a JSON object")
        val path = item["file"]?.toString()?.trim().orEmpty()
        if (path.isEmpty()) {
            throw GradleException("Each inventory catalog needs a file path")
        }
        InventoryCatalog(path, readInventoryCollections(item["collections"]))
    }.orEmpty()

    return I18nConfig(
        defaultLanguage = defaultLanguage,
        languageAliases = aliases,
        assetDomains = assetDomains,
        inventorySource = inventorySource,
        inventoryCatalogs = inventoryCatalogs,
    )
}

private fun readInventoryCollections(value: Any?): List<InventoryCollection> {
    return (value as? List<*>)?.map { entry ->
        val item = asMutableMap(entry, "Each inventory collection must be a JSON object")
        val items = item["items"]?.toString()?.trim().orEmpty()
        val keyPrefix = item["keyPrefix"]?.toString()?.trim().orEmpty()
        if (items.isEmpty() || keyPrefix.isEmpty()) {
            throw GradleException("Each inventory collection needs items and keyPrefix")
        }
        val children = item["children"]?.let { child ->
            readInventoryCollections(listOf(child)).single()
        }
        InventoryCollection(items, keyPrefix, children)
    }.orEmpty()
}

private data class AssetDomain(
    val id: String,
    val output: String,
)

private data class InventoryCatalog(
    val file: String,
    val collections: List<InventoryCollection>,
)

private data class InventoryCollection(
    val items: String,
    val keyPrefix: String,
    val children: InventoryCollection?,
)

private class CatalogTranslations(
    private val byKey: Map<String, Map<String, String>>,
) {
    fun assembledMap(
        key: String,
        existing: Any?,
        config: I18nConfig,
    ): LinkedHashMap<String, String> {
        val english = byKey[key]?.get(config.defaultLanguage)?.takeIf { it.isNotBlank() }
            ?: throw GradleException(
                "Missing ${config.defaultLanguage} catalog string for '$key' in i18n/${config.inventorySource}",
            )

        val assembled = linkedMapOf<String, String>()
        val existingOrder = (existing as? Map<*, *>)?.keys?.map { it.toString() }.orEmpty()
        val langValues = linkedMapOf<String, String>()

        byKey[key].orEmpty().forEach { (lang, value) ->
            if (value.isNotBlank()) {
                langValues[lang] = value
            }
        }
        langValues[config.defaultLanguage] = english

        config.languageAliases.forEach { (lang, aliases) ->
            val value = langValues[lang] ?: aliases.firstNotNullOfOrNull { langValues[it] }
            if (value != null) {
                langValues.putIfAbsent(lang, value)
                aliases.forEach { alias -> langValues.putIfAbsent(alias, value) }
            }
        }

        existingOrder.forEach { lang ->
            langValues.remove(lang)?.let { assembled[lang] = it }
        }
        langValues.keys.sorted().forEach { lang ->
            langValues.remove(lang)?.let { assembled[lang] = it }
        }
        return assembled
    }

    fun requireKnownKeys(usedKeys: Set<String>) {
        val unknown = byKey.keys.filter { it !in usedKeys }
        if (unknown.isNotEmpty()) {
            throw GradleException(
                "i18n catalog strings do not match any configured catalog id: ${unknown.joinToString()}",
            )
        }
    }
}

private fun loadCatalogTranslations(catalogDir: File, config: I18nConfig): CatalogTranslations {
    if (!catalogDir.isDirectory) {
        throw GradleException("Missing catalog translations directory: ${catalogDir.path}")
    }

    val byKey = linkedMapOf<String, MutableMap<String, String>>()
    languageFiles(catalogDir).forEach { langFile ->
        val lang = langFile.name.removeSuffix(".json")
        val parsed = JsonSlurper().parse(langFile) as? Map<*, *>
            ?: throw GradleException("Catalog language file must be a JSON object: ${langFile.path}")

        parsed.forEach { (rawKey, rawValue) ->
            val key = rawKey.toString()
            val value = rawValue?.toString().orEmpty()
            val langs = byKey.getOrPut(key) { linkedMapOf() }
            langs[lang] = value
        }
    }

    if (byKey.isEmpty()) {
        throw GradleException("No catalog translation strings found under ${catalogDir.path}")
    }
    if (languageFiles(catalogDir).none { it.name == "${config.defaultLanguage}.json" }) {
        throw GradleException(
            "Missing ${config.defaultLanguage} catalog strings in ${catalogDir.path}",
        )
    }
    return CatalogTranslations(byKey)
}
