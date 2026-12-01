package kz.qalqan.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import kz.qalqan.app.R
import kz.qalqan.app.graph

/** Finds the user's real browser and opens a checked link in it. */
object Browsers {

    private val probe: Intent
        get() = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/")).addCategory(Intent.CATEGORY_BROWSABLE)

    fun defaultHandler(ctx: Context): String? =
        ctx.packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName

    fun installed(ctx: Context): List<String> =
        ctx.packageManager.queryIntentActivities(probe, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
            .filter { it != ctx.packageName && it != "android" }
            .distinct()

    /** Remembers the current default browser before Qalqan takes the role, so links go back to it. */
    fun rememberCurrent(ctx: Context) {
        val d = defaultHandler(ctx)
        if (d != null && d != ctx.packageName && d != "android") ctx.graph.settings.setBrowserPackage(d)
    }

    fun open(ctx: Context, url: String) {
        val uri = Uri.parse(if (url.contains("://")) url else "https://$url")
        val list = installed(ctx)
        val saved = ctx.graph.settings.current.value.browserPackage
        val preferred = listOf(saved, "com.android.chrome", "com.sec.android.app.sbrowser", "org.mozilla.firefox",
            "com.yandex.browser", "com.opera.browser", "com.microsoft.emmx", "com.brave.browser")
            .firstOrNull { it.isNotBlank() && it in list } ?: list.firstOrNull()
        if (preferred == null) {
            Toast.makeText(ctx, R.string.gate_no_browser, Toast.LENGTH_SHORT).show()
            return
        }
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(preferred).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(ctx, R.string.gate_no_browser, Toast.LENGTH_SHORT).show()
        }
    }
}
