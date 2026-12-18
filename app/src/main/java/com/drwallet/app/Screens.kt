package com.drwallet.app

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val DOTS = "••••••"

// =====================================================
// Shared rows / cards
// =====================================================
@Composable
fun TxRow(d: AppData, t: Tx, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val isTransfer = t.type == "transfer"
    val title = if (t.note.isBlank()) t.category else t.note
    val when0 = SimpleDateFormat("d MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(t.date))
    val fromName = d.accounts.firstOrNull { it.id == t.accountId }?.name ?: "?"
    val toName = d.accounts.firstOrNull { it.id == t.toAccountId }?.name ?: "?"
    val sub = if (isTransfer) fromName + " to " + toName + " · " + when0 else when0
    val iconTint = if (t.type == "income") Green else if (isTransfer) Purple else pal.text
    Row(
        modifier
            .fillMaxWidth()
            .tap(onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(pal.chip),
            contentAlignment = Alignment.Center
        ) {
            LIcon(txIcon(d, t), iconTint, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    color = pal.text,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (t.attachment.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    LIcon(R.drawable.lucide_paperclip, pal.muted, 14.dp)
                }
            }
            Text(sub, color = pal.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        if (t.type == "income") {
            Text("+" + fmt(t.amount), color = Green, fontWeight = FontWeight.Bold)
        } else if (isTransfer) {
            Text(fmt(t.amount), color = Purple, fontWeight = FontWeight.Bold)
        } else {
            Text("-" + fmt(t.amount), color = pal.text, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AccountCard(a: Account, balance: Double, hide: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Color(a.color)
    val fg = if (c.luminance() > 0.55f) Color(0xFF111111) else Color.White
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .tap(onClick)
            .clip(shape)
            .background(Brush.linearGradient(listOf(c, lerp(c, Color.Black, 0.55f))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f))), shape)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BankBadge(a.name, a.bank, a.color, 36.dp, flat = fg)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, color = fg, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val m = mask(a)
                if (m.isNotEmpty()) Text(m, color = fg.copy(alpha = 0.75f), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Balance", color = fg.copy(alpha = 0.75f), fontSize = 12.sp)
        Text(
            if (hide) DOTS else fmt(balance),
            color = fg,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun QuickAction(icon: Int, label: String, onClick: () -> Unit) {
    val pal = LocalPal.current
    Column(Modifier.tap(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(pal.chip),
            contentAlignment = Alignment.Center
        ) {
            LIcon(icon, pal.text, 24.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = pal.text, fontSize = 12.sp)
    }
}

@Composable
fun LegendDot(color: Color, label: String, value: String) {
    val pal = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text(label, color = pal.muted, fontSize = 11.sp)
            Text(value, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
fun StatTile(title: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color.Unspecified) {
    val pal = LocalPal.current
    Column(
        modifier
            .glass(20.dp)
            .padding(14.dp)
    ) {
        Text(title, color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            color = if (valueColor == Color.Unspecified) pal.text else valueColor,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =====================================================
// 1. HOME
// =====================================================
@Composable
fun HomeScreen(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    val cur = LocalCur.current
    val ctx = LocalContext.current
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = if (hour in 5..11) "Good morning" else if (hour in 12..16) "Good afternoon" else if (hour in 17..20) "Good evening" else "Good night"
    val b = monthBounds(0)
    val monthTx = d.txs.filter { it.date >= b.first && it.date < b.second }
    val income = monthTx.filter { it.type == "income" }.sumOf { it.amount }
    val spent = monthTx.filter { it.type == "expense" }.sumOf { it.amount }
    val total = d.accounts.sumOf { balanceOf(d, it) }
    val hide = d.prefs.hideBalance
    var period by remember { mutableStateOf(1) }
    var selRaw by remember { mutableStateOf(-1) }
    val aTotal = moneyAnim(total)
    val aIncome = moneyAnim(income)
    val aSpent = moneyAnim(spent)
    val recent = d.txs.sortedByDescending { it.date }.take(5)
    val series = remember(d.txs, period) { buildSeries(d.txs, period) }
    val n = series.labels.size
    val sel = if (selRaw in 0 until n) selRaw else n - 1
    val byCat = monthTx.filter { it.type == "expense" }
        .groupBy { it.category }
        .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.second }

    var tabSel by remember { mutableStateOf(1) }
    var selCard by remember { mutableStateOf(0) }
    var showNotes by remember { mutableStateOf(false) }
    val alerts = remember(d) { buildAlerts(d, cur) }
    val cardIdx = selCard.coerceIn(0, d.accounts.size - 1)
    val listTx = d.txs.filter { it.type == (if (tabSel == 0) "income" else "expense") }.sortedByDescending { it.date }.take(5)
    val scanPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val saved = saveAttachment(ctx, uri)
            if (saved != null) {
                nav.scanReceipt(saved)
            } else {
                Toast.makeText(ctx, "Could not read that image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 130.dp)
    ) {
        // ----- header: profile + greeting on the left, scan + bell on the right -----
        Reveal(0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .tap { nav.openProfile() }
                        .glass(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LIcon(iconFor(d.prefs.avatar), Purple, 26.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(greeting, color = pal.muted, fontSize = 13.sp)
                    Text(d.prefs.name, color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Row(
                    Modifier
                        .glass(26.dp)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .tap { scanPicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(R.drawable.lucide_scan_line, pal.text, 22.dp)
                    }
                    Box(
                        Modifier
                            .size(42.dp)
                            .tap { showNotes = true },
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(R.drawable.lucide_bell, pal.text, 22.dp)
                        if (alerts.isNotEmpty()) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 9.dp, end = 9.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Red)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))

        // ----- balance with currency -----
        Reveal(1) {
            BalanceHeader(total, hide, cur, { nav.commit(d.copy(prefs = d.prefs.copy(hideBalance = !hide))) }, { nav.openCurrency() })
        }
        Spacer(Modifier.height(16.dp))

        // ----- income / expense tabs -----
        Reveal(2) {
            IncomeExpenseTabs(tabSel, if (hide) DOTS else aIncome, if (hide) DOTS else aSpent) { tabSel = it }
        }
        Spacer(Modifier.height(18.dp))

        // ----- stacked cards -----
        Reveal(3) {
            CardStack(d, cardIdx, hide, { selCard = (cardIdx + 1) % d.accounts.size }, { nav.openBank(null) })
        }
        Spacer(Modifier.height(18.dp))

        // ----- quick actions -----
        Reveal(4) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .glass(28.dp)
                    .padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickAction(R.drawable.lucide_arrow_up_right, "Expense") { nav.openTx("expense", null) }
                QuickAction(R.drawable.lucide_arrow_down_left, "Income") { nav.openTx("income", null) }
                QuickAction(R.drawable.lucide_target, "Goals") { nav.openGoals() }
                QuickAction(R.drawable.lucide_users, "Split") { nav.openSplits() }
            }
        }
        Spacer(Modifier.height(18.dp))

        // ----- transactions for the selected tab -----
        Reveal(5) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .glass(28.dp)
                    .padding(18.dp)
            ) {
                SectionTitle(if (tabSel == 0) "Recent income" else "Manage Expenses", "View All") { nav.openHistory() }
                Spacer(Modifier.height(6.dp))
                if (listTx.isEmpty()) {
                    Text(
                        if (tabSel == 0) "No income yet. Tap + to add some." else "No expenses yet. Tap + to add your first one.",
                        color = pal.muted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                listTx.forEach { t -> TxRow(d, t) { nav.openTx(t.type, t) } }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ----- overview chart -----
        Reveal(4) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .glass(28.dp)
                    .padding(18.dp)
            ) {
                SectionTitle("Overview")
                Spacer(Modifier.height(10.dp))
                Segmented(listOf("Week", "Month", "Year"), period) {
                    period = it
                    selRaw = -1
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LegendDot(Green, "Income", fmt(series.income[sel]))
                    LegendDot(Red, "Expense", fmt(series.expense[sel]))
                    Spacer(Modifier.weight(1f))
                    Text(series.labels[sel], color = pal.muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                LineChart(
                    s = series,
                    sel = sel,
                    animKey = period,
                    onSelect = { selRaw = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )
                Spacer(Modifier.height(6.dp))
                val ticks = if (n <= 7) (0 until n).toList() else listOf(0, n / 4, n / 2, (3 * n) / 4, n - 1)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (i in ticks) Text(series.labels[i], color = pal.muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ----- spending breakdown -----
        Reveal(5) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .glass(28.dp)
                    .padding(18.dp)
            ) {
                SectionTitle("Spending breakdown", "Insights") { nav.gotoTab(2) }
                Spacer(Modifier.height(12.dp))
                if (byCat.isEmpty()) {
                    Text("No expenses this month yet.", color = pal.muted)
                } else {
                    val spentTotal = byCat.sumOf { it.second }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Donut(
                            items = byCat,
                            centerTop = fmt(spentTotal),
                            centerBottom = "Spent",
                            modifier = Modifier.size(150.dp)
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            byCat.take(5).forEachIndexed { i, p ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(chartColors[i % chartColors.size])
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(p.first, color = pal.text, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(
                                        (p.second / spentTotal * 100).roundToInt().toString() + "%",
                                        color = pal.muted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ----- goals -----
        Reveal(6) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .glass(28.dp)
                    .padding(18.dp)
            ) {
                SectionTitle("Goals", if (d.goals.isEmpty()) null else "View all") { nav.openGoals() }
                Spacer(Modifier.height(10.dp))
                if (d.goals.isEmpty()) {
                    Text("Save for something that matters.", color = pal.muted)
                    Spacer(Modifier.height(12.dp))
                    GButton("Create a goal", Modifier.fillMaxWidth(), R.drawable.lucide_target, filled = false) { nav.openGoal(null) }
                } else {
                    d.goals.take(2).forEach { g ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .tap { nav.openGoals() }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(g.color).copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LIcon(iconFor(g.icon), Color(g.color), 22.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row {
                                    Text(g.name, color = pal.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(
                                        (if (g.target > 0) (g.saved / g.target * 100).roundToInt() else 0).toString() + "%",
                                        color = pal.muted,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                ProgressBar((if (g.target > 0) g.saved / g.target else 0.0).toFloat(), Color(g.color), height = 8.dp)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ----- splits -----
        Reveal(7) {
            val owed = d.friends.map { balanceWith(d, it.id) }.filter { it > 0 }.sum()
            val owe = d.friends.map { -balanceWith(d, it.id) }.filter { it > 0 }.sum()
            Column(
                Modifier
                    .fillMaxWidth()
                    .glass(28.dp)
                    .padding(18.dp)
            ) {
                SectionTitle("Split with friends", "Open") { nav.openSplits() }
                Spacer(Modifier.height(10.dp))
                if (d.friends.isEmpty()) {
                    Text("Share bills and track who owes what.", color = pal.muted)
                    Spacer(Modifier.height(12.dp))
                    GButton("Start splitting", Modifier.fillMaxWidth(), R.drawable.lucide_users, filled = false) { nav.openSplits() }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("You are owed", fmt(owed), Modifier.weight(1f), Green)
                        StatTile("You owe", fmt(owe), Modifier.weight(1f), Red)
                    }
                }
            }
        }
    }

    if (showNotes) NotificationsDialog(alerts) { showNotes = false }
}

// =====================================================
// 2. WALLETS (cards + categories)
// =====================================================
@Composable
fun WalletsScreen(d: AppData, nav: Nav) {
    Page("Wallets") { WalletsBody(d, nav) }
}

@Composable
fun WalletsBody(d: AppData, nav: Nav) {
    var seg by remember { mutableStateOf(0) }
    Column {
        Segmented(listOf("Cards", "Categories"), seg) { seg = it }
        Spacer(Modifier.height(16.dp))
        AnimatedContent(
            targetState = seg,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) }
        ) { s ->
            if (s == 0) CardsPane(d, nav) else CategoriesPane(d, nav)
        }
    }
}

// =====================================================
// PLANNING tab: budgets, goals, split, wallets
// =====================================================
@Composable
fun PlanningScreen(d: AppData, nav: Nav, seg: Int, onSeg: (Int) -> Unit) {
    Page("Planning") {
        Segmented(listOf("Budgets", "Goals", "Split", "Wallets"), seg) { onSeg(it) }
        Spacer(Modifier.height(16.dp))
        AnimatedContent(
            targetState = seg,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) }
        ) { s ->
            when (s) {
                0 -> BudgetsPane(d, 0, nav)
                1 -> GoalsBody(d, nav)
                2 -> SplitsBody(d, nav)
                else -> WalletsBody(d, nav)
            }
        }
    }
}

@Composable
fun CardsPane(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    val now = System.currentTimeMillis()
    val b = monthBounds(0)
    val balances = d.accounts.map { Pair(it, balanceOf(d, it)) }
    val positives = balances.filter { it.second > 0 }
    val tot = positives.sumOf { it.second }
    val hide = d.prefs.hideBalance

    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Where your money sits")
            Spacer(Modifier.height(4.dp))
            Text(
                if (hide) DOTS else fmt(balances.sumOf { it.second }) + " across " + d.accounts.size + " account" + (if (d.accounts.size == 1) "" else "s"),
                color = pal.muted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            if (tot > 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    positives.forEach { p ->
                        Box(
                            Modifier
                                .weight((p.second / tot).toFloat().coerceAtLeast(0.01f))
                                .fillMaxHeight()
                                .background(Color(p.first.color))
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                positives.forEach { p ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(p.first.color))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(p.first.name, color = pal.text, modifier = Modifier.weight(1f), fontSize = 13.sp)
                        Text((p.second / tot * 100).roundToInt().toString() + "%", color = pal.muted, fontSize = 12.sp)
                    }
                }
            } else {
                Text("Add income to see how your money is spread.", color = pal.muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        d.accounts.forEach { a ->
            val inM = sumAcc(d, a, "income", b.first, b.second)
            val outM = sumAcc(d, a, "expense", b.first, b.second)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .tap { nav.openBank(a) }
                    .glass(26.dp)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BankBadge(a.name, a.bank, a.color, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        val m = mask(a)
                        Text(if (m.isEmpty()) "No card number" else m, color = pal.muted, fontSize = 12.sp)
                    }
                    Text(
                        if (hide) DOTS else fmt(balanceOf(d, a)),
                        color = pal.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("In this month", if (hide) DOTS else fmt(inM), Modifier.weight(1f), Green)
                    StatTile("Out this month", if (hide) DOTS else fmt(outM), Modifier.weight(1f), Red)
                }
            }
        }
        GButton("Add card or bank", Modifier.fillMaxWidth(), R.drawable.lucide_plus) { nav.openBank(null) }
    }
}

private fun sumAcc(d: AppData, a: Account, type: String, from: Long, to: Long): Double =
    d.txs.filter { it.accountId == a.id && it.type == type && it.date >= from && it.date < to }.sumOf { it.amount }

@Composable
fun CategoriesPane(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    var icon by remember { mutableStateOf(categoryIconKeys[0]) }
    var name by remember { mutableStateOf("") }
    val b = monthBounds(0)

    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("New category")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categoryIconKeys.forEach { k ->
                    val on = k == icon
                    Box(
                        Modifier
                            .size(46.dp)
                            .tap { icon = k }
                            .clip(CircleShape)
                            .background(if (on) Purple else pal.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(iconFor(k), if (on) Color.White else pal.text, 22.dp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GField(name, { name = it }, "Category name")
            Spacer(Modifier.height(12.dp))
            GButton("Add category", Modifier.fillMaxWidth(), R.drawable.lucide_plus) {
                val n = name.trim()
                if (n.isNotEmpty() && d.categories.none { it.name.equals(n, ignoreCase = true) }) {
                    nav.commit(d.copy(categories = d.categories + Category(n, icon, 0.0)))
                    name = ""
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        d.categories.forEach { c ->
            val spent = d.txs.filter { it.type == "expense" && it.category == c.name && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .glass(22.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(pal.chip),
                    contentAlignment = Alignment.Center
                ) {
                    LIcon(iconFor(c.icon), Purple, 22.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.name, color = pal.text, fontWeight = FontWeight.SemiBold)
                    Text("Spent this month: " + fmt(spent), color = pal.muted, fontSize = 11.sp)
                }
                Box(
                    Modifier
                        .tap {
                            if (d.categories.size > 1) nav.commit(d.copy(categories = d.categories.filter { it.name != c.name }))
                        }
                        .padding(8.dp)
                ) {
                    LIcon(R.drawable.lucide_x, pal.muted, 18.dp)
                }
            }
        }
    }
}

// =====================================================
// 3. INSIGHTS (dashboard)
// =====================================================
@Composable
fun InsightsScreen(d: AppData, nav: Nav) {
    var seg by remember { mutableStateOf(0) }
    var off by remember { mutableStateOf(0) }
    val pal = LocalPal.current
    val bounds = monthBounds(off)
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(bounds.first))

    Page("Insights") {
        Segmented(listOf("Spending", "Cash flow"), seg) { seg = it }
        Spacer(Modifier.height(14.dp))
        if (seg != 1) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconCircle(R.drawable.lucide_chevron_left, 40.dp) { off -= 1 }
                Text(
                    monthName,
                    color = pal.text,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconCircle(R.drawable.lucide_chevron_right, 40.dp) { if (off < 0) off += 1 }
            }
            Spacer(Modifier.height(14.dp))
        }
        AnimatedContent(
            targetState = seg,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) }
        ) { s ->
            when (s) {
                0 -> SpendingPane(d, off)
                1 -> CashflowPane(d)
                else -> BudgetsPane(d, off, nav)
            }
        }
    }
}

@Composable
fun SpendingPane(d: AppData, off: Int) {
    val pal = LocalPal.current
    val cb = monthBounds(off)
    val pb = monthBounds(off - 1)
    val cur = d.txs.filter { it.type == "expense" && it.date >= cb.first && it.date < cb.second }
    val prev = d.txs.filter { it.type == "expense" && it.date >= pb.first && it.date < pb.second }
    val spent = cur.sumOf { it.amount }
    val prevMap = prev.groupBy { it.category }.mapValues { e -> e.value.sumOf { t -> t.amount } }
    val byCat = cur.groupBy { it.category }.map { Pair(it.key, it.value.sumOf { t -> t.amount }) }.sortedByDescending { it.second }
    val maxV = maxOf(byCat.firstOrNull()?.second ?: 0.0, prevMap.values.maxOrNull() ?: 0.0, 1.0)
    val cal = Calendar.getInstance()
    cal.timeInMillis = cb.first
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysElapsed = if (off == 0) Calendar.getInstance().get(Calendar.DAY_OF_MONTH) else daysInMonth
    val avg = spent / daysElapsed.coerceAtLeast(1)
    val top = cur.groupBy { if (it.note.isBlank()) it.category else it.note }
        .map { e -> Triple(e.key, e.value.size, e.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.third }
        .take(5)

    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp, tint = Purple.copy(alpha = 0.22f))
                .padding(20.dp)
        ) {
            Text("Spent", color = pal.muted, fontSize = 13.sp)
            Text(moneyAnim(spent), color = pal.text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("A day on average", fmt(avg), Modifier.weight(1f))
            StatTile("Biggest category", byCat.firstOrNull()?.first ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("By category")
            Spacer(Modifier.height(4.dp))
            Text("Bright bar: this month · faint bar: last month", color = pal.muted, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            if (byCat.isEmpty()) Text("No expenses in this month.", color = pal.muted)
            byCat.forEachIndexed { i, p ->
                val catIcon = d.categories.firstOrNull { it.name == p.first }?.icon ?: "package"
                val pv = prevMap[p.first] ?: 0.0
                val deltaText = if (pv > 0) {
                    val dl = ((p.second - pv) / pv * 100).roundToInt()
                    (if (dl >= 0) "+" else "") + dl + "%"
                } else {
                    "new"
                }
                val up = pv > 0 && p.second > pv
                Column(Modifier.padding(vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            LIcon(iconFor(catIcon), Purple, 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(p.first, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Text(deltaText, color = if (up) Red else Green, fontSize = 12.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(fmt(p.second), color = pal.text, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar((p.second / maxV).toFloat(), chartColors[i % chartColors.size], height = 8.dp)
                    Spacer(Modifier.height(3.dp))
                    ProgressBar((pv / maxV).toFloat(), pal.muted.copy(alpha = 0.5f), height = 4.dp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Where you go most")
            Spacer(Modifier.height(6.dp))
            if (top.isEmpty()) Text("Nothing yet.", color = pal.muted)
            top.forEachIndexed { i, t ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text((i + 1).toString(), color = pal.muted, modifier = Modifier.width(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.first, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(t.second.toString() + " payment" + (if (t.second == 1) "" else "s"), color = pal.muted, fontSize = 11.sp)
                    }
                    Text(fmt(t.third), color = pal.text, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CashflowPane(d: AppData) {
    val pal = LocalPal.current
    val labels = mutableListOf<String>()
    val inc = mutableListOf<Double>()
    val exp = mutableListOf<Double>()
    for (o in -5..0) {
        val b = monthBounds(o)
        labels.add(SimpleDateFormat("MMM", Locale.getDefault()).format(Date(b.first)))
        inc.add(sumTx(d.txs, "income", b.first, b.second))
        exp.add(sumTx(d.txs, "expense", b.first, b.second))
    }
    val netNow = inc.last() - exp.last()
    val rate = if (inc.last() > 0) ((netNow / inc.last()) * 100).roundToInt() else 0

    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Money in (this month)", fmt(inc.last()), Modifier.weight(1f), Green)
            StatTile("Money out (this month)", fmt(exp.last()), Modifier.weight(1f), Red)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Net", fmt(netNow), Modifier.weight(1f), if (netNow >= 0) Green else Red)
            StatTile("Savings rate", "$rate%", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Last 6 months")
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(Green, "Income", "")
                LegendDot(Red, "Expense", "")
            }
            Spacer(Modifier.height(10.dp))
            FlowBars(labels, inc, exp)
        }
    }
}

@Composable
fun BudgetsPane(d: AppData, off: Int, nav: Nav) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    var editing by remember { mutableStateOf<Category?>(null) }
    var text by remember { mutableStateOf("") }

    Column {
        Text("Set a monthly limit for a category and watch the bar fill.", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        d.categories.forEach { c ->
            val spent = d.txs.filter { it.type == "expense" && it.category == c.name && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
            val frac = if (c.budget > 0) (spent / c.budget).toFloat() else 0f
            val barColor = if (frac >= 1f) Red else if (frac >= 0.8f) Amber else Green
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .tap {
                        editing = c
                        text = if (c.budget > 0) numText(c.budget) else ""
                    }
                    .glass(22.dp)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        LIcon(iconFor(c.icon), Purple, 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(c.name, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    if (c.budget > 0) {
                        Text(fmt(spent) + " / " + fmt(c.budget), color = pal.muted, fontSize = 12.sp)
                    } else {
                        Text("Set budget", color = Purple, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
                if (c.budget > 0) {
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(frac, barColor, height = 10.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (spent > c.budget) "Over by " + fmt(spent - c.budget) else fmt(c.budget - spent) + " left",
                        color = if (spent > c.budget) Red else pal.muted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    val ec = editing
    if (ec != null) {
        AppDialog("Budget for " + ec.name, { editing = null }, "Save", {
            val v = text.toDoubleOrNull() ?: 0.0
            nav.commit(d.copy(categories = d.categories.map { if (it.name == ec.name) it.copy(budget = v) else it }))
            editing = null
        }) {
            Column {
                Text("Monthly limit. Leave empty to remove it.", color = pal.muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                GField(text, { v -> if (validAmount(v)) text = v }, "Amount", keyboard = androidx.compose.ui.text.input.KeyboardType.Decimal)
            }
        }
    }
}

// =====================================================
// 4. SETTINGS / PROFILE
// =====================================================
@Composable
fun SettingsScreen(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    val cur = LocalCur.current
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }

    Page("Profile", onBack = nav.back, bottom = 40.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Purple.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    LIcon(iconFor(d.prefs.avatar), Purple, 32.dp)
                }
                Spacer(Modifier.width(14.dp))
                GField(d.prefs.name, { v -> nav.commit(d.copy(prefs = d.prefs.copy(name = v.take(20)))) }, "Your name", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Text("Choose an icon", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                avatarIconKeys.forEach { k ->
                    val on = k == d.prefs.avatar
                    Box(
                        Modifier
                            .size(46.dp)
                            .tap { nav.commit(d.copy(prefs = d.prefs.copy(avatar = k))) }
                            .clip(CircleShape)
                            .background(if (on) Purple else pal.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(iconFor(k), if (on) Color.White else pal.text, 22.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .tap { nav.openCurrency() }
                .glass(24.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(pal.chip),
                contentAlignment = Alignment.Center
            ) {
                Text(cur.symbol.trim(), color = Purple, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Currency", color = pal.muted, fontSize = 12.sp)
                Text(cur.name + " (" + cur.code + ")", color = pal.text, fontWeight = FontWeight.SemiBold)
            }
            LIcon(R.drawable.lucide_chevron_right, pal.muted, 20.dp)
        }
        Spacer(Modifier.height(16.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .glass(24.dp)
                .padding(16.dp)
        ) {
            SectionTitle("Appearance")
            Spacer(Modifier.height(10.dp))
            Segmented(listOf("Dark", "Light"), if (d.prefs.dark) 0 else 1) {
                nav.commit(d.copy(prefs = d.prefs.copy(dark = it == 0)))
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .tap { confirm = true }
                .glass(24.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LIcon(R.drawable.lucide_trash_2, Red, 20.dp)
            Spacer(Modifier.width(12.dp))
            Text("Clear all transactions", color = Red, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
        Text("Dr. Wallet v" + BuildConfigVersion.name(ctx), color = pal.muted, fontSize = 12.sp)
        Text("Your data stays on this phone.", color = pal.muted, fontSize = 12.sp)
    }

    if (confirm) {
        AppDialog("Clear all transactions?", { confirm = false }, "Clear", {
            confirm = false
            nav.commit(d.copy(txs = emptyList()))
        }) {
            Text("Your cards, categories, goals and splits stay. This cannot be undone.", color = pal.muted)
        }
    }
}

// =====================================================
// Home building blocks
// =====================================================
@Composable
fun BalanceHeader(total: Double, hide: Boolean, cur: Currency, onEye: () -> Unit, onCurrency: () -> Unit) {
    val pal = LocalPal.current
    val shown = moneyAnim(total)
    val whole = if (shown.contains(".")) shown.substringBeforeLast(".") else shown
    val dec = if (shown.contains(".")) "." + shown.substringAfterLast(".") else ""
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Total Balance", color = pal.muted, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.tap(onEye)) {
                LIcon(if (hide) R.drawable.lucide_eye_off else R.drawable.lucide_eye, pal.muted, 18.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (hide) {
                Text(cur.symbol.trim() + "••••••", color = pal.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            } else {
                Text(
                    buildAnnotatedString {
                        append(whole)
                        withStyle(SpanStyle(color = pal.muted)) { append(dec) }
                    },
                    color = pal.text,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(Modifier.width(10.dp))
            Row(
                Modifier
                    .tap(onCurrency)
                    .glass(16.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(cur.code, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.width(2.dp))
                LIcon(R.drawable.lucide_chevron_down, pal.muted, 14.dp)
            }
        }
    }
}

@Composable
fun IncomeExpenseTabs(sel: Int, income: String, expense: String, onSel: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MoneyTile("Money In", income, R.drawable.lucide_arrow_down_left, Green, sel == 0, Modifier.weight(1f)) { onSel(0) }
        MoneyTile("Money Out", expense, R.drawable.lucide_arrow_up_right, Red, sel == 1, Modifier.weight(1f)) { onSel(1) }
    }
}

@Composable
fun MoneyTile(
    label: String,
    value: String,
    icon: Int,
    tint: Color,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val pal = LocalPal.current
    val a by animateFloatAsState(targetValue = if (selected) 1f else 0f, animationSpec = tween(250))
    Column(
        modifier
            .tap(onClick)
            .glass(24.dp, tint = Purple.copy(alpha = 0.10f * a))
            .border(1.5.dp, Purple.copy(alpha = a), RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                LIcon(icon, tint, 18.dp)
            }
            Spacer(Modifier.width(10.dp))
            Text(label, color = pal.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(value, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
    }
}

/** Front card with the next card peeking out behind it, and an Add Card button in the corner notch. */
@Composable
fun CardStack(d: AppData, sel: Int, hide: Boolean, onCycle: () -> Unit, onAdd: () -> Unit) {
    val pal = LocalPal.current
    val acc = d.accounts[sel]
    val next = if (d.accounts.size > 1) d.accounts[(sel + 1) % d.accounts.size] else null
    val b = monthBounds(0)
    val spent = d.txs.filter { it.accountId == acc.id && it.type == "expense" && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
    val color = Color(acc.color)
    val fg = if (color.luminance() > 0.55f) Color(0xFF111111) else Color.White
    val backColor = if (next != null) Color(next.color) else Amber
    val backFg = if (backColor.luminance() > 0.55f) Color(0xFF111111) else Color.White

    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(100.dp)
                .tap { if (next == null) onAdd() else onCycle() }
                .clip(RoundedCornerShape(28.dp))
                .background(backColor)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (next != null) {
                Text(next.name, color = backFg, fontWeight = FontWeight.SemiBold)
                Text(mask(next), color = backFg, fontSize = 13.sp)
            } else {
                Text("Add another card", color = backFg, fontWeight = FontWeight.SemiBold)
                LIcon(R.drawable.lucide_plus, backFg, 18.dp)
            }
        }
        Box(
            Modifier
                .padding(top = 46.dp)
                .fillMaxWidth()
                .tap(onCycle)
                .clip(RoundedCornerShape(28.dp))
                .background(color)
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BankBadge(acc.name, acc.bank, acc.color, 34.dp, flat = fg)
                    Spacer(Modifier.width(10.dp))
                    Text(acc.name, color = fg, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(mask(acc), color = fg, fontSize = 13.sp)
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text("Balance", color = fg.copy(alpha = 0.8f), fontSize = 13.sp)
                        Text(if (hide) DOTS else fmt(balanceOf(d, acc)), color = fg, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Spent this month", color = fg.copy(alpha = 0.8f), fontSize = 11.sp)
                        Text(if (hide) DOTS else fmt(spent), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.height(54.dp), contentAlignment = Alignment.CenterStart) {
                    Column {
                        Text("Name", color = fg.copy(alpha = 0.8f), fontSize = 11.sp)
                        Text(d.prefs.name, color = fg, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .background(pal.bg1, RoundedCornerShape(topStart = 28.dp))
                    .padding(start = 8.dp, top = 8.dp)
            ) {
                Row(
                    Modifier
                        .tap(onAdd)
                        .clip(RoundedCornerShape(50))
                        .background(if (pal.dark) Color(0xFF1E1E1E) else Color.Black)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (pal.dark) Color(0xFF333333) else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(R.drawable.lucide_plus, if (pal.dark) Color.White else Color.Black, 20.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Add Card", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.width(6.dp))
                }
            }
        }
    }
}

@Composable
fun NotificationsDialog(alerts: List<String>, onClose: () -> Unit) {
    val pal = LocalPal.current
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(20.dp)
        ) {
            Text("Notifications", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(12.dp))
            if (alerts.isEmpty()) Text("You are all caught up.", color = pal.muted)
            alerts.forEach { a ->
                Text(a, color = pal.text, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
            }
            Spacer(Modifier.height(14.dp))
            GButton("Close", Modifier.fillMaxWidth()) { onClose() }
        }
    }
}
