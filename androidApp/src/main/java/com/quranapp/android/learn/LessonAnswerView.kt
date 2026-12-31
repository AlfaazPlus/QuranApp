package com.quranapp.android.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/** The parts of a tutor answer. [number] is null for a plain bullet. */
internal sealed interface AnswerPart {
    data class Say(val text: String) : AnswerPart
    data class Step(val number: Int?, val text: String) : AnswerPart
    data class Try(val label: String, val text: String) : AnswerPart
}

private val stepLine = Regex("^(?:\\*\\*)?([0-9০-৯]{1,2})[.)।](?:\\*\\*)?\\s+(.+)$")
private val bulletLine = Regex("^[-*•]\\s+(.+)$")
private val tryLine = Regex("^\\**(Try this|এখন করুন)\\s*:?\\**\\s*:?\\s*(.*)$", RegexOption.IGNORE_CASE)

/** Reads the short format the tutor is asked for. Anything unexpected is kept as plain text, never dropped. */
internal fun answerParts(answer: String): List<AnswerPart> {
    val parts = mutableListOf<AnswerPart>()
    var joined = false
    for (raw in answer.lines()) {
        val line = raw.trim().trimStart('#', '>').trim()
        if (line.isEmpty() || line.all { it in "-*_" }) { joined = false; continue }
        val tryThis = tryLine.find(line)
        val step = stepLine.find(line)
        val bullet = bulletLine.find(line)
        val last = parts.lastOrNull()
        when {
            tryThis != null -> parts += AnswerPart.Try(tryThis.groupValues[1], tryThis.groupValues[2])
            step != null -> parts += AnswerPart.Step(step.groupValues[1].toInt(), step.groupValues[2])
            bullet != null -> parts += AnswerPart.Step(null, bullet.groupValues[1])
            // A label alone on its line takes the next line as its text.
            last is AnswerPart.Try && (joined || last.text.isEmpty()) -> parts[parts.lastIndex] = last.copy(text = "${last.text} $line".trim())
            joined && last is AnswerPart.Step -> parts[parts.lastIndex] = last.copy(text = "${last.text} $line")
            joined && last is AnswerPart.Say -> parts[parts.lastIndex] = AnswerPart.Say("${last.text} $line")
            else -> parts += AnswerPart.Say(line)
        }
        joined = true
    }
    return parts
}

/** Bold is the only inline style kept. Other marks are removed so they never show as symbols. */
internal fun answerText(text: String, arabicEm: Float): AnnotatedString = buildAnnotatedString {
    text.replace("`", "").split("**").forEachIndexed { i, piece ->
        val shown = annotateArabic(piece.replace(Regex("\\*(\\S(?:[^*]*\\S)?)\\*"), "$1"), arabicEm)
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(shown) } else append(shown)
    }
}

@Composable
private fun AnswerLine(text: String, modifier: Modifier = Modifier, style: TextStyle = typography.bodyLarge) =
    Text(answerText(text, inlineEm()), modifier, style = style.growingFor(text))

@Composable
internal fun LessonAnswerView(answer: String) {
    val bn = LocalBangla.current
    SelectionContainer {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            answerParts(answer).forEachIndexed { i, part ->
                when (part) {
                    is AnswerPart.Say -> AnswerLine(part.text, style = if (i == 0) typography.titleMedium else typography.bodyLarge)
                    // The number shares the baseline of the first line, however tall Arabic makes it.
                    is AnswerPart.Step -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.alignByBaseline().sizeIn(minWidth = 28.dp, minHeight = 28.dp).background(colorScheme.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(part.number?.let { number(it, bn) } ?: "•", Modifier.testTag("answer-number"), style = typography.labelLarge, color = colorScheme.onSecondaryContainer)
                        }
                        AnswerLine(part.text, Modifier.weight(1f).alignByBaseline())
                    }
                    is AnswerPart.Try -> Surface(Modifier.fillMaxWidth(), shape = shapes.medium, color = colorScheme.primaryContainer, contentColor = colorScheme.onPrimaryContainer) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(part.label, style = typography.labelLarge)
                            if (part.text.isNotEmpty()) AnswerLine(part.text)
                        }
                    }
                }
            }
        }
    }
}
