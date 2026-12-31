package com.drwallet.app

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =====================================================
// Backup and restore (one JSON file that the user keeps)
// =====================================================
private val attachmentName = Regex("att_[0-9]+\\.jpg")

private fun prefsJson(ctx: Context, file: String): JSONObject {
    val o = JSONObject()
    ctx.getSharedPreferences(file, Context.MODE_PRIVATE).all.forEach { (k, v) -> o.put(k, v) }
    return o
}

private fun writeBackup(ctx: Context, d: AppData, uri: Uri): Boolean = try {
    val files = JSONObject()
    ctx.filesDir.listFiles()?.filter { attachmentName.matches(it.name) }?.forEach {
        files.put(it.name, Base64.encodeToString(it.readBytes(), Base64.NO_WRAP))
    }
    val o = JSONObject()
        .put("app", "drwallet")
        .put("version", 1)
        .put("data", toJson(d))
        .put("notif", prefsJson(ctx, "drwallet_notif"))
        .put("feedback", prefsJson(ctx, "drwallet_feedback"))
        .put("learned", prefsJson(ctx, "drwallet_learned"))
        .put("files", files)
    val out = ctx.contentResolver.openOutputStream(uri, "wt")
    out?.use { it.write(o.toString().toByteArray()) }
    out != null
} catch (e: Exception) {
    false
}

/** Returns the parsed file only if it is a Dr. Wallet backup whose data can be read. */
private fun readBackup(ctx: Context, uri: Uri): JSONObject? = try {
    val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    val o = JSONObject(text ?: "")
    if (o.optString("app") != "drwallet" || o.optInt("version") != 1) {
        null
    } else {
        parseData(o.getJSONObject("data"))
        o
    }
} catch (e: Exception) {
    null
}

private fun restorePrefs(ctx: Context, file: String, o: JSONObject?) {
    if (o == null) return
    val edit = ctx.getSharedPreferences(file, Context.MODE_PRIVATE).edit().clear()
    o.keys().forEach { k ->
        when (val v = o.get(k)) {
            is Boolean -> edit.putBoolean(k, v)
            is Int -> edit.putInt(k, v)
            is Long -> edit.putLong(k, v)
            is String -> edit.putString(k, v)
        }
    }
    // the last-sent markers are longs even when the number is small
    if (o.has("daily_last")) edit.putLong("daily_last", o.getLong("daily_last"))
    edit.apply()
}

private fun applyBackup(ctx: Context, o: JSONObject) {
    val files = o.optJSONObject("files")
    files?.keys()?.forEach { name ->
        if (attachmentName.matches(name)) {
            File(ctx.filesDir, name).writeBytes(Base64.decode(files.getString(name), Base64.NO_WRAP))
        }
    }
    restorePrefs(ctx, "drwallet_notif", o.optJSONObject("notif"))
    restorePrefs(ctx, "drwallet_feedback", o.optJSONObject("feedback"))
    restorePrefs(ctx, "drwallet_learned", o.optJSONObject("learned"))
    Reminders.rescheduleAll(ctx)
}

@Composable
fun BackupCard(d: AppData, nav: Nav) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<JSONObject?>(null) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { writeBackup(ctx, d, uri) }
            if (ok) toastOk("Backup saved") else toastErr("Could not save the backup")
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val o = withContext(Dispatchers.IO) { readBackup(ctx, uri) }
            if (o == null) {
                toastErr("That is not a Dr. Wallet backup")
            } else {
                pending = o
            }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .glass(24.dp)
            .padding(16.dp)
    ) {
        SectionTitle("Backup and restore")
        Spacer(Modifier.height(6.dp))
        Text("Save everything to one file before you uninstall or change phones. The file is not encrypted, so keep it private.", color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        GButton("Save backup", Modifier.fillMaxWidth()) {
            save.launch("DrWallet-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".json")
        }
        Spacer(Modifier.height(8.dp))
        GButton("Restore from backup", Modifier.fillMaxWidth(), filled = false) {
            open.launch(arrayOf("*/*"))
        }
    }

    val chosen = pending
    if (chosen != null) {
        AppDialog("Restore this backup?", { pending = null }, "Restore", {
            pending = null
            try {
                applyBackup(ctx, chosen)
                nav.commit(parseData(chosen.getJSONObject("data")))
                toastOk("Backup restored")
                nav.back()
            } catch (e: Exception) {
                toastErr("Could not restore the backup")
            }
        }) {
            Text("This replaces everything in the app now. It cannot be undone.", color = pal.muted)
        }
    }
}
