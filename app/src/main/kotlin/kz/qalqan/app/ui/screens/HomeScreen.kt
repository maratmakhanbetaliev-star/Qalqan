package kz.qalqan.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.qalqan.app.LocalResume
import kz.qalqan.app.NavModel
import kz.qalqan.app.R
import kz.qalqan.app.Screen
import kz.qalqan.app.data.Event
import kz.qalqan.app.graph
import kz.qalqan.app.ui.alert.AlertActivity
import kz.qalqan.app.ui.channelLabel
import kz.qalqan.app.ui.components.AttentionRing
import kz.qalqan.app.ui.components.LevelTag
import kz.qalqan.app.ui.components.OrnamentPattern
import kz.qalqan.app.ui.components.QButton
import kz.qalqan.app.ui.components.Radar
import kz.qalqan.app.ui.components.ShieldMark
import kz.qalqan.app.ui.qr.QrScanActivity
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.ui.typeLabel
import kz.qalqan.app.util.Permissions
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("dd.MM HH:mm")
fun formatTime(ms: Long): String = timeFmt.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

@Composable
fun HomeScreen(nav: NavModel) {
    val ctx = LocalContext.current
    val g = ctx.graph
    val prefs by g.settings.current.collectAsStateWithLifecycle()
    val events by g.history.events.collectAsStateWithLifecycle()
    val tick = LocalResume.current
    val core = remember(tick) { Permissions.coreOn(ctx) }
    val msgs = remember(tick) { Permissions.messagesOn(ctx) || Permissions.smsOn(ctx) }
    val calls = remember(tick) { Permissions.callsOn(ctx) }
    val links = remember(tick) { Permissions.linksOn(ctx) }
    val recent = events.filter { !it.falsePositive }.take(20)

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(Q.Sky),
            ) {
                OrnamentPattern(Q.Night, 0.08f, Modifier.matchParentSize())
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShieldMark(28.dp)
                        Text(stringResource(R.string.slogan), style = MaterialTheme.typography.labelMedium)
                    }
                    Radar(160.dp, Modifier.padding(top = 8.dp))
                    Text(
                        stringResource(if (core) R.string.home_protected else R.string.home_partial),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        stringResource(R.string.home_today, prefs.checkedToday()),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (!core) {
                        QButton(
                            stringResource(R.string.home_fix),
                            onClick = { nav.go(Screen.Permissions) },
                            container = Q.Night,
                            content = Q.White,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChannelCard(Icons.Outlined.Call, stringResource(R.string.ch_call), calls && prefs.guardCalls, Modifier.weight(1f)) { nav.go(Screen.Permissions) }
                ChannelCard(Icons.Outlined.Sms, stringResource(R.string.ch_messenger), msgs && prefs.guardMessages, Modifier.weight(1f)) { nav.go(Screen.Permissions) }
                ChannelCard(Icons.Outlined.Link, stringResource(R.string.ch_browser), (links || msgs) && prefs.guardLinks, Modifier.weight(1f)) { nav.go(Screen.Link()) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Outlined.Description, stringResource(R.string.action_check_text), Modifier.weight(1f)) { nav.go(Screen.Check()) }
                QuickAction(Icons.Outlined.QrCodeScanner, stringResource(R.string.action_scan_qr), Modifier.weight(1f)) {
                    ctx.startActivity(Intent(ctx, QrScanActivity::class.java))
                }
                QuickAction(Icons.Outlined.Link, stringResource(R.string.action_check_link), Modifier.weight(1f)) { nav.go(Screen.Link()) }
            }
        }
        item {
            Text(
                stringResource(R.string.home_recent),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
            )
        }
        if (recent.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.home_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Q.Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        items(recent, key = { it.id }) { e ->
            EventRow(e) {
                ctx.startActivity(Intent(ctx, AlertActivity::class.java).putExtra(AlertActivity.EXTRA_EVENT, e.id))
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun EventRow(e: Event, onClick: () -> Unit) {
    val title = e.sender.ifBlank { e.link?.substringAfter("://")?.substringBefore('/') ?: stringResource(channelLabel(e.channel)) }
    val meta = buildList {
        add(stringResource(channelLabel(e.channel)))
        add(formatTime(e.time))
        e.type?.let { add(stringResource(typeLabel(it))) }
    }.joinToString(" · ")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)).background(Q.White)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AttentionRing(e.score, 48.dp, stroke = 5.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = MaterialTheme.typography.bodySmall, color = Q.Muted, maxLines = 2)
        }
        LevelTag(e.level)
    }
}

@Composable
private fun ChannelCard(icon: ImageVector, name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Q.White).clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Q.Night)
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) Q.Safe else Q.Border))
        }
        Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(stringResource(if (on) R.string.status_on else R.string.status_off), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).background(Q.Night).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = Q.Sky, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = Q.White, maxLines = 1)
    }
}
