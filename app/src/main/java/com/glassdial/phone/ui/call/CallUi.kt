package com.glassdial.phone.ui.call

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.glassdial.phone.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Load the caller's high-res photo, else the user's call wallpaper, else null. */
@Composable
fun rememberCallHero(ctx: Context, contactId: Long?): ImageBitmap? {
    val wallpaper by Prefs.wallpaperUri(ctx).collectAsState(initial = null)
    val img by produceState<ImageBitmap?>(initialValue = null, contactId, wallpaper) {
        value = withContext(Dispatchers.IO) {
            var bmp: Bitmap? = null
            if (contactId != null) {
                try {
                    val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString())
                    ContactsContract.Contacts.openContactPhotoInputStream(ctx.contentResolver, uri, true)?.use {
                        bmp = BitmapFactory.decodeStream(it)
                    }
                } catch (_: Exception) {}
            }
            if (bmp == null && wallpaper != null) {
                try {
                    ctx.contentResolver.openInputStream(Uri.parse(wallpaper))?.use {
                        bmp = BitmapFactory.decodeStream(it)
                    }
                } catch (_: Exception) {}
            }
            bmp?.asImageBitmap()
        }
    }
    return img
}

/** Dark photographic backdrop: grayscale hero masked toward the top, black veil. */
@Composable
fun CallBackdrop(hero: ImageBitmap?) {
    Box(Modifier.fillMaxSize().background(Color(0xFF060606))) {
        if (hero != null) {
            Image(
                bitmap = hero, contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(560.dp)
                    .alpha(0.85f),
                contentScale = ContentScale.Crop
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.3f to Color.Black.copy(alpha = 0.10f),
                        0.55f to Color.Black.copy(alpha = 0.10f),
                        1f to Color.Black.copy(alpha = 0.78f)
                    )
                )
        )
    }
}

/** Expanding frosted rings behind the answer button (incoming call). */
@Composable
fun RippleRings(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "rings")
    val t by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    Box(modifier) {
        for (i in 0..2) {
            val phase = (t + i / 3f) % 1f
            Box(
                Modifier
                    .fillMaxSize()
                    .scale(0.35f + phase * 0.65f)
                    .alpha((1f - phase) * 0.35f)
                    .background(Color.White.copy(alpha = 0.10f), CircleShape)
                    .blur(10.dp)
            )
        }
    }
}
