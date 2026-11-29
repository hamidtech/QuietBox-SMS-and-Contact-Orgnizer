package com.example.domain

import android.content.Context
import com.example.data.local.SpamFeedback
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale
import kotlin.math.ln

class PersianSpamModel private constructor(
    private val weights: Map<String, Double>,
    private val prior: Double,
    private val threshold: Double,
    private val minimumFeatures: Int
) {
    fun feedbackFeatures(body: String): String = features(body)
        .filter(weights::containsKey).distinct().joinToString(" ")

    fun isSpam(body: String, feedback: List<SpamFeedback>): Boolean {
        if (!eligible(body)) return false
        val known = features(body).filter(weights::containsKey)
        if (known.distinct().size < minimumFeatures) return false
        val counts = known.toSet().associateWith { IntArray(2) }
        feedback.forEach { example ->
            example.features.split(' ').forEach { feature ->
                counts[feature]?.let { it[if (example.isSpam) 1 else 0]++ }
            }
        }
        val adjustment = counts.values.sumOf { (clean, spam) ->
            (ln((spam + 2.0) / (clean + 2.0)) * 0.35).coerceIn(-0.65, 0.65)
        }.coerceIn(-2.0, 2.0)
        return prior + known.sumOf { weights.getValue(it) } + adjustment >= ln(threshold / (1.0 - threshold))
    }

    companion object {
        const val FLAG_REASON = "Classified by the offline Persian spam model"
        private val url = Regex("""(?:https?://|www\.)\S+""", RegexOption.IGNORE_CASE)
        private val words = Regex("""[\p{L}\p{Nd}]+""")
        private val digits = Regex("""\p{Nd}+""")
        private val marks = Regex("[\u0640\u064B-\u065F\u0670\u06D6-\u06ED]")
        private val persian = Regex("[\u0600-\u06FF]")
        private val sensitive = Regex(
            "رمز پویا|رمز یکبار مصرف|رمز یک بار مصرف|کد تایید|کد ورود|کد اعتبارسنجی|کد احراز هویت|" +
                "کد فعال سازی|کد فعالسازی|مانده حساب|مانده کارت|موجودی حساب|برداشت از حساب|واریز به حساب|" +
                "شناسه قبض|شناسه پرداخت|ثبت شد|در حال ارسال|تحویل داده شد|نوبت شما|نسخه الکترونیک"
        )
        private val transaction = Regex("(?:برداشت|واریز|موجودی|مانده)\\s*[:：]\\s*[+−-]?\\p{Nd}", RegexOption.IGNORE_CASE)

        fun eligible(body: String): Boolean {
            val normalized = normalize(body)
            return persian.containsMatchIn(normalized) && !sensitive.containsMatchIn(normalized) &&
                !transaction.containsMatchIn(normalized)
        }

        private val substitutions = mapOf(
            'ي' to 'ی', 'ى' to 'ی', 'ك' to 'ک', 'ة' to 'ه', 'ۀ' to 'ه',
            'أ' to 'ا', 'إ' to 'ا', 'ٱ' to 'ا', 'ؤ' to 'و'
        )

        fun normalize(text: String): String = marks.replace(
            Normalizer.normalize(text, Normalizer.Form.NFKC).map { substitutions[it] ?: it }
                .joinToString("").lowercase(Locale.ROOT), ""
        ).replace('\u200C', ' ')

        fun features(body: String): List<String> {
            val tokens = words.findAll(url.replace(normalize(body), " urltoken "))
                .map { digits.replace(it.value, "0") }
                .filter { it.length > 1 || it == "0" }.take(100).toList()
            val count = mutableMapOf<String, Int>()
            return (tokens + tokens.zipWithNext { first, second -> "${first}_$second" }).filter {
                val previous = count[it] ?: 0
                count[it] = previous + 1
                previous < 2
            }
        }

        @Volatile private var cached: PersianSpamModel? = null

        fun load(context: Context): PersianSpamModel? = cached ?: synchronized(this) {
            cached ?: runCatching {
                val json = JSONObject(context.assets.open("fa_sms_model.json").bufferedReader().use { it.readText() })
                check(json.getInt("schema_version") == 1)
                val weights = json.getJSONObject("weights")
                PersianSpamModel(
                    weights.keys().asSequence().associateWith { weights.getDouble(it) },
                    json.getDouble("log_prior_odds"),
                    json.getDouble("spam_probability_threshold"),
                    json.getInt("min_known_features")
                )
            }.getOrNull()?.also { cached = it }
        }
    }
}
