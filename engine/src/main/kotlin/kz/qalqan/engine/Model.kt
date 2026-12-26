package kz.qalqan.engine

/** Attention level, as defined by the Qalqan brandbook (page 14). */
enum class Level(val min: Int) {
    SAFE(0), SUSPICIOUS(25), DANGEROUS(55), FRAUD(80);

    companion object {
        fun of(score: Int): Level = when {
            score >= FRAUD.min -> FRAUD
            score >= DANGEROUS.min -> DANGEROUS
            score >= SUSPICIOUS.min -> SUSPICIOUS
            else -> SAFE
        }
    }
}

/** The fraud types Qalqan recognises on the device. Names are stored in history: never rename one. */
enum class FraudType {
    PHONE,
    SMS_PHISHING,
    WEB_PHISHING,
    MESSENGER,
    CARD,
    FAKE_ACCOUNT,
    JOB,
    INVESTMENT,
    CRYPTO,
    GIVEAWAY,
    QR,
    DELIVERY,
    GOV_IMPERSONATION,
    DROPPER,
    LOAN,
    PYRAMID,
    SIM_SWAP,
    IDENTITY,
    BLACKMAIL,
    DRUG_JOB,
}

/** Where the text came from. Used to pick the fraud type when signals are generic. */
enum class Channel { SMS, MESSENGER, CALL, BROWSER, QR, MANUAL }

/**
 * One reason behind a verdict. [code] is stable and is mapped to a localized
 * string by the app; [arg] carries a value to show (a domain, a brand, a TLD).
 */
data class Finding(val code: String, val weight: Int, val arg: String? = null) {
    val isRisk: Boolean get() = weight > 0
}

/** A range in the analysed text to highlight. danger=true is red, false is sun-yellow. */
data class Span(val start: Int, val end: Int, val danger: Boolean)

data class LinkVerdict(
    val raw: String,
    val host: String,
    val score: Int,
    val official: String?,
    val findings: List<Finding>,
) {
    val level: Level get() = Level.of(score)
}

data class Verdict(
    val score: Int,
    val type: FraudType?,
    val findings: List<Finding>,
    val spans: List<Span>,
    val links: List<LinkVerdict>,
) {
    val level: Level get() = Level.of(score)
    val worstLink: LinkVerdict? get() = links.maxByOrNull { it.score }
}

data class PhoneVerdict(val number: String, val score: Int, val findings: List<Finding>) {
    val level: Level get() = Level.of(score)
}
