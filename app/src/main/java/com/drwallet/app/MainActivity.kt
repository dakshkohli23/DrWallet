package com.drwallet.app

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// =====================================================
// Colours and themes
// =====================================================
val Purple = Color(0xFF8E60FF)
val Red = Color(0xFFFF6B6B)
val Green = Color(0xFF3DDC97)

// Colours for bank cards: purple, yellow, green, coral, blue
val cardColors = listOf(
    Color(0xFF9B40DE), Color(0xFFFFD35C), Color(0xFF3DDC97), Color(0xFFFF6B7A), Color(0xFF4F8CFF)
)

fun cardText(idx: Int): Color = if (idx == 1 || idx == 2) Color(0xFF111111) else Color.White

val chartColors = listOf(
    Purple, Green, Color(0xFFFFD35C), Color(0xFFFF6B7A), Color(0xFF4F8CFF), Color(0xFFFF9F43), Color(0xFFB388FF)
)

class Pal(
    val bg: Color,
    val card: Color,
    val chip: Color,
    val text: Color,
    val muted: Color,
    val dark: Boolean
)

val DarkPal = Pal(Color(0xFF0A0A0A), Color(0xFF1A1A1A), Color(0xFF0A0A0A), Color.White, Color(0xFF9A9A9A), true)
val LightPal = Pal(Color(0xFFEFEFEF), Color.White, Color(0xFFF0F0F0), Color(0xFF111111), Color(0xFF8A8A8A), false)

val LocalPal = compositionLocalOf { DarkPal }
val LocalCur = compositionLocalOf { "₹" }

// =====================================================
// Data
// =====================================================
data class Account(val id: Long, val name: String, val last4: String, val opening: Double, val colorIdx: Int)
data class Category(val name: String, val emoji: String)
data class Tx(
    val id: Long,
    val type: String, // "expense" or "income"
    val amount: Double,
    val accountId: Long,
    val category: String,
    val note: String,
    val date: Long
)
data class UserPrefs(val name: String, val currency: String, val dark: Boolean)
data class AppData(
    val accounts: List<Account>,
    val categories: List<Category>,
    val txs: List<Tx>,
    val prefs: UserPrefs
)

val defaultCategories = listOf(
    Category("Food", "🍔"), Category("Travel", "✈️"), Category("Bills", "🧾"),
    Category("Shopping", "🛍️"), Category("Health", "❤️"), Category("Rent", "🏠"),
    Category("Other", "📦")
)

fun defaultData() = AppData(
    listOf(Account(1L, "Cash", "", 0.0, 0)),
    defaultCategories,
    emptyList(),
    UserPrefs("Friend", "₹", true)
)

fun parseData(o: JSONObject): AppData {
    val accounts = mutableListOf<Account>()
    val a = o.getJSONArray("accounts")
    for (i in 0 until a.length()) {
        val x = a.getJSONObject(i)
        accounts.add(Account(x.getLong("id"), x.getString("name"), x.optString("last4", ""), x.getDouble("opening"), x.getInt("color")))
    }
    val cats = mutableListOf<Category>()
    val c = o.getJSONArray("categories")
    for (i in 0 until c.length()) {
        val x = c.getJSONObject(i)
        cats.add(Category(x.getString("name"), x.getString("emoji")))
    }
    val txs = mutableListOf<Tx>()
    val t = o.getJSONArray("txs")
    for (i in 0 until t.length()) {
        val x = t.getJSONObject(i)
        txs.add(Tx(x.getLong("id"), x.getString("type"), x.getDouble("amount"), x.getLong("account"), x.getString("category"), x.optString("note", ""), x.getLong("date")))
    }
    val p = o.getJSONObject("prefs")
    if (accounts.isEmpty()) accounts.add(Account(1L, "Cash", "", 0.0, 0))
    if (cats.isEmpty()) cats.addAll(defaultCategories)
    return AppData(accounts, cats, txs, UserPrefs(p.getString("name"), p.getString("currency"), p.getBoolean("dark")))
}

fun toJson(d: AppData): JSONObject {
    val o = JSONObject()
    val a = JSONArray()
    for (x in d.accounts) {
        a.put(JSONObject().put("id", x.id).put("name", x.name).put("last4", x.last4).put("opening", x.opening).put("color", x.colorIdx))
    }
    val c = JSONArray()
    for (x in d.categories) {
        c.put(JSONObject().put("name", x.name).put("emoji", x.emoji))
    }
    val t = JSONArray()
    for (x in d.txs) {
        t.put(
            JSONObject().put("id", x.id).put("type", x.type).put("amount", x.amount).put("account", x.accountId)
                .put("category", x.category).put("note", x.note).put("date", x.date)
        )
    }
    o.put("accounts", a)
    o.put("categories", c)
    o.put("txs", t)
    o.put("prefs", JSONObject().put("name", d.prefs.name).put("currency", d.prefs.currency).put("dark", d.prefs.dark))
    return o
}

fun loadData(ctx: Context): AppData {
    val sp = ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE)
    val raw = sp.getString("data_v2", null) ?: return defaultData()
    return try {
        parseData(JSONObject(raw))
    } catch (e: Exception) {
        defaultData()
    }
}

fun saveData(ctx: Context, d: AppData) {
    ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE)
        .edit().putString("data_v2", toJson(d).toString()).apply()
}

// =====================================================
// Helpers
// =====================================================
fun balanceOf(d: AppData, a: Account): Double {
    var b = a.opening
    for (t in d.txs) {
        if (t.accountId == a.id) {
            if (t.type == "income") b += t.amount else b -= t.amount
        }
    }
    return b
}

fun mask(a: Account): String = if (a.last4.isBlank()) "" else "**** **** **** " + a.last4

fun sameMonth(a: Long, b: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH)
}

fun monthBounds(offset: Int): Pair<Long, Long> {
    val c = Calendar.getInstance()
    c.set(Calendar.DAY_OF_MONTH, 1)
    c.add(Calendar.MONTH, offset)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    val start = c.timeInMillis
    c.add(Calendar.MONTH, 1)
    return Pair(start, c.timeInMillis)
}

fun numText(d: Double): String = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

fun validAmount(v: String): Boolean = v.all { it.isDigit() || it == '.' } && v.count { it == '.' } <= 1

@Composable
fun fmt(v: Double): String = LocalCur.current + String.format(Locale.US, "%,.2f", v)

fun txEmoji(d: AppData, t: Tx): String =
    if (t.type == "income") "💰" else (d.categories.firstOrNull { it.name == t.category }?.emoji ?: "📦")

// =====================================================
// Activity
// =====================================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

@Composable
fun SystemBars(pal: Pal) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            window.statusBarColor = pal.bg.toArgb()
            window.navigationBarColor = pal.bg.toArgb()
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !pal.dark
            c.isAppearanceLightNavigationBars = !pal.dark
        }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var data by remember { mutableStateOf(loadData(ctx)) }
    var tab by remember { mutableStateOf(0) }
    var overlay by remember { mutableStateOf("") } // "", "tx", "bank", "history"
    var editTx by remember { mutableStateOf<Tx?>(null) }
    var txType by remember { mutableStateOf("expense") }
    var editAcc by remember { mutableStateOf<Account?>(null) }
    var selAcc by remember { mutableStateOf(0) }

    fun commit(d: AppData) {
        data = d
        saveData(ctx, d)
    }

    val pal = if (data.prefs.dark) DarkPal else LightPal
    val sel = selAcc.coerceIn(0, data.accounts.size - 1)

    BackHandler(enabled = overlay != "") { overlay = "" }
    BackHandler(enabled = overlay == "" && tab != 0) { tab = 0 }

    CompositionLocalProvider(LocalPal provides pal, LocalCur provides data.prefs.currency) {
        val scheme = if (data.prefs.dark) {
            darkColorScheme(primary = Purple, background = pal.bg, surface = pal.card)
        } else {
            lightColorScheme(primary = Purple, background = pal.bg, surface = pal.card)
        }
        MaterialTheme(colorScheme = scheme) {
            SystemBars(pal)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(pal.bg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                when (overlay) {
                    "tx" -> TxScreen(
                        data = data,
                        type = txType,
                        editing = editTx,
                        defaultAcc = data.accounts[sel].id,
                        onSave = { t ->
                            commit(data.copy(txs = data.txs.filter { it.id != t.id } + t))
                            editTx = null
                            overlay = ""
                        },
                        onDelete = { t ->
                            commit(data.copy(txs = data.txs.filter { it.id != t.id }))
                            editTx = null
                            overlay = ""
                        },
                        onBack = {
                            editTx = null
                            overlay = ""
                        }
                    )
                    "bank" -> BankScreen(
                        editing = editAcc,
                        canDelete = data.accounts.size > 1,
                        txCount = data.txs.count { it.accountId == (editAcc?.id ?: -1L) },
                        onSave = { a ->
                            val exists = data.accounts.any { it.id == a.id }
                            val list = if (exists) data.accounts.map { if (it.id == a.id) a else it } else data.accounts + a
                            commit(data.copy(accounts = list))
                            editAcc = null
                            overlay = ""
                        },
                        onDelete = { a ->
                            commit(
                                data.copy(
                                    accounts = data.accounts.filter { it.id != a.id },
                                    txs = data.txs.filter { it.accountId != a.id }
                                )
                            )
                            selAcc = 0
                            editAcc = null
                            overlay = ""
                        },
                        onBack = {
                            editAcc = null
                            overlay = ""
                        }
                    )
                    "history" -> HistoryScreen(
                        data = data,
                        onEdit = { t ->
                            editTx = t
                            txType = t.type
                            overlay = "tx"
                        },
                        onBack = { overlay = "" }
                    )
                    else -> {
                        when (tab) {
                            0 -> HomeScreen(
                                data = data,
                                sel = sel,
                                onCycle = { selAcc = (sel + 1) % data.accounts.size },
                                onAddBank = {
                                    editAcc = null
                                    overlay = "bank"
                                },
                                onNewTx = { type ->
                                    editTx = null
                                    txType = type
                                    overlay = "tx"
                                },
                                onEditTx = { t ->
                                    editTx = t
                                    txType = t.type
                                    overlay = "tx"
                                },
                                onViewAll = { overlay = "history" },
                                onBanks = { tab = 1 },
                                onSettings = { tab = 3 }
                            )
                            1 -> BanksScreen(
                                data = data,
                                onEditBank = { a ->
                                    editAcc = a
                                    overlay = "bank"
                                },
                                onData = { d -> commit(d) }
                            )
                            2 -> DashboardScreen(data)
                            else -> SettingsScreen(
                                data = data,
                                onPrefs = { p -> commit(data.copy(prefs = p)) },
                                onClear = { commit(data.copy(txs = emptyList())) }
                            )
                        }
                        NavPill(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
    }
}

// =====================================================
// Small reusable pieces
// =====================================================
@Composable
fun LIcon(id: Int, tint: Color, size: Dp = 20.dp) {
    Icon(painterResource(id), contentDescription = null, tint = tint, modifier = Modifier.size(size))
}

@Composable
fun RoundBtn(icon: Int, size: Dp = 44.dp, onClick: () -> Unit) {
    val pal = LocalPal.current
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(pal.card)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        LIcon(icon, pal.text, 20.dp)
    }
}

@Composable
fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, icon: Int? = null, onClick: () -> Unit) {
    val pal = LocalPal.current
    val fg = if (selected) Color.White else pal.text
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Purple else pal.card)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                LIcon(icon, fg, 18.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = fg,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TitleText(text: String) {
    Text(text, color = LocalPal.current.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun SectionText(text: String) {
    Text(text, color = LocalPal.current.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun NavPill(tab: Int, onTab: (Int) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val items = listOf(
        R.drawable.lucide_house to "Home",
        R.drawable.lucide_landmark to "Banks",
        R.drawable.lucide_layout_dashboard to "Dashboard",
        R.drawable.lucide_user to "Settings"
    )
    Row(
        modifier
            .padding(bottom = 18.dp)
            .clip(RoundedCornerShape(50))
            .background(if (pal.dark) Color(0xFF1E1E1E) else Color.Black)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, item ->
            val selected = i == tab
            Row(
                Modifier
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Color.White else Color(0xFF2E2E2E))
                    .clickable { onTab(i) }
                    .padding(horizontal = if (selected) 16.dp else 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LIcon(item.first, if (selected) Color.Black else Color.White, 20.dp)
                if (selected) {
                    Spacer(Modifier.width(6.dp))
                    Text(item.second, color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun TxRow(data: AppData, t: Tx, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPal.current
    val title = if (t.note.isBlank()) t.category else t.note
    val whenText = SimpleDateFormat("hh:mm a • d MMMM, yyyy", Locale.getDefault()).format(Date(t.date))
    Row(
        modifier
            .fillMaxWidth()
            .clickable { onClick() }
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
            Text(txEmoji(data, t), fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = pal.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(whenText, color = pal.muted, fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (t.type == "income") {
            Text("+" + fmt(t.amount), color = Green, fontWeight = FontWeight.Bold)
        } else {
            Text("-" + fmt(t.amount), color = pal.text, fontWeight = FontWeight.Bold)
        }
    }
}

// =====================================================
// 1. HOME
// =====================================================
@Composable
fun HomeScreen(
    data: AppData,
    sel: Int,
    onCycle: () -> Unit,
    onAddBank: () -> Unit,
    onNewTx: (String) -> Unit,
    onEditTx: (Tx) -> Unit,
    onViewAll: () -> Unit,
    onBanks: () -> Unit,
    onSettings: () -> Unit
) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val recent = data.txs.sortedByDescending { it.date }.take(5)
    val initial = data.prefs.name.trim().take(1).uppercase().ifEmpty { "D" }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp, 16.dp, 20.dp, 120.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(R.drawable.lucide_menu) { onViewAll() }
            Spacer(Modifier.weight(1f))
            RoundBtn(R.drawable.lucide_bell) { Toast.makeText(ctx, "No new notifications", Toast.LENGTH_SHORT).show() }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Purple)
                    .clickable { onSettings() },
                contentAlignment = Alignment.Center
            ) {
                Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Hello ${data.prefs.name}!", color = pal.text, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Let's save your money.", color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))

        CardStack(data, sel, onCycle, onAddBank)

        Spacer(Modifier.height(18.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ActionItem(R.drawable.lucide_arrow_up_right, "Expense") { onNewTx("expense") }
            ActionItem(R.drawable.lucide_arrow_down_left, "Income") { onNewTx("income") }
            ActionItem(R.drawable.lucide_landmark, "Banks") { onBanks() }
            ActionItem(R.drawable.lucide_history, "History") { onViewAll() }
        }

        Spacer(Modifier.height(18.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Manage Expenses", color = pal.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("View All", color = pal.muted, fontSize = 12.sp, modifier = Modifier.clickable { onViewAll() })
            }
            Spacer(Modifier.height(8.dp))
            if (recent.isEmpty()) {
                Text("No transactions yet. Tap Expense above to add one.", color = pal.muted, modifier = Modifier.padding(vertical = 12.dp))
            }
            for (t in recent) {
                TxRow(data, t) { onEditTx(t) }
            }
        }
    }
}

@Composable
fun ActionItem(icon: Int, label: String, onClick: () -> Unit) {
    val pal = LocalPal.current
    Column(Modifier.clickable { onClick() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(pal.chip),
            contentAlignment = Alignment.Center
        ) {
            LIcon(icon, pal.text, 22.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = pal.text, fontSize = 12.sp)
    }
}

@Composable
fun CardStack(data: AppData, sel: Int, onCycle: () -> Unit, onAddBank: () -> Unit) {
    val pal = LocalPal.current
    val acc = data.accounts[sel]
    val next = if (data.accounts.size > 1) data.accounts[(sel + 1) % data.accounts.size] else null
    val now = System.currentTimeMillis()
    val spent = data.txs.filter { it.accountId == acc.id && it.type == "expense" && sameMonth(it.date, now) }.sumOf { it.amount }
    val color = cardColors[acc.colorIdx % cardColors.size]
    val fg = cardText(acc.colorIdx)

    Box(Modifier.fillMaxWidth()) {
        if (next != null) {
            val nfg = cardText(next.colorIdx)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(cardColors[next.colorIdx % cardColors.size])
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(next.name, color = nfg, fontWeight = FontWeight.SemiBold)
                Text(mask(next), color = nfg, fontSize = 13.sp)
            }
        }
        Box(
            Modifier
                .padding(top = if (next != null) 44.dp else 0.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(color)
                .clickable { onCycle() }
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(acc.name, color = fg, fontWeight = FontWeight.SemiBold)
                    Text(mask(acc), color = fg, fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text("Balance", color = fg.copy(alpha = 0.8f), fontSize = 13.sp)
                        Text(fmt(balanceOf(data, acc)), color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Spent this month", color = fg.copy(alpha = 0.8f), fontSize = 11.sp)
                        Text(fmt(spent), color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Box(Modifier.height(52.dp), contentAlignment = Alignment.CenterStart) {
                    Column {
                        Text("Name", color = fg.copy(alpha = 0.8f), fontSize = 11.sp)
                        Text(data.prefs.name, color = fg, fontWeight = FontWeight.Medium)
                    }
                }
            }
            // "Add Bank" button sitting in a notch at the bottom-right corner
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .background(pal.bg, RoundedCornerShape(topStart = 28.dp))
                    .padding(start = 8.dp, top = 8.dp)
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (pal.dark) Color(0xFF1E1E1E) else Color.Black)
                        .clickable { onAddBank() }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        LIcon(R.drawable.lucide_plus, Color.Black, 20.dp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Add Bank", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.width(6.dp))
                }
            }
        }
    }
}

// =====================================================
// Add / Edit transaction
// =====================================================
@Composable
fun TxScreen(
    data: AppData,
    type: String,
    editing: Tx?,
    defaultAcc: Long,
    onSave: (Tx) -> Unit,
    onDelete: (Tx) -> Unit,
    onBack: () -> Unit
) {
    val pal = LocalPal.current
    val isIncome = (editing?.type ?: type) == "income"
    var amount by remember { mutableStateOf(if (editing != null) numText(editing.amount) else "") }
    var accId by remember { mutableStateOf(editing?.accountId ?: defaultAcc) }
    var category by remember { mutableStateOf(editing?.category ?: (data.categories.firstOrNull()?.name ?: "Other")) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var dayOffset by remember { mutableStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(R.drawable.lucide_arrow_left) { onBack() }
            Spacer(Modifier.width(14.dp))
            val title = if (editing != null) {
                if (isIncome) "Edit income" else "Edit expense"
            } else {
                if (isIncome) "Add income" else "Add expense"
            }
            TitleText(title)
        }

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = { v -> if (validAmount(v)) amount = v },
            label = { Text("Amount (${data.prefs.currency})") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = LocalTextStyle.current.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.fillMaxWidth()
        )

        if (data.accounts.size > 1) {
            Spacer(Modifier.height(20.dp))
            Text("Bank / Card", color = pal.muted)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (a in data.accounts) {
                    Pill(a.name, a.id == accId) { accId = a.id }
                }
            }
        }

        if (!isIncome) {
            Spacer(Modifier.height(20.dp))
            Text("Category", color = pal.muted)
            Spacer(Modifier.height(8.dp))
            for (rowItems in data.categories.chunked(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in rowItems) {
                        Pill(c.emoji + " " + c.name, c.name == category, Modifier.weight(1f)) { category = c.name }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        if (editing == null) {
            Spacer(Modifier.height(12.dp))
            Text("Date", color = pal.muted)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val labels = listOf("Today", "Yesterday", "2 days ago")
                labels.forEachIndexed { i, l ->
                    Pill(l, dayOffset == i, Modifier.weight(1f)) { dayOffset = i }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                val a = amount.toDoubleOrNull()
                if (a != null && a > 0) {
                    val now = System.currentTimeMillis()
                    onSave(
                        Tx(
                            id = editing?.id ?: now,
                            type = if (isIncome) "income" else "expense",
                            amount = a,
                            accountId = accId,
                            category = if (isIncome) "Income" else category,
                            note = note.trim(),
                            date = editing?.date ?: (now - dayOffset * 86400000L)
                        )
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Purple),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("Save", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        if (editing != null) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = { onDelete(editing) }, modifier = Modifier.fillMaxWidth()) {
                Text("Delete", color = Red)
            }
        }
    }
}

// =====================================================
// History (all transactions)
// =====================================================
@Composable
fun HistoryScreen(data: AppData, onEdit: (Tx) -> Unit, onBack: () -> Unit) {
    val pal = LocalPal.current
    var filter by remember { mutableStateOf("all") }
    val list = data.txs.sortedByDescending { it.date }.filter { filter == "all" || it.type == filter }

    Column(Modifier.fillMaxSize().padding(20.dp, 16.dp, 20.dp, 0.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(R.drawable.lucide_arrow_left) { onBack() }
            Spacer(Modifier.width(14.dp))
            TitleText("History")
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("All", filter == "all", Modifier.weight(1f)) { filter = "all" }
            Pill("Expenses", filter == "expense", Modifier.weight(1f)) { filter = "expense" }
            Pill("Income", filter == "income", Modifier.weight(1f)) { filter = "income" }
        }
        Spacer(Modifier.height(16.dp))
        if (list.isEmpty()) {
            Text("Nothing here yet.", color = pal.muted)
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list, key = { it.id }) { t ->
                TxRow(
                    data,
                    t,
                    Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pal.card)
                        .padding(horizontal = 12.dp)
                ) { onEdit(t) }
            }
        }
    }
}

// =====================================================
// 2. BANKS & CATEGORIES
// =====================================================
@Composable
fun BanksScreen(data: AppData, onEditBank: (Account?) -> Unit, onData: (AppData) -> Unit) {
    val pal = LocalPal.current
    var seg by remember { mutableStateOf(0) }
    var emoji by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp, 16.dp, 20.dp, 120.dp)
    ) {
        TitleText("Banks & Categories")
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(pal.card)
                .padding(4.dp)
        ) {
            Pill("Banks", seg == 0, Modifier.weight(1f)) { seg = 0 }
            Pill("Categories", seg == 1, Modifier.weight(1f)) { seg = 1 }
        }
        Spacer(Modifier.height(18.dp))

        if (seg == 0) {
            for (a in data.accounts) {
                val bg = cardColors[a.colorIdx % cardColors.size]
                val fg = cardText(a.colorIdx)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(bg)
                        .clickable { onEditBank(a) }
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(a.name, color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(if (mask(a) == "") "Cash / no card number" else mask(a), color = fg.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                    Text(fmt(balanceOf(data, a)), color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onEditBank(null) },
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LIcon(R.drawable.lucide_plus, Color.White, 20.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Add bank / card", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(4) },
                    label = { Text("Icon") },
                    singleLine = true,
                    modifier = Modifier.width(84.dp)
                )
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("New category") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val n = name.trim()
                    if (n.isNotEmpty() && data.categories.none { it.name.equals(n, ignoreCase = true) }) {
                        val e = emoji.trim().ifEmpty { "📌" }
                        onData(data.copy(categories = data.categories + Category(n, e)))
                        name = ""
                        emoji = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Add category", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
            for (c in data.categories) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pal.card)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(c.emoji, fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(c.name, color = pal.text, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .clickable {
                                if (data.categories.size > 1) {
                                    onData(data.copy(categories = data.categories.filter { it.name != c.name }))
                                }
                            }
                            .padding(8.dp)
                    ) {
                        LIcon(R.drawable.lucide_x, pal.muted, 18.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun BankScreen(
    editing: Account?,
    canDelete: Boolean,
    txCount: Int,
    onSave: (Account) -> Unit,
    onDelete: (Account) -> Unit,
    onBack: () -> Unit
) {
    val pal = LocalPal.current
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var last4 by remember { mutableStateOf(editing?.last4 ?: "") }
    var opening by remember { mutableStateOf(if (editing != null) numText(editing.opening) else "") }
    var colorIdx by remember { mutableStateOf(editing?.colorIdx ?: 0) }
    var confirm by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(R.drawable.lucide_arrow_left) { onBack() }
            Spacer(Modifier.width(14.dp))
            TitleText(if (editing == null) "Add bank / card" else "Edit bank / card")
        }
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Bank or card name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = last4,
            onValueChange = { v -> if (v.all { it.isDigit() } && v.length <= 4) last4 = v },
            label = { Text("Last 4 digits (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = opening,
            onValueChange = { v -> if (validAmount(v)) opening = v },
            label = { Text("Starting balance") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(20.dp))
        Text("Card colour", color = pal.muted)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            cardColors.forEachIndexed { i, c ->
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c)
                        .then(if (i == colorIdx) Modifier.border(3.dp, pal.text, CircleShape) else Modifier)
                        .clickable { colorIdx = i }
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        Account(
                            id = editing?.id ?: System.currentTimeMillis(),
                            name = name.trim(),
                            last4 = last4,
                            opening = opening.toDoubleOrNull() ?: 0.0,
                            colorIdx = colorIdx
                        )
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Purple),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("Save", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        if (editing != null && canDelete) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Delete this bank", color = Red)
            }
        }
    }

    if (confirm && editing != null) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete ${editing.name}?") },
            text = { Text("This also deletes its $txCount transaction(s). This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onDelete(editing)
                }) { Text("Delete", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

// =====================================================
// 3. DASHBOARD
// =====================================================
@Composable
fun DashboardScreen(data: AppData) {
    val pal = LocalPal.current
    var off by remember { mutableStateOf(0) }
    val bounds = monthBounds(off)
    val month = data.txs.filter { it.date >= bounds.first && it.date < bounds.second }
    val income = month.filter { it.type == "income" }.sumOf { it.amount }
    val expenses = month.filter { it.type == "expense" }
    val spent = expenses.sumOf { it.amount }
    val byCat = expenses.groupBy { it.category }
        .map { Pair(it.key, it.value.sumOf { t -> t.amount }) }
        .sortedByDescending { it.second }
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(bounds.first))

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp, 16.dp, 20.dp, 120.dp)
    ) {
        TitleText("Dashboard")
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn(R.drawable.lucide_chevron_left) { off -= 1 }
            Text(
                monthName,
                color = pal.text,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            RoundBtn(R.drawable.lucide_chevron_right) { if (off < 0) off += 1 }
        }
        Spacer(Modifier.height(16.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Purple)
                .padding(22.dp)
        ) {
            Text("Total spent", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            Text(fmt(spent), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(pal.card)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LIcon(R.drawable.lucide_arrow_down_left, Green, 14.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("Money In", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text(fmt(income), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(pal.card)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LIcon(R.drawable.lucide_arrow_up_right, Red, 14.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("Money Out", color = Red, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Text(fmt(spent), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth()) { SectionText("Spending by category") }
            Spacer(Modifier.height(16.dp))
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(190.dp)) {
                    val stroke = 34.dp.toPx()
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(stroke / 2, stroke / 2)
                    if (spent <= 0.0) {
                        drawArc(
                            color = pal.chip,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(stroke)
                        )
                    } else {
                        var start = -90f
                        byCat.forEachIndexed { i, p ->
                            val sweep = (p.second / spent * 360.0).toFloat()
                            val draw = if (byCat.size > 1) (sweep - 2f).coerceAtLeast(0.5f) else sweep
                            drawArc(
                                color = chartColors[i % chartColors.size],
                                startAngle = start,
                                sweepAngle = draw,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(stroke)
                            )
                            start += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Spent", color = pal.muted, fontSize = 12.sp)
                    Text(fmt(spent), color = pal.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (byCat.isEmpty()) {
                Text("No expenses this month.", color = pal.muted)
            }
            byCat.forEachIndexed { i, p ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(chartColors[i % chartColors.size])
                    )
                    Spacer(Modifier.width(10.dp))
                    val e = data.categories.firstOrNull { it.name == p.first }?.emoji ?: "📦"
                    Text(e + " " + p.first, color = pal.text, modifier = Modifier.weight(1f))
                    Text(fmt(p.second), color = pal.text, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text("${(p.second / spent * 100).toInt()}%", color = pal.muted, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        val months = (-5..0).map { o ->
            val b = monthBounds(o)
            val v = data.txs.filter { it.type == "expense" && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
            Triple(o, b.first, v)
        }
        val maxV = months.maxOf { it.third }.coerceAtLeast(1.0)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(20.dp)
        ) {
            SectionText("Last 6 months")
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                for (m in months) {
                    Column(
                        modifier = Modifier.clickable { off = m.first },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            Modifier
                                .width(26.dp)
                                .height((100.0 * (m.third / maxV)).dp.coerceAtLeast(4.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (m.first == off) Purple else pal.chip)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            SimpleDateFormat("MMM", Locale.getDefault()).format(Date(m.second)),
                            color = pal.muted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

// =====================================================
// 4. SETTINGS
// =====================================================
@Composable
fun SettingsScreen(data: AppData, onPrefs: (UserPrefs) -> Unit, onClear: () -> Unit) {
    val pal = LocalPal.current
    var confirm by remember { mutableStateOf(false) }
    val initial = data.prefs.name.trim().take(1).uppercase().ifEmpty { "D" }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp, 16.dp, 20.dp, 120.dp)
    ) {
        TitleText("Settings")
        Spacer(Modifier.height(18.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Purple),
                contentAlignment = Alignment.Center
            ) {
                Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            }
            Spacer(Modifier.width(14.dp))
            OutlinedTextField(
                value = data.prefs.name,
                onValueChange = { onPrefs(data.prefs.copy(name = it.take(20))) },
                label = { Text("Your name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionText("Currency")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in listOf("₹", "$", "€", "£", "¥")) {
                Pill(c, data.prefs.currency == c, Modifier.weight(1f)) { onPrefs(data.prefs.copy(currency = c)) }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionText("Theme")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Dark", data.prefs.dark, Modifier.weight(1f), R.drawable.lucide_moon) { onPrefs(data.prefs.copy(dark = true)) }
            Pill("Light", !data.prefs.dark, Modifier.weight(1f), R.drawable.lucide_sun) { onPrefs(data.prefs.copy(dark = false)) }
        }

        Spacer(Modifier.height(22.dp))
        SectionText("Data")
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(pal.card)
                .clickable { confirm = true }
                .padding(18.dp)
        ) {
            LIcon(R.drawable.lucide_trash_2, Red, 20.dp)
            Spacer(Modifier.width(10.dp))
            Text("Clear all transactions", color = Red, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(28.dp))
        Text("Dr. Wallet v" + BuildConfigVersion.name(LocalContext.current), color = pal.muted, fontSize = 12.sp)
        Text("Your data is stored only on this phone.", color = pal.muted, fontSize = 12.sp)
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Clear all transactions?") },
            text = { Text("Your banks and categories stay. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onClear()
                }) { Text("Clear", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

object BuildConfigVersion {
    fun name(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }
}
