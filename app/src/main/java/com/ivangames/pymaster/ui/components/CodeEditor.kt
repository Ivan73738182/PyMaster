package com.ivangames.pymaster.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivangames.pymaster.R
import com.ivangames.pymaster.ui.theme.LocalPyPalette
import com.ivangames.pymaster.ui.theme.PmCodeBackground
import com.ivangames.pymaster.ui.theme.PmCyan
import com.ivangames.pymaster.ui.theme.PmGold
import com.ivangames.pymaster.ui.theme.PmSuccess

// ---- Подсветка синтаксиса Python ----

private val keywordRegex = Regex(
    "\\b(def|class|if|elif|else|for|while|return|import|from|as|in|not|and|or|is|None|True|False|" +
        "try|except|finally|with|lambda|break|continue|pass|yield|raise|global|nonlocal|async|await)\\b",
)
private val builtinRegex = Regex(
    "\\b(print|input|len|range|int|str|float|bool|list|dict|set|tuple|type|sum|min|max|abs|round|" +
        "sorted|open|enumerate|zip|map|filter|isinstance|append|remove|add|get|join|split|strip|" +
        "upper|lower|title|capitalize|find|replace)\\b",
)
private val numberRegex = Regex("\\b\\d+(\\.\\d+)?\\b")
private val stringRegex = Regex("\"[^\"\\n]*\"|'[^'\\n]*'")
private val commentRegex = Regex("#[^\\n]*")

private val keywordStyle = SpanStyle(color = Color(0xFFC792FF))
private val builtinStyle = SpanStyle(color = PmCyan)
private val numberStyle = SpanStyle(color = PmGold)
private val stringStyle = SpanStyle(color = PmSuccess)
private val commentStyle = SpanStyle(color = Color(0xFF7C8498), fontStyle = FontStyle.Italic)

/** Стиль кода: моноширинный шрифт, одинаковая высота строки для текста и номеров. */
val codeTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 14.sp,
    lineHeight = 22.sp,
    color = Color(0xFFE6E9F5),
)

private val lineNumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 13.sp,
    lineHeight = 22.sp,
    color = Color(0xFF5B6380),
    textAlign = TextAlign.End,
)

/**
 * Раскрашивает код Python. Порядок важен: более поздние правила перекрывают ранние,
 * поэтому строки и комментарии окрашиваются последними.
 */
fun highlightPython(source: String): AnnotatedString = buildAnnotatedString {
    append(source)
    fun paint(regex: Regex, style: SpanStyle) {
        regex.findAll(source).forEach { match ->
            addStyle(style, match.range.first, match.range.last + 1)
        }
    }
    paint(numberRegex, numberStyle)
    paint(keywordRegex, keywordStyle)
    paint(builtinRegex, builtinStyle)
    paint(stringRegex, stringStyle)
    paint(commentRegex, commentStyle)
}

/** Преобразование для редактора. Длина текста не меняется, поэтому курсор работает корректно. */
class PythonHighlightTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(highlightPython(text.text), OffsetMapping.Identity)
}

/** Только для чтения: показывает код из теории и примеров с подсветкой и прокруткой по горизонтали. */
@Composable
fun CodeBlock(code: String, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PmCodeBackground)
            .horizontalScroll(scroll)
            .padding(14.dp),
    ) {
        Text(text = highlightPython(code), style = codeTextStyle)
    }
}

/** Редактор кода: номера строк, подсветка, перенос не используется (горизонтальная прокрутка). */
@Composable
fun CodeEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 200.dp,
) {
    val scroll = rememberScrollState()
    val lineCount = remember(value.text) { value.text.count { it == '\n' } + 1 }
    val transformation = remember { PythonHighlightTransformation() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(PmCodeBackground)
            .padding(vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .width(40.dp)
                .padding(end = 6.dp),
            horizontalAlignment = Alignment.End,
        ) {
            for (line in 1..lineCount) {
                Text(text = line.toString(), style = lineNumberStyle)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scroll)
                .padding(end = 12.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.defaultMinSize(minWidth = 240.dp, minHeight = minHeight - 24.dp),
                textStyle = codeTextStyle,
                cursorBrush = SolidColor(PmCyan),
                visualTransformation = transformation,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ),
            )
        }
    }
}

/** Вставляет фрагмент в позицию курсора (или заменяет выделенный текст). */
fun TextFieldValue.insertAtCursor(snippet: String): TextFieldValue {
    val start = selection.min
    val end = selection.max
    val newText = text.substring(0, start) + snippet + text.substring(end)
    return copy(text = newText, selection = TextRange(start + snippet.length))
}

/** Ряд быстрых клавиш для символов, которых нет на клавиатуре телефона (отступ, скобки, двоеточие). */
@Composable
fun CodeQuickKeys(
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPyPalette.current
    val indentLabel = stringResource(R.string.key_indent)
    val keys = listOf(
        indentLabel to "    ",
        ":" to ":",
        "(" to "(",
        ")" to ")",
        "[" to "[",
        "]" to "]",
        "{" to "{",
        "}" to "}",
        "\"" to "\"",
        "'" to "'",
        "=" to "=",
        "#" to "#",
    )
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keys.forEach { (label, snippet) ->
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(palette.surfaceVariant)
                    .border(1.dp, palette.border, shape)
                    .clickable { onInsert(snippet) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = palette.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }
        }
    }
}
