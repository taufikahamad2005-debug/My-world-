package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.ui.theme.OutfitFontFamily

@Composable
fun UserAvatarCircle(
    avatar: AvatarVisual,
    size: Dp = 42.dp,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val fontSize = (size.value * 0.34f).sp
    val decodedPhoto = rememberDataUrlBitmap(avatar.photoURL)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(avatar.gradientStart, avatar.gradientEnd)
                )
            )
            .border(
                width = borderWidth,
                brush = Brush.sweepGradient(
                    listOf(
                        avatar.ringColor,
                        Color.White.copy(alpha = 0.9f),
                        avatar.ringColor
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (decodedPhoto != null) {
            Image(
                bitmap = decodedPhoto,
                contentDescription = "User avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = avatar.initials,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = OutfitFontFamily
            )
        }
    }
}
