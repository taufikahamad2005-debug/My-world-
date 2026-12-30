package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SvipEntryBannerEvent
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class SvipEntryShowcaseMeta(
    val level: Int,
    val title: String,
    val subtitle: String,
    @DrawableRes val creatureResId: Int,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val bannerDark: Color,
    val bannerMid: Color,
    val bannerRim: Color,
    val bannerTextStart: Color,
    val bannerTextEnd: Color,
    val shieldStart: Color,
    val shieldEnd: Color,
    val symbol: String
)

fun svipEntryShowcaseMeta(level: Int): SvipEntryShowcaseMeta = when (level.coerceIn(1, 10)) {
    1 -> SvipEntryShowcaseMeta(
        level = 1,
        title = "Emerald Nine-Tailed Spirit",
        subtitle = "Mint Energy Trails • Silver-Green Banner",
        creatureResId = R.drawable.img_svip1_emerald_fox_1797849484364,
        primary = Color(0xFF10B981),
        secondary = Color(0xFFD1FAE5),
        accent = Color(0xFF6EE7B7),
        bgTop = Color(0x88042F22),
        bgBottom = Color(0x4402140F),
        bannerDark = Color(0xE8062B20),
        bannerMid = Color(0xEE107C58),
        bannerRim = Color(0xFFA7F3D0),
        bannerTextStart = Color(0xFFFFFFFF),
        bannerTextEnd = Color(0xFF6EE7B7),
        shieldStart = Color(0xFF34D399),
        shieldEnd = Color(0xFF047857),
        symbol = "🦊"
    )
    2 -> SvipEntryShowcaseMeta(
        level = 2,
        title = "Frost-Flame Wolf",
        subtitle = "Electric Lightning • Fire Sparks",
        creatureResId = R.drawable.img_svip2_frost_wolf_1797849485862,
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFFFDE68A),
        accent = Color(0xFFFB923C),
        bgTop = Color(0x88072342),
        bgBottom = Color(0x44041021),
        bannerDark = Color(0xEC08223C),
        bannerMid = Color(0xF00B4A7D),
        bannerRim = Color(0xFFFBBF24),
        bannerTextStart = Color(0xFFE0F2FE),
        bannerTextEnd = Color(0xFFFCD34D),
        shieldStart = Color(0xFF7DD3FC),
        shieldEnd = Color(0xFF0369A1),
        symbol = "🐺"
    )
    3 -> SvipEntryShowcaseMeta(
        level = 3,
        title = "Mystic Violet Serpent",
        subtitle = "Magenta Energy Waves • Royal Violet Banner",
        creatureResId = R.drawable.img_svip3_violet_serpent_1797849485292,
        primary = Color(0xFFC084FC),
        secondary = Color(0xFFF5D0FE),
        accent = Color(0xFFE879F9),
        bgTop = Color(0x882E0F4E),
        bgBottom = Color(0x44120521),
        bannerDark = Color(0xEC240B3B),
        bannerMid = Color(0xF06B21A8),
        bannerRim = Color(0xFFF0ABFC),
        bannerTextStart = Color(0xFFFFFFFF),
        bannerTextEnd = Color(0xFFE879F9),
        shieldStart = Color(0xFFD8B4FE),
        shieldEnd = Color(0xFF6B21A8),
        symbol = "🐍"
    )
    4 -> SvipEntryShowcaseMeta(
        level = 4,
        title = "Crimson-Magenta Pegasus",
        subtitle = "Starlight Bursts • Ruby-Magenta Banner",
        creatureResId = R.drawable.img_svip4_crimson_pegasus_1797849485938,
        primary = Color(0xFFEC4899),
        secondary = Color(0xFFFCE7F3),
        accent = Color(0xFFF43F5E),
        bgTop = Color(0x88420822),
        bgBottom = Color(0x441B030F),
        bannerDark = Color(0xEC38071D),
        bannerMid = Color(0xF09D174D),
        bannerRim = Color(0xFFF9A8D4),
        bannerTextStart = Color(0xFFFFF1F2),
        bannerTextEnd = Color(0xFFF9A8D4),
        shieldStart = Color(0xFFF472B6),
        shieldEnd = Color(0xFF9F1239),
        symbol = "🦄"
    )
    5 -> SvipEntryShowcaseMeta(
        level = 5,
        title = "Blazing Inferno Phoenix",
        subtitle = "Flame Wings & Embers • Molten Gold-Crimson",
        creatureResId = R.drawable.img_svip5_inferno_phoenix_1797849486043,
        primary = Color(0xFFFF6D00),
        secondary = Color(0xFFFEF08A),
        accent = Color(0xFFEF4444),
        bgTop = Color(0x94430D04),
        bgBottom = Color(0x441D0502),
        bannerDark = Color(0xEE350B04),
        bannerMid = Color(0xF09A3412),
        bannerRim = Color(0xFFFDE047),
        bannerTextStart = Color(0xFFFFFBEB),
        bannerTextEnd = Color(0xFFFDBA74),
        shieldStart = Color(0xFFFBBF24),
        shieldEnd = Color(0xFFB91C1C),
        symbol = "🔥"
    )
    6 -> SvipEntryShowcaseMeta(
        level = 6,
        title = "Golden Flame Tiger",
        subtitle = "Solar Flames • Heavy Sculpted Gold Banner",
        creatureResId = R.drawable.img_svip6_golden_tiger_1797849507877,
        primary = Color(0xFFF59E0B),
        secondary = Color(0xFFFEF9C3),
        accent = Color(0xFFEA580C),
        bgTop = Color(0x943C2004),
        bgBottom = Color(0x44190B02),
        bannerDark = Color(0xF02B1904),
        bannerMid = Color(0xF292400E),
        bannerRim = Color(0xFFFDE68A),
        bannerTextStart = Color(0xFFFFFBEB),
        bannerTextEnd = Color(0xFFFACC15),
        shieldStart = Color(0xFFFDE047),
        shieldEnd = Color(0xFFB45309),
        symbol = "🐅"
    )
    7 -> SvipEntryShowcaseMeta(
        level = 7,
        title = "Celestial Sun Lion",
        subtitle = "Starburst Shockwaves • Gold-Purple Royal",
        creatureResId = R.drawable.img_svip7_sun_lion_1797849506195,
        primary = Color(0xFFFDE047),
        secondary = Color(0xFFFFFFFF),
        accent = Color(0xFF9333EA),
        bgTop = Color(0x992D144E),
        bgBottom = Color(0x4D170A03),
        bannerDark = Color(0xF0220E38),
        bannerMid = Color(0xF25B21B6),
        bannerRim = Color(0xFFFDE047),
        bannerTextStart = Color(0xFFFFFFFF),
        bannerTextEnd = Color(0xFFFDE047),
        shieldStart = Color(0xFFFEF08A),
        shieldEnd = Color(0xFF6D28D9),
        symbol = "🦁"
    )
    8 -> SvipEntryShowcaseMeta(
        level = 8,
        title = "Infernal Gold-Black Dragon",
        subtitle = "Fire Vortices • Black-Gold Imperial Banner",
        creatureResId = R.drawable.img_svip8_infernal_dragon_1797849509458,
        primary = Color(0xFFFACC15),
        secondary = Color(0xFFFFEDD5),
        accent = Color(0xFFF97316),
        bgTop = Color(0xAA170E05),
        bgBottom = Color(0x66060402),
        bannerDark = Color(0xF50B0907),
        bannerMid = Color(0xF23A2408),
        bannerRim = Color(0xFFFACC15),
        bannerTextStart = Color(0xFFFFFBEB),
        bannerTextEnd = Color(0xFFF59E0B),
        shieldStart = Color(0xFFFDE047),
        shieldEnd = Color(0xFF1C1917),
        symbol = "🐉"
    )
    9 -> SvipEntryShowcaseMeta(
        level = 9,
        title = "Rainbow Imperial Dragon",
        subtitle = "Prismatic Crown Crest • Jeweled Gold Banner",
        creatureResId = R.drawable.img_svip9_rainbow_dragon_1797849508032,
        primary = Color(0xFF22D3EE),
        secondary = Color(0xFFFDE047),
        accent = Color(0xFFF43F5E),
        bgTop = Color(0x99161436),
        bgBottom = Color(0x55060814),
        bannerDark = Color(0xF2151226),
        bannerMid = Color(0xF00E7490),
        bannerRim = Color(0xFFFDE047),
        bannerTextStart = Color(0xFFE0F2FE),
        bannerTextEnd = Color(0xFFFDE047),
        shieldStart = Color(0xFF67E8F9),
        shieldEnd = Color(0xFFBE123C),
        symbol = "👑"
    )
    else -> SvipEntryShowcaseMeta(
        level = 10,
        title = "Supreme Celestial Warrior",
        subtitle = "Twin Golden Dragons • Diamond-Gold Crown",
        creatureResId = R.drawable.img_svip10_celestial_warrior_1797849507338,
        primary = Color(0xFFFFD700),
        secondary = Color(0xFFFFFFFF),
        accent = Color(0xFFF59E0B),
        bgTop = Color(0xC83C1F04),
        bgBottom = Color(0x990A0503),
        bannerDark = Color(0xF8221303),
        bannerMid = Color(0xF57C4706),
        bannerRim = Color(0xFFFFF3B0),
        bannerTextStart = Color(0xFFFFFFFF),
        bannerTextEnd = Color(0xFFFFD700),
        shieldStart = Color(0xFFFFFBEB),
        shieldEnd = Color(0xFFB45309),
        symbol = "⚔️"
    )
}

/**
 * Memory-safe LRU cache converting pure-black backdrop creature art to crisp
 * alpha-transparent ImageBitmaps so SVIP entries float seamlessly over any room.
 */
private object SvipCreatureBitmapCache {
    private val cache = LruCache<Int, ImageBitmap>(10)

    suspend fun loadTransparent(context: Context, @DrawableRes resId: Int): ImageBitmap? {
        cache.get(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val raw = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return@runCatching null
                val scaled = if (raw.width > 520 || raw.height > 520) {
                    Bitmap.createScaledBitmap(raw, 520, 520, true).also {
                        if (it !== raw) raw.recycle()
                    }
                } else raw

                val w = scaled.width
                val h = scaled.height
                val pixels = IntArray(w * h)
                scaled.getPixels(pixels, 0, w, 0, 0, w, h)
                scaled.recycle()

                val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val cx = w / 2f
                val cy = h / 2f
                val maxR = minOf(w, h) * 0.50f

                for (y in 0 until h) {
                    val dy = y - cy
                    val rowOffset = y * w
                    for (x in 0 until w) {
                        val dx = x - cx
                        val distNorm = kotlin.math.sqrt(dx * dx + dy * dy) / maxR
                        val edgeFade = if (distNorm > 0.78f) {
                            (1f - ((distNorm - 0.78f) / 0.22f)).coerceIn(0f, 1f)
                        } else 1f

                        val c = pixels[rowOffset + x]
                        val r = (c ushr 16) and 0xFF
                        val g = (c ushr 8) and 0xFF
                        val b = c and 0xFF
                        val lum = max(r, max(g, b))

                        // Smoothstep luminance-to-alpha removes black background completely
                        val rawA = when {
                            lum <= 14 -> 0f
                            lum >= 78 -> 1f
                            else -> (lum - 14f) / 64f
                        }
                        val finalA = (rawA * rawA * (3f - 2f * rawA) * edgeFade).coerceIn(0f, 1f)
                        val alphaInt = (finalA * 255f).toInt()
                        if (alphaInt == 0) {
                            pixels[rowOffset + x] = 0
                        } else {
                            // Subtle radiance lift so colors glow brightly over dark/lit room themes
                            val lift = if (rawA > 0.05f) (1.0f / (0.65f + 0.35f * rawA)).coerceAtMost(1.38f) else 1f
                            val nr = (r * lift).toInt().coerceIn(0, 255)
                            val ng = (g * lift).toInt().coerceIn(0, 255)
                            val nb = (b * lift).toInt().coerceIn(0, 255)
                            pixels[rowOffset + x] = (alphaInt shl 24) or (nr shl 16) or (ng shl 8) or nb
                        }
                    }
                }
                out.setPixels(pixels, 0, w, 0, 0, w, h)
                val img = out.asImageBitmap()
                cache.put(resId, img)
                img
            }.getOrNull()
        }
    }
}

/**
 * IMO-Style Layered SVIP 1–10 Room Entry Showcase Overlay.
 * Non-blocking pass-through (`fillMaxSize`, zero pointer consumers) so users can
 * keep tapping mic seats and typing chat while the 4.5s mythical entrance plays.
 */
@Composable
fun SvipEntryRideShowcaseOverlay(
    event: SvipEntryBannerEvent?,
    queuedCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    AnimatedContent(
        targetState = event,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(320))
        },
        label = "svip_imo_entry_host",
        modifier = modifier.fillMaxSize()
    ) { active ->
        if (active == null) return@AnimatedContent
        val level = active.svipLevel.coerceIn(1, 10)
        val meta = remember(level) { svipEntryShowcaseMeta(level) }
        val progress = remember(active.id) { Animatable(0f) }

        val creatureBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = meta.creatureResId) {
            value = SvipCreatureBitmapCache.loadTransparent(context, meta.creatureResId)
        }

        LaunchedEffect(active.id) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 4500, easing = LinearEasing)
            )
        }

        val p = progress.value
        val envelope = when {
            p < 0.08f -> FastOutSlowInEasing.transform(p / 0.08f)
            p > 0.87f -> ((1f - p) / 0.13f).coerceIn(0f, 1f)
            else -> 1f
        }
        val isSupreme = level == 10
        val enterEase = FastOutSlowInEasing.transform((p / 0.18f).coerceIn(0f, 1f))
        val bounceScale = when {
            p < 0.14f -> 0.45f + 0.67f * FastOutSlowInEasing.transform(p / 0.14f)
            p < 0.24f -> 1.12f - 0.12f * ((p - 0.14f) / 0.10f)
            else -> 1.0f + sin(p * 10f) * 0.028f
        }
        val floatY = sin(p * 9f) * 7f
        val swayYDeg = sin(p * 5.2f) * if (isSupreme) 6f else 8f
        val creatureSize: Dp = when {
            isSupreme -> 320.dp
            level >= 8 -> 286.dp
            level >= 5 -> 266.dp
            else -> 244.dp
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(envelope)
        ) {
            // Subtle atmospheric backdrop (full-screen divine glow for SVIP 10, centered aura for 1..9)
            if (isSupreme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xBB4B2304),
                                    Color(0xAA1F0E03),
                                    Color(0x88040202)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(meta.bgTop, meta.bgBottom, Color.Transparent)
                            )
                        )
                )
            }

            // Layer 1 (Back VFX): Rotating halos, divine beams, lightning arcs, vortexes
            when (level) {
                1 -> Svip1FoxBackVfx(p = p, meta = meta)
                2 -> Svip2WolfBackVfx(p = p, meta = meta)
                3 -> Svip3SerpentBackVfx(p = p, meta = meta)
                4 -> Svip4PegasusBackVfx(p = p, meta = meta)
                5 -> Svip5PhoenixBackVfx(p = p, meta = meta)
                6 -> Svip6TigerBackVfx(p = p, meta = meta)
                7 -> Svip7LionBackVfx(p = p, meta = meta)
                8 -> Svip8InfernalDragonBackVfx(p = p, meta = meta)
                9 -> Svip9RainbowDragonBackVfx(p = p, meta = meta)
                else -> Svip10WarriorBackVfx(p = p, meta = meta)
            }

            // Centered IMO-Style 2-Layer Entrance Stack positioned above chat/mic area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (isSupreme) 44.dp else 72.dp, start = 12.dp, end = 12.dp)
            ) {
                // (A) Top Animated Mythical Creature / Aura Showcase
                Box(
                    modifier = Modifier.size(creatureSize),
                    contentAlignment = Alignment.Center
                ) {
                    // Pulsing radiant core behind creature
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pulse = 0.85f + 0.15f * sin(p * 14f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    meta.secondary.copy(alpha = (if (isSupreme) 0.56f else 0.36f) * pulse),
                                    meta.primary.copy(alpha = 0.28f * pulse),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.54f
                            ),
                            radius = size.minDimension * 0.54f,
                            center = center
                        )
                    }

                    val bmp = creatureBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = meta.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = bounceScale
                                    scaleY = bounceScale
                                    translationY = floatY
                                    rotationY = swayYDeg
                                    cameraDistance = 14f * density
                                }
                        )
                    } else {
                        Text(
                            text = meta.symbol,
                            fontSize = if (isSupreme) 96.sp else 78.sp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = bounceScale
                                scaleY = bounceScale
                                translationY = floatY
                            }
                        )
                    }

                    // Front sparkles & rim burst sheen
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (p in 0.08f..0.28f) {
                            val flash = sin(((p - 0.08f) / 0.20f) * PI).toFloat()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.45f * flash),
                                        meta.secondary.copy(alpha = 0.25f * flash),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.48f
                                ),
                                radius = size.minDimension * 0.48f,
                                center = center
                            )
                        }
                    }
                }

                // (B) Bottom Ornate Metallic Ribbon Banner overlapping creature bottom edge slightly
                ImoMetallicRibbonBanner(
                    event = active,
                    meta = meta,
                    progress = p,
                    enterEase = enterEase,
                    modifier = Modifier
                        .offset(y = if (isSupreme) (-18).dp else (-14).dp)
                        .graphicsLayer {
                            translationX = (1f - enterEase) * 80f
                            alpha = (p / 0.14f).coerceIn(0f, 1f)
                        }
                )
            }

            // Layer 2 (Front VFX): Floating sparkles, embers, energy trails, diamond bursts
            when (level) {
                1 -> Svip1FoxFrontVfx(p = p, meta = meta)
                2 -> Svip2WolfFrontVfx(p = p, meta = meta)
                3 -> Svip3SerpentFrontVfx(p = p, meta = meta)
                4 -> Svip4PegasusFrontVfx(p = p, meta = meta)
                5 -> Svip5PhoenixFrontVfx(p = p, meta = meta)
                6 -> Svip6TigerFrontVfx(p = p, meta = meta)
                7 -> Svip7LionFrontVfx(p = p, meta = meta)
                8 -> Svip8InfernalDragonFrontVfx(p = p, meta = meta)
                9 -> Svip9RainbowDragonFrontVfx(p = p, meta = meta)
                else -> Svip10WarriorFrontVfx(p = p, meta = meta)
            }

            // Queue count indicator when back-to-back SVIP arrivals are pending
            if (queuedCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 112.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xD80A0E1A))
                        .border(1.dp, meta.bannerRim.copy(alpha = 0.78f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "+$queuedCount more SVIP arrival(s) queued",
                        color = meta.secondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Ornate IMO-style metallic ribbon banner directly beneath the mythical creature showcase.
 * Features the glowing [SVIP X] shield badge on the left, user DP, and bold metallic
 * gradient text reading "{User Name} is coming...".
 */
@Composable
private fun ImoMetallicRibbonBanner(
    event: SvipEntryBannerEvent,
    meta: SvipEntryShowcaseMeta,
    progress: Float,
    enterEase: Float,
    modifier: Modifier = Modifier
) {
    val level = event.svipLevel.coerceIn(1, 10)
    val isSupreme = level == 10
    val isHighRoyal = level >= 7
    val bannerHeight = if (isSupreme) 66.dp else 54.dp
    val bannerMinW = if (isSupreme) 304.dp else 258.dp
    val bannerMaxW = if (isSupreme) 380.dp else 334.dp

    Box(
        modifier = modifier
            .widthIn(min = bannerMinW, max = bannerMaxW)
            .height(bannerHeight + if (isSupreme) 20.dp else 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Full metallic swallowtail ribbon drawn via Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val notch = if (isSupreme) 20.dp.toPx() else 14.dp.toPx()
            val inset = 12.dp.toPx()

            val ribbon = Path().apply {
                moveTo(0f, h * 0.14f)
                lineTo(w - notch, h * 0.14f)
                lineTo(w, h * 0.50f)
                lineTo(w - notch, h * 0.86f)
                lineTo(0f, h * 0.86f)
                lineTo(inset * 0.5f, h * 0.50f)
                close()
            }

            // Outer glowing metallic drop halo
            drawPath(
                path = ribbon,
                color = meta.bannerRim.copy(alpha = if (isSupreme) 0.55f else 0.35f),
                style = Stroke(width = if (isSupreme) 8.dp.toPx() else 5.dp.toPx(), join = StrokeJoin.Round)
            )

            // Main sculpted metallic gradient body
            val bodyBrush = if (level == 9) {
                Brush.horizontalGradient(
                    listOf(
                        Color(0xF51A102B),
                        Color(0xF00E7490),
                        Color(0xF07E22CE),
                        Color(0xF0BE123C),
                        Color(0xF51A102B)
                    )
                )
            } else {
                Brush.horizontalGradient(
                    listOf(meta.bannerDark, meta.bannerMid, meta.bannerDark, meta.bannerMid.copy(alpha = 0.85f))
                )
            }
            drawPath(path = ribbon, brush = bodyBrush)

            // Animated sweeping light sheen across ribbon
            val sheenX = (-0.25f + 1.5f * ((progress * 1.6f) % 1f)) * w
            drawPath(
                path = ribbon,
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent),
                    start = Offset(sheenX - 60f, 0f),
                    end = Offset(sheenX + 60f, h)
                )
            )

            // Outer beveled metallic rim border
            drawPath(
                path = ribbon,
                brush = Brush.linearGradient(
                    listOf(meta.bannerRim, Color.White, meta.primary, meta.bannerRim)
                ),
                style = Stroke(width = if (isSupreme) 2.6.dp.toPx() else 1.8.dp.toPx(), join = StrokeJoin.Round)
            )

            // Crisp specular inner top rail line
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent)
                ),
                start = Offset(24.dp.toPx(), h * 0.21f),
                end = Offset(w - notch - 12.dp.toPx(), h * 0.21f),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Subtle right-end decorative diamond filigree
            val starX = w - notch - 16.dp.toPx()
            drawSparkleStar(Offset(starX, h * 0.50f), if (isSupreme) 9.dp.toPx() else 6.dp.toPx(), meta.bannerRim)
        }

        // Top-center diamond crown emblem for SVIP 10 (or subtle crown glint for SVIP 7-9)
        if (isSupreme) {
            Text(
                text = "👑",
                fontSize = 24.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
            )
        }

        // Ribbon Foreground Row: Sculpted [SVIP X] Shield + Avatar + "{User Name} is coming..."
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
                .align(Alignment.BottomCenter)
                .padding(start = 6.dp, end = if (isSupreme) 36.dp else 28.dp)
        ) {
            // Left overlapping [SVIP X] glowing metallic shield crest badge
            SvipMetallicShieldBadge(
                level = level,
                meta = meta,
                isSupreme = isSupreme
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Compact user DP inside matching SVIP frame
            SvipAvatarFrame(
                avatar = event.avatar,
                svipLevel = level,
                size = if (isSupreme) 36.dp else 30.dp
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = meta.title.uppercase(),
                    color = meta.bannerRim.copy(alpha = 0.9f),
                    fontSize = if (isSupreme) 8.5.sp else 7.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${event.username} is coming...",
                    style = TextStyle(
                        brush = Brush.horizontalGradient(
                            if (level == 9) {
                                listOf(Color(0xFFFFFFFF), Color(0xFF67E8F9), Color(0xFFFDE047), Color(0xFFFDA4AF))
                            } else {
                                listOf(meta.bannerTextStart, meta.bannerTextEnd, meta.bannerTextStart)
                            }
                        ),
                        fontFamily = OutfitFontFamily,
                        fontSize = if (isSupreme) 16.sp else if (isHighRoyal) 14.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(
                            color = Color(0xCC000000),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom specular glint pulse
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
                .align(Alignment.BottomCenter)
        ) {
            if (isSupreme) {
                val tw = 0.6f + 0.4f * sin(progress * 22f)
                drawSparkleStar(Offset(size.width * 0.28f, size.height * 0.16f), 7.dp.toPx() * tw, Color.White)
                drawSparkleStar(Offset(size.width * 0.72f, size.height * 0.84f), 6.dp.toPx() * tw, meta.bannerRim)
            }
            if (enterEase > 0.2f && isHighRoyal) {
                drawCircle(
                    color = meta.secondary.copy(alpha = 0.35f * enterEase),
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width * 0.84f, size.height * 0.22f)
                )
            }
        }
    }
}

/**
 * Glowing sculpted shield badge displaying "SVIP X" on the left flank of the IMO ribbon banner.
 */
@Composable
private fun SvipMetallicShieldBadge(
    level: Int,
    meta: SvipEntryShowcaseMeta,
    isSupreme: Boolean
) {
    val sizeW = if (isSupreme) 60.dp else 50.dp
    val sizeH = if (isSupreme) 62.dp else 52.dp
    Box(
        modifier = Modifier.size(width = sizeW, height = sizeH),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.04f)
                lineTo(w * 0.94f, h * 0.20f)
                lineTo(w * 0.88f, h * 0.64f)
                quadraticTo(w * 0.82f, h * 0.84f, w * 0.50f, h * 0.97f)
                quadraticTo(w * 0.18f, h * 0.84f, w * 0.12f, h * 0.64f)
                lineTo(w * 0.06f, h * 0.20f)
                close()
            }
            // Outer glow
            drawPath(
                path = shield,
                color = meta.bannerRim.copy(alpha = 0.45f),
                style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round)
            )
            // Shield fill gradient
            drawPath(
                path = shield,
                brush = Brush.verticalGradient(listOf(meta.shieldStart, meta.shieldEnd))
            )
            // Metallic rim
            drawPath(
                path = shield,
                brush = Brush.linearGradient(listOf(Color.White, meta.bannerRim, meta.primary)),
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
            )
            // Top subtle inner bevel
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.28f),
                    radius = w * 0.32f
                ),
                radius = w * 0.32f,
                center = Offset(w * 0.5f, h * 0.28f)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 3.dp)
        ) {
            Text(
                text = "SVIP",
                color = Color.White,
                fontSize = if (isSupreme) 9.sp else 7.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
                lineHeight = 9.sp
            )
            Text(
                text = "$level",
                color = if (isSupreme) Color(0xFFFFFBEB) else Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = if (isSupreme) 19.sp else 16.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 18.sp
            )
        }
    }
}

internal fun DrawScope.drawSparkleStar(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.28f, center.y - r * 0.28f)
        lineTo(center.x + r, center.y)
        lineTo(center.x + r * 0.28f, center.y + r * 0.28f)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.28f, center.y + r * 0.28f)
        lineTo(center.x - r, center.y)
        lineTo(center.x - r * 0.28f, center.y - r * 0.28f)
        close()
    }
    drawPath(path, color = color)
}

internal fun DrawScope.drawShockwaveRing(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
    alpha: Float
) {
    if (radius <= 0f || alpha <= 0.01f) return
    drawCircle(
        color = color.copy(alpha = alpha.coerceIn(0f, 1f)),
        radius = radius,
        center = center,
        style = Stroke(width = strokeWidth)
    )
}

internal fun DrawScope.drawLightningBolt(
    start: Offset,
    end: Offset,
    jitterSeed: Int,
    primary: Color,
    core: Color = Color.White,
    thickness: Float = 4f,
    alpha: Float = 1f
) {
    val segments = 8
    val path = Path().apply {
        moveTo(start.x, start.y)
        for (s in 1 until segments) {
            val t = s.toFloat() / segments
            val bx = start.x + (end.x - start.x) * t
            val by = start.y + (end.y - start.y) * t
            val offset = sin(jitterSeed * 1.9f + s * 2.7f) * 32f
            lineTo(bx + offset, by)
        }
        lineTo(end.x, end.y)
    }
    drawPath(
        path = path,
        color = primary.copy(alpha = (0.45f * alpha).coerceIn(0f, 1f)),
        style = Stroke(width = thickness * 3.2f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = primary.copy(alpha = (0.90f * alpha).coerceIn(0f, 1f)),
        style = Stroke(width = thickness * 1.5f, cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = core.copy(alpha = alpha.coerceIn(0f, 1f)),
        style = Stroke(width = thickness * 0.65f, cap = StrokeCap.Round)
    )
}
