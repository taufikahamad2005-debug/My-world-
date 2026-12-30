package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class AppScreen {
    HOME,
    VOICE_ROOM
}

enum class StageLightingTheme(
    val displayName: String,
    val subtitle: String,
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val floorGlow: Color,
    val rimAccent: Color,
    val secondaryRim: Color,
    val particleColor: Color
) {
    DESERT_SUNSET(
        displayName = "Desert Sunset",
        subtitle = "Warm amber twilight & golden rim beams",
        skyTop = Color(0xFF131326),
        skyMid = Color(0xFF3E2232),
        skyHorizon = Color(0xFFD97736),
        floorGlow = Color(0xFFF59E0B),
        rimAccent = Color(0xFFFFC145),
        secondaryRim = Color(0xFFFF6B4A),
        particleColor = Color(0xFFFFE082)
    ),
    ROYAL_GOLD_BLUE(
        displayName = "Royal Gold & Blue",
        subtitle = "Sapphire amphitheater & regal gold halos",
        skyTop = Color(0xFF071128),
        skyMid = Color(0xFF102A63),
        skyHorizon = Color(0xFF2855B8),
        floorGlow = Color(0xFF3B82F6),
        rimAccent = Color(0xFFFFD54F),
        secondaryRim = Color(0xFF60A5FA),
        particleColor = Color(0xFFFDE68A)
    ),
    NEON_NIGHT(
        displayName = "Neon Night",
        subtitle = "Electric magenta & cyan club spotlights",
        skyTop = Color(0xFF090617),
        skyMid = Color(0xFF241046),
        skyHorizon = Color(0xFF6B1D7B),
        floorGlow = Color(0xFFD946EF),
        rimAccent = Color(0xFF22D3EE),
        secondaryRim = Color(0xFFF43F5E),
        particleColor = Color(0xFF67E8F9)
    )
}

data class AvatarVisual(
    val initials: String,
    val gradientStart: Color,
    val gradientEnd: Color,
    val ringColor: Color,
    val emojiAcc: String = "",
    val photoURL: String = ""
)

data class IntimacySlot(
    val label: String,
    val partnerName: String,
    val partnerAvatar: AvatarVisual,
    val accentColor: Color
)

data class UserProfile(
    val id: String,
    val numericId: String = "",
    val name: String,
    val avatar: AvatarVisual,
    val roleBadge: String,
    val vipTag: String,
    val isStar: Boolean,
    val followersLabel: String,
    val genderAge: String,
    val country: String = "India",
    val isMember: Boolean = true,
    val bio: String,
    val achievement: String,
    val honor: Int,
    val giftWealth: Int,
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val stealthMode: Boolean = false,
    val equippedFrame: String = "",
    val isOfficialReseller: Boolean = false,
    val resellerTitle: String = "",
    val familyId: String = "",
    val familyTag: String = "",
    val familyCrest: String = "",
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val coupleSlot: IntimacySlot? = null,
    val friendSlots: List<IntimacySlot> = emptyList()
)

data class VoiceSeat(
    val seatNumber: Int,
    val occupant: UserProfile? = null,
    val isHost: Boolean = false,
    val isLocked: Boolean = false,
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val isTop2: Boolean = false,
    val haloGold: Boolean = true,
    val peerId: String = ""
)

data class RoomSummary(
    val id: String,
    val voiceClubId: String,
    val title: String,
    val headline: String,
    val statusLine: String,
    val onlineCount: Int = 0,
    val memberCountLabel: String = "0",
    val memberCountExact: String = "0",
    val followersLabel: String = "Live",
    val roomLevel: String = "Lv.1",
    @DrawableRes val coverResId: Int,
    val category: String,
    val isVerified: Boolean,
    val isVip: Boolean,
    val isMyRoom: Boolean,
    val seatedAvatars: List<AvatarVisual> = emptyList(),
    val defaultTheme: StageLightingTheme,
    val hostAuthUid: String = "",
    val hostNumericId: String = "",
    val roomAvatar: String = "",
    val backgroundThemeId: String = DEFAULT_ROOM_BACKGROUND_THEME_ID,
    val isPrivate: Boolean = false,
    val roomPin: String = ""
) {
    /** Permanent 6-digit numeric Room ID shown everywhere in the UI. */
    val displayRoomId: String
        get() = when {
            id.matches(Regex("^[1-9][0-9]{5}$")) -> id
            voiceClubId.matches(Regex("^[1-9][0-9]{5}$")) -> voiceClubId
            else -> voiceClubId.filter { it.isDigit() }.take(6).ifBlank { id }
        }
}

data class RoundWinnerSummary(
    val userId: String,
    val nickname: String,
    val avatar: AvatarVisual,
    val payout: Int
)

data class ChatMessage(
    val id: String,
    val author: UserProfile,
    val text: String,
    val isGiftLog: Boolean = false,
    val giftEmoji: String? = null,
    val luckyPocketId: String? = null,
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val isEntryBanner: Boolean = false
)

data class SvipEntryBannerEvent(
    val id: String,
    val userId: String,
    val username: String,
    val svipLevel: Int,
    val avatar: AvatarVisual,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class GiftCategory(val label: String) {
    RECENT("Recent"),
    HOT("Hot"),
    ACTIVITY("Activity"),
    SVIP_GIFTS("SVIP Gifts"),
    SVIP("SVIP"),
    LOCAL("Local"),
    NOBLE("Noble")
}

enum class GiftAnimationType {
    HEART_SPIN,
    SOCCER_BOUNCE,
    GOLDEN_TREE,
    DIAMOND_SHOWER
}

data class GiftItem(
    val id: String,
    val name: String,
    val price: Int,
    val category: GiftCategory,
    val badge: String? = null,
    val emoji: String,
    val accentColor: Color,
    val animationType: GiftAnimationType,
    val requiredSvipLevel: Int = 0
)

data class Active3DGiftEffect(
    val id: Long,
    val gift: GiftItem,
    val targetSeatIndex: Int, // 0..11, or -1 for all/center stage
    val quantity: Int,
    val startTimeMs: Long,
    val durationMs: Long = 2600L
)

enum class GiftOverlayTier(val durationMs: Long, val badgeLabel: String) {
    TIER_1_ARC(durationMs = 2500L, badgeLabel = "3D GIFT"),
    TIER_2_SHOWCASE(durationMs = 4000L, badgeLabel = "LUXURY"),
    TIER_3_SVIP(durationMs = 6000L, badgeLabel = "SVIP SHOWCASE"),
    TIER_4_NOBLE(durationMs = 8000L, badgeLabel = "NOBLE FINALE"),
    TIER_5_MEGA_TAKEOVER(durationMs = 8000L, badgeLabel = "ROYAL TAKEOVER")
}

fun GiftItem.overlayTier(): GiftOverlayTier? = when {
    price <= 10 -> null
    price < 1_000 -> GiftOverlayTier.TIER_1_ARC
    price < 10_000 -> GiftOverlayTier.TIER_2_SHOWCASE
    price < 100_000 -> GiftOverlayTier.TIER_3_SVIP
    price < 500_000 -> GiftOverlayTier.TIER_4_NOBLE
    else -> GiftOverlayTier.TIER_5_MEGA_TAKEOVER
}

data class QueuedTieredGiftEffect(
    val id: String,
    val gift: GiftItem,
    val senderUid: String,
    val senderName: String,
    val recipientUid: String = "",
    val recipientName: String,
    val senderProfile: UserProfile? = null,
    val recipientProfile: UserProfile? = null,
    val targetSeatIndex: Int, // 0..11, or -1 for center stage / all seated
    val quantity: Int,
    val tier: GiftOverlayTier,
    val durationMs: Long = tier.durationMs,
    val comboCount: Int = 0,
    val startTimeMs: Long = 0L
)

data class WheelSegment(
    val label: String,
    val emoji: String,
    val multiplier: Int,
    val color: Color
)

data class GameCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val ribbon: String?,
    val ribbonColor: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val iconEmoji: String,
    val accentEmoji: String,
    val segments: List<WheelSegment>,
    val isFeatured: Boolean = false
)
