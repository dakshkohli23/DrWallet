package com.drwallet.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
    selPos: Float
) {
    val n = vals.size
    val w = size.width
    val h = size.height
    val step = w / (n - 1)
    fun yOf(v: Double): Float = h - (v / maxV * (h - padTop)).toFloat()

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

    if (progress > 0.98f) {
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
