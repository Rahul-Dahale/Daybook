package com.rahuldahale.daybook

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

val LocalIsDark = compositionLocalOf { true }

/** Papernotes: diary body text, dates, quotes and other details. */
val PaperFont = FontFamily(
    Font(R.font.papernotes_regular, FontWeight.Normal),
    Font(R.font.papernotes_bold, FontWeight.Bold)
)

/** Shooting Star: diary headings (greeting and page headlines). */
val HeadingFont = FontFamily(Font(R.font.shooting_star, FontWeight.Normal))

@Composable
fun inkStyle(size: TextUnit, lineHeight: TextUnit, bold: Boolean = false): TextStyle = TextStyle(
    fontFamily = PaperFont,
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    color = MaterialTheme.colorScheme.onSurface,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None)
)

@Composable
fun headingStyle(size: TextUnit, lineHeight: TextUnit): TextStyle = TextStyle(
    fontFamily = HeadingFont,
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = FontWeight.Normal,
    color = MaterialTheme.colorScheme.onSurface,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None)
)

/** Clean glass surface: a tinted card with a soft edge, a gentle sheen and a light shadow in light mode. */
fun Modifier.glass(shape: Shape): Modifier = composed {
    val c = MaterialTheme.colorScheme
    val dark = LocalIsDark.current
    val w = Color.White
    this.clip(shape)
        .background(c.surface.copy(alpha = if (dark) 0.45f else 0.55f))
        .background(Brush.linearGradient(listOf(c.primary.copy(alpha = 0.16f), Color.Transparent, c.tertiary.copy(alpha = 0.16f))))
        .background(Brush.verticalGradient(0f to w.copy(alpha = if (dark) 0.14f else 0.50f), 0.45f to Color.Transparent, 1f to w.copy(alpha = 0.06f)))
        .border(1.2.dp, Brush.linearGradient(listOf(
            w.copy(alpha = if (dark) 0.45f else 1f), c.primary.copy(alpha = 0.35f), w.copy(alpha = 0.08f),
            c.tertiary.copy(alpha = 0.45f), w.copy(alpha = if (dark) 0.30f else 0.9f))), shape)
}

fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "bounce")
    this.graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

fun Modifier.appear(delayMs: Int = 0): Modifier = composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(delayMs.toLong()); a.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 180f)) }
    this.graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1f - a.value) * 60f; scaleX = 0.94f + 0.06f * a.value; scaleY = scaleX }
}

fun Modifier.paperLines(lineHeight: TextUnit, shift: Dp, line: Color, marginX: Dp? = null, margin: Color = Color.Transparent): Modifier =
    drawBehind {
        val step = lineHeight.toPx()
        var y = step - shift.toPx()
        while (y < size.height + step) {
            drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            y += step
        }
        if (marginX != null) drawLine(margin, Offset(marginX.toPx(), 0f), Offset(marginX.toPx(), size.height), 1.5.dp.toPx())
    }

@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    val dark = LocalIsDark.current
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(1f, 0f, infiniteRepeatable(tween(21000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val k = if (dark) 0.34f else 0.26f
    Box(modifier.fillMaxSize().background(c.background)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = maxOf(w, h) * 0.75f
            fun blob(col: Color, cx: Float, cy: Float, rr: Float) =
                drawCircle(Brush.radialGradient(listOf(col, Color.Transparent), center = Offset(cx, cy), radius = rr), radius = rr, center = Offset(cx, cy))
            blob(c.primary.copy(alpha = k), w * (0.1f + 0.6f * a), h * (0.05f + 0.15f * b), r)
            blob(c.tertiary.copy(alpha = k * 0.9f), w * (0.9f - 0.5f * a), h * (0.6f + 0.3f * b), r * 0.9f)
            blob(c.secondary.copy(alpha = k * 0.7f), w * (0.2f + 0.3f * b), h * (0.95f - 0.2f * a), r * 0.8f)

            blob(Color(0xFFEC4899).copy(alpha = k * 0.6f), w * (1f - 0.3f * b), h * (0.1f + 0.3f * a), r * 0.55f)
            blob(Color(0xFF06B6D4).copy(alpha = k * 0.6f), w * (0.05f + 0.3f * a), h * (0.45f + 0.2f * b), r * 0.55f)
            blob(Color(0xFFF59E0B).copy(alpha = k * 0.5f), w * (0.6f * b + 0.2f), h * (0.75f + 0.2f * a), r * 0.5f)

            // Faint dot grid, like the dotted paper of a notebook.
            val step = 26.dp.toPx()
            val dotR = 1.1.dp.toPx()
            val dotCol = if (dark) Color.White.copy(alpha = 0.07f) else c.primary.copy(alpha = 0.08f)
            var yy = step / 2f
            while (yy < h) {
                var xx = step / 2f
                while (xx < w) {
                    drawCircle(dotCol, dotR, Offset(xx, yy))
                    xx += step
                }
                yy += step
            }
            // A handful of small sparkles, a light nod to the Shooting Star heading font.
            val sparkCol = c.tertiary.copy(alpha = if (dark) 0.22f else 0.25f)
            listOf(
                Triple(0.12f, 0.10f, 14f), Triple(0.88f, 0.17f, 10f), Triple(0.74f, 0.50f, 16f),
                Triple(0.10f, 0.64f, 11f), Triple(0.90f, 0.82f, 15f), Triple(0.38f, 0.94f, 9f)
            ).forEach { (fx, fy, s) -> sparkle(Offset(w * fx, h * fy), s.dp.toPx(), sparkCol) }
        }
        content()
    }
}

private fun DrawScope.sparkle(center: Offset, r: Float, col: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticBezierTo(center.x, center.y, center.x + r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + r)
        quadraticBezierTo(center.x, center.y, center.x - r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(p, col)
}

@Composable
fun Glass(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "glass")
    var m = modifier.graphicsLayer { scaleX = scale; scaleY = scale }.glass(shape)
    if (onClick != null) m = m.clickable(interactionSource = src, indication = null, onClick = onClick)
    Column(m.padding(16.dp), content = content)
}

@Composable
fun GlassFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Box(
        modifier.bounceClick(onClick).size(60.dp)
            .shadow(16.dp, CircleShape, ambientColor = c.primary, spotColor = c.primary)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c.primary, c.tertiary)))
            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Filled.Add, "Add", tint = c.onPrimary, modifier = Modifier.size(28.dp)) }
}

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, busy: Boolean = false, height: Dp = 54.dp, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.bounceClick(onClick).fillMaxWidth().height(height).clip(shape)
            .background(Brush.horizontalGradient(listOf(c.primary, c.tertiary)))
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = c.onPrimary, strokeWidth = 2.5.dp)
        else Text(text, color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun GlassButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier.bounceClick(onClick).fillMaxWidth().height(54.dp).glass(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.primary)
            Spacer(Modifier.width(12.dp))
        }
        Text(text, color = c.onSurface)
    }
}

@Composable
fun GlassIconButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.bounceClick(onClick).size(44.dp).glass(CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun GlassField(
    value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    icon: ImageVector? = null, keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false, show: Boolean = false, onToggle: (() -> Unit)? = null
) {
    val c = MaterialTheme.colorScheme
    val dark = LocalIsDark.current
    val fill = Color.White.copy(alpha = if (dark) 0.07f else 0.5f)
    val lead: (@Composable () -> Unit)? = if (icon != null) ({ Icon(icon, null) }) else null
    val trail: (@Composable () -> Unit)? = if (password && onToggle != null) ({
        IconButton(onClick = onToggle) {
            Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show or hide password")
        }
    }) else null
    OutlinedTextField(
        value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true, leadingIcon = lead, trailingIcon = trail,
        visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fill, unfocusedContainerColor = fill,
            focusedBorderColor = c.primary, unfocusedBorderColor = c.outlineVariant.copy(alpha = 0.7f),
            cursorColor = c.primary
        )
    )
}

@Composable
fun Avatar(u: User, size: Dp = 40.dp) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(c.primary, c.tertiary)))
            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (u.photo != null) {
            AsyncImage(model = File(u.photo), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(u.name.take(1).uppercase(), color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
        }
    }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) c.primary else c.surfaceContainerHigh.copy(alpha = 0.6f), tween(300), label = "pill")
    val fg by animateColorAsState(if (selected) c.onPrimary else c.onSurface, tween(300), label = "pillfg")
    Box(
        Modifier.bounceClick(onClick).clip(CircleShape).background(bg)
            .border(1.dp, Color.White.copy(alpha = if (selected) 0.35f else 0.15f), CircleShape)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) { Text(text, color = fg, fontWeight = FontWeight.Medium) }
}

@Composable
fun Polaroid(path: String, angle: Float, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, onRemove: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(6.dp)
    Box(modifier.rotate(angle).shadow(6.dp, shape).background(Color.White, shape).padding(5.dp)) {
        AsyncImage(
            File(path), null,
            Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentScale = ContentScale.Crop
        )
        if (onRemove != null) {
            Box(
                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f)).clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Close, "Remove photo", Modifier.size(14.dp), tint = Color.White) }
        }
    }
}

fun pickDate(ctx: Context, init: LocalDate, onPick: (LocalDate) -> Unit) {
    DatePickerDialog(ctx, { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) }, init.year, init.monthValue - 1, init.dayOfMonth).show()
}

fun pickTime(ctx: Context, init: LocalTime, onPick: (LocalTime) -> Unit) {
    TimePickerDialog(ctx, { _, h, m -> onPick(LocalTime.of(h, m)) }, init.hour, init.minute, DateFormat.is24HourFormat(ctx)).show()
}
