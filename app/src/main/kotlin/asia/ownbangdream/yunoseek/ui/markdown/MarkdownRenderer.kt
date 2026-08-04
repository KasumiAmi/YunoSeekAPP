package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Main Markdown renderer. Parses [content] into [MdBlock]s via [MarkdownParser] and renders
 * each block as Compose components using [inlineToAnnotatedString] for inlines, [CodeBlock]
 * for fenced code, and [MathWebView] for block-level LaTeX.
 */
@Composable
fun MarkdownRenderer(
    content: String,
    modifier: Modifier = Modifier,
    style: MarkdownStyle = rememberMarkdownStyle()
) {
    val blocks = remember(content) { MarkdownParser().parse(content) }
    Column(modifier = modifier.fillMaxWidth()) {
        blocks.forEachIndexed { index, block ->
            key(index) {
                RenderBlock(block, style)
            }
            if (index < blocks.lastIndex) {
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun RenderBlock(block: MdBlock, style: MarkdownStyle) {
    when (block) {
        is MdBlock.Paragraph -> RenderParagraph(block, style)
        is MdBlock.Heading -> RenderHeading(block, style)
        is MdBlock.BulletList -> RenderBulletList(block, style)
        is MdBlock.OrderedList -> RenderOrderedList(block, style)
        is MdBlock.Quote -> RenderQuote(block, style)
        is MdBlock.CodeBlock -> CodeBlock(block.code, block.language, style)
        is MdBlock.Table -> RenderTable(block, style)
        is MdBlock.ThematicBreak -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(style.mutedColor.copy(alpha = 0.3f))
            )
        }
        is MdBlock.MathBlock -> {
            MathWebView(
                latex = block.latex,
                inline = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
        is MdBlock.HtmlBlock -> {
            Text(
                text = block.html,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = style.codeFontSize,
                    color = style.mutedColor
                )
            )
        }
    }
}

@Composable
private fun RenderParagraph(block: MdBlock.Paragraph, style: MarkdownStyle) {
    if (containsMath(block.inlines)) {
        InlineMathWebView(
            inlines = block.inlines,
            style = style,
            modifier = Modifier.fillMaxWidth()
        )
        return
    }

    val annotated = inlineToAnnotatedString(block.inlines, style)
    val uriHandler = LocalUriHandler.current
    ClickableText(
        text = annotated,
        style = TextStyle(
            color = style.textColor,
            fontSize = style.fontSize,
            lineHeight = style.lineHeight
        ),
        onClick = { offset ->
            annotated.getStringAnnotations("URL", offset, offset)
                .firstOrNull()?.let { uriHandler.openUri(it.item) }
        }
    )
}

@Composable
private fun RenderHeading(block: MdBlock.Heading, style: MarkdownStyle) {
    val headingSize = when (block.level) {
        1 -> style.h1Size
        2 -> style.h2Size
        3 -> style.h3Size
        else -> style.h4Size
    }
    if (containsMath(block.inlines)) {
        InlineMathWebView(
            inlines = block.inlines,
            style = style.copy(fontSize = headingSize),
            modifier = Modifier.fillMaxWidth(),
            bold = true
        )
    } else {
        Text(
            text = inlineToAnnotatedString(block.inlines, style),
            style = TextStyle(
                fontSize = headingSize,
                fontWeight = FontWeight.Bold,
                color = style.textColor
            )
        )
    }
}

@Composable
private fun RenderBulletList(block: MdBlock.BulletList, style: MarkdownStyle) {
    Column {
        block.items.forEachIndexed { index, item ->
            key(index) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "•  ",
                        style = TextStyle(color = style.textColor, fontSize = style.fontSize)
                    )
                    if (containsMath(item)) {
                        InlineMathWebView(
                            inlines = item,
                            style = style,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = inlineToAnnotatedString(item, style),
                            style = TextStyle(
                                color = style.textColor,
                                fontSize = style.fontSize,
                                lineHeight = style.lineHeight
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderOrderedList(block: MdBlock.OrderedList, style: MarkdownStyle) {
    Column {
        block.items.forEachIndexed { index, item ->
            key(index) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${block.start + index}.  ",
                        style = TextStyle(color = style.textColor, fontSize = style.fontSize)
                    )
                    if (containsMath(item)) {
                        InlineMathWebView(
                            inlines = item,
                            style = style,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = inlineToAnnotatedString(item, style),
                            style = TextStyle(
                                color = style.textColor,
                                fontSize = style.fontSize,
                                lineHeight = style.lineHeight
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderQuote(block: MdBlock.Quote, style: MarkdownStyle) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(style.quoteBackground)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(style.quoteBorderColor)
        )
        Column(
            modifier = Modifier
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            block.blocks.forEachIndexed { index, inner ->
                key(index) {
                    RenderBlock(inner, style)
                }
            }
        }
    }
}

@Composable
private fun RenderTable(block: MdBlock.Table, style: MarkdownStyle) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(style.tableHeaderBackground)
        ) {
            block.headers.forEachIndexed { index, header ->
                key(index) {
                    TableCell(header, style, bold = true)
                }
            }
        }
        block.rows.forEachIndexed { rowIndex, row ->
            key(rowIndex) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEachIndexed { cellIndex, cell ->
                        key(cellIndex) {
                            TableCell(cell, style, bold = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.TableCell(
    inlines: List<MdInline>,
    style: MarkdownStyle,
    bold: Boolean
) {
    val modifier = Modifier
            .weight(1f)
            .border(0.5.dp, style.tableBorderColor)
            .padding(6.dp)
    if (containsMath(inlines)) {
        InlineMathWebView(
            inlines = inlines,
            style = style,
            modifier = modifier,
            bold = bold
        )
    } else {
        Text(
            text = inlineToAnnotatedString(inlines, style),
            style = TextStyle(
                fontSize = style.fontSize,
                color = style.textColor,
                fontWeight = if (bold) FontWeight.Bold else null
            ),
            modifier = modifier
        )
    }
}
