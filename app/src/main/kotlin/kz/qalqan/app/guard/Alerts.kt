package kz.qalqan.app.guard

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kz.qalqan.app.R
import kz.qalqan.app.data.Event
import kz.qalqan.app.ui.alert.AlertActivity
import kz.qalqan.app.ui.channelLabel
import kz.qalqan.engine.Level
import kz.qalqan.engine.PhoneVerdict

/** Builds Qalqan's own notifications. Red, loud alerts only for confirmed fraud. */
object Alerts {
    private const val CH_ALERTS = "alerts"
    private const val CH_QUIET = "quiet"
    private val FRAUD_VIBRATION = longArrayOf(0, 400, 150, 400, 150, 600)

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERTS, context.getString(R.string.notif_channel_alerts), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.notif_channel_alerts_desc)
                enableVibration(true)
                vibrationPattern = FRAUD_VIBRATION
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_QUIET, context.getString(R.string.notif_channel_quiet), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.notif_channel_quiet_desc)
            },
        )
    }

    private fun openAlert(context: Context, e: Event): PendingIntent = PendingIntent.getActivity(
        context,
        e.id.toInt(),
        Intent(context, AlertActivity::class.java)
            .putExtra(AlertActivity.EXTRA_EVENT, e.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun message(context: Context, e: Event) {
        val title = when (e.level) {
            Level.FRAUD -> context.getString(R.string.notif_title_fraud, e.score)
            Level.DANGEROUS -> context.getString(R.string.notif_title_dangerous, e.score)
            else -> context.getString(R.string.notif_title_suspicious, e.score)
        }
        val from = listOf(e.source, e.sender).filter { it.isNotBlank() }.distinct().joinToString(" · ")
            .ifBlank { context.getString(channelLabel(e.channel)) }
        val loud = e.level >= Level.DANGEROUS
        val n = NotificationCompat.Builder(context, if (loud) CH_ALERTS else CH_QUIET)
            .setSmallIcon(R.drawable.ic_stat_qalqan)
            .setColor(ContextCompat.getColor(context, if (e.level == Level.FRAUD) R.color.fraud_red else R.color.sky))
            .setContentTitle(title)
            .setContentText(from)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$from\n${context.getString(R.string.alert_msg_advice)}"))
            .setPriority(if (loud) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(openAlert(context, e))
            .addAction(0, context.getString(R.string.notif_open), openAlert(context, e))
            .apply { if (e.level == Level.FRAUD) setVibrate(FRAUD_VIBRATION) }
            .build()
        post(context, e.id.toInt(), n)
    }

    fun call(context: Context, e: Event, v: PhoneVerdict) {
        val number = v.number.ifBlank { "—" }
        val pi = openAlert(context, e)
        val n = NotificationCompat.Builder(context, CH_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_qalqan)
            .setColor(ContextCompat.getColor(context, if (e.level == Level.FRAUD) R.color.fraud_red else R.color.sky))
            .setContentTitle(context.getString(R.string.notif_title_call, number))
            .setContentText(context.getString(R.string.alert_call_advice))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.alert_call_advice)))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setTimeoutAfter(120_000)
            .setContentIntent(pi)
            .apply {
                if (canFullScreen(context)) setFullScreenIntent(pi, true)
                if (e.level == Level.FRAUD) setVibrate(FRAUD_VIBRATION)
            }
            .build()
        post(context, e.id.toInt(), n)
    }

    fun canFullScreen(context: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    private fun post(context: Context, id: Int, n: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
        }
    }
}
