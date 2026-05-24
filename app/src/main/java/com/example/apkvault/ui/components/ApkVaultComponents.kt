package com.example.apkvault.ui.components

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.apkvault.theme.DeepSpaceBlack
import com.example.apkvault.theme.SleekCardGray
import com.example.apkvault.theme.SurfaceBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Custom AsyncAppIcon loaded dynamically from package name in a background thread.
 */
@Composable
fun AsyncAppIcon(
    packageName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var iconDrawable by remember(packageName) { mutableStateOf<Drawable?>(null) }
    var isLoading by remember(packageName) { mutableStateOf(true) }

    LaunchedEffect(packageName) {
        isLoading = true
        iconDrawable = withContext(Dispatchers.IO) {
            try {
                context.packageManager.getApplicationIcon(packageName)
            } catch (e: Exception) {
                null
            }
        }
        isLoading = false
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SleekCardGray)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        val drawable = iconDrawable
        if (isLoading || drawable == null) {
            Icon(
                imageVector = Icons.Default.Android,
                contentDescription = "App Icon Placeholder",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxSize(0.6f)
            )
        } else {
            val bitmap = remember(drawable) { drawable.toBitmap().asImageBitmap() }
            Image(
                bitmap = bitmap,
                contentDescription = "App Icon",
                modifier = Modifier.fillMaxSize(0.85f)
            )
        }
    }
}

/**
 * Premium glassmorphic card container with gradient borders.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f),
            Color.Transparent
        )
    )

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier
                .border(1.dp, borderBrush, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = SleekCardGray.copy(alpha = 0.85f)
            )
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier
                .border(1.dp, borderBrush, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = SleekCardGray.copy(alpha = 0.85f)
            )
        ) {
            content()
        }
    }
}

/**
 * Simple animated status indicator badge.
 */
@Composable
fun StatusBadge(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor.copy(alpha = 0.15f))
            .border(1.dp, backgroundColor.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(backgroundColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}
