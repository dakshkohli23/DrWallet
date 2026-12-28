package com.drwallet.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt

private fun DrawScope.drawSeries(
    vals: List<Double>,
    maxV: Double,
    color: Color,
    progress: Float,
    padTop: Float,
    selPos: Float,
    minV: Double = 0.0,
    showMarker: Boolean = true
) {
    val n = vals.size
    val w = size.width
    val h = size.height
    val step = w / (n - 1)
    fun yOf(v: Double): Float = h - ((v - minV) / (maxV - minV) * (h - padTop)).toFloat()

    val line = Path()
    val fill = Path()
    line.moveTo(0f, yOf(vals[0]))
    fill.moveTo(0f, yOf(vals[0]))
    for (i in 1 until n) {
        val x0 = (i - 1) * step
        val x1 = i * step
        val y0 = yOf(vals[i - 1])
        val y1 = yOf(vals[i])
        val mid = (x0 + x1) / 2f
        line.cubicTo(mid, y0, mid, y1, x1, y1)
        fill.cubicTo(mid, y0, mid, y1, x1, y1)
    }
    fill.lineTo(w, h)
    fill.lineTo(0f, h)
    fill.close()

    clipRect(right = w * progress + 1f) {
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent), startY = padTop, endY = h))
        drawPath(line, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }

    if (showMarker && progress > 0.98f) {
        val i0 = selPos.toInt().coerceIn(0, n - 1)
        val i1 = (i0 + 1).coerceAtMost(n - 1)
        val f = selPos - i0
        val mv = vals[i0] + (vals[i1] - vals[i0]) * f
        val mx = selPos * step
        drawCircle(Color.White, 7.dp.toPx(), Offset(mx, yOf(mv)))
        drawCircle(color, 4.5.dp.toPx(), Offset(mx, yOf(mv)))
    }
}

/** Two smooth lines that draw themselves left to right. Tap to move the marker. */
@Composable
fun LineChart(
    s: Series,
    sel: Int,
    animKey: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalPal.current
    val prog = remember(animKey) { Animatable(0f) }
    LaunchedEffect(animKey) { prog.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val selAnim by animateFloatAsState(
        targetValue = sel.toFloat(),
        animationSpec = tween(380, easing = FastOutSlowInEasing)
    )
    val n = s.labels.size
    val maxV = maxOf(s.income.maxOrNull() ?: 0.0, s.expense.maxOrNull() ?: 0.0, 1.0)

    Canvas(
        modifier.pointerInput(n) {
            detectTapGestures { o ->
                if (n > 1) {
                    val step = size.width.toFloat() / (n - 1)
                    onSelect((o.x / step).roundToInt().coerceIn(0, n - 1))
                }
            }
        }
    ) {
        val w = size.width
        val h = size.height
        val padTop = 12.dp.toPx()
        for (i in 0..3) {
            val y = padTop + (h - padTop) * i / 3f
            drawLine(pal.chip, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        if (n >= 2) {
            val mx = selAnim * (w / (n - 1))
            drawLine(pal.muted.copy(alpha = 0.35f), Offset(mx, padTop), Offset(mx, h), strokeWidth = 1.dp.toPx())
            drawSeries(s.expense, maxV, Red, prog.value, padTop, selAnim)
            drawSeries(s.income, maxV, Green, prog.value, padTop, selAnim)
        }
    }
}

@Composable
fun Donut(
    items: List<Pair<String, Double>>,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier
) {
    val pal = LocalPal.current
    val prog = remember(items) { Animatable(0f) }
    LaunchedEffect(items) { prog.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    val total = items.sumOf { it.second }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 22.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val tl = Offset(stroke / 2f, stroke / 2f)
            if (total <= 0.0) {
                drawArc(pal.chip, 0f, 360f, false, tl, arcSize, style = Stroke(stroke))
            } else {
                var start = -90f
                items.forEachIndexed { i, p ->
                    val sweep = (p.second / total * 360.0).toFloat() * prog.value
                    val gap = if (items.size > 1) 3f else 0f
                    drawArc(
                        chartColors[i % chartColors.size],
                        start,
                        (sweep - gap).coerceAtLeast(0.5f),
                        false,
                        tl,
                        arcSize,
                        style = Stroke(stroke)
                    )
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerBottom, color = pal.muted, fontSize = 11.sp)
            Text(centerTop, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

/** Income (green) and expense (red) bars per period; heights grow in one after another. */
@Composable
fun FlowBars(labels: List<String>, inc: List<Double>, exp: List<Double>) {
    val pal = LocalPal.current
    val maxV = maxOf(inc.maxOrNull() ?: 0.0, exp.maxOrNull() ?: 0.0, 1.0)
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    Row(
        Modifier
            .fillMaxWidth()
            .height(180.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        labels.forEachIndexed { i, l ->
            val hI by animateDpAsState(
                targetValue = if (go) (120.0 * inc[i] / maxV).dp.coerceAtLeast(3.dp) else 3.dp,
                animationSpec = tween(900, delayMillis = i * 80, easing = FastOutSlowInEasing)
            )
            val hE by animateDpAsState(
                targetValue = if (go) (120.0 * exp[i] / maxV).dp.coerceAtLeast(3.dp) else 3.dp,
                animationSpec = tween(900, delayMillis = i * 80 + 60, easing = FastOutSlowInEasing)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .width(12.dp)
                            .height(hI)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Green)
                    )
                    Box(
                        Modifier
                            .width(12.dp)
                            .height(hE)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Red)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(l, color = pal.muted, fontSize = 11.sp)
            }
        }
    }
}

/** This month (purple) against last month (grey), each point is the total balance at the end of that day. */
@Composable
fun TrendChart(a: List<Double>, b: List<Double>, animKey: Int, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val prog = remember(animKey) { Animatable(0f) }
    LaunchedEffect(animKey) { prog.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val all = a + b
    val lo0 = all.minOrNull() ?: 0.0
    val hi0 = all.maxOrNull() ?: 1.0
    val pad = maxOf((hi0 - lo0) * 0.12, 1.0)
    val lo = lo0 - pad
    val hi = hi0 + pad
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val padTop = 10.dp.toPx()
        for (i in 0..3) {
            val y = padTop + (h - padTop) * i / 3f
            drawLine(pal.chip, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        if (a.size >= 2 && b.size == a.size) {
            drawSeries(b, hi, pal.muted, prog.value, padTop, (b.size - 1).toFloat(), lo, false)
            drawSeries(a, hi, Purple, prog.value, padTop, (a.size - 1).toFloat(), lo, true)
        }
    }
}

@Composable
fun ScoreGauge(score: Int, color: Color, modifier: Modifier = Modifier, track: Color? = null, textColor: Color? = null, labelColor: Color? = null, showLabel: Boolean = true, numberSp: Int = 28) {
    val pal = LocalPal.current
    val prog = remember(score) { Animatable(0f) }
    LaunchedEffect(score) { prog.animateTo(score / 100f, tween(1100, easing = FastOutSlowInEasing)) }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val tl = Offset(stroke / 2f, stroke / 2f)
            drawArc(track ?: pal.chip, 135f, 270f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(color, 135f, 270f * prog.value, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text((prog.value * 100).roundToInt().toString(), color = textColor ?: pal.text, fontWeight = FontWeight.Bold, fontSize = numberSp.sp)
            if (showLabel) Text("out of 100", color = labelColor ?: pal.muted, fontSize = 10.sp)
        }
    }
}

/**
 * Rounded pill bars. The dark pill is this period, the faint pill behind it is the period before.
 * Tap or drag to pick a bar; the marker glides to it.
 */
@Composable
fun BarChart(
    s: BarSeries,
    sel: Int,
    animKey: Int,
    onSelect: (Int) -> Unit,
    curColor: Color,
    prevColor: Color,
    selColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val prog = remember(animKey) { Animatable(0f) }
    LaunchedEffect(animKey) { prog.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
    val selAnim by animateFloatAsState(
        targetValue = sel.toFloat(),
        animationSpec = tween(320, easing = FastOutSlowInEasing)
    )
    val n = s.labels.size
    val maxV = maxOf(s.cur.maxOrNull() ?: 0.0, s.prev.maxOrNull() ?: 0.0, 1.0)

    Canvas(
        modifier
            .pointerInput(n) {
                detectTapGestures { o ->
                    val slot = size.width.toFloat() / n
                    onSelect((o.x / slot).toInt().coerceIn(0, n - 1))
                }
            }
            .pointerInput(n) {
                detectHorizontalDragGestures { change, _ ->
                    val slot = size.width.toFloat() / n
                    onSelect((change.position.x / slot).toInt().coerceIn(0, n - 1))
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val slot = w / n
        val bw = (slot * (if (n > 12) 0.62f else 0.5f)).coerceAtLeast(4.dp.toPx())
        val top = 18.dp.toPx()
        val chartH = h - top
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 7.dp.toPx()))

        drawLine(gridColor, Offset(0f, top), Offset(w, top), strokeWidth = 1.dp.toPx(), pathEffect = dash)

        fun barH(v: Double, p: Float): Float = (v / maxV * chartH * p).toFloat().coerceAtLeast(bw * 0.9f * p)

        for (i in 0 until n) {
            val p = ((prog.value * (n + 5) - i) / 5f).coerceIn(0f, 1f)
            val cx = slot * (i + 0.5f)
            val ph = barH(s.prev[i], p)
            drawRoundRect(
                color = prevColor,
                topLeft = Offset(cx - bw / 2f, h - ph),
                size = androidx.compose.ui.geometry.Size(bw, ph),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f)
            )
            val cw = bw * 0.7f
            val ch = barH(s.cur[i], p)
            val isSel = i == sel
            val color = if (s.future[i]) curColor.copy(alpha = 0.25f) else if (isSel) selColor else curColor
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - cw / 2f, h - ch),
                size = androidx.compose.ui.geometry.Size(cw, ch),
                cornerRadius = CornerRadius(cw / 2f, cw / 2f)
            )
        }

        if (prog.value > 0.9f && sel in 0 until n) {
            val sx = slot * (selAnim + 0.5f)
            val i0 = selAnim.toInt().coerceIn(0, n - 1)
            val i1 = (i0 + 1).coerceAtMost(n - 1)
            val f = selAnim - i0
            val hh = barH(s.cur[i0], 1f) + (barH(s.cur[i1], 1f) - barH(s.cur[i0], 1f)) * f
            drawLine(gridColor, Offset(sx, 0f), Offset(sx, h - hh), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            drawCircle(Color.White, 6.dp.toPx(), Offset(sx, h - hh))
            drawCircle(selColor, 3.5.dp.toPx(), Offset(sx, h - hh))
        }
    }
}
