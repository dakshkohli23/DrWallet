package com.drwallet.app

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/** The 12 profile pictures. The image files are used exactly as supplied. */
val avatarRes: Map<String, Int> = mapOf(
    "av01" to R.drawable.avatar_01,
    "av02" to R.drawable.avatar_02,
    "av03" to R.drawable.avatar_03,
    "av04" to R.drawable.avatar_04,
    "av05" to R.drawable.avatar_05,
    "av06" to R.drawable.avatar_06,
    "av07" to R.drawable.avatar_07,
    "av08" to R.drawable.avatar_08,
    "av09" to R.drawable.avatar_09,
    "av10" to R.drawable.avatar_10,
    "av11" to R.drawable.avatar_11,
    "av12" to R.drawable.avatar_12
)

/** Shows one profile picture at the given size. The picture is only scaled down while loading to save memory. */
@Composable
fun AvatarImage(key: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val targetPx = with(LocalDensity.current) { size.roundToPx() }
    val res = avatarRes[key] ?: R.drawable.avatar_01
    val bmp = remember(res, targetPx) {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(ctx.resources, res, o)
        var s = 1
        while (o.outWidth / (s * 2) >= targetPx) s *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = s }
        BitmapFactory.decodeResource(ctx.resources, res, o2)
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}
