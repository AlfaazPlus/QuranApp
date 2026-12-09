package com.quranapp.android.components.homepage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quranapp.android.models.ReferenceVerseModel
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import com.quranapp.android.generated.resources.strLabelSurah
import com.quranapp.android.locale.LocalAppLocale
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.navigation.AppRoutes
import com.quranapp.android.platform.Platform
import com.quranapp.android.utils.reader.factory.ReaderFactory
import com.quranapp.android.utils.reader.recommended.Recommendation
import com.quranapp.android.utils.reader.recommended.RecommendationRef
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomeSectionRecommended(
    recommendations: List<Recommendation>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        recommendations.forEach { recommendation ->
            RecommendationCard(recommendation)
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: Recommendation
) {
    val appLocale = LocalAppLocale.current
    val resolvedChapterName by produceState<String?>(
        initialValue = null,
        recommendation,
        appLocale,
    ) {
        val quranRepository = DatabaseProvider.getQuranRepository()

        val ref = recommendation.reference
        if (ref is RecommendationRef.Chapter) {
            value = quranRepository.getChapterName(ref.number)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.medium)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable {
                when (val ref = recommendation.reference) {
                    is RecommendationRef.Chapter -> {
                        Platform.navigator.navigate(
                            AppRoute.Reader(ReaderFactory.chapter(ref.number))
                        )
                    }

                    is RecommendationRef.Verses -> {
                        val ranges = ref.spec.split(',')
                        val chapters = mutableSetOf<Int>()
                        val verseSpecs = mutableSetOf<String>()

                        ranges.forEach { rangeSpec ->
                            val trimmed = rangeSpec.trim()

                            val chapterNo = trimmed.split(':')[0].toIntOrNull() ?: 0
                            chapters.add(chapterNo)

                            verseSpecs.add(trimmed)
                        }

                        Platform.navigator.navigate(
                            AppRoute.Screen(
                                screen = AppRoutes.REFERENCE,
                                extras = ReferenceVerseModel(
                                    title = recommendation.title,
                                    desc = recommendation.description,
                                    chapters = chapters,
                                    verses = verseSpecs,
                                ).toExtras(),
                            )
                        )

                        return@clickable
                    }
                }
            }
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                resolvedChapterName?.let {
                    Text(
                        text = stringResource(Res.string.strLabelSurah, it),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }

                Text(
                    text = recommendation.title,
                    style = if (resolvedChapterName != null) MaterialTheme.typography.labelMedium
                    else MaterialTheme.typography.titleSmall,
                    fontWeight = if (resolvedChapterName != null) FontWeight.Medium else FontWeight.Bold,
                    color = if (resolvedChapterName != null) Color.White.copy(alpha = 0.8f) else Color.White
                )

                if (recommendation.description.isNotBlank()) {
                    Text(
                        text = recommendation.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            Icon(
                painter = painterResource(Res.drawable.dr_icon_chevron_right),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
