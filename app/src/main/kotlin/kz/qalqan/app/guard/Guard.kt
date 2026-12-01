package kz.qalqan.app.guard

import android.content.Context
import kz.qalqan.app.Graph
import kz.qalqan.app.data.Event
import kz.qalqan.engine.Channel
import kz.qalqan.engine.FraudType
import kz.qalqan.engine.Level
import kz.qalqan.engine.PhoneVerdict
import kz.qalqan.engine.Verdict

/** Shared entry point for every background check: analyse, remember, warn. */
class Guard(private val context: Context, private val g: Graph) {

    /** Checks a message. Safe messages are counted but not stored. */
    fun inspectMessage(text: String, channel: Channel, source: String, sender: String, notify: Boolean = true): Verdict {
        val v = g.rules.analyzer.analyze(text, channel)
        g.settings.countChecked()
        if (v.level >= Level.SUSPICIOUS) {
            val e = g.history.add(
                Event(
                    id = System.currentTimeMillis() * 10 + (text.hashCode() and 7),
                    time = System.currentTimeMillis(),
                    channel = channel,
                    source = source,
                    sender = sender,
                    text = text.take(600),
                    score = v.score,
                    type = v.type,
                    link = v.worstLink?.takeIf { it.score >= Level.SUSPICIOUS.min }?.raw,
                ),
            )
            if (notify) Alerts.message(context, e)
        }
        return v
    }

    fun inspectCall(number: String?, userBlocked: Set<String>): PhoneVerdict {
        val v = g.rules.phone(userBlocked).check(number)
        if (v.level >= Level.SUSPICIOUS) {
            val e = g.history.add(
                Event(
                    id = System.currentTimeMillis() * 10 + 9,
                    time = System.currentTimeMillis(),
                    channel = Channel.CALL,
                    source = "",
                    sender = v.number,
                    text = "",
                    score = v.score,
                    type = FraudType.PHONE,
                    link = null,
                ),
            )
            Alerts.call(context, e, v)
        }
        return v
    }

    /** A link opened through the link gate or scanned from a QR code. */
    fun recordLink(raw: String, score: Int, channel: Channel) {
        if (score < Level.SUSPICIOUS.min) return
        g.history.add(
            Event(
                id = System.currentTimeMillis() * 10 + 5,
                time = System.currentTimeMillis(),
                channel = channel,
                source = "",
                sender = "",
                text = raw.take(300),
                score = score,
                type = if (channel == Channel.QR) FraudType.QR else FraudType.WEB_PHISHING,
                link = raw.take(300),
            ),
        )
    }
}
