package com.transform.tracker.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Scales down slightly while pressed — gives every tappable surface a springy feel. */
fun Modifier.pressScale(interaction: MutableInteractionSource, pressed: Float = 0.96f): Modifier = composed {
    val isPressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (isPressed) pressed else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "press")
    this.graphicsLayer { scaleX = s; scaleY = s }
}

fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    this
        .pressScale(interaction)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth().glass(MaterialTheme.shapes.large)) {
        Column(
            Modifier
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                .padding(18.dp)
        ) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.10f)))),
                            contentAlignment = Alignment.Center
                        ) { Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp)) }
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    trailing?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun RingProgress(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    stroke: Dp = 12.dp,
    track: Color = com.transform.tracker.ui.theme.LocalGlass.current.tile.copy(alpha = 0.12f),
    animated: Boolean = true,
    glow: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "ring")
    val p = if (animated) anim else progress.coerceIn(0f, 1f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw)
            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, tl, arcSize, style = Stroke(sw))
            if (p > 0f) {
                if (glow) drawArc(color.copy(alpha = 0.22f), -90f, 360f * p, false, tl, arcSize, style = Stroke(sw * 1.9f, cap = StrokeCap.Round))
                drawArc(Brush.sweepGradient(listOf(color.copy(alpha = 0.75f), color, color)), -90f, 360f * p, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

@Composable
fun LinearBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(800, easing = FastOutSlowInEasing), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).clip(CircleShape)
            .background(com.transform.tracker.ui.theme.LocalGlass.current.tile.copy(alpha = 0.10f))
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))))
    }
}

/** Round check with an animated fill + pop. */
@Composable
fun CheckCircle(checked: Boolean, color: Color, size: Dp = 26.dp) {
    val bg by animateColorAsState(if (checked) color else Color.Transparent, tween(220), label = "chk")
    val border by animateColorAsState(if (checked) color else MaterialTheme.colorScheme.outline, tween(220), label = "chkb")
    val s by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "chks")
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).border(2.dp, border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(size * 0.65f).scale(s))
    }
}

@Composable
fun CheckRow(text: String, checked: Boolean, color: Color, onToggle: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val alpha by animateFloatAsState(if (checked) 0.55f else 1f, label = "rowa")
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
            .bounceClick { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onToggle() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckCircle(checked, color)
        Spacer(Modifier.width(12.dp))
        Text(
            text, style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.graphicsLayer { this.alpha = alpha },
            textDecoration = if (checked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)
        )
        action?.invoke()
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, sub: String? = null, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(
        modifier.clip(MaterialTheme.shapes.medium).background(com.transform.tracker.ui.theme.LocalGlass.current.tile).padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        AnimatedNumberText(value, (if (value.length > 6) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(fontWeight = FontWeight.Bold), color)
        if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Text that slides when its value changes. */
@Composable
fun AnimatedNumberText(value: String, style: androidx.compose.ui.text.TextStyle, color: Color = Color.Unspecified) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (slideInVertically { it / 2 } + fadeIn(tween(200))) togetherWith (slideOutVertically { -it / 2 } + fadeOut(tween(150)))
        },
        label = "num"
    ) { v -> Text(v, style = style, color = color, maxLines = 1) }
}

@Composable
fun NumberField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    decimal: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> if (s.all { it.isDigit() || (decimal && it == '.') } && s.count { it == '.' } <= 1) onValue(s) },
        label = { Text(label) },
        singleLine = true,
        suffix = suffix?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    )
}

@Composable
fun TextFieldBox(value: String, onValue: (String) -> Unit, label: String, modifier: Modifier = Modifier, singleLine: Boolean = true) {
    OutlinedTextField(
        value = value, onValueChange = onValue, label = { Text(label) }, singleLine = singleLine,
        shape = MaterialTheme.shapes.medium, modifier = modifier,
    )
}

/** Pill-shaped segmented control with a sliding indicator. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxWidth().height(46.dp).glass(CircleShape).padding(4.dp)
    ) {
        val w = maxWidth / options.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.75f, stiffness = 500f), label = "seg")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(com.transform.tracker.ui.theme.LocalAccents.current.aurora[0].copy(alpha = 0.9f),
                    com.transform.tracker.ui.theme.LocalAccents.current.aurora[1].copy(alpha = 0.9f))))
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, o ->
                val c by animateColorAsState(
                    if (i == selected) Color(0xFF04211B) else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "segc"
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) { Text(o, style = MaterialTheme.typography.labelLarge, color = c, maxLines = 1) }
            }
        }
    }
}

@Composable
fun Stepper(onMinus: () -> Unit, onPlus: () -> Unit, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(Icons.Rounded.Remove, "Less", onMinus)
        Box(Modifier.widthIn(min = 56.dp), contentAlignment = Alignment.Center) { content() }
        GlassIconButton(Icons.Rounded.Add, "More", onPlus)
    }
}

@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

@Composable
fun Pill(text: String, color: Color, icon: ImageVector? = null) {
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

fun String.toDoubleOrZero() = toDoubleOrNull() ?: 0.0
fun String.toIntOrZero() = toIntOrNull() ?: 0

@Composable
fun GlassIconButton(icon: ImageVector, description: String, onClick: () -> Unit, size: Dp = 42.dp, tint: Color = MaterialTheme.colorScheme.onSurface) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.size(size).pressScale(interaction, 0.88f).glass(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description; role = androidx.compose.ui.semantics.Role.Button },
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}
