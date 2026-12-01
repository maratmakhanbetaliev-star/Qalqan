package kz.qalqan.app.ui.screens

import android.Manifest
import android.app.LocaleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.qalqan.app.BuildConfig
import kz.qalqan.app.LocalResume
import kz.qalqan.app.NavModel
import kz.qalqan.app.R
import kz.qalqan.app.graph
import kz.qalqan.app.ui.components.IconTile
import kz.qalqan.app.ui.components.OrnamentPattern
import kz.qalqan.app.ui.components.QButton
import kz.qalqan.app.ui.components.QCard
import kz.qalqan.app.ui.components.ScreenTitle
import kz.qalqan.app.ui.components.ShieldMark
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.util.Browsers
import kz.qalqan.app.util.Permissions

/** Launches a system screen (role request, settings page) and ignores the result: states are re-read on resume. */
@Composable
fun rememberRoleLauncher(): (Intent?) -> Unit {
    val ctx = LocalContext.current
    val l = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    return { intent ->
        if (intent != null) {
            try { l.launch(intent) } catch (_: ActivityNotFoundException) {
                runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
            }
        }
    }
}

private data class Perm(
    val icon: ImageVector,
    val title: Int,
    val desc: Int,
    val supported: Boolean,
    val on: Boolean,
    val grant: () -> Unit,
)

/** Every permission with why it is needed, its state, and a button. */
@Composable
fun PermissionList() {
    val ctx = LocalContext.current
    val tick = LocalResume.current
    val launch = rememberRoleLauncher()
    var explainListener by remember { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val perms = remember(tick) {
        listOf(
            Perm(Icons.Outlined.Sms, R.string.perm_notif_access, R.string.perm_notif_access_desc, true, Permissions.messagesOn(ctx)) { explainListener = true },
            Perm(Icons.Outlined.Notifications, R.string.perm_post, R.string.perm_post_desc, true, Permissions.notifyOn(ctx)) {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else launch(Permissions.appNotificationSettings(ctx))
            },
            Perm(Icons.Outlined.Call, R.string.perm_calls, R.string.perm_calls_desc, Permissions.callsSupported, Permissions.callsOn(ctx)) {
                launch(Permissions.callsRoleIntent(ctx))
            },
            Perm(Icons.Outlined.Visibility, R.string.perm_fullscreen, R.string.perm_fullscreen_desc, Build.VERSION.SDK_INT >= 34, Permissions.fullScreenOn(ctx)) {
                launch(Permissions.fullScreenIntent(ctx))
            },
            Perm(Icons.Outlined.Link, R.string.perm_links, R.string.perm_links_desc, true, Permissions.linksOn(ctx)) {
                Browsers.rememberCurrent(ctx)
                launch(Permissions.linksRoleIntent(ctx))
            },
            Perm(Icons.Outlined.Lock, R.string.perm_sms, R.string.perm_sms_desc, Permissions.smsSupported, Permissions.smsOn(ctx)) {
                smsLauncher.launch("android.permission.RECEIVE_SMS")
            },
        ).filter { it.supported || it.title == R.string.perm_calls }
    }

    QCard(padding = 4.dp) {
        perms.forEachIndexed { i, p ->
            if (i > 0) HorizontalDivider(color = Q.Line, modifier = Modifier.padding(horizontal = 14.dp))
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(p.icon)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(p.title), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(p.desc), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                }
                when {
                    !p.supported -> Text(stringResource(R.string.perm_unsupported), style = MaterialTheme.typography.labelSmall, color = Q.Muted)
                    p.on -> Text(stringResource(R.string.perm_granted), style = MaterialTheme.typography.labelMedium, color = Q.Safe)
                    else -> QButton(stringResource(R.string.perm_grant), onClick = p.grant)
                }
            }
        }
    }

    if (explainListener) {
        AlertDialog(
            onDismissRequest = { explainListener = false },
            title = { Text(stringResource(R.string.notif_access_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.notif_access_body))
                    if (Build.VERSION.SDK_INT >= 33) {
                        // An APK installed outside a store gets this switch only after "Allow restricted settings".
                        Text(stringResource(R.string.restricted_hint), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                        TextButton(onClick = { explainListener = false; launch(Permissions.appDetailsIntent(ctx)) }) {
                            Text(stringResource(R.string.open_app_info), color = Q.Night)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { explainListener = false; launch(Permissions.messagesIntent(ctx)) }) {
                    Text(stringResource(R.string.onb_next), color = Q.Night)
                }
            },
            dismissButton = {
                TextButton(onClick = { explainListener = false }) { Text(stringResource(R.string.onb_later), color = Q.Muted) }
            },
            containerColor = Q.White,
        )
    }
}

@Composable
fun PermissionsScreen(nav: NavModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.perm_title), stringResource(R.string.perm_sub), onBack = { nav.back() })
        Column(Modifier.padding(16.dp)) { PermissionList() }
    }
}

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(0) }
    if (page == 0) {
        Box(Modifier.fillMaxSize().background(Q.Sky)) {
            OrnamentPattern(Q.Night, 0.08f)
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(Modifier.weight(1f))
                ShieldMark(120.dp)
                Text(stringResource(R.string.onb_title), style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(R.string.slogan), style = MaterialTheme.typography.titleMedium)
                QCard {
                    Text(stringResource(R.string.onb_privacy_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.onb_privacy_body), style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.weight(1f))
                QButton(stringResource(R.string.onb_next), onClick = { page = 1 }, modifier = Modifier.fillMaxWidth(), container = Q.Night, content = Q.White)
            }
        }
    } else {
        Column(
            Modifier.fillMaxSize().background(Q.Mist).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()),
        ) {
            ScreenTitle(stringResource(R.string.perm_title), stringResource(R.string.perm_sub))
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PermissionList()
                QButton(stringResource(R.string.onb_start), onClick = onDone, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.onb_later), color = Q.Muted) }
            }
        }
    }
}

@Composable
fun SettingsScreen(nav: NavModel) {
    val ctx = LocalContext.current
    val g = ctx.graph
    val prefs by g.settings.current.collectAsStateWithLifecycle()
    var showPrivacy by remember { mutableStateOf(false) }
    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text(stringResource(R.string.privacy_title)) },
            text = {
                Text(
                    stringResource(R.string.privacy_full),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.alert_close), color = Q.Night) }
            },
            containerColor = Q.White,
        )
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.settings_title))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Q.Sky)) {
                OrnamentPattern(Q.Night, 0.08f, Modifier.matchParentSize())
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ShieldMark(40.dp)
                    Column {
                        Text(stringResource(R.string.privacy_banner_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.privacy_banner_sub), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            QCard(padding = 4.dp) {
                Toggle(R.string.set_messages, R.string.set_messages_desc, prefs.guardMessages) { g.settings.setGuardMessages(it) }
                HorizontalDivider(color = Q.Line, modifier = Modifier.padding(horizontal = 14.dp))
                Toggle(R.string.set_calls, R.string.set_calls_desc, prefs.guardCalls) { g.settings.setGuardCalls(it) }
                HorizontalDivider(color = Q.Line, modifier = Modifier.padding(horizontal = 14.dp))
                Toggle(R.string.set_autoblock, R.string.set_autoblock_desc, prefs.autoBlock) { g.settings.setAutoBlock(it) }
                HorizontalDivider(color = Q.Line, modifier = Modifier.padding(horizontal = 14.dp))
                Toggle(R.string.set_links, R.string.set_links_desc, prefs.guardLinks) { g.settings.setGuardLinks(it) }
            }
            Text(stringResource(R.string.set_permissions), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            PermissionList()
            if (Build.VERSION.SDK_INT >= 33) {
                QCard {
                    Text(stringResource(R.string.set_language), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QButton(stringResource(R.string.lang_kk), onClick = { setLanguage(ctx, "kk") }, modifier = Modifier.weight(1f), container = Q.Mist)
                        QButton(stringResource(R.string.lang_ru), onClick = { setLanguage(ctx, "ru") }, modifier = Modifier.weight(1f), container = Q.Mist)
                    }
                }
            }
            QCard {
                Text(stringResource(R.string.battery_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.battery_body), style = MaterialTheme.typography.bodyMedium)
                QButton(
                    stringResource(R.string.open_app_info),
                    onClick = { runCatching { ctx.startActivity(Permissions.appDetailsIntent(ctx)) } },
                    container = Q.Mist,
                )
            }
            QCard {
                Text(stringResource(R.string.set_blocked, prefs.userBlocked.size), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.set_rules, g.rules.rules.version), style = MaterialTheme.typography.bodyMedium)
                QButton(stringResource(R.string.set_clear_history), onClick = { g.history.clear() }, container = Q.Mist)
            }
            TextButton(onClick = { showPrivacy = true }) { Text(stringResource(R.string.privacy_title), color = Q.Night) }
            Text(stringResource(R.string.set_legal), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
            Text(stringResource(R.string.set_about, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
            Text(stringResource(R.string.set_licenses), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun setLanguage(ctx: android.content.Context, tag: String) {
    if (Build.VERSION.SDK_INT >= 33) {
        ctx.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
    }
}

@Composable
private fun Toggle(title: Int, desc: Int, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(desc), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
        }
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Q.Sky, checkedThumbColor = Q.White, checkedBorderColor = Q.Sky),
        )
    }
}
