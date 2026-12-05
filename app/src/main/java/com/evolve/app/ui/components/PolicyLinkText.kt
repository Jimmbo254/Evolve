package com.evolve.app.ui.components

import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.evolve.app.ui.theme.EvolutionLime

private const val LINK_TAG = "policy_link"

/** Un fragmento de [PolicyLinkText] que se ve y funciona como hipervínculo. */
class TextLink(val text: String, val onClick: () -> Unit)

/**
 * Texto con hipervínculos dentro (subrayados, color de acento).
 * Cada [TextLink] debe aparecer literalmente en [text]; tocarlo llama a su `onClick`.
 * Tocar cualquier otra parte del texto llama a [onTextClick] (p. ej. marcar la casilla).
 */
@Composable
fun PolicyLinkText(
    text: String,
    links: List<TextLink>,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onBackground,
    onTextClick: (() -> Unit)? = null
) {
    val annotated = buildAnnotatedString {
        append(text)
        links.forEachIndexed { index, link ->
            val start = text.indexOf(link.text)
            if (start < 0) return@forEachIndexed
            val end = start + link.text.length
            addStyle(
                SpanStyle(
                    color = EvolutionLime,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                ),
                start,
                end
            )
            addStringAnnotation(LINK_TAG, index.toString(), start, end)
        }
    }
    ClickableText(
        text = annotated,
        modifier = modifier,
        style = style.copy(color = color),
        onClick = { offset ->
            val hit = annotated.getStringAnnotations(LINK_TAG, offset, offset).firstOrNull()
            if (hit != null) links[hit.item.toInt()].onClick() else onTextClick?.invoke()
        }
    )
}
