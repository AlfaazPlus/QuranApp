package com.quranapp.android.utils.app

import com.quranapp.android.api.models.AppUpdate

/**
 * Local-only helper for visually testing app update banners, the What's New sheet,
 * resource update chips, and the critical update dialog in any combination without
 * modifying remote JSON files.
 *
 * Set [enabled] to `true` (and choose [scenario]) while testing locally.
 */
object MockUpdateManager {
    data class ResourceCounts(
        val recitations: Int = 0,
        val translations: Int = 0,
        val wbw: Int = 0,
        val fonts: Int = 0,
    )

    enum class Scenario {
        AppAndResources,
        AppOnlyWithNotes,
        AppOnlyWithoutNotes,
        ResourcesOnly,
        CriticalWithNotes,
    }

    var enabled: Boolean = false
        get() = IS_DEBUG && field
    var scenario: Scenario = Scenario.AppAndResources

    fun mockUpdates(): List<AppUpdate>? {
        if (!IS_DEBUG || !enabled) return null

        val baseVersion = APP_VERSION_CODE.toLong()
        return when (scenario) {
            Scenario.AppAndResources,
            Scenario.AppOnlyWithNotes -> listOf(
                AppUpdate(
                    version = baseVersion + 2,
                    priority = UpdateManager.MAJOR,
                    versionName = "2026.12.20",
                    updateNotes = """
                        ## Highlights
                        - **Consolidated update banner** on Home screen
                        - Rich **Markdown** notes with images, links, and formatting
                        - Cleaner, calmer layout with less clutter

                        > Tap **Update** below to get the latest improvements.

                        ![QuranApp Banner](https://raw.githubusercontent.com/AlfaazPlus/QuranApp/master/fastlane/metadata/android/en-US/images/featureGraphic.png)

                        More details on [GitHub Releases](https://github.com/AlfaazPlus/QuranApp/releases).
                    """.trimIndent(),
                ),
                AppUpdate(
                    version = baseVersion + 1,
                    priority = UpdateManager.MINOR,
                    versionName = "2026.12.18",
                    updateNotes = """
                        - Reduced memory allocations during Mushaf scrolling
                        - Fixed minor audio sync edge cases
                        - General UI polish
                    """.trimIndent(),
                ),
            )

            Scenario.AppOnlyWithoutNotes -> listOf(
                AppUpdate(
                    version = baseVersion + 1,
                    priority = UpdateManager.MODERATE,
                    versionName = "2026.12.20",
                ),
            )

            Scenario.ResourcesOnly -> emptyList()

            Scenario.CriticalWithNotes -> listOf(
                AppUpdate(
                    version = baseVersion + 1,
                    priority = UpdateManager.CRITICAL,
                    versionName = "2026.12.20",
                    updateNotes = """
                        ## Why this update is required
                        - **Consolidated update banner** on Home screen
                        - Rich **Markdown** notes with images, links, and formatting
                        - Cleaner, calmer layout with less clutter

                        > Tap **Update** below to get the latest improvements.

                        ![QuranApp Banner](https://raw.githubusercontent.com/AlfaazPlus/QuranApp/master/fastlane/metadata/android/en-US/images/featureGraphic.png)

                        More details on [GitHub Releases](https://github.com/AlfaazPlus/QuranApp/releases).
                    """.trimIndent(),
                ),
            )
        }
    }

    fun mockResourceCounts(): ResourceCounts? {
        if (!IS_DEBUG || !enabled) return null

        return when (scenario) {
            Scenario.AppAndResources,
            Scenario.ResourcesOnly -> ResourceCounts(
                recitations = 2,
                translations = 1,
                wbw = 1,
                fonts = 1,
            )

            Scenario.AppOnlyWithNotes,
            Scenario.AppOnlyWithoutNotes,
            Scenario.CriticalWithNotes -> ResourceCounts()
        }
    }
}
