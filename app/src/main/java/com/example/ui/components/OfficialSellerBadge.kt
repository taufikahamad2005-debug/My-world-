package com.example.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Glowing metallic-gold "Official Seller" verified badge shown on 3D Profile Cards,
 * Voice Room chat bubbles, Coin Store header, and the Official Sellers directory.
 */
@Composable
fun OfficialSellerBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    label: String = "Official Seller"
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 4.dp),
        modifier = modifier
            .then(
                if (!compact) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color(0xFFF5C451),
                        spotColor = Color(0xFFF5C451)
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFB45309),
                        Color(0xFFF5C451),
                        Color(0xFFFDE68A),
                        Color(0xFFD97706)
                    )
                )
            )
            .border(
                width = if (compact) 0.7.dp else 1.dp,
                color = Color.White.copy(alpha = 0.75f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(
                horizontal = if (compact) 5.dp else 8.dp,
                vertical = if (compact) 1.dp else 3.dp
            )
            .testTag("official_seller_badge")
    ) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Verified Official Seller",
            tint = Color(0xFF1A1002),
            modifier = Modifier.size(if (compact) 9.5.dp else 13.dp)
        )
        Text(
            text = label,
            color = Color(0xFF1A1002),
            fontSize = if (compact) 7.5.sp else 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.2.sp,
            maxLines = 1
        )
    }
}

/**
 * Ornate glowing dark-obsidian & metallic-gold "SECONDARY RESELLER" Name Plate
 * reserved exclusively for verified Official Diamond Sellers (`isOfficialReseller == true`).
 */
@Composable
fun SecondaryResellerNamePlate(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    tiny: Boolean = false
) {
    val infinite = androidx.compose.animation.core.rememberInfiniteTransition(label = "sec_reseller_plate")
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 2200,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "plate_shimmer"
    )

    val borderGold = androidx.compose.ui.graphics.lerp(
        Color(0xFFF5C451),
        Color(0xFFFFF3C4),
        shimmer
    )
    val fontSize = when {
        tiny -> 5.8.sp
        compact -> 7.2.sp
        else -> 9.5.sp
    }
    val hPad = when {
        tiny -> 3.5.dp
        compact -> 5.5.dp
        else -> 9.dp
    }
    val vPad = when {
        tiny -> 0.8.dp
        compact -> 1.5.dp
        else -> 3.5.dp
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (tiny) 2.dp else if (compact) 3.dp else 4.5.dp),
        modifier = modifier
            .then(
                if (!tiny) {
                    Modifier.shadow(
                        elevation = if (compact) 4.dp else 10.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color(0xFFF5C451),
                        spotColor = Color(0xFFF5C451)
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF0D0D12),
                        Color(0xFF2B1F09),
                        Color(0xFF14110B),
                        Color(0xFF2B1F09),
                        Color(0xFF0D0D12)
                    )
                )
            )
            .border(
                width = if (tiny) 0.7.dp else if (compact) 0.9.dp else 1.2.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF9E6B12), borderGold, Color(0xFF67E8F9), borderGold, Color(0xFF9E6B12))
                ),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = hPad, vertical = vPad)
            .testTag("secondary_reseller_name_plate")
    ) {
        Text(
            text = "💎",
            fontSize = if (tiny) 6.sp else if (compact) 7.5.sp else 10.sp
        )
        Text(
            text = "SECONDARY RESELLER",
            color = borderGold,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = if (tiny) 0.25.sp else if (compact) 0.4.sp else 0.7.sp,
            maxLines = 1
        )
    }
}

