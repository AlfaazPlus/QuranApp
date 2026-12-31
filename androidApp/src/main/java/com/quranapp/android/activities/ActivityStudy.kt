package com.quranapp.android.activities

import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.activities.base.BaseActivity
import com.quranapp.android.study.StudyCache
import com.quranapp.android.study.StudyEvidence
import com.quranapp.android.study.StudyException
import com.quranapp.android.study.StudySources
import com.quranapp.android.theme.QuranAppTheme

class ActivityStudy : BaseActivity() {
    override fun getLayoutResource() = 0

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onActivityInflated(activityView: View, savedInstanceState: Bundle?) {
        if (intent.getBooleanExtra("com.quranapp.android.study.SETTINGS", false)) {
            setContent { QuranAppTheme { com.quranapp.android.study.StudySettingsPanel(onDone = ::finish, modifier = Modifier.padding(top = 48.dp)) } }
            return
        }
        val chapter = intent.getIntExtra("com.quranapp.android.study.CHAPTER", 0)
        val verse = intent.getIntExtra("com.quranapp.android.study.VERSE", 0)
        if (chapter !in 1..114 || verse < 1) { finish(); return }
        val repository = StudySources(StudyCache.open(this))
        setContent {
            QuranAppTheme {
                var sources by remember { mutableStateOf<List<StudyEvidence>?>(null) }
                var error by remember { mutableStateOf<String?>(null) }
                var attempt by remember { mutableIntStateOf(0) }
                LaunchedEffect(attempt) {
                    error = null
                    try {
                        sources = repository.sources(chapter, verse)
                    } catch (e: StudyException) {
                        error = e.message ?: "Could not retrieve verse sources."
                    }
                }
                Scaffold(topBar = {
                    TopAppBar(title = { Text("Verse $chapter:$verse") }, navigationIcon = {
                        TextButton(onClick = { finish() }) { Text("Back") }
                    })
                }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (error != null) {
                            Text(error.orEmpty())
                            Button(onClick = { attempt++ }) { Text("Retry") }
                        } else if (sources == null) {
                            Text("Fetching verse sources…")
                            LinearProgressIndicator()
                        } else {
                            sources.orEmpty().forEachIndexed { index, evidence ->
                                Card {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("${index + 1}. ${evidence.editionLabel} · ${evidence.verseKey}", style = MaterialTheme.typography.titleSmall)
                                        Text(evidence.text)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
