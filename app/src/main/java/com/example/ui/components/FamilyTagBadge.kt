package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FamilyCrest

/**
 * Metallic-gold `[TAG]` Family Badge shown next to member names in
 * Voice Room chat bubbles, stationary 4x3 mic seats, and 3D Profile Cards.
 */
@Composable
fun FamilyTagBadge(
    tag: String,
    crestId: String = FamilyCrest.CROWN.id,
    compact: Boolean = false,
    tiny: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cleanTag = tag.trim().uppercase().take(4)
    if (cleanTag.isBlank()) return
    val crest = FamilyCrest.fromId(crestId)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (tiny) 1.5.dp else 2.5.dp),
        modifier = modifier
            .then(
                if (!tiny && !compact) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(6.dp),
                        ambientColor = crest.primaryColor,
                        spotColor = crest.primaryColor
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(if (tiny) 4.dp else 6.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1A1407), Color(0xFF2F230A), Color(0xFF1A1407))
                )
            )
            .border(
                width = if (tiny) 0.7.dp else 0.9.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFF5C451), crest.secondaryColor, Color(0xFFB47B1A))
                ),
                shape = RoundedCornerShape(if (tiny) 4.dp else 6.dp)
            )
            .padding(
                horizontal = if (tiny) 3.dp else if (compact) 4.5.dp else 6.dp,
                vertical = if (tiny) 0.5.dp else if (compact) 1.dp else 2.dp
            )
            .testTag("family_tag_badge_$cleanTag")
    ) {
        Text(
            text = crest.emoji,
            fontSize = if (tiny) 6.5.sp else if (compact) 8.sp else 10.sp
        )
        Text(
            text = "[$cleanTag]",
            color = Color(0xFFF5C451),
            fontSize = if (tiny) 6.2.sp else if (compact) 7.8.sp else 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.3.sp,
            maxLines = 1
        )
    }
}

/**
 * Circular metallic emblem for one of the 6 Royal Family crests.
 */
@Composable
fun FamilyCrestEmblem(
    crest: FamilyCrest,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = crest.primaryColor,
                spotColor = crest.primaryColor
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(crest.primaryColor.copy(alpha = 0.32f), Color(0xFF0D0D12))
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.sweepGradient(
                    listOf(crest.primaryColor, crest.secondaryColor, Color(0xFF9E6B12), crest.primaryColor)
                ),
                shape = CircleShape
            )
    ) {
        Text(
            text = crest.emoji,
            fontSize = (size.value * 0.48f).sp
        )
    }
}
