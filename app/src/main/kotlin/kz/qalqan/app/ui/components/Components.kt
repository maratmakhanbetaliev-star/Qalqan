package kz.qalqan.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kz.qalqan.app.R
import kz.qalqan.app.ui.levelLabel
import kz.qalqan.app.ui.theme.Q
import kz.qalqan.app.ui.theme.levelColor
import kz.qalqan.engine.Level
import kz.qalqan.engine.Span
import android.provider.Settings as SysSettings

private val shieldPath by lazy { PathParser().parsePathString(BrandPaths.SHIELD).toPath() }
private val heartPath by lazy {
    PathParser().parsePathString(BrandPaths.HEART).toPath().apply { fillType = PathFillType.EvenOdd }
}

/** The Qalqan mark (shield + ram's-horn heart). */
@Composable
fun ShieldMark(height: Dp, modifier: Modifier = Modifier, shield: Color = Q.Night, heart: Color = Q.Sky) {
    Canvas(modifier.size(width = height * (BrandPaths.WIDTH / BrandPaths.HEIGHT), height = height)) {
        val k = size.height / BrandPaths.HEIGHT
        scale(k, k, pivot = Offset.Zero) {
            drawPath(shieldPath, shield)
            drawPath(heartPath, heart)
        }
    }
}

/** Brandbook ornament pattern: the horn element on a 66 px grid at low opacity. */
@Composable
fun OrnamentPattern(color: Color, alpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val step = 66.dp.toPx()
        val k = 22.dp.toPx() / BrandPaths.HEIGHT
        var y = step / 4
        while (y < size.height) {
            var x = step / 4
            while (x < size.width) {
                translate(x, y) { scale(k, k, pivot = Offset.Zero) { drawPath(heartPath, color, alpha = alpha) } }
                x += step
            }
            y += step
        }
    }
}

/** Attention ring: the score as a coloured arc, with the percentage inside. */
@Composable
fun AttentionRing(
    score: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = levelColor(Level.of(score)),
    track: Color = color.copy(alpha = 0.16f),
    textColor: Color = Q.Night,
    stroke: Dp = size * 0.09f,
) {
    val label = "$score% ${stringResource(R.string.attention)}"
    Box(modifier.size(size).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val d = this.size.minDimension - w
            val tl = Offset(w / 2, w / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(w))
            drawArc(color, -90f, 360f * score / 100f, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score%", color = textColor, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.26f).sp, lineHeight = (size.value * 0.28f).sp)
            if (size >= 90.dp) Text(stringResource(R.string.attention), color = textColor, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
        }
    }
}

/** Level name with a coloured dot: colour is never the only signal. */
@Composable
fun LevelTag(level: Level, modifier: Modifier = Modifier, big: Boolean = false, textColor: Color = Q.Night) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(if (big) 12.dp else 8.dp).clip(CircleShape).background(levelColor(level)))
        Text(
            stringResource(levelLabel(level)),
            color = textColor,
            style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Radar: the shield with slow pulses. The only constant animation; still when animations are off. */
@Composable
fun Radar(size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val motion = remember {
        runCatching { SysSettings.Global.getFloat(ctx.contentResolver, SysSettings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) > 0f
    }
    val t = rememberInfiniteTransition(label = "radar")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            if (motion) {
                listOf(p, (p + 0.5f) % 1f).forEach { ph ->
                    drawCircle(Q.Night.copy(alpha = 0.45f * (1 - ph)), radius = r * (0.55f + 0.5f * ph), style = Stroke(2.dp.toPx()))
                }
            } else {
                drawCircle(Q.Night.copy(alpha = 0.15f), radius = r * 0.95f, style = Stroke(2.dp.toPx()))
            }
            drawCircle(Color.White.copy(alpha = 0.25f), radius = r * 0.78f)
        }
        ShieldMark(size * 0.42f)
    }
}

/** Text with suspicious words in sun-yellow and dangerous words in red, as on a marker. */
fun highlighted(text: String, spans: List<Span>): AnnotatedString = buildAnnotatedString {
    append(text)
    spans.forEach { s ->
        if (s.start in 0..text.length && s.end in s.start..text.length) {
            addStyle(SpanStyle(background = if (s.danger) Q.RedMark else Q.SunMark), s.start, s.end)
        }
    }
}

@Composable
fun QCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, color: Color = Q.White, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(color).padding(padding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(start = if (onBack != null) 8.dp else 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back), tint = Q.Night) }
            }
            Text(title, style = if (onBack != null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge)
        }
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Q.Muted, modifier = Modifier.padding(start = if (onBack != null) 12.dp else 0.dp, top = 6.dp))
        }
    }
}

/** Big tappable button in brand style. */
@Composable
fun QButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Q.Sky,
    content: Color = Q.Night,
    outline: Color? = null,
    icon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .then(if (outline != null) Modifier.border(1.5.dp, outline, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { icon(); Spacer(Modifier.width(8.dp)) }
        Text(text, color = content, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun IconTile(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color = Q.Night, bg: Color = Q.Mist) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

