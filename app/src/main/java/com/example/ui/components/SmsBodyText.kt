package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.text.SpannableString
import android.text.style.URLSpan
import android.text.util.Linkify
import android.widget.Toast
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.core.text.util.LinkifyCompat
import com.example.R

internal data class SmsBodyLink(val start: Int, val end: Int, val uri: Uri) {
    fun intent(): Intent = Intent(
        when (uri.scheme) {
            "tel" -> Intent.ACTION_DIAL
            "mailto" -> Intent.ACTION_SENDTO
            else -> Intent.ACTION_VIEW
        },
        uri
    )
}

private val geoLink = Regex("""(?i)(?<![\w/])geo:[+-]?\d{1,2}(?:\.\d+)?,[+-]?\d{1,3}(?:\.\d+)?(?![0-9]|\.[0-9])(?:\?[^\s<>]*)?""")
private val coordinates = Regex("""(?<![\w.])[+-]?[0-9]{1,2}\.[0-9]+[ \t]*,[ \t]*[+-]?[0-9]{1,3}\.[0-9]+(?!\w|\.[0-9])""")
private val smsLinkSchemes = setOf("https", "http", "mailto", "tel", "geo")

internal fun smsBodyLinks(body: String): List<SmsBodyLink> {
    val text = SpannableString(body)
    LinkifyCompat.addLinks(text, Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES or Linkify.PHONE_NUMBERS)
    val standard = text.getSpans(0, text.length, URLSpan::class.java).mapNotNull { span ->
        val start = text.getSpanStart(span)
        val end = text.getSpanEnd(span)
        val uri = Uri.parse(span.url).normalizeScheme()
        if (uri.scheme !in smsLinkSchemes) return@mapNotNull null
        if (uri.scheme == "https" || uri.scheme == "http") {
            val trimmed = body.substring(start, end).trimEnd('.', ',', '،', '؛', '!')
            val punctuation = end - start - trimmed.length
            SmsBodyLink(start, end - punctuation, Uri.parse(uri.toString().dropLast(punctuation)))
        } else SmsBodyLink(start, end, uri)
    }
    val geo = geoLink.findAll(body).mapNotNull { match ->
        val raw = match.value.trimEnd('.', '،', '؛', '!', ')', ']', '>')
        val checked = locationCoordinates(raw.substringAfter(':').substringBefore('?')) ?: return@mapNotNull null
        val query = raw.substringAfter('?', "")
        val uri = Uri.parse("geo:$checked" + if (query.isBlank()) "" else "?$query")
        SmsBodyLink(match.range.first, match.range.first + raw.length, uri)
    }.toList()
    val fullLinks = geo + standard.filter { it.uri.scheme in setOf("https", "http", "mailto") }
    val maps = coordinates.findAll(body).mapNotNull { match ->
        val checked = locationCoordinates(match.value) ?: return@mapNotNull null
        SmsBodyLink(match.range.first, match.range.last + 1, Uri.parse("geo:$checked?q=$checked"))
    }.filterNot { candidate -> fullLinks.any(candidate::overlaps) }
    val locations = geo + maps.toList()
    return (locations + standard.filterNot { link -> locations.any(link::overlaps) }).sortedBy(SmsBodyLink::start)
}

private fun locationCoordinates(value: String): String? {
    val parts = value.split(',').map(String::trim)
    val latitude = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
    val longitude = parts.getOrNull(1)?.toDoubleOrNull() ?: return null
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
    return parts.joinToString(",")
}

private fun SmsBodyLink.overlaps(other: SmsBodyLink) = start < other.end && other.start < end

@Composable
internal fun SmsBodyText(body: String, highlights: List<IntRange> = emptyList()) {
    val context = LocalContext.current
    val ink = LocalContentColor.current
    val links = remember(body) { smsBodyLinks(body) }
    val highlightColor = MaterialTheme.colorScheme.tertiaryContainer
    val highlightInk = MaterialTheme.colorScheme.onTertiaryContainer
    val text = remember(body, links, context, ink, highlights, highlightColor, highlightInk) {
        buildAnnotatedString {
            append(body)
            highlights.filter { it.first >= 0 && it.last < body.length && !it.isEmpty() }.forEach {
                addStyle(SpanStyle(background = highlightColor, color = highlightInk,
                    fontWeight = FontWeight.SemiBold), it.first, it.last + 1)
            }
            val styles = TextLinkStyles(style = SpanStyle(
                color = ink,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            ))
            links.forEach { link ->
                addLink(LinkAnnotation.Clickable(link.uri.toString(), styles) {
                    try {
                        context.startActivity(link.intent())
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.qb_sms_no_link_handler, Toast.LENGTH_SHORT).show()
                    } catch (_: SecurityException) {
                        Toast.makeText(context, R.string.qb_sms_no_link_handler, Toast.LENGTH_SHORT).show()
                    }
                }, link.start, link.end)
            }
        }
    }
    Text(text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content))
}
