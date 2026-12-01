package kz.qalqan.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.qalqan.app.NavModel
import kz.qalqan.app.R
import kz.qalqan.app.data.Relative
import kz.qalqan.app.graph
import kz.qalqan.app.ui.components.OrnamentPattern
import kz.qalqan.app.ui.components.QButton
import kz.qalqan.app.ui.components.QCard
import kz.qalqan.app.ui.components.ScreenTitle
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.engine.Channel
import kz.qalqan.engine.Level
import kz.qalqan.engine.ReportBuilder
import kz.qalqan.engine.ReportDraft
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Opens the user's SMS app addressed to every relative, with [body] filled in. */
fun messageFamily(ctx: Context, body: String): Boolean {
    val people = ctx.graph.family.people.value
    if (people.isEmpty()) {
        Toast.makeText(ctx, R.string.family_none, Toast.LENGTH_LONG).show()
        return false
    }
    val to = people.joinToString(";") { it.phone }
    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$to")).putExtra("sms_body", body).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { ctx.startActivity(i) }.isSuccess
}

@Composable
fun FamilyScreen() {
    val ctx = LocalContext.current
    val g = ctx.graph
    val people by g.family.people.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.family_title), stringResource(R.string.family_sub))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (people.isEmpty()) {
                Text(stringResource(R.string.family_empty), style = MaterialTheme.typography.bodyMedium, color = Q.Muted)
            }
            people.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Q.White).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Q.Sky.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                        Text(p.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                        Text(p.phone, style = MaterialTheme.typography.bodySmall, color = Q.Muted)
                    }
                    IconButton(onClick = { g.family.remove(p) }) { Icon(Icons.Outlined.Delete, stringResource(R.string.family_remove), tint = Q.Muted) }
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp))
                    .border(2.dp, Q.Border, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { adding = true },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Add, null, tint = Q.Night)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.family_add), style = MaterialTheme.typography.labelLarge)
            }
            if (people.isNotEmpty()) {
                QButton(
                    stringResource(R.string.family_test),
                    onClick = { messageFamily(ctx, ctx.getString(R.string.family_msg_template, "—")) },
                    modifier = Modifier.fillMaxWidth(),
                    container = Q.Night,
                    content = Q.White,
                    icon = { Icon(Icons.Outlined.Send, null, tint = Q.Sky) },
                )
            }
            Text(stringResource(R.string.family_note), style = MaterialTheme.typography.bodySmall, color = Q.Muted)
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.family_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.family_name)) }, singleLine = true)
                    OutlinedTextField(
                        phone, { phone = it }, label = { Text(stringResource(R.string.family_phone)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank() && phone.count { it.isDigit() } >= 10,
                    onClick = {
                        g.family.add(Relative(name.trim(), g.rules.phone(emptySet()).normalize(phone)))
                        adding = false
                    },
                ) { Text(stringResource(R.string.family_save), color = Q.Night) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(R.string.family_cancel), color = Q.Muted) } },
            containerColor = Q.White,
        )
    }
}

private val reportTime = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")

@Composable
fun ReportScreen(nav: NavModel, eventId: Long?, text: String) {
    val ctx = LocalContext.current
    val g = ctx.graph
    val prefs by g.settings.current.collectAsStateWithLifecycle()
    val events by g.history.events.collectAsStateWithLifecycle()
    val event = eventId?.let { id -> events.firstOrNull { it.id == id } }
    val manual = remember(text) { if (text.isBlank()) null else g.rules.analyzer.analyze(text) }
    val regions = stringArrayResource(R.array.regions)
    var lost by rememberSaveable { mutableStateOf(false) }
    var amount by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val region = regions.getOrElse(prefs.region) { regions.first() }

    val draft = ReportDraft(
        region = region,
        whenText = reportTime.format(Instant.ofEpochMilli(event?.time ?: System.currentTimeMillis()).atZone(ZoneId.systemDefault())),
        channel = event?.channel ?: Channel.MANUAL,
        counterpart = event?.sender.orEmpty(),
        type = event?.type ?: manual?.type,
        score = event?.score ?: manual?.score ?: 0,
        excerpt = event?.text ?: text,
        link = event?.link ?: manual?.worstLink?.takeIf { it.level >= Level.SUSPICIOUS }?.raw,
        moneyLost = lost,
        amount = amount.filter { it.isDigit() || it == ' ' }.trim(),
    )
    val body = ReportBuilder.build(draft, russian = prefs.reportRussian)

    fun copy() {
        ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("102", body))
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle(stringResource(R.string.report_title), stringResource(R.string.report_sub), onBack = { nav.back() })
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Q.Night)) {
                OrnamentPattern(Q.Sky, 0.2f, Modifier.matchParentSize())
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.report_to), style = MaterialTheme.typography.labelMedium, color = Q.Sky)
                    Text(stringResource(R.string.report_to_value), style = MaterialTheme.typography.titleMedium, color = Q.White)
                    Text(stringResource(R.string.report_region), style = MaterialTheme.typography.labelMedium, color = Q.Sky)
                    Box {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Q.White)
                                .clickable(role = Role.DropdownList) { menu = true }.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(region, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(Icons.Outlined.ExpandMore, null, tint = Q.Night)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            regions.forEachIndexed { i, r ->
                                DropdownMenuItem(text = { Text(r) }, onClick = { g.settings.setRegion(i); menu = false })
                            }
                        }
                    }
                }
            }
            QCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.report_lost), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(lost, { lost = it }, colors = SwitchDefaults.colors(checkedTrackColor = Q.Fraud, checkedThumbColor = Q.White))
                }
                if (lost) {
                    OutlinedTextField(
                        amount, { amount = it }, label = { Text(stringResource(R.string.report_amount)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.report_bank_first), style = MaterialTheme.typography.bodySmall, color = Q.Fraud)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.report_lang_ru), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(prefs.reportRussian, { g.settings.setReportRussian(it) }, colors = SwitchDefaults.colors(checkedTrackColor = Q.Sky, checkedThumbColor = Q.White))
                }
            }
            QCard {
                Text(stringResource(R.string.report_preview), style = MaterialTheme.typography.labelMedium, color = Q.Muted)
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
            QButton(
                stringResource(R.string.report_send_qamqor),
                onClick = {
                    copy()
                    Toast.makeText(ctx, R.string.report_qamqor_hint, Toast.LENGTH_LONG).show()
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(QAMQOR_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                },
                modifier = Modifier.fillMaxWidth(),
                icon = { Icon(Icons.Outlined.Send, null, tint = Q.Night) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QButton(
                    stringResource(R.string.report_call_102),
                    onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:102"))) } },
                    modifier = Modifier.weight(1f), container = Q.White, outline = Q.Border,
                    icon = { Icon(Icons.Outlined.Call, null, tint = Q.Night) },
                )
                QButton(
                    stringResource(R.string.report_copy),
                    onClick = { copy(); Toast.makeText(ctx, R.string.report_copied, Toast.LENGTH_SHORT).show() },
                    modifier = Modifier.weight(1f), container = Q.White, outline = Q.Border,
                    icon = { Icon(Icons.Outlined.ContentCopy, null, tint = Q.Night) },
                )
                QButton(
                    stringResource(R.string.report_share),
                    onClick = {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body), null))
                    },
                    modifier = Modifier.weight(1f), container = Q.White, outline = Q.Border,
                    icon = { Icon(Icons.Outlined.Share, null, tint = Q.Night) },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Official police e-services portal (gov.kz: "Подать заявление в полицию"). */
const val QAMQOR_URL = "https://qamqor.gov.kz/"
