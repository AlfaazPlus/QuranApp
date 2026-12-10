package com.quranapp.android.components.quranicTopics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import coil3.compose.AsyncImage
import com.quranapp.android.api.resolveInventoryUrl
import com.quranapp.android.components.reader.dialogs.QuickReference
import com.quranapp.android.components.reader.dialogs.QuickReferenceData
import com.quranapp.android.extensions.bottomBorder
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.quran_wallpaper
import com.quranapp.android.navigation.AppRoute
import com.quranapp.android.platform.Platform
import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.screens.quranicTopics.QuranicTopicRoutes
import com.quranapp.android.screens.quranicTopics.topicsNavOptions
import com.quranapp.android.theme.alpha
import com.quranapp.android.theme.fontArabic
import com.quranapp.android.utils.app.Logger
import com.quranapp.android.utils.reader.factory.ReaderFactory
import com.quranapp.android.viewmodel.TopicNode
import com.quranapp.android.viewmodel.TopicsTree
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun TopicHeroCard(
    navController: NavController,
    topic: TopicNode,
    tree: TopicsTree,
    breadcrumbs: List<TopicNode>,
    visibleRelatedCount: Int,
) {
    val downloadSource = AppPreferences.observeEffectiveResourceDownloadProxy()
    var quickRefData by remember { mutableStateOf<QuickReferenceData?>(null) }

    val heroImageUrl = remember(topic.imageUrl, downloadSource) {
        topic.imageUrl?.let(::resolveInventoryUrl)
    }
    val fallbackPainter = painterResource(Res.drawable.quran_wallpaper)

    val kindLabel = topic.kindLabel()
    val typeLabel = topic.type.readableType()

    Box(Modifier.padding(bottom = 8.dp)) {
        Column(
            Modifier
                .background(colorScheme.surfaceContainer)
                .bottomBorder(1.dp, colorScheme.outlineVariant.alpha(0.55f)),
        ) {
            if (breadcrumbs.isNotEmpty()) {
                BreadcrumbTrail(
                    rootLabel = if (tree == TopicsTree.Ontology) "Ontology" else "Themes",
                    breadcrumbs = breadcrumbs,
                    currentTopic = topic,
                    onRootClick = {
                        navController.navigate(
                            if (tree == TopicsTree.Ontology) {
                                QuranicTopicRoutes.ONTOLOGY
                            } else {
                                QuranicTopicRoutes.THEMATIC
                            },
                            topicsNavOptions {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                            }
                        )
                    },
                    onBreadcrumbClick = { breadcrumb, index ->
                        navController.navigate(
                            QuranicTopicRoutes.topic(
                                tree = tree,
                                topicId = breadcrumb.id,
                                trail = breadcrumbs.take(index).map { it.id },
                            ),
                            topicsNavOptions()
                        )
                    },
                )
            }

            Surface(
                modifier = Modifier.padding(12.dp),
                shape = shapes.medium,
            ) {
                val imageModifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)

                if (heroImageUrl != null) {
                    AsyncImage(
                        model = heroImageUrl,
                        contentDescription = topic.title,
                        contentScale = ContentScale.Crop,
                        placeholder = fallbackPainter,
                        error = fallbackPainter,
                        fallback = fallbackPainter,
                        modifier = imageModifier,
                    )
                } else {
                    Image(
                        painter = fallbackPainter,
                        contentDescription = topic.title,
                        contentScale = ContentScale.Crop,
                        modifier = imageModifier,
                    )
                }
            }

            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TypePill(topic.kindLabel())

                    if (typeLabel != kindLabel) {
                        TypePill(typeLabel)
                    }
                }

                val description = topic.shortDescription ?: topic.description ?: ""

                if (description.isNotEmpty()) {
                    TopicDescriptionRichText(
                        description = description,
                        onTopicClick = { targetTopicId ->
                            navController.navigate(
                                QuranicTopicRoutes.topic(
                                    tree = tree,
                                    topicId = targetTopicId,
                                    trail = breadcrumbs.map { it.id } + topic.id,
                                )
                            )
                        },
                        onReferenceClick = { chapterNo, verses ->
                            quickRefData = QuickReferenceData(
                                slugs = emptySet(),
                                chapterNo = chapterNo,
                                verses = verses,
                            )
                        },
                    )
                }

                TopicStatsRow(
                    topic = topic,
                    visibleRelatedCount = visibleRelatedCount,
                )
            }
        }

        QuickReference(
            data = quickRefData,
            onOpenInReader = { chapterNo, range ->
                quickRefData = null
                Platform.navigator.navigate(
                    AppRoute.Reader(
                        ReaderFactory.verseRange(
                            chapterNo,
                            range.first,
                            range.last
                        )
                    )
                )
            },
            onClose = { quickRefData = null },
        )
    }
}

@Composable
private fun TopicDescriptionRichText(
    description: String,
    onTopicClick: (Int) -> Unit,
    onReferenceClick: (chapterNo: Int, verses: String) -> Unit,
) {
    val annotated = remember(description) {
        parseTopicDescription(
            input = description,
            onTopicClick = onTopicClick,
            onReferenceClick = onReferenceClick,
        )
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = colorScheme.onSurface,
        ),
    )
}

private data class OpenTag(
    val name: String,
    val pushedStyle: Boolean = false,
    val pushedLink: Boolean = false,
)

private fun parseTopicDescription(
    input: String,
    onTopicClick: (Int) -> Unit,
    onReferenceClick: (chapterNo: Int, verses: String) -> Unit,
): AnnotatedString {
    if (input.isEmpty()) return AnnotatedString("")
    return try {
        val builder = AnnotatedString.Builder()
        val stack = ArrayDeque<OpenTag>()
        var index = 0
        val length = input.length

        while (index < length) {
            val ch = input[index]
            if (ch == '<') {
                val closeIndex = input.indexOf('>', index + 1)
                if (closeIndex == -1) {
                    builder.append(ch)
                    index++
                    continue
                }

                val rawTag = input.substring(index + 1, closeIndex).trim()
                index = closeIndex + 1
                if (rawTag.isEmpty()) continue

                if (rawTag.startsWith("/")) {
                    val closeTag = rawTag.substring(1).trim().lowercase()
                    while (stack.isNotEmpty()) {
                        val open = stack.removeLast()
                        if (open.pushedStyle) builder.pop()
                        if (open.pushedLink) builder.pop()
                        if (open.name == closeTag) break
                    }
                    continue
                }

                val selfClosing = rawTag.endsWith("/")
                val tagContent = if (selfClosing) {
                    rawTag.dropLast(1).trim()
                } else {
                    rawTag
                }
                val spaceIndex = tagContent.indexOfFirst { it.isWhitespace() }
                val tagName = (if (spaceIndex == -1) tagContent else tagContent.substring(0, spaceIndex)).lowercase()

                var pushedStyle = false
                var pushedLink = false
                when (tagName) {
                    "b" -> {
                        builder.pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        pushedStyle = true
                    }

                    "ar" -> {
                        builder.pushStyle(SpanStyle(fontFamily = fontArabic))
                        pushedStyle = true
                    }

                    "topic" -> {
                        val topicId = extractAttribute(tagContent, "id")
                        if (!topicId.isNullOrBlank()) {
                            val topicInt = topicId.toIntOrNull()
                            builder.pushLink(
                                LinkAnnotation.Clickable(
                                    tag = "topic:$topicId",
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    ),
                                ) {
                                    if (topicInt != null) onTopicClick(topicInt)
                                }
                            )
                            pushedLink = true
                        }
                    }

                    "reference" -> {
                        val chapter = extractAttribute(tagContent, "chapter")
                        if (!chapter.isNullOrBlank()) {
                            val chapterInt = chapter.toIntOrNull()
                            val verses = extractAttribute(tagContent, "verses") ?: ""
                            builder.pushLink(
                                LinkAnnotation.Clickable(
                                    tag = "reference:$chapter|$verses",
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            textDecoration = TextDecoration.Underline,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    ),
                                ) {
                                    if (chapterInt != null) onReferenceClick(chapterInt, verses)
                                }
                            )
                            pushedLink = true
                        }
                    }
                }

                if (selfClosing) {
                    if (pushedStyle) builder.pop()
                    if (pushedLink) builder.pop()
                } else {
                    stack.addLast(OpenTag(name = tagName, pushedStyle = pushedStyle, pushedLink = pushedLink))
                }
            } else if (ch == '&') {
                val semiIndex = input.indexOf(';', index + 1)
                if (semiIndex != -1 && semiIndex - index <= 12) {
                    val decoded = decodeTopicEntity(input.substring(index + 1, semiIndex))
                    if (decoded != null) {
                        builder.append(decoded)
                        index = semiIndex + 1
                    } else {
                        builder.append(ch)
                        index++
                    }
                } else {
                    builder.append(ch)
                    index++
                }
            } else {
                val nextSpecial = findNextSpecial(input, index)
                builder.append(input, index, nextSpecial)
                index = nextSpecial
            }
        }

        while (stack.isNotEmpty()) {
            val open = stack.removeLast()
            if (open.pushedStyle) builder.pop()
            if (open.pushedLink) builder.pop()
        }

        builder.toAnnotatedString()
    } catch (e: Exception) {
        Logger.saveError(e, "parseTopicDescription")
        AnnotatedString(stripTagsFallback(input))
    }
}

private fun findNextSpecial(input: String, start: Int): Int {
    var i = start
    while (i < input.length) {
        val c = input[i]
        if (c == '<' || c == '&') return i
        i++
    }
    return i
}

private fun extractAttribute(tagContent: String, attrName: String): String? {
    val len = tagContent.length
    var i = 0
    // Skip the tag name once so valueless or unspaced attributes don't skip subsequent keys.
    while (i < len && !tagContent[i].isWhitespace()) i++

    while (i < len) {
        while (i < len && tagContent[i].isWhitespace()) i++
        if (i >= len) return null

        val nameStart = i
        while (i < len && tagContent[i] != '=' && !tagContent[i].isWhitespace()) i++
        val name = tagContent.substring(nameStart, i)
        if (name.isEmpty()) {
            i++
            continue
        }
        while (i < len && tagContent[i].isWhitespace()) i++
        if (i >= len) return null
        if (tagContent[i] != '=') continue
        i++
        while (i < len && tagContent[i].isWhitespace()) i++
        if (i >= len) return null

        val quote = tagContent[i]
        val value = if (quote == '"' || quote == '\'') {
            val valStart = i + 1
            val valEnd = tagContent.indexOf(quote, valStart)
            if (valEnd == -1) return null
            i = valEnd + 1
            tagContent.substring(valStart, valEnd)
        } else {
            val valStart = i
            while (i < len && !tagContent[i].isWhitespace()) i++
            tagContent.substring(valStart, i)
        }

        if (name.equals(attrName, ignoreCase = true)) {
            return unescapeAttribute(value)
        }
    }
    return null
}

private fun unescapeAttribute(value: String): String {
    if ('&' !in value) return value
    val out = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
        val c = value[i]
        if (c == '&') {
            val semi = value.indexOf(';', i + 1)
            if (semi != -1 && semi - i <= 12) {
                val decoded = decodeTopicEntity(value.substring(i + 1, semi))
                if (decoded != null) {
                    out.append(decoded)
                    i = semi + 1
                    continue
                }
            }
        }
        out.append(c)
        i++
    }
    return out.toString()
}

private fun decodeTopicEntity(entity: String): String? = when (entity) {
    "amp" -> "&"
    "lt" -> "<"
    "gt" -> ">"
    "quot" -> "\""
    "apos" -> "'"
    "nbsp" -> "\u00A0"
    else -> if (entity.startsWith("#")) {
        val code = if (entity.startsWith("#x") || entity.startsWith("#X")) {
            entity.substring(2).toIntOrNull(16)
        } else {
            entity.substring(1).toIntOrNull()
        }
        code?.takeIf { it in 0..Char.MAX_VALUE.code }?.toChar()?.toString()
    } else {
        null
    }
}

private fun stripTagsFallback(input: String): String {
    if (input.isEmpty()) return input
    val out = StringBuilder(input.length)
    var inTag = false
    input.forEach { ch ->
        when (ch) {
            '<' -> inTag = true
            '>' -> inTag = false
            else -> if (!inTag) out.append(ch)
        }
    }
    return out.toString()
}

@Composable
private fun TopicStatsRow(
    topic: TopicNode,
    visibleRelatedCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatTile(
            label = "Subtopics",
            value = topic.childCount.toString(),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            label = "Verses",
            value = topic.verseCount.toString(),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            label = "Related",
            value = visibleRelatedCount.toString(),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
