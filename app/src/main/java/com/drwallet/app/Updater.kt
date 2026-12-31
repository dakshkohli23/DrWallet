package com.drwallet.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/** The GitHub repository the app looks at for new releases (it must stay public). */
const val UPDATE_REPO = "dakshkohli23/DrWallet"

class UpdateInfo(val tag: String, val number: Int, val title: String, val url: String)

class UpdateState {
    var status by mutableStateOf("idle") // idle, checking, latest, available, downloading, error
    var info by mutableStateOf<UpdateInfo?>(null)
    var progress by mutableStateOf(0f)
    var message by mutableStateOf("")
}

val LocalUpdate = compositionLocalOf { UpdateState() }

/** Builds are numbered by GitHub (version 1.0.N), so the last number says which build is installed. */
fun installedBuild(ctx: Context): Int = BuildConfigVersion.name(ctx).substringAfterLast(".").toIntOrNull() ?: 0

private fun fetchLatest(): UpdateInfo? {
    val conn = URL("https://api.github.com/repos/" + UPDATE_REPO + "/releases/latest").openConnection() as HttpURLConnection
    conn.requestMethod = "GET"
    conn.connectTimeout = 10000
    conn.readTimeout = 10000
    conn.setRequestProperty("Accept", "application/vnd.github+json")
    conn.setRequestProperty("User-Agent", "DrWallet-App")
    if (conn.responseCode != 200) return null
    val text = conn.inputStream.bufferedReader().use { it.readText() }
    val o = JSONObject(text)
    val tag = o.getString("tag_name")
    val number = tag.substringAfterLast("-").toIntOrNull() ?: return null
    val assets = o.getJSONArray("assets")
    var url = ""
    for (i in 0 until assets.length()) {
        val a = assets.getJSONObject(i)
        if (a.getString("name").endsWith(".apk")) {
            url = a.getString("browser_download_url")
            break
        }
    }
    if (url.isEmpty()) return null
    return UpdateInfo(tag, number, o.optString("name", tag), url)
}

suspend fun checkUpdate(ctx: Context, st: UpdateState, silent: Boolean) {
    st.status = "checking"
    st.message = ""
    val info = withContext(Dispatchers.IO) {
        try {
            fetchLatest()
        } catch (e: Exception) {
            null
        }
    }
    if (info == null) {
        st.status = if (silent) "idle" else "error"
        st.message = if (silent) "" else "Could not reach GitHub. Check your internet and try again."
        return
    }
    st.info = info
    st.status = if (info.number > installedBuild(ctx)) "available" else "latest"
}

private suspend fun downloadApk(ctx: Context, url: String, onProgress: (Float) -> Unit): File? = withContext(Dispatchers.IO) {
    try {
        val dir = File(ctx.cacheDir, "updates")
        dir.mkdirs()
        val f = File(dir, "DrWallet.apk")
        if (f.exists()) f.delete()
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "DrWallet-App")
        val total = conn.contentLength.toLong()
        conn.inputStream.use { input ->
            FileOutputStream(f).use { out ->
                val buf = ByteArray(16384)
                var read = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    read += n
                    if (total > 0) onProgress(read.toFloat() / total)
                }
            }
        }
        f
    } catch (e: Exception) {
        null
    }
}

private fun installApk(ctx: Context, f: File) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
    val i = Intent(Intent.ACTION_VIEW)
    i.setDataAndType(uri, "application/vnd.android.package-archive")
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(i)
}

/** Downloads the new APK inside the app and opens Android's installer. Android asks you to confirm the install. */
suspend fun downloadAndInstall(ctx: Context, st: UpdateState) {
    val info = st.info ?: return
    if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
        st.message = "Allow Dr. Wallet to install apps on the screen that just opened, then come back and tap the button again."
        val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return
    }
    st.status = "downloading"
    st.progress = 0f
    st.message = ""
    var last = 0f
    val f = downloadApk(ctx, info.url) { p ->
        if (p - last >= 0.01f) {
            last = p
            st.progress = p
        }
    }
    st.status = "available"
    if (f == null) {
        st.message = "Download failed. Check your connection and try again."
        return
    }
    st.message = "Download finished. Tap Install in the Android prompt."
    installApk(ctx, f)
}

@Composable
fun UpdateCard() {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val st = LocalUpdate.current
    val scope = rememberCoroutineScope()
    Column(
        Modifier
            .fillMaxWidth()
            .glass(24.dp)
            .padding(16.dp)
    ) {
        SectionTitle("App updates")
        Spacer(Modifier.height(6.dp))
        Text("Installed version: " + BuildConfigVersion.name(ctx), color = pal.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        val info = st.info
        if (st.status == "checking") {
            Text("Checking GitHub for a newer version...", color = pal.muted)
        } else if (st.status == "latest") {
            Text("You have the latest version.", color = Green, fontWeight = FontWeight.SemiBold)
        } else if (st.status == "available" && info != null) {
            Text("New version available: " + info.title, color = pal.text, fontWeight = FontWeight.SemiBold)
        } else if (st.status == "downloading") {
            Text("Downloading " + (st.progress * 100).roundToInt() + "%", color = pal.text, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            ProgressBar(st.progress, Purple, height = 8.dp)
        } else if (st.status == "error") {
            Text(st.message, color = Red)
        } else {
            Text("Look for a newer version on GitHub.", color = pal.muted)
        }
        if (st.message.isNotEmpty() && st.status != "error") {
            Spacer(Modifier.height(6.dp))
            Text(st.message, color = pal.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
        if (st.status == "available") {
            Text("If Android says it can't install the update, save a backup, uninstall the app, then install the latest APK from GitHub.", color = pal.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            GButton("Download and install", Modifier.fillMaxWidth()) {
                scope.launch { downloadAndInstall(ctx, st) }
            }
        } else if (st.status != "downloading") {
            GButton("Check for updates", Modifier.fillMaxWidth(), filled = false) {
                scope.launch { checkUpdate(ctx, st, false) }
            }
        }
    }
}
