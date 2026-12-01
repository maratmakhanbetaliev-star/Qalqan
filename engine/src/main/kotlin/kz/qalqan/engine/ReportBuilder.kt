package kz.qalqan.engine

/** Data for a police report draft. The user sends it under their own name. */
data class ReportDraft(
    val region: String,
    val whenText: String,
    val channel: Channel,
    val counterpart: String,
    val type: FraudType?,
    val score: Int,
    val excerpt: String,
    val link: String?,
    val moneyLost: Boolean,
    val amount: String = "",
)

object ReportBuilder {

    private val typeKk = mapOf(
        FraudType.PHONE to "телефон алаяқтығы",
        FraudType.SMS_PHISHING to "SMS-фишинг",
        FraudType.WEB_PHISHING to "интернет-фишинг (жалған сайт)",
        FraudType.MESSENGER to "WhatsApp / Telegram алаяқтығы",
        FraudType.CARD to "банк картасы деректерін ұрлау әрекеті",
        FraudType.FAKE_ACCOUNT to "жалған аккаунт (туыс атынан ақша сұрау)",
        FraudType.JOB to "жұмыс алаяқтығы",
        FraudType.INVESTMENT to "инвестициялық алаяқтық",
        FraudType.CRYPTO to "криптовалюта алаяқтығы",
        FraudType.GIVEAWAY to "жалған ұтыс",
        FraudType.QR to "QR-код арқылы фишинг",
        FraudType.DELIVERY to "жеткізу қызметі атынан алаяқтық",
        FraudType.GOV_IMPERSONATION to "мемлекеттік орган атынан алаяқтық",
    )

    private val typeRu = mapOf(
        FraudType.PHONE to "телефонное мошенничество",
        FraudType.SMS_PHISHING to "SMS-фишинг",
        FraudType.WEB_PHISHING to "интернет-фишинг (поддельный сайт)",
        FraudType.MESSENGER to "мошенничество в WhatsApp / Telegram",
        FraudType.CARD to "попытка завладеть данными банковской карты",
        FraudType.FAKE_ACCOUNT to "фейковый аккаунт (просьба денег от имени родственника)",
        FraudType.JOB to "мошенничество с работой",
        FraudType.INVESTMENT to "инвестиционное мошенничество",
        FraudType.CRYPTO to "мошенничество с криптовалютой",
        FraudType.GIVEAWAY to "фальшивый розыгрыш",
        FraudType.QR to "фишинг через QR-код",
        FraudType.DELIVERY to "мошенничество от имени службы доставки",
        FraudType.GOV_IMPERSONATION to "мошенничество от имени госоргана",
    )

    private fun channelKk(c: Channel) = when (c) {
        Channel.SMS -> "SMS"; Channel.MESSENGER -> "мессенджер"; Channel.CALL -> "телефон қоңырауы"
        Channel.BROWSER -> "сайт"; Channel.QR -> "QR-код"; Channel.MANUAL -> "хабарлама"
    }

    private fun channelRu(c: Channel) = when (c) {
        Channel.SMS -> "SMS"; Channel.MESSENGER -> "мессенджер"; Channel.CALL -> "телефонный звонок"
        Channel.BROWSER -> "сайт"; Channel.QR -> "QR-код"; Channel.MANUAL -> "сообщение"
    }

    fun build(d: ReportDraft, russian: Boolean = false): String = if (russian) buildString {
        appendLine("Заявление о мошенничестве")
        appendLine("Кому: Департамент по противодействию киберпреступности, ${d.region}")
        appendLine()
        appendLine("Дата и время: ${d.whenText}")
        appendLine("Канал: ${channelRu(d.channel)}")
        if (d.counterpart.isNotBlank()) appendLine("Номер / отправитель: ${d.counterpart}")
        d.type?.let { appendLine("Вид: ${typeRu[it]}") }
        appendLine("Оценка приложения Qalqan: Attention ${d.score}%")
        d.link?.let { appendLine("Ссылка: $it") }
        if (d.excerpt.isNotBlank()) { appendLine("Текст сообщения:"); appendLine("«${d.excerpt.trim()}»") }
        appendLine(if (d.moneyLost) "Ущерб: да${if (d.amount.isNotBlank()) ", ${d.amount} тг" else ""}" else "Ущерб: деньги не переведены")
        appendLine()
        append("Прошу провести проверку и принять меры.")
    } else buildString {
        appendLine("Алаяқтық туралы арыз")
        appendLine("Кімге: Киберқылмысқа қарсы іс-қимыл басқармасы, ${d.region}")
        appendLine()
        appendLine("Уақыты: ${d.whenText}")
        appendLine("Арна: ${channelKk(d.channel)}")
        if (d.counterpart.isNotBlank()) appendLine("Нөмір / жіберуші: ${d.counterpart}")
        d.type?.let { appendLine("Түрі: ${typeKk[it]}") }
        appendLine("Qalqan бағасы: Attention ${d.score}%")
        d.link?.let { appendLine("Сілтеме: $it") }
        if (d.excerpt.isNotBlank()) { appendLine("Хабарлама мәтіні:"); appendLine("«${d.excerpt.trim()}»") }
        appendLine(if (d.moneyLost) "Шығын: иә${if (d.amount.isNotBlank()) ", ${d.amount} тг" else ""}" else "Шығын: ақша аударылған жоқ")
        appendLine()
        append("Тексеру жүргізіп, шара қолдануыңызды сұраймын.")
    }
}
