package kz.qalqan.engine

import kz.qalqan.engine.FraudType.*

/**
 * A word stem matched at the start of a word, case-insensitive.
 * "бұғатта" matches "бұғатталады", "бұғаттаймыз"; "код" matches "кодты", "кода".
 */
data class Keyword(val stem: String, val weight: Int, val types: Set<FraudType> = emptySet()) {
    val danger: Boolean get() = weight >= 25
}

/**
 * Everything the analysers know. The defaults ship inside the app; the app can
 * replace them with a newer rules file (see app RulesRepository) without an update.
 */
data class Rules(
    val version: Int,
    /** Official domains: an exact match or any sub-domain is trusted. */
    val official: Set<String>,
    /** Widely used domains that are not Kazakh brands but are not rare either. */
    val popular: Set<String>,
    /** Brand tokens that scammers put into look-alike domains. */
    val brands: Set<String>,
    val shorteners: Set<String>,
    val riskyTlds: Set<String>,
    val keywords: List<Keyword>,
    /** Numbers reported as fraud (E.164, digits only with leading +). */
    val blockedNumbers: Set<String> = emptySet(),
    /** Phrase rules, see [Pattern]. */
    val patterns: List<Pattern> = DefaultPatterns.ALL,
) {
    companion object {
        val DEFAULT = Rules(
            version = 3,
            official = setOf(
                // state
                "gov.kz", "egov.kz", "elicense.kz", "qamqor.gov.kz", "kgd.gov.kz", "police.kz", "nationalbank.kz",
                "kase.kz", "afsa.kz", "enpf.kz", "gosuslugi.kz", "stat.gov.kz", "adilet.zan.kz", "zan.kz",
                // banks & payments
                "kaspi.kz", "halykbank.kz", "homebank.kz", "bcc.kz", "forte.kz", "fortebank.com", "jusan.kz",
                "jysanbank.kz", "freedombank.kz", "bankffin.kz", "berekebank.kz", "otbasybank.kz", "eubank.kz",
                "homecredit.kz", "rbk.kz", "atfbank.kz", "shinhan.kz", "vtb.kz", "altynbank.kz", "nurbank.kz",
                "kicb.kz", "bankrbk.kz", "zamanbank.kz", "alfabank.kz", "citibank.kz", "onay.kz", "kazpost.kz",
                "post.kz", "1fit.app",
                // telecom
                "kcell.kz", "activ.kz", "beeline.kz", "tele2.kz", "altel.kz", "telecom.kz", "izi.kz",
                // marketplaces & services
                "olx.kz", "krisha.kz", "kolesa.kz", "market.kz", "wildberries.kz", "ozon.kz", "chocofamily.kz",
                "chocotravel.com", "aviata.kz", "kino.kz", "ticketon.kz", "yandex.kz", "2gis.kz", "glovo.kz",
                "wolt.com", "indrive.com", "flip.kz", "technodom.kz", "sulpak.kz", "mechta.kz", "magnum.kz",
                "airastana.com", "flyarystan.com", "railways.kz", "temirzholy.kz", "cdek.kz", "exline.kz",
            ),
            popular = setOf(
                "google.com", "google.kz", "youtube.com", "youtu.be", "instagram.com", "facebook.com",
                "whatsapp.com", "wa.me", "telegram.org", "t.me", "tiktok.com", "vk.com", "mail.ru", "yandex.ru",
                "ya.ru", "apple.com", "icloud.com", "microsoft.com", "live.com", "outlook.com", "gmail.com",
                "wikipedia.org", "github.com", "linkedin.com", "x.com", "twitter.com", "zoom.us", "netflix.com",
                "spotify.com", "amazon.com", "aliexpress.com", "aliexpress.ru", "temu.com", "ozon.ru",
                "wildberries.ru", "avito.ru", "booking.com", "airbnb.com", "nur.kz", "tengrinews.kz", "zakon.kz",
                "inform.kz", "kursiv.media", "forbes.kz", "kazinform.kz", "khabar.kz", "24.kz", "astanatimes.com",
                "play.google.com", "drive.google.com", "docs.google.com", "maps.google.com", "goo.gl",
                "claude.ai", "openai.com", "chatgpt.com", "duolingo.com", "coursera.org", "hh.kz", "enbek.kz",
            ),
            brands = setOf(
                "kaspi", "halyk", "homebank", "egov", "kazpost", "jusan", "forte", "freedom", "bereke", "otbasy",
                "kcell", "beeline", "tele2", "olx", "krisha", "kolesa", "qamqor", "nationalbank", "kgd",
                "police", "salyk", "whatsapp", "telegram", "wildberries", "ozon", "cdek", "airastana", "onay",
            ),
            shorteners = setOf(
                "bit.ly", "tinyurl.com", "clck.ru", "cutt.ly", "t.ly", "goo.su", "is.gd", "rb.gy", "ow.ly",
                "shorturl.at", "tiny.cc", "v.gd", "u.to", "qps.ru", "bitly.com",
            ),
            riskyTlds = setOf(
                "top", "xyz", "click", "online", "site", "icu", "buzz", "shop", "live", "info", "cc", "pw", "vip",
                "sbs", "cfd", "rest", "fun", "monster", "cyou", "lol", "quest", "bond", "store", "website", "space",
                "work", "link", "tk", "ml", "ga", "cf", "gq",
            ),
            keywords = listOf(
                // codes and secrets
                Keyword("код", 30, setOf(CARD, MESSENGER)),
                Keyword("смс-код", 35, setOf(CARD)),
                Keyword("sms-код", 35, setOf(CARD)),
                Keyword("cvv", 40, setOf(CARD)),
                Keyword("cvc", 40, setOf(CARD)),
                Keyword("пароль", 30, setOf(WEB_PHISHING)),
                Keyword("құпия сөз", 30, setOf(WEB_PHISHING)),
                Keyword("карта нөмір", 25, setOf(CARD)),
                Keyword("номер карт", 25, setOf(CARD)),
                Keyword("срок действия", 20, setOf(CARD)),
                                Keyword("пин-код", 30, setOf(CARD)),
                // money movement
                Keyword("аудар", 20, setOf(FAKE_ACCOUNT)),
                Keyword("перевед", 20, setOf(FAKE_ACCOUNT)),
                Keyword("переве", 15, setOf(FAKE_ACCOUNT)),
                Keyword("скинь", 15, setOf(FAKE_ACCOUNT)),
                Keyword("ақша жібер", 25, setOf(FAKE_ACCOUNT)),
                Keyword("займ", 10, setOf(FAKE_ACCOUNT)),
                Keyword("қарызға", 10, setOf(FAKE_ACCOUNT)),
                Keyword("безопасный счет", 45, setOf(GOV_IMPERSONATION)),
                Keyword("безопасный счёт", 45, setOf(GOV_IMPERSONATION)),
                Keyword("қауіпсіз шот", 45, setOf(GOV_IMPERSONATION)),
                // urgency and fear
                Keyword("шұғыл", 15), Keyword("тез арада", 10), Keyword("срочно", 15), Keyword("немедленно", 15),
                Keyword("бұғатта", 20, setOf(CARD)), Keyword("заблокир", 20, setOf(CARD)),
                Keyword("блокиров", 15, setOf(CARD)),
                Keyword("қауіпсіздік қызмет", 20, setOf(CARD)),
                Keyword("служба безопасности", 20, setOf(CARD)),
                Keyword("службы безопасности", 20, setOf(CARD)),
                Keyword("подозрительн", 10, setOf(CARD)),
                Keyword("несие рәсімде", 20, setOf(CARD)), Keyword("оформлен кредит", 20, setOf(CARD)),
                Keyword("оформить кредит", 10), Keyword("на вас оформ", 25, setOf(CARD)),
                // fake relative / account
                Keyword("жаңа нөмір", 25, setOf(FAKE_ACCOUNT)), Keyword("новый номер", 25, setOf(FAKE_ACCOUNT)),
                Keyword("бұл менің", 10, setOf(FAKE_ACCOUNT)), Keyword("это мой", 10, setOf(FAKE_ACCOUNT)),
                Keyword("қайтарам", 10, setOf(FAKE_ACCOUNT)), Keyword("верну", 10, setOf(FAKE_ACCOUNT)),
                Keyword("попал в", 15, setOf(FAKE_ACCOUNT)), Keyword("авария", 15, setOf(FAKE_ACCOUNT)),
                Keyword("апатқа", 15, setOf(FAKE_ACCOUNT)),
                // messenger takeover
                Keyword("whatsapp", 5, setOf(MESSENGER)), Keyword("telegram", 5, setOf(MESSENGER)),
                Keyword("проголосу", 20, setOf(MESSENGER)), Keyword("дауыс бер", 20, setOf(MESSENGER)),
                Keyword("код из смс", 40, setOf(MESSENGER)), Keyword("код подтвержд", 30, setOf(MESSENGER)),
                // asking the person to read a code out loud
                Keyword("назовите", 15, setOf(CARD)), Keyword("продиктуй", 20, setOf(CARD)),
                // state bodies
                Keyword("полиция", 15, setOf(GOV_IMPERSONATION)), Keyword("полици", 15, setOf(GOV_IMPERSONATION)),
                Keyword("прокурату", 20, setOf(GOV_IMPERSONATION)), Keyword("ұқк", 20, setOf(GOV_IMPERSONATION)),
                Keyword("кнб", 20, setOf(GOV_IMPERSONATION)), Keyword("следовател", 20, setOf(GOV_IMPERSONATION)),
                Keyword("тергеуші", 20, setOf(GOV_IMPERSONATION)), Keyword("сотқа", 10, setOf(GOV_IMPERSONATION)),
                Keyword("суд", 10, setOf(GOV_IMPERSONATION)), Keyword("салық", 10, setOf(GOV_IMPERSONATION)),
                Keyword("налог", 10, setOf(GOV_IMPERSONATION)), Keyword("айыппұл", 15, setOf(GOV_IMPERSONATION)),
                Keyword("штраф", 15, setOf(GOV_IMPERSONATION)), Keyword("уголовн", 20, setOf(GOV_IMPERSONATION)),
                Keyword("қылмыстық", 20, setOf(GOV_IMPERSONATION)), Keyword("ұлттық банк", 15, setOf(GOV_IMPERSONATION)),
                Keyword("нацбанк", 15, setOf(GOV_IMPERSONATION)),
                // giveaways
                Keyword("ұтыс", 20, setOf(GIVEAWAY)), Keyword("ұттыңыз", 25, setOf(GIVEAWAY)),
                Keyword("жеңімпаз", 20, setOf(GIVEAWAY)), Keyword("сыйлық", 15, setOf(GIVEAWAY)),
                Keyword("приз", 15, setOf(GIVEAWAY)), Keyword("выигр", 20, setOf(GIVEAWAY)),
                Keyword("розыгрыш", 20, setOf(GIVEAWAY)), Keyword("победител", 20, setOf(GIVEAWAY)),
                Keyword("giveaway", 20, setOf(GIVEAWAY)), Keyword("комиссия", 10, setOf(GIVEAWAY)),
                // delivery
                Keyword("сәлемдеме", 15, setOf(DELIVERY)), Keyword("посылк", 15, setOf(DELIVERY)),
                Keyword("курьер", 10, setOf(DELIVERY)), Keyword("доставк", 10, setOf(DELIVERY)),
                Keyword("жеткізу", 10, setOf(DELIVERY)), Keyword("kazpost", 5, setOf(DELIVERY)),
                Keyword("казпочт", 5, setOf(DELIVERY)), Keyword("трек", 5, setOf(DELIVERY)),
                Keyword("төлеңіз", 15, setOf(SMS_PHISHING)), Keyword("оплатите", 15, setOf(SMS_PHISHING)),
                Keyword("ақысын", 10, setOf(DELIVERY)),
                // jobs
                Keyword("вакансия", 10, setOf(JOB)), Keyword("жұмысқа шақыр", 10, setOf(JOB)),
                Keyword("удаленн", 10, setOf(JOB)), Keyword("үйден жұмыс", 15, setOf(JOB)),
                Keyword("алдын ала төлем", 25, setOf(JOB)), Keyword("предоплат", 20, setOf(JOB)),
                Keyword("лайк", 10, setOf(JOB)), Keyword("отзыв", 5, setOf(JOB)),
                Keyword("күніне", 5, setOf(JOB, INVESTMENT)), Keyword("в день", 5, setOf(JOB, INVESTMENT)),
                Keyword("работа на дому", 15, setOf(JOB)), Keyword("подработк", 10, setOf(JOB)),
                Keyword("заработ", 10, setOf(JOB)), Keyword("қосымша табыс", 10, setOf(JOB)),
                Keyword("оплатить обучение", 25, setOf(JOB)), Keyword("оплатите обучение", 25, setOf(JOB)),
                Keyword("оплатить стажировку", 25, setOf(JOB)), Keyword("оқуға төле", 25, setOf(JOB)),
                Keyword("оқу ақысын", 20, setOf(JOB)),
                // investment & crypto
                Keyword("пайда", 10, setOf(INVESTMENT)), Keyword("табыс", 10, setOf(INVESTMENT)),
                Keyword("кепілді", 25, setOf(INVESTMENT)), Keyword("гарантирован", 25, setOf(INVESTMENT)),
                Keyword("доход", 10, setOf(INVESTMENT)), Keyword("инвест", 15, setOf(INVESTMENT)),
                Keyword("пассивн", 10, setOf(INVESTMENT)), Keyword("брокер", 10, setOf(INVESTMENT)),
                Keyword("usdt", 25, setOf(CRYPTO)), Keyword("крипто", 15, setOf(CRYPTO)),
                Keyword("биткоин", 15, setOf(CRYPTO)), Keyword("bitcoin", 15, setOf(CRYPTO)),
                Keyword("биржа", 10, setOf(CRYPTO)), Keyword("p2p", 15, setOf(CRYPTO)),
                Keyword("кошел", 10, setOf(CRYPTO)), Keyword("әмиян", 10, setOf(CRYPTO)),
                // phishing calls to action
                Keyword("сілтеме", 10, setOf(SMS_PHISHING)), Keyword("по ссылке", 10, setOf(SMS_PHISHING)),
                Keyword("перейдите", 10, setOf(SMS_PHISHING)), Keyword("өтіңіз", 5, setOf(SMS_PHISHING)),
                Keyword("войдите", 10, setOf(WEB_PHISHING)), Keyword("подтвердите данные", 20, setOf(WEB_PHISHING)),
                Keyword("деректеріңізді раста", 20, setOf(WEB_PHISHING)),
                // soft bank words (low weight, needed for type and combos)
                Keyword("банк", 5, setOf(CARD)), Keyword("карта", 5, setOf(CARD)), Keyword("ақша", 5),
                Keyword("деньги", 5), Keyword("несие", 10, setOf(CARD)), Keyword("кредит", 10, setOf(CARD)),
                // protective wording of genuine one-time codes lowers the score
                Keyword("никому не сообщ", -30), Keyword("никому не говор", -30), Keyword("не сообщайте", -30),
                Keyword("ешкімге айтпаңыз", -30), Keyword("ешкімге хабарламаңыз", -30), Keyword("ешкімге бермеңіз", -30),
            ),
        )
    }
}
