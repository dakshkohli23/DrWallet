package com.drwallet.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DOTS = "••••••"

// =====================================================
// Shared rows / cards
// =====================================================
@Composable
fun TxRow(d: AppData, t: Tx, modifier: Modifier = Modifier, showDate: Boolean = true, colorAmounts: Boolean = false, onClick: () -> Unit) {
    val pal = LocalPal.current
    val isTransfer = t.type == "transfer"
    val title = if (t.note.isBlank()) t.category else t.note
    val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(t.date)).replace("AM", "am").replace("PM", "pm")
    val full = SimpleDateFormat("hh:mm a • d MMMM, yyyy", Locale.getDefault()).format(Date(t.date)).replace("AM", "am").replace("PM", "pm")
    val fromName = d.accounts.firstOrNull { it.id == t.accountId }?.name ?: "?"
    val toName = d.accounts.firstOrNull { it.id == t.toAccountId }?.name ?: "?"
    val tail = if (isTransfer) fromName + " to " + toName else t.category
    val sub = if (showDate) (if (isTransfer) tail + " • " + full else full) else time + " • " + tail
    val iconTint = if (t.type == "income") Green else if (isTransfer) Purple else pal.text
    Row(
        modifier
            .fillMaxWidth()
            .tap(onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val catObj = if (isTransfer) null else d.categories.firstOrNull { it.name == t.category && it.type == t.type }
        val catCol = if (catObj != null) catColorIn(d, catObj) else null
        val badgeTint = if (t.type == "income") Green else if (isTransfer) Purple else Red
        val badgeIcon = if (t.type == "income") R.drawable.lucide_arrow_down_left else if (isTransfer) R.drawable.lucide_arrow_left_right else R.drawable.lucide_arrow_up_right
        Box(Modifier.size(50.dp)) {
            Box(
                Modifier
                    .size(44.dp)
                    .align(Alignment.TopStart)
                    .clip(SquircleShape)
                    .background(if (catCol != null) lerp(catCol, Color.White, 0.5f) else pal.chip),
                contentAlignment = Alignment.Center
            ) {
                LIcon(txIcon(d, t), catCol ?: iconTint, 22.dp)
            }
            Box(
                Modifier
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
                    .border(2.dp, pal.glassTop, CircleShape)
                    .clip(CircleShape)
                    .background(badgeTint),
                contentAlignment = Alignment.Center
            ) {
                LIcon(badgeIcon, Color.White, 11.dp)
            }
        }
        Spacer(Modifier.width(10.dp))
        val acc = d.accounts.firstOrNull { it.id == t.accountId }
        val accLabel = if (isTransfer) fromName + " to " + toName else (acc?.name ?: "Account")
        Column(Modifier.weight(1f)) {
            // first line: category pill and account pill
            Row(verticalAlignment = Alignment.CenterVertically) {
                TxPill(
                    if (isTransfer) R.drawable.lucide_arrow_left_right else txIcon(d, t),
                    if (isTransfer) "Transfer" else t.category,
                    catCol ?: (if (t.type == "income") Green else if (isTransfer) Purple else pal.text),
                    Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                TxPill(R.drawable.lucide_credit_card, accLabel, pal.muted, Modifier.weight(1f, fill = false))
            }
            Spacer(Modifier.height(5.dp))
            // second line: name on the left, amount on the right
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    color = pal.text,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (t.attachment.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    LIcon(R.drawable.lucide_paperclip, pal.muted, 14.dp)
                }
                Spacer(Modifier.width(8.dp))
                if (t.type == "income") {
                    Text("+" + fmt(t.amount), color = Green, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, fontFamily = Righteous)
                } else if (isTransfer) {
                    Text(fmt(t.amount), color = Purple, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, fontFamily = Righteous)
                } else {
                    Text("-" + fmt(t.amount), color = if (colorAmounts) Red else pal.text, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, fontFamily = Righteous)
                }
            }
        }
    }
}

/** A small rounded label with an icon, used on the first line of a transaction. */
@Composable
fun TxPill(icon: Int, label: String, tint: Color, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(pal.chip)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LIcon(icon, tint, 12.dp)
        Spacer(Modifier.width(4.dp))
        Text(label, color = pal.text, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}

/** Transactions with a Today / Yesterday / date heading and a thin line between days. */
@Composable
fun TxGroups(d: AppData, list: List<Tx>, onClick: (Tx) -> Unit) {
    val pal = LocalPal.current
    val today = dayStart(System.currentTimeMillis())
    var lastDay = -1L
    list.forEach { t ->
        val ds = dayStart(t.date)
        if (ds != lastDay) {
            lastDay = ds
            val label = if (ds == today) "Today" else if (ds == today - DAY_MS) "Yesterday" else SimpleDateFormat("d MMMM, yyyy", Locale.getDefault()).format(Date(ds))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(pal.edgeA)
                )
            }
        }
        TxRow(d, t, showDate = false, colorAmounts = true) { onClick(t) }
    }
}

@Composable
fun AccountCard(
    a: Account,
    balance: Double,
    hide: Boolean,
    modifier: Modifier = Modifier,
    spent: Double? = null,
    holder: String = a.holder,
    onClick: () -> Unit
) {
    CardFace(
        a = a,
        balance = balance,
        kind = a.kind,
        hide = hide,
        spent = spent ?: 0.0,
        holder = holder,
        notch = false,
        onAdd = {},
        modifier = modifier.height(184.dp),
        onClick = onClick
    )
}

@Composable
fun QuickAction(icon: Int, label: String, modifier: Modifier = Modifier, tint: Color = Color.White, onClick: () -> Unit) {
    val pal = LocalPal.current
    Column(
        modifier
            .tap(onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LIcon(icon, tint, 26.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, color = if (tint == Color.White) Color.White else pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** A pill whose gradient slowly slides across it. */
@Composable
fun SlidePill(text: String, colors: List<Color>, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "slide")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "slideP"
    )
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .drawBehind {
                val w = size.width
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = colors,
                        startX = p * 2f * w,
                        endX = p * 2f * w + w,
                        tileMode = TileMode.Mirror
                    )
                )
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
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
        FitText(
            value,
            color = if (valueColor == Color.Unspecified) pal.text else valueColor,
            fontSize = 18,
            fontWeight = FontWeight.Bold,
            fontFamily = Righteous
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
    val aIncome = moneyAnim(income)
    val aSpent = moneyAnim(spent)
    var tabSel by remember { mutableStateOf(-1) }
    var selCard by remember { mutableStateOf(0) }
    var showNotes by remember { mutableStateOf(false) }
    var showQuick by remember { mutableStateOf(false) }
    var sheetType by remember { mutableStateOf("") }
    var showAllBills by remember { mutableStateOf(false) }
    val alerts = remember(d) { buildAlerts(d, cur) }
    val cardIdx = selCard.coerceIn(0, d.accounts.size - 1)
    val listTx = d.txs.filter { tabSel < 0 || it.type == (if (tabSel == 0) "income" else "expense") }.sortedByDescending { it.date }.take(5)
    val health = remember(d) { buildHealth(d) }
    val tips = remember(d) { buildTips(d, health, cur) }
    val bills = d.bills.sortedBy { it.due }
    val shownBills = if (showAllBills) bills else bills.take(3)

    val stripColor = if (pal.dark) Color(0xFF3B1470) else Color(0xFFA64BE6)
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            HomeStage(
                top = {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 32.dp)
                    ) {
                        // header: profile + greeting on the left, scan + bell on the right
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .tap { nav.openProfile() }
                                    .frost(26.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AvatarImage(d.prefs.avatar, 52.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(greeting, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                                Text(d.prefs.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Row(
                                Modifier
                                    .frost(20.dp)
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .tap { showQuick = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    LIcon(R.drawable.lucide_square_pen, Color.White, 18.dp)
                                }
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .tap { showNotes = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    LIcon(R.drawable.lucide_bell, Color.White, 18.dp)
                                    if (alerts.isNotEmpty()) {
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 6.dp, end = 6.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Red)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        BalanceHeader(total, hide, cur, { nav.commit(d.copy(prefs = d.prefs.copy(hideBalance = !hide))) }, { nav.openCurrency() })
                        Spacer(Modifier.height(16.dp))
                        IncomeExpenseTabs(tabSel, if (hide) DOTS else aIncome, if (hide) DOTS else aSpent) {
                            tabSel = if (tabSel == it) -1 else it
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                },
                body = {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 130.dp)
                    ) {
                        // transactions: grouped by day, newest first
                        Reveal(0) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .glass(28.dp)
                                    .padding(18.dp)
                            ) {
                                SectionTitle("Transactions", "View All") { nav.openHistory() }
                                Spacer(Modifier.height(2.dp))
                                if (listTx.isEmpty()) {
                                    Text(
                                        "No transactions yet. Tap + to add your first one.",
                                        color = pal.muted,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                                TxGroups(d, listTx) { t -> nav.openTx(t.type, t) }
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        // daily trend graph
                        Reveal(1) { DailyTrendCard(d.txs) }
                        Spacer(Modifier.height(16.dp))

                        // upcoming bills
                        Reveal(3) {
                            val totalDue = bills.sumOf { it.amount }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .glass(28.dp)
                                    .padding(18.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    LIcon(R.drawable.lucide_calendar_clock, pal.text, 22.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Coming up", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text("Add bill", color = Purple, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, softWrap = false, modifier = Modifier.noRipple { nav.openBill(null) })
                                }
                                if (bills.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(fmt(totalDue) + " to pay", color = pal.muted, fontSize = 13.sp, maxLines = 1)
                                }
                                Spacer(Modifier.height(10.dp))
                                if (bills.isEmpty()) {
                                    Text("Add rent, electricity, subscriptions and more to get reminders.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
                                    Spacer(Modifier.height(6.dp))
                                    GButton("Add a bill", Modifier.fillMaxWidth(), R.drawable.lucide_receipt, filled = false) { nav.openBill(null) }
                                }
                                shownBills.forEachIndexed { idx, bill ->
                                    val daysTo = ((dayStart(bill.due) - dayStart(System.currentTimeMillis())) / DAY_MS).toInt()
                                    val pillText = if (daysTo < 0) "Overdue" else if (daysTo == 0) "Today" else if (daysTo == 1) "Tomorrow" else "In " + daysTo + " days"
                                    val dateText = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(bill.due))
                                    val payNow = {
                                        nav.commit(payBill(d, bill))
                                        toastOk(bill.name + " paid and added to expenses")
                                    }
                                    if (idx == 0) {
                                        val rowShape = RoundedCornerShape(22.dp)
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .tap { nav.openBill(bill) }
                                                .clip(rowShape)
                                                .background(Purple.copy(alpha = if (pal.dark) 0.18f else 0.10f))
                                                .border(1.dp, pal.edgeA, rowShape)
                                                .padding(14.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                SlidePill(
                                                    pillText,
                                                    if (daysTo < 0) listOf(Red, Color(0xFF8E1B2A)) else listOf(Color(0xFF15112B), Purple, Color(0xFF15112B))
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text("Up next", color = pal.muted, fontSize = 12.sp, maxLines = 1, softWrap = false)
                                                Spacer(Modifier.weight(1f))
                                                PayCircle { payNow() }
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(bill.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("Due " + dateText, color = pal.muted, fontSize = 12.sp, maxLines = 1)
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Text(fmt(bill.amount), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, softWrap = false, fontFamily = Righteous)
                                            }
                                        }
                                    } else {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .tap { nav.openBill(bill) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(bill.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(dateText, color = if (daysTo < 0) Red else pal.muted, fontSize = 12.sp, maxLines = 1)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(fmt(bill.amount), color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, fontFamily = Righteous)
                                            Spacer(Modifier.width(12.dp))
                                            PayCircle { payNow() }
                                        }
                                    }
                                }
                                if (bills.size > 3) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        if (showAllBills) "Show less" else "Show all " + bills.size,
                                        color = Purple,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.noRipple { showAllBills = !showAllBills }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        // contacts
                        Reveal(2) { ContactsCard(d, nav) }
                        Spacer(Modifier.height(16.dp))

                        // savings goals
                        Reveal(4) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .glass(28.dp)
                                    .padding(18.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    LIcon(R.drawable.lucide_target, pal.text, 22.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Savings goals", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    if (d.goals.isNotEmpty()) {
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(pal.chip)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(d.goals.size.toString() + (if (d.goals.size == 1) " goal" else " goals"), color = pal.muted, fontSize = 11.sp)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (d.goals.isNotEmpty()) {
                                        Text("View all", color = Purple, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.noRipple { nav.openGoals() })
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                if (d.goals.isEmpty()) {
                                    Text("Save for something that matters.", color = pal.muted)
                                    Spacer(Modifier.height(12.dp))
                                    GButton("Create a goal", Modifier.fillMaxWidth(), R.drawable.lucide_target, filled = false) { nav.openGoal(null) }
                                } else {
                                    d.goals.take(3).forEachIndexed { idx, g ->
                                        if (idx > 0) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(pal.edgeA)
                                            )
                                        }
                                        val sv = fmt(g.saved)
                                        val tg = fmt(g.target)
                                        val ready = if (g.deadline > 0) "By " + SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(g.deadline)) else "No deadline"
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .tap { nav.openGoals() }
                                                .padding(vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(g.color).copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                LIcon(iconFor(g.icon), Color(g.color), 24.dp)
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(g.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        buildAnnotatedString {
                                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = pal.text)) { append(sv) }
                                                            withStyle(SpanStyle(color = pal.muted)) { append(" of " + tg) }
                                                        },
                                                        fontSize = 12.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                                Spacer(Modifier.height(8.dp))
                                                ProgressBar((if (g.target > 0) g.saved / g.target else 0.0).toFloat(), Color(g.color), height = 10.dp)
                                                Spacer(Modifier.height(4.dp))
                                                Text(ready, color = pal.muted, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        // split
                        Reveal(5) {
                            val owed = d.friends.map { balanceWith(d, it.id) }.filter { it > 0 }.sum()
                            val owe = d.friends.map { -balanceWith(d, it.id) }.filter { it > 0 }.sum()
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .glass(28.dp)
                                    .padding(18.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(42.dp)
                                            .clip(SquircleShape)
                                            .background(Purple.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        LIcon(R.drawable.lucide_users, Purple, 22.dp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Split", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        Text("Share bills with friends", color = pal.muted, fontSize = 12.sp, maxLines = 1)
                                    }
                                    AddPill("New split") { nav.openSplitAdd() }
                                }
                                Spacer(Modifier.height(12.dp))
                                if (d.friends.isEmpty()) {
                                    Text("Share bills and track who owes what.", color = pal.muted)
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        StatTile("You are owed", fmt(owed), Modifier.weight(1f), Green)
                                        StatTile("You owe", fmt(owe), Modifier.weight(1f), Red)
                                    }
                                    val groups = d.splits.filter { !it.settle }.sortedByDescending { it.date }.take(3)
                                    if (groups.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text("Split groups", color = pal.muted, fontSize = 12.sp)
                                        groups.forEach { e -> SplitGroupRow(d, e, nav) }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        // financial health score
                        Reveal(6) { HealthCard(health) }
                        Spacer(Modifier.height(16.dp))

                        // financial tips
                        Reveal(7) { TipsCard(tips) }
                    }
                }
            )
        }
        Box(
            Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(stripColor)
        )
    }

    if (showNotes) NotificationsDialog(alerts) { showNotes = false }
    if (sheetType != "") QuickTxSheet(d, nav, sheetType) { sheetType = "" }
    if (showQuick) QuickAddDialog(d, nav) { showQuick = false }
}

/**
 * Home layout like the reference: a coloured top section (header, balance, tiles) and, below it,
 * a rounded sheet that holds the rest of the page.
 */
@Composable
fun HomeStage(
    top: @Composable () -> Unit,
    body: @Composable () -> Unit
) {
    val pal = LocalPal.current
    val colors = if (pal.dark) listOf(Color(0xFF3B1470), Color(0xFF14081F)) else listOf(Color(0xFFA64BE6), Color(0xFF7430BA))
    val sheetColor = pal.bg1
    var split by remember { mutableStateOf(0f) }
    Layout(
        content = {
            Box { top() }
            Box { body() }
        },
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val r = 34.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(colors, startY = 0f, endY = split + r),
                    size = Size(size.width, split + r)
                )
                drawRoundRect(
                    color = sheetColor,
                    topLeft = Offset(0f, split),
                    size = Size(size.width, size.height - split),
                    cornerRadius = CornerRadius(r, r)
                )
            }
    ) { ms, c ->
        val w = c.maxWidth
        val cc = Constraints(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity)
        val pt = ms[0].measure(cc)
        val pb = ms[1].measure(cc)
        val sheetY = pt.height + 16.dp.roundToPx()
        val bodyY = sheetY + 20.dp.roundToPx()
        split = sheetY.toFloat()
        layout(w, bodyY + pb.height) {
            pt.placeRelative(0, 0)
            pb.placeRelative(0, bodyY)
        }
    }
}

/** Spending per day (or month) as rounded pill bars, with a dropdown to change the range. */
@Composable
fun DailyTrendCard(txs: List<Tx>, type: String = "expense", title: String = "Daily trend", subtitle: String = "Your spending") {
    val pal = LocalPal.current
    val periods = listOf("This week", "This month", "This year")
    val prevNames = listOf("Last week", "Last month", "Last year")
    var period by remember { mutableStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var selRaw by remember { mutableStateOf(-1) }
    val series = remember(txs, period, type) { buildBars(txs, period, type) }
    val n = series.labels.size
    val firstFuture = series.future.indexOfFirst { it }
    val defSel = if (firstFuture < 0) n - 1 else (firstFuture - 1).coerceAtLeast(0)
    val sel = if (selRaw in 0 until n) selRaw else defSel
    val bg = if (pal.dark) Color(0xFF2A1B40) else Color(0xFFE9DDFB)
    val ink = pal.text
    val curColor = if (pal.dark) PurpleLight else Color(0xFF1B1030)
    val prevColor = if (pal.dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
    val selColor = if (pal.dark) Color.White else Purple
    val total = series.cur.sum()
    val step = if (n > 12) 5 else 1

    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(subtitle, color = ink.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            ThemedDropdown(periods, period, ink) {
                period = it
                selRaw = -1
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(series.fullLabels[sel], color = ink.copy(alpha = 0.6f), fontSize = 12.sp)
                Text(fmt(series.cur[sel]), color = ink, fontWeight = FontWeight.Bold, fontSize = 24.sp, maxLines = 1, fontFamily = Righteous)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(prevNames[period], color = ink.copy(alpha = 0.6f), fontSize = 11.sp)
                Text(fmt(series.prev[sel]), color = ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, fontFamily = Righteous)
            }
        }
        Spacer(Modifier.height(10.dp))
        BarChart(
            s = series,
            sel = sel,
            animKey = period,
            onSelect = { selRaw = it },
            curColor = curColor,
            prevColor = prevColor,
            selColor = selColor,
            gridColor = ink.copy(alpha = 0.25f),
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        )
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            series.labels.forEachIndexed { i, l ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (i % step == 0) {
                        Text(
                            l,
                            color = ink.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(curColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(periods[period], color = ink.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.width(16.dp))
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.25f))
            )
            Spacer(Modifier.width(6.dp))
            Text(prevNames[period], color = ink.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("Total " + fmt(total), color = ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, fontFamily = Righteous)
        }
    }
}

/** People you split bills with. */
@Composable
fun ContactsCard(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LIcon(R.drawable.lucide_user, pal.text, 22.dp)
            Spacer(Modifier.width(8.dp))
            Text("Contacts", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (d.friends.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pal.chip)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(d.friends.size.toString(), color = pal.muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            if (d.friends.isNotEmpty()) {
                Text("See all", color = Purple, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.noRipple { nav.openSplits() })
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.tap { nav.openSplits() }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(SquircleShape)
                        .background(Brush.verticalGradient(listOf(PurpleLight, PurpleDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    LIcon(R.drawable.lucide_plus, Color.White, 26.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text("New", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            d.friends.forEach { f ->
                val bal = balanceWith(d, f.id)
                val tint = chartColors[(f.id % chartColors.size).toInt()]
                Column(Modifier.tap { nav.openFriend(f.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(SquircleShape)
                            .background(lerp(tint, Color.White, 0.5f).copy(alpha = if (pal.dark) 0.9f else 1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(f.name.take(1).uppercase(), color = tint, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(f.name, color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.widthIn(max = 70.dp))
                    Spacer(Modifier.height(3.dp))
                    val c = if (bal > 0.005) Green else if (bal < -0.005) Red else pal.muted
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            if (bal > 0.005) fmt(bal) else if (bal < -0.005) fmt(-bal) else "settled",
                            color = c,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (d.friends.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Add friends to split bills and see who owes what.", color = pal.muted, fontSize = 13.sp)
        }
    }
}

/** One split group as a soft card: members, what it was for, who paid and what you owe or are owed. */
@Composable
fun SplitGroupRow(d: AppData, e: SplitEntry, nav: Nav) {
    val pal = LocalPal.current
    fun nm(id: Long): String = if (id == 0L) "You" else d.friends.firstOrNull { it.id == id }?.name ?: "Removed"
    val names = e.shares.map { nm(it.person) }
    val mine = e.shares.firstOrNull { it.person == 0L }?.amount ?: 0.0
    val other = e.shares.firstOrNull { it.person != 0L }?.person
    val owedToYou = if (e.paidBy == 0L) e.amount - mine else 0.0
    val youOwe = if (e.paidBy != 0L) mine else 0.0
    val statusText = if (owedToYou > 0.005) "You are owed " + fmt(owedToYou) else if (youOwe > 0.005) "You owe " + fmt(youOwe) else "Settled"
    val statusColor = if (owedToYou > 0.005) Green else if (youOwe > 0.005) Red else pal.muted
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(shape)
            .background(pal.chip)
            .tap { if (other != null) nav.openFriend(other) }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width((34 + (minOf(names.size, 4) - 1).coerceAtLeast(0) * 22).dp).height(34.dp)) {
                names.take(4).forEachIndexed { i, n ->
                    Box(
                        Modifier
                            .offset(x = (i * 22).dp)
                            .size(34.dp)
                            .border(2.dp, pal.chip, CircleShape)
                            .clip(CircleShape)
                            .background(chartColors[i % chartColors.size]),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(n.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(e.date)),
                color = pal.muted,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(e.title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Paid by " + nm(e.paidBy) + " • " + names.size + " people", color = pal.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Text(fmt(e.amount), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, softWrap = false, fontFamily = Righteous)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(statusColor.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
    }
}



@Composable
fun TrendCard(t: Trend, hasData: Boolean) {
    val pal = LocalPal.current
    val up = t.diff >= 0
    val tint = if (up) Green else Red
    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(18.dp)
    ) {
        SectionTitle("Balance trend")
        Text("Compared with the same day last month", color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (!hasData) {
            Text("Add some transactions to see how your balance moves.", color = pal.muted, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    LIcon(if (up) R.drawable.lucide_trending_up else R.drawable.lucide_trending_down, tint, 22.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text((if (up) "+" else "") + fmt(t.diff), color = tint, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, fontFamily = Righteous)
                    Text(
                        if (t.pct != null) (if (up) "+" else "") + (Math.round(t.pct * 10) / 10.0) + "% vs last month" else "No data for last month yet",
                        color = pal.muted,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            TrendChart(
                a = t.thisMonth,
                b = t.lastMonth,
                animKey = t.thisMonth.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Purple)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("This month", color = pal.muted, fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(pal.muted)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Last month", color = pal.muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun HealthCard(h: Health) {
    val color = if (!h.hasData) Color.White.copy(alpha = 0.7f) else if (h.score >= 80) Green else if (h.score >= 60) Color(0xFFD8C7FF) else if (h.score >= 40) Amber else Red
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF3B1470), Color(0xFF6C2BD9))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.05f))), shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                ScoreGauge(
                    if (h.hasData) h.score else 0,
                    color,
                    Modifier.size(96.dp),
                    track = Color.White.copy(alpha = 0.18f),
                    textColor = if (h.hasData) Color.White else Color.Transparent,
                    showLabel = false,
                    numberSp = 30
                )
                if (!h.hasData) Text("-", color = Color.White.copy(alpha = 0.8f), fontSize = 30.sp, fontFamily = Righteous)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Financial health", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                Text(h.label, color = color, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                Spacer(Modifier.height(2.dp))
                Text(if (h.hasData) "Out of 100, from the parts you have data for" else "Add income, expenses, budgets or bills and your score appears here", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        h.factors.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { f ->
                    val fc = if (f.score >= 70) Green else if (f.score >= 40) Amber else Red
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.name, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1)
                            Text(if (f.available) f.score.toString() else "-", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = Righteous)
                        }
                        Spacer(Modifier.height(6.dp))
                        ProgressBar(if (f.available) f.score / 100f else 0f, fc, height = 5.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun TipsCard(tips: List<Tip>) {
    val pal = LocalPal.current
    val tints = listOf(Purple, Green, Amber)
    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Financial tips", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text("Not financial advice", color = pal.muted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(4.dp))
        tips.forEachIndexed { i, tip ->
            val t = tints[i % tints.size]
            if (i > 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(pal.edgeA)
                )
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(t.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    LIcon(tip.icon, t, 20.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tip.title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(tip.text, color = pal.muted, fontSize = 12.sp)
                }
            }
        }
    }
}

/** Empty circle at the end of a bill row. Tap it to mark the bill as paid. */
@Composable
fun PayCircle(onPay: () -> Unit) {
    val pal = LocalPal.current
    Box(
        Modifier
            .size(38.dp)
            .tap(onPay)
            .clip(CircleShape)
            .border(2.dp, pal.muted.copy(alpha = 0.55f), CircleShape)
    )
}

/** One card for all goals together: a rising, waving water level with 25, 50 and 75 percent marks and a tag showing the current level. */
@Composable
fun SavedSoFarCard(goals: List<Goal>) {
    val saved = goals.sumOf { it.saved }
    val target = goals.sumOf { it.target }
    val frac = if (target > 0) (saved / target).toFloat().coerceIn(0f, 1f) else 0f
    val pct = (frac * 100).roundToInt()
    val level = remember { Animatable(0f) }
    LaunchedEffect(frac) { level.animateTo(frac, tween(1500, easing = FastOutSlowInEasing)) }
    val inf = rememberInfiniteTransition()
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(3600, easing = LinearEasing), repeatMode = RepeatMode.Restart)
    )
    val shape = RoundedCornerShape(28.dp)
    val animatedSaved = moneyAnim(saved)

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2470), Color(0xFF2A3DBA))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.05f))), shape)
    ) {
        val trackTop = 78.dp
        val trackBottom = maxHeight - 54.dp
        val trackH = trackBottom - trackTop
        val boxW = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tb = trackBottom.toPx()
            val th = trackH.toPx()
            val surface = tb - level.value * th
            val amp = 5.dp.toPx()
            val path = Path()
            path.moveTo(0f, h)
            path.lineTo(0f, surface)
            var x = 0f
            while (x <= w) {
                path.lineTo(x, surface + amp * sin(x / w * 4f * Math.PI.toFloat() + phase))
                x += 6f
            }
            path.lineTo(w, h)
            path.close()
            drawPath(path, Brush.verticalGradient(listOf(Color(0xFF4F7BFF), Color(0xFF2B45D6)), startY = surface - amp, endY = h))
            for (p in listOf(0.25f, 0.5f, 0.75f)) {
                val y = tb - p * th
                val reached = level.value >= p
                drawLine(
                    Color.White.copy(alpha = if (reached) 0.95f else 0.35f),
                    Offset(w - 100.dp.toPx(), y),
                    Offset(w - 66.dp.toPx(), y),
                    strokeWidth = (if (reached) 2.5f else 1.5f).dp.toPx()
                )
            }
            drawLine(Color.White, Offset(w - 124.dp.toPx(), surface), Offset(w - 66.dp.toPx(), surface), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            val bubbles = listOf(0.12f to 0.45f, 0.3f to 0.75f, 0.52f to 0.35f, 0.7f to 0.8f, 0.2f to 0.9f)
            for (b in bubbles) {
                val by = surface + (h - surface) * b.second
                if (by > surface + amp) drawCircle(Color.White.copy(alpha = 0.22f), 3.dp.toPx(), Offset(w * b.first, by))
            }
        }
        for (p in listOf(0.75f, 0.5f, 0.25f)) {
            val reached = frac >= p
            Text(
                (p * 100).roundToInt().toString() + "%",
                color = Color.White.copy(alpha = if (reached) 1f else 0.55f),
                fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-16).dp, y = trackBottom - trackH * p - 9.dp)
            )
        }
        Box(
            Modifier
                .offset {
                    IntOffset(
                        (boxW - 172.dp).roundToPx(),
                        (trackBottom.toPx() - level.value * trackH.toPx() - 13.dp.toPx()).toInt()
                    )
                }
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text((level.value * 100).roundToInt().toString() + "%", color = Color(0xFF1B2470), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LIcon(R.drawable.lucide_target, Color.White, 20.dp)
                Spacer(Modifier.width(8.dp))
                Text("Saved so far", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFD7F7B5))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(pct.toString() + "% there", color = Color(0xFF16401F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(animatedSaved, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("of " + fmt(target), color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Green)
            )
            Spacer(Modifier.width(8.dp))
            Text(fmt((target - saved).coerceAtLeast(0.0)) + " to go", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, fontFamily = Righteous)
        }
    }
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
/** One compact overview card with a small coloured icon. */
@Composable
private fun PlanStat(icon: Int, tint: Color, label: String, value: String, note: String, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(tint.copy(alpha = 0.13f))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LIcon(icon, tint, 16.dp)
            Spacer(Modifier.width(6.dp))
            Text(label, color = pal.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(6.dp))
        FitText(value, color = tint, fontSize = 20, fontWeight = FontWeight.Bold, fontFamily = Righteous)
        Text(if (note.isEmpty()) " " else note, color = pal.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A tappable entry for one of the planning features. */
@Composable
private fun PlanEntry(icon: Int, tint: Color, title: String, line: String, pill: String?, onClick: () -> Unit) {
    val pal = LocalPal.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .tap { onClick() }
            .glass(26.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(SquircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            LIcon(icon, tint, 24.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(line, color = pal.muted, fontSize = 12.sp)
            if (pill != null) {
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Red.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(pill, color = Red, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, softWrap = false)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        LIcon(R.drawable.lucide_chevron_right, pal.muted, 20.dp)
    }
}

/** The top of Planning: goals, what you owe and what you are owed, all from real records. */
@Composable
fun PlanningOverview(d: AppData) {
    val pal = LocalPal.current
    val saved = d.goals.sumOf { it.saved }
    val target = d.goals.sumOf { it.target }
    val frac = if (target > 0) (saved / target).toFloat().coerceIn(0f, 1f) else 0f
    val active = d.goals.count { it.saved < it.target }
    val splitOwed = d.friends.map { balanceWith(d, it.id) }.filter { it > 0 }.sum()
    val splitOwe = d.friends.map { -balanceWith(d, it.id) }.filter { it > 0 }.sum()
    val debtOwe = debtOutstanding(d, "borrowed")
    val debtOwed = debtOutstanding(d, "lent")
    val shared = d.splits.filter { !it.settle }.sumOf { it.amount }
    fun note(debt: Double, split: Double): String {
        val parts = ArrayList<String>()
        if (debt > 0.005) parts.add("Debts " + formatMoney(debt, currencyOf(d.prefs.currency)))
        if (split > 0.005) parts.add("Splits " + formatMoney(split, currencyOf(d.prefs.currency)))
        return parts.joinToString("  •  ")
    }
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp, tint = Purple.copy(alpha = 0.18f))
                .padding(18.dp)
        ) {
            Text("Savings and goals", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            if (d.goals.isEmpty()) {
                Text("No goals yet", color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    FitText(fmt(saved), color = pal.text, fontSize = 26, fontWeight = FontWeight.Bold, fontFamily = Righteous, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Text("of " + fmt(target), color = pal.muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp), maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(10.dp))
                ProgressBar(frac, Purple, height = 10.dp)
                Spacer(Modifier.height(6.dp))
                Text(active.toString() + (if (active == 1) " active goal" else " active goals") + "  •  " + "%.0f".format(frac * 100f) + "% saved", color = pal.muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlanStat(R.drawable.lucide_arrow_up_right, Red, "You owe", fmt(debtOwe + splitOwe), note(debtOwe, splitOwe), Modifier.weight(1f))
            PlanStat(R.drawable.lucide_arrow_down_left, Green, "Owed to you", fmt(debtOwed + splitOwed), note(debtOwed, splitOwed), Modifier.weight(1f))
        }
        if (shared > 0.005) {
            Spacer(Modifier.height(8.dp))
            Text("Shared expenses so far: " + fmt(shared), color = pal.muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun PlanningScreen(d: AppData, nav: Nav, seg: Int, onSeg: (Int) -> Unit) {
    AnimatedContent(
        targetState = seg,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val forward = targetState != 0
            if (forward) {
                (slideInHorizontally(tween(300)) { (it * 0.2f).toInt() } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(300)) { -(it * 0.2f).toInt() } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(300)) { -(it * 0.2f).toInt() } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(300)) { (it * 0.2f).toInt() } + fadeOut(tween(180)))
            }
        }
    ) { s ->
        when (s) {
            1 -> Page("Savings and goals", onBack = { onSeg(0) }) { GoalsBody(d, nav) }
            2 -> Page("Split", onBack = { onSeg(0) }) { SplitsBody(d, nav) }
            3 -> DebtsScreen(d, nav) { onSeg(0) }
            4 -> Page("Budgets", onBack = { onSeg(0) }) { BudgetsPane(d, 0, nav) }
            else -> {
                val active = d.goals.count { it.saved < it.target }
                val owed = d.friends.map { balanceWith(d, it.id) }.filter { it > 0 }.sum()
                val owe = d.friends.map { -balanceWith(d, it.id) }.filter { it > 0 }.sum()
                val now = System.currentTimeMillis()
                val overdue = d.debts.count { debtStatus(it, now) == "Overdue" }
                Page("Planning") {
                    PlanningOverview(d)
                    Spacer(Modifier.height(20.dp))
                    PlanEntry(
                        R.drawable.lucide_target, Purple, "Savings and goals",
                        active.toString() + " active  •  " + fmt(d.goals.sumOf { it.saved }) + " of " + fmt(d.goals.sumOf { it.target }),
                        null
                    ) { onSeg(1) }
                    PlanEntry(
                        R.drawable.lucide_users, Amber, "Split expenses",
                        "You owe " + fmt(owe) + "  •  Owed " + fmt(owed),
                        null
                    ) { onSeg(2) }
                    PlanEntry(
                        R.drawable.lucide_landmark, Red, "Debt management",
                        "You owe " + fmt(debtOutstanding(d, "borrowed")) + "  •  Owed to you " + fmt(debtOutstanding(d, "lent")),
                        if (overdue > 0) overdue.toString() + " overdue" else null
                    ) { onSeg(3) }
                    Spacer(Modifier.height(4.dp))
                    Text("Also here", color = LocalPal.current.muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                    PlanEntry(R.drawable.lucide_chart_pie, Green, "Budgets", "Monthly limits for your categories", null) { onSeg(4) }
                }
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
            SectionTitle("Money map")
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

/** Colour of a category; a small one with no colour of its own takes its major category's colour. */
fun catColorIn(d: AppData, c: Category): Color {
    if (c.color != 0L) return Color(c.color)
    val parent = d.categories.firstOrNull { it.type == c.type && it.name == c.parent }
    return if (parent != null) catColor(parent) else catColor(c)
}

fun catColor(c: Category): Color =
    if (c.color != 0L) Color(c.color) else chartColors[(c.name.hashCode() and 0x7fffffff) % chartColors.size]

@Composable
fun CategoriesPane(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    var tab by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var editCat by remember { mutableStateOf<Category?>(null) }
    val type = if (tab == 0) "expense" else "income"
    val b = monthBounds(0)
    val list = d.categories.filter { it.type == type }

    Column {
        Segmented(listOf("Expense", "Income"), tab) { tab = it }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (tab == 0) "Expense categories" else "Income categories", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(list.size.toString() + (if (list.size == 1) " category" else " categories"), color = pal.muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        GButton("Add category", Modifier.fillMaxWidth(), R.drawable.lucide_plus, filled = false) { showAdd = true }
        Spacer(Modifier.height(12.dp))
        val ordered = list
            .filter { it.parent.isEmpty() || list.none { p -> p.name == it.parent } }
            .flatMap { m -> listOf(m) + list.filter { it.parent == m.name } }
        var openSet by remember { mutableStateOf(setOf<String>()) }
        list.filter { it.parent.isEmpty() || list.none { p -> p.name == it.parent } }.forEach { m ->
            val isOpenNow = m.name in openSet
            CategoryRowItem(d, nav, m, type, list, b, isOpenNow, { openSet = if (isOpenNow) openSet - m.name else openSet + m.name }) { editCat = it }
            val subs = list.filter { it.parent == m.name }
            if (subs.isNotEmpty()) {
                AnimatedVisibility(
                    visible = isOpenNow,
                    enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    Column {
                        subs.forEach { sc -> CategoryRowItem(d, nav, sc, type, list, b, false, {}) { editCat = it } }
                    }
                }
            }
        }
    }
    if (showAdd) CategoryDialog(d, nav, type, null) { showAdd = false }
    editCat?.let { c -> CategoryDialog(d, nav, c.type, c) { editCat = null } }
}

/** Pop-up for a new category: income or expense, name, icon and colour. */
/** One category line: icon, name, what was spent, an arrow for the ones under it, and delete. */
@Composable
private fun CategoryRowItem(
    d: AppData,
    nav: Nav,
    c: Category,
    type: String,
    list: List<Category>,
    b: Pair<Long, Long>,
    isOpen: Boolean,
    onToggle: () -> Unit,
    onEdit: (Category) -> Unit
) {
    val pal = LocalPal.current
        val isSub = c.parent.isNotEmpty() && list.any { p -> p.name == c.parent }
        val subCount = list.count { it.parent == c.name }
        val total = d.txs.filter { it.type == type && it.category in familyNames(d, c) && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
        val col = catColorIn(d, c)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = if (isSub) 26.dp else 0.dp, bottom = 10.dp)
                .glass(20.dp)
                .noRipple { onEdit(c) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(if (isSub) 38.dp else 46.dp)
                    .clip(SquircleShape)
                    .background(lerp(col, Color.White, 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                LIcon(iconFor(c.icon), col, if (isSub) 18.dp else 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = if (isSub) 14.sp else 15.sp)
                Text(
                    (if (type == "income") "Received " else "Spent ") + fmt(total) + (if (subCount > 0) "  •  " + subCount + " under it" else ""),
                    color = pal.muted,
                    fontSize = 11.sp
                )
            }
            if (subCount > 0) {
                Box(
                    Modifier
                        .tap { onToggle() }
                        .padding(6.dp)
                ) {
                    LIcon(
                        R.drawable.lucide_chevron_down,
                        pal.muted,
                        20.dp,
                        Modifier.graphicsLayer { rotationZ = if (isOpen) 180f else 0f }
                    )
                }
            }
            Box(
                Modifier
                    .tap {
                        if (subCount > 0) {
                            toastErr("Remove the categories under " + c.name + " first")
                        } else if (list.size > 1) {
                            nav.commit(d.copy(categories = d.categories.filter { !(it.type == type && it.name == c.name) }))
                            toastOk("Category deleted")
                        } else {
                            toastErr("Keep at least one category")
                        }
                    }
                    .padding(6.dp)
            ) {
                LIcon(R.drawable.lucide_x, pal.muted, 18.dp)
            }
        }
}

@Composable
fun CategoryDialog(d: AppData, nav: Nav, startType: String, editing: Category?, onClose: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var type by remember { mutableStateOf(startType) }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var icon by remember { mutableStateOf(editing?.icon ?: (if (startType == "income") incomeIconKeys[0] else categoryIconKeys[0])) }
    var color by remember {
        mutableStateOf(
            if (editing == null) accentChoices[0]
            else if (editing.color != 0L) editing.color
            else catColorIn(d, editing).toArgb().toLong() and 0xFFFFFFFFL
        )
    }
    var parent by remember { mutableStateOf("") }
    val keys = if (type == "income") incomeIconKeys else categoryIconKeys
    val majorList = d.categories.filter { it.type == type && it.parent.isEmpty() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .glass(28.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            ToastInline()
            Text(if (editing == null) "New category" else "Edit category", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(16.dp))
            if (editing == null) {
                Text("Type", color = pal.muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("Expense", "Income"), if (type == "income") 1 else 0) {
                    type = if (it == 1) "income" else "expense"
                    icon = if (type == "income") incomeIconKeys[0] else categoryIconKeys[0]
                    parent = ""
                }
                Spacer(Modifier.height(16.dp))
                GField(name, { name = it }, "Category name")
                Spacer(Modifier.height(16.dp))
                Text("Put it under", color = pal.muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Main category", parent.isEmpty()) { parent = "" }
                    majorList.forEach { m ->
                        Chip(
                            m.name,
                            parent == m.name,
                            leading = { LIcon(iconFor(m.icon), if (parent == m.name) Color.White else catColorIn(d, m), 16.dp) }
                        ) {
                            parent = m.name
                            color = catColorIn(d, m).toArgb().toLong() and 0xFFFFFFFFL
                        }
                    }
                }
            } else {
                Text(editing.name, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                if (editing.parent.isNotEmpty()) Text("Under " + editing.parent, color = Purple, fontSize = 12.sp)
                Text("Name stays the same so past transactions keep their category.", color = pal.muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("Icon", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            keys.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { k ->
                        val on = k == icon
                        Box(
                            Modifier
                                .size(44.dp)
                                .tap { icon = k }
                                .clip(CircleShape)
                                .background(if (on) Color(color) else pal.chip),
                            contentAlignment = Alignment.Center
                        ) {
                            LIcon(iconFor(k), if (on) readableOn(Color(color)) else pal.text, 22.dp)
                        }
                    }
                    repeat(6 - row.size) { Spacer(Modifier.size(44.dp)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Colour", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            ColorPicker(color) { color = it }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GButton("Cancel", Modifier.weight(1f), filled = false) { onClose() }
                GButton(if (editing == null) "Add" else "Save", Modifier.weight(1f), R.drawable.lucide_check) {
                    val n = name.trim()
                    if (editing != null) {
                        nav.commit(
                            d.copy(
                                categories = d.categories.map {
                                    if (it.type == editing.type && it.name == editing.name) it.copy(icon = icon, color = color) else it
                                }
                            )
                        )
                        toastOk("Category updated")
                        onClose()
                    } else if (n.isEmpty()) {
                        toastErr("Enter a category name")
                    } else if (d.categories.any { it.type == type && it.name.equals(n, ignoreCase = true) }) {
                        toastErr("That category already exists")
                    } else {
                        nav.commit(d.copy(categories = d.categories + Category(n, icon, 0.0, type, color, parent)))
                        toastOk("Category added")
                        onClose()
                    }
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
    var showCal by remember { mutableStateOf(false) }
    var showAnalysis by remember { mutableStateOf(false) }
    val pal = LocalPal.current
    val bounds = monthBounds(off)
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(bounds.first))
    BackHandler(enabled = showCal || showAnalysis) {
        showCal = false
        showAnalysis = false
    }

    if (showAnalysis) {
        AnalysisScreen(d, nav) { showAnalysis = false }
    } else if (showCal) {
        Page("Calendar", onBack = { showCal = false }) {
            CalendarPane(d)
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 130.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("Here's how you've been spending", color = pal.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(2.dp))
                    FitText("Your Latest Insights", color = pal.text, fontSize = 26, fontFamily = Playfair, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.width(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconCircle(R.drawable.lucide_chart_pie, 38.dp) { showAnalysis = true }
                    IconCircle(R.drawable.lucide_calendar_clock, 38.dp) { showCal = true }
                }
            }
            Spacer(Modifier.height(16.dp))
            InsightsHero(d, off, { off -= 1 }, { if (off < 0) off += 1 })
            Spacer(Modifier.height(16.dp))
            InsightCards(d, off)
            Spacer(Modifier.height(16.dp))
            DailyTrendCard(d.txs)
            Spacer(Modifier.height(16.dp))
            OverviewPane(d, off)
            Spacer(Modifier.height(16.dp))
            Segmented(listOf("Expense", "Income", "Transfer"), seg) { seg = it }
            Spacer(Modifier.height(14.dp))
            AnimatedContent(
                targetState = seg,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) }
            ) { s ->
                when (s) {
                    0 -> ExpenseDashboard(d, off, nav)
                    1 -> IncomeDashboard(d, off, nav)
                    else -> TransferDashboard(d, off, nav)
                }
            }
        }
    }
}

/**
 * The curved spending composition: a thick dark arc holding the category that took the most, and its share;
 * the next biggest categories as round icons on the same curve; the total underneath on the left.
 * Only real spending is shown, so with no data the arc stays empty.
 */
@Composable
fun InsightsHero(d: AppData, off: Int, onPrev: () -> Unit, onNext: () -> Unit) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    val pb = monthBounds(off - 1)
    val monthShort = SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(b.first))
    val period = if (off == 0) "this month" else if (off == -1) "last month" else "in " + SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(b.first))
    val cur = d.txs.filter { it.type == "expense" && it.date >= b.first && it.date < b.second }
    val prev = d.txs.filter { it.type == "expense" && it.date >= pb.first && it.date < pb.second }
    val total = cur.sumOf { it.amount }
    val prevTotal = prev.sumOf { it.amount }
    // main categories that really had spending, biggest first
    val all = cur.groupBy { majorName(d, it.category, "expense") }
        .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.second }
        .take(6)
    val majors = d.categories.filter { c -> c.type == "expense" && (c.parent.isEmpty() || d.categories.none { p -> p.type == "expense" && p.name == c.parent }) }
    var selIdx by remember(off) { mutableStateOf(0) }
    var manual by remember(off) { mutableStateOf(false) }
    val si = selIdx.coerceIn(0, maxOf(all.size - 1, 0))
    val sel = all.getOrNull(si)
    val others = all.indices.filter { it != si }.take(5)
    val selCat = if (sel != null) majors.firstOrNull { it.name == sel.first } else null
    val pct = if (sel != null && total > 0) sel.second / total * 100.0 else 0.0
    // after a category is picked, the big number and the comparison are for that category
    val scoped = manual && sel != null
    val scopeAmount = if (scoped) sel!!.second else total
    val scopePrev = if (scoped) prev.filter { majorName(d, it.category, "expense") == sel!!.first }.sumOf { it.amount } else prevTotal
    val diff = scopeAmount - scopePrev
    val label = if (scoped) sel!!.first + " spending " + period else "Total expenses " + period
    val bandColor = if (pal.dark) Color(0xFF2C2C34) else Color(0xFF1C1C21)
    val circleBg = if (pal.dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f)
    val iconAngles = listOf(-26f, -4f, 19f, 42f, 64f)

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.25f)
    ) {
        val w = maxWidth
        fun ptX(r: Float, deg: Float): Dp = w * (0.583f + r * Math.cos(Math.toRadians(deg.toDouble())).toFloat())
        fun ptY(r: Float, deg: Float): Dp = w * (0.43f + r * Math.sin(Math.toRadians(deg.toDouble())).toFloat())
        val dd = (w * 0.115f).coerceIn(34.dp, 44.dp)

        // 1. the round icons first, so the end of the arc rests on the first one
        others.forEachIndexed { k, idx ->
            val c = majors.firstOrNull { it.name == all[idx].first }
            val col = if (c != null) catColorIn(d, c) else Purple
            Box(
                Modifier
                    .offset(x = ptX(0.31f, iconAngles[k]) - dd / 2, y = ptY(0.31f, iconAngles[k]) - dd / 2)
                    .size(dd)
                    .clip(CircleShape)
                    .background(circleBg)
                    .noRipple {
                        selIdx = idx
                        manual = true
                    },
                contentAlignment = Alignment.Center
            ) {
                LIcon(iconFor(c?.icon ?: "package"), col, dd * 0.5f)
            }
        }

        // 2. the arc: part of a ring, same thickness all along, rounded ends
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    val cx = size.width * 0.583f
                    val cy = size.width * 0.43f
                    val r = size.width * 0.33f
                    drawArc(
                        color = bandColor,
                        startAngle = -106f,
                        sweepAngle = 64f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = size.width * 0.118f, cap = StrokeCap.Round)
                    )
                }
        )

        // 3. inside the arc: the category and its share (nothing at all when there is no spending)
        if (sel != null) {
            Box(
                Modifier
                    .offset(x = ptX(0.33f, -94f) - 20.dp, y = ptY(0.33f, -94f) - 20.dp)
                    .size(40.dp)
                    .noRipple { manual = !manual },
                contentAlignment = Alignment.Center
            ) {
                LIcon(iconFor(selCat?.icon ?: "package"), Color.White, (w * 0.058f).coerceIn(18.dp, 26.dp))
            }
            Box(
                Modifier
                    .offset(x = ptX(0.33f, -64f) - 34.dp, y = ptY(0.33f, -64f) - 12.dp)
                    .size(68.dp, 24.dp)
                    .graphicsLayer { rotationZ = 26f }
                    .noRipple { manual = !manual },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "%.1f".format(pct) + "%",
                    color = Color.White,
                    fontSize = (w.value * 0.046f).coerceIn(13f, 17f).sp,
                    fontFamily = Righteous,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // month, left of the arc (small arrows change the month)
        Row(
            Modifier
                .align(Alignment.TopStart)
                .offset(y = w * 0.045f)
                .width(w * 0.40f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(24.dp).tap { onPrev() }, contentAlignment = Alignment.Center) {
                LIcon(R.drawable.lucide_chevron_left, pal.muted, 16.dp)
            }
            Text(monthShort, color = pal.muted, fontSize = 14.sp, maxLines = 1, softWrap = false)
            Box(Modifier.size(24.dp).then(if (off < 0) Modifier.tap { onNext() } else Modifier), contentAlignment = Alignment.Center) {
                if (off < 0) LIcon(R.drawable.lucide_chevron_right, pal.muted, 16.dp)
            }
        }

        // the summary, left aligned under the month
        Column(
            Modifier
                .align(Alignment.TopStart)
                .offset(y = w * 0.31f)
                .fillMaxWidth(0.56f)
        ) {
            Text(label, color = pal.muted, fontSize = 12.sp, maxLines = 2)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FitText(
                    fmt(scopeAmount),
                    color = pal.text,
                    fontSize = (w.value * 0.105f).toInt().coerceIn(26, 38),
                    fontWeight = FontWeight.Bold,
                    fontFamily = Righteous,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (scopeAmount > 0 || scopePrev > 0) {
                    Spacer(Modifier.width(6.dp))
                    LIcon(if (diff > 0) R.drawable.lucide_trending_up else R.drawable.lucide_trending_down, pal.muted, 16.dp)
                }
            }
            if (scopeAmount > 0 || scopePrev > 0) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, pal.muted.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    FitText(
                        (if (diff > 0.005) "+ " else if (diff < -0.005) "- " else "") + fmt(Math.abs(diff)),
                        color = pal.muted,
                        fontSize = 12
                    )
                }
            }
        }
    }
}





@Composable
private fun InsightCard(title: String, small: String, value: String, pillText: String?, pillColor: Color, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    Column(
        modifier
            .glass(28.dp)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
            LIcon(R.drawable.lucide_trending_up, pal.muted, 18.dp)
        }
        Spacer(Modifier.height(22.dp))
        Text(small, color = pal.muted, fontSize = 12.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FitText(value, color = pal.text, fontSize = 24, fontWeight = FontWeight.Bold, fontFamily = Righteous, modifier = Modifier.weight(1f, fill = false))
            if (pillText != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillColor.copy(alpha = 0.25f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(pillText, color = pillColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/** Available balance, cash flow and financial health, from your real data. */
@Composable
fun InsightCards(d: AppData, off: Int) {
    val b = monthBounds(off)
    val pb = monthBounds(off - 1)
    val inc = sumTx(d.txs, "income", b.first, b.second)
    val exp = sumTx(d.txs, "expense", b.first, b.second)
    val net = inc - exp
    val prevNet = sumTx(d.txs, "income", pb.first, pb.second) - sumTx(d.txs, "expense", pb.first, pb.second)
    val bal = d.accounts.sumOf { balanceOf(d, it) }
    val health = remember(d) { buildHealth(d) }
    val change = if (prevNet != 0.0) ((net - prevNet) / Math.abs(prevNet) * 100).roundToInt() else null
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InsightCard(
                "Cash flow",
                "income minus expense",
                fmt(net),
                if (change != null) (if (change >= 0) "+" else "") + change + "%" else null,
                if ((change ?: 0) >= 0) Green else Red,
                Modifier.weight(1f)
            )
            InsightCard(
                "Health score",
                "out of 100",
                if (health.hasData) health.score.toString() else "-",
                if (health.hasData) health.label else "No data",
                if (!health.hasData) LocalPal.current.muted else if (health.score >= 60) Green else if (health.score >= 40) Amber else Red,
                Modifier.weight(1f)
            )
        }
    }
}

/** The combined picture for the month: income, expenses, transfers and net cash flow. */
@Composable
fun OverviewPane(d: AppData, off: Int) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    val inc = sumTx(d.txs, "income", b.first, b.second)
    val exp = sumTx(d.txs, "expense", b.first, b.second)
    val trf = sumTx(d.txs, "transfer", b.first, b.second)
    val net = inc - exp
    val labels = mutableListOf<String>()
    val incs = mutableListOf<Double>()
    val exps = mutableListOf<Double>()
    for (o in (off - 5)..off) {
        val mb = monthBounds(o)
        labels.add(SimpleDateFormat("MMM", Locale.getDefault()).format(Date(mb.first)))
        incs.add(sumTx(d.txs, "income", mb.first, mb.second))
        exps.add(sumTx(d.txs, "expense", mb.first, mb.second))
    }
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(PurpleDeep, Purple, PurpleLight)))
                .padding(20.dp)
        ) {
            Text("Net cash flow", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            FitText(
                (if (net > 0) "+" else "") + fmt(net),
                color = Color.White,
                fontSize = 34,
                fontWeight = FontWeight.Bold,
                fontFamily = Righteous
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(10.dp)
                ) {
                    Text("Income", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    FitText(fmt(inc), color = Color.White, fontSize = 15, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(10.dp)
                ) {
                    Text("Expense", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    FitText(fmt(exp), color = Color.White, fontSize = 15, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Transfers", fmt(trf), Modifier.weight(1f), Purple)
        }
        Spacer(Modifier.height(6.dp))
        Text("Transfers move money between your accounts, so they are not counted as income or expense.", color = pal.muted, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("6 months")
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(Green, "Income", "")
                LegendDot(Red, "Expense", "")
            }
            Spacer(Modifier.height(10.dp))
            FlowBars(labels, incs, exps)
        }
    }
}

private fun weekStartOf(now: Long): Long {
    val c = Calendar.getInstance()
    c.firstDayOfWeek = Calendar.MONDAY
    c.timeInMillis = now
    c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    return dayStart(c.timeInMillis)
}

/** Today, this week and this month for one kind of transaction. */
@Composable
fun PeriodTiles(d: AppData, type: String, color: Color) {
    val now = System.currentTimeMillis()
    val t0 = dayStart(now)
    val w0 = weekStartOf(now)
    val m = monthBounds(0)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("Today", fmt(sumTx(d.txs, type, t0, t0 + DAY_MS)), Modifier.weight(1f), color)
        StatTile("This week", fmt(sumTx(d.txs, type, w0, w0 + 7 * DAY_MS)), Modifier.weight(1f), color)
        StatTile("This month", fmt(sumTx(d.txs, type, m.first, m.second)), Modifier.weight(1f), color)
    }
}

/** Six months of one kind of transaction as horizontal bars. */
@Composable
fun TrendCard(d: AppData, type: String, color: Color, title: String) {
    val pal = LocalPal.current
    val labels = mutableListOf<String>()
    val values = mutableListOf<Double>()
    for (o in -5..0) {
        val mb = monthBounds(o)
        labels.add(SimpleDateFormat("MMM", Locale.getDefault()).format(Date(mb.first)))
        values.add(sumTx(d.txs, type, mb.first, mb.second))
    }
    val maxV = maxOf(values.maxOrNull() ?: 0.0, 1.0)
    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(18.dp)
    ) {
        SectionTitle(title)
        Spacer(Modifier.height(8.dp))
        labels.forEachIndexed { i, l ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(l, color = pal.muted, fontSize = 12.sp, modifier = Modifier.width(36.dp))
                ProgressBar((values[i] / maxV).toFloat(), color, Modifier.weight(1f), 10.dp)
                Spacer(Modifier.width(10.dp))
                Text(fmt(values[i]), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, fontFamily = Righteous)
            }
        }
    }
}

/** The month's transactions of one kind, newest first. */
@Composable
fun HistoryCard(d: AppData, type: String, off: Int, nav: Nav, empty: String) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    val list = d.txs.filter { it.type == type && it.date >= b.first && it.date < b.second }.sortedByDescending { it.date }
    Column(
        Modifier
            .fillMaxWidth()
            .glass(28.dp)
            .padding(18.dp)
    ) {
        SectionTitle("History", if (list.size > 6) "View all" else null) { nav.openHistory() }
        Spacer(Modifier.height(6.dp))
        if (list.isEmpty()) Text(empty, color = pal.muted)
        list.take(6).forEach { t ->
            CompactTxRow(d, t) { nav.openTx(t.type, t) }
        }
    }
}

@Composable
fun ExpenseDashboard(d: AppData, off: Int, nav: Nav) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    Column {
        SpendingPane(d, off)
        Spacer(Modifier.height(16.dp))
        PeriodTiles(d, "expense", Red)
        Spacer(Modifier.height(16.dp))
        TrendCard(d, "expense", Red, "Spending trend")
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Budget check")
            Spacer(Modifier.height(6.dp))
            val budgeted = d.categories.filter { it.type == "expense" && it.budget > 0 }
            if (budgeted.isEmpty()) Text("Set a monthly limit for a category in Planning to compare it here.", color = pal.muted, fontSize = 13.sp)
            budgeted.forEach { c ->
                val spent = sumTx(d.txs.filter { it.category in familyNames(d, c) }, "expense", b.first, b.second)
                val frac = (spent / c.budget).toFloat()
                val barColor = if (frac >= 1f) Red else if (frac >= 0.8f) Amber else Green
                Column(Modifier.padding(vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.name, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                        Text(fmt(spent) + " / " + fmt(c.budget), color = pal.muted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar(frac, barColor, height = 8.dp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        HistoryCard(d, "expense", off, nav, "No expenses in this month.")
    }
}

@Composable
fun IncomeDashboard(d: AppData, off: Int, nav: Nav) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    val cur = d.txs.filter { it.type == "income" && it.date >= b.first && it.date < b.second }
    val total = cur.sumOf { it.amount }
    val bySource = cur.groupBy { it.category }.map { Pair(it.key, it.value.sumOf { t -> t.amount }) }.sortedByDescending { it.second }
    val cal = Calendar.getInstance()
    cal.timeInMillis = b.first
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysElapsed = if (off == 0) Calendar.getInstance().get(Calendar.DAY_OF_MONTH) else daysInMonth
    val maxV = maxOf(bySource.firstOrNull()?.second ?: 0.0, 1.0)
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp, tint = Green.copy(alpha = 0.18f))
                .padding(20.dp)
        ) {
            Text("Total income", color = pal.muted, fontSize = 13.sp)
            Text(moneyAnim(total), color = pal.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, fontFamily = Righteous)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("A day on average", fmt(total / daysElapsed.coerceAtLeast(1)), Modifier.weight(1f))
            StatTile("Main source", bySource.firstOrNull()?.first ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Sources")
            Spacer(Modifier.height(8.dp))
            if (bySource.isEmpty()) Text("No income in this month.", color = pal.muted)
            bySource.forEachIndexed { i, p ->
                val catIcon = d.categories.firstOrNull { it.name == p.first }?.icon ?: "package"
                Column(Modifier.padding(vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            LIcon(iconFor(catIcon), Green, 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(p.first, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Text(fmt(p.second), color = pal.text, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar((p.second / maxV).toFloat(), chartColors[i % chartColors.size], height = 8.dp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        PeriodTiles(d, "income", Green)
        Spacer(Modifier.height(16.dp))
        TrendCard(d, "income", Green, "Income trend")
        Spacer(Modifier.height(16.dp))
        HistoryCard(d, "income", off, nav, "No income in this month.")
    }
}

@Composable
fun TransferDashboard(d: AppData, off: Int, nav: Nav) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    val cur = d.txs.filter { it.type == "transfer" && it.date >= b.first && it.date < b.second }
    val total = cur.sumOf { it.amount }
    val routes = cur.groupBy { Pair(it.accountId, it.toAccountId) }
        .map { e -> Triple(e.key, e.value.size, e.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.third }
    fun nameOf(id: Long): String = d.accounts.firstOrNull { it.id == id }?.name ?: "Removed account"
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp, tint = Purple.copy(alpha = 0.22f))
                .padding(20.dp)
        ) {
            Text("Total transferred", color = pal.muted, fontSize = 13.sp)
            Text(moneyAnim(total), color = pal.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, fontFamily = Righteous)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Transfers", cur.size.toString(), Modifier.weight(1f))
            StatTile("Biggest", fmt(cur.maxOfOrNull { it.amount } ?: 0.0), Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(18.dp)
        ) {
            SectionTitle("Routes")
            Spacer(Modifier.height(8.dp))
            if (routes.isEmpty()) Text("No transfers in this month.", color = pal.muted)
            routes.forEach { r ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(nameOf(r.first.first) + " to " + nameOf(r.first.second), color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(r.second.toString() + " transfer" + (if (r.second == 1) "" else "s"), color = pal.muted, fontSize = 11.sp)
                    }
                    Text(fmt(r.third), color = Purple, fontWeight = FontWeight.Bold, fontFamily = Righteous)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        PeriodTiles(d, "transfer", Purple)
        Spacer(Modifier.height(16.dp))
        TrendCard(d, "transfer", Purple, "Transfer activity")
        Spacer(Modifier.height(16.dp))
        HistoryCard(d, "transfer", off, nav, "No transfers in this month.")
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
            Text(moneyAnim(spent), color = pal.text, fontSize = 34.sp, fontWeight = FontWeight.Bold, fontFamily = Righteous)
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
                        Text(fmt(p.second), color = pal.text, fontWeight = FontWeight.Bold, fontFamily = Righteous)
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
            SectionTitle("Top spends")
            Spacer(Modifier.height(6.dp))
            if (top.isEmpty()) Text("Nothing yet.", color = pal.muted)
            top.forEachIndexed { i, t ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text((i + 1).toString(), color = pal.muted, modifier = Modifier.width(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.first, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(t.second.toString() + " payment" + (if (t.second == 1) "" else "s"), color = pal.muted, fontSize = 11.sp)
                    }
                    Text(fmt(t.third), color = pal.text, fontWeight = FontWeight.Bold, fontFamily = Righteous)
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
            SectionTitle("6 months")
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
private fun BudgetBar(frac: Float, color: Color) {
    val pal = LocalPal.current
    val anim by animateFloatAsState(targetValue = frac.coerceIn(0f, 1f), animationSpec = tween(600), label = "budgetBar")
    Box(
        Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(50))
            .background(pal.chip)
    ) {
        Box(
            Modifier
                .fillMaxWidth(anim)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color)))
        )
    }
}

@Composable
fun BudgetsPane(d: AppData, off: Int, nav: Nav) {
    val pal = LocalPal.current
    val b = monthBounds(off)
    var editing by remember { mutableStateOf<Category?>(null) }
    var text by remember { mutableStateOf("") }
    val majors = d.categories.filter { it.type == "expense" && (it.parent.isEmpty() || d.categories.none { p -> p.type == "expense" && p.name == it.parent }) }
    fun spentOf(c: Category): Double {
        val fam = familyNames(d, c)
        return d.txs.filter { it.type == "expense" && it.category in fam && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
    }
    val budgeted = majors.filter { it.budget > 0 }
    val totalBudget = budgeted.sumOf { it.budget }
    val totalSpent = budgeted.sumOf { spentOf(it) }
    val left = totalBudget - totalSpent
    val cal = Calendar.getInstance()
    val daysLeft = if (off == 0) maxOf(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH) - cal.get(Calendar.DAY_OF_MONTH) + 1) else 0

    Column {
        // overall card
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp, tint = Purple.copy(alpha = 0.2f))
                .padding(20.dp)
        ) {
            Text(if (left >= 0) "Left to spend" else "Over budget by", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            FitText(
                if (totalBudget > 0) fmt(Math.abs(left)) else "No limits yet",
                color = if (left >= 0) pal.text else Red,
                fontSize = 32,
                fontWeight = FontWeight.Bold,
                fontFamily = Righteous
            )
            if (totalBudget > 0) {
                Spacer(Modifier.height(12.dp))
                BudgetBar((totalSpent / totalBudget).toFloat(), if (totalSpent > totalBudget) Red else if (totalSpent >= totalBudget * 0.8) Amber else Green)
                Spacer(Modifier.height(8.dp))
                Text(fmt(totalSpent) + " of " + fmt(totalBudget) + " spent", color = pal.muted, fontSize = 12.sp)
                if (daysLeft > 0 && left > 0) Text("About " + fmt(left / daysLeft) + " a day for " + daysLeft + " more days", color = pal.muted, fontSize = 12.sp)
            } else {
                Spacer(Modifier.height(6.dp))
                Text("Tap a category below to set its monthly limit.", color = pal.muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(14.dp))

        majors.forEach { c ->
            val spent = spentOf(c)
            val frac = if (c.budget > 0) (spent / c.budget).toFloat() else 0f
            val status = if (frac >= 1f) Red else if (frac >= 0.8f) Amber else Green
            val col = catColorIn(d, c)
            val remaining = c.budget - spent
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .tap {
                        editing = c
                        text = if (c.budget > 0) numText(c.budget) else ""
                    }
                    .glass(26.dp)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(SquircleShape)
                            .background(lerp(col, Color.White, 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(iconFor(c.icon), col, 24.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (c.budget > 0) fmt(spent) + " of " + fmt(c.budget) else fmt(spent) + " spent, no limit",
                            color = pal.muted,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background((if (c.budget > 0) status else Purple).copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (c.budget > 0) "%.0f".format(frac * 100f) + "%" else "Set limit",
                            color = if (c.budget > 0) status else Purple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFamily = if (c.budget > 0) Righteous else null,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (c.budget > 0) {
                    Spacer(Modifier.height(14.dp))
                    BudgetBar(frac, status)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (remaining < 0) "Over by " + fmt(-remaining) else fmt(remaining) + " left",
                            color = if (remaining < 0) Red else pal.text,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (daysLeft > 0 && remaining > 0) {
                            Text(fmt(remaining / daysLeft) + " a day", color = pal.muted, fontSize = 12.sp)
                        }
                    }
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
                Text("Monthly limit. Includes the categories under it. Leave empty to remove it.", color = pal.muted, fontSize = 13.sp)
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
    var clearStep by remember { mutableStateOf(0) }
    var typedDelete by remember { mutableStateOf("") }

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
                        .border(2.dp, Purple, CircleShape)
                        .clip(CircleShape)
                        .background(Purple.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarImage(d.prefs.avatar, 64.dp)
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
                            .then(if (on) Modifier.border(2.dp, Purple, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarImage(k, 46.dp)
                    }
                }
            }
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

        Column(
            Modifier
                .fillMaxWidth()
                .glass(24.dp)
                .padding(16.dp)
        ) {
            SectionTitle("General")
            Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .tap { nav.openCurrency() }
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
                LIcon(currencyIconFor(cur.code), Purple, 22.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Currency", color = pal.muted, fontSize = 12.sp)
                Text(cur.name + " (" + cur.code + ")", color = pal.text, fontWeight = FontWeight.SemiBold)
            }
            LIcon(R.drawable.lucide_chevron_right, pal.muted, 20.dp)
        }
        Spacer(Modifier.height(16.dp))

        }
        Spacer(Modifier.height(16.dp))

        FeedbackSettingsCard()
        Spacer(Modifier.height(16.dp))

        NotificationSettingsCard()
        Spacer(Modifier.height(16.dp))

        UpdateCard()
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .tap { clearStep = 1 }
                .glass(24.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LIcon(R.drawable.lucide_trash_2, Red, 20.dp)
            Spacer(Modifier.width(12.dp))
            Text("Clear all data", color = Red, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
        Text("Dr. Wallet v" + BuildConfigVersion.name(ctx), color = pal.muted, fontSize = 12.sp)
        Text("Your data stays on this phone.", color = pal.muted, fontSize = 12.sp)
    }

    if (clearStep == 1) {
        AppDialog("Clear all data?", { clearStep = 0 }, "Continue", { clearStep = 2 }) {
            Text("This removes your cards, transactions, goals, bills, splits and categories. Your name, photo, currency and theme stay.", color = pal.muted)
        }
    }
    if (clearStep == 2) {
        AppDialog("Are you really sure?", { clearStep = 0 }, "Yes, continue", {
            typedDelete = ""
            clearStep = 3
        }) {
            Text("Everything will be erased from this phone. There is no backup and it cannot be undone.", color = pal.muted)
        }
    }
    if (clearStep == 3) {
        AppDialog("Last step", { clearStep = 0 }, "Delete everything", {
            if (typedDelete.trim() == "DELETE") {
                ctx.getSharedPreferences("drwallet_learned", Context.MODE_PRIVATE).edit().clear().apply()
                NotifLog.clear(ctx)
                nav.commit(defaultData().copy(prefs = d.prefs))
                clearStep = 0
                toastOk("All data cleared")
            } else {
                toastErr("Type DELETE to continue")
            }
        }) {
            Column {
                Text("Type DELETE in capital letters to confirm.", color = pal.muted)
                Spacer(Modifier.height(10.dp))
                GField(typedDelete, { typedDelete = it }, "Type DELETE")
            }
        }
    }
}

// =====================================================
// Home building blocks
// =====================================================
@Composable
fun BalanceHeader(total: Double, hide: Boolean, cur: Currency, onEye: () -> Unit, onCurrency: () -> Unit) {
    val shown = moneyAnim(total)
    val whole = if (shown.contains(".")) shown.substringBeforeLast(".") else shown
    val dec = if (shown.contains(".")) "." + shown.substringAfterLast(".") else ""
    val soft = Color.White.copy(alpha = 0.6f)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Total Balance", color = soft, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.tap(onEye)) {
                LIcon(if (hide) R.drawable.lucide_eye_off else R.drawable.lucide_eye, soft, 18.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (hide) {
                Text(cur.symbol.trim() + "••••••", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            } else {
                var balScale by remember(whole, dec) { mutableStateOf(1f) }
                Text(
                    buildAnnotatedString {
                        append(whole)
                        withStyle(SpanStyle(color = soft)) { append(dec) }
                    },
                    color = Color.White,
                    fontSize = (36 * balScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = Righteous,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { if (it.hasVisualOverflow && balScale > 0.45f) balScale *= 0.92f },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
fun IncomeExpenseTabs(sel: Int, income: String, expense: String, onSel: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MoneyTile("Income", income, R.drawable.lucide_arrow_down_left, Green, sel == 0, Modifier.weight(1f)) { onSel(0) }
        MoneyTile("Expense", expense, R.drawable.lucide_arrow_up_right, Red, sel == 1, Modifier.weight(1f)) { onSel(1) }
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
    val a by animateFloatAsState(targetValue = if (selected) 1f else 0f, animationSpec = tween(250))
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .tap(onClick)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f + 0.10f * a))
            .border(1.dp, Color.White.copy(alpha = 0.16f + 0.5f * a), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                LIcon(icon, tint, 16.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        }
        Spacer(Modifier.height(5.dp))
        FitText(value, color = Color.White, fontSize = 20, fontWeight = FontWeight.ExtraBold, fontFamily = Righteous)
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
                        Text(if (hide) DOTS else fmt(balanceOf(d, acc)), color = fg, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1, fontFamily = Righteous)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Spent this month", color = fg.copy(alpha = 0.8f), fontSize = 11.sp)
                        Text(if (hide) DOTS else fmt(spent), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = Righteous)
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
    val ctx = LocalContext.current
    var log by remember { mutableStateOf(NotifLog.all(ctx)) }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .glass(28.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text("Notifications", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(12.dp))
            if (alerts.isEmpty() && log.isEmpty()) Text("You are all caught up.", color = pal.muted)
            if (alerts.isNotEmpty()) {
                Text("Needs attention", color = pal.muted, fontSize = 12.sp)
                alerts.forEach { a ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Red)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(a, color = pal.text, fontSize = 14.sp)
                    }
                }
            }
            if (log.isNotEmpty()) {
                if (alerts.isNotEmpty()) Spacer(Modifier.height(12.dp))
                Text("Reminders sent", color = pal.muted, fontSize = 12.sp)
                log.forEach { n ->
                    Column(Modifier.padding(vertical = 7.dp)) {
                        Text(n.title, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(n.text, color = pal.muted, fontSize = 13.sp)
                        Text(
                            SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(n.time)),
                            color = pal.muted.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (log.isNotEmpty()) {
                GButton("Clear reminders", Modifier.fillMaxWidth(), filled = false) {
                    NotifLog.clear(ctx)
                    log = emptyList()
                }
                Spacer(Modifier.height(8.dp))
            }
            GButton("Close", Modifier.fillMaxWidth()) { onClose() }
        }
    }
}

/** Add expense or income as a floating card. Amount comes from the in-app keypad, so no phone keyboard opens. */
@Composable
fun QuickTxSheet(d: AppData, nav: Nav, type: String, onClose: () -> Unit) {
    val pal = LocalPal.current
    val view = LocalView.current
    val income = type == "income"
    val cats = d.categories.filter { it.type == type }
    var amount by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(cats.firstOrNull()?.name ?: "") }
    var accId by remember { mutableStateOf(d.accounts.first().id) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .glass(28.dp)
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            ToastInline()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (income) "Add income" else "Add expense",
                    color = pal.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                Box(Modifier.size(36.dp).tap(onClose), contentAlignment = Alignment.Center) {
                    LIcon(R.drawable.lucide_x, pal.muted, 20.dp)
                }
            }
            Spacer(Modifier.height(12.dp))
            AmountDisplay(amount)
            Spacer(Modifier.height(12.dp))
            Text("Category", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cats.forEach { c ->
                    Chip(
                        c.name,
                        c.name == cat,
                        leading = { LIcon(iconFor(c.icon), if (c.name == cat) Color.White else Purple, 16.dp) }
                    ) { cat = c.name }
                }
            }
            if (d.accounts.size > 1) {
                Spacer(Modifier.height(12.dp))
                Text(if (income) "Add to" else "Pay from", color = pal.muted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.accounts.forEach { a ->
                        Chip(a.name, a.id == accId, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) { accId = a.id }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            AmountKeypad(amount, { amount = it })
            Spacer(Modifier.height(14.dp))
            GButton("Save", Modifier.fillMaxWidth(), R.drawable.lucide_check) {
                val a = evalExpr(amount)
                if (a != null && a > 0 && cat.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    nav.commit(d.copy(txs = d.txs + Tx(now, type, a, accId, cat, "", now, "")))
                    Feedback.saved(view, type)
                    toastOk(if (income) "Income added" else "Expense added")
                    onClose()
                } else {
                    toastErr("Enter an amount first")
                }
            }
        }
    }
}

// =====================================================
// CARDS & CATEGORY tab
// =====================================================
@Composable
fun CardsScreen(d: AppData, nav: Nav) {
    var seg by remember { mutableStateOf(0) }
    Page("Cards") {
        TopTabs(listOf("Cards", "Category"), seg) { seg = it }
        Spacer(Modifier.height(18.dp))
        AnimatedContent(
            targetState = seg,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) }
        ) { s ->
            if (s == 0) CardSections(d, nav) else CategoriesPane(d, nav)
        }
    }
}

@Composable
fun CardSections(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    val hide = d.prefs.hideBalance
    val b = monthBounds(0)
    val sections = listOf(
        Triple("cash", "Cash", "Add Cash"),
        Triple("debit", "Debit Cards", "Add Card"),
        Triple("credit", "Credit Cards", "Add Card"),
        Triple("upi", "UPI & Wallet Apps", "Add Wallet")
    )
    Column {
        sections.forEach { (kind, title, addLabel) ->
            val list = d.accounts.filter { it.kind == kind }
            val stacked = kind == "debit" || kind == "credit"
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(list.size.toString() + (if (list.size == 1) " account" else " accounts"), color = pal.muted, fontSize = 12.sp)
                }
                if (!stacked) AddPill(addLabel) { nav.openNewAccount(kind) }
            }
            Spacer(Modifier.height(12.dp))
            if (stacked) {
                KindStack(d, kind, list, hide, { nav.openNewAccount(kind) }) { nav.openBank(it) }
            } else if (list.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .glass(24.dp)
                        .padding(18.dp)
                ) {
                    Text("Nothing added yet. Tap " + addLabel + " to start.", color = pal.muted, fontSize = 13.sp)
                }
            } else {
                list.forEach { a ->
                    val inM = d.txs.filter { it.accountId == a.id && it.type == "income" && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
                    val outM = d.txs.filter { it.accountId == a.id && it.type == "expense" && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
                    val caption = if (kind == "cash") fmt(inM) + " in  •  " + fmt(outM) + " out" else fmt(outM) + " spent this month"
                    MiniCard(a, balanceOf(d, a), if (hide) "" else caption, hide, kind == "cash") { nav.openBank(a) }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

/** Compact card for cash and wallets: line 1 is the name and this month, line 2 is the balance. It uses the colour chosen for the account. */
@Composable
fun MiniCard(a: Account, balance: Double, caption: String, hide: Boolean, cash: Boolean, onClick: () -> Unit) {
    val pal = LocalPal.current
    val cur = LocalCur.current
    val shape = RoundedCornerShape(22.dp)
    val c0 = Color(a.color)
    val c = if (pal.dark) lerp(c0, Color.Black, 0.25f) else c0
    val light = c.luminance() > 0.6f
    val fg = if (light) Color(0xFF111111) else Color.White
    val shown = formatMoney(balance, cur)
    val whole = if (shown.contains(".")) shown.substringBeforeLast(".") else shown
    val dec = if (shown.contains(".")) "." + shown.substringAfterLast(".") else ""
    val soft = fg.copy(alpha = 0.65f)
    Column(
        Modifier
            .fillMaxWidth()
            .tap(onClick)
            .clip(shape)
            .background(Brush.linearGradient(listOf(c, lerp(c, Color.Black, if (light) 0.12f else 0.35f))))
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.02f))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f))), shape)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (cash) {
                LIcon(R.drawable.lucide_banknote, fg, 18.dp)
            } else {
                BankBadge(a.name, a.bank, a.color, 22.dp, flat = fg)
            }
            Spacer(Modifier.width(8.dp))
            Text(a.name, color = soft, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(caption, color = soft, fontSize = 11.sp, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        if (hide) {
            Text(cur.symbol.trim() + "••••••", color = fg, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        } else {
            Text(
                buildAnnotatedString {
                    append(whole)
                    withStyle(SpanStyle(color = soft)) { append(dec) }
                },
                color = fg,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

/** One stack for a card type. Tap the front card and the one behind it comes forward. */
@Composable
fun KindStack(
    d: AppData,
    kind: String,
    list: List<Account>,
    hide: Boolean,
    onAdd: () -> Unit,
    onOpen: (Account) -> Unit
) {
    val pal = LocalPal.current
    var idx by remember(kind) { mutableStateOf(0) }
    val sel = if (list.isEmpty()) 0 else idx.coerceIn(0, list.size - 1)
    Column {
        Box {
            AnimatedContent(
                targetState = sel,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.95f)) togetherWith
                        (fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 1.03f))
                }
            ) { i ->
                StackFace(d, kind, list, i, hide, { if (list.size > 1) idx = (i + 1) % list.size else if (list.size == 1) onOpen(list[0]) }, onAdd)
            }
        }
        if (list.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    list.indices.forEach { j ->
                        val dw by animateDpAsState(targetValue = if (j == sel) 18.dp else 6.dp)
                        Box(
                            Modifier
                                .width(dw)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (j == sel) Purple else pal.muted.copy(alpha = 0.4f))
                        )
                    }
                    if (list.size > 1) {
                        Spacer(Modifier.width(6.dp))
                        Text("Tap the card to switch", color = pal.muted, fontSize = 11.sp)
                    }
                }
                Text(
                    "Edit",
                    color = Purple,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.noRipple { onOpen(list[sel]) }
                )
            }
        }
    }
}

/** Dropdown that follows the app theme: rounded, raised, with the chosen option highlighted. */
@Composable
fun ThemedDropdown(options: List<String>, selected: Int, ink: Color, onSelect: (Int) -> Unit) {
    val pal = LocalPal.current
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(targetValue = if (open) 180f else 0f, animationSpec = tween(220))
    val offY = with(LocalDensity.current) { 44.dp.roundToPx() }
    Box {
        Row(
            Modifier
                .tap { open = true }
                .height(36.dp)
                .clip(RoundedCornerShape(50))
                .background(ink.copy(alpha = 0.10f))
                .border(1.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(options[selected], color = ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.graphicsLayer { rotationZ = rot }) {
                LIcon(R.drawable.lucide_chevron_down, ink, 16.dp)
            }
        }
        if (open) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, offY),
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true)
            ) {
                var shown by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { shown = true }
                val t by animateFloatAsState(targetValue = if (shown) 1f else 0f, animationSpec = tween(200, easing = FastOutSlowInEasing))
                Column(
                    Modifier
                        .graphicsLayer {
                            alpha = t
                            scaleX = 0.9f + 0.1f * t
                            scaleY = 0.9f + 0.1f * t
                            transformOrigin = TransformOrigin(1f, 0f)
                        }
                        .shadow(18.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(pal.dialog)
                        .border(1.dp, pal.edgeA, RoundedCornerShape(20.dp))
                        .padding(8.dp)
                        .width(IntrinsicSize.Max)
                ) {
                    options.forEachIndexed { i, o ->
                        val on = i == selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .tap {
                                    onSelect(i)
                                    open = false
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (on) Purple.copy(alpha = 0.16f) else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                o,
                                color = if (on) Purple else pal.text,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (on) {
                                Spacer(Modifier.width(12.dp))
                                LIcon(R.drawable.lucide_check, Purple, 16.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shared inside of a card face: number and badge on top, balance in the middle, card name at the bottom. */
@Composable
fun GlassCardContent(a: Account, fg: Color, balance: Double, hide: Boolean, spent: Double?, reserveNotch: Boolean) {
    val credit = a.kind == "credit"
    val shown = if (credit) (-balance).coerceAtLeast(0.0) else balance
    val m = mask(a)
    val kindWord = if (a.kind == "cash") "CASH" else if (a.kind == "credit") "CREDIT" else if (a.kind == "upi") "UPI" else "DEBIT"
    Column(Modifier.padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (m.isNotEmpty()) m else kindWord, color = fg.copy(alpha = 0.9f), fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
            if (a.expiry.isNotEmpty()) {
                Text("Exp " + a.expiry, color = fg.copy(alpha = 0.85f), fontSize = 12.sp)
                Spacer(Modifier.width(10.dp))
            }
            BankBadge(a.name, a.bank, a.color, 30.dp, flat = fg)
        }
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (credit) "Outstanding" else "Balance", color = fg.copy(alpha = 0.75f), fontSize = 11.sp)
            Text(if (hide) DOTS else fmt(shown), color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1, fontFamily = Righteous)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(if (reserveNotch) 54.dp else 38.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Card Name", color = fg.copy(alpha = 0.7f), fontSize = 11.sp)
                Text(
                    a.name,
                    color = fg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (reserveNotch) Modifier.fillMaxWidth(0.55f) else Modifier
                )
            }
            if (!reserveNotch && spent != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("Spent this month", color = fg.copy(alpha = 0.7f), fontSize = 10.sp)
                    Text(if (hide) DOTS else fmt(spent), color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = Righteous)
                }
            }
        }
    }
}

// =====================================================
// Analytics: monthly transaction calendar
// =====================================================
@Composable
fun DayPill(color: Color, text: String) {
    Text(
        text,
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun CalendarPane(d: AppData) {
    val pal = LocalPal.current
    val cur = LocalCur.current
    val indian = cur.code == "INR"
    val today = dayStart(System.currentTimeMillis())
    var off by remember { mutableStateOf(0) }
    var sel by remember { mutableStateOf(today) }
    val bounds = monthBounds(off)
    val first = bounds.first
    val cal = Calendar.getInstance()
    cal.timeInMillis = first
    val lead = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val rows = (lead + days + 6) / 7
    val monthTx = d.txs.filter { it.date >= bounds.first && it.date < bounds.second }
    val byDay = monthTx.groupBy { Calendar.getInstance().apply { timeInMillis = it.date }.get(Calendar.DAY_OF_MONTH) }
    val title = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(first))
    val spentMonth = monthTx.filter { it.type == "expense" }.sumOf { it.amount }
    val sub = monthTx.size.toString() + (if (monthTx.size == 1) " transaction" else " transactions") + " • " + cur.symbol.trim() + compactAmount(spentMonth, indian) + " spent"
    val selTx = d.txs.filter { dayStart(it.date) == sel }.sortedByDescending { it.date }
    val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .glass(28.dp)
                .padding(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                    Text(sub, color = pal.muted, fontSize = 11.sp, maxLines = 1)
                }
                Box(
                    Modifier
                        .tap {
                            off = 0
                            sel = today
                        }
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, pal.muted.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Today", color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.width(6.dp))
                IconCircle(R.drawable.lucide_chevron_left, 34.dp) {
                    val n = off - 1
                    off = n
                    sel = if (n == 0) today else monthBounds(n).first
                }
                Spacer(Modifier.width(6.dp))
                IconCircle(R.drawable.lucide_chevron_right, 34.dp) {
                    val n = off + 1
                    off = n
                    sel = if (n == 0) today else monthBounds(n).first
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Green))
                    Spacer(Modifier.width(5.dp))
                    Text("Income", color = pal.muted, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Red))
                    Spacer(Modifier.width(5.dp))
                    Text("Expense", color = pal.muted, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Purple))
                    Spacer(Modifier.width(5.dp))
                    Text("Transfer", color = pal.muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                weekdays.forEach { w ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(w, color = pal.muted, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
            for (r in 0 until rows) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for (cIdx in 0 until 7) {
                        val dayNum = r * 7 + cIdx - lead + 1
                        if (dayNum in 1..days) {
                            val dayMs = dayStart(first + (dayNum - 1) * DAY_MS + DAY_MS / 2)
                            val list = byDay[dayNum] ?: emptyList()
                            val inc = list.filter { it.type == "income" }.sumOf { it.amount }
                            val exp = list.filter { it.type == "expense" }.sumOf { it.amount }
                            val trf = list.filter { it.type == "transfer" }.sumOf { it.amount }
                            val isSel = dayMs == sel
                            val isToday = dayMs == today
                            Column(
                                Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .tap { sel = dayMs }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) Purple.copy(alpha = 0.18f) else pal.chip)
                                    .then(if (isSel) Modifier.border(1.5.dp, Purple, RoundedCornerShape(12.dp)) else Modifier)
                                    .padding(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) Purple else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        dayNum.toString(),
                                        color = if (isToday) Color.White else pal.text,
                                        fontWeight = if (isToday || isSel) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (inc > 0) Box(Modifier.size(6.dp).clip(CircleShape).background(Green))
                                    if (exp > 0) Box(Modifier.size(6.dp).clip(CircleShape).background(Red))
                                    if (trf > 0) Box(Modifier.size(6.dp).clip(CircleShape).background(Purple))
                                }
                                if (list.size > 3) {
                                    Spacer(Modifier.height(3.dp))
                                    Box(Modifier.width(14.dp).height(2.dp).clip(RoundedCornerShape(50)).background(pal.muted.copy(alpha = 0.7f)))
                                }
                            }
                        } else {
                            Spacer(
                                Modifier
                                    .weight(1f)
                                    .height(58.dp)
                            )
                        }
                    }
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
            SectionTitle(SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(sel)))
            Spacer(Modifier.height(6.dp))
            if (selTx.isEmpty()) {
                Text("No transactions on this day", color = pal.muted, modifier = Modifier.padding(vertical = 12.dp))
            }
            selTx.forEach { t ->
                val typeLabel = if (t.type == "income") "Income" else if (t.type == "transfer") "Transfer" else "Expense"
                val tint = if (t.type == "income") Green else if (t.type == "transfer") Purple else Red
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(pal.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(txIcon(d, t), tint, 22.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (t.note.isBlank()) t.category else t.note, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row {
                            Text(t.category + " • ", color = pal.muted, fontSize = 11.sp, maxLines = 1)
                            Text(typeLabel, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        (if (t.type == "income") "+" else if (t.type == "expense") "-" else "") + fmt(t.amount),
                        color = tint,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// =====================================================
// Type a transaction, for example "car fuel 100"
// =====================================================
@Composable
fun QuickAddDialog(d: AppData, nav: Nav, onClose: () -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val cur = LocalCur.current
    var text by remember { mutableStateOf("") }
    var accId by remember { mutableStateOf(d.accounts.first().id) }
    var chosenCat by remember { mutableStateOf<String?>(null) }
    val base = parseQuick(text, d)
    val baseType = if (base?.income == true) "income" else "expense"
    val learnedCat = if (base != null) Learned.lookup(ctx, baseType, base.note) else null
    val entry = base?.let { b ->
        val ok = { c: String? -> c != null && d.categories.any { it.type == baseType && it.name == c } }
        val cat = if (ok(chosenCat)) chosenCat!! else if (ok(learnedCat)) learnedCat!! else b.category
        QuickEntry(b.amount, b.note, cat, b.income)
    }
    val acc = d.accounts.firstOrNull { it.id == accId } ?: d.accounts.first()

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .glass(28.dp)
                .padding(20.dp)
        ) {
            ToastInline()
            Text("Quick add", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("For example: car fuel 100", color = pal.muted, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            GField(text, { text = it }, "What did you spend or receive?")
            Spacer(Modifier.height(12.dp))
            if (entry == null) {
                Text(
                    if (text.isBlank()) "Write what it was and the amount." else "Add an amount, for example: car fuel 100",
                    color = pal.muted,
                    fontSize = 12.sp
                )
            } else {
                val cat = d.categories.firstOrNull { it.name == entry.category && it.type == (if (entry.income) "income" else "expense") }
                val tint = if (entry.income) Green else Red
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(pal.chip)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(iconFor(cat?.icon ?: "package"), tint, 22.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.note, color = pal.text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(entry.category + " • " + (if (entry.income) "Income" else "Expense"), color = pal.muted, fontSize = 11.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text((if (entry.income) "+" else "-") + formatMoney(entry.amount, cur), color = tint, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    formatMoney(entry.amount, cur) + (if (entry.income) " will be added to " else " will be deducted from ") + acc.name,
                    color = pal.muted,
                    fontSize = 12.sp
                )
                val unsure = chosenCat == null && learnedCat == null && (entry.category == "Other" || entry.category == "Other Income")
                Spacer(Modifier.height(12.dp))
                Text(
                    if (unsure) "Not sure about the category. Pick one:" else "Category",
                    color = if (unsure) Amber else pal.muted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.categories.filter { it.type == baseType }.forEach { c ->
                        Chip(
                            c.name,
                            c.name == entry.category,
                            leading = { LIcon(iconFor(c.icon), if (c.name == entry.category) Color.White else Purple, 16.dp) }
                        ) { chosenCat = c.name }
                    }
                }
            }
            if (d.accounts.size > 1) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    d.accounts.forEach { a ->
                        Chip(a.name, a.id == accId, leading = { BankBadge(a.name, a.bank, a.color, 22.dp) }) { accId = a.id }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GButton("Cancel", Modifier.weight(1f), filled = false) { onClose() }
                GButton("Add", Modifier.weight(1f), R.drawable.lucide_check) {
                    if (entry != null) {
                        val now = System.currentTimeMillis()
                        val tx = Tx(now, if (entry.income) "income" else "expense", entry.amount, acc.id, entry.category, entry.note, now, "")
                        nav.commit(d.copy(txs = d.txs + tx))
                        Feedback.saved(view, baseType)
                        if (chosenCat != null) Learned.remember(ctx, baseType, entry.note, entry.category)
                        toastOk(entry.note + " " + formatMoney(entry.amount, cur) + (if (entry.income) " added to " else " deducted from ") + acc.name)
                        onClose()
                    } else {
                        toastErr("Add an amount first")
                    }
                }
            }
        }
    }
}


// =====================================================
// Profile: notifications and reminders
// =====================================================
@Composable
private fun NotifRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.SemiBold)
            Text(sub, color = pal.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Purple, checkedThumbColor = Color.White)
        )
    }
}

@Composable
private fun TimeRow(title: String, sub: String, hour: Int, minute: Int, onPick: (Int, Int) -> Unit) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .tap { TimePickerDialog(ctx, { _, h, m -> onPick(h, m) }, hour, minute, false).show() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.SemiBold)
            Text(sub, color = pal.muted, fontSize = 12.sp)
        }
        Text(timeText(hour, minute), color = Purple, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NotificationSettingsCard() {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    var st by remember { mutableStateOf(loadNotif(ctx)) }
    var pending by remember { mutableStateOf<NotifSettings?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        val p = pending
        pending = null
        if (ok && p != null) {
            st = p
            saveNotif(ctx, p)
        } else {
            toastErr("Allow notifications in your phone settings to get reminders")
        }
    }

    fun applyNotif(n: NotifSettings, turningOn: Boolean) {
        if (turningOn && !Reminders.canNotify(ctx)) {
            pending = n
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            st = n
            saveNotif(ctx, n)
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .glass(24.dp)
            .padding(16.dp)
    ) {
        SectionTitle("Notifications")
        Spacer(Modifier.height(4.dp))
        NotifRow("Daily nudge", "A friendly nudge to log your spending", st.daily) { applyNotif(st.copy(daily = it), it) }
        TimeRow("Reminder time", "When the daily reminder arrives", st.hour, st.minute) { h, m ->
            applyNotif(st.copy(hour = h, minute = m), false)
        }
        NotifRow("Smart check-in", "Skip the reminder if you already added something today", st.smart) { applyNotif(st.copy(smart = it), false) }
        NotifRow("Bill reminders", "The day before a bill is due", st.bills) { applyNotif(st.copy(bills = it), it) }
        NotifRow("Due alerts", "On the due day, and once if it is overdue", st.due) { applyNotif(st.copy(due = it), it) }
        NotifRow("Debt reminders", "Repayments and collections that have a due date", st.debts) { applyNotif(st.copy(debts = it), it) }
        TimeRow("Bill reminder time", "When bill notifications arrive", st.billHour, st.billMinute) { h, m ->
            applyNotif(st.copy(billHour = h, billMinute = m), false)
        }
        NotifRow("Weekly recap", "Every Sunday, opens Insights", st.weekly) { applyNotif(st.copy(weekly = it), it) }
        TimeRow("Weekly review time", "When the Sunday review arrives", st.weeklyHour, st.weeklyMinute) { h, m ->
            applyNotif(st.copy(weeklyHour = h, weeklyMinute = m), false)
        }
    }
}


/** Vibration and sound when a transaction is saved. */
@Composable
fun FeedbackSettingsCard() {
    val ctx = LocalContext.current
    var vib by remember { mutableStateOf(Feedback.vibrationOn(ctx)) }
    var snd by remember { mutableStateOf(Feedback.soundOn(ctx)) }
    Column(
        Modifier
            .fillMaxWidth()
            .glass(24.dp)
            .padding(16.dp)
    ) {
        SectionTitle("Feel")
        Spacer(Modifier.height(4.dp))
        NotifRow("Vibration", "A short buzz when you save", vib) {
            vib = it
            Feedback.setVibration(ctx, it)
        }
        NotifRow("Sound", "A soft tone when you save", snd) {
            snd = it
            Feedback.setSound(ctx, it)
        }
    }
}
