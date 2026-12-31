package com.quranapp.android.study

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.parseMarkdown
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

internal fun TextStyle.studyText() = copy(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    textDirection = TextDirection.Content,
)

/** Opens the source with the given id. Null where there is nothing to open. */
internal val LocalCite = staticCompositionLocalOf<((String) -> Unit)?> { null }

internal fun numberedCitations(content: String, order: List<String>, marker: SpanStyle, onCite: ((String) -> Unit)? = null): AnnotatedString = buildAnnotatedString {
    var start = 0
    for (match in StudyCitationVerifier.MARKER.findAll(content)) {
        append(content.substring(start, match.range.first))
        val index = order.indexOf(match.groupValues[1])
        val label = if (index >= 0) "[${index + 1}]" else "[?]"
        if (index >= 0 && onCite != null) {
            val id = order[index]
            val styles = TextLinkStyles(style = marker.copy(textDecoration = TextDecoration.Underline))
            withLink(LinkAnnotation.Clickable("source-${index + 1}", styles) { onCite(id) }) { append(label) }
        } else withStyle(marker) { append(label) }
        start = match.range.last + 1
    }
    append(content.substring(start))
}

internal fun studyAnnotator(
    order: List<String>, marker: SpanStyle, onCite: ((String) -> Unit)? = null,
) = markdownAnnotator { content, node ->
    // Adjacent citations can be parsed as a single full reference link.
    when (node.type) {
        MarkdownElementTypes.SHORT_REFERENCE_LINK, MarkdownElementTypes.FULL_REFERENCE_LINK -> {
            append(numberedCitations(content.substring(node.startOffset, node.endOffset), order, marker, onCite))
            true
        }
        MarkdownElementTypes.INLINE_LINK, MarkdownElementTypes.IMAGE -> {
            val link = node.findChildOfType(MarkdownElementTypes.INLINE_LINK) ?: node
            val label = link.findChildOfType(MarkdownElementTypes.LINK_TEXT)?.getTextInNode(content)?.toString().orEmpty()
            val visible = if (StudyCitationVerifier.MARKER.matches(label)) label else label.removeSurrounding("[", "]")
            append(numberedCitations(visible, order, marker, onCite))
            true
        }
        MarkdownElementTypes.AUTOLINK, GFMTokenTypes.GFM_AUTOLINK, MarkdownTokenTypes.EMAIL_AUTOLINK -> {
            append(content.substring(node.startOffset, node.endOffset))
            true
        }
        else -> false
    }
}

@Composable
internal fun StudyMarkdown(content: String, order: List<String>, style: TextStyle, marker: SpanStyle) {
    val cite = rememberUpdatedState(LocalCite.current)
    val linked = LocalCite.current != null
    val body = style.studyText()
    val heading = typography.titleMedium.studyText()
    val annotator = remember(order, marker, linked) {
        studyAnnotator(order, marker, if (linked) { id -> cite.value?.invoke(id) } else null)
    }
    // Parsed at once: parsing in the background makes text pop in after its box has opened.
    val parsed = remember(content) { parseMarkdown(content) }
    SelectionContainer {
        Markdown(
            state = parsed,
            modifier = Modifier.fillMaxWidth(),
            colors = markdownColor(text = LocalContentColor.current),
            typography = markdownTypography(
                h1 = typography.titleLarge.studyText(), h2 = heading, h3 = heading,
                h4 = heading, h5 = heading, h6 = heading,
                text = body, paragraph = body, ordered = body, bullet = body, list = body,
            ),
            padding = markdownPadding(block = 3.dp, listItemTop = 2.dp, listItemBottom = 2.dp),
            annotator = annotator,
            error = { Text(numberedCitations(content, order, marker), style = body) },
        )
    }
}
