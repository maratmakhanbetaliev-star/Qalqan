package kz.qalqan.engine

/**
 * Judges an incoming caller's number. Android does not let apps hear a call,
 * so the call guard works from the number alone: reported numbers, hidden
 * numbers and foreign numbers posing as local ones.
 */
class PhoneAnalyzer(private val rules: Rules = Rules.DEFAULT, private val userBlocked: Set<String> = emptySet()) {

    /** +7XXXXXXXXXX for Kazakh/Russian numbers written with 8 or 7, otherwise + and digits. */
    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val digits = raw.filter { it.isDigit() }
        val plus = raw.trim().startsWith("+")
        return when {
            digits.length == 11 && (digits.startsWith("8") || digits.startsWith("7")) && !plus -> "+7" + digits.drop(1)
            plus -> "+$digits"
            digits.length == 10 && digits.startsWith("7") -> "+7$digits"
            else -> digits
        }
    }

    fun check(raw: String?): PhoneVerdict {
        val n = normalize(raw)
        val f = mutableListOf<Finding>()
        when {
            n.isEmpty() -> f += Finding("phone_hidden", 30)
            n in userBlocked -> f += Finding("phone_user_blocked", 90)
            n in rules.blockedNumbers -> f += Finding("phone_reported", 90)
            !n.startsWith("+") && n.length <= 6 -> f += Finding("phone_service", 0)
            n.startsWith("+7") && n.length == 12 -> {
                when (n[2]) {
                    '7', '6' -> f += Finding("phone_kz", 0)
                    '8' -> f += Finding("phone_toll_free", 0)
                    '9', '3', '4' -> f += Finding("phone_ru", 20)
                    else -> f += Finding("phone_unusual", 25)
                }
            }
            n.startsWith("+") -> f += Finding("phone_foreign", 35, n.take(4))
            else -> f += Finding("phone_unusual", 25)
        }
        return PhoneVerdict(n, (3 + f.sumOf { it.weight }).coerceIn(0, 99), f)
    }
}
