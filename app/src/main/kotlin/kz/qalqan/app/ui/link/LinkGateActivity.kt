package kz.qalqan.app.ui.link

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kz.qalqan.app.MainActivity
import kz.qalqan.app.R
import kz.qalqan.app.graph
import kz.qalqan.app.ui.components.AttentionRing
import kz.qalqan.app.ui.components.LevelTag
import kz.qalqan.app.ui.components.QButton
import kz.qalqan.app.ui.screens.FindingRow
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.ui.theme.QalqanTheme
import kz.qalqan.app.util.Browsers
import kz.qalqan.engine.Channel
import kz.qalqan.engine.Level
import kz.qalqan.engine.LinkVerdict

/**
 * Opens links for the user. Safe links go straight to the real browser with no
 * delay; risky ones stop on a warning first. Shared or selected text with no
 * link opens in the Check screen.
 */
class LinkGateActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val g = graph
        val i = intent
        when (i?.action) {
            Intent.ACTION_VIEW -> {
                val url = i.dataString
                if (url.isNullOrBlank()) { finish(); return }
                val v = g.rules.analyzer.links.check(url)
                // Links usually arrive in a cold process: wait for the saved settings
                // (guard switch, the user's own browser) before handing the link on.
                lifecycleScope.launch {
                    val prefs = g.settings.awaitLoaded()
                    if (v == null || !prefs.guardLinks || v.level == Level.SAFE) {
                        Browsers.open(this@LinkGateActivity, url)
                        finish()
                        return@launch
                    }
                    g.guard.recordLink(url, v.score, Channel.BROWSER)
                    show(url, v)
                }
            }
            Intent.ACTION_SEND, Intent.ACTION_PROCESS_TEXT -> {
                val text = (i.getCharSequenceExtra(Intent.EXTRA_TEXT) ?: i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT))?.toString().orEmpty()
                val links = g.rules.analyzer.links.extract(text)
                val onlyLink = links.size == 1 && text.trim().length <= links[0].raw.length + 2
                startActivity(
                    Intent(this, MainActivity::class.java)
                        .putExtra(MainActivity.EXTRA_OPEN, if (onlyLink) MainActivity.OPEN_LINK else MainActivity.OPEN_CHECK)
                        .putExtra(MainActivity.EXTRA_TEXT, if (onlyLink) links[0].raw else text)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                )
                finish()
            }
            else -> finish()
        }
    }

    private fun show(url: String, v: LinkVerdict) {
        setContent {
            QalqanTheme {
                Box(
                    Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { finish() },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(Q.White)
                            .clickable(remember { MutableInteractionSource() }, null) { }
                            .navigationBarsPadding()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            stringResource(if (v.level >= Level.DANGEROUS) R.string.gate_title_danger else R.string.gate_title_suspicious),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            AttentionRing(v.score, 84.dp)
                            Column {
                                Text(v.host, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                LevelTag(v.level, big = true)
                            }
                        }
                        v.findings.forEach { FindingRow(it) }
                        QButton(stringResource(R.string.gate_close), onClick = { finish() }, modifier = Modifier.fillMaxWidth(), container = Q.Night, content = Q.White)
                        QButton(
                            stringResource(R.string.gate_open_anyway),
                            onClick = { Browsers.open(this@LinkGateActivity, url); finish() },
                            modifier = Modifier.fillMaxWidth(), container = Q.White, content = Q.Muted, outline = Q.Border,
                        )
                    }
                }
            }
        }
    }
}
