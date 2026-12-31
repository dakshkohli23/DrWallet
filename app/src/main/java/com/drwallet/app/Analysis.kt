package com.drwallet.app

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// =====================================================
// Date ranges
// =====================================================
class DRange(val label: String, val from: Long, val to: Long)

val rangeLabels = listOf(
    "Today", "Yesterday", "This Week", "Last Week", "This Month", "Last Month",
    "Last 3 Months", "Last 6 Months", "This Year", "Last Year", "Custom"
)

private fun weekStartMon(ms: Long): Long {
    val c = Calendar.getInstance()
    c.firstDayOfWeek = Calendar.MONDAY
    c.timeInMillis = ms
    c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    return dayStart(c.timeInMillis)
}

private fun yearStart(offset: Int): Long {
    val c = Calendar.getInstance()
    c.add(Calendar.YEAR, offset)
    c.set(Calendar.DAY_OF_YEAR, 1)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun rangeFor(label: String, customFrom: Long, customTo: Long): DRange {
    val now = System.currentTimeMillis()
    val t0 = dayStart(now)
    val w0 = weekStartMon(t0)
    return when (label) {
        "Today" -> DRange(label, t0, t0 + DAY_MS)
        "Yesterday" -> DRange(label, t0 - DAY_MS, t0)
        "This Week" -> DRange(label, w0, w0 + 7 * DAY_MS)
        "Last Week" -> DRange(label, w0 - 7 * DAY_MS, w0)
        "This Month" -> DRange(label, monthBounds(0).first, monthBounds(0).second)
        "Last Month" -> DRange(label, monthBounds(-1).first, monthBounds(-1).second)
        "Last 3 Months" -> DRange(label, monthBounds(-2).first, monthBounds(0).second)
        "Last 6 Months" -> DRange(label, monthBounds(-5).first, monthBounds(0).second)
        "This Year" -> DRange(label, yearStart(0), yearStart(1))
        "Last Year" -> DRange(label, yearStart(-1), yearStart(0))
        else -> DRange(label, dayStart(minOf(customFrom, customTo)), dayStart(maxOf(customFrom, customTo)) + DAY_MS)
    }
}

private fun totalOf(list: List<Tx>, type: String): Double = list.filter { it.type == type }.sumOf { it.amount }

private fun byCategory(list: List<Tx>, type: String): List<Pair<String, Double>> =
    list.filter { it.type == type }
        .groupBy { it.category }
        .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.second }

private fun accGroup(a: Account?): String = when (a?.kind) {
    "cash" -> "Cash"
    "upi" -> "Wallet"
    null -> "Account"
    else -> "Bank"
}

// =====================================================
// Small building blocks
// =====================================================
@Composable
private fun ACard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(18.dp)
    ) {
        content()
    }
}

/** A heading with a small icon tile and a short line under it. */
@Composable
private fun SectionHead(icon: Int, title: String, sub: String) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(40.dp)
                .clip(SquircleShape)
                .background(Purple.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            LIcon(icon, Purple, 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFamily = Playfair)
            Text(sub, color = pal.muted, fontSize = 12.sp)
        }
    }
}

/** A small tile: a label, a number that always fits, and an optional note that can wrap. */
@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, note: String = "", threeLines: Boolean = false) {
    val pal = LocalPal.current
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(pal.chip)
            .padding(12.dp)
    ) {
        Text(label, color = pal.muted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        FitText(value, color = if (color == Color.Unspecified) pal.text else color, fontSize = 17, fontWeight = FontWeight.Bold, fontFamily = Righteous)
        if (threeLines) {
            Spacer(Modifier.height(2.dp))
            Text(if (note.isEmpty()) " " else note, color = pal.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else if (note.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(note, color = pal.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text(label, color = pal.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(
            value,
            color = if (valueColor == Color.Unspecified) pal.text else valueColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Two thin bars: this period and the one before, on the same scale. */
@Composable
private fun DualBars(now: Double, before: Double, color: Color) {
    val pal = LocalPal.current
    val mx = maxOf(now, before, 0.01)
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(pal.chip)) {
            Box(Modifier.fillMaxWidth((now / mx).toFloat().coerceIn(0.02f, 1f)).height(6.dp).clip(RoundedCornerShape(50)).background(color))
        }
        Spacer(Modifier.height(3.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(pal.chip)) {
            Box(Modifier.fillMaxWidth((before / mx).toFloat().coerceIn(0.02f, 1f)).height(6.dp).clip(RoundedCornerShape(50)).background(pal.muted.copy(alpha = 0.5f)))
        }
    }
}

@Composable
private fun CompareRow(title: String, now: Double, before: Double, upIsBad: Boolean) {
    val pal = LocalPal.current
    val change: Double? = if (before > 0.005) (now - before) / before * 100.0 else null
    val good = if (change == null) true else if (upIsBad) change <= 0 else change >= 0
    val col = if (change == null || Math.abs(change) < 0.5) pal.muted else if (good) Green else Red
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("before " + fmt(before), color = pal.muted, fontSize = 11.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(fmt(now), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = Righteous, softWrap = false)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(col.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    if (change == null) "new" else (if (change > 0) "+" else "") + "%.0f".format(change) + "%",
                    color = col,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        DualBars(now, before, if (upIsBad) Red else Green)
    }
}

private class CRow(val label: String, val now: Double, val before: Double, val upIsBad: Boolean)

/** One compact comparison line: name, now, before and the change. */
@Composable
private fun CompareLine(r: CRow) {
    val pal = LocalPal.current
    val change: Double? = if (r.before > 0.005) (r.now - r.before) / r.before * 100.0 else null
    val good = if (change == null) true else if (r.upIsBad) change <= 0 else change >= 0
    val col = if (change == null || Math.abs(change) < 0.5) pal.muted else if (good) Green else Red
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(r.label, color = pal.text, fontSize = 13.sp, modifier = Modifier.weight(1.2f))
        FitText(fmt(r.now), color = pal.text, fontSize = 12, fontWeight = FontWeight.Bold, fontFamily = Righteous, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(6.dp))
        FitText(fmt(r.before), color = pal.muted, fontSize = 12, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
        Box(Modifier.width(58.dp), contentAlignment = Alignment.CenterEnd) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(col.copy(alpha = 0.16f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    if (change == null) "new" else (if (change > 0) "+" else "") + "%.0f".format(change) + "%",
                    color = col,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun CompareGroup(title: String, rows: List<CRow>) {
    val pal = LocalPal.current
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Purple, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.2f))
            Text("Now", color = pal.muted, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Text("Before", color = pal.muted, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(58.dp))
        }
        rows.forEach { CompareLine(it) }
    }
}

/** A short, minimal transaction line: icon, name, category, account and date, then the amount. */
@Composable
fun CompactTxRow(d: AppData, t: Tx, onClick: () -> Unit) {
    val pal = LocalPal.current
    val isTransfer = t.type == "transfer"
    val cat = if (isTransfer) null else d.categories.firstOrNull { it.name == t.category && it.type == t.type }
    val col = if (cat != null) catColorIn(d, cat) else Purple
    val kind = if (isTransfer) "Transfer" else t.category
    val title = if (t.note.isBlank()) kind else t.note
    val acc = d.accounts.firstOrNull { it.id == t.accountId }?.name ?: "-"
    val where = if (isTransfer) acc + " to " + (d.accounts.firstOrNull { it.id == t.toAccountId }?.name ?: "-") else acc
    val amountColor = if (t.type == "income") Green else if (isTransfer) Purple else Red
    Row(
        Modifier
            .fillMaxWidth()
            .tap(onClick)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(SquircleShape)
                .background(lerp(col, Color.White, 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            LIcon(if (isTransfer) R.drawable.lucide_arrow_left_right else txIcon(d, t), col, 18.dp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                kind + "  •  " + where + "  •  " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(t.date)),
                color = pal.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            (if (t.type == "income") "+" else if (t.type == "expense") "-" else "") + fmt(t.amount),
            color = amountColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            fontFamily = Righteous,
            softWrap = false
        )
    }
}

// =====================================================
// The analysis screen
// =====================================================
@Composable
fun AnalysisScreen(d: AppData, nav: Nav, onBack: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var label by remember { mutableStateOf("This Month") }
    var customFrom by remember { mutableStateOf(monthBounds(0).first) }
    var customTo by remember { mutableStateOf(System.currentTimeMillis()) }
    var typeSel by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var catFilter by remember { mutableStateOf("") }
    var accFilter by remember { mutableStateOf(0L) }
    var sort by remember { mutableStateOf(0) }
    var shown by remember { mutableStateOf(8) }
    var showFilters by remember { mutableStateOf(false) }
    var reportKind by remember { mutableStateOf(0) }

    val now = System.currentTimeMillis()
    val r = rangeFor(label, customFrom, customTo)
    val span = r.to - r.from
    val cur = d.txs.filter { it.date >= r.from && it.date < r.to }
    val pre = d.txs.filter { it.date >= r.from - span && it.date < r.from }
    val df = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    val dShort = SimpleDateFormat("d MMM", Locale.getDefault())
    fun acc(id: Long): Account? = d.accounts.firstOrNull { it.id == id }
    fun accName(id: Long): String = acc(id)?.name ?: "-"

    val inc = totalOf(cur, "income")
    val exp = totalOf(cur, "expense")
    val trf = totalOf(cur, "transfer")
    val net = inc - exp
    val end = minOf(r.to, now)
    val days = maxOf(1L, (end - r.from + DAY_MS - 1) / DAY_MS).toInt()
    val months = maxOf(1.0, days / 30.0)
    // main categories: small ones are added into the category they sit under
    val expCats = cur.filter { it.type == "expense" }
        .groupBy { majorName(d, it.category, "expense") }
        .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.second }
    val incCats = cur.filter { it.type == "income" }
        .groupBy { majorName(d, it.category, "income") }
        .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.second }

    Page("Deep dive", onBack = onBack) {
        // ---------------- date range ----------------
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rangeLabels.forEach { l -> Chip(l, l == label) { label = l; shown = 8 } }
        }
        Spacer(Modifier.height(10.dp))
        if (label == "Custom") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GButton("From " + dShort.format(Date(customFrom)), Modifier.weight(1f), filled = false) { pickDate(ctx, customFrom) { customFrom = it } }
                GButton("To " + dShort.format(Date(customTo)), Modifier.weight(1f), filled = false) { pickDate(ctx, customTo) { customTo = it } }
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(df.format(Date(r.from)) + " to " + df.format(Date(r.to - 1)), color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))

        // ---------------- snapshot ----------------
        SectionHead(R.drawable.lucide_wallet, "Snapshot", "Money in and money out")
        ACard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Net cash flow", color = pal.muted, fontSize = 12.sp)
                    FitText(
                        (if (net > 0) "+" else "") + fmt(net),
                        color = if (net >= 0) Green else Red,
                        fontSize = 32,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Righteous
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background((if (net >= 0) Green else Red).copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(if (net >= 0) "Positive" else "Negative", color = if (net >= 0) Green else Red, fontWeight = FontWeight.Bold, fontSize = 12.sp, softWrap = false)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Income", fmt(inc), Modifier.weight(1f), Green)
                MiniStat("Expense", fmt(exp), Modifier.weight(1f), Red)
                MiniStat("Transfers", fmt(trf), Modifier.weight(1f), Purple)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Saved", if (inc > 0) "%.0f".format((net / inc) * 100.0) + "%" else "-", Modifier.weight(1f))
                MiniStat("Entries", cur.size.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Transfers move money between your accounts, so they are never counted as income or expense.",
                color = pal.muted,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        ACard {
            Text("6 months", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(Green, "Income", "")
                LegendDot(Red, "Expense", "")
            }
            Spacer(Modifier.height(10.dp))
            val labels = ArrayList<String>()
            val incs = ArrayList<Double>()
            val exps = ArrayList<Double>()
            for (o in -5..0) {
                val mb = monthBounds(o)
                labels.add(SimpleDateFormat("MMM", Locale.getDefault()).format(Date(mb.first)))
                incs.add(sumTx(d.txs, "income", mb.first, mb.second))
                exps.add(sumTx(d.txs, "expense", mb.first, mb.second))
            }
            FlowBars(labels, incs, exps)
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- where it went ----------------
        SectionHead(R.drawable.lucide_chart_pie, "Where it went", "Spending by main category")
        ACard {
            if (expCats.isEmpty()) {
                Text("No expenses in this range.", color = pal.muted)
            } else {
                val top = expCats.take(5)
                val rest = expCats.drop(5).sumOf { it.second }
                val slices = if (rest > 0) top + Pair("Others", rest) else top
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Donut(slices, fmt(exp), "spent", Modifier.size(190.dp))
                }
                Spacer(Modifier.height(14.dp))
                slices.forEachIndexed { i, p ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(chartColors[i % chartColors.size]))
                        Spacer(Modifier.width(10.dp))
                        Text(p.first, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text("%.0f".format(p.second / exp * 100.0) + "%", color = pal.muted, fontSize = 12.sp, softWrap = false)
                        Spacer(Modifier.width(10.dp))
                        Text(fmt(p.second), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = Righteous, softWrap = false)
                    }
                }
            }
        }
        if (incCats.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            ACard {
                Text("Income sources", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                val mx = maxOf(incCats.first().second, 1.0)
                incCats.take(6).forEachIndexed { i, p ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.first, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(fmt(p.second), color = Green, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = Righteous, softWrap = false)
                        }
                        Spacer(Modifier.height(6.dp))
                        ProgressBar((p.second / mx).toFloat(), Green, height = 8.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- highlights ----------------
        SectionHead(R.drawable.lucide_star, "Highlights", "The numbers that stand out")
        val bigExp = cur.filter { it.type == "expense" }.maxByOrNull { it.amount }
        val bigInc = cur.filter { it.type == "income" }.maxByOrNull { it.amount }
        ACard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Biggest spend", if (bigExp != null) fmt(bigExp.amount) else "-", Modifier.weight(1f), Red,
                    if (bigExp != null) (if (bigExp.note.isBlank()) bigExp.category else bigExp.note) else "none yet", true)
                MiniStat("Biggest income", if (bigInc != null) fmt(bigInc.amount) else "-", Modifier.weight(1f), Green,
                    if (bigInc != null) (if (bigInc.note.isBlank()) bigInc.category else bigInc.note) else "none yet", true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Spend per day", fmt(exp / days), Modifier.weight(1f), Color.Unspecified, "average", true)
                MiniStat("Spend per month", fmt(exp / months), Modifier.weight(1f), Color.Unspecified, "average", true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Top category", expCats.firstOrNull()?.let { fmt(it.second) } ?: "-", Modifier.weight(1f), Color.Unspecified,
                    expCats.firstOrNull()?.first ?: "none yet", true)
                MiniStat("Smallest category", if (expCats.size > 1) fmt(expCats.last().second) else "-", Modifier.weight(1f), Color.Unspecified,
                    if (expCats.size > 1) expCats.last().first else "none yet", true)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Top income", incCats.firstOrNull()?.let { fmt(it.second) } ?: "-", Modifier.weight(1f), Green,
                    incCats.firstOrNull()?.first ?: "none yet", true)
                MiniStat("Income per day", fmt(inc / days), Modifier.weight(1f), Green, "average", true)
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- compare ----------------
        val m0 = monthBounds(0)
        val m1 = monthBounds(-1)
        val t0 = dayStart(now)
        val w0 = weekStartMon(t0)
        SectionHead(R.drawable.lucide_trending_up, "Compare", "Now against before")
        ACard {
            CompareGroup("This range", listOf(
                CRow("Income", inc, totalOf(pre, "income"), false),
                CRow("Expense", exp, totalOf(pre, "expense"), true),
                CRow("Net", net, totalOf(pre, "income") - totalOf(pre, "expense"), false)
            ))
            CompareGroup("Month", listOf(
                CRow("Expense", sumTx(d.txs, "expense", m0.first, m0.second), sumTx(d.txs, "expense", m1.first, m1.second), true),
                CRow("Income", sumTx(d.txs, "income", m0.first, m0.second), sumTx(d.txs, "income", m1.first, m1.second), false)
            ))
            CompareGroup("Week", listOf(
                CRow("Expense", sumTx(d.txs, "expense", w0, w0 + 7 * DAY_MS), sumTx(d.txs, "expense", w0 - 7 * DAY_MS, w0), true),
                CRow("Income", sumTx(d.txs, "income", w0, w0 + 7 * DAY_MS), sumTx(d.txs, "income", w0 - 7 * DAY_MS, w0), false)
            ))
            CompareGroup("Today", listOf(
                CRow("vs daily avg", sumTx(d.txs, "expense", t0, t0 + DAY_MS), sumTx(d.txs, "expense", t0 - 30 * DAY_MS, t0) / 30.0, true)
            ))
            val monthCats = d.txs.filter { it.type == "expense" && it.date >= m0.first && it.date < m0.second }
                .groupBy { majorName(d, it.category, "expense") }
                .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
                .sortedByDescending { it.second }
                .take(4)
            if (monthCats.isNotEmpty()) {
                CompareGroup("Top categories", monthCats.map { p ->
                    CRow(
                        p.first,
                        p.second,
                        d.txs.filter { it.type == "expense" && majorName(d, it.category, "expense") == p.first && it.date >= m1.first && it.date < m1.second }.sumOf { it.amount },
                        true
                    )
                })
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- cash flow ----------------
        SectionHead(R.drawable.lucide_trending_down, "Cash flow", "What is left after spending")
        ACard {
            fun netOf(x: Long, y: Long): Double = sumTx(d.txs, "income", x, y) - sumTx(d.txs, "expense", x, y)
            val nToday = netOf(t0, t0 + DAY_MS)
            val nWeek = netOf(w0, w0 + 7 * DAY_MS)
            val nMonth = netOf(m0.first, m0.second)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Today", fmt(nToday), Modifier.weight(1f), if (nToday >= 0) Green else Red)
                MiniStat("This week", fmt(nWeek), Modifier.weight(1f), if (nWeek >= 0) Green else Red)
                MiniStat("This month", fmt(nMonth), Modifier.weight(1f), if (nMonth >= 0) Green else Red)
            }
            Spacer(Modifier.height(10.dp))
            InfoRow("Money in", fmt(inc), Green)
            InfoRow("Money out", fmt(exp), Red)
            InfoRow("Average per day", fmt(net / days))
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- transfers ----------------
        val trfList = cur.filter { it.type == "transfer" }
        SectionHead(R.drawable.lucide_arrow_left_right, "Transfers", "Money moved between accounts")
        ACard {
            if (trfList.isEmpty()) {
                Text("No transfers in this range.", color = pal.muted)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("Moved", fmt(trf), Modifier.weight(1f), Purple)
                    MiniStat("Transfers", trfList.size.toString(), Modifier.weight(1f))
                    MiniStat("Average", fmt(trf / trfList.size), Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                Text("By type", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val types = trfList.groupBy { accGroup(acc(it.accountId)) + " to " + accGroup(acc(it.toAccountId)) }
                    .map { Triple(it.key, it.value.size, it.value.sumOf { t -> t.amount }) }
                    .sortedByDescending { it.third }
                val tmx = maxOf(types.first().third, 1.0)
                types.forEach { p ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.first + "  (" + p.second + ")", color = pal.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(fmt(p.third), color = Purple, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = Righteous, softWrap = false)
                        }
                        Spacer(Modifier.height(5.dp))
                        ProgressBar((p.third / tmx).toFloat(), Purple, height = 8.dp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Most used accounts", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val used = HashMap<Long, Int>()
                trfList.forEach { t ->
                    used[t.accountId] = (used[t.accountId] ?: 0) + 1
                    used[t.toAccountId] = (used[t.toAccountId] ?: 0) + 1
                }
                used.entries.sortedByDescending { it.value }.take(3).forEach { InfoRow(accName(it.key), it.value.toString() + " transfers") }
                Spacer(Modifier.height(10.dp))
                Text("Account to account", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                trfList.groupBy { Pair(it.accountId, it.toAccountId) }
                    .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
                    .sortedByDescending { it.second }
                    .take(4)
                    .forEach { InfoRow(accName(it.first.first) + " to " + accName(it.first.second), fmt(it.second)) }
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- smart tips, only from real numbers ----------------
        val notes = ArrayList<String>()
        if (expCats.isNotEmpty() && exp > 0) {
            val top = expCats.first()
            notes.add(top.first + " takes " + "%.0f".format(top.second / exp * 100.0) + "% of your spending in this range.")
            notes.add("Spend 10% less on " + top.first + " and you keep about " + fmtPlain(d, top.second / months * 0.1) + " a month.")
        }
        val preExp = totalOf(pre, "expense")
        if (preExp > 0 && exp > 0) {
            val ch = (exp - preExp) / preExp * 100.0
            if (ch >= 15) notes.add("Spending is up " + "%.0f".format(ch) + "% compared with just before.")
            if (ch <= -15) notes.add("Spending is down " + "%.0f".format(-ch) + "% compared with just before. Nice.")
        }
        if (exp > inc && exp > 0) notes.add("You spent more than you earned in this range.")
        val hist = d.txs.filter { it.type == "expense" && it.date >= now - 90 * DAY_MS }
        if (hist.size >= 10) {
            val mean = hist.sumOf { it.amount } / hist.size
            val sd = Math.sqrt(hist.sumOf { (it.amount - mean) * (it.amount - mean) } / hist.size)
            cur.filter { it.type == "expense" && it.amount > mean + 2 * sd }
                .sortedByDescending { it.amount }
                .take(3)
                .forEach { t ->
                    notes.add("Unusual: " + (if (t.note.isBlank()) t.category else t.note) + " " + fmtPlain(d, t.amount) + " on " + dShort.format(Date(t.date)) + ". A normal expense is about " + fmtPlain(d, mean) + ".")
                }
        }
        val rec = d.txs.filter { it.type == "expense" && it.date >= now - 200 * DAY_MS }
            .groupBy { (if (it.note.isBlank()) it.category else it.note).lowercase().trim() }
            .filter { e ->
                val monthsSeen = e.value.map { t ->
                    val c = Calendar.getInstance()
                    c.timeInMillis = t.date
                    c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
                }.distinct()
                val avg = e.value.sumOf { it.amount } / e.value.size
                monthsSeen.size >= 3 && e.value.size >= 3 && avg > 0 &&
                    (e.value.maxOf { it.amount } - e.value.minOf { it.amount }) / avg <= 0.25
            }
        rec.entries.take(3).forEach { e ->
            val avg = e.value.sumOf { it.amount } / e.value.size
            notes.add(e.key.replaceFirstChar { it.uppercase() } + " repeats every month, about " + fmtPlain(d, avg) + ".")
        }
        val mb = monthBounds(0)
        d.categories.filter { it.type == "expense" && it.budget > 0 }.forEach { c ->
            val spent = sumTx(d.txs.filter { it.category in familyNames(d, c) }, "expense", mb.first, mb.second)
            if (spent > c.budget) notes.add(c.name + " is over budget: " + fmtPlain(d, spent) + " of " + fmtPlain(d, c.budget) + ".")
            else if (spent >= c.budget * 0.8) notes.add(c.name + " has used " + "%.0f".format(spent / c.budget * 100.0) + "% of its budget.")
        }
        SectionHead(R.drawable.lucide_lightbulb, "Smart tips", "From your own numbers")
        ACard {
            if (notes.isEmpty()) Text("Add a few more transactions and tips will show up here.", color = pal.muted, fontSize = 13.sp)
            notes.forEachIndexed { i, n ->
                if (i > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(SquircleShape)
                            .background(Amber.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(R.drawable.lucide_lightbulb, Amber, 16.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(n, color = pal.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- history: search, filters, sort ----------------
        val typeName = listOf("all", "expense", "income", "transfer")[typeSel]
        val typed = cur.filter { typeSel == 0 || it.type == typeName }
        var list = typed
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter { t ->
                t.note.lowercase().contains(q) || t.category.lowercase().contains(q) ||
                    accName(t.accountId).lowercase().contains(q) || t.amount.toString().contains(q)
            }
        }
        if (catFilter.isNotEmpty()) list = list.filter { it.category == catFilter }
        if (accFilter != 0L) list = list.filter { it.accountId == accFilter || it.toAccountId == accFilter }
        list = when (sort) {
            0 -> list.sortedByDescending { it.date }
            1 -> list.sortedBy { it.date }
            2 -> list.sortedByDescending { it.amount }
            else -> list.sortedBy { it.amount }
        }
        SectionHead(R.drawable.lucide_receipt, "History", "Every entry in this range")
        ACard {
            Segmented(listOf("All", "Expense", "Income", "Transfer"), typeSel) { typeSel = it; catFilter = ""; shown = 8 }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GField(query, { query = it; shown = 8 }, "Search", Modifier.weight(1f), fontSize = 13)
                Spacer(Modifier.width(8.dp))
                val active = catFilter.isNotEmpty() || accFilter != 0L || sort != 0
                Chip(if (active) "Filters  •" else "Filters", showFilters) { showFilters = !showFilters }
            }
            if (showFilters) {
                Spacer(Modifier.height(10.dp))
                val cats = typed.map { it.category }.distinct().sorted().take(14)
                if (cats.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("All categories", catFilter.isEmpty()) { catFilter = "" }
                        cats.forEach { c -> Chip(c, catFilter == c) { catFilter = c; shown = 8 } }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("All accounts", accFilter == 0L) { accFilter = 0L }
                    d.accounts.forEach { ac -> Chip(ac.name, accFilter == ac.id) { accFilter = ac.id; shown = 8 } }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Newest", "Oldest", "Highest", "Lowest").forEachIndexed { i, l -> Chip(l, sort == i) { sort = i } }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(list.size.toString() + (if (list.size == 1) " entry" else " entries"), color = pal.muted, fontSize = 12.sp)
            if (list.isEmpty()) Text("Nothing matches.", color = pal.muted, modifier = Modifier.padding(vertical = 10.dp))
            list.take(shown).forEach { t -> CompactTxRow(d, t) { nav.openTx(t.type, t) } }
            if (list.size > shown) {
                Spacer(Modifier.height(6.dp))
                Text("Show more", color = Purple, fontWeight = FontWeight.SemiBold, modifier = Modifier.noRipple { shown += 8 })
            }
        }
        Spacer(Modifier.height(26.dp))

        // ---------------- reports ----------------
        SectionHead(R.drawable.lucide_square_pen, "Reports", "Share or save your numbers")
        ACard {
            Text("Uses the date range at the top.", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                reportNames.forEachIndexed { i, n -> Chip(n, reportKind == i) { reportKind = i } }
            }
            Spacer(Modifier.height(14.dp))
            GButton("Share summary", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
                try {
                    val lines = reportLines(d, r, reportKind)
                    shareText(ctx, reportNames[reportKind] + " report", lines.joinToString("\n"))
                } catch (e: Exception) {
                    toastErr("Could not create the report")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GButton("CSV", Modifier.weight(1f), filled = false) {
                    try {
                        val f = exportFile(ctx, "DrWallet_" + reportNames[reportKind] + ".csv")
                        f.writeText(reportCsv(d, r, reportKind))
                        shareFile(ctx, f, "text/csv", "Dr. Wallet report")
                    } catch (e: Exception) {
                        toastErr("Could not create the file")
                    }
                }
                GButton("PDF", Modifier.weight(1f), filled = false) {
                    try {
                        val f = exportFile(ctx, "DrWallet_" + reportNames[reportKind] + ".pdf")
                        writePdf(f, "Dr. Wallet - " + reportNames[reportKind], reportLines(d, r, reportKind))
                        shareFile(ctx, f, "application/pdf", "Dr. Wallet report")
                    } catch (e: Exception) {
                        toastErr("Could not create the file")
                    }
                }
            }
        }
    }
}

/** A money amount for use inside sentences. */
private fun fmtPlain(d: AppData, v: Double): String = formatMoney(v, currencyOf(d.prefs.currency))

// =====================================================
// Report building and sharing
// =====================================================
private val reportNames = listOf("Summary", "Income", "Expense", "Transfer", "Category-wise", "Account-wise")

private fun reportLines(d: AppData, r: DRange, kind: Int): List<String> {
    val cur = currencyOf(d.prefs.currency)
    fun m(v: Double): String = formatMoney(v, cur)
    val df = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    val txs = d.txs.filter { it.date >= r.from && it.date < r.to }.sortedBy { it.date }
    fun acc(id: Long): String = d.accounts.firstOrNull { it.id == id }?.name ?: "-"
    val out = ArrayList<String>()
    out.add(reportNames[kind] + " report")
    out.add("Period: " + df.format(Date(r.from)) + " to " + df.format(Date(r.to - 1)))
    out.add("")
    val inc = totalOf(txs, "income")
    val exp = totalOf(txs, "expense")
    val trf = totalOf(txs, "transfer")
    when (kind) {
        0 -> {
            out.add("Income: " + m(inc))
            out.add("Expenses: " + m(exp))
            out.add("Transfers: " + m(trf) + " (not counted as income or expense)")
            out.add("Net cash flow: " + m(inc - exp))
            out.add("")
            out.add("Spending by category")
            byCategory(txs, "expense").forEach { out.add("  " + it.first + ": " + m(it.second)) }
            out.add("")
            out.add("Income by source")
            byCategory(txs, "income").forEach { out.add("  " + it.first + ": " + m(it.second)) }
        }
        1, 2, 3 -> {
            val type = listOf("", "income", "expense", "transfer")[kind]
            val list = txs.filter { it.type == type }
            out.add("Total: " + m(list.sumOf { it.amount }) + "  (" + list.size + " transactions)")
            out.add("")
            list.forEach { t ->
                val title = if (t.note.isBlank()) t.category else t.note
                val where = if (t.type == "transfer") acc(t.accountId) + " to " + acc(t.toAccountId) else acc(t.accountId)
                out.add(df.format(Date(t.date)) + " | " + t.category + " | " + title + " | " + where + " | " + m(t.amount))
            }
        }
        4 -> {
            out.add("Expenses by category")
            byCategory(txs, "expense").forEach { out.add("  " + it.first + ": " + m(it.second)) }
            out.add("")
            out.add("Income by category")
            byCategory(txs, "income").forEach { out.add("  " + it.first + ": " + m(it.second)) }
        }
        else -> {
            d.accounts.forEach { a ->
                val ai = txs.filter { it.accountId == a.id && it.type == "income" }.sumOf { it.amount }
                val ae = txs.filter { it.accountId == a.id && it.type == "expense" }.sumOf { it.amount }
                val to = txs.filter { it.accountId == a.id && it.type == "transfer" }.sumOf { it.amount }
                val ti = txs.filter { it.toAccountId == a.id && it.type == "transfer" }.sumOf { it.amount }
                out.add(a.name)
                out.add("  Income " + m(ai) + " | Expense " + m(ae) + " | Transfers out " + m(to) + " | Transfers in " + m(ti))
            }
        }
    }
    return out
}

private fun csvQ(s: String): String = "\"" + s.replace("\"", "\"\"") + "\""

private fun reportCsv(d: AppData, r: DRange, kind: Int): String {
    val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val txs = d.txs.filter { it.date >= r.from && it.date < r.to }.sortedBy { it.date }
    fun acc(id: Long): String = d.accounts.firstOrNull { it.id == id }?.name ?: ""
    val sb = StringBuilder()
    when (kind) {
        4 -> {
            sb.append("Type,Category,Total,Count\n")
            listOf("expense", "income").forEach { type ->
                txs.filter { it.type == type }.groupBy { it.category }.forEach { e ->
                    sb.append(type + "," + csvQ(e.key) + "," + "%.2f".format(Locale.US, e.value.sumOf { it.amount }) + "," + e.value.size + "\n")
                }
            }
        }
        5 -> {
            sb.append("Account,Income,Expense,Transfers out,Transfers in\n")
            d.accounts.forEach { a ->
                val ai = txs.filter { it.accountId == a.id && it.type == "income" }.sumOf { it.amount }
                val ae = txs.filter { it.accountId == a.id && it.type == "expense" }.sumOf { it.amount }
                val to = txs.filter { it.accountId == a.id && it.type == "transfer" }.sumOf { it.amount }
                val ti = txs.filter { it.toAccountId == a.id && it.type == "transfer" }.sumOf { it.amount }
                sb.append(csvQ(a.name) + "," + "%.2f".format(Locale.US, ai) + "," + "%.2f".format(Locale.US, ae) + "," + "%.2f".format(Locale.US, to) + "," + "%.2f".format(Locale.US, ti) + "\n")
            }
        }
        else -> {
            val type = listOf("", "income", "expense", "transfer")[kind]
            sb.append("Date,Type,Category,Note,Account,To account,Amount\n")
            txs.filter { kind == 0 || it.type == type }.forEach { t ->
                sb.append(
                    df.format(Date(t.date)) + "," + t.type + "," + csvQ(t.category) + "," + csvQ(t.note) + "," +
                        csvQ(acc(t.accountId)) + "," + csvQ(if (t.type == "transfer") acc(t.toAccountId) else "") + "," +
                        "%.2f".format(Locale.US, t.amount) + "\n"
                )
            }
        }
    }
    return sb.toString()
}

private fun exportFile(ctx: Context, name: String): File {
    val dir = File(ctx.cacheDir, "updates")
    dir.mkdirs()
    return File(dir, name)
}

private fun shareText(ctx: Context, title: String, text: String) {
    val i = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, title)
        .putExtra(Intent.EXTRA_TEXT, text)
    ctx.startActivity(Intent.createChooser(i, title))
}

private fun shareFile(ctx: Context, file: File, mime: String, title: String) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
    val i = Intent(Intent.ACTION_SEND)
        .setType(mime)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(i, title))
}

private fun writePdf(file: File, title: String, lines: List<String>) {
    val doc = PdfDocument()
    val paint = Paint()
    paint.textSize = 11f
    paint.isAntiAlias = true
    val head = Paint()
    head.textSize = 16f
    head.isAntiAlias = true
    head.typeface = Typeface.DEFAULT_BOLD
    val pageW = 595
    val pageH = 842
    val margin = 40f
    var pageNo = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
    var canvas = page.canvas
    var y = margin + 10f
    canvas.drawText(title, margin, y, head)
    y += 28f
    for (line in lines) {
        if (y > pageH - margin) {
            doc.finishPage(page)
            pageNo += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
            canvas = page.canvas
            y = margin
        }
        canvas.drawText(line.take(100), margin, y, paint)
        y += 16f
    }
    doc.finishPage(page)
    file.outputStream().use { doc.writeTo(it) }
    doc.close()
}
