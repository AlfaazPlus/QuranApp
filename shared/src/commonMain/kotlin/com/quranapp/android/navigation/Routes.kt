package com.quranapp.android.navigation

import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.library
import com.quranapp.android.generated.resources.strLabelNavHome
import com.quranapp.android.generated.resources.strTitleQuran
import com.quranapp.android.utils.miscellenous.Keys
import org.jetbrains.compose.resources.StringResource

data class SingleArgRoute(private val route: String, private val argName: String) {
    operator fun invoke() = "$route/{$argName}"

    fun arg(arg: Any) = "$route/$arg"
}

data class MultiArgRoute(private val route: String, private val argNames: List<String>) {
    operator fun invoke() = "$route?${argNames.joinToString("&") { "$it={$it}" }}"

    fun args(vararg args: Any) = "$route?${
        argNames
            .zip(args)
            .joinToString("&") { "${it.first}=${it.second}" }
    }"
}

object MainRoutes {
    const val HOME = "home"
    const val READER_INDEX = "reader_index"
    const val LIBRARY = "library"
}

enum class HomeTab(
    val key: String,
    val route: String,
    val label: StringResource,
) {
    HOME("home", MainRoutes.HOME, Res.string.strLabelNavHome),
    QURAN("quran", MainRoutes.READER_INDEX, Res.string.strTitleQuran),
    LIBRARY("library", MainRoutes.LIBRARY, Res.string.library);

    companion object {
        val DEFAULT = HOME

        fun fromKey(key: String?): HomeTab {
            return entries.firstOrNull { it.key == key } ?: DEFAULT
        }
    }
}

object CollectionRoutes {
    const val HOME = "home"
    val DETAIL = SingleArgRoute("detail", Keys.COLLECTION_ID)
}
