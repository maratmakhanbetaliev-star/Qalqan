package kz.qalqan.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzerTest {
    private val a = Analyzer()

    @Test fun bankSecurityAskingForCodeIsFraud() {
        val v = a.analyze("Сізге банктің қауіпсіздік қызметінен жазып тұрмыз. Картаңыз бұғатталады. Шұғыл түрде SMS-кодты жіберіңіз.", Channel.SMS)
        assertEquals(Level.FRAUD, v.level)
        assertEquals(FraudType.CARD, v.type)
        assertTrue(v.spans.any { it.danger })
    }

    @Test fun russianSafeAccountIsFraud() {
        val v = a.analyze("Здравствуйте, это служба безопасности банка. На вас оформлен кредит, срочно переведите деньги на безопасный счет.", Channel.MESSENGER)
        assertEquals(Level.FRAUD, v.level)
        assertEquals(FraudType.GOV_IMPERSONATION, v.type)
    }

    @Test fun genuineOtpIsSafe() {
        val v = a.analyze("Код: 4821. Никому не сообщайте код, даже сотруднику банка.", Channel.SMS)
        assertTrue("score ${v.score}", v.level == Level.SAFE)
    }

    @Test fun kazakhGenuineOtpIsSafe() {
        val v = a.analyze("Растау коды: 773201. Кодты ешкімге айтпаңыз.", Channel.SMS)
        assertEquals(Level.SAFE, v.level)
    }

    @Test fun genuineBankOtpWithCodeWordTwiceIsSafe() {
        val v = a.analyze("Код подтверждения: 482913. Никому не сообщайте этот код. Kaspi.kz", Channel.SMS)
        assertTrue("score ${v.score}", v.level == Level.SAFE)
    }

    @Test fun askingToReadCodeAloudStaysFraud() {
        val v = a.analyze("Служба безопасности банка. Назовите код подтверждения из SMS, чтобы отменить операцию.", Channel.MESSENGER)
        assertTrue("score ${v.score}", v.level >= Level.DANGEROUS)
    }

    @Test fun paidTrainingJobScam() {
        val v = a.analyze("Работа на дому, 50000 в день, нужно только оплатить обучение", Channel.MESSENGER)
        assertTrue("score ${v.score}", v.level >= Level.SUSPICIOUS)
        assertEquals(FraudType.JOB, v.type)
    }

    @Test fun deliveryPhishingLink() {
        val v = a.analyze("Kazpost: сәлемдемеңіз қоймада тұр. Жеткізу ақысын төлеңіз: kazpost-delivery.top/pay", Channel.SMS)
        assertTrue("score ${v.score}", v.score >= 80)
        assertEquals(FraudType.DELIVERY, v.type)
        assertEquals("kazpost-delivery.top", v.worstLink?.host)
    }

    @Test fun relativeNewNumberAsksMoney() {
        val v = a.analyze("Апа, бұл менің жаңа нөмірім. Шұғыл 50 000 ақша аударып жібер, кешке қайтарам.", Channel.MESSENGER)
        assertTrue("score ${v.score}", v.score >= 55)
        assertEquals(FraudType.FAKE_ACCOUNT, v.type)
    }

    @Test fun giveaway() {
        val v = a.analyze("Құттықтаймыз! Сіз ұтыс ойынында сыйлық ұттыңыз. Алу үшін сілтемеге өтіңіз: bit.ly/priz-kz", Channel.SMS)
        assertTrue("score ${v.score}", v.score >= 55)
        assertEquals(FraudType.GIVEAWAY, v.type)
    }

    @Test fun investmentCrypto() {
        val v = a.analyze("Кепілді пайда күніне 5%! USDT арқылы инвестиция салыңыз, биржа тіркелуі тегін.", Channel.MESSENGER)
        assertTrue("score ${v.score}", v.score >= 55)
        assertTrue(v.type == FraudType.CRYPTO || v.type == FraudType.INVESTMENT)
    }

    @Test fun policeThreat() {
        val v = a.analyze("Сізге қатысты қылмыстық іс қозғалды. Тергеуші сізге хабарласады, ешкімге айтпаңыз.", Channel.MESSENGER)
        assertEquals(FraudType.GOV_IMPERSONATION, v.type)
        assertTrue(v.score >= 25)
    }

    @Test fun ordinaryChatIsSafe() {
        val v = a.analyze("Сәлем, кешкі асқа 7-де келесің бе? Апам палау жасап жатыр.", Channel.MESSENGER)
        assertEquals(Level.SAFE, v.level)
        assertNull(v.type)
    }

    @Test fun officialBankSmsWithLinkIsSafe() {
        val v = a.analyze("Kaspi.kz: төлем қабылданды. Толығырақ: https://kaspi.kz/pay", Channel.SMS)
        assertEquals(Level.SAFE, v.level)
    }

    @Test fun shopTalkNotFlagged() {
        val v = a.analyze("Жарайды, ертең дүкенге барып нан аламын. Сағат 10-да кездесеміз.", Channel.MESSENGER)
        assertEquals(Level.SAFE, v.level)
    }
}

class LinkAnalyzerTest {
    private val l = LinkAnalyzer(Rules.DEFAULT)

    @Test fun officialDomainIsTrusted() {
        val v = l.check("https://kaspi.kz/pay")!!
        assertEquals("kaspi.kz", v.official)
        assertEquals(Level.SAFE, v.level)
    }

    @Test fun subdomainOfOfficialIsTrusted() {
        assertEquals(Level.SAFE, l.check("https://idp.egov.kz/login")!!.level)
    }

    @Test fun brandLookalikeOnCheapTld() {
        val v = l.check("kaspi-bonus.top/login")!!
        assertEquals(Level.FRAUD, v.level)
        assertTrue(v.findings.any { it.code == "link_brand_lookalike" })
    }

    @Test fun officialNameAsSubdomainOfForeignSite() {
        val v = l.check("https://kaspi.kz.secure-pay.online/auth")!!
        assertTrue(v.score >= 80)
    }

    @Test fun oneLetterTypo() {
        val v = l.check("https://kaspl.kz")!!
        assertTrue(v.findings.any { it.code == "link_typo" && it.arg == "kaspi.kz" })
        assertTrue(v.score >= 55)
    }

    @Test fun shortenerIsSuspicious() {
        val v = l.check("bit.ly/priz-kz")!!
        assertTrue(v.score >= 25)
        assertTrue(v.findings.any { it.code == "link_shortener" })
    }

    @Test fun cyrillicHomoglyph() {
        // the "а" in kаspi is Cyrillic
        val v = l.check("https://kаspi.kz/login")!!
        assertTrue(v.findings.any { it.code == "link_homoglyph" })
        assertTrue(v.score >= 55)
    }

    @Test fun ipAddressHost() {
        assertTrue(l.check("http://185.12.44.7/kaspi")!!.score >= 55)
    }

    @Test fun popularIsNotRare() {
        val v = l.check("https://youtube.com/watch?v=1")!!
        assertEquals(Level.SAFE, v.level)
    }

    @Test fun rareDomainIsNoted() {
        val v = l.check("https://my-cool-blog.kz")!!
        assertTrue(v.findings.any { it.code == "link_rare" })
        assertEquals(Level.SAFE, v.level)
    }

    @Test fun extractIgnoresAbbreviations() {
        assertTrue(l.extract("т.б. және т.с.с. Сәлем.Қалайсың? e.g. file.txt").isEmpty())
    }

    @Test fun extractFindsSeveral() {
        val f = l.extract("Сайттар: kaspi.kz, https://egov-kz.online/shtraf және 185.1.1.1")
        assertEquals(listOf("kaspi.kz", "egov-kz.online"), f.map { it.host })
    }
}

class PhoneAnalyzerTest {
    private val p = PhoneAnalyzer(Rules.DEFAULT.copy(blockedNumbers = setOf("+77015554567")))

    @Test fun normalizeEight() = assertEquals("+77011234567", p.normalize("8 (701) 123-45-67"))
    @Test fun kazakhMobileIsSafe() = assertEquals(Level.SAFE, p.check("+7 701 123 45 67").level)
    @Test fun reportedIsFraud() = assertEquals(Level.FRAUD, p.check("87015554567").level)
    @Test fun hiddenIsSuspicious() = assertEquals(Level.SUSPICIOUS, p.check(null).level)
    @Test fun foreignIsSuspicious() = assertEquals(Level.SUSPICIOUS, p.check("+44 20 7946 0958").level)
    @Test fun russianMobileIsNotedButSafe() = assertTrue(p.check("+7 916 123 45 67").score in 20..24)
}

class ReportBuilderTest {
    @Test fun kazakhDraftHasEssentials() {
        val t = ReportBuilder.build(ReportDraft("Алматы қ.", "28.11.2026 14:02", Channel.CALL, "+77015554567",
            FraudType.PHONE, 96, "", null, false))
        assertTrue(t.contains("Алматы қ."))
        assertTrue(t.contains("+77015554567"))
        assertTrue(t.contains("ақша аударылған жоқ"))
        assertNotNull(t)
    }
}
