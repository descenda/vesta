package org.des.vesta

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.des.vesta.ui.components.MarkdownBlock
import org.des.vesta.ui.components.buildMarkdownAnnotatedString
import org.des.vesta.ui.components.markdownToPlainText
import org.des.vesta.ui.components.messageBubbleMetricsFor
import org.des.vesta.ui.components.parseMarkdown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MarkdownTest {

    @Test
    fun parsesCommonBlocks() {
        val blocks = parseMarkdown(
            """
            # Title
            Hello **world**

            - one
            - two

            > quoted

            ```kotlin
            val x = 1
            ```
            """.trimIndent()
        )

        assertIs<MarkdownBlock.Heading>(blocks[0])
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)
        assertIs<MarkdownBlock.Paragraph>(blocks[1])
        assertIs<MarkdownBlock.BulletList>(blocks[2])
        assertEquals(listOf("one", "two"), (blocks[2] as MarkdownBlock.BulletList).items)
        assertIs<MarkdownBlock.Quote>(blocks[3])
        assertIs<MarkdownBlock.CodeBlock>(blocks[4])
        assertEquals("val x = 1", (blocks[4] as MarkdownBlock.CodeBlock).code)
    }

    @Test
    fun parsesInlineFormattingAndLinks() {
        val annotated = buildMarkdownAnnotatedString(
            text = "**bold** *italic* ~~gone~~ `code` [site](https://example.com)",
            linkColor = Color.Blue,
            codeBackground = Color.LightGray
        )

        assertTrue(annotated.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.item.textDecoration == TextDecoration.LineThrough })
        assertTrue(annotated.spanStyles.any { it.item.color == Color.Blue })
        assertEquals("https://example.com", annotated.getStringAnnotations("URL", 0, annotated.length).single().item)
    }

    @Test
    fun plainTextDropsMarkup() {
        assertEquals(
            "Hello world site",
            markdownToPlainText("**Hello** *world* [site](https://example.com)")
        )
    }

    @Test
    fun bubbleMetricsScaleWithPaneWidth() {
        val compact = messageBubbleMetricsFor(360.dp)
        val desktop = messageBubbleMetricsFor(780.dp)
        val wide = messageBubbleMetricsFor(1200.dp)

        assertEquals(16.sp, compact.bodyTextSize)
        assertEquals(20.sp, desktop.bodyTextSize)
        assertEquals(22.sp, wide.bodyTextSize)
        assertTrue(desktop.maxWidth > compact.maxWidth)
        assertTrue(wide.maxWidth > desktop.maxWidth)
    }
}
