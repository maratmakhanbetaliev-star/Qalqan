package kz.qalqan.app.guard

import android.Manifest
import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kz.qalqan.app.BuildConfig
import kz.qalqan.app.graph
import kz.qalqan.engine.Channel
import kotlinx.coroutines.launch

/**
 * Reads incoming message notifications (SMS app, WhatsApp, Telegram, ...) and
 * checks the newest message on the phone. Only risky messages are kept, as a
 * short excerpt, in local history.
 */
class MessageGuardService : NotificationListenerService() {

    private val recent = ArrayDeque<Int>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val g = applicationContext.graph
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0 || sbn.isOngoing) return

        val pkg = sbn.packageName
        val isSms = pkg in SMS_APPS || pkg == runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull()
        val isMessenger = pkg in MESSENGERS
        if (!isSms && !isMessenger && n.category != Notification.CATEGORY_MESSAGE) return
        // In the "full" build SMS is read directly by SmsGuardReceiver: don't warn twice.
        if (isSms && BuildConfig.SMS_RECEIVER &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        ) return

        val text = latestText(n)?.trim().orEmpty()
        if (text.length < 8) return
        val key = (pkg + text).hashCode()
        synchronized(recent) {
            if (key in recent) return
            recent.addLast(key)
            if (recent.size > 60) recent.removeFirst()
        }
        val sender = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val source = appLabel(pkg)
        g.scope.launch {
            // Cold process: wait for the saved switches before deciding.
            if (!g.settings.awaitLoaded().guardMessages) return@launch
            g.guard.inspectMessage(text, if (isSms) Channel.SMS else Channel.MESSENGER, source, sender)
        }
    }

    /**
     * Some phones (Xiaomi, Huawei, Oppo...) unbind the listener when they kill
     * the process. Ask the system to bind again so protection does not stop
     * silently.
     */
    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        runCatching { requestRebind(ComponentName(this, MessageGuardService::class.java)) }
    }

    private fun latestText(n: Notification): String? {
        NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
            ?.messages?.lastOrNull()?.text?.let { return it.toString() }
        val e = n.extras
        return (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString()
    }

    private fun appLabel(pkg: String): String = runCatching {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    companion object {
        val SMS_APPS = setOf(
            "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms",
            "com.android.messaging", "com.miui.smsextra", "com.xiaomi.mms", "com.huawei.message",
            "com.hihonor.mms", "com.oneplus.mms", "com.coloros.mms", "com.realme.mms", "com.transsion.message",
            "com.vivo.message", "com.motorola.messaging", "com.sonyericsson.conversations", "com.asus.message",
        )
        val MESSENGERS = setOf(
            "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.telegram.messenger.web",
            "org.thunderdog.challegram", "org.telegram.plus", "com.viber.voip", "com.instagram.android",
            "com.facebook.orca", "com.vkontakte.android", "com.imo.android.imoim", "com.skype.raider",
            "ru.oneme.app", "com.discord", "jp.naver.line.android", "com.wechat", "com.tencent.mm",
        )
    }
}
