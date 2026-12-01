package kz.qalqan.app.util

import android.Manifest
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kz.qalqan.app.BuildConfig
import kz.qalqan.app.guard.Alerts
import kz.qalqan.app.guard.MessageGuardService

/** What protection is switched on, and the system screens that switch it on. */
object Permissions {

    fun messagesOn(ctx: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun notifyOn(ctx: Context): Boolean = if (Build.VERSION.SDK_INT >= 33) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    val callsSupported: Boolean get() = Build.VERSION.SDK_INT >= 29

    fun callsOn(ctx: Context): Boolean = Build.VERSION.SDK_INT >= 29 &&
        ctx.getSystemService(RoleManager::class.java).let { it.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && it.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) }

    fun callsRoleIntent(ctx: Context): Intent? = if (Build.VERSION.SDK_INT >= 29) {
        ctx.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
    } else null

    val smsSupported: Boolean get() = BuildConfig.SMS_RECEIVER

    fun smsOn(ctx: Context): Boolean = smsSupported &&
        ContextCompat.checkSelfPermission(ctx, "android.permission.RECEIVE_SMS") == PackageManager.PERMISSION_GRANTED

    /** Qalqan opens links when it holds the browser role; it then hands safe links to the real browser. */
    fun linksOn(ctx: Context): Boolean = if (Build.VERSION.SDK_INT >= 29) {
        ctx.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_BROWSER)
    } else {
        Browsers.defaultHandler(ctx) == ctx.packageName
    }

    fun linksRoleIntent(ctx: Context): Intent = if (Build.VERSION.SDK_INT >= 29) {
        ctx.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_BROWSER)
    } else {
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
    }

    fun fullScreenOn(ctx: Context): Boolean = Alerts.canFullScreen(ctx)

    fun fullScreenIntent(ctx: Context): Intent? = if (Build.VERSION.SDK_INT >= 34) {
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}"))
    } else null

    fun messagesIntent(ctx: Context): Intent = if (Build.VERSION.SDK_INT >= 30) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(ctx, MessageGuardService::class.java).flattenToString())
    } else {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    /** "App info" page: battery limits, autostart and, for sideloaded APKs, "Allow restricted settings". */
    fun appDetailsIntent(ctx: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    fun appNotificationSettings(ctx: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)

    /** Protection counts as complete when messages are read and alerts can be shown. */
    fun coreOn(ctx: Context): Boolean = (messagesOn(ctx) || smsOn(ctx)) && notifyOn(ctx)
}
