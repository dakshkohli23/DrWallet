package com.drwallet.app

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

fun pickDate(ctx: Context, initial: Long, onPick: (Long) -> Unit) {
    val c = Calendar.getInstance()
    c.timeInMillis = initial
    DatePickerDialog(
        ctx,
        { _, y, m, dd ->
            val cc = Calendar.getInstance()
            cc.timeInMillis = initial
            cc.set(y, m, dd)
            onPick(cc.timeInMillis)
        },
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH),
        c.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun shortDate(t: Long): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(t))

// =====================================================
// Add / edit a transaction
// =====================================================
@Composable
fun TxScreen(d: AppData, type: String, editing: Tx?, nav: Nav, initialAttach: String = "") {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val isIncome = (editing?.type ?: type) == "income"
    var amount by remember { mutableStateOf(if (editing != null) numText(editing.amount) else "") }
    var accId by remember { mutableStateOf(editing?.accountId ?: d.accounts.first().id) }
    val catType = if (isIncome) "income" else "expense"
    val typeCats = d.categories.filter { it.type == catType }
    var category by remember { mutableStateOf(editing?.category ?: (typeCats.firstOrNull()?.name ?: (if (isIncome) "Income" else "Other"))) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var date by remember { mutableStateOf(editing?.date ?: System.currentTimeMillis()) }
    val view = LocalView.current
    var manualCat by remember { mutableStateOf(editing != null) }
    var keypad by remember { mutableStateOf(false) }
    var catList by remember { mutableStateOf(false) }
    val title = if (editing != null) {
        if (isIncome) "Edit income" else "Edit expense"
    } else {
        if (isIncome) "Add income" else "Add expense"
    }
    val today = dayStart(System.currentTimeMillis())
    val dd = dayStart(date)
    val dateLabel = if (dd == today) "Today" else if (dd == today - DAY_MS) "Yesterday" else shortDate(date)
    val catObj = typeCats.firstOrNull { it.name == category }

    Box(Modifier.fillMaxSize()) {
        Page(title, onBack = nav.back, bottom = if (keypad) 380.dp else 40.dp) {
            // cash / bank / card: small pills in the centre
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.accounts.forEach { a ->
                        Chip(a.name, a.id == accId, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) { accId = a.id }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            AmountDisplay(amount, keypad) { keypad = true }
            Spacer(Modifier.height(16.dp))

            // category pill, with the date beside it
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(50))
                        .background(pal.chip)
                        .noRipple { catList = true }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LIcon(iconFor(catObj?.icon ?: "package"), catObj?.let { catColorIn(d, it) } ?: Purple, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(category, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(6.dp))
                    LIcon(R.drawable.lucide_chevron_down, pal.muted, 16.dp)
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pal.chip)
                        .noRipple { pickDate(ctx, date) { date = it } }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LIcon(R.drawable.lucide_calendar_clock, Purple, 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(dateLabel, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
                }
            }

            Spacer(Modifier.height(16.dp))
            GField(note, { v ->
                note = v
                if (!manualCat) {
                    val l = Learned.lookup(ctx, catType, v) ?: suggestCategory(d, v, isIncome)
                    if (l != null && typeCats.any { it.name == l }) category = l
                }
            }, "Note (optional)", fontSize = 14)

            Spacer(Modifier.height(20.dp))
            GButton("Save", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
                val a = evalExpr(amount)
                if (a != null && a > 0) {
                    val now = System.currentTimeMillis()
                    val tx = Tx(
                        editing?.id ?: now,
                        if (isIncome) "income" else "expense",
                        a,
                        accId,
                        category,
                        note.trim(),
                        date,
                        editing?.attachment ?: ""
                    )
                    nav.commit(d.copy(txs = d.txs.filter { it.id != tx.id } + tx))
                    if (tx.note.isNotBlank()) Learned.remember(ctx, catType, tx.note, category)
                    Feedback.saved(view, if (isIncome) "income" else "expense")
                    toastOk(if (editing != null) "Changes saved" else if (isIncome) "Income added" else "Expense added")
                    nav.back()
                } else {
                    toastErr("Enter an amount")
                }
            }
            if (editing != null) {
                Spacer(Modifier.height(10.dp))
                GButton("Delete", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) {
                    nav.commit(d.copy(txs = d.txs.filter { it.id != editing.id }))
                    nav.back()
                }
            }
        }
        KeypadOverlay(keypad, amount, { amount = it }, { keypad = false }, Modifier.align(Alignment.BottomCenter))
    }

    if (catList) {
        Dialog(onDismissRequest = { catList = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .glass(28.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 14.dp, horizontal = 8.dp)
            ) {
                Text("Category", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
                val orderedCats = typeCats
                    .filter { it.parent.isEmpty() || typeCats.none { p -> p.name == it.parent } }
                    .flatMap { m -> listOf(m) + typeCats.filter { it.parent == m.name } }
                orderedCats.forEach { c ->
                    val isSub = c.parent.isNotEmpty() && typeCats.any { p -> p.name == c.parent }
                    val col = catColorIn(d, c)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .noRipple {
                                category = c.name
                                manualCat = true
                                catList = false
                            }
                            .padding(start = if (isSub) 36.dp else 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(if (isSub) 34.dp else 40.dp)
                                .clip(SquircleShape)
                                .background(lerp(col, Color.White, 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            LIcon(iconFor(c.icon), col, 20.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, color = pal.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (c.name == category) LIcon(R.drawable.lucide_check, Purple, 20.dp)
                    }
                }
            }
        }
    }
}

// =====================================================
// Add / edit a bank or card (icon shows automatically)
// =====================================================
@Composable
fun BankScreen(d: AppData, editing: Account?, nav: Nav, initialKind: String = "debit") {
    val pal = LocalPal.current
    var kind by remember { mutableStateOf(editing?.kind ?: initialKind) }
    var name by remember { mutableStateOf(editing?.name ?: (if (initialKind == "cash") "Cash" else "")) }
    var last4 by remember { mutableStateOf(editing?.last4 ?: "") }
    var expiry by remember { mutableStateOf(editing?.expiry ?: "") }
    var network by remember { mutableStateOf(editing?.network ?: "") }
    var holder by remember { mutableStateOf(editing?.holder ?: "") }
    var opening by remember { mutableStateOf(if (editing != null) numText(Math.abs(editing.opening)) else "") }
    var color by remember { mutableStateOf(editing?.color ?: accentChoices[0]) }
    var picked by remember { mutableStateOf(editing != null) }
    var confirm by remember { mutableStateOf(false) }
    val detected = findBank(name)
    val eff = if (!picked && detected != null) detected.color else color
    val preview = Account(
        editing?.id ?: 0L,
        name.ifBlank { if (kind == "upi") "Wallet name" else if (kind == "cash") "Cash" else "Bank name" },
        detected?.key ?: "",
        last4,
        opening.toDoubleOrNull() ?: 0.0,
        eff,
        kind,
        expiry,
        network,
        holder
    )
    val txCount = if (editing != null) d.txs.count { it.accountId == editing.id || it.toAccountId == editing.id } else 0
    val kindWord = if (kind == "cash") "cash" else if (kind == "credit") "credit card" else if (kind == "upi") "wallet" else "debit card"
    val kinds = listOf("cash" to "Cash", "debit" to "Debit card", "credit" to "Credit card", "upi" to "UPI & wallet")

    Page((if (editing == null) "Add " else "Edit ") + kindWord, onBack = nav.back, bottom = 40.dp) {
        AccountCard(preview, if (kind == "credit") -preview.opening else preview.opening, false, Modifier.fillMaxWidth(), holder = holder.ifBlank { d.prefs.name }) {}
        Spacer(Modifier.height(16.dp))
        Text("Type", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEach { (k, label) -> Chip(label, kind == k) { kind = k } }
        }
        Spacer(Modifier.height(16.dp))
        GField(name, { name = it }, if (kind == "upi") "Wallet or app name" else if (kind == "cash") "Name (for example: Cash)" else "Bank name")
        if (detected != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BankBadge(detected.name, detected.key, detected.color, 26.dp)
                Spacer(Modifier.width(8.dp))
                Text(detected.name + " icon added automatically", color = Green, fontSize = 12.sp)
            }
        }
        if (kind != "cash") {
            Spacer(Modifier.height(12.dp))
            Text(if (name.isBlank()) "Popular" else "Matching", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestBanks(name, kind).forEach { b ->
                    Chip(b.name, false, leading = { BankBadge(b.name, b.key, b.color, 22.dp) }) {
                        name = b.name
                        picked = false
                    }
                }
            }
        }
        if (kind == "debit" || kind == "credit") {
            Spacer(Modifier.height(16.dp))
            GField(
                last4,
                { v -> if (v.all { it.isDigit() } && v.length <= 4) last4 = v },
                "Last 4 digits (optional)",
                keyboard = KeyboardType.Number
            )
            Spacer(Modifier.height(12.dp))
            GField(
                expiry,
                { v -> if (v.length <= 5 && v.all { it.isDigit() || it == '/' }) expiry = v },
                "Expiry date MM/YY (optional)"
            )
            Spacer(Modifier.height(12.dp))
            GField(holder, { holder = it }, "Cardholder name (optional)")
            Spacer(Modifier.height(12.dp))
            Text("Card network", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("visa" to "Visa", "mastercard" to "Mastercard", "rupay" to "RuPay", "amex" to "Amex", "" to "None").forEach { (k, label) ->
                    Chip(label, network == k) { network = k }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GField(
            opening,
            { v -> if (validAmount(v)) opening = v },
            if (kind == "credit") "Amount already spent (optional)" else "Starting balance",
            keyboard = KeyboardType.Decimal
        )
        Spacer(Modifier.height(16.dp))
        Text("Card colour", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ColorPicker(eff) {
            color = it
            picked = true
        }
        Spacer(Modifier.height(24.dp))
        GButton("Save", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
            if (name.isNotBlank()) {
                val opn = opening.toDoubleOrNull() ?: 0.0
                val acc = Account(
                    editing?.id ?: System.currentTimeMillis(),
                    name.trim(),
                    detected?.key ?: "",
                    if (kind == "debit" || kind == "credit") last4 else "",
                    if (kind == "credit") -opn else opn,
                    eff,
                    kind,
                    if (kind == "debit" || kind == "credit") expiry else "",
                    if (kind == "debit" || kind == "credit") network else "",
                    if (kind == "debit" || kind == "credit") holder.trim() else ""
                )
                val list = if (editing != null) d.accounts.map { if (it.id == acc.id) acc else it } else d.accounts + acc
                nav.commit(d.copy(accounts = list))
                toastOk(if (editing == null) "Card added" else "Changes saved")
                nav.back()
            } else {
                toastErr("Enter a name first")
            }
        }
        if (editing != null && d.accounts.size > 1) {
            Spacer(Modifier.height(10.dp))
            GButton("Delete", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) { confirm = true }
        }
    }

    if (confirm && editing != null) {
        AppDialog("Delete " + editing.name + "?", { confirm = false }, "Delete", {
            confirm = false
            nav.commit(
                d.copy(
                    accounts = d.accounts.filter { it.id != editing.id },
                    txs = d.txs.filter { it.accountId != editing.id && it.toAccountId != editing.id }
                )
            )
            nav.back()
        }) {
            Text("This also deletes its " + txCount + " transaction(s). This cannot be undone.", color = pal.muted)
        }
    }
}

// =====================================================
// History
// =====================================================
@Composable
fun HistoryScreen(d: AppData, nav: Nav, asTab: Boolean = false) {
    val pal = LocalPal.current
    var filter by remember { mutableStateOf(0) }
    var q by remember { mutableStateOf("") }
    val list = d.txs.sortedByDescending { it.date }.filter {
        (filter == 0 || (filter == 1 && it.type == "expense") || (filter == 2 && it.type == "income")) &&
            (q.isBlank() || it.note.contains(q, ignoreCase = true) || it.category.contains(q, ignoreCase = true))
    }
    Page(if (asTab) "Activity" else "History", onBack = if (asTab) null else nav.back, bottom = if (asTab) 130.dp else 40.dp) {
        GField(q, { q = it }, "Search note or category")
        Spacer(Modifier.height(10.dp))
        Segmented(listOf("All", "Expenses", "Income"), filter) { filter = it }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(26.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (list.isEmpty()) {
                Text("Nothing here yet.", color = pal.muted, modifier = Modifier.padding(vertical = 16.dp))
            }
            list.forEach { t -> TxRow(d, t) { nav.openTx(t.type, t) } }
        }
    }
}

// =====================================================
// Goals
// =====================================================
@Composable
fun GoalsScreen(d: AppData, nav: Nav) {
    Page("Goals", onBack = nav.back, bottom = 40.dp) { GoalsBody(d, nav) }
}

/** Active goals, saved, target and what is left. */
@Composable
fun GoalsSummary(d: AppData) {
    val pal = LocalPal.current
    val active = d.goals.filter { it.saved < it.target }
    val saved = d.goals.sumOf { it.saved }
    val target = d.goals.sumOf { it.target }
    val remaining = d.goals.sumOf { maxOf(it.target - it.saved, 0.0) }
    val next = active.filter { it.deadline > 0 }.minByOrNull { it.deadline }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Active goals", active.size.toString(), Modifier.weight(1f))
            StatTile("Saved", fmt(saved), Modifier.weight(1f), Green)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Target", fmt(target), Modifier.weight(1f))
            StatTile("Remaining", fmt(remaining), Modifier.weight(1f), Amber)
        }
        if (next != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Next target: " + next.name + " by " + SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(next.deadline)),
                color = pal.muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun GoalsBody(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    var addFor by remember { mutableStateOf<Goal?>(null) }
    var amt by remember { mutableStateOf("") }
    val now = System.currentTimeMillis()

    Column {
        if (d.goals.isNotEmpty()) {
            GoalsSummary(d)
            Spacer(Modifier.height(14.dp))
            SavedSoFarCard(d.goals)
            Spacer(Modifier.height(14.dp))
        }
        if (d.goals.isEmpty()) {
            Text("No goals yet. Pick something to save for.", color = pal.muted)
            Spacer(Modifier.height(14.dp))
        }
        if (d.goals.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .glass(28.dp)
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LIcon(R.drawable.lucide_target, pal.text, 22.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("All goals", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pal.chip)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(d.goals.size.toString() + (if (d.goals.size == 1) " goal" else " goals"), color = pal.muted, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
                d.goals.forEachIndexed { idx, g ->
                    if (idx > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(pal.edgeA)
                        )
                    }
                    val frac = if (g.target > 0) (g.saved / g.target).toFloat() else 0f
                    val done = g.target > 0 && g.saved >= g.target
                    val daysLeft = if (g.deadline > 0) ((g.deadline - now) / DAY_MS).toInt() else -1
                    val sv = fmt(g.saved)
                    val tg = fmt(g.target)
                    val ready = if (done) "Goal reached" else if (g.deadline > 0) "Ready by " + SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(g.deadline)) else "No deadline"
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .tap { nav.openGoal(g) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(g.color).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            LIcon(iconFor(g.icon), Color(g.color), 26.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(g.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(ready, color = if (done) Green else pal.muted, fontSize = 12.sp, maxLines = 1)
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(frac, Color(g.color), height = 10.dp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = pal.text)) { append(sv) }
                                    withStyle(SpanStyle(color = pal.muted)) { append(" of " + tg) }
                                },
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            if (!done && g.deadline > 0 && daysLeft >= 0) {
                                val months = (daysLeft / 30).coerceAtLeast(1)
                                Text("Save " + fmt((g.target - g.saved) / months) + " a month", color = pal.muted, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier
                                .size(40.dp)
                                .tap {
                                    addFor = g
                                    amt = ""
                                }
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep))),
                            contentAlignment = Alignment.Center
                        ) {
                            LIcon(R.drawable.lucide_plus, Color.White, 20.dp)
                        }
                    }
                }
            }
        }
        GButton("New goal", Modifier.fillMaxWidth(), R.drawable.lucide_target) { nav.openGoal(null) }
    }

    val ag = addFor
    if (ag != null) {
        AppDialog("Add to " + ag.name, { addFor = null }, "Add", {
            val v = amt.toDoubleOrNull() ?: 0.0
            if (v > 0) nav.commit(d.copy(goals = d.goals.map { if (it.id == ag.id) it.copy(saved = it.saved + v) else it }))
            addFor = null
        }) {
            Column {
                GField(amt, { v -> if (validAmount(v)) amt = v }, "Amount", keyboard = KeyboardType.Decimal)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Take this amount out instead",
                    color = Red,
                    fontSize = 13.sp,
                    modifier = Modifier.noRipple {
                        val v = amt.toDoubleOrNull() ?: 0.0
                        if (v > 0) {
                            nav.commit(d.copy(goals = d.goals.map { if (it.id == ag.id) it.copy(saved = (it.saved - v).coerceAtLeast(0.0)) else it }))
                        }
                        addFor = null
                    }
                )
            }
        }
    }
}

@Composable
fun GoalScreen(d: AppData, editing: Goal?, nav: Nav) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var icon by remember { mutableStateOf(editing?.icon ?: goalIconKeys[0]) }
    var target by remember { mutableStateOf(if (editing != null) numText(editing.target) else "") }
    var saved by remember { mutableStateOf(if (editing != null) numText(editing.saved) else "") }
    var deadline by remember { mutableStateOf(editing?.deadline ?: 0L) }
    var color by remember { mutableStateOf(editing?.color ?: accentChoices[0]) }
    val now = System.currentTimeMillis()

    Page(if (editing == null) "New goal" else "Edit goal", onBack = nav.back, bottom = 40.dp) {
        Text("Icon", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            goalIconKeys.forEach { k ->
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
        Spacer(Modifier.height(16.dp))
        GField(name, { name = it }, "Goal name (for example: New laptop)")
        Spacer(Modifier.height(12.dp))
        GField(target, { v -> if (validAmount(v)) target = v }, "Target amount", keyboard = KeyboardType.Decimal)
        Spacer(Modifier.height(12.dp))
        GField(saved, { v -> if (validAmount(v)) saved = v }, "Saved so far", keyboard = KeyboardType.Decimal)
        Spacer(Modifier.height(16.dp))
        Text(
            if (deadline > 0) "Deadline: " + shortDate(deadline) else "Deadline: none",
            color = pal.muted,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("None", deadline == 0L) { deadline = 0L }
            Chip("1 month", false) { deadline = now + 30 * DAY_MS }
            Chip("3 months", false) { deadline = now + 90 * DAY_MS }
            Chip("6 months", false) { deadline = now + 180 * DAY_MS }
            Chip("1 year", false) { deadline = now + 365 * DAY_MS }
            Chip("Pick date", false) { pickDate(ctx, if (deadline > 0) deadline else now) { deadline = it } }
        }
        Spacer(Modifier.height(16.dp))
        Text("Colour", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ColorPicker(color) { color = it }
        Spacer(Modifier.height(24.dp))
        GButton("Save goal", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
            val t = target.toDoubleOrNull() ?: 0.0
            if (name.isNotBlank() && t > 0) {
                val g = Goal(editing?.id ?: System.currentTimeMillis(), name.trim(), icon, t, saved.toDoubleOrNull() ?: 0.0, deadline, color)
                val list = if (editing != null) d.goals.map { if (it.id == g.id) g else it } else d.goals + g
                nav.commit(d.copy(goals = list))
                toastOk(if (editing == null) "Goal added" else "Changes saved")
                nav.back()
            } else {
                toastErr("Enter a name and a target")
            }
        }
        if (editing != null) {
            Spacer(Modifier.height(10.dp))
            GButton("Delete goal", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) {
                nav.commit(d.copy(goals = d.goals.filter { it.id != editing.id }))
                nav.back()
            }
        }
    }
}

// =====================================================
// Splits (Splitwise-style)
// =====================================================
@Composable
fun SplitsScreen(d: AppData, nav: Nav) {
    Page("Split", onBack = nav.back, bottom = 40.dp) { SplitsBody(d, nav) }
}

@Composable
fun SplitsBody(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    var newName by remember { mutableStateOf("") }
    val owed = d.friends.map { balanceWith(d, it.id) }.filter { it > 0 }.sum()
    val owe = d.friends.map { -balanceWith(d, it.id) }.filter { it > 0 }.sum()

    Column {
        val shared = d.splits.filter { !it.settle }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Total shared", fmt(shared.sumOf { it.amount }), Modifier.weight(1f))
            StatTile("Split groups", shared.size.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("You are owed", fmt(owed), Modifier.weight(1f), Green)
            StatTile("You owe", fmt(owe), Modifier.weight(1f), Red)
        }
        Spacer(Modifier.height(14.dp))
        GButton("New split", Modifier.fillMaxWidth(), R.drawable.lucide_plus) { nav.openSplitAdd() }
        Spacer(Modifier.height(14.dp))
        val groups = d.splits.filter { !it.settle }.sortedByDescending { it.date }
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Groups")
            Spacer(Modifier.height(6.dp))
            if (groups.isEmpty()) {
                Text("No splits yet. Tap New split to add one.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
            }
            groups.forEach { e -> SplitGroupRow(d, e, nav) }
        }
        Spacer(Modifier.height(14.dp))
        val settles = d.splits.filter { it.settle }.sortedByDescending { it.date }
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Settlements")
            Spacer(Modifier.height(6.dp))
            if (settles.isEmpty()) {
                Text("No payments recorded yet.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
            }
            settles.take(8).forEach { e ->
                fun nm(id: Long): String = if (id == 0L) "You" else d.friends.firstOrNull { it.id == id }?.name ?: "Removed"
                val to = e.shares.firstOrNull()?.person ?: 0L
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(nm(e.paidBy) + " paid " + nm(to), color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(e.date)), color = pal.muted, fontSize = 11.sp)
                    }
                    Text(fmt(e.amount), color = Green, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, fontFamily = Righteous)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Friends")
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GField(newName, { newName = it }, "Add a friend", Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                IconCircle(R.drawable.lucide_plus, 52.dp) {
                    val n = newName.trim()
                    if (n.isNotEmpty()) {
                        nav.commit(d.copy(friends = d.friends + Friend(System.currentTimeMillis(), n)))
                        newName = ""
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (d.friends.isEmpty()) {
                Text("No friends added yet.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
            }
            d.friends.forEach { f ->
                val bal = balanceWith(d, f.id)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .tap { nav.openFriend(f.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(chartColors[(f.id % chartColors.size).toInt()].copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(f.name.take(1).uppercase(), color = pal.text, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, color = pal.text, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (bal > 0.005) "owes you " + fmt(bal) else if (bal < -0.005) "you owe " + fmt(-bal) else "settled up",
                            color = if (bal > 0.005) Green else if (bal < -0.005) Red else pal.muted,
                            fontSize = 12.sp
                        )
                    }
                    LIcon(R.drawable.lucide_chevron_right, pal.muted, 20.dp)
                }
            }
        }
    }
}

@Composable
fun FriendScreen(d: AppData, friendId: Long, nav: Nav) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val f = d.friends.firstOrNull { it.id == friendId }
    if (f == null) {
        Page("Friend", onBack = nav.back, bottom = 40.dp) {
            Text("Friend not found.", color = pal.muted)
        }
        return
    }
    val bal = balanceWith(d, f.id)
    val entries = d.splits.filter { e -> e.paidBy == f.id || e.shares.any { it.person == f.id } }.sortedByDescending { it.date }

    Page(f.name, onBack = nav.back, bottom = 40.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp, tint = (if (bal > 0.005) Green else if (bal < -0.005) Red else Purple).copy(alpha = 0.16f))
                .padding(22.dp)
        ) {
            Text(
                if (bal > 0.005) f.name + " owes you" else if (bal < -0.005) "You owe " + f.name else "All settled up",
                color = pal.muted
            )
            Text(fmt(Math.abs(bal)), color = pal.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, fontFamily = Righteous)
        }
        Spacer(Modifier.height(14.dp))
        if (bal > 0.005 || bal < -0.005) {
            GButton("Settle up", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
                val now = System.currentTimeMillis()
                val entry = if (bal > 0) {
                    SplitEntry(now, "Settled up", bal, f.id, listOf(Share(0L, bal)), now, true)
                } else {
                    SplitEntry(now, "Settled up", -bal, 0L, listOf(Share(f.id, -bal)), now, true)
                }
                nav.commit(d.copy(splits = d.splits + entry))
            }
            Spacer(Modifier.height(14.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("History")
            Spacer(Modifier.height(6.dp))
            if (entries.isEmpty()) Text("No shared bills yet.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
            entries.forEach { e ->
                val delta = if (e.paidBy == 0L) {
                    e.shares.filter { it.person == f.id }.sumOf { it.amount }
                } else if (e.paidBy == f.id) {
                    -e.shares.filter { it.person == 0L }.sumOf { it.amount }
                } else {
                    0.0
                }
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.title, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            shortDate(e.date) + " · total " + fmt(e.amount) + " · paid by " + (if (e.paidBy == 0L) "you" else (d.friends.firstOrNull { it.id == e.paidBy }?.name ?: "?")),
                            color = pal.muted,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        (if (delta > 0) "+" else "") + fmt(delta),
                        color = if (delta > 0) Green else if (delta < 0) Red else pal.muted,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .tap { nav.commit(d.copy(splits = d.splits.filter { it.id != e.id })) }
                            .padding(6.dp)
                    ) {
                        LIcon(R.drawable.lucide_x, pal.muted, 16.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        GButton("Remove friend", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) {
            if (entries.isEmpty()) {
                nav.commit(d.copy(friends = d.friends.filter { it.id != f.id }))
                nav.back()
            } else {
                toastErr("Remove their shared bills first")
            }
        }
    }
}

@Composable
fun SplitAddScreen(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var paidBy by remember { mutableStateOf(0L) }
    var members by remember { mutableStateOf(setOf(0L) + d.friends.map { it.id }) }
    var record by remember { mutableStateOf(true) }
    val everyone = listOf(Friend(0L, "Me")) + d.friends
    val amt = amount.toDoubleOrNull() ?: 0.0
    val each = if (members.isNotEmpty()) amt / members.size else 0.0

    Page("New split", onBack = nav.back, bottom = 40.dp) {
        if (d.friends.isEmpty()) {
            Text("Add a friend first, then split bills with them.", color = pal.muted)
            Spacer(Modifier.height(14.dp))
            GButton("Add friends", Modifier.fillMaxWidth(), R.drawable.lucide_users) { nav.openSplits() }
        } else {
            GField(title, { title = it }, "What was it for? (for example: Dinner)")
            Spacer(Modifier.height(12.dp))
            GField(amount, { v -> if (validAmount(v)) amount = v }, "Total amount", keyboard = KeyboardType.Decimal, fontSize = 26)
            Spacer(Modifier.height(18.dp))
            Text("Paid by", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                everyone.forEach { p -> Chip(p.name, p.id == paidBy) { paidBy = p.id } }
            }
            Spacer(Modifier.height(18.dp))
            Text("Split equally between", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                everyone.forEach { p ->
                    val on = p.id in members
                    Chip(p.name, on) {
                        members = if (on) {
                            if (members.size > 1) members - p.id else members
                        } else {
                            members + p.id
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (amt > 0) "Each person pays about " + fmt(each) else "Enter the total to see each share",
                color = pal.muted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(14.dp))
            Chip(
                if (record) "My share is added to my expenses" else "Do not add to my expenses",
                record,
                Modifier.fillMaxWidth()
            ) { record = !record }
            Spacer(Modifier.height(24.dp))
            GButton("Save split", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
                if (title.isNotBlank() && amt > 0 && members.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val cents = (amt * 100).roundToLong()
                    val n = members.size
                    val per = cents / n
                    var rem = cents - per * n
                    val shares = members.map { p ->
                        val extra = if (rem > 0) 1L else 0L
                        rem -= extra
                        Share(p, (per + extra) / 100.0)
                    }
                    val entry = SplitEntry(now, title.trim(), amt, paidBy, shares, now, false)
                    val mine = shares.firstOrNull { it.person == 0L }?.amount ?: 0.0
                    val txs = if (record && mine > 0) {
                        d.txs + Tx(now + 1, "expense", mine, d.accounts.first().id, "Split", title.trim(), now, "")
                    } else {
                        d.txs
                    }
                    nav.commit(d.copy(splits = d.splits + entry, txs = txs))
                    toastOk("Split added")
                    nav.back()
                } else {
                    toastErr("Add a title and an amount")
                }
            }
        }
    }
}

// =====================================================
// Currency picker
// =====================================================
@Composable
fun CurrencyScreen(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    var q by remember { mutableStateOf("") }
    val list = currencies.filter {
        q.isBlank() || it.name.contains(q, ignoreCase = true) || it.code.contains(q, ignoreCase = true) || it.country.contains(q, ignoreCase = true)
    }
    Page("Currency", onBack = nav.back, bottom = 40.dp) {
        GField(q, { q = it }, "Search country or currency")
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(26.dp)
                .padding(8.dp)
        ) {
            if (list.isEmpty()) Text("No match.", color = pal.muted, modifier = Modifier.padding(16.dp))
            list.forEach { c ->
                val on = c.code == d.prefs.currency
                Row(
                    Modifier
                        .fillMaxWidth()
                        .tap {
                            nav.commit(d.copy(prefs = d.prefs.copy(currency = c.code)))
                            nav.back()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (on) Purple.copy(alpha = 0.4f) else pal.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(currencyIconFor(c.code), pal.text, 20.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = pal.text, fontWeight = FontWeight.SemiBold)
                        Text(c.code + " · " + c.country, color = pal.muted, fontSize = 11.sp)
                    }
                    if (on) LIcon(R.drawable.lucide_check, Purple, 20.dp)
                }
            }
        }
    }
}

// =====================================================
// Account transfer (money moves between your own cards or banks)
// =====================================================
@Composable
fun TransferScreen(d: AppData, editing: Tx?, nav: Nav) {
    val pal = LocalPal.current
    if (d.accounts.size < 2) {
        Page("Transfer", onBack = nav.back, bottom = 40.dp) {
            Text("You need at least two cards or banks to move money between them.", color = pal.muted)
            Spacer(Modifier.height(16.dp))
            GButton("Add a card or bank", Modifier.fillMaxWidth(), R.drawable.lucide_plus) { nav.openBank(null) }
        }
    } else {
        TransferForm(d, editing, nav)
    }
}

@Composable
fun TransferForm(d: AppData, editing: Tx?, nav: Nav) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val cur = LocalCur.current
    var amount by remember { mutableStateOf(if (editing != null) numText(editing.amount) else "") }
    var fromId by remember { mutableStateOf(editing?.accountId ?: d.accounts[0].id) }
    var toId by remember { mutableStateOf(editing?.toAccountId ?: d.accounts[1].id) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var date by remember { mutableStateOf(editing?.date ?: System.currentTimeMillis()) }
    val view = LocalView.current
    var keypadOpen by remember { mutableStateOf(false) }
    val today = dayStart(System.currentTimeMillis())
    val dd = dayStart(date)
    val custom = dd != today && dd != today - DAY_MS
    val from = d.accounts.firstOrNull { it.id == fromId }

    Box(Modifier.fillMaxSize()) {
        Page(if (editing == null) "Transfer" else "Edit transfer", onBack = nav.back, bottom = if (keypadOpen) 380.dp else 40.dp) {
        AmountDisplay(amount, keypadOpen) { keypadOpen = true }
        Spacer(Modifier.height(18.dp))
        Text("From", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            d.accounts.forEach { a ->
                Chip(a.name, a.id == fromId, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) {
                    fromId = a.id
                    if (toId == a.id) toId = d.accounts.first { it.id != a.id }.id
                }
            }
        }
        if (from != null) {
            Spacer(Modifier.height(6.dp))
            Text("Available: " + fmt(balanceOf(d, from)), color = pal.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconCircle(R.drawable.lucide_arrow_left_right, 44.dp) {
                val t = fromId
                fromId = toId
                toId = t
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("To", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            d.accounts.forEach { a ->
                Chip(a.name, a.id == toId, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) {
                    toId = a.id
                    if (fromId == a.id) fromId = d.accounts.first { it.id != a.id }.id
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Date", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Today", dd == today, Modifier.weight(1f)) { date = System.currentTimeMillis() }
            Chip("Yesterday", dd == today - DAY_MS, Modifier.weight(1f)) { date = System.currentTimeMillis() - DAY_MS }
            Chip(if (custom) shortDate(date) else "Pick date", custom, Modifier.weight(1f)) {
                pickDate(ctx, date) { date = it }
            }
        }
        Spacer(Modifier.height(18.dp))
        GField(note, { note = it }, "Note (optional)")
        Spacer(Modifier.height(20.dp))
        Spacer(Modifier.height(16.dp))
        GButton("Transfer", Modifier.fillMaxWidth(), R.drawable.lucide_arrow_left_right) {
            val a = evalExpr(amount)
            if (a != null && a > 0 && fromId != toId) {
                val now = System.currentTimeMillis()
                val tx = Tx(editing?.id ?: now, "transfer", a, fromId, "Transfer", note.trim(), date, "", toId)
                nav.commit(d.copy(txs = d.txs.filter { it.id != tx.id } + tx))
                Feedback.saved(view, "transfer")
                toastOk(if (editing != null) "Changes saved" else "Transfer completed")
                nav.back()
            } else {
                toastErr("Enter an amount and two different accounts")
            }
        }
        if (editing != null) {
            Spacer(Modifier.height(10.dp))
            GButton("Delete", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) {
                nav.commit(d.copy(txs = d.txs.filter { it.id != editing.id }))
                nav.back()
            }
        }
    }
        KeypadOverlay(keypadOpen, amount, { amount = it }, { keypadOpen = false }, Modifier.align(Alignment.BottomCenter))
    }
}

// =====================================================
// Add / edit a bill
// =====================================================
@Composable
fun BillScreen(d: AppData, editing: Bill?, nav: Nav) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val cur = LocalCur.current
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var amount by remember { mutableStateOf(if (editing != null) numText(editing.amount) else "") }
    var due by remember { mutableStateOf(editing?.due ?: (System.currentTimeMillis() + 7 * DAY_MS)) }
    var monthly by remember { mutableStateOf(editing?.monthly ?: true) }
    var icon by remember { mutableStateOf(editing?.icon ?: "receipt") }
    var accId by remember { mutableStateOf(editing?.accountId ?: d.accounts.first().id) }
    val now = System.currentTimeMillis()

    Page(if (editing == null) "Add bill" else "Edit bill", onBack = nav.back, bottom = 40.dp) {
        GField(name, { name = it }, "Bill name (for example: Electricity)")
        Spacer(Modifier.height(12.dp))
        GField(
            amount,
            { v -> if (validAmount(v)) amount = v },
            "Amount (" + cur.symbol.trim() + ")",
            keyboard = KeyboardType.Decimal,
            fontSize = 24
        )
        Spacer(Modifier.height(16.dp))
        Text("Due date: " + shortDate(due), color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Today", false) { due = now }
            Chip("In 7 days", false) { due = now + 7 * DAY_MS }
            Chip("In 15 days", false) { due = now + 15 * DAY_MS }
            Chip("In 30 days", false) { due = now + 30 * DAY_MS }
            Chip("Pick date", false) { pickDate(ctx, due) { due = it } }
        }
        Spacer(Modifier.height(16.dp))
        Text("Repeats", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Every month", monthly, Modifier.weight(1f)) { monthly = true }
            Chip("One time", !monthly, Modifier.weight(1f)) { monthly = false }
        }
        Spacer(Modifier.height(16.dp))
        Text("Icon", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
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
        if (d.accounts.size > 1) {
            Spacer(Modifier.height(16.dp))
            Text("Pay from", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                d.accounts.forEach { a ->
                    Chip(a.name, a.id == accId, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) { accId = a.id }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        GButton("Save bill", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
            val a = amount.toDoubleOrNull()
            if (name.isNotBlank() && a != null && a > 0) {
                val bill = Bill(editing?.id ?: System.currentTimeMillis(), name.trim(), a, due, monthly, icon, accId)
                val list = if (editing != null) d.bills.map { if (it.id == bill.id) bill else it } else d.bills + bill
                nav.commit(d.copy(bills = list))
                toastOk(if (editing == null) "Bill added" else "Changes saved")
                nav.back()
            } else {
                toastErr("Enter a name and an amount")
            }
        }
        if (editing != null) {
            Spacer(Modifier.height(10.dp))
            GButton("Delete bill", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) {
                nav.commit(d.copy(bills = d.bills.filter { it.id != editing.id }))
                nav.back()
            }
        }
    }
}

// =====================================================
// Built-in calculator for amounts (+ - × ÷)
// =====================================================
private fun prettyExpr(s: String): String = s.replace("*", "×").replace("/", "÷").replace("-", "−")

/** The amount shown at the top of Expense, Income and Transfer. Tap it to open the keypad. */
@Composable
fun AmountDisplay(expr: String, focused: Boolean = false, onClick: (() -> Unit)? = null) {
    val pal = LocalPal.current
    val result = evalExpr(expr)
    val hasOp = expr.drop(1).any { it in "+-*/" }
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.noRipple { onClick() } else Modifier)
            .glass(24.dp)
            .then(if (focused) Modifier.border(1.5.dp, Purple, shape) else Modifier)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (hasOp) prettyExpr(expr) else if (onClick != null && expr.isEmpty()) "Tap to enter amount" else "Amount",
            color = pal.muted,
            fontSize = 13.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Text(
            fmt(result ?: 0.0),
            color = if (expr.isEmpty()) pal.muted else pal.text,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** The keypad that slides up from the bottom while the amount is being typed. */
@Composable
fun KeypadOverlay(open: Boolean, expr: String, onExpr: (String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    androidx.compose.animation.AnimatedVisibility(
        visible = open,
        modifier = modifier,
        enter = androidx.compose.animation.slideInVertically(tween(240)) { it } + androidx.compose.animation.fadeIn(tween(200)),
        exit = androidx.compose.animation.slideOutVertically(tween(200)) { it } + androidx.compose.animation.fadeOut(tween(150))
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(pal.dialog)
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "Done",
                    color = Purple,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .noRipple { onClose() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            AmountKeypad(expr, onExpr)
        }
    }
}

/** The calculator keypad, placed below all the transaction fields. */
@Composable
fun AmountKeypad(expr: String, onExpr: (String) -> Unit) {
    val pal = LocalPal.current
    val result = evalExpr(expr)

    fun pretty(s: String): String = prettyExpr(s)

    fun press(k: String) {
        if (k == "DEL") {
            onExpr(expr.dropLast(1))
            return
        }
        if (k == "C") {
            onExpr("")
            return
        }
        if (k == "=") {
            if (result != null) onExpr(numText(result))
            return
        }
        if (k == "+" || k == "-" || k == "*" || k == "/") {
            if (expr.isEmpty()) {
                if (k == "-") onExpr("-")
                return
            }
            if (expr.last() in "+-*/") {
                if (expr.length > 1) onExpr(expr.dropLast(1) + k)
            } else {
                onExpr(expr + k)
            }
            return
        }
        if (k == ".") {
            val seg = expr.takeLastWhile { it !in "+-*/" }
            if (seg.contains(".")) return
            onExpr(expr + (if (seg.isEmpty()) "0." else "."))
            return
        }
        onExpr(expr + k)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .glass(24.dp)
            .padding(14.dp)
    ) {
        val rows = listOf(
            listOf("7", "8", "9", "/"),
            listOf("4", "5", "6", "*"),
            listOf("1", "2", "3", "-"),
            listOf(".", "0", "DEL", "+")
        )
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                r.forEach { k ->
                    val isOp = k == "+" || k == "-" || k == "*" || k == "/"
                    Box(
                        Modifier
                            .weight(1f)
                            .height(50.dp)
                            .tap { press(k) }
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isOp) Purple.copy(alpha = 0.18f) else pal.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        if (k == "DEL") {
                            LIcon(R.drawable.lucide_delete, pal.text, 22.dp)
                        } else {
                            Text(
                                pretty(k),
                                color = if (isOp) Purple else pal.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .tap { press("C") }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Red.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text("C", color = Red, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier
                    .weight(2f)
                    .height(48.dp)
                    .tap { press("=") }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(PurpleLight, PurpleDeep))),
                contentAlignment = Alignment.Center
            ) {
                Text("=", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
