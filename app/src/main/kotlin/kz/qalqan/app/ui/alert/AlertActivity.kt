package kz.qalqan.app.ui.alert

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.qalqan.app.MainActivity
import kz.qalqan.app.R
import kz.qalqan.app.data.Event
import kz.qalqan.app.graph
import kz.qalqan.app.ui.adviceForType
import kz.qalqan.app.ui.channelLabel
import kz.qalqan.app.ui.components.AttentionRing
import kz.qalqan.app.ui.components.OrnamentPattern
import kz.qalqan.app.ui.components.QButton
import kz.qalqan.app.ui.components.ShieldMark
import kz.qalqan.app.ui.components.highlighted
import kz.qalqan.app.ui.levelLabel
import kz.qalqan.app.ui.screens.FindingRow
import kz.qalqan.app.ui.screens.formatTime
import kz.qalqan.app.ui.screens.messageFamily
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.ui.theme.QalqanTheme
import kz.qalqan.app.ui.theme.levelColor
import kz.qalqan.engine.Channel
import kz.qalqan.engine.Level

/**
 * The brand's best-known moment: red screen, Attention ring, three actions.
 * Red only for confirmed fraud; lower levels use the dark "steppe night" ground.
 */
class AlertActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < 27) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        render(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render(intent)
    }

    private fun render(i: Intent) {
        val id = i.getLongExtra(EXTRA_EVENT, -1)
        setContent {
            QalqanTheme {
                val events by graph.history.events.collectAsStateWithLifecycle()
                val e = events.firstOrNull { it.id == id }
                if (e == null) {
                    Box(Modifier.fillMaxSize().background(Q.Night))
                } else {
                    AlertContent(e, onClose = { finish() })
                }
            }
        }
    }

    companion object { const val EXTRA_EVENT = "event" }
}

@Composable
private fun AlertContent(e: Event, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val g = ctx.graph
    val fraud = e.level == Level.FRAUD
    val bg = if (fraud) Brush.verticalGradient(listOf(Color(0xFFE23A2C), Q.FraudDeep)) else Brush.verticalGradient(listOf(Q.Night, Q.Night))
    val verdict = remember(e) { if (e.text.isNotBlank()) g.rules.analyzer.analyze(e.text, e.channel) else null }
    val phone = remember(e) { if (e.channel == Channel.CALL) g.rules.phone(g.settings.current.value.userBlocked).check(e.sender) else null }
    val linkVerdict = remember(e) { e.link?.let { g.rules.analyzer.links.check(it) } }

    Box(Modifier.fillMaxSize().background(bg)) {
        OrnamentPattern(Color.White, 0.07f)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ShieldMark(20.dp, shield = Color.White, heart = if (fraud) Q.FraudDeep else Q.Night)
                Spacer(Modifier.padding(4.dp))
                Text(
                    "${stringResource(channelLabel(e.channel))} · ${formatTime(e.time)}",
                    color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, stringResource(R.string.alert_close), tint = Color.White) }
            }
            AttentionRing(
                e.score, 140.dp, Modifier.padding(top = 8.dp),
                color = if (fraud) Color.White else levelColor(e.level),
                track = Color.White.copy(alpha = 0.25f), textColor = Color.White, stroke = 10.dp,
            )
            Text(
                if (fraud) stringResource(R.string.alert_stop) else stringResource(levelLabel(e.level)),
                style = MaterialTheme.typography.displayLarge, color = Color.White, modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                when {
                    e.channel == Channel.CALL -> stringResource(R.string.alert_call_title)
                    fraud -> stringResource(R.string.alert_is_fraud)
                    else -> stringResource(R.string.alert_is_dangerous)
                },
                style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center,
            )
            if (e.sender.isNotBlank() || e.source.isNotBlank()) {
                Text(
                    listOf(e.source, e.sender).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(top = 4.dp),
                )
            }

            Column(
                Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (verdict != null && e.channel != Channel.BROWSER && e.channel != Channel.QR) {
                    Text(stringResource(R.string.alert_excerpt), style = MaterialTheme.typography.labelMedium, color = Q.Muted)
                    Text(highlighted(e.text, verdict.spans), style = MaterialTheme.typography.bodyLarge)
                }
                phone?.findings?.forEach { FindingRow(it) }
                linkVerdict?.findings?.forEach { FindingRow(it) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Q.Line))
                Text(
                    stringResource(if (e.channel == Channel.CALL) R.string.alert_call_advice else adviceForType(e.type) ?: R.string.alert_msg_advice),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            val actionColor = if (fraud) Q.FraudDeep else Q.Night
            val blockable = e.sender.count { it.isDigit() } >= 5
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (blockable) QButton(
                    stringResource(R.string.alert_block),
                    onClick = {
                        g.settings.block(g.rules.phone(emptySet()).normalize(e.sender))
                        Toast.makeText(ctx, R.string.alert_blocked, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f), container = Color.White, content = actionColor,
                    icon = { Icon(Icons.Outlined.Block, null, tint = actionColor) },
                )
                QButton(
                    stringResource(R.string.alert_tell_family),
                    onClick = {
                        val who = e.sender.ifBlank { e.link ?: ctx.getString(channelLabel(e.channel)) }
                        messageFamily(ctx, ctx.getString(R.string.family_msg_template, who))
                    },
                    modifier = Modifier.weight(1f), container = Color.White, content = actionColor,
                    icon = { Icon(Icons.Outlined.FamilyRestroom, null, tint = actionColor) },
                )
            }
            QButton(
                stringResource(R.string.alert_report),
                onClick = {
                    ctx.startActivity(
                        Intent(ctx, MainActivity::class.java)
                            .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_REPORT)
                            .putExtra(MainActivity.EXTRA_EVENT, e.id)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    )
                    onClose()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                container = Color.White.copy(alpha = 0.12f), content = Color.White,
                icon = { Icon(Icons.Outlined.Gavel, null, tint = Color.White) },
            )
            TextButton(onClick = {
                g.history.markFalse(e.id)
                Toast.makeText(ctx, R.string.alert_marked_false, Toast.LENGTH_SHORT).show()
                onClose()
            }) { Text(stringResource(R.string.alert_false), color = Color.White) }
        }
    }
}
