package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Displays a user's custom Base64 avatar thumbnail or a vibrant colored initial badge.
 */
@Composable
fun UserAvatar(
    displayName: String,
    avatarColorHex: String,
    avatarImageBase64: String,
    size: Dp = 44.dp,
    borderWidth: Dp = 2.dp,
    borderColor: Color = Color.White.copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    val bgColor = remember(avatarColorHex) {
        try {
            Color(android.graphics.Color.parseColor(avatarColorHex))
        } catch (_: Exception) {
            Color(0xFF0EA5E9)
        }
    }

    val decodedBitmap = remember(avatarImageBase64) {
        if (avatarImageBase64.isBlank()) {
            null
        } else {
            try {
                val bytes = Base64.decode(avatarImageBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    val initial = remember(displayName) {
        displayName.trim().firstOrNull()?.uppercase() ?: "م"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap,
                contentDescription = "صورة $displayName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        } else {
            Text(
                text = initial,
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
                color = Color.White
            )
        }
    }
}

/**
 * Safely center-crops, downscales to 128x128, and JPEG-compresses a picked image URI
 * into a compact Base64 string guaranteed to fit well below Firestore's 32KB avatar cap.
 */
fun encodePickedAvatarToBase64(context: Context, uri: Uri): String? {
    return try {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null

        val side = min(raw.width, raw.height)
        val x = (raw.width - side) / 2
        val y = (raw.height - side) / 2
        val square = Bitmap.createBitmap(raw, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(square, 128, 128, true)

        var quality = 78
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            quality -= 12
        } while (encoded.length > 28_000 && quality >= 28)

        if (square != raw) square.recycle()
        if (scaled != square && scaled != raw) scaled.recycle()
        raw.recycle()

        if (encoded.length <= 30_000) encoded else null
    } catch (_: Exception) {
        null
    }
}
