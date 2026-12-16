package org.des.vesta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified

/**
 * Lightweight Markdown renderer for message bodies.
 *
 * Supported blocks: paragraphs, ATX headings, fenced code blocks, block quotes,
 * bullet/ordered lists and horizontal rules. Supported inline spans: bold,
 * italic, bold-italic, strikethrough, inline code, `[label](url)` links and
 * bare URLs.
 */
@Composable
fun MarkdownText(
    text: String,
    style: TextStyle,
    linkColor: Color,
    modifier: Modifier = Modifier,
    onLinkClick: (String) -> Unit
) {
    val blocks = remember(text) { parseMarkdown(text) }
    if (blocks.isEmpty()) return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (block in blocks) {
            MarkdownBlockContent(
                block = block,
                style = style,
                linkColor = linkColor,
                onLinkClick = onLinkClick
            )
        }
    }
}

@Composable
private fun MarkdownBlockContent(
    block: MarkdownBlock,
    style: TextStyle,
    linkColor: Color,
    onLinkClick: (String) -> Unit
) {
    when (block) {
        is MarkdownBlock.Paragraph -> InlineMarkdownText(
            text = block.text,
            style = style,
            linkColor = linkColor,
            onLinkClick = onLinkClick
        )

        is MarkdownBlock.Heading -> InlineMarkdownText(
            text = block.text,
            style = headingStyle(style, block.level),
            linkColor = linkColor,
            onLinkClick = onLinkClick
        )

        is MarkdownBlock.CodeBlock -> Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = block.code,
                style = style.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = style.fontSize * 0.9f
                ),
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .horizontalScroll(rememberScrollState())
            )
        }

        is MarkdownBlock.Quote -> Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (nested in block.blocks) {
                    MarkdownBlockContent(
                        block = nested,
                        style = style,
                        linkColor = linkColor,
                        onLinkClick = onLinkClick
                    )
                }
            }
        }

        is MarkdownBlock.BulletList -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (item in block.items) {
                Row {
                    Text("•", style = style, modifier = Modifier.width(18.dp))
                    InlineMarkdownText(
                        text = item,
                        style = style,
                        linkColor = linkColor,
                        onLinkClick = onLinkClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        is MarkdownBlock.OrderedList -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for ((offset, item) in block.items.withIndex()) {
                Row {
                    Text(
                        text = "${block.start + offset}.",
                        style = style,
                        modifier = Modifier.width(26.dp)
                    )
                    InlineMarkdownText(
                        text = item,
                        style = style,
                        linkColor = linkColor,
                        onLinkClick = onLinkClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        MarkdownBlock.Divider -> HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun InlineMarkdownText(
    text: String,
    style: TextStyle,
    linkColor: Color,
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val annotated = remember(text, linkColor, codeBackground) {
        buildMarkdownAnnotatedString(text, linkColor, codeBackground)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    BasicText(
        text = annotated,
        style = style,
        modifier = modifier.pointerInput(annotated) {
            detectTapGestures { position ->
                val result = layout ?: return@detectTapGestures
                val offset = result.getOffsetForPosition(position)
                annotated.getStringAnnotations("URL", offset, offset)
                    .firstOrNull()
                    ?.let { onLinkClick(it.item) }
            }
        },
        onTextLayout = { layout = it }
    )
}

private fun headingStyle(style: TextStyle, level: Int): TextStyle {
    val factor = when (level) {
        1 -> 1.6f
        2 -> 1.42f
        3 -> 1.26f
        4 -> 1.16f
        5 -> 1.1f
        else -> 1.05f
    }
    return style.copy(
        fontSize = style.fontSize * factor,
        lineHeight = if (style.lineHeight.isUnspecified) {
            style.lineHeight
        } else {
            style.lineHeight * factor
        },
        fontWeight = FontWeight.Bold
    )
}

// ---------------------------------------------------------------------------
// Block parsing
// ---------------------------------------------------------------------------

sealed interface MarkdownBlock {
    data class Paragraph(val text: String) : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class CodeBlock(val code: String, val language: String?) : MarkdownBlock
    data class Quote(val blocks: List<MarkdownBlock>) : MarkdownBlock
    data class BulletList(val items: List<String>) : MarkdownBlock
    data class OrderedList(val start: Int, val items: List<String>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

private val HeadingRegex = Regex("""^\s{0,3}(#{1,6})\s+(.*?)\s*#*\s*$""")
private val BulletRegex = Regex("""^\s{0,3}[-*+]\s+(.*)$""")
private val OrderedRegex = Regex("""^\s{0,3}(\d{1,9})[.)]\s+(.*)$""")
private val DividerRegex = Regex("""^\s{0,3}([-*_])(?:\s*\1){2,}\s*$""")

internal fun parseMarkdown(source: String): List<MarkdownBlock> {
    val normalized = source.replace("\r\n", "\n").replace('\r', '\n')
    return parseMarkdownLines(normalized.split('\n'))
}

private fun parseMarkdownLines(lines: List<String>): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    var index = 0

    while (index < lines.size) {
        val line = lines[index]
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            index++
            continue
        }

        val fence = fenceInfo(trimmed)
        if (fence != null) {
            val code = mutableListOf<String>()
            index++
            while (index < lines.size && !isClosingFence(lines[index].trim(), fence.first)) {
                code += lines[index]
                index++
            }
            if (index < lines.size) index++
            blocks += MarkdownBlock.CodeBlock(
                code = code.joinToString("\n"),
                language = fence.second
            )
            continue
        }

        val heading = HeadingRegex.matchEntire(line)
        if (heading != null) {
            blocks += MarkdownBlock.Heading(
                level = heading.groupValues[1].length,
                text = heading.groupValues[2]
            )
            index++
            continue
        }

        if (DividerRegex.matches(line)) {
            blocks += MarkdownBlock.Divider
            index++
            continue
        }

        if (trimmed.startsWith(">")) {
            val quoted = mutableListOf<String>()
            while (index < lines.size) {
                val current = lines[index].trimStart()
                if (!current.startsWith(">")) break
                quoted += current.removePrefix(">").removePrefix(" ")
                index++
            }
            blocks += MarkdownBlock.Quote(parseMarkdownLines(quoted))
            continue
        }

        val bullet = BulletRegex.matchEntire(line)
        if (bullet != null) {
            val items = mutableListOf<String>()
            while (index < lines.size) {
                val match = BulletRegex.matchEntire(lines[index]) ?: break
                val item = StringBuilder(match.groupValues[1])
                index++
                while (index < lines.size) {
                    val continuation = lines[index]
                    if (continuation.isBlank() ||
                        isBlockStart(continuation) ||
                        !continuation.startsWith("  ")
                    ) {
                        break
                    }
                    item.append('\n').append(continuation.trim())
                    index++
                }
                items += item.toString()
            }
            blocks += MarkdownBlock.BulletList(items)
            continue
        }

        val ordered = OrderedRegex.matchEntire(line)
        if (ordered != null) {
            val start = ordered.groupValues[1].toIntOrNull() ?: 1
            val items = mutableListOf<String>()
            while (index < lines.size) {
                val match = OrderedRegex.matchEntire(lines[index]) ?: break
                val item = StringBuilder(match.groupValues[2])
                index++
                while (index < lines.size) {
                    val continuation = lines[index]
                    if (continuation.isBlank() ||
                        isBlockStart(continuation) ||
                        !continuation.startsWith("  ")
                    ) {
                        break
                    }
                    item.append('\n').append(continuation.trim())
                    index++
                }
                items += item.toString()
            }
            blocks += MarkdownBlock.OrderedList(start = start, items = items)
            continue
        }

        val paragraph = mutableListOf<String>()
        while (index < lines.size) {
            val current = lines[index]
            if (isBlockStart(current)) break
            paragraph += current.trim()
            index++
        }
        if (paragraph.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paragraph.joinToString("\n"))
        }
    }

    return blocks
}

private fun isBlockStart(line: String): Boolean {
    val trimmed = line.trim()
    return trimmed.isEmpty() ||
        fenceInfo(trimmed) != null ||
        HeadingRegex.matches(line) ||
        DividerRegex.matches(line) ||
        trimmed.startsWith(">") ||
        BulletRegex.matches(line) ||
        OrderedRegex.matches(line)
}

private fun fenceInfo(trimmed: String): Pair<Char, String?>? {
    if (trimmed.length < 3) return null
    val marker = trimmed[0]
    if (marker != '`' && marker != '~') return null
    var count = 0
    while (count < trimmed.length && trimmed[count] == marker) count++
    if (count < 3) return null
    val language = trimmed.substring(count).trim().takeIf { it.isNotEmpty() }
    return marker to language
}

private fun isClosingFence(trimmed: String, marker: Char): Boolean =
    trimmed.length >= 3 && trimmed.all { it == marker }

// ---------------------------------------------------------------------------
// Inline parsing
// ---------------------------------------------------------------------------

private val MarkdownLinkRegex = Regex("""\[([^\]]*)]\(\s*([^)\s]+)\s*(?:"[^"]*")?\)""")
private val BareUrlRegex = Regex("""(?:https?://|www\.)[^\s<>()]+""", RegexOption.IGNORE_CASE)

internal fun buildMarkdownAnnotatedString(
    text: String,
    linkColor: Color,
    codeBackground: Color
): AnnotatedString = buildAnnotatedString {
    appendMarkdownInline(text, linkColor, codeBackground)
}

private fun AnnotatedString.Builder.appendMarkdownInline(
    text: String,
    linkColor: Color,
    codeBackground: Color
) {
    var index = 0
    while (index < text.length) {
        val char = text[index]

        if (char == '\\' && index + 1 < text.length) {
            append(text[index + 1])
            index += 2
            continue
        }

        if (char == '`') {
            val end = text.indexOf('`', index + 1)
            if (end > index + 1) {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)) {
                    append(text.substring(index + 1, end))
                }
                index = end + 1
            } else {
                append(char)
                index++
            }
            continue
        }

        if (text.startsWith("***", index) || text.startsWith("___", index)) {
            val delimiter = text.substring(index, index + 3)
            val end = text.indexOf(delimiter, index + 3)
            if (end > index + 3 && canClose(text, end)) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    appendMarkdownInline(text.substring(index + 3, end), linkColor, codeBackground)
                }
                index = end + 3
            } else {
                append(delimiter)
                index += 3
            }
            continue
        }

        if (text.startsWith("**", index) || text.startsWith("__", index)) {
            val delimiter = text.substring(index, index + 2)
            val end = text.indexOf(delimiter, index + 2)
            if (end > index + 2 && canClose(text, end) && canOpen(text, index, 2)) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    appendMarkdownInline(text.substring(index + 2, end), linkColor, codeBackground)
                }
                index = end + 2
            } else {
                append(delimiter)
                index += 2
            }
            continue
        }

        if (text.startsWith("~~", index)) {
            val end = text.indexOf("~~", index + 2)
            if (end > index + 2 && canClose(text, end) && canOpen(text, index, 2)) {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    appendMarkdownInline(text.substring(index + 2, end), linkColor, codeBackground)
                }
                index = end + 2
            } else {
                append("~~")
                index += 2
            }
            continue
        }

        if (char == '*' || char == '_') {
            val wordBefore = index > 0 && text[index - 1].isLetterOrDigit()
            if (char == '_' && wordBefore) {
                append(char)
                index++
                continue
            }
            val end = text.indexOf(char, index + 1)
            val wordAfter = end >= 0 && end + 1 < text.length && text[end + 1].isLetterOrDigit()
            if (end > index + 1 &&
                canOpen(text, index, 1) &&
                canClose(text, end) &&
                !(char == '_' && wordAfter)
            ) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    appendMarkdownInline(text.substring(index + 1, end), linkColor, codeBackground)
                }
                index = end + 1
            } else {
                append(char)
                index++
            }
            continue
        }

        if (char == '[') {
            val match = MarkdownLinkRegex.find(text, index)
            if (match != null && match.range.first == index) {
                val label = match.groupValues[1]
                val url = match.groupValues[2]
                pushStringAnnotation("URL", url)
                withStyle(linkStyle(linkColor)) {
                    appendMarkdownInline(label, linkColor, codeBackground)
                }
                pop()
                index = match.range.last + 1
                continue
            }
        }

        val urlMatch = BareUrlRegex.find(text, index)
        if (urlMatch != null && urlMatch.range.first == index) {
            var url = urlMatch.value
            while (url.isNotEmpty() && url.last() in ".,!?;:…") {
                url = url.dropLast(1)
            }
            while (url.endsWith(")") && url.count { it == '(' } < url.count { it == ')' }) {
                url = url.dropLast(1)
            }
            if (url.length > 4) {
                val fullUrl = if (url.startsWith("www.", ignoreCase = true)) "https://$url" else url
                pushStringAnnotation("URL", fullUrl)
                withStyle(linkStyle(linkColor)) { append(url) }
                pop()
                index += url.length
                continue
            }
        }

        append(char)
        index++
    }
}

private fun linkStyle(linkColor: Color): SpanStyle = SpanStyle(
    color = linkColor,
    textDecoration = TextDecoration.Underline,
    fontWeight = FontWeight.Medium
)

private fun canOpen(text: String, index: Int, length: Int): Boolean =
    index + length < text.length && !text[index + length].isWhitespace()

private fun canClose(text: String, end: Int): Boolean =
    end > 0 && !text[end - 1].isWhitespace()

// ---------------------------------------------------------------------------
// Plain text (chat list previews / notifications)
// ---------------------------------------------------------------------------

internal fun markdownToPlainText(source: String): String =
    parseMarkdown(source)
        .flatMap { it.plainText() }
        .joinToString(" ")
        .replace(Regex("""\s+"""), " ")
        .trim()

private fun MarkdownBlock.plainText(): List<String> = when (this) {
    is MarkdownBlock.Paragraph -> listOf(inlinePlainText(text))
    is MarkdownBlock.Heading -> listOf(inlinePlainText(text))
    is MarkdownBlock.CodeBlock -> listOf(code)
    is MarkdownBlock.Quote -> blocks.flatMap { it.plainText() }
    is MarkdownBlock.BulletList -> items.map { inlinePlainText(it) }
    is MarkdownBlock.OrderedList -> items.map { inlinePlainText(it) }
    MarkdownBlock.Divider -> emptyList()
}

private fun inlinePlainText(text: String): String =
    text.replace(MarkdownLinkRegex, "${'$'}1")
        .replace("***", "")
        .replace("**", "")
        .replace("__", "")
        .replace("~~", "")
        .replace("`", "")
        .replace(Regex("""(?<!\w)[*_]|[*_](?!\w)"""), "")
        .replace("\\", "")
        .replace('\n', ' ')
