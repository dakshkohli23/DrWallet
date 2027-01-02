package com.drwallet.app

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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun dText(ms: Long): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))
private fun dShortText(ms: Long): String = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(ms))

private fun statusColor(st: String, muted: Color): Color = when (st) {
    "Overdue" -> Red
    "Fully Paid" -> Green
    "Partially Paid" -> Amber
    "Cancelled" -> muted
    else -> Purple
}

@Composable
private fun StatusPill(st: String) {
    val pal = LocalPal.current
    val c = statusColor(st, pal.muted)
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(st, color = c, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun DCard(content: @Composable () -> Unit) {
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
private fun DRow(label: String, value: String, color: Color = Color.Unspecified) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Text(label, color = pal.muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(
            value,
            color = if (color == Color.Unspecified) pal.text else color,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.3f)
        )
    }
}

/** One debt as a compact line: who, what, when and what is left. */
@Composable
private fun DebtRow(d: AppData, x: Debt, nav: Nav) {
    val pal = LocalPal.current
    val owe = x.type == "borrowed"
    val tint = if (owe) Red else Green
    val st = debtStatus(x, System.currentTimeMillis())
    Row(
        Modifier
            .fillMaxWidth()
            .tap { nav.openDebt(x.id) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(SquircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            LIcon(if (owe) R.drawable.lucide_arrow_up_right else R.drawable.lucide_arrow_down_left, tint, 20.dp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(debtPersonName(d, x.personId), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                (if (owe) "You borrowed " else "You lent ") + fmt(debtTotal(x)) + (if (x.due > 0) "  •  due " + dShortText(x.due) else ""),
                color = pal.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            StatusPill(st)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            FitText(fmt(debtLeft(x)), color = if (x.cancelled) pal.muted else tint, fontSize = 15, fontWeight = FontWeight.Bold, fontFamily = Righteous)
            Text("left", color = pal.muted, fontSize = 10.sp)
        }
    }
}

// =====================================================
// Debt dashboard
// =====================================================
private val debtFilters = listOf("All", "You Owe", "Owed to You", "Active", "Partially Paid", "Fully Paid", "Overdue")
private val debtSorts = listOf("Amount", "Due date", "Newest", "Person")

@Composable
fun DebtsScreen(d: AppData, nav: Nav, onBack: () -> Unit) {
    val pal = LocalPal.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var sort by remember { mutableStateOf(0) }
    var shown by remember { mutableStateOf(8) }
    val now = System.currentTimeMillis()
    val today = dayStart(now)

    val live = d.debts.filter { !it.cancelled }
    val owe = debtOutstanding(d, "borrowed")
    val owed = debtOutstanding(d, "lent")
    val repaid = live.sumOf { debtPaid(it) }
    val overdue = live.filter { debtStatus(it, now) == "Overdue" }.sortedBy { it.due }
    val upcoming = live.filter { debtLeft(it) > 0.005 && it.due > 0 && dayStart(it.due) >= today && dayStart(it.due) <= today + 14 * DAY_MS }.sortedBy { it.due }

    Page("Debts", onBack = onBack) {
        // ---- the two sides, kept visibly apart ----
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Red.copy(alpha = 0.14f))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LIcon(R.drawable.lucide_arrow_up_right, Red, 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("You owe", color = pal.muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                FitText(fmt(owe), color = Red, fontSize = 22, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                Text("to pay back", color = pal.muted, fontSize = 11.sp)
            }
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Green.copy(alpha = 0.14f))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LIcon(R.drawable.lucide_arrow_down_left, Green, 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Owed to you", color = pal.muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                FitText(fmt(owed), color = Green, fontSize = 22, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                Text("to collect", color = pal.muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Outstanding", fmt(owe + owed), Modifier.weight(1f))
            StatTile("Repaid so far", fmt(repaid), Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        GButton("Add debt", Modifier.fillMaxWidth(), R.drawable.lucide_plus) { nav.openDebtForm(0L, 0L) }
        Text(
            "Debts are tracked on their own. They are not counted as income or expense.",
            color = pal.muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
        Spacer(Modifier.height(20.dp))

        // ---- overdue and upcoming ----
        if (overdue.isNotEmpty()) {
            DCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Overdue", color = Red, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text(overdue.size.toString(), color = Red, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                }
                overdue.take(5).forEach { DebtRow(d, it, nav) }
            }
            Spacer(Modifier.height(14.dp))
        }
        DCard {
            Text("Coming up", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("Due in the next 14 days", color = pal.muted, fontSize = 12.sp)
            if (upcoming.isEmpty()) Text("Nothing due soon.", color = pal.muted, modifier = Modifier.padding(vertical = 10.dp))
            upcoming.take(5).forEach { DebtRow(d, it, nav) }
        }
        Spacer(Modifier.height(14.dp))

        // ---- people ----
        if (d.debtPeople.isNotEmpty()) {
            DCard {
                Text("People", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    d.debtPeople.forEach { p ->
                        val theirs = d.debts.filter { !it.cancelled && it.personId == p.id }
                        val they = theirs.filter { it.type == "lent" }.sumOf { debtLeft(it) }
                        val you = theirs.filter { it.type == "borrowed" }.sumOf { debtLeft(it) }
                        Column(Modifier.tap { nav.openDebtPerson(p.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(54.dp)
                                    .clip(SquircleShape)
                                    .background(Purple.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(p.name.take(1).uppercase(), color = Purple, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(p.name, color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.widthIn(max = 70.dp))
                            Text(
                                if (they > 0.005 && you > 0.005) "both" else if (they > 0.005) fmt(they) else if (you > 0.005) fmt(you) else "settled",
                                color = if (they > 0.005 && you <= 0.005) Green else if (you > 0.005 && they <= 0.005) Red else pal.muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // ---- recent activity ----
        val events = ArrayList<Triple<Long, String, Pair<Double, Color>>>()
        d.debts.forEach { x ->
            val who = debtPersonName(d, x.personId)
            events.add(Triple(x.date, (if (x.type == "borrowed") "Borrowed from " else "Lent to ") + who, Pair(x.principal, if (x.type == "borrowed") Red else Green)))
            x.repayments.forEach { r ->
                events.add(Triple(r.date, if (x.type == "borrowed") "You repaid " + who else who + " repaid you", Pair(r.amount, if (x.type == "borrowed") Red else Green)))
            }
        }
        DCard {
            Text("Recent activity", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            if (events.isEmpty()) Text("No debt activity yet.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
            events.sortedByDescending { it.first }.take(5).forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.second, color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(dText(e.first), color = pal.muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(fmt(e.third.first), color = e.third.second, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = Righteous, softWrap = false)
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        // ---- every debt, with search, filters and sorting ----
        var list = d.debts.toList()
        list = when (filter) {
            "You Owe" -> list.filter { it.type == "borrowed" }
            "Owed to You" -> list.filter { it.type == "lent" }
            "Active", "Partially Paid", "Fully Paid", "Overdue" -> list.filter { debtStatus(it, now) == filter }
            else -> list
        }
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter { debtPersonName(d, it.personId).lowercase().contains(q) }
        }
        list = when (sort) {
            0 -> list.sortedByDescending { debtLeft(it) }
            1 -> list.sortedBy { if (it.due > 0) it.due else Long.MAX_VALUE }
            2 -> list.sortedByDescending { maxOf(it.created, it.date) }
            else -> list.sortedBy { debtPersonName(d, it.personId).lowercase() }
        }
        DCard {
            Text("All debts", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
            GField(query, { query = it; shown = 8 }, "Search by person", fontSize = 14)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                debtFilters.forEach { f -> Chip(f, filter == f) { filter = f; shown = 8 } }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sort", color = pal.muted, fontSize = 12.sp)
                debtSorts.forEachIndexed { i, s -> Chip(s, sort == i) { sort = i } }
            }
            Spacer(Modifier.height(8.dp))
            if (list.isEmpty()) Text("No debts to show.", color = pal.muted, modifier = Modifier.padding(vertical = 10.dp))
            list.take(shown).forEach { DebtRow(d, it, nav) }
            if (list.size > shown) {
                Spacer(Modifier.height(6.dp))
                Text("Show more", color = Purple, fontWeight = FontWeight.SemiBold, modifier = Modifier.noRipple { shown += 8 })
            }
        }
    }
}

// =====================================================
// Add or edit a debt
// =====================================================
@Composable
fun DebtFormScreen(d: AppData, editId: Long, prePerson: Long, nav: Nav) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val ex = d.debts.firstOrNull { it.id == editId }
    var type by remember { mutableStateOf(ex?.type ?: "borrowed") }
    var personId by remember { mutableStateOf(ex?.personId ?: (if (prePerson != 0L) prePerson else (d.debtPeople.firstOrNull()?.id ?: 0L))) }
    var newPerson by remember { mutableStateOf(ex == null && prePerson == 0L && d.debtPeople.isEmpty()) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf(if (ex != null) numText(ex.principal) else "") }
    var interest by remember { mutableStateOf(if (ex != null && ex.interest > 0) numText(ex.interest) else "") }
    var rate by remember { mutableStateOf(if (ex != null && ex.rate > 0) numText(ex.rate) else "") }
    var freq by remember { mutableStateOf(ex?.frequency ?: "") }
    var date by remember { mutableStateOf(ex?.date ?: System.currentTimeMillis()) }
    var due by remember { mutableStateOf(ex?.due ?: 0L) }
    var purpose by remember { mutableStateOf(ex?.purpose ?: "") }
    var accId by remember { mutableStateOf(ex?.accountId ?: 0L) }
    var notes by remember { mutableStateOf(ex?.notes ?: "") }

    Page(if (ex == null) "Add debt" else "Edit debt", onBack = nav.back, bottom = 40.dp) {
        Segmented(listOf("I borrowed", "I lent"), if (type == "lent") 1 else 0) { type = if (it == 1) "lent" else "borrowed" }
        Spacer(Modifier.height(6.dp))
        Text(
            if (type == "borrowed") "Money you took and need to give back." else "Money you gave and expect back.",
            color = pal.muted,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(16.dp))

        Text("Person", color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            d.debtPeople.forEach { p -> Chip(p.name, !newPerson && personId == p.id) { personId = p.id; newPerson = false } }
            Chip("New person", newPerson, leading = { LIcon(R.drawable.lucide_plus, if (newPerson) Color.White else Purple, 16.dp) }) { newPerson = true }
        }
        if (newPerson) {
            Spacer(Modifier.height(10.dp))
            GField(name, { name = it }, "Person's name")
            Spacer(Modifier.height(8.dp))
            GField(phone, { phone = it }, "Mobile number (optional)", keyboard = KeyboardType.Phone)
        }
        Spacer(Modifier.height(16.dp))

        GField(principal, { v -> if (validAmount(v)) principal = v }, "Amount", keyboard = KeyboardType.Decimal)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GButton(if (type == "borrowed") "Borrowed " + dShortText(date) else "Lent " + dShortText(date), Modifier.weight(1f), filled = false) { pickDate(ctx, date) { date = it } }
            GButton(if (due > 0) "Due " + dShortText(due) else "Due date", Modifier.weight(1f), filled = false) { pickDate(ctx, if (due > 0) due else System.currentTimeMillis()) { due = it } }
        }
        if (due > 0) {
            Text("Clear due date", color = Purple, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp).noRipple { due = 0L })
        }
        Spacer(Modifier.height(16.dp))

        Text("Interest (optional)", color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GField(interest, { v -> if (validAmount(v)) interest = v }, "Interest amount", Modifier.weight(1f), KeyboardType.Decimal, 14)
            GField(rate, { v -> if (validAmount(v)) rate = v }, "Rate % (note)", Modifier.weight(1f), KeyboardType.Decimal, 14)
        }
        Text("Interest is never added on its own. Type the interest amount if there is one.", color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(16.dp))

        Text("Repayment frequency (optional)", color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("None", "Weekly", "Monthly", "Quarterly", "Yearly").forEach { f ->
                Chip(f, (if (freq.isEmpty()) "None" else freq) == f) { freq = if (f == "None") "" else f }
            }
        }
        Spacer(Modifier.height(16.dp))

        GField(purpose, { purpose = it }, "Purpose (optional)")
        Spacer(Modifier.height(10.dp))
        Text("Account used (optional)", color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("None", accId == 0L) { accId = 0L }
            d.accounts.forEach { a -> Chip(a.name, accId == a.id, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) { accId = a.id } }
        }
        Text("Kept as a record. It does not change the account's balance.", color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        GField(notes, { notes = it }, "Notes (optional)")
        Spacer(Modifier.height(22.dp))

        GButton(if (ex == null) "Save debt" else "Save changes", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
            val p = principal.toDoubleOrNull() ?: 0.0
            val i = interest.toDoubleOrNull() ?: 0.0
            val rt = rate.toDoubleOrNull() ?: 0.0
            val who = if (newPerson) name.trim() else (d.debtPeople.firstOrNull { it.id == personId }?.name ?: "")
            if (who.isEmpty()) {
                toastErr("Choose or add a person")
            } else if (p <= 0) {
                toastErr("Enter the amount")
            } else if (ex != null && p + i < debtPaid(ex) - 0.005) {
                toastErr("The total cannot be less than what is already repaid")
            } else {
                val now = System.currentTimeMillis()
                var people = d.debtPeople
                val pid: Long
                if (newPerson) {
                    people = people + DebtPerson(now, who, phone.trim())
                    pid = now
                } else {
                    pid = personId
                }
                val nd = Debt(
                    ex?.id ?: (now + 1), type, pid, p, i, rt, freq, date, due, purpose.trim(), accId, notes.trim(),
                    ex?.cancelled ?: false, ex?.repayments ?: emptyList(), ex?.created ?: now
                )
                val list = if (ex != null) d.debts.map { if (it.id == ex.id) nd else it } else d.debts + nd
                nav.commit(d.copy(debtPeople = people, debts = list))
                toastOk(if (ex == null) "Debt saved" else "Changes saved")
                nav.back()
            }
        }
    }
}

// =====================================================
// One debt: numbers, repayments and actions
// =====================================================
@Composable
fun DebtDetailScreen(d: AppData, id: Long, nav: Nav) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val x = d.debts.firstOrNull { it.id == id }
    var showRepay by remember { mutableStateOf(false) }
    var repAmount by remember { mutableStateOf("") }
    var repDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var repAcc by remember { mutableStateOf(0L) }
    var repNote by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }   // "settle", "cancel" or "delete"

    if (x == null) {
        Page("Debt", onBack = nav.back) {
            Text("This debt is not here any more.", color = pal.muted)
        }
    } else {
        val owe = x.type == "borrowed"
        val tint = if (owe) Red else Green
        val now = System.currentTimeMillis()
        val st = debtStatus(x, now)
        val left = debtLeft(x)
        val paid = debtPaid(x)
        val total = debtTotal(x)
        val who = debtPersonName(d, x.personId)
        fun update(nx: Debt) {
            nav.commit(d.copy(debts = d.debts.map { if (it.id == x.id) nx else it }))
        }

        Page("Debt", onBack = nav.back, bottom = 40.dp) {
            DCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).tap { nav.openDebtPerson(x.personId) }) {
                        Text(who, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 20.sp, fontFamily = Playfair)
                        Text(if (owe) "You borrowed" else "You lent", color = pal.muted, fontSize = 12.sp)
                    }
                    StatusPill(st)
                }
                Spacer(Modifier.height(14.dp))
                Text(if (owe) "Left to pay" else "Left to collect", color = pal.muted, fontSize = 12.sp)
                FitText(fmt(left), color = if (x.cancelled) pal.muted else tint, fontSize = 34, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                Spacer(Modifier.height(10.dp))
                ProgressBar(if (total > 0) (paid / total).toFloat().coerceIn(0f, 1f) else 0f, if (st == "Fully Paid") Green else tint, height = 10.dp)
                Spacer(Modifier.height(6.dp))
                Text(fmt(paid) + " of " + fmt(total) + (if (owe) " repaid" else " received"), color = pal.muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))

            DCard {
                DRow("Original amount", fmt(x.principal))
                if (x.interest > 0 || x.rate > 0) {
                    DRow("Interest", fmt(x.interest) + (if (x.rate > 0) "  (rate " + numText(x.rate) + "%)" else ""))
                }
                DRow(if (owe) "Total payable" else "Total receivable", fmt(total))
                DRow(if (owe) "Repaid" else "Received back", fmt(paid), Green)
                DRow("Remaining", fmt(left), if (left > 0.005 && !x.cancelled) tint else Color.Unspecified)
                DRow(if (owe) "Borrowed on" else "Lent on", dText(x.date))
                DRow("Due date", if (x.due > 0) dText(x.due) else "Not set")
                if (x.frequency.isNotEmpty()) DRow("Repayment", x.frequency)
                DRow("Account used", d.accounts.firstOrNull { it.id == x.accountId }?.name ?: "None")
                if (x.purpose.isNotEmpty()) DRow("Purpose", x.purpose)
                if (x.notes.isNotEmpty()) DRow("Notes", x.notes)
            }
            Spacer(Modifier.height(14.dp))

            if (!x.cancelled && left > 0.005) {
                GButton(if (owe) "Record repayment" else "Record payment received", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
                    repAmount = numText(left)
                    repDate = System.currentTimeMillis()
                    repAcc = 0L
                    repNote = ""
                    showRepay = true
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GButton("Edit", Modifier.weight(1f), R.drawable.lucide_square_pen, filled = false) { nav.openDebtForm(x.id, 0L) }
                if (!x.cancelled && left > 0.005) {
                    GButton("Mark settled", Modifier.weight(1f), filled = false) { confirm = "settle" }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (x.cancelled) {
                    GButton("Restore debt", Modifier.weight(1f), filled = false) { update(x.copy(cancelled = false)) }
                } else {
                    GButton("Cancel debt", Modifier.weight(1f), filled = false, color = Amber) { confirm = "cancel" }
                }
                GButton("Delete", Modifier.weight(1f), R.drawable.lucide_trash_2, filled = false, color = Red) { confirm = "delete" }
            }
            Spacer(Modifier.height(20.dp))

            DCard {
                Text("Repayment history", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(4.dp))
                if (x.repayments.isEmpty()) Text("No repayments yet.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
                x.repayments.sortedByDescending { it.date }.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dText(r.date), color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            val accName = d.accounts.firstOrNull { it.id == r.accountId }?.name
                            val sub = listOfNotNull(accName, r.note.ifBlank { null }).joinToString("  •  ")
                            if (sub.isNotEmpty()) Text(sub, color = pal.muted, fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(fmt(r.amount), color = Green, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = Righteous, softWrap = false)
                    }
                }
            }
        }

        if (showRepay) {
            AppDialog(if (owe) "Record repayment" else "Payment received", { showRepay = false }, "Save", {
                val a = repAmount.toDoubleOrNull() ?: 0.0
                if (a <= 0) {
                    toastErr("Enter the amount")
                } else if (a > left + 0.005) {
                    toastErr("That is more than what is left")
                } else {
                    val r = Repayment(System.currentTimeMillis(), a, repDate, repAcc, repNote.trim())
                    update(x.copy(repayments = x.repayments + r))
                    showRepay = false
                    toastOk(if (a >= left - 0.005) "Fully settled" else "Repayment saved")
                }
            }) {
                Column {
                    GField(repAmount, { v -> if (validAmount(v)) repAmount = v }, "Amount", keyboard = KeyboardType.Decimal)
                    Spacer(Modifier.height(10.dp))
                    GButton(dText(repDate), Modifier.fillMaxWidth(), filled = false) { pickDate(ctx, repDate) { repDate = it } }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("No account", repAcc == 0L) { repAcc = 0L }
                        d.accounts.forEach { a -> Chip(a.name, repAcc == a.id) { repAcc = a.id } }
                    }
                    Spacer(Modifier.height(10.dp))
                    GField(repNote, { repNote = it }, "Note (optional)")
                }
            }
        }
        if (confirm == "settle") {
            AppDialog("Mark as settled?", { confirm = "" }, "Settle", {
                val r = Repayment(System.currentTimeMillis(), left, System.currentTimeMillis(), 0L, "Marked as settled")
                update(x.copy(repayments = x.repayments + r))
                confirm = ""
                toastOk("Debt settled")
            }) {
                Text("This adds a final repayment of " + fmt(left) + " so nothing is left. The original amount and earlier repayments stay as they are.", color = pal.muted)
            }
        }
        if (confirm == "cancel") {
            AppDialog("Cancel this debt?", { confirm = "" }, "Cancel debt", {
                update(x.copy(cancelled = true))
                confirm = ""
                toastOk("Debt cancelled")
            }) {
                Text("It will stop counting in your totals and reminders. Its history stays and you can restore it.", color = pal.muted)
            }
        }
        if (confirm == "delete") {
            AppDialog("Delete this debt?", { confirm = "" }, "Delete", {
                nav.commit(d.copy(debts = d.debts.filter { it.id != x.id }))
                confirm = ""
                toastOk("Debt deleted")
                nav.back()
            }) {
                Text("The debt and all of its repayments are removed for good.", color = pal.muted)
            }
        }
    }
}

// =====================================================
// One person: everything with them
// =====================================================
@Composable
fun DebtPersonScreen(d: AppData, pid: Long, nav: Nav) {
    val pal = LocalPal.current
    val p = d.debtPeople.firstOrNull { it.id == pid }
    var editing by remember { mutableStateOf(false) }
    var eName by remember { mutableStateOf("") }
    var ePhone by remember { mutableStateOf("") }
    var eNotes by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    if (p == null) {
        Page("Person", onBack = nav.back) { Text("This person is not here any more.", color = pal.muted) }
    } else {
        val theirs = d.debts.filter { it.personId == p.id }
        val live = theirs.filter { !it.cancelled }
        val borrowedFromThem = live.filter { it.type == "borrowed" }.sumOf { debtTotal(it) }
        val lentToThem = live.filter { it.type == "lent" }.sumOf { debtTotal(it) }
        val youOwe = live.filter { it.type == "borrowed" }.sumOf { debtLeft(it) }
        val theyOwe = live.filter { it.type == "lent" }.sumOf { debtLeft(it) }
        Page(p.name, onBack = nav.back, bottom = 40.dp) {
            DCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(54.dp)
                            .clip(SquircleShape)
                            .background(Purple.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(p.name.take(1).uppercase(), color = Purple, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (p.phone.isNotEmpty()) Text(p.phone, color = pal.muted, fontSize = 12.sp)
                    }
                    Text("Edit", color = Purple, fontWeight = FontWeight.SemiBold, modifier = Modifier.noRipple {
                        eName = p.name
                        ePhone = p.phone
                        eNotes = p.notes
                        editing = true
                    })
                }
                if (p.notes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(p.notes, color = pal.muted, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("You owe them", fmt(youOwe), Modifier.weight(1f), Red)
                StatTile("They owe you", fmt(theyOwe), Modifier.weight(1f), Green)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Borrowed from them", fmt(borrowedFromThem), Modifier.weight(1f))
                StatTile("Lent to them", fmt(lentToThem), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            GButton("Add debt with " + p.name, Modifier.fillMaxWidth(), R.drawable.lucide_plus) { nav.openDebtForm(0L, p.id) }
            Spacer(Modifier.height(16.dp))

            DCard {
                Text("Debts", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                if (theirs.isEmpty()) Text("No debts with this person.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
                theirs.sortedByDescending { it.date }.forEach { DebtRow(d, it, nav) }
            }
            Spacer(Modifier.height(14.dp))
            val reps = theirs.flatMap { x -> x.repayments.map { r -> Pair(x, r) } }.sortedByDescending { it.second.date }
            DCard {
                Text("Repayment history", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                if (reps.isEmpty()) Text("No repayments yet.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
                reps.forEach { pr ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (pr.first.type == "borrowed") "You repaid" else p.name + " repaid you", color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(dText(pr.second.date) + (if (pr.second.note.isNotBlank()) "  •  " + pr.second.note else ""), color = pal.muted, fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(fmt(pr.second.amount), color = Green, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = Righteous, softWrap = false)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            GButton("Delete person", Modifier.fillMaxWidth(), R.drawable.lucide_trash_2, filled = false, color = Red) {
                if (theirs.isNotEmpty()) toastErr("Delete or move their debts first") else confirmDelete = true
            }
        }
        if (editing) {
            AppDialog("Edit person", { editing = false }, "Save", {
                if (eName.trim().isEmpty()) {
                    toastErr("Enter a name")
                } else {
                    nav.commit(d.copy(debtPeople = d.debtPeople.map { if (it.id == p.id) it.copy(name = eName.trim(), phone = ePhone.trim(), notes = eNotes.trim()) else it }))
                    editing = false
                    toastOk("Changes saved")
                }
            }) {
                Column {
                    GField(eName, { eName = it }, "Name")
                    Spacer(Modifier.height(8.dp))
                    GField(ePhone, { ePhone = it }, "Mobile number (optional)", keyboard = KeyboardType.Phone)
                    Spacer(Modifier.height(8.dp))
                    GField(eNotes, { eNotes = it }, "Notes (optional)")
                }
            }
        }
        if (confirmDelete) {
            AppDialog("Delete person?", { confirmDelete = false }, "Delete", {
                nav.commit(d.copy(debtPeople = d.debtPeople.filter { it.id != p.id }))
                confirmDelete = false
                toastOk("Person deleted")
                nav.back()
            }) {
                Text("This person has no debts, so nothing else is removed.", color = pal.muted)
            }
        }
    }
}
