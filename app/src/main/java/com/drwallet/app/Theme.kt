package com.drwallet.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// =====================================================
// Colours
// =====================================================
val Purple = Color(0xFF8E60FF)
val PurpleDeep = Color(0xFF6C4DFF)
val Red = Color(0xFFFF6B7A)
val Green = Color(0xFF34D399)
val Amber = Color(0xFFFFC43D)

val chartColors = listOf(
    Color(0xFF8E60FF), Color(0xFF2EC4B6), Color(0xFFFFC43D), Color(0xFFFF6B7A),
    Color(0xFF4F8CFF), Color(0xFFFF9F43), Color(0xFFB388FF), Color(0xFF34D399)
)

class Pal(
    val dark: Boolean,
    val bg1: Color,
    val bg2: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val edgeA: Color,
    val edgeB: Color,
    val text: Color,
    val muted: Color,
    val chip: Color,
    val dialog: Color,
    val navTint: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color
)

val DarkPal = Pal(
    dark = true,
    bg1 = Color(0xFF0A0720), bg2 = Color(0xFF160B33),
    glassTop = Color.White.copy(alpha = 0.15f), glassBottom = Color.White.copy(alpha = 0.06f),
    edgeA = Color.White.copy(alpha = 0.40f), edgeB = Color.White.copy(alpha = 0.06f),
    text = Color.White, muted = Color.White.copy(alpha = 0.62f), chip = Color.White.copy(alpha = 0.10f),
    dialog = Color(0xFF1B1538), navTint = Color.Black.copy(alpha = 0.30f),
    orb1 = Color(0xFF8E60FF), orb2 = Color(0xFF2EC4B6), orb3 = Color(0xFFFF5C93)
)

val LightPal = Pal(
    dark = false,
    bg1 = Color(0xFFE8EEFF), bg2 = Color(0xFFF8EBFF),
    glassTop = Color.White.copy(alpha = 0.80f), glassBottom = Color.White.copy(alpha = 0.50f),
    edgeA = Color.White.copy(alpha = 0.95f), edgeB = Color(0x1A000000),
    text = Color(0xFF15112B), muted = Color(0xFF15112B).copy(alpha = 0.58f), chip = Color(0x14000000),
    dialog = Color.White, navTint = Color.White.copy(alpha = 0.25f),
    orb1 = Color(0xFFB9A2FF), orb2 = Color(0xFF8EE3DA), orb3 = Color(0xFFFFB3CC)
)

val LocalPal = compositionLocalOf { DarkPal }
val LocalCur = compositionLocalOf { currencies[0] }

@Composable
fun fmt(v: Double): String = formatMoney(v, LocalCur.current)

/** Number that counts up whenever the value changes. */
@Composable
fun moneyAnim(target: Double): String {
    val p = remember { Animatable(0f) }
    LaunchedEffect(target) {
        p.snapTo(0f)
        p.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    return formatMoney(target * p.value, LocalCur.current)
}

// =====================================================
// Glass look
// =====================================================
@Composable
fun Modifier.glass(radius: Dp = 28.dp, tint: Color = Color.Transparent): Modifier {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(pal.glassTop, pal.glassBottom)))
        .background(tint)
        .border(1.dp, Brush.linearGradient(listOf(pal.edgeA, pal.edgeB)), shape)
}

/** Press-and-release bounce. Put it first in the modifier chain. */
@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f)
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = src, indication = null) { onClick() }
}

@Composable
fun Modifier.noRipple(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = src, indication = null) { onClick() }
}

private fun DrawScope.drawOrb(color: Color, center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center
    )
}

@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val pal = LocalPal.current
    val t = rememberInfiniteTransition()
    val a by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(16000, easing = LinearEasing), repeatMode = RepeatMode.Reverse)
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(pal.bg1, pal.bg2)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawOrb(pal.orb1, Offset(w * (0.15f + 0.30f * a), h * (0.10f + 0.06f * a)), w * 0.80f)
            drawOrb(pal.orb2, Offset(w * (0.95f - 0.25f * a), h * (0.45f + 0.10f * a)), w * 0.75f)
            drawOrb(pal.orb3, Offset(w * (0.15f + 0.25f * a), h * (0.92f - 0.10f * a)), w * 0.85f)
        }
        content()
    }
}

// =====================================================
// Building blocks
// =====================================================
@Composable
fun LIcon(id: Int, tint: Color, size: Dp = 20.dp) {
    Icon(painterResource(id), contentDescription = null, tint = tint, modifier = Modifier.size(size))
}

@Composable
fun IconCircle(icon: Int, size: Dp = 44.dp, tint: Color = Color.Unspecified, onClick: () -> Unit) {
    val pal = LocalPal.current
    val c = if (tint == Color.Unspecified) pal.text else tint
    Box(
        Modifier
            .size(size)
            .tap(onClick)
            .glass(size / 2),
        contentAlignment = Alignment.Center
    ) {
        LIcon(icon, c, 20.dp)
    }
}

@Composable
fun GButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    filled: Boolean = true,
    color: Color = Purple,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val look = if (filled) {
        Modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF9E78FF), PurpleDeep)))
    } else {
        Modifier.glass(26.dp)
    }
    Box(
        modifier
            .tap(onClick)
            .height(52.dp)
            .then(look),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                LIcon(icon, if (filled) Color.White else color, 20.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = if (filled) Color.White else color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val pal = LocalPal.current
    val look = if (selected) {
        Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF9E78FF), PurpleDeep)))
    } else {
        Modifier.glass(22.dp)
    }
    Box(
        modifier
            .tap(onClick)
            .then(look)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = if (selected) Color.White else pal.text,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val pal = LocalPal.current
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .glass(24.dp)
            .padding(4.dp)
    ) {
        val w = maxWidth / options.size
        val off by animateDpAsState(
            targetValue = w * selected,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f)
        )
        Box(
            Modifier
                .offset(x = off)
                .width(w)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF9E78FF), PurpleDeep)))
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, t ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .noRipple { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        t,
                        color = if (i == selected) Color.White else pal.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun GField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text,
    fontSize: Int = 16
) {
    val pal = LocalPal.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textStyle = LocalTextStyle.current.copy(
            fontSize = fontSize.sp,
            fontWeight = if (fontSize > 20) FontWeight.Bold else FontWeight.Normal
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = pal.text,
            unfocusedTextColor = pal.text,
            focusedBorderColor = Purple,
            unfocusedBorderColor = pal.muted.copy(alpha = 0.35f),
            focusedLabelColor = Purple,
            unfocusedLabelColor = pal.muted,
            cursorColor = Purple,
            focusedContainerColor = pal.chip,
            unfocusedContainerColor = pal.chip
        ),
        modifier = modifier
    )
}

/** Round badge for a bank: brand colour with the short name. */
@Composable
fun BankBadge(name: String, bankKey: String, colorLong: Long, size: Dp = 40.dp, flat: Color? = null) {
    val bank = banks.firstOrNull { it.key == bankKey } ?: findBank(name)
    val c = if (bank != null) Color(bank.color) else Color(colorLong)
    val label = bank?.short ?: name.trim().take(1).uppercase().ifEmpty { "?" }
    val bg = flat?.copy(alpha = 0.22f) ?: c
    val fg = flat ?: (if (c.luminance() > 0.6f) Color(0xFF111111) else Color.White)
    val fs = size.value * (if (label.length > 3) 0.26f else 0.36f)
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontWeight = FontWeight.Black, fontSize = fs.sp, maxLines = 1)
    }
}

@Composable
fun ProgressBar(frac: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    val pal = LocalPal.current
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val f by animateFloatAsState(
        targetValue = if (go) frac.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing)
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(pal.chip)
    ) {
        Box(
            Modifier
                .fillMaxWidth(f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun Reveal(index: Int, content: @Composable () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 60L)
        show = true
    }
    AnimatedVisibility(
        visible = show,
        enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 10 }
    ) {
        content()
    }
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(action, color = Purple, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.noRipple { onAction() })
        }
    }
}

@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    bottom: Dp = 130.dp,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalPal.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bottom)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconCircle(R.drawable.lucide_arrow_left) { onBack() }
                Spacer(Modifier.width(12.dp))
            }
            Text(title, color = pal.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    val pal = LocalPal.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.dialog,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, color = pal.text) },
        text = content,
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmText, color = Purple, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = pal.muted) }
        }
    )
}
