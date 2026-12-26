package kz.qalqan.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.CreditScore
import androidx.compose.material.icons.outlined.CurrencyBitcoin
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.qalqan.app.LocalResume
import kz.qalqan.app.NavModel
import kz.qalqan.app.R
import kz.qalqan.app.Screen
import kz.qalqan.app.graph
import kz.qalqan.app.ui.adviceFor
import kz.qalqan.app.ui.components.AttentionRing
import kz.qalqan.app.ui.components.LevelTag
import kz.qalqan.app.ui.components.OrnamentPattern
import kz.qalqan.app.ui.components.QButton
import kz.qalqan.app.ui.components.QCard
import kz.qalqan.app.ui.components.ScreenTitle
import kz.qalqan.app.ui.components.highlighted
import kz.qalqan.app.ui.findingText
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.ui.theme.levelColor
import kz.qalqan.app.ui.typeDesc
import kz.qalqan.app.ui.typeLabel
import kz.qalqan.app.util.Permissions
import kz.qalqan.app.util.Browsers
import kz.qalqan.engine.Channel
import kz.qalqan.engine.Finding
import kz.qalqan.engine.FraudType
import kz.qalqan.engine.Level

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Q.White,
    unfocusedContainerColor = Q.White,
    focusedBorderColor = Q.Sky,
    unfocusedBorderColor = Q.Border,
    cursorColor = Q.Night,
)

private fun clipboardText(ctx: Context): String =
    ctx.getSystemService(ClipboardManager::class.java)?.primaryClip?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()

@Composable
fun CheckScreen(nav: NavModel, initial: String) {
    val ctx = LocalContext.current
    var text by rememberSaveable { mutableStateOf(initial) }
    val analyzer = ctx.graph.rules.analyzer
    val v = remember(text, analyzer) { if (text.isBlank()) null else analyzer.analyze(text, Channel.MANUAL) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.check_title))
        Row(
            Modifier.padding(horizontal = 20.dp).heightIn(min = 40.dp).clickable(role = Role.Button) { nav.go(Screen.Types) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.check_types_link), style = MaterialTheme.typography.labelMedium)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Q.Night, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.check_hint)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { text = clipboardText(ctx) }) { Text(stringResource(R.string.check_paste), color = Q.Night) }
                if (text.isNotEmpty()) TextButton(onClick = { text = "" }) { Text(stringResource(R.string.check_clear), color = Q.Muted) }
            }
            if (v != null) {
                QCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        AttentionRing(v.score, 92.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LevelTag(v.level, big = true)
                            Text(
                                stringResource(R.string.check_type, v.type?.let { stringResource(typeLabel(it)) } ?: stringResource(R.string.check_type_none)),
                                style = MaterialTheme.typography.labelMedium, color = Q.Muted,
                            )
                            Text(stringResource(adviceFor(v.level, v.type)), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    v.worstLink?.let { l ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Q.Mist)
                                .clickable(role = Role.Button) { nav.go(Screen.Link(l.raw)) }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.Link, null, tint = Q.Night)
                            Column(Modifier.weight(1f)) {
                                Text(l.host, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.check_link_row, stringResource(kz.qalqan.app.ui.levelLabel(l.level)), l.score), style = MaterialTheme.typography.labelMedium)
                            }
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Q.Night)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
                    Text(highlighted(text, v.spans), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.check_legend), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                    if (v.level >= Level.SUSPICIOUS) {
                        QButton(stringResource(R.string.check_report), onClick = { nav.go(Screen.Report(text = text)) }, modifier = Modifier.fillMaxWidth(), container = Q.Night, content = Q.White)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun LinkScreen(nav: NavModel, initial: String, channel: Channel) {
    val ctx = LocalContext.current
    val g = ctx.graph
    var url by rememberSaveable { mutableStateOf(initial) }
    val links = g.rules.analyzer.links
    val v = remember(url, links) { if (url.isBlank()) null else links.check(url.trim()) }
    val events by g.history.events.collectAsStateWithLifecycle()
    val caught = events.filter { it.link != null && !it.falsePositive }.take(10)
    val tick = LocalResume.current
    val gateOn = remember(tick) { Permissions.linksOn(ctx) }
    val roleLauncher = rememberRoleLauncher()

    // A QR scan opens this screen: remember risky results like any background catch.
    LaunchedEffect(initial) {
        if (channel == Channel.QR && initial.isNotBlank()) links.check(initial)?.let { g.guard.recordLink(initial, it.score, Channel.QR) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.link_title), stringResource(R.string.link_bg_on), onBack = { nav.back() })
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                placeholder = { Text(stringResource(R.string.link_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = fieldColors(),
            )
            TextButton(onClick = { url = clipboardText(ctx) }) { Text(stringResource(R.string.check_paste), color = Q.Night) }
            if (url.isNotBlank() && v == null) Text(stringResource(R.string.link_none), color = Q.Muted)
            if (v != null) {
                QCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        AttentionRing(v.score, 84.dp)
                        Column {
                            Text(v.host, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            LevelTag(v.level, big = true)
                        }
                    }
                    v.findings.forEach { f -> FindingRow(f) }
                    if (v.level == Level.SAFE) {
                        QButton(stringResource(R.string.link_open), onClick = { Browsers.open(ctx, v.raw) }, modifier = Modifier.fillMaxWidth(), container = Q.Mist)
                    }
                }
            }
            if (!gateOn) {
                QCard(color = Q.Night) {
                    Text(stringResource(R.string.link_gate_setup), style = MaterialTheme.typography.titleMedium, color = Q.White)
                    Text(stringResource(R.string.link_gate_setup_desc), style = MaterialTheme.typography.bodyMedium, color = Q.White)
                    QButton(stringResource(R.string.perm_grant), onClick = {
                        Browsers.rememberCurrent(ctx)
                        roleLauncher(Permissions.linksRoleIntent(ctx))
                    })
                }
            }
            QCard {
                Text(stringResource(R.string.link_caught), style = MaterialTheme.typography.titleMedium)
                if (caught.isEmpty()) Text(stringResource(R.string.link_caught_empty), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                caught.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(levelColor(e.level)))
                        Column(Modifier.weight(1f)) {
                            Text(e.link!!.substringAfter("://").substringBefore('/'), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${stringResource(kz.qalqan.app.ui.channelLabel(e.channel))} · ${formatTime(e.time)}", style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                        }
                        Text("${e.score}%", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun FindingRow(f: Finding) {
    val ctx = LocalContext.current
    val text = findingText(ctx, f) ?: return
    val (bg, icon) = when {
        f.weight <= 0 -> Q.Safe to Icons.Outlined.Check
        f.weight >= 30 -> Q.Fraud to Icons.Outlined.PriorityHigh
        else -> Q.Suspicious to Icons.Outlined.PriorityHigh
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

fun typeIcon(t: FraudType): ImageVector = when (t) {
    FraudType.PHONE -> Icons.Outlined.Call
    FraudType.SMS_PHISHING -> Icons.Outlined.Sms
    FraudType.WEB_PHISHING -> Icons.Outlined.Language
    FraudType.MESSENGER -> Icons.Outlined.Forum
    FraudType.CARD -> Icons.Outlined.CreditCard
    FraudType.FAKE_ACCOUNT -> Icons.Outlined.PersonOff
    FraudType.JOB -> Icons.Outlined.Work
    FraudType.INVESTMENT -> Icons.Outlined.ShowChart
    FraudType.CRYPTO -> Icons.Outlined.CurrencyBitcoin
    FraudType.GIVEAWAY -> Icons.Outlined.CardGiftcard
    FraudType.QR -> Icons.Outlined.QrCode2
    FraudType.DELIVERY -> Icons.Outlined.LocalShipping
    FraudType.GOV_IMPERSONATION -> Icons.Outlined.AccountBalance
    FraudType.DROPPER -> Icons.Outlined.SwapHoriz
    FraudType.LOAN -> Icons.Outlined.CreditScore
    FraudType.PYRAMID -> Icons.Outlined.Groups
    FraudType.SIM_SWAP -> Icons.Outlined.SimCard
    FraudType.IDENTITY -> Icons.Outlined.Badge
    FraudType.BLACKMAIL -> Icons.Outlined.ReportProblem
    FraudType.DRUG_JOB -> Icons.Outlined.Dangerous
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypesScreen(nav: NavModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.types_title), onBack = { nav.back() })
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Q.Sky)) {
                OrnamentPattern(Q.Night, 0.08f, Modifier.matchParentSize())
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("${FraudType.entries.size}", style = MaterialTheme.typography.displayLarge)
                    Text(stringResource(R.string.types_banner), style = MaterialTheme.typography.titleSmall)
                }
            }
            QCard {
                Text(stringResource(R.string.types_active), style = MaterialTheme.typography.titleMedium)
                FraudType.entries.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        kz.qalqan.app.ui.components.IconTile(typeIcon(t))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(typeLabel(t)), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(typeDesc(t)), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                        }
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Q.Safe), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Check, stringResource(R.string.status_on), tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            QCard {
                Text(stringResource(R.string.types_next), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    stringArrayResource(R.array.next_types).forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelMedium,
                            color = Q.Muted,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Q.Mist).padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
