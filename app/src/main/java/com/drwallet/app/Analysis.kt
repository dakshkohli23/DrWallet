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

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = pal.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            color = if (valueColor == Color.Unspecified) pal.text else valueColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.4f, fill = false)
        )
    }
}

@Composable
private fun CompareRow(title: String, now: Double, before: Double, upIsBad: Boolean) {
    val pal = LocalPal.current
    val change: Double? = if (before > 0.005) (now - before) / before * 100.0 else null
    val good = if (change == null) true else if (upIsBad) change <= 0 else change >= 0
    val col = if (change == null || Math.abs(change) < 0.5) pal.muted else if (good) Green else Red
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("before " + fmt(before), color = pal.muted, fontSize = 11.sp, maxLines = 1)
        }
        Text(fmt(now), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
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
    var shown by remember { mutableStateOf(20) }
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
    val expCats = byCategory(cur, "expense")
    val incCats = byCategory(cur, "income")

    Page("Analysis", onBack = onBack) {
        // ---- date filters ----
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rangeLabels.forEach { l -> Chip(l, l == label) { label = l; shown = 20 } }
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
        Spacer(Modifier.height(14.dp))

        // ---- overview ----
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Income", fmt(inc), Modifier.weight(1f), Green)
            StatTile("Expense", fmt(exp), Modifier.weight(1f), Red)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Transfers", fmt(trf), Modifier.weight(1f), Purple)
            StatTile("Net cash flow", (if (net > 0) "+" else "") + fmt(net), Modifier.weight(1f), if (net >= 0) Green else Red)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Savings rate", if (inc > 0) "%.0f".format((net / inc) * 100.0) + "%" else "-", Modifier.weight(1f))
            StatTile("Transactions", cur.size.toString(), Modifier.weight(1f))
        }
        Text(
            "Transfers move money between your accounts and are never counted as income or expense.",
            color = pal.muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(16.dp))

        // ---- highlights ----
        ACard {
            SectionTitle("Highlights")
            Spacer(Modifier.height(4.dp))
            val bigExp = cur.filter { it.type == "expense" }.maxByOrNull { it.amount }
            val bigInc = cur.filter { it.type == "income" }.maxByOrNull { it.amount }
            InfoRow("Average daily spending", fmt(exp / days))
            InfoRow("Average monthly spending", fmt(exp / months))
            InfoRow("Average daily income", fmt(inc / days))
            InfoRow("Highest single expense", if (bigExp != null) fmt(bigExp.amount) + " (" + (if (bigExp.note.isBlank()) bigExp.category else bigExp.note) + ")" else "-")
            InfoRow("Highest single income", if (bigInc != null) fmt(bigInc.amount) + " (" + (if (bigInc.note.isBlank()) bigInc.category else bigInc.note) + ")" else "-")
            InfoRow("Highest spending category", expCats.firstOrNull()?.let { it.first + " " + fmt(it.second) } ?: "-")
            InfoRow("Lowest spending category", if (expCats.size > 1) expCats.last().let { it.first + " " + fmt(it.second) } else "-")
            InfoRow("Top income source", incCats.firstOrNull()?.let { it.first + " " + fmt(it.second) } ?: "-")
        }
        Spacer(Modifier.height(16.dp))

        // ---- comparisons ----
        ACard {
            SectionTitle("Comparisons")
            Spacer(Modifier.height(2.dp))
            Text("This range against the period just before it", color = pal.muted, fontSize = 12.sp)
            CompareRow("Income", inc, totalOf(pre, "income"), false)
            CompareRow("Expense", exp, totalOf(pre, "expense"), true)
            CompareRow("Net cash flow", net, totalOf(pre, "income") - totalOf(pre, "expense"), false)
            val m0 = monthBounds(0)
            val m1 = monthBounds(-1)
            val w0 = weekStartMon(dayStart(now))
            val t0 = dayStart(now)
            Spacer(Modifier.height(10.dp))
            Text("This month vs last month", color = pal.muted, fontSize = 12.sp)
            CompareRow("Expense", sumTx(d.txs, "expense", m0.first, m0.second), sumTx(d.txs, "expense", m1.first, m1.second), true)
            CompareRow("Income", sumTx(d.txs, "income", m0.first, m0.second), sumTx(d.txs, "income", m1.first, m1.second), false)
            Spacer(Modifier.height(10.dp))
            Text("This week vs last week", color = pal.muted, fontSize = 12.sp)
            CompareRow("Expense", sumTx(d.txs, "expense", w0, w0 + 7 * DAY_MS), sumTx(d.txs, "expense", w0 - 7 * DAY_MS, w0), true)
            CompareRow("Income", sumTx(d.txs, "income", w0, w0 + 7 * DAY_MS), sumTx(d.txs, "income", w0 - 7 * DAY_MS, w0), false)
            Spacer(Modifier.height(10.dp))
            Text("Today against your daily average (last 30 days)", color = pal.muted, fontSize = 12.sp)
            CompareRow("Spending today", sumTx(d.txs, "expense", t0, t0 + DAY_MS), sumTx(d.txs, "expense", t0 - 30 * DAY_MS, t0) / 30.0, true)
            val monthCats = byCategory(d.txs.filter { it.date >= m0.first && it.date < m0.second }, "expense").take(6)
            if (monthCats.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Category by category, this month vs last month", color = pal.muted, fontSize = 12.sp)
                monthCats.forEach { p ->
                    val before = sumTx(d.txs.filter { it.category == p.first }, "expense", m1.first, m1.second)
                    CompareRow(p.first, p.second, before, true)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- cash flow ----
        ACard {
            SectionTitle("Cash flow")
            Spacer(Modifier.height(4.dp))
            val t0 = dayStart(now)
            val w0 = weekStartMon(t0)
            val m0 = monthBounds(0)
            fun netOf(a: Long, b: Long): Double = sumTx(d.txs, "income", a, b) - sumTx(d.txs, "expense", a, b)
            InfoRow("Money in", fmt(inc), Green)
            InfoRow("Money out", fmt(exp), Red)
            InfoRow("Today", fmt(netOf(t0, t0 + DAY_MS)))
            InfoRow("This week", fmt(netOf(w0, w0 + 7 * DAY_MS)))
            InfoRow("This month", fmt(netOf(m0.first, m0.second)))
            InfoRow("Average per day", fmt(net / days))
            InfoRow("Status", if (net >= 0) "Positive" else "Negative", if (net >= 0) Green else Red)
        }
        Spacer(Modifier.height(16.dp))

        // ---- transfers ----
        val trfList = cur.filter { it.type == "transfer" }
        ACard {
            SectionTitle("Transfers")
            Spacer(Modifier.height(4.dp))
            if (trfList.isEmpty()) {
                Text("No transfers in this range.", color = pal.muted)
            } else {
                InfoRow("Total transferred", fmt(trf), Purple)
                InfoRow("Number of transfers", trfList.size.toString())
                InfoRow("Average transfer", fmt(trf / trfList.size))
                Spacer(Modifier.height(8.dp))
                Text("By type", color = pal.muted, fontSize = 12.sp)
                trfList.groupBy { accGroup(acc(it.accountId)) + " to " + accGroup(acc(it.toAccountId)) }
                    .map { Triple(it.key, it.value.size, it.value.sumOf { t -> t.amount }) }
                    .sortedByDescending { it.third }
                    .forEach { InfoRow(it.first + " (" + it.second + ")", fmt(it.third)) }
                Spacer(Modifier.height(8.dp))
                Text("Most used accounts", color = pal.muted, fontSize = 12.sp)
                val used = HashMap<Long, Int>()
                trfList.forEach { t ->
                    used[t.accountId] = (used[t.accountId] ?: 0) + 1
                    used[t.toAccountId] = (used[t.toAccountId] ?: 0) + 1
                }
                used.entries.sortedByDescending { it.value }.take(3).forEach { InfoRow(accName(it.key), it.value.toString() + " transfers") }
                Spacer(Modifier.height(8.dp))
                Text("Account to account", color = pal.muted, fontSize = 12.sp)
                trfList.groupBy { Pair(it.accountId, it.toAccountId) }
                    .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
                    .sortedByDescending { it.second }
                    .take(4)
                    .forEach { InfoRow(accName(it.first.first) + " to " + accName(it.first.second), fmt(it.second)) }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- smart insights, only from real numbers ----
        val notes = ArrayList<String>()
        if (expCats.isNotEmpty() && exp > 0) {
            val top = expCats.first()
            notes.add(top.first + " is your biggest spending: " + "%.0f".format(top.second / exp * 100.0) + "% of your expenses in this range.")
            val monthly = top.second / months
            notes.add("If you spent 10% less on " + top.first + ", you would keep about " + fmtPlain(d, monthly * 0.1) + " a month.")
        }
        val preExp = totalOf(pre, "expense")
        if (preExp > 0 && exp > 0) {
            val ch = (exp - preExp) / preExp * 100.0
            if (ch >= 15) notes.add("Spending is up " + "%.0f".format(ch) + "% compared with the period before.")
            if (ch <= -15) notes.add("Spending is down " + "%.0f".format(-ch) + "% compared with the period before. Nice.")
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
                    notes.add("Unusual spending: " + (if (t.note.isBlank()) t.category else t.note) + " " + fmtPlain(d, t.amount) + " on " + dShort.format(Date(t.date)) + " (a typical expense is about " + fmtPlain(d, mean) + ").")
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
            notes.add(e.key.replaceFirstChar { it.uppercase() } + " looks like a recurring expense of about " + fmtPlain(d, avg) + ".")
        }
        val mb = monthBounds(0)
        d.categories.filter { it.type == "expense" && it.budget > 0 }.forEach { c ->
            val spent = sumTx(d.txs.filter { it.category == c.name }, "expense", mb.first, mb.second)
            if (spent > c.budget) notes.add(c.name + " is over budget this month: " + fmtPlain(d, spent) + " of " + fmtPlain(d, c.budget) + ".")
            else if (spent >= c.budget * 0.8) notes.add(c.name + " has used " + "%.0f".format(spent / c.budget * 100.0) + "% of its budget this month.")
        }
        ACard {
            SectionTitle("Smart insights")
            Spacer(Modifier.height(6.dp))
            if (notes.isEmpty()) Text("Add more transactions to see insights from your own spending.", color = pal.muted, fontSize = 13.sp)
            notes.forEach { n ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .size(8.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(Purple)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(n, color = pal.text, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- history: search, filters, sort ----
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
        ACard {
            SectionTitle("History")
            Spacer(Modifier.height(8.dp))
            Segmented(listOf("All", "Expense", "Income", "Transfer"), typeSel) { typeSel = it; catFilter = ""; shown = 20 }
            Spacer(Modifier.height(10.dp))
            GField(query, { query = it; shown = 20 }, "Search transactions", fontSize = 14)
            Spacer(Modifier.height(10.dp))
            val cats = typed.map { it.category }.distinct().sorted().take(14)
            if (cats.isNotEmpty()) {
                Text("Category", color = pal.muted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("All", catFilter.isEmpty()) { catFilter = "" }
                    cats.forEach { c -> Chip(c, catFilter == c) { catFilter = c; shown = 20 } }
                }
                Spacer(Modifier.height(10.dp))
            }
            Text("Account", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("All", accFilter == 0L) { accFilter = 0L }
                d.accounts.forEach { a -> Chip(a.name, accFilter == a.id) { accFilter = a.id; shown = 20 } }
            }
            Spacer(Modifier.height(10.dp))
            Text("Sort by", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Newest", "Oldest", "Highest", "Lowest").forEachIndexed { i, l -> Chip(l, sort == i) { sort = i } }
            }
            Spacer(Modifier.height(8.dp))
            Text(list.size.toString() + " transactions", color = pal.muted, fontSize = 12.sp)
            if (list.isEmpty()) Text("Nothing matches these filters.", color = pal.muted, modifier = Modifier.padding(vertical = 10.dp))
            list.take(shown).forEach { t -> TxRow(d, t, colorAmounts = true) { nav.openTx(t.type, t) } }
            if (list.size > shown) {
                Spacer(Modifier.height(8.dp))
                Text("Show more", color = Purple, fontWeight = FontWeight.SemiBold, modifier = Modifier.noRipple { shown += 20 })
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- reports and export ----
        ACard {
            SectionTitle("Reports and export")
            Spacer(Modifier.height(4.dp))
            Text("Uses the date range above.", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                reportNames.forEachIndexed { i, n -> Chip(n, reportKind == i) { reportKind = i } }
            }
            Spacer(Modifier.height(12.dp))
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
                GButton("Export CSV", Modifier.weight(1f), filled = false) {
                    try {
                        val f = exportFile(ctx, "DrWallet_" + reportNames[reportKind] + ".csv")
                        f.writeText(reportCsv(d, r, reportKind))
                        shareFile(ctx, f, "text/csv", "Dr. Wallet report")
                    } catch (e: Exception) {
                        toastErr("Could not create the file")
                    }
                }
                GButton("Export PDF", Modifier.weight(1f), filled = false) {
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
