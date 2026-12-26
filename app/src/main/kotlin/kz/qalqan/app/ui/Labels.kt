package kz.qalqan.app.ui

import android.content.Context
import androidx.annotation.StringRes
import kz.qalqan.app.R
import kz.qalqan.engine.Channel
import kz.qalqan.engine.Finding
import kz.qalqan.engine.FraudType
import kz.qalqan.engine.Level

@StringRes fun levelLabel(l: Level): Int = when (l) {
    Level.SAFE -> R.string.level_safe
    Level.SUSPICIOUS -> R.string.level_suspicious
    Level.DANGEROUS -> R.string.level_dangerous
    Level.FRAUD -> R.string.level_fraud
}

@StringRes fun adviceFor(l: Level): Int = when (l) {
    Level.SAFE -> R.string.advice_safe
    Level.SUSPICIOUS -> R.string.advice_suspicious
    Level.DANGEROUS -> R.string.advice_dangerous
    Level.FRAUD -> R.string.advice_fraud
}

/** Advice for one scheme; null when the general advice for the level fits. */
@StringRes fun adviceForType(t: FraudType?): Int? = when (t) {
    FraudType.DROPPER -> R.string.advice_dropper
    FraudType.LOAN -> R.string.advice_loan
    FraudType.PYRAMID -> R.string.advice_pyramid
    FraudType.SIM_SWAP -> R.string.advice_sim_swap
    FraudType.IDENTITY -> R.string.advice_identity
    FraudType.BLACKMAIL -> R.string.advice_blackmail
    FraudType.DRUG_JOB -> R.string.advice_drug_job
    else -> null
}

/** What to tell the user: the scheme's own advice from SUSPICIOUS up, otherwise the level's. */
@StringRes fun adviceFor(l: Level, t: FraudType?): Int =
    (if (l >= Level.SUSPICIOUS) adviceForType(t) else null) ?: adviceFor(l)

@StringRes fun channelLabel(c: Channel): Int = when (c) {
    Channel.SMS -> R.string.ch_sms
    Channel.MESSENGER -> R.string.ch_messenger
    Channel.CALL -> R.string.ch_call
    Channel.BROWSER -> R.string.ch_browser
    Channel.QR -> R.string.ch_qr
    Channel.MANUAL -> R.string.ch_manual
}

@StringRes fun typeLabel(t: FraudType): Int = when (t) {
    FraudType.PHONE -> R.string.type_phone
    FraudType.SMS_PHISHING -> R.string.type_sms
    FraudType.WEB_PHISHING -> R.string.type_web
    FraudType.MESSENGER -> R.string.type_messenger
    FraudType.CARD -> R.string.type_card
    FraudType.FAKE_ACCOUNT -> R.string.type_fake_account
    FraudType.JOB -> R.string.type_job
    FraudType.INVESTMENT -> R.string.type_investment
    FraudType.CRYPTO -> R.string.type_crypto
    FraudType.GIVEAWAY -> R.string.type_giveaway
    FraudType.QR -> R.string.type_qr
    FraudType.DELIVERY -> R.string.type_delivery
    FraudType.GOV_IMPERSONATION -> R.string.type_gov
    FraudType.DROPPER -> R.string.type_dropper
    FraudType.LOAN -> R.string.type_loan
    FraudType.PYRAMID -> R.string.type_pyramid
    FraudType.SIM_SWAP -> R.string.type_sim_swap
    FraudType.IDENTITY -> R.string.type_identity
    FraudType.BLACKMAIL -> R.string.type_blackmail
    FraudType.DRUG_JOB -> R.string.type_drug_job
}

@StringRes fun typeDesc(t: FraudType): Int = when (t) {
    FraudType.PHONE -> R.string.type_phone_desc
    FraudType.SMS_PHISHING -> R.string.type_sms_desc
    FraudType.WEB_PHISHING -> R.string.type_web_desc
    FraudType.MESSENGER -> R.string.type_messenger_desc
    FraudType.CARD -> R.string.type_card_desc
    FraudType.FAKE_ACCOUNT -> R.string.type_fake_account_desc
    FraudType.JOB -> R.string.type_job_desc
    FraudType.INVESTMENT -> R.string.type_investment_desc
    FraudType.CRYPTO -> R.string.type_crypto_desc
    FraudType.GIVEAWAY -> R.string.type_giveaway_desc
    FraudType.QR -> R.string.type_qr_desc
    FraudType.DELIVERY -> R.string.type_delivery_desc
    FraudType.GOV_IMPERSONATION -> R.string.type_gov_desc
    FraudType.DROPPER -> R.string.type_dropper_desc
    FraudType.LOAN -> R.string.type_loan_desc
    FraudType.PYRAMID -> R.string.type_pyramid_desc
    FraudType.SIM_SWAP -> R.string.type_sim_swap_desc
    FraudType.IDENTITY -> R.string.type_identity_desc
    FraudType.BLACKMAIL -> R.string.type_blackmail_desc
    FraudType.DRUG_JOB -> R.string.type_drug_job_desc
}

/** Human sentence for a link or phone finding; null for keyword findings (shown as highlights instead). */
fun findingText(ctx: Context, f: Finding): String? {
    val a = f.arg.orEmpty()
    val id = when (f.code) {
        "link_official" -> R.string.f_link_official
        "link_popular" -> R.string.f_link_popular
        "link_rare" -> R.string.f_link_rare
        "link_brand_lookalike" -> R.string.f_link_brand_lookalike
        "link_typo" -> R.string.f_link_typo
        "link_risky_tld" -> R.string.f_link_risky_tld
        "link_homoglyph" -> R.string.f_link_homoglyph
        "link_punycode" -> R.string.f_link_punycode
        "link_shortener" -> R.string.f_link_shortener
        "link_ip" -> R.string.f_link_ip
        "link_http" -> R.string.f_link_http
        "link_many_hyphens" -> R.string.f_link_many_hyphens
        "link_deep_subdomain" -> R.string.f_link_deep_subdomain
        "phone_hidden" -> R.string.f_phone_hidden
        "phone_user_blocked" -> R.string.f_phone_user_blocked
        "phone_reported" -> R.string.f_phone_reported
        "phone_service" -> R.string.f_phone_service
        "phone_kz" -> R.string.f_phone_kz
        "phone_toll_free" -> R.string.f_phone_toll_free
        "phone_ru" -> R.string.f_phone_ru
        "phone_unusual" -> R.string.f_phone_unusual
        "phone_foreign" -> R.string.f_phone_foreign
        else -> return null
    }
    return ctx.getString(id, a)
}
