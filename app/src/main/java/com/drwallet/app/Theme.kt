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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// =====================================================
// Colours
// =====================================================
val Purple = Color(0xFF9B40DE)
val PurpleLight = Color(0xFFB065EE)
val PurpleDeep = Color(0xFF8A2FD0)
val Lavender = Color(0xFFB9A0FF)
val Red = Color(0xFFF06B78)
val Green = Color(0xFF35D6A0)
val Amber = Color(0xFFFFD25E)

val chartColors = listOf(
    Color(0xFF9B40DE), Color(0xFF35D6A0), Color(0xFFFFD25E), Color(0xFFF06B78),
    Color(0xFF4F8CFF), Color(0xFFFF9F43), Color(0xFFB9A0FF), Color(0xFF2EC4B6)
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
    bg1 = Color(0xFF060606), bg2 = Color(0xFF060606),
    glassTop = Color(0xFF161616), glassBottom = Color(0xFF161616),
    edgeA = Color(0xFF242424), edgeB = Color(0xFF242424),
    text = Color(0xFFFFFFFF), muted = Color(0xFF8E8E93), chip = Color(0xFF0A0A0A),
    dialog = Color(0xFF1C1C1E), navTint = Color.Transparent,
    orb1 = Color(0xFF9B40DE), orb2 = Color(0xFF35D6A0), orb3 = Color(0xFFF06B78)
)

val LightPal = Pal(
    dark = false,
    bg1 = Color(0xFFEFEFEF), bg2 = Color(0xFFEFEFEF),
    glassTop = Color.White, glassBottom = Color.White,
    edgeA = Color(0xFFE4E4E4), edgeB = Color(0xFFE4E4E4),
    text = Color(0xFF0A0A0A), muted = Color(0xFF8A8A8A), chip = Color(0xFFEFEFEF),
    dialog = Color.White, navTint = Color.Transparent,
    orb1 = Color(0xFF9B40DE), orb2 = Color(0xFF35D6A0), orb3 = Color(0xFFF06B78)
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

/** Translucent white surface for use on the coloured top section of Home. */
fun Modifier.frost(radius: Dp = 24.dp, alpha: Float = 0.14f): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(Color.White.copy(alpha = alpha))
        .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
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

/** Righteous for bold and big numbers. */
val Righteous = FontFamily(
    Font(R.font.righteous_regular, FontWeight.Normal),
    Font(R.font.righteous_regular, FontWeight.Medium),
    Font(R.font.righteous_regular, FontWeight.SemiBold),
    Font(R.font.righteous_regular, FontWeight.Bold),
    Font(R.font.righteous_regular, FontWeight.ExtraBold)
)

/** Currency symbol as an icon (a generic banknote when there is no special icon). */
fun currencyIconFor(code: String): Int = when (code) {
    "INR" -> R.drawable.lucide_indian_rupee
    "USD", "CAD", "AUD", "NZD", "SGD", "HKD", "MXN", "ARS", "CLP", "COP", "TWD" -> R.drawable.lucide_dollar_sign
    "EUR" -> R.drawable.lucide_euro
    "GBP", "GIP", "FKP" -> R.drawable.lucide_pound_sterling
    "JPY", "CNY" -> R.drawable.lucide_japanese_yen
    else -> R.drawable.lucide_banknote
}

/** An amount that shrinks to fit instead of being cut off. */
@Composable
fun FitText(
    text: String,
    color: Color,
    fontSize: Int,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    textAlign: TextAlign? = null
) {
    var scale by remember(text, fontSize) { mutableStateOf(1f) }
    Text(
        text,
        modifier = modifier,
        color = color,
        fontSize = (fontSize * scale).sp,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { if (it.hasVisualOverflow && scale > 0.45f) scale *= 0.92f }
    )
}

/** Nunito for everything, Playfair Display for headings and big numbers. */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold)
)
val Playfair = FontFamily(
    Font(R.font.playfair_regular, FontWeight.Normal),
    Font(R.font.playfair_semibold, FontWeight.SemiBold),
    Font(R.font.playfair_bold, FontWeight.Bold)
)

/** A squircle (rounded square with smooth corners), used for transaction icons. */
val SquircleShape = GenericShape { size, _ ->
    val a = size.width / 2f
    val b = size.height / 2f
    val steps = 96
    for (i in 0..steps) {
        val ang = 2.0 * Math.PI * i / steps
        val c = Math.cos(ang)
        val sn = Math.sin(ang)
        val x = a + a * (Math.signum(c) * Math.pow(Math.abs(c), 0.5)).toFloat()
        val y = b + b * (Math.signum(sn) * Math.pow(Math.abs(sn), 0.5)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Text or icon colour that stays readable on top of [c]. */
fun readableOn(c: Color): Color = if (c.luminance() > 0.55f) Color(0xFF111111) else Color.White

/**
 * The one colour picker used for cards, categories and goals.
 * It is a plain 6 x 2 grid with no scrolling of its own, so a swipe always scrolls the page or dialog around it,
 * and a colour is chosen only by a clean tap (a drag cancels the tap).
 */
@Composable
fun ColorPicker(selected: Long, size: Dp = 38.dp, onPick: (Long) -> Unit) {
    val pal = LocalPal.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        accentChoices.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { c ->
                    val on = c == selected
                    val col = Color(c)
                    Box(
                        Modifier
                            .size(size)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onPick(c) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (on) {
                            Box(Modifier.fillMaxSize().border(3.dp, pal.text, CircleShape))
                        }
                        Box(
                            Modifier
                                .size(if (on) size - 12.dp else size)
                                .clip(CircleShape)
                                .background(col),
                            contentAlignment = Alignment.Center
                        ) {
                            if (on) LIcon(R.drawable.lucide_check, readableOn(col), 14.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Modifier.noRipple(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    return this.clickable(interactionSource = src, indication = null) { onClick() }
}

/** Plain flat app background (the name is kept from the old glass theme). */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val pal = LocalPal.current
    Box(
        Modifier
            .fillMaxSize()
            .background(pal.bg1)
    ) {
        content()
    }
}

// =====================================================
// Building blocks
// =====================================================
@Composable
fun LIcon(id: Int, tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Icon(painterResource(id), contentDescription = null, tint = tint, modifier = modifier.size(size))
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
            .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep)))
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
            .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep)))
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
                .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep)))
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
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent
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
            .padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = bottom)
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconCircle(R.drawable.lucide_arrow_left) { onBack() }
                Spacer(Modifier.width(12.dp))
            }
            Text(title, color = pal.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, fontFamily = Playfair, modifier = Modifier.weight(1f))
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

/** Wide two-part tab bar: a light pill slides under the selected tab. */
@Composable
fun TopTabs(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val pal = LocalPal.current
    val track = if (pal.dark) Color(0xFF1C1C1E) else Color(0xFFE2E2E4)
    val pill = if (pal.dark) Color(0xFFF2F2F2) else Color.White
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(track)
            .padding(5.dp)
    ) {
        val w = maxWidth / options.size
        val off by animateDpAsState(
            targetValue = w * selected,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f)
        )
        Box(
            Modifier
                .offset(x = off)
                .width(w)
                .height(44.dp)
                .clip(RoundedCornerShape(50))
                .background(pill)
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, t ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .noRipple { onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        t,
                        color = if (i == selected) Color(0xFF111111) else pal.muted,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

/** Dark pill with a round plus, the same look as the Add Card button in the design. */
@Composable
fun AddPill(label: String, onClick: () -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier
            .tap(onClick)
            .clip(RoundedCornerShape(50))
            .background(if (pal.dark) Color(0xFF1E1E1E) else Color.Black)
            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (pal.dark) Color(0xFF333333) else Color.White),
            contentAlignment = Alignment.Center
        ) {
            LIcon(R.drawable.lucide_plus, if (pal.dark) Color.White else Color.Black, 16.dp)
        }
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

/** A card face with a little glass: colour gradient, soft sheen, a glowing corner and a bright edge. */
fun Modifier.glassFace(c: Color, radius: Dp = 26.dp, soft: Boolean = false): Modifier {
    val shape = RoundedCornerShape(radius)
    val light = c.luminance() > 0.55f
    val end = lerp(c, Color.Black, if (light) 0.16f else 0.5f)
    val a = if (soft) 0.85f else 1f
    return this
        .clip(shape)
        .background(Brush.linearGradient(listOf(c.copy(alpha = a), end.copy(alpha = a))))
        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.12f))))
        .drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.9f, 0f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.9f, 0f)
            )
        }
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.06f))), shape)
}
