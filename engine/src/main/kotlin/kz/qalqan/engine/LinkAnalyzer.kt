package kz.qalqan.engine

import java.net.IDN

/**
 * Finds links in text and judges each domain on the device: no network call,
 * nothing leaves the phone. Rare, look-alike and throw-away domains score high.
 */
class LinkAnalyzer(private val rules: Rules) {

    private val knownTlds: Set<String> = setOf(
        "kz", "ru", "com", "net", "org", "io", "me", "app", "biz", "co", "uk", "de", "us", "ua", "uz", "kg",
        "by", "cn", "tr", "ly", "gl", "gd", "at", "to", "su", "ai", "tv", "pro", "dev", "page", "media",
        "news", "eu", "fr", "it", "es", "pl", "in", "jp", "kr", "ae", "am", "az", "ge", "tj", "tm", "mn",
        "edu", "gov", "mil", "int", "asia", "global", "world", "money", "finance", "bank", "pay", "cash",
        "rf", "xn--p1ai", "xn--80ao21a", "рф", "қаз",
    ) + rules.riskyTlds

    private val secondLevel = setOf(
        "gov.kz", "com.kz", "org.kz", "edu.kz", "net.kz", "mil.kz", "co.uk", "com.ru", "org.ru", "com.tr",
        "com.ua", "co.kr", "com.cn",
    )

    private val urlRegex = Regex(
        "(?i)(?<![\\p{L}\\d@.-])" +
            "((?:https?://)?" +
            "(?:(?:[\\p{L}\\d](?:[\\p{L}\\d-]{0,61}[\\p{L}\\d])?\\.)+(?:[\\p{L}]{2,24}|xn--[a-z0-9-]{2,30})" +
            "|(?:https?://)(?:\\d{1,3}\\.){3}\\d{1,3})" +
            "(?::\\d{2,5})?" +
            "(?:[/?#][^\\s<>\"'«»]*)?)",
    )

    data class Found(val raw: String, val start: Int, val end: Int, val host: String, val http: Boolean)

    /** All links in [text], in order. Bare domains count only with a real top-level domain. */
    fun extract(text: String): List<Found> = urlRegex.findAll(text).mapNotNull { m ->
        var raw = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']')
        val hasScheme = raw.startsWith("http://", true) || raw.startsWith("https://", true)
        val afterScheme = raw.substringAfter("://", raw)
        val hostPart = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
        val host = normalizeHost(hostPart) ?: return@mapNotNull null
        val tld = host.substringAfterLast('.')
        val isIp = host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))
        if (!hasScheme && !isIp && tld !in knownTlds) return@mapNotNull null
        if (!host.contains('.')) return@mapNotNull null
        raw = raw.take(300)
        Found(raw, m.range.first, m.range.first + raw.length, host, raw.startsWith("http://", true))
    }.toList()

    fun normalizeHost(h: String): String? {
        val trimmed = h.trim().trimEnd('.').lowercase().removePrefix("www.")
        if (trimmed.isEmpty() || trimmed.length > 253) return null
        return try {
            IDN.toASCII(trimmed, IDN.ALLOW_UNASSIGNED).lowercase()
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    /** Judges one URL or bare domain. */
    fun check(input: String): LinkVerdict? {
        val f = extract(input).firstOrNull() ?: run {
            val host = normalizeHost(input.substringAfter("://").substringBefore('/')) ?: return null
            if (!host.contains('.')) return null
            Found(input, 0, input.length, host, input.startsWith("http://", true))
        }
        return check(f)
    }

    fun check(f: Found): LinkVerdict {
        val host = f.host
        val findings = mutableListOf<Finding>()
        val official = rules.official.firstOrNull { host == it || host.endsWith(".$it") }
        if (official != null) {
            findings += Finding("link_official", 0, official)
            return LinkVerdict(f.raw, host, 3, official, findings)
        }
        val popular = rules.popular.firstOrNull { host == it || host.endsWith(".$it") }
        val labels = host.split('.')
        val tld = labels.last()
        val registrable = registrable(labels)
        val unicodeHost = runCatching { IDN.toUnicode(host) }.getOrDefault(host)

        if (popular != null) {
            findings += Finding("link_popular", 0, popular)
        } else {
            findings += Finding("link_rare", 15)
        }
        if (host in rules.shorteners) findings += Finding("link_shortener", 30, host)

        if (host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))) {
            findings += Finding("link_ip", 35)
        } else if (popular == null) {
            val brand = rules.brands.firstOrNull { host.contains(it) }
            if (brand != null) findings += Finding("link_brand_lookalike", 45, brand)
            else typoOf(registrable)?.let { findings += Finding("link_typo", 40, it) }
            if (tld in rules.riskyTlds) findings += Finding("link_risky_tld", 25, tld)
            if (mixedScript(unicodeHost)) findings += Finding("link_homoglyph", 45)
            else if (host.contains("xn--")) findings += Finding("link_punycode", 30)
            if (registrable.count { it == '-' || it.isDigit() } >= 3) findings += Finding("link_many_hyphens", 10)
            if (labels.size >= 5) findings += Finding("link_deep_subdomain", 10)
        }
        if (f.http) findings += Finding("link_http", 10)

        val score = (3 + findings.sumOf { it.weight }).coerceIn(0, 99)
        return LinkVerdict(f.raw, host, score, null, findings)
    }

    private fun registrable(labels: List<String>): String {
        if (labels.size <= 2) return labels.joinToString(".")
        val last2 = labels.takeLast(2).joinToString(".")
        return if (last2 in secondLevel) labels.takeLast(3).joinToString(".") else last2
    }

    /** An official domain that differs from [registrable] by one letter (kaspl.kz, ka5pi.kz). */
    private fun typoOf(registrable: String): String? {
        val label = registrable.substringBefore('.')
        if (label.length < 4) return null
        return rules.official.firstOrNull { off ->
            val offLabel = off.substringBefore('.')
            offLabel.length >= 4 && offLabel != label && distance(offLabel, label) == 1
        }
    }

    private fun mixedScript(host: String): Boolean = host.split('.').any { label ->
        val latin = label.any { it in 'a'..'z' }
        val cyr = label.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.CYRILLIC }
        latin && cyr
    }

    private fun distance(a: String, b: String): Int {
        if (kotlin.math.abs(a.length - b.length) > 1) return 2
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val c = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + c)
        }
        return d[a.length][b.length]
    }
}
