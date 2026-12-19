package com.quranapp.android.locale

import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.strTitleAppLanguage
import org.jetbrains.compose.resources.DensityQualifier
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.LanguageQualifier
import org.jetbrains.compose.resources.RegionQualifier
import org.jetbrains.compose.resources.Resource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.ResourceItem
import org.jetbrains.compose.resources.ScriptQualifier
import org.jetbrains.compose.resources.ThemeQualifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression guard for the `compose-locale-aliases` buildSrc plugin (CMP-4197 / CMP-6614).
 *
 * Ensures Compose resolves Indonesian uniquely for both modern `"id"` (Android 15+) and legacy
 * `"in"` (Android <= 14). Also catches the ambiguous multi-match crash if a future Compose
 * version normalizes `"in"` <-> `"id"` internally while both directories still exist.
 */
@OptIn(InternalResourceApi::class)
class IndonesianLocaleResourcesTest {

    @Test
    fun `indonesian string resource resolves uniquely for both id and legacy in qualifiers`() {
        val resource = Res.string.strTitleAppLanguage
        val idItem = resolveItem(resource, "id")
        val inItem = resolveItem(resource, "in")

        val idPath = idItem.reflectField<String>("path")
        val inPath = inItem.reflectField<String>("path")
        val idSize = idItem.reflectField<Long>("size")
        val inSize = inItem.reflectField<Long>("size")

        assertTrue(
            "Expected 'id' to resolve to a localized Indonesian resource, got: $idPath",
            idPath.contains("values-id/") || idPath.contains("values-in/"),
        )
        assertTrue(
            "Expected legacy 'in' to resolve to a localized Indonesian resource, got: $inPath",
            inPath.contains("values-id/") || inPath.contains("values-in/"),
        )
        assertEquals(idSize, inSize)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> Any.reflectField(name: String): T =
        javaClass.getDeclaredField(name).apply { isAccessible = true }.get(this) as T

    private fun resolveItem(resource: Resource, language: String): ResourceItem {
        val envCtor = ResourceEnvironment::class.java.getDeclaredConstructor(
            LanguageQualifier::class.java,
            ScriptQualifier::class.java,
            RegionQualifier::class.java,
            ThemeQualifier::class.java,
            DensityQualifier::class.java,
        ).apply { isAccessible = true }

        val env = envCtor.newInstance(
            LanguageQualifier(language),
            ScriptQualifier(""),
            RegionQualifier(""),
            ThemeQualifier.LIGHT,
            DensityQualifier.MDPI,
        )

        val method = Class.forName("org.jetbrains.compose.resources.ResourceEnvironmentKt")
            .getDeclaredMethod(
                "getResourceItemByEnvironment",
                Resource::class.java,
                ResourceEnvironment::class.java,
            ).apply { isAccessible = true }

        return method.invoke(null, resource, env) as ResourceItem
    }
}
