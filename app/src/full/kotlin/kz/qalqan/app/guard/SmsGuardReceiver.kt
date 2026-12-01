package kz.qalqan.app.guard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kz.qalqan.app.graph
import kz.qalqan.engine.Channel
import kotlinx.coroutines.launch

/** "full" flavor: checks each SMS the moment it arrives. The SMS itself is not changed or stored. */
class SmsGuardReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val g = context.graph
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // A long SMS arrives in several parts from the same sender: join them.
        val messages = parts.filterNotNull()
            .groupBy { it.originatingAddress.orEmpty() }
            .map { (sender, msgs) -> sender to msgs.joinToString("") { it.messageBody.orEmpty() } }
            .filter { it.second.isNotBlank() }
        if (messages.isEmpty()) return
        val pending = goAsync()
        g.scope.launch {
            try {
                // Cold process: wait for the saved switches before deciding.
                if (!g.settings.awaitLoaded().guardMessages) return@launch
                messages.forEach { (sender, text) -> g.guard.inspectMessage(text, Channel.SMS, "SMS", sender) }
            } finally {
                pending.finish()
            }
        }
    }
}
