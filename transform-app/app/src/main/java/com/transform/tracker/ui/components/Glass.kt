package com.transform.tracker.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.transform.tracker.ui.theme.LocalAccents
import com.transform.tracker.ui.theme.LocalGlass
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Living backdrop: a deep base gradient with four slowly drifting aurora light-fields.
 * Glass panels over it pick up the colour shifts, which is what sells the frosted-glass look.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, animate: Boolean = true) {
    val g = LocalGlass.current
    val a = LocalAccents.current.aurora
    val inf = rememberInfiniteTransition(label = "aurora")
    @Composable
    fun drift(ms: Int, label: String) = if (animate)
        inf.animateFloat(0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(ms, easing = LinearEasing)), label = label).value
    else 0.7f
    val t1 = drift(26000, "a1"); val t2 = drift(31000, "a2"); val t3 = drift(23000, "a3"); val t4 = drift(37000, "a4")
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(g.base, Offset.Zero, Offset(size.width, size.height)))
        val m = min(size.width, size.height)
        fun blob(c: Color, cx: Float, cy: Float, r: Float, alpha: Float) =
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = alpha * 0.35f), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
        val k = g.blobAlpha
        blob(a[0], size.width * (0.15f + 0.12f * cos(t1)), size.height * (0.12f + 0.06f * sin(t1)), m * 0.85f, k)
        blob(a[2], size.width * (0.95f + 0.10f * sin(t2)), size.height * (0.30f + 0.08f * cos(t2)), m * 0.80f, k * 0.9f)
        blob(a[1], size.width * (0.30f + 0.15f * sin(t3)), size.height * (0.70f + 0.06f * cos(t3)), m * 0.75f, k * 0.75f)
        blob(a[3], size.width * (0.90f + 0.08f * cos(t4)), size.height * (0.95f + 0.05f * sin(t4)), m * 0.70f, k * 0.6f)
    }
}

/** Frosted-glass surface: translucent fill, lit top edge, faint sheen. */
fun Modifier.glass(shape: Shape = RoundedCornerShape(28.dp), tint: Color? = null, dense: Boolean = false): Modifier = composed {
    val g = LocalGlass.current
    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    this
        .clip(shape)
        .then(if (dense) Modifier.background(cs.surface.copy(alpha = if (g.dark) 0.95f else 0.93f)) else Modifier)
        .background(Brush.verticalGradient(listOf(g.fillTop, g.fillBottom)))
        .then(if (tint != null) Modifier.background(Brush.linearGradient(listOf(tint.copy(alpha = 0.16f), Color.Transparent))) else Modifier)
        .drawBehind {
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (g.dark) 0.06f else 0.25f), Color.Transparent), 0f, size.height * 0.4f))
        }
        .border(1.dp, Brush.linearGradient(listOf(g.edgeLight, g.edgeDark, g.edgeLight.copy(alpha = g.edgeLight.alpha * 0.35f)),
            Offset.Zero, Offset(900f, 900f)), shape)
}

@Composable
fun GlassPanel(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(28.dp), tint: Color? = null, dense: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.glass(shape, tint, dense), content = content)
}

/** The primary call-to-action: aurora gradient pill with a soft coloured glow. */
@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val a = LocalAccents.current
    val interaction = remember { MutableInteractionSource() }
    val alpha = if (enabled) 1f else 0.4f
    Box(
        modifier
            .height(54.dp)
            .pressScale(interaction)
            .shadow(if (enabled) 16.dp else 0.dp, CircleShape, ambientColor = a.aurora[0], spotColor = a.aurora[0])
            .clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(a.aurora[0], a.aurora[1])), alpha = alpha)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
            if (icon != null) { Icon(icon, null, tint = Color(0xFF04211B), modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, style = MaterialTheme.typography.labelLarge, color = Color(0xFF04211B))
        }
    }
}

/** Secondary glass button. */
@Composable
fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.height(48.dp).pressScale(interaction).glass(CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp)) {
            val c = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f)
            if (icon != null) { Icon(icon, null, tint = c, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, style = MaterialTheme.typography.labelLarge, color = c)
        }
    }
}

/** Fades and lifts content in once, staggered by index — used for screen entrances. */
fun Modifier.staggerIn(index: Int, key: Any = Unit): Modifier = composed {
    val anim = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        kotlinx.coroutines.delay((index.coerceAtMost(8) * 55L))
        anim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    this.graphicsLayer {
        alpha = anim.value
        translationY = (1f - anim.value) * 36.dp.toPx()
        val s = 0.97f + 0.03f * anim.value
        scaleX = s; scaleY = s
    }
}

// ---------------- Brand mark ----------------

/** Two rising peaks + a sunrise orb, traced in the aurora gradient. [progress] 0→1 draws it in. */
@Composable
fun AscendMark(modifier: Modifier = Modifier, size: Dp = 64.dp, progress: Float = 1f, orb: Float = 1f) {
    val a = LocalAccents.current.aurora
    Canvas(modifier.size(size)) { drawMark(a, progress, orb) }
}

fun DrawScope.drawMark(a: List<Color>, progress: Float, orb: Float) {
    val w = size.width
    val sw = w * 0.11f
    val big = Path().apply {
        moveTo(w * 0.12f, w * 0.80f); lineTo(w * 0.44f, w * 0.30f); lineTo(w * 0.76f, w * 0.80f)
    }
    val small = Path().apply {
        moveTo(w * 0.52f, w * 0.80f); lineTo(w * 0.70f, w * 0.52f); lineTo(w * 0.90f, w * 0.80f)
    }
    val brush = Brush.linearGradient(listOf(a[0], a[1], a[2]), Offset(0f, w), Offset(w, 0f))
    fun trace(p: Path, t: Float, alpha: Float) {
        if (t <= 0f) return
        val pm = PathMeasure().apply { setPath(p, false) }
        val seg = Path()
        pm.getSegment(0f, pm.length * t.coerceIn(0f, 1f), seg, true)
        drawPath(seg, brush, alpha = alpha, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    trace(big, progress * 1.25f, 1f)
    trace(small, progress * 1.25f - 0.25f, 0.75f)
    if (orb > 0f) {
        val c = Offset(w * 0.80f, w * 0.24f)
        val r = w * 0.10f * orb
        drawCircle(Brush.radialGradient(listOf(a[3].copy(alpha = 0.55f), Color.Transparent), c, r * 2.6f), r * 2.6f, c)
        drawCircle(Brush.radialGradient(listOf(Color.White, a[3]), c, r), r, c)
    }
}

/** Animated intro: the mark traces itself, the orb rises, the wordmark slides in. */
@Composable
fun IntroSplash(onDone: () -> Unit) {
    val trace = remember { Animatable(0f) }
    val orb = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        trace.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        orb.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
        word.animateTo(1f, tween(420))
        kotlinx.coroutines.delay(380)
        onDone()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AscendMark(size = 120.dp, progress = trace.value, orb = orb.value)
            Spacer(Modifier.height(20.dp))
            Text("Ascend", style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.graphicsLayer { alpha = word.value; translationY = (1 - word.value) * 24.dp.toPx() })
            Text("Train · Fuel · Glow · Grow", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { alpha = word.value })
        }
    }
}

/** Animated "thinking" orb used by the AI coach. */
@Composable
fun CoachOrb(size: Dp = 44.dp, active: Boolean = false) {
    val a = LocalAccents.current.aurora
    val inf = rememberInfiniteTransition(label = "orb")
    val rot by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(if (active) 1800 else 7000, easing = LinearEasing)), label = "rot")
    val pulse by inf.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(if (active) 500 else 1800), RepeatMode.Reverse), label = "pulse")
    Canvas(Modifier.size(size).graphicsLayer { scaleX = pulse; scaleY = pulse; rotationZ = rot }) {
        val r = this.size.minDimension / 2
        drawCircle(Brush.sweepGradient(listOf(a[0], a[1], a[2], a[3], a[0])), r)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent), Offset(r * 0.7f, r * 0.6f), r * 0.9f), r)
    }
}
