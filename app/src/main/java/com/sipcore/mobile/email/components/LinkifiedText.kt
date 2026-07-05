package com.sipcore.mobile

import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

@Composable
fun LinkifiedText(
    text: String,
    color: Color,
    maxLines: Int
) {
    val uriHandler = LocalUriHandler.current
    val cleaned = cleanMailText(text)

    val urlRegex = Regex("""((https?://|www\.)[^\s<>"']+)""")
    val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")

    val annotated = buildAnnotatedString {
        var index = 0

        val matches =
            (urlRegex.findAll(cleaned).map { it.range to it.value } +
                    emailRegex.findAll(cleaned).map { it.range to it.value })
                .sortedBy { it.first.first }

        matches.forEach { (range, value) ->
            if (range.first > index) {
                append(cleaned.substring(index, range.first))
            }

            val safeValue = value.trim().trimEnd('.', ',', ';', ':', ')', ']')
            val isEmail = safeValue.contains("@") && !safeValue.startsWith("http", true)

            val target =
                if (isEmail) {
                    "mailto:$safeValue"
                } else if (safeValue.startsWith("http", true)) {
                    safeValue
                } else {
                    "https://$safeValue"
                }

            pushStringAnnotation(
                tag = if (isEmail) "EMAIL" else "URL",
                annotation = target
            )

            pushStyle(
                SpanStyle(
                    color = SIPCoreColors.Primary,
                    textDecoration = TextDecoration.Underline,
                    fontWeight = FontWeight.SemiBold
                )
            )

            append(safeValue)

            pop()
            pop()

            index = range.first + value.length
        }

        if (index < cleaned.length) {
            append(cleaned.substring(index))
        }
    }

    ClickableText(
        text = annotated,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = androidx.compose.ui.text.TextStyle(
            color = color,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        onClick = { offset ->
            annotated
                .getStringAnnotations(offset, offset)
                .firstOrNull()
                ?.let { annotation ->
                    try {
                        uriHandler.openUri(annotation.item)
                    } catch (ex: Exception) {
                        ex.printStackTrace()
                    }
                }
        }
    )
}