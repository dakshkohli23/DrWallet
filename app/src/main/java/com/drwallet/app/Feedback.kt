package com.drwallet.app

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// =====================================================
// Vibration and sound when a transaction is saved
// =====================================================
object Feedback {
    private const val FILE = "drwallet_feedback"

    fun vibrationOn(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("vib", true)
    fun soundOn(ctx: Context): Boolean = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean("sound", true)
    fun setVibration(ctx: Context, on: Boolean) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("vib", on).apply()
    fun setSound(ctx: Context, on: Boolean) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean("sound", on).apply()

    /** type: "expense", "income" or "transfer". Respects the two switches in Profile. */
    fun saved(view: View, type: String) {
        val ctx = view.context
        if (vibrationOn(ctx)) buzz(ctx, view)
        if (soundOn(ctx)) sound(ctx, type)
    }

    private fun buzz(ctx: Context, view: View) {
        var done = false
        try {
            val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(40)
                }
                done = true
            }
        } catch (e: Exception) {
        }
        if (!done) {
            try {
                val c = if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.KEYBOARD_TAP
                view.performHapticFeedback(c)
            } catch (e: Exception) {
            }
        }
    }

    private fun sound(ctx: Context, type: String) {
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            val tone = when (type) {
                "income" -> ToneGenerator.TONE_PROP_ACK
                "transfer" -> ToneGenerator.TONE_PROP_PROMPT
                else -> ToneGenerator.TONE_PROP_BEEP
            }
            val g = ToneGenerator(AudioManager.STREAM_SYSTEM, 30)
            g.startTone(tone, 110)
            Handler(Looper.getMainLooper()).postDelayed({ g.release() }, 500)
        } catch (e: Exception) {
        }
    }
}

// =====================================================
// One reusable toast system (success, error, info)
// =====================================================
enum class ToastKind { SUCCESS, ERROR, INFO }

class ToastMsg(val id: Long, val text: String, val kind: ToastKind)

object AppToast {
    var current by mutableStateOf<ToastMsg?>(null)
    private var seq = 0L

    /** The same text is not shown twice while it is already on screen. */
    fun show(text: String, kind: ToastKind) {
        val c = current
        if (c != null && c.text == text) return
        seq += 1
        current = ToastMsg(seq, text, kind)
    }
}

fun toastOk(text: String) = AppToast.show(text, ToastKind.SUCCESS)
fun toastErr(text: String) = AppToast.show(text, ToastKind.ERROR)
fun toastInfo(text: String) = AppToast.show(text, ToastKind.INFO)

@Composable
fun ToastBar(m: ToastMsg, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val tint = when (m.kind) {
        ToastKind.SUCCESS -> Green
        ToastKind.ERROR -> Red
        ToastKind.INFO -> Purple
    }
    val icon = when (m.kind) {
        ToastKind.SUCCESS -> R.drawable.lucide_check
        ToastKind.ERROR -> R.drawable.lucide_x
        ToastKind.INFO -> R.drawable.lucide_bell
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.dialog)
            .border(1.dp, tint.copy(alpha = 0.55f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            LIcon(icon, tint, 16.dp)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            m.text,
            color = pal.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Sits at the top of the whole app and dismisses itself. */
@Composable
fun ToastHost(modifier: Modifier = Modifier) {
    val m = AppToast.current
    var shown by remember { mutableStateOf<ToastMsg?>(null) }
    LaunchedEffect(m?.id) {
        if (m != null) {
            shown = m
            delay(2400)
            if (AppToast.current?.id == m.id) AppToast.current = null
        }
    }
    AnimatedVisibility(
        visible = m != null,
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { -it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 2 }
    ) {
        val s = shown
        if (s != null) ToastBar(s)
    }
}

/** The same toast drawn inside a pop-up, because a pop-up covers the app's own toast. */
@Composable
fun ToastInline() {
    val m = AppToast.current
    if (m != null) {
        ToastBar(m, Modifier.padding(bottom = 12.dp))
    }
}

// =====================================================
// Learning from corrections (kept on this phone only, apart from the built-in word lists)
// =====================================================
object Learned {
    private const val FILE = "drwallet_learned"

    private fun key(text: String): String =
        text.lowercase().replace(Regex("[^a-z0-9\\u0900-\\u097F ]"), " ").trim().replace(Regex("\\s+"), " ")

    /** The category this person chose before for the same words, or null. */
    fun lookup(ctx: Context, type: String, text: String): String? {
        val k = key(text)
        if (k.isEmpty()) return null
        return ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(type + "|" + k, null)
    }

    fun remember(ctx: Context, type: String, text: String, category: String) {
        val k = key(text)
        if (k.isEmpty() || category.isBlank()) return
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(type + "|" + k, category).apply()
    }
}
