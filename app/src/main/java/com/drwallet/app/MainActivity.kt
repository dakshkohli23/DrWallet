package com.drwallet.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- Colours ----------
val Purple = Color(0xFF8E60FF)
val Bg = Color(0xFF0A0A0A)
val CardColor = Color(0xFF1A1A1A)
val Muted = Color(0xFF9A9A9A)

// ---------- Data ----------
data class Expense(
    val id: Long,
    val amount: Double,
    val category: String,
    val note: String,
    val date: Long
)

val categories = listOf("Food", "Travel", "Bills", "Shopping", "Health", "Other")

fun loadExpenses(ctx: Context): List<Expense> {
    val prefs = ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE)
    val text = prefs.getString("expenses", "[]") ?: "[]"
    val arr = JSONArray(text)
    val list = mutableListOf<Expense>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
            Expense(
                o.getLong("id"),
                o.getDouble("amount"),
                o.getString("category"),
                o.optString("note", ""),
                o.getLong("date")
            )
        )
    }
    return list
}

fun saveExpenses(ctx: Context, list: List<Expense>) {
    val arr = JSONArray()
    for (e in list) {
        val o = JSONObject()
        o.put("id", e.id)
        o.put("amount", e.amount)
        o.put("category", e.category)
        o.put("note", e.note)
        o.put("date", e.date)
        arr.put(o)
    }
    ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE)
        .edit().putString("expenses", arr.toString()).apply()
}

fun money(v: Double): String = "₹" + String.format(Locale.US, "%,.2f", v)

fun sameMonth(a: Long, b: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH)
}

fun monthLabel(t: Long): String =
    SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(t))

// ---------- Activity ----------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Purple,
                    background = Bg,
                    surface = CardColor
                )
            ) {
                App()
            }
        }
    }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var expenses by remember { mutableStateOf(loadExpenses(ctx).sortedByDescending { it.date }) }
    var screen by remember { mutableStateOf("home") }
    var editing by remember { mutableStateOf<Expense?>(null) }

    fun update(list: List<Expense>) {
        expenses = list.sortedByDescending { it.date }
        saveExpenses(ctx, expenses)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (screen) {
            "home" -> HomeScreen(expenses) { e ->
                editing = e
                screen = "add"
            }
            "stats" -> StatsScreen(expenses)
            else -> AddScreen(
                editing = editing,
                onSave = { e ->
                    update(expenses.filter { it.id != e.id } + e)
                    editing = null
                    screen = "home"
                },
                onDelete = { e ->
                    update(expenses.filter { it.id != e.id })
                    editing = null
                    screen = "home"
                },
                onBack = {
                    editing = null
                    screen = "home"
                }
            )
        }

        if (screen != "add") {
            NavPill(
                current = screen,
                onHome = { screen = "home" },
                onAdd = {
                    editing = null
                    screen = "add"
                },
                onStats = { screen = "stats" },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

// ---------- Navigation pill ----------
@Composable
fun NavPill(
    current: String,
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .padding(bottom = 20.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem("Home", current == "home", onHome)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Purple)
                .clickable { onAdd() },
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        NavItem("Stats", current == "stats", onStats)
    }
}

@Composable
fun NavItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.Black else Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ---------- Home ----------
@Composable
fun HomeScreen(expenses: List<Expense>, onEdit: (Expense) -> Unit) {
    val now = System.currentTimeMillis()
    val monthTotal = expenses.filter { sameMonth(it.date, now) }.sumOf { it.amount }

    LazyColumn(contentPadding = PaddingValues(20.dp, 20.dp, 20.dp, 120.dp)) {
        item {
            Text("Dr. Wallet", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Let's track your money.", color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Purple)
                    .padding(24.dp)
            ) {
                Text("Spent this month", color = Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.height(6.dp))
                Text(
                    money(monthTotal),
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(monthLabel(now), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "Recent expenses",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
        }
        if (expenses.isEmpty()) {
            item {
                Text("No expenses yet. Tap + to add your first one.", color = Muted)
            }
        }
        items(expenses, key = { it.id }) { e ->
            ExpenseRow(e) { onEdit(e) }
        }
    }
}

@Composable
fun ExpenseRow(e: Expense, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CardColor)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFF2A2A2A)),
            contentAlignment = Alignment.Center
        ) {
            Text(e.category.take(1), color = Purple, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (e.note.isBlank()) e.category else e.note,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Text(
                e.category + " · " + SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(e.date)),
                color = Muted,
                fontSize = 12.sp
            )
        }
        Text(money(e.amount), color = Color.White, fontWeight = FontWeight.Bold)
    }
}

// ---------- Stats ----------
@Composable
fun StatsScreen(expenses: List<Expense>) {
    val now = System.currentTimeMillis()
    val month = expenses.filter { sameMonth(it.date, now) }
    val total = month.sumOf { it.amount }
    val byCategory = categories
        .map { c -> Pair(c, month.filter { it.category == c }.sumOf { it.amount }) }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }

    LazyColumn(contentPadding = PaddingValues(20.dp, 20.dp, 20.dp, 120.dp)) {
        item {
            Text("Stats", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(monthLabel(now), color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CardColor)
                    .padding(24.dp)
            ) {
                Text("Total spent", color = Muted)
                Spacer(Modifier.height(6.dp))
                Text(
                    money(total),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "By category",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
        }
        if (byCategory.isEmpty()) {
            item { Text("No expenses this month yet.", color = Muted) }
        }
        items(byCategory) { item ->
            val name = item.first
            val value = item.second
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, color = Color.White, fontWeight = FontWeight.Medium)
                    Text(money(value), color = Color.White)
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(CardColor)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((value / total).toFloat().coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Purple)
                    )
                }
            }
        }
    }
}

// ---------- Add / Edit ----------
@Composable
fun AddScreen(
    editing: Expense?,
    onSave: (Expense) -> Unit,
    onDelete: (Expense) -> Unit,
    onBack: () -> Unit
) {
    var amount by remember {
        mutableStateOf(
            editing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""
        )
    }
    var category by remember { mutableStateOf(editing?.category ?: categories[0]) }
    var note by remember { mutableStateOf(editing?.note ?: "") }

    BackHandler { onBack() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CardColor)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Text("←", color = Color.White, fontSize = 20.sp)
            }
            Spacer(Modifier.width(14.dp))
            Text(
                if (editing == null) "Add expense" else "Edit expense",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(28.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = { v ->
                if (v.all { it.isDigit() || it == '.' } && v.count { it == '.' } <= 1) amount = v
            },
            label = { Text("Amount (₹)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = LocalTextStyle.current.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))
        Text("Category", color = Muted)
        Spacer(Modifier.height(10.dp))

        for (rowItems in categories.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in rowItems) {
                    val selected = c == category
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Purple else CardColor)
                            .clickable { category = c }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            c,
                            color = Color.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(14.dp))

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
                        Expense(
                            id = editing?.id ?: now,
                            amount = a,
                            category = category,
                            note = note.trim(),
                            date = editing?.date ?: now
                        )
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Purple),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("Save", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        if (editing != null) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = { onDelete(editing) }, modifier = Modifier.fillMaxWidth()) {
                Text("Delete expense", color = Color(0xFFFF6B6B))
            }
        }
    }
}
