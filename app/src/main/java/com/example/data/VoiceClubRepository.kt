package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.voiceClubDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voice_club_local_prefs"
)

data class PersistedLocalPrefs(
    val isSpeakerMuted: Boolean = false,
    val recentGiftIds: List<String> = listOf("kiss", "diamond_pock", "golden_tree"),
    val followedUserIds: Set<String> = emptySet(),
    val lastDailyPopupDate: String = ""
)

class VoiceClubPersistence(private val context: Context) {

    private object Keys {
        val SPEAKER_MUTED = booleanPreferencesKey("speaker_muted")
        val RECENT_GIFTS = stringPreferencesKey("recent_gifts")
        val FOLLOWED_USERS = stringPreferencesKey("followed_users")
        val LAST_DAILY_POPUP_DATE = stringPreferencesKey("last_daily_popup_date")
    }

    val persistedPrefs: Flow<PersistedLocalPrefs> = context.voiceClubDataStore.data.map { prefs ->
        val recentRaw = prefs[Keys.RECENT_GIFTS]
        val recentList = if (recentRaw == null) {
            listOf("kiss", "diamond_pock", "golden_tree")
        } else {
            recentRaw.split(",").filter { it.isNotBlank() }
        }
        val followedRaw = prefs[Keys.FOLLOWED_USERS]
        val followedSet = if (followedRaw.isNullOrBlank()) {
            emptySet()
        } else {
            followedRaw.split(",").filter { it.isNotBlank() }.toSet()
        }
        PersistedLocalPrefs(
            isSpeakerMuted = prefs[Keys.SPEAKER_MUTED] ?: false,
            recentGiftIds = recentList,
            followedUserIds = followedSet,
            lastDailyPopupDate = prefs[Keys.LAST_DAILY_POPUP_DATE].orEmpty()
        )
    }

    suspend fun save(prefsState: PersistedLocalPrefs) {
        context.voiceClubDataStore.edit { prefs ->
            prefs[Keys.SPEAKER_MUTED] = prefsState.isSpeakerMuted
            prefs[Keys.RECENT_GIFTS] = prefsState.recentGiftIds.take(8).joinToString(",")
            prefs[Keys.FOLLOWED_USERS] = prefsState.followedUserIds.joinToString(",")
            prefs[Keys.LAST_DAILY_POPUP_DATE] = prefsState.lastDailyPopupDate
        }
    }

    suspend fun saveLastDailyPopupDate(dateKey: String) {
        context.voiceClubDataStore.edit { prefs ->
            prefs[Keys.LAST_DAILY_POPUP_DATE] = dateKey
        }
    }
}

object VoiceClubCatalog {

    val filterTabs = listOf("Trending", "Nearby", "लूडो", "टैलेंट शो")

    /**
     * Curated lounge templates — all live counts, seated avatars, and status lines
     * start honestly at 0 / empty and populate purely from real Firebase live presence.
     */
    val rooms: List<RoomSummary> = listOf(
        RoomSummary(
            id = "room_sunset",
            voiceClubId = "435623",
            title = "Desert Sunset Lounge",
            headline = "✨ Golden Hour Open Mic • Live 3D Amphitheater",
            statusLine = "0 live members — tap to join and take Host Mic",
            onlineCount = 0,
            memberCountLabel = "0",
            memberCountExact = "0",
            followersLabel = "Live",
            roomLevel = "Lv.1",
            coverResId = R.drawable.img_room_sunset_1797094980339,
            category = "Trending",
            isVerified = true,
            isVip = true,
            isMyRoom = true,
            seatedAvatars = emptyList(),
            defaultTheme = StageLightingTheme.DESERT_SUNSET
        ),
        RoomSummary(
            id = "room_neon",
            voiceClubId = "882910",
            title = "Neon Talent Show",
            headline = "🎤 Live Singing & Music Stage • Open Pedestals",
            statusLine = "0 live members — tap to open the stage",
            onlineCount = 0,
            memberCountLabel = "0",
            memberCountExact = "0",
            followersLabel = "Live",
            roomLevel = "Lv.1",
            coverResId = R.drawable.img_room_party_1797094979432,
            category = "टैलेंट शो",
            isVerified = true,
            isVip = true,
            isMyRoom = true,
            seatedAvatars = emptyList(),
            defaultTheme = StageLightingTheme.NEON_NIGHT
        ),
        RoomSummary(
            id = "room_royal",
            voiceClubId = "519034",
            title = "Royal Mehfil 24x7",
            headline = "👑 Friendship, Shayari & Late-Night Voice Chill",
            statusLine = "0 live members — tap to join live",
            onlineCount = 0,
            memberCountLabel = "0",
            memberCountExact = "0",
            followersLabel = "Live",
            roomLevel = "Lv.1",
            coverResId = R.drawable.img_profile_cover_1797094978564,
            category = "Nearby",
            isVerified = true,
            isVip = false,
            isMyRoom = true,
            seatedAvatars = emptyList(),
            defaultTheme = StageLightingTheme.ROYAL_GOLD_BLUE
        ),
        RoomSummary(
            id = "room_ludo",
            voiceClubId = "774120",
            title = "Ludo & Food Ring Adda",
            headline = "🎲 Voice Hangout & Synchronized 25s Food-Ring Club",
            statusLine = "0 live members — tap to play & talk live",
            onlineCount = 0,
            memberCountLabel = "0",
            memberCountExact = "0",
            followersLabel = "Live",
            roomLevel = "Lv.1",
            coverResId = R.drawable.img_game_delicious_1797094981103,
            category = "लूडो",
            isVerified = false,
            isVip = true,
            isMyRoom = false,
            seatedAvatars = emptyList(),
            defaultTheme = StageLightingTheme.ROYAL_GOLD_BLUE
        )
    )

    val gifts: List<GiftItem> = listOf(
        // Existing 1-10 diamond quick gifts (preserved as-is)
        GiftItem("kiss", "Kiss", 1, GiftCategory.HOT, null, "💋", Color(0xFFFF4D8D), GiftAnimationType.HEART_SPIN),
        GiftItem("football", "Football", 5, GiftCategory.HOT, null, "⚽", Color(0xFF22C55E), GiftAnimationType.SOCCER_BOUNCE),
        GiftItem("my_love", "my love", 9, GiftCategory.HOT, null, "❤️", Color(0xFFEF4444), GiftAnimationType.HEART_SPIN),
        GiftItem("diamond_pock", "Diamond Pock..", 10, GiftCategory.HOT, "330X", "💎", Color(0xFF38BDF8), GiftAnimationType.DIAMOND_SHOWER),

        // Hot / Starter tier (50 - 999)
        GiftItem("rose_burst", "Rose Burst", 50, GiftCategory.HOT, "HOT", "🌹", Color(0xFFFB7185), GiftAnimationType.HEART_SPIN),
        GiftItem("lucky_coin_rain", "Lucky Coin Rain", 75, GiftCategory.HOT, null, "🪙", Color(0xFFFBBF24), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("shooting_star", "Shooting Star", 99, GiftCategory.HOT, null, "💫", Color(0xFF60A5FA), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("stargaze", "Stargaze", 129, GiftCategory.HOT, null, "🌠", Color(0xFF818CF8), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("firework_bouquet", "Firework Bouquet", 299, GiftCategory.HOT, null, "💐", Color(0xFFF472B6), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("marry_me", "Marry Me Ring", 520, GiftCategory.HOT, "520", "💍", Color(0xFFEC4899), GiftAnimationType.HEART_SPIN),
        GiftItem("golden_tree", "Golden Tree", 977, GiftCategory.HOT, null, "🌳", Color(0xFFF59E0B), GiftAnimationType.GOLDEN_TREE),

        // Luxury tier (1,000 - 9,999) + Activity quick gifts under Activity tab
        GiftItem("romance", "Romance Carousel", 1177, GiftCategory.ACTIVITY, "LUX", "🎠", Color(0xFFE11D48), GiftAnimationType.HEART_SPIN),
        GiftItem("sports_car_drift", "Sports Car Drift", 2500, GiftCategory.ACTIVITY, "LUX", "🏎️", Color(0xFFEF4444), GiftAnimationType.SOCCER_BOUNCE),
        GiftItem("neon_crown", "Neon Crown", 5000, GiftCategory.ACTIVITY, "LUX", "👑", Color(0xFF22D3EE), GiftAnimationType.GOLDEN_TREE),
        GiftItem("phoenix_rise", "Phoenix Rise", 9999, GiftCategory.ACTIVITY, "RARE", "🔥", Color(0xFFF97316), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("fireworks", "Sky Burst", 49, GiftCategory.ACTIVITY, "HOT", "🎆", Color(0xFFFB923C), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("trophy", "Hourly Cup", 199, GiftCategory.ACTIVITY, "2X", "🏆", Color(0xFFFACC15), GiftAnimationType.GOLDEN_TREE),

        // Exclusive "SVIP Gifts" tab (locked for regular users, unlocked by SVIP tier)
        GiftItem("svip_imperial_crown", "Imperial Crown", 12000, GiftCategory.SVIP_GIFTS, "SVIP 1+", "👑", Color(0xFFFFD54F), GiftAnimationType.GOLDEN_TREE, requiredSvipLevel = 1),
        GiftItem("svip_golden_yacht", "Golden Yacht", 35000, GiftCategory.SVIP_GIFTS, "SVIP 4+", "🛥️", Color(0xFF38BDF8), GiftAnimationType.DIAMOND_SHOWER, requiredSvipLevel = 4),
        GiftItem("svip_diamond_dragon", "Diamond Dragon", 75000, GiftCategory.SVIP_GIFTS, "SVIP 7+", "🐉", Color(0xFFF97316), GiftAnimationType.GOLDEN_TREE, requiredSvipLevel = 7),
        GiftItem("svip_emperor_castle", "Emperor Castle", 150000, GiftCategory.SVIP_GIFTS, "SVIP 10", "🏰", Color(0xFFDC2626), GiftAnimationType.GOLDEN_TREE, requiredSvipLevel = 10),

        // SVIP tier (10,000 - 99,999)
        GiftItem("luxury_yacht", "Luxury Yacht", 15000, GiftCategory.SVIP, "SVIP", "🛥️", Color(0xFF38BDF8), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("diamond_castle", "Diamond Castle", 25000, GiftCategory.SVIP, "SVIP", "🏰", Color(0xFF818CF8), GiftAnimationType.GOLDEN_TREE),
        GiftItem("golden_dragon", "Golden Dragon", 50000, GiftCategory.SVIP, "SVIP", "🐉", Color(0xFFF59E0B), GiftAnimationType.GOLDEN_TREE),
        GiftItem("helicopter_entry", "Helicopter Entry", 88888, GiftCategory.SVIP, "888", "🚁", Color(0xFF2DD4BF), GiftAnimationType.DIAMOND_SHOWER),

        // Local tab (existing 1-10 quick & regional gifts preserved)
        GiftItem("chai", "Masala Chai", 5, GiftCategory.LOCAL, null, "☕", Color(0xFFD97706), GiftAnimationType.SOCCER_BOUNCE),
        GiftItem("diya", "Golden Diya", 29, GiftCategory.LOCAL, "IN", "🪔", Color(0xFFF97316), GiftAnimationType.GOLDEN_TREE),

        // Noble tier (100,000 - 1,000,000)
        GiftItem("royal_palace_finale", "Royal Palace Finale", 100000, GiftCategory.NOBLE, "NOBLE", "🏯", Color(0xFFA855F7), GiftAnimationType.GOLDEN_TREE),
        GiftItem("galaxy_supernova", "Galaxy Supernova", 250000, GiftCategory.NOBLE, "MYTH", "🌌", Color(0xFF6366F1), GiftAnimationType.DIAMOND_SHOWER),
        GiftItem("sovereign_lion_throne", "Sovereign Lion & Throne", 500000, GiftCategory.NOBLE, "KING", "🦁", Color(0xFFF59E0B), GiftAnimationType.GOLDEN_TREE),
        GiftItem("imperial_universe", "Imperial Universe", 1000000, GiftCategory.NOBLE, "MAX", "🪐", Color(0xFFEC4899), GiftAnimationType.DIAMOND_SHOWER)
    )

    fun buildEmptySeats(): List<VoiceSeat> = (1..12).map { num ->
        VoiceSeat(
            seatNumber = num,
            occupant = null,
            isHost = num == 1,
            isLocked = false,
            isSpeaking = false,
            isMuted = false,
            isTop2 = num == 2,
            haloGold = num % 2 == 1 || num == 2
        )
    }

    val deliciousGame: GameCardItem = GameCardItem(
        id = "delicious",
        title = "Delicious",
        subtitle = "LIVE 25S SYNC",
        ribbon = "Hot",
        ribbonColor = Color(0xFFFF3B30),
        gradientStart = Color(0xFFFFE047),
        gradientEnd = Color(0xFFFF9F1C),
        iconEmoji = "🍔",
        accentEmoji = "🍕",
        isFeatured = true,
        segments = listOf(
            WheelSegment("Hot Dog", "🌭", 10, Color(0xFFFF7A00)),
            WheelSegment("Skewer", "🍢", 15, Color(0xFFEF4444)),
            WheelSegment("Ham", "🍖", 25, Color(0xFFEC4899)),
            WheelSegment("Steak", "🥩", 45, Color(0xFF9333EA)),
            WheelSegment("Carrot", "🥕", 5, Color(0xFF06B6D4)),
            WheelSegment("Corn", "🌽", 5, Color(0xFF2563EB)),
            WheelSegment("Cabbage", "🥬", 5, Color(0xFF10B981)),
            WheelSegment("Tomato", "🍅", 5, Color(0xFFF59E0B))
        )
    )

    val games: List<GameCardItem> = listOf(deliciousGame)
}
