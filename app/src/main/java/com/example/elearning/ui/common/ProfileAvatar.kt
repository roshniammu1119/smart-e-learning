package com.example.elearning.ui.common

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// In-memory cache to avoid decoding or fetching repeatedly
private val bitmapMemoryCache = mutableMapOf<String, Bitmap>()

@Composable
fun rememberAsyncImageBitmap(model: Any?): androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current
    val modelKey = when (model) {
        is Uri -> model.toString()
        is String -> {
            val trimmed = model.trim()
            val f = File(trimmed)
            if (f.exists() && f.isFile) "${trimmed}_${f.lastModified()}" else trimmed
        }
        is Bitmap -> model.hashCode().toString()
        is File -> "${model.absolutePath}_${model.lastModified()}"
        else -> ""
    }

    val bitmapState = produceState<Bitmap?>(initialValue = bitmapMemoryCache[modelKey], key1 = modelKey) {
        if (modelKey.isBlank() || model == null) {
            value = null
            return@produceState
        }

        if (bitmapMemoryCache.containsKey(modelKey)) {
            value = bitmapMemoryCache[modelKey]
            return@produceState
        }

        value = withContext(Dispatchers.IO) {
            try {
                when (model) {
                    is Uri -> {
                        context.contentResolver.openInputStream(model)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }?.also {
                            bitmapMemoryCache[modelKey] = it
                        }
                    }
                    is File -> {
                        if (model.exists() && model.isFile && model.length() > 0L) {
                            BitmapFactory.decodeFile(model.absolutePath)?.also {
                                bitmapMemoryCache[modelKey] = it
                            }
                        } else null
                    }
                    is String -> {
                        val trimmed = model.trim()
                        if (trimmed.isEmpty()) return@withContext null

                        // 1. Direct local file on disk
                        val file = File(trimmed)
                        if (file.exists() && file.isFile && file.length() > 0L) {
                            BitmapFactory.decodeFile(file.absolutePath)?.also {
                                bitmapMemoryCache[modelKey] = it
                            }
                        } else if (trimmed.startsWith("content://") || trimmed.startsWith("file://")) {
                            // 2. Local content Uri (for live picker preview)
                            try {
                                context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { stream ->
                                    BitmapFactory.decodeStream(stream)
                                }?.also {
                                    bitmapMemoryCache[modelKey] = it
                                }
                            } catch (_: Exception) {
                                null
                            }
                        } else {
                            // 3. Check for cached local file first
                            val uidMatch = Regex("profile_(\\d+)").find(trimmed)
                            val uid = uidMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
                            if (uid != null) {
                                val cachedLocal = File(context.filesDir, "user_avatar_${uid}.jpg")
                                if (cachedLocal.exists() && cachedLocal.length() > 0L) {
                                    val localBmp = BitmapFactory.decodeFile(cachedLocal.absolutePath)
                                    if (localBmp != null) {
                                        bitmapMemoryCache[modelKey] = localBmp
                                        return@withContext localBmp
                                    }
                                }
                            }

                            // 4. Remote URL or server relative path resolved via ApiConfig
                            var decoded: Bitmap? = null
                            try {
                                val fullUrl = com.example.elearning.network.ApiConfig.getFullUrl(trimmed)
                                val connection = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                                    connectTimeout = 6000
                                    readTimeout = 6000
                                    doInput = true
                                }
                                if (connection.responseCode in 200..299) {
                                    val bytes = connection.inputStream.use { it.readBytes() }
                                    decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    if (decoded != null) {
                                        bitmapMemoryCache[modelKey] = decoded!!
                                        // Cache locally for instant offline persistence
                                        if (uid != null) {
                                            try {
                                                val localFile = File(context.filesDir, "user_avatar_${uid}.jpg")
                                                localFile.writeBytes(bytes)
                                            } catch (_: Exception) {}
                                        }
                                    }
                                }
                            } catch (_: Exception) {}
                            decoded
                        }
                    }
                    is Bitmap -> {
                        bitmapMemoryCache[modelKey] = model
                        model
                    }
                    else -> null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    return bitmapState.value?.asImageBitmap()
}

@Composable
fun ProfileAvatar(
    photo: Any?,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.Transparent,
    showCameraBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val imageBitmap = rememberAsyncImageBitmap(photo)
    val clickableModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Box(
        modifier = clickableModifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(
                    if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape) else Modifier
                )
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF3B82F6), Color(0xFF7C3AED))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Profile Photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = name.trim().take(1).ifEmpty { "U" }.uppercase(),
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Camera badge overlay if requested
        if (showCameraBadge) {
            val badgeSize = (size.value * 0.35f).coerceIn(20f, 32f).dp
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(Color(0xFF2563EB))
                    .border(2.dp, Color.White, CircleShape)
                    .align(Alignment.BottomEnd),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(badgeSize * 0.55f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val cam = androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.15f, h * 0.35f)
                        lineTo(w * 0.35f, h * 0.35f)
                        lineTo(w * 0.42f, h * 0.2f)
                        lineTo(w * 0.58f, h * 0.2f)
                        lineTo(w * 0.65f, h * 0.35f)
                        lineTo(w * 0.85f, h * 0.35f)
                        lineTo(w * 0.85f, h * 0.85f)
                        lineTo(w * 0.15f, h * 0.85f)
                        close()
                    }
                    drawPath(cam, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f))
                    drawCircle(Color.White, radius = w * 0.16f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.55f))
                }
            }
        }
    }
}
