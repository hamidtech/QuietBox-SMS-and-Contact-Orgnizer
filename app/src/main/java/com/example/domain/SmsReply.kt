package com.example.domain

object SmsReply {
    data class Quote(val excerpt: String, val message: String)

    fun excerpt(body: String): String = body.trim().replace(Regex("\\s+"), " ").take(48)
        .trimEnd().let { if (it.lastOrNull()?.isHighSurrogate() == true) it.dropLast(1) else it }

    fun prefix(body: String): String = excerpt(body).takeIf(String::isNotBlank)?.let { "> $it\n" }.orEmpty()

    fun parse(body: String): Quote? = draft(body)?.takeIf { it.message.isNotEmpty() }

    fun draft(body: String): Quote? {
        if (!body.startsWith("> ")) return null
        val split = body.indexOf('\n')
        if (split !in 3..50) return null
        return Quote(body.substring(2, split), body.substring(split + 1))
    }

    fun <T> target(quote: Quote, history: Iterable<T>, body: (T) -> String): T? =
        history.asSequence().filter { excerpt(body(it)) == quote.excerpt }.take(2).toList().singleOrNull()
}
