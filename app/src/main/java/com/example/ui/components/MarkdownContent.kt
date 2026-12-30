package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TealElectric

private sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Bullet(val text: String) : MarkdownBlock
    data class Numbered(val index: String, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class CodeFence(val language: String, val code: String) : MarkdownBlock
}

private fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val result = mutableListOf<MarkdownBlock>()
    val lines = raw.replace("\r\n", "\n").lines()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        when {
            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim().ifBlank { "code" }
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (codeLines.isNotEmpty()) {
                    result.add(MarkdownBlock.CodeFence(lang, codeLines.joinToString("\n")))
                }
            }
            trimmed.isEmpty() -> Unit
            trimmed.startsWith("### ") -> result.add(MarkdownBlock.Heading(3, trimmed.removePrefix("### ").trim()))
            trimmed.startsWith("## ") -> result.add(MarkdownBlock.Heading(2, trimmed.removePrefix("## ").trim()))
            trimmed.startsWith("# ") -> result.add(MarkdownBlock.Heading(1, trimmed.removePrefix("# ").trim()))
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                result.add(MarkdownBlock.Bullet(trimmed.drop(2).trim()))
            }
            Regex("^\\d+[.)]\\s+").containsMatchIn(trimmed) -> {
                val match = Regex("^(\\d+[.)])\\s+(.*)$").find(trimmed)
                if (match != null) {
                    result.add(MarkdownBlock.Numbered(match.groupValues[1], match.groupValues[2]))
                } else {
                    result.add(MarkdownBlock.Paragraph(trimmed))
                }
            }
            else -> {
                val paraLines = mutableListOf(trimmed)
                while (i + 1 < lines.size) {
                    val next = lines[i + 1].trim()
                    if (next.isEmpty() ||
                        next.startsWith("```") ||
                        next.startsWith("#") ||
                        next.startsWith("- ") ||
                        next.startsWith("* ") ||
                        next.startsWith("• ") ||
                        Regex("^\\d+[.)]\\s+").containsMatchIn(next)
                    ) break
                    paraLines.add(next)
                    i++
                }
                result.add(MarkdownBlock.Paragraph(paraLines.joinToString(" ")))
            }
        }
        i++
    }
    return result
}

private fun formatInlineMarkdown(
    text: String,
    codeBg: Color,
    codeColor: Color,
): AnnotatedString = buildAnnotatedString {
    var idx = 0
    while (idx < text.length) {
        when {
            text.startsWith("**", idx) -> {
                val end = text.indexOf("**", idx + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                    append(text.substring(idx + 2, end))
                    pop()
                    idx = end + 2
                } else {
                    append('*')
                    idx++
                }
            }
            text[idx] == '`' -> {
                val end = text.indexOf('`', idx + 1)
                if (end != -1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.5.sp,
                            color = codeColor,
                            background = codeBg,
                        )
                    )
                    append(" ${text.substring(idx + 1, end)} ")
                    pop()
                    idx = end + 1
                } else {
                    append('`')
                    idx++
                }
            }
            text[idx] == '*' -> {
                val end = text.indexOf('*', idx + 1)
                if (end != -1 && end > idx + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(idx + 1, end))
                    pop()
                    idx = end + 1
                } else {
                    append('*')
                    idx++
                }
            }
            else -> {
                append(text[idx])
                idx++
            }
        }
    }
}

@Composable
fun RichMarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    showInlineCodeBlocks: Boolean = false,
    onCopyCode: ((String) -> Unit)? = null,
    saveCodeLabel: String? = null,
    onSaveCode: ((title: String, lang: String, code: String) -> Unit)? = null,
    accentColor: Color = TealElectric,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val inlineCodeBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
    val inlineCodeColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = formatInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                        style = style,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.padding(top = if (block.level == 1) 6.dp else 4.dp),
                    )
                }

                is MarkdownBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, start = 2.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = formatInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            color = textColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Numbered -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = block.index,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .width(24.dp),
                        )
                        Text(
                            text = formatInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            color = textColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = textColor,
                    )
                }

                is MarkdownBlock.CodeFence -> {
                    if (showInlineCodeBlocks) {
                        Spacer(Modifier.height(2.dp))
                        CodeBlockCard(
                            title = "snippet.${block.language.lowercase().take(6)}",
                            language = block.language.replaceFirstChar { it.uppercaseChar() },
                            code = block.code,
                            onCopy = { onCopyCode?.invoke(block.code) },
                            saveLabel = saveCodeLabel,
                            onSave = onSaveCode?.let { cb ->
                                { cb("snippet.${block.language.lowercase().take(6)}", block.language, block.code) }
                            },
                            maxLinesVisible = 18,
                        )
                    }
                }
            }
        }
    }
}
