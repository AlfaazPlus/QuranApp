package com.quranapp.android.extensions

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quranapp.android.viewmodel.BookmarksViewModel
import com.quranapp.android.viewmodel.ChapterInfoViewModel
import com.quranapp.android.viewmodel.ChapterNavigatorViewModel
import com.quranapp.android.viewmodel.CollectionsViewModel
import com.quranapp.android.viewmodel.HomepageViewModel
import com.quranapp.android.viewmodel.QuranSearchViewModel
import com.quranapp.android.viewmodel.QuranicTopicsViewModel
import com.quranapp.android.viewmodel.ReadHistoryViewModel
import com.quranapp.android.viewmodel.ReaderIndexViewModel
import com.quranapp.android.viewmodel.ReaderProviderViewModel
import com.quranapp.android.viewmodel.ReaderViewModel
import com.quranapp.android.viewmodel.RecitationDownloadViewModel
import com.quranapp.android.viewmodel.RecitationPlayerViewModel
import com.quranapp.android.viewmodel.ReciterSelectorViewModel
import com.quranapp.android.viewmodel.ScriptsViewModel
import com.quranapp.android.viewmodel.TafsirReaderViewModel
import com.quranapp.android.viewmodel.TafsirViewModel
import com.quranapp.android.viewmodel.TranslationDownloadViewModel
import com.quranapp.android.viewmodel.TranslationViewModel
import com.quranapp.android.viewmodel.VotdViewModel
import com.quranapp.android.viewmodel.WbwAudioDownloadViewModel
import com.quranapp.android.viewmodel.WbwSettingsViewModel
import kotlin.reflect.KClass

object AppViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val vm: ViewModel = when (modelClass) {
            BookmarksViewModel::class -> BookmarksViewModel()
            ChapterInfoViewModel::class -> ChapterInfoViewModel()
            ChapterNavigatorViewModel::class -> ChapterNavigatorViewModel()
            CollectionsViewModel::class -> CollectionsViewModel()
            HomepageViewModel::class -> HomepageViewModel()
            QuranicTopicsViewModel::class -> QuranicTopicsViewModel()
            QuranSearchViewModel::class -> QuranSearchViewModel()
            ReaderIndexViewModel::class -> ReaderIndexViewModel()
            ReaderProviderViewModel::class -> ReaderProviderViewModel()
            ReaderViewModel::class -> ReaderViewModel()
            ReadHistoryViewModel::class -> ReadHistoryViewModel()
            RecitationDownloadViewModel::class -> RecitationDownloadViewModel()
            RecitationPlayerViewModel::class -> RecitationPlayerViewModel()
            ReciterSelectorViewModel::class -> ReciterSelectorViewModel()
            ScriptsViewModel::class -> ScriptsViewModel()
            TafsirReaderViewModel::class -> TafsirReaderViewModel()
            TafsirViewModel::class -> TafsirViewModel()
            TranslationDownloadViewModel::class -> TranslationDownloadViewModel()
            TranslationViewModel::class -> TranslationViewModel()
            VotdViewModel::class -> VotdViewModel()
            WbwAudioDownloadViewModel::class -> WbwAudioDownloadViewModel()
            WbwSettingsViewModel::class -> WbwSettingsViewModel()
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
        return vm as T
    }
}

@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
): VM = viewModel(key = key, factory = AppViewModelFactory)
