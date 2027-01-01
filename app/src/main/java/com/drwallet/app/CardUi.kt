package com.drwallet.app

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Card outline with a cut-out in the bottom-right corner, where the Add Card button sits. */
class NotchShape(
    private val radius: Dp,
    private val concave: Dp,
    private val notchFraction: Float,
    private val notchHeight: Dp
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = with(density) { radius.toPx() }
        val c = with(density) { concave.toPx() }
        val nw = w * notchFraction
        val nh = with(density) { notchHeight.toPx() }
        val p = Path()
        p.moveTo(r, 0f)
        p.lineTo(w - r, 0f)
        p.arcTo(Rect(w - 2 * r, 0f, w, 2 * r), 270f, 90f, false)
        p.lineTo(w, h - nh - r)
        p.arcTo(Rect(w - 2 * r, h - nh - 2 * r, w, h - nh), 0f, 90f, false)
        p.lineTo(w - nw + c, h - nh)
        p.arcTo(Rect(w - nw, h - nh, w - nw + 2 * c, h - nh + 2 * c), 270f, -90f, false)
        p.lineTo(w - nw, h - r)
        p.arcTo(Rect(w - nw - 2 * r, h - 2 * r, w - nw, h), 0f, 90f, false)
        p.lineTo(r, h)
        p.arcTo(Rect(0f, h - 2 * r, 2 * r, h), 90f, 90f, false)
        p.lineTo(0f, r)
        p.arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
        p.close()
        return Outline.Generic(p)
    }
}

/** Glass card surface: colour gradient, soft colour blobs, a light sheen and a bright edge. */
fun Modifier.glassBlobs(base: Color, shape: Shape): Modifier {
    val blue = lerp(base, Color(0xFF3C5BD8), 0.65f)
    val magenta = lerp(base, Color(0xFFC72E9B), 0.55f)
    val top = lerp(base, Color.White, 0.22f)
    val bottom = lerp(base, Color.Black, 0.28f)
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(top, base, bottom)))
        .drawBehind {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(listOf(blue.copy(alpha = 0.85f), Color.Transparent), center = Offset(w * 0.12f, h * 0.9f), radius = w * 0.55f),
                radius = w * 0.55f,
                center = Offset(w * 0.12f, h * 0.9f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(magenta.copy(alpha = 0.75f), Color.Transparent), center = Offset(w * 0.82f, h * 0.4f), radius = w * 0.5f),
                radius = w * 0.5f,
                center = Offset(w * 0.82f, h * 0.4f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center = Offset(w * 0.5f, -h * 0.1f), radius = w * 0.7f),
                radius = w * 0.7f,
                center = Offset(w * 0.5f, -h * 0.1f)
            )
        }
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.5f))), shape)
}

/** Draws its content scaled to fit a fixed box, so every logo takes the same display area. */
@Composable
fun FitBox(width: Dp, height: Dp, content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.size(width, height)) { ms, c ->
        val w = c.maxWidth
        val h = c.maxHeight
        val p = ms.first().measure(Constraints())
        val sc = minOf(w.toFloat() / p.width.coerceAtLeast(1), h.toFloat() / p.height.coerceAtLeast(1))
        layout(w, h) {
            p.placeRelativeWithLayer((w - p.width) / 2, (h - p.height) / 2) {
                scaleX = sc
                scaleY = sc
            }
        }
    }
}

/** Visa, Mastercard, RuPay and Amex marks, all shown in the same 56 x 22 area. */
@Composable
fun NetworkLogo(net: String, onLight: Boolean) {
    FitBox(56.dp, 22.dp) { NetworkMark(net, onLight, 22.dp) }
}

/** The bank the card belongs to (falls back to the name entered for the card). */
fun bankNameOf(a: Account): String = banks.firstOrNull { it.key == a.bank && it.kind != "cash" }?.name ?: a.name

/** Payment network mark: VISA, RuPay, Mastercard or AMEX. */
@Composable
fun NetworkMark(net: String, onLight: Boolean, height: Dp = 22.dp) {
    val fs = (height.value * 1.0f).sp
    if (net == "visa") {
        Text("VISA", color = if (onLight) Color(0xFF1F3BDD) else Color.White, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = fs)
    } else if (net == "rupay") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("RuPay", color = if (onLight) Color(0xFF1B3F94) else Color.White, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = (height.value * 0.85f).sp)
            Spacer(Modifier.width(2.dp))
            Canvas(Modifier.size(width = 12.dp, height = 12.dp)) {
                val w = size.width
                val h = size.height
                val o = Path()
                o.moveTo(0f, 0f)
                o.lineTo(w * 0.55f, h / 2f)
                o.lineTo(0f, h)
                o.close()
                drawPath(o, Color(0xFFF7941D))
                val g = Path()
                g.moveTo(w * 0.45f, 0f)
                g.lineTo(w, h / 2f)
                g.lineTo(w * 0.45f, h)
                g.close()
                drawPath(g, Color(0xFF3DA35D))
            }
        }
    } else if (net == "mastercard") {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(width = (height.value * 1.5f).dp, height = height)) {
                val r = size.height / 2f
                drawCircle(Color(0xFFEB001B), r, Offset(r, r))
                drawCircle(Color(0xFFF79E1B).copy(alpha = 0.92f), r, Offset(size.width - r, r))
            }
            Text("mastercard", color = if (onLight) Color(0xFF222222) else Color.White, fontSize = 6.sp, maxLines = 1)
        }
    } else if (net == "amex") {
        Text("AMEX", color = if (onLight) Color(0xFF2E77BC) else Color.White, fontWeight = FontWeight.Black, fontSize = (height.value * 0.8f).sp)
    }
}

/** **** **** **** 4364 with the last four digits larger. */
@Composable
fun MaskedNumber(a: Account, fg: Color, small: Boolean = false) {
    if (a.last4.isEmpty()) return
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontSize = (if (small) 9 else 11).sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)) { append("**** **** **** ") }
            withStyle(SpanStyle(fontSize = (if (small) 14 else 17).sp)) { append(a.last4) }
        },
        color = fg,
        maxLines = 1
    )
}

/** A card peeking out from behind the front card: network mark on the left, number on the right. */
@Composable
fun StripFace(a: Account?, word: String, dark: Boolean, modifier: Modifier) {
    val c0 = if (a != null) Color(a.color) else Amber
    val c = if (dark) lerp(c0, Color.Black, 0.18f) else c0
    val light = c.luminance() > 0.5f
    val fg = if (light) Color(0xFF111111) else Color.White
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(c, Color.White, 0.10f), c, lerp(c, Color.Black, 0.08f))))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(46.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (a != null) {
                if (a.network.isNotEmpty()) {
                    Box(Modifier.size(width = 62.dp, height = 28.dp), contentAlignment = Alignment.CenterStart) {
                        NetworkLogo(a.network, light)
                    }
                } else {
                    Text(a.name, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
                Spacer(Modifier.weight(1f))
                MaskedNumber(a, fg, small = true)
                Spacer(Modifier.width(8.dp))
                BankBadge(a.name, a.bank, a.color, 22.dp, flat = fg)
            } else {
                Text(word.replaceFirstChar { it.uppercase() } + " card", color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The front card. With notch = true it has the cut-out and the separate Add Card button beside it. */
@Composable
fun CardFace(
    a: Account?,
    balance: Double,
    kind: String,
    hide: Boolean,
    spent: Double,
    holder: String,
    notch: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val pal = LocalPal.current
    val base0 = if (a != null) Color(a.color) else Purple
    val base = if (pal.dark) lerp(base0, Color.Black, 0.30f) else base0
    val light = base.luminance() > 0.6f
    val fg = if (light) Color(0xFF111111) else Color.White
    val shape: Shape = if (notch) NotchShape(26.dp, 18.dp, 0.37f, 52.dp) else RoundedCornerShape(26.dp)
    val credit = (a?.kind ?: kind) == "credit"
    val word = if (kind == "credit") "credit" else "debit"

    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .tap(onClick)
                .glassBlobs(base, shape)
        ) {
            if (a != null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(width = 62.dp, height = 32.dp), contentAlignment = Alignment.CenterStart) {
                            if (a.network.isNotEmpty()) {
                                NetworkLogo(a.network, light)
                            } else {
                                BankBadge(a.name, a.bank, a.color, 30.dp, flat = fg)
                            }
                        }
                        if (a.network.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            LIcon(R.drawable.ic_contactless, fg.copy(alpha = 0.9f), 22.dp)
                        }
                        Spacer(Modifier.weight(1f))
                        MaskedNumber(a, fg)
                    }
                    Spacer(Modifier.height(6.dp))
                    val amountText = if (hide) "••••••" else fmt(if (credit) (-balance).coerceAtLeast(0.0) else balance)
                    val amountSp = if (amountText.length <= 9) 28 else if (amountText.length <= 11) 25 else if (amountText.length <= 13) 22 else 19
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(if (credit) "Outstanding" else "Balance", color = fg.copy(alpha = 0.85f), fontSize = 12.sp, lineHeight = 15.sp)
                            Text(
                                amountText,
                                color = fg,
                                fontSize = amountSp.sp,
                                lineHeight = (amountSp * 1.2f).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Column(Modifier.width(96.dp), horizontalAlignment = Alignment.End) {
                            if (a.expiry.isNotEmpty()) {
                                Text("Exp. Date", color = fg.copy(alpha = 0.85f), fontSize = 11.sp)
                                Text(a.expiry, color = fg, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                            } else {
                                Text("This month", color = fg.copy(alpha = 0.85f), fontSize = 11.sp)
                                Text(if (hide) "••••" else fmt(spent), color = fg, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Column(Modifier.fillMaxWidth(if (notch) 0.6f else 1f)) {
                        Text(
                            bankNameOf(a),
                            color = fg.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            holder,
                            color = fg,
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text("No " + word + " card yet", color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap Add Card to start", color = fg.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
        }
        if (notch) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(0.37f)
                    .padding(start = 8.dp)
                    .height(46.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .tap(onAdd)
                        .clip(RoundedCornerShape(50))
                        .background(if (pal.dark) Color(0xFF1C1C1E) else Color.Black),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    LIcon(R.drawable.lucide_plus, Color.White, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Card", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
                }
            }
        }
    }
}

/** Front card with up to two cards peeking out behind it. Tap to bring the next one forward. */
@Composable
fun StackFace(
    d: AppData,
    kind: String,
    list: List<Account>,
    i: Int,
    hide: Boolean,
    onCycle: () -> Unit,
    onAdd: () -> Unit
) {
    val pal = LocalPal.current
    val b = monthBounds(0)
    val word = if (kind == "credit") "credit" else "debit"
    val acc = list.getOrNull(i)
    val strips = mutableListOf<Account?>()
    if (list.size >= 3) {
        strips.add(list[(i + 2) % list.size])
        strips.add(list[(i + 1) % list.size])
    } else if (list.size == 2) {
        strips.add(list[(i + 1) % list.size])
    } else {
        strips.add(null)
    }
    val stripH = 46.dp
    val faceH = 184.dp
    val spent = if (acc != null) d.txs.filter { it.accountId == acc.id && it.type == "expense" && it.date >= b.first && it.date < b.second }.sumOf { it.amount } else 0.0
    val onStrip: () -> Unit = if (list.size > 1) onCycle else onAdd
    val holder = if (acc != null) acc.holder.ifBlank { d.prefs.name } else ""

    Box(
        Modifier
            .fillMaxWidth()
            .height(stripH * strips.size + faceH)
    ) {
        strips.forEachIndexed { idx, sAcc ->
            StripFace(
                sAcc,
                word,
                pal.dark,
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = stripH * idx)
                    .fillMaxWidth()
                    .height(stripH * (strips.size - idx) + 40.dp)
                    .tap { onStrip() }
            )
        }
        CardFace(
            a = acc,
            balance = if (acc != null) balanceOf(d, acc) else 0.0,
            kind = kind,
            hide = hide,
            spent = spent,
            holder = holder,
            notch = true,
            onAdd = onAdd,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(faceH),
            onClick = onCycle
        )
    }
}
