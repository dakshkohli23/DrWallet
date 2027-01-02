package com.drwallet.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Set by a tapped notification; the app reads it once and opens that screen. */
object LaunchTarget {
    var target by mutableStateOf("")
}

data class NotifSettings(
    val daily: Boolean = false,
    val hour: Int = 19,
    val minute: Int = 0,
    val bills: Boolean = false,
    val due: Boolean = false,
    val weekly: Boolean = false,
    val smart: Boolean = true,
    val billHour: Int = 9,
    val billMinute: Int = 0,
    val weeklyHour: Int = 18,
    val weeklyMinute: Int = 0,
    val debts: Boolean = false
)

private const val NOTIF_FILE = "drwallet_notif"

fun loadNotif(ctx: Context): NotifSettings {
    val sp = ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE)
    return NotifSettings(
        sp.getBoolean("daily", false),
        sp.getInt("hour", 19),
        sp.getInt("minute", 0),
        sp.getBoolean("bills", false),
        sp.getBoolean("due", false),
        sp.getBoolean("weekly", false),
        sp.getBoolean("smart", true),
        sp.getInt("bill_hour", 9),
        sp.getInt("bill_minute", 0),
        sp.getInt("weekly_hour", 18),
        sp.getInt("weekly_minute", 0),
        sp.getBoolean("debts", false)
    )
}

fun saveNotif(ctx: Context, s: NotifSettings) {
    ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE).edit()
        .putBoolean("daily", s.daily)
        .putInt("hour", s.hour)
        .putInt("minute", s.minute)
        .putBoolean("bills", s.bills)
        .putBoolean("due", s.due)
        .putBoolean("weekly", s.weekly)
        .putBoolean("smart", s.smart)
        .putInt("bill_hour", s.billHour)
        .putInt("bill_minute", s.billMinute)
        .putInt("weekly_hour", s.weeklyHour)
        .putInt("weekly_minute", s.weeklyMinute)
        .putBoolean("debts", s.debts)
        .apply()
    Reminders.rescheduleAll(ctx)
}

fun timeText(hour: Int, minute: Int): String {
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, hour)
    c.set(Calendar.MINUTE, minute)
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(c.time)
}

object Reminders {
    private const val CH_DAILY = "dw_daily"
    private const val CH_BILLS = "dw_bills"
    private const val CH_WEEKLY = "dw_weekly"

    private val messages = listOf(
        "Your wallet called. Apparently, it knows where your money went.",
        "Money doesn't disappear. It just waits for you to track it.",
        "Aaj ka kharcha track kiya ya phir kal yaad karoge?",
        "Your expenses aren't going to track themselves!",
        "Hey spender, let's check where today's money went.",
        "Don't let your expenses play hide and seek."
    )

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_DAILY, "Daily expense reminder", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_BILLS, "Bill reminders", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_WEEKLY, "Weekly financial review", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun alarmIntent(ctx: Context, kind: String, code: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
            .setAction("com.drwallet.app.REMIND_" + kind)
            .putExtra("kind", kind)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun nextAt(hour: Int, minute: Int, weekday: Int?): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, hour)
        c.set(Calendar.MINUTE, minute)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (weekday != null) {
            while (c.get(Calendar.DAY_OF_WEEK) != weekday) c.add(Calendar.DAY_OF_YEAR, 1)
        }
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, if (weekday != null) 7 else 1)
        return c.timeInMillis
    }

    private fun arm(ctx: Context, kind: String, code: Int, on: Boolean, at: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(ctx, kind, code)
        if (on) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) else am.cancel(pi)
    }

    /** Sets or cancels all three reminders from the saved settings. Safe to call any time. */
    fun rescheduleAll(ctx: Context) {
        try {
            val s = loadNotif(ctx)
            arm(ctx, "daily", 1001, s.daily, nextAt(s.hour, s.minute, null))
            arm(ctx, "bills", 1002, s.bills || s.due || s.debts, nextAt(s.billHour, s.billMinute, null))
            arm(ctx, "weekly", 1003, s.weekly, nextAt(s.weeklyHour, s.weeklyMinute, Calendar.SUNDAY))
        } catch (e: Exception) {
        }
    }

    private fun post(ctx: Context, channel: String, id: Int, title: String, text: String, open: String) {
        NotifLog.add(ctx, title, text)
        if (!canNotify(ctx)) return
        ensureChannels(ctx)
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("open", open)
        val pi = PendingIntent.getActivity(ctx, id, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.lucide_bell)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (e: SecurityException) {
        }
    }

    fun onFire(ctx: Context, kind: String) {
        try {
            val s = loadNotif(ctx)
            val d = loadData(ctx)
            when (kind) {
                "daily" -> if (s.daily) daily(ctx, s, d)
                "bills" -> bills(ctx, s, d)
                "weekly" -> if (s.weekly) weekly(ctx, d)
            }
        } catch (e: Exception) {
        }
        rescheduleAll(ctx)
    }

    private fun daily(ctx: Context, s: NotifSettings, d: AppData) {
        val sp = ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE)
        val today = dayStart(System.currentTimeMillis())
        if (sp.getLong("daily_last", 0L) == today) return
        // smart check-in: nothing to remind about if something was already logged today
        if (s.smart && d.txs.any { it.date >= today && it.date < today + DAY_MS }) return
        val idx = (sp.getInt("daily_idx", -1) + 1) % messages.size
        sp.edit().putInt("daily_idx", idx).putLong("daily_last", today).apply()
        post(ctx, CH_DAILY, 3001, "Dr. Wallet", messages[idx], "home")
    }

    private fun bills(ctx: Context, s: NotifSettings, d: AppData) {
        val sp = ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE)
        val cur = currencyOf(d.prefs.currency)
        val today = dayStart(System.currentTimeMillis())
        d.bills.forEach { b ->
            val diff = Math.round((dayStart(b.due) - today).toDouble() / DAY_MS).toInt()
            val stage = when {
                diff == 1 && s.bills -> "pre"
                diff == 0 && s.due -> "due"
                diff == -1 && s.due -> "late"
                else -> ""
            }
            if (stage.isEmpty()) return@forEach
            val key = "bill_" + b.id + "_" + b.due + "_" + stage
            if (sp.getBoolean(key, false)) return@forEach
            sp.edit().putBoolean(key, true).apply()
            val dateText = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(b.due))
            val amountText = if (b.amount > 0) " • " + formatMoney(b.amount, cur) else ""
            val title = when (stage) {
                "pre" -> "Due tomorrow: " + b.name
                "due" -> "Due today: " + b.name
                else -> "Overdue: " + b.name
            }
            val id = 4000 + ((b.id % 100000L).toInt() * 3) + (if (stage == "pre") 0 else if (stage == "due") 1 else 2)
            post(ctx, CH_BILLS, id, title, dateText + amountText, "home")
        }
        if (!s.debts) return
        // debts with a due date: what to repay and what to collect; settled and cancelled ones are skipped
        d.debts.forEach { x ->
            if (x.cancelled || x.due <= 0L || debtLeft(x) <= 0.005) return@forEach
            val diff = Math.round((dayStart(x.due) - today).toDouble() / DAY_MS).toInt()
            val stage = when (diff) {
                1 -> "pre"
                0 -> "due"
                -1 -> "late"
                else -> ""
            }
            if (stage.isEmpty()) return@forEach
            val key = "debt_" + x.id + "_" + x.due + "_" + stage
            if (sp.getBoolean(key, false)) return@forEach
            sp.edit().putBoolean(key, true).apply()
            val who = debtPersonName(d, x.personId)
            val amountText = formatMoney(debtLeft(x), cur)
            val title = if (x.type == "borrowed") {
                when (stage) {
                    "pre" -> "Repay " + who + " tomorrow"
                    "due" -> "Repay " + who + " today"
                    else -> "Overdue: repay " + who
                }
            } else {
                when (stage) {
                    "pre" -> "Collect from " + who + " tomorrow"
                    "due" -> "Collect from " + who + " today"
                    else -> "Overdue: collect from " + who
                }
            }
            val id = 9000 + ((x.id % 100000L).toInt() * 3) + (if (stage == "pre") 0 else if (stage == "due") 1 else 2)
            post(ctx, CH_BILLS, id, title, amountText + " • " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(x.due)), "home")
        }
    }

    private fun weekly(ctx: Context, d: AppData) {
        val now = System.currentTimeMillis()
        val from = dayStart(now) - 6 * DAY_MS
        val week = d.txs.filter { it.date >= from && it.date <= now }
        if (week.isEmpty()) return
        val cur = currencyOf(d.prefs.currency)
        val spent = sumTx(d.txs, "expense", from, now + 1)
        val got = sumTx(d.txs, "income", from, now + 1)
        val text = "Your week in money is ready. Let's see where it went!\nSpent " +
            formatMoney(spent, cur) + " and received " + formatMoney(got, cur) + " in the last 7 days."
        post(ctx, CH_WEEKLY, 3002, "Weekly review", text, "insights")
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: return
        Reminders.onFire(context, kind)
    }
}

/** Puts the reminders back after a restart or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.rescheduleAll(context)
    }
}


/** Every reminder Dr. Wallet sends is also kept here, so the bell shows them all. */
object NotifLog {
    class Item(val time: Long, val title: String, val text: String)

    private const val KEY = "log"

    fun add(ctx: Context, title: String, text: String) {
        val sp = ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE)
        val out = JSONArray()
        out.put(JSONObject().put("t", System.currentTimeMillis()).put("a", title).put("b", text))
        try {
            val old = JSONArray(sp.getString(KEY, "[]"))
            for (i in 0 until minOf(old.length(), 49)) out.put(old.getJSONObject(i))
        } catch (e: Exception) {
        }
        sp.edit().putString(KEY, out.toString()).apply()
    }

    fun all(ctx: Context): List<Item> {
        val sp = ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE)
        return try {
            val a = JSONArray(sp.getString(KEY, "[]"))
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Item(o.getLong("t"), o.getString("a"), o.getString("b"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(NOTIF_FILE, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
