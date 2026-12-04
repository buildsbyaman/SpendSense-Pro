package com.buildsbyaman.spendsense.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.buildsbyaman.spendsense.preferences.loadProfileAvatarBitmap
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberProfileAvatar(fileName: String?): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(fileName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(context, fileName) {
        bitmap = if (fileName == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                loadProfileAvatarBitmap(context, fileName)
            }
        }
    }
    return bitmap
}

@Composable
internal fun ProfileAvatar(
    name: String,
    avatarBitmap: ImageBitmap?,
    size: Dp,
    textSize: Int,
    modifier: Modifier = Modifier,
) {
    if (avatarBitmap != null) {
        Image(
            bitmap = avatarBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape),
        )
    } else {
        val isDark = LocalDashboardDark.current
        val containerColor = if (isDark) Color(0xFF34353A) else Color(0xFF2B2C30)
        val contentColor = Color(0xFFF6F5F3)
        Box(
            modifier = modifier.size(size).background(containerColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.trim().take(1).uppercase(),
                style = dashboardType(textSize, color = contentColor),
            )
        }
    }
}
