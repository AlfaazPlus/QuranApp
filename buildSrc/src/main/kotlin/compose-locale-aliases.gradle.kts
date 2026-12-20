// Android API <= 34 reports legacy ISO 639-1 codes from Locale.getLanguage() ("in"/"iw"/"ji"),
// while Compose Multiplatform matches LanguageQualifier by exact string equality.
// Mirror compiled .cvr value files under their legacy ISO codes instead of duplicating XML in git
// or patching generated Kotlin accessors.
// Remove this plugin once minSdk >= 35, or once Compose Multiplatform handles legacy codes
// upstream (CMP-4197 / CMP-6614) and IndonesianLocaleResourcesTest passes without it.
tasks.configureEach {
    if (name != "convertXmlValueResourcesForCommonMain") return@configureEach

    doLast {
        val legacyLanguageAliases = mapOf(
            "values-id" to "values-in",
            "values-he" to "values-iw",
            "values-yi" to "values-ji",
        )

        var copiedCount = 0

        outputs.files.files.forEach { file ->
            if (!file.isFile) return@forEach

            val parentDir = file.parentFile ?: return@forEach
            val legacyDirName = legacyLanguageAliases[parentDir.name] ?: return@forEach
            val targetDir = parentDir.parentFile?.resolve(legacyDirName) ?: return@forEach

            targetDir.mkdirs()
            file.copyTo(targetDir.resolve(file.name), overwrite = true)
            copiedCount++
        }

        if (copiedCount == 0) {
            throw GradleException(
                "Expected legacy Compose resource value files (in/iw/ji) to be mirrored from " +
                        "convertXmlValueResourcesForCommonMain outputs, but none matched.",
            )
        }

        logger.lifecycle("Mirrored $copiedCount Compose resource value file(s) to legacy ISO codes (in/iw/ji)")
    }
}
