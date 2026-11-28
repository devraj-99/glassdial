package com.glassdial.phone.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Contact avatar: real photo if the contact has one, otherwise a monogram disc. */
@Composable
fun Avatar(photoUri: String?, name: String?, size: Dp, context: Context) {
    val img by produceState<ImageBitmap?>(initialValue = null, photoUri) {
        value = photoUri?.let { loadThumb(context, it) }
    }
    if (img != null) {
        Image(
            bitmap = img!!, contentDescription = null,
            modifier = Modifier.size(size).clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        val initial = (name?.trim()?.firstOrNull()?.uppercase() ?: "#")
        Box(
            modifier = Modifier.size(size).clip(CircleShape).background(Color(0xFF111111)),
            contentAlignment = Alignment.Center
        ) {
            Text(initial, color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.Bold)
        }
    }
}

private suspend fun loadThumb(c: Context, uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        c.contentResolver.openInputStream(Uri.parse(uri))?.use { s ->
            BitmapFactory.decodeStream(s)?.asImageBitmap()
        }
    } catch (_: Exception) { null }
}
