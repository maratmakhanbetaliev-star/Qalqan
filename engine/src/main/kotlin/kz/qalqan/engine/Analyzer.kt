package kz.qalqan.engine

import kz.qalqan.engine.FraudType.*

/**
 * Scores a message (SMS, messenger notification, pasted text) for fraud on the
 * device. Deterministic, no network, no model download: fast enough to run on
 * every incoming notification of a cheap phone.
 */
class Analyzer(private val rules: Rules = Rules.DEFAULT) {

    val links = LinkAnalyzer(rules)

    private val otpDigits = Regex("(?<!\\d)\\d{4,6}(?!\\d)")

    private data class Hit(val start: Int, val end: Int, val kw: Keyword)

    fun analyze(text: String, channel: Channel = Channel.MANUAL): Verdict {
        val low = text.lowercase()
            .replace('ё', 'е')
        val hits = findKeywords(low)
        val hasOtpDigits = otpDigits.containsMatchIn(low)
        val counted = hits.filter { it.kw.weight > 0 || hasOtpDigits }

        val findings = mutableListOf<Finding>()
        // "Код подтверждения ... этот код": one code, not two. All code stems (код, смс-код,
        // код подтверждения, пин-код...) count once, at the strongest weight, so the
        // genuine-code wording ("никому не сообщайте") is enough to clear a real OTP.
        val (codeHits, otherHits) = counted.distinctBy { it.kw.stem }.partition { it.kw.weight > 0 && isCodeStem(it.kw.stem) }
        val scored = otherHits + listOfNotNull(codeHits.maxByOrNull { it.kw.weight })
        scored.sortedBy { it.start }.forEach {
            findings += Finding(if (it.kw.weight < 0) "kw_genuine_code" else "kw", it.kw.weight, text.substring(it.start, it.end))
        }

        // combinations that are far stronger together than apart
        val types = counted.flatMap { it.kw.types }.toSet()
        val stems = counted.map { it.kw.stem }.toSet()
        val asksSecret = counted.any { it.kw.weight >= 30 && (CARD in it.kw.types || MESSENGER in it.kw.types) }
        val authority = counted.any { GOV_IMPERSONATION in it.kw.types } ||
            stems.any { it.startsWith("қауіпсіздік") || it.startsWith("служб") || it == "банк" }
        val moneyMove = counted.any { FAKE_ACCOUNT in it.kw.types && it.kw.weight >= 15 }
        val urgent = stems.any { it in setOf("шұғыл", "срочно", "немедленно", "тез арада") }
        if (asksSecret && authority) findings += Finding("combo_secret_authority", 15)
        if (moneyMove && urgent) findings += Finding("combo_urgent_money", 10)
        if (moneyMove && stems.any { it == "жаңа нөмір" || it == "новый номер" }) findings += Finding("combo_new_number_money", 15)

        // links
        val found = links.extract(text)
        val linkVerdicts = found.map { links.check(it) }
        val worst = linkVerdicts.maxByOrNull { it.score }
        var score = 3 + findings.sumOf { it.weight }
        if (worst != null && worst.official == null) {
            score = maxOf(score, worst.score) + if (worst.score >= Level.DANGEROUS.min && score >= Level.SUSPICIOUS.min) 10 else 0
            findings += Finding("link", worst.score, worst.host)
        }
        score = score.coerceIn(0, 99)

        // spans to highlight
        val spans = counted.filter { it.kw.weight > 0 }.map { Span(it.start, it.end, it.kw.danger) }.toMutableList()
        found.zip(linkVerdicts).forEach { (f, v) ->
            if (v.score >= Level.SUSPICIOUS.min) spans += Span(f.start, f.end, v.score >= Level.DANGEROUS.min)
        }

        return Verdict(
            score = score,
            type = if (score >= Level.SUSPICIOUS.min) pickType(counted, worst, channel) else null,
            findings = findings,
            spans = spans.sortedBy { it.start },
            links = linkVerdicts,
        )
    }

    private fun isCodeStem(stem: String): Boolean = "код" in stem

    /** Longest stems first, no overlaps: "смс-код" is counted once, not also as "код". */
    private fun findKeywords(low: String): List<Hit> {
        val all = mutableListOf<Hit>()
        for (kw in rules.keywords) {
            val stem = kw.stem.lowercase()
            var i = low.indexOf(stem)
            while (i >= 0) {
                val before = if (i == 0) ' ' else low[i - 1]
                if (!before.isLetterOrDigit()) all += Hit(i, i + stem.length, kw)
                i = low.indexOf(stem, i + 1)
            }
        }
        val taken = BooleanArray(low.length)
        val kept = mutableListOf<Hit>()
        for (h in all.sortedByDescending { it.end - it.start }) {
            if ((h.start until h.end).none { taken[it] }) {
                (h.start until h.end).forEach { taken[it] = true }
                kept += h
            }
        }
        return kept.sortedBy { it.start }
    }

    private fun pickType(hits: List<Hit>, link: LinkVerdict?, channel: Channel): FraudType? {
        val w = mutableMapOf<FraudType, Int>()
        hits.filter { it.kw.weight > 0 }.forEach { h -> h.kw.types.forEach { t -> w[t] = (w[t] ?: 0) + h.kw.weight } }
        if (link != null && link.official == null && link.score >= Level.SUSPICIOUS.min) {
            val t = when (channel) {
                Channel.SMS -> SMS_PHISHING
                Channel.QR -> QR
                Channel.MESSENGER -> MESSENGER
                else -> WEB_PHISHING
            }
            w[t] = (w[t] ?: 0) + link.score / 2
        }
        if (channel == Channel.CALL) return PHONE
        if (channel == Channel.QR && (w[QR] ?: 0) > 0) return QR
        // a specific scheme wins over the generic "card/code" signal when it is present at all
        val specific = listOf(GOV_IMPERSONATION, FAKE_ACCOUNT, DELIVERY, GIVEAWAY, JOB, CRYPTO, INVESTMENT)
            .filter { (w[it] ?: 0) >= 15 }
            .maxByOrNull { w[it] ?: 0 }
        return specific ?: w.maxByOrNull { it.value }?.key
    }
}
