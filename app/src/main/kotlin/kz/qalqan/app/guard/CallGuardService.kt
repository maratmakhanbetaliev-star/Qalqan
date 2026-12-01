package kz.qalqan.app.guard

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import kz.qalqan.app.graph
import kz.qalqan.engine.Level
import kotlinx.coroutines.launch

/**
 * Checks the caller's number before the phone rings. Android gives screening
 * apps the number only, never the audio. Known fraud numbers can be silenced;
 * anything suspicious opens the Qalqan warning while the phone rings.
 *
 * The answer is given asynchronously: the system allows about 5 seconds, and
 * in a cold process the saved settings (blocked numbers, switches) must be
 * read from disk first.
 */
class CallGuardService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        val allow = CallResponse.Builder().build()
        val incoming = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            details.callDirection == Call.Details.DIRECTION_INCOMING
        if (!incoming) {
            respondToCall(details, allow)
            return
        }
        val g = applicationContext.graph
        val number = details.handle?.schemeSpecificPart
        g.scope.launch {
            val response = runCatching {
                val prefs = g.settings.awaitLoaded()
                if (!prefs.guardCalls) return@runCatching allow
                val v = g.guard.inspectCall(number, prefs.userBlocked)
                val block = v.level == Level.FRAUD && prefs.autoBlock &&
                    v.findings.any { it.code == "phone_reported" || it.code == "phone_user_blocked" }
                if (block) {
                    CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                } else {
                    allow
                }
            }.getOrDefault(allow)
            runCatching { respondToCall(details, response) }
        }
    }
}
