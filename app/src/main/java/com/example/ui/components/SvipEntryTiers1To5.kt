package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 1: Emerald Nine-Tailed Spirit (swirling mint energy trails & jade aura)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip1FoxBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Swirling nine-tail mint aura arcs behind fox
        rotate(degrees = p * 180f, pivot = Offset(cx, cy)) {
            val baseR = 132.dp.toPx()
            for (i in 0 until 9) {
                val a = (i * 40f) * (PI / 180.0)
                val endX = cx + cos(a).toFloat() * baseR * 1.15f
                val endY = cy + sin(a).toFloat() * baseR * 1.15f
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(meta.primary.copy(alpha = 0.55f), meta.secondary.copy(alpha = 0.15f), Color.Transparent),
                        start = Offset(cx, cy),
                        end = Offset(endX, endY)
                    ),
                    start = Offset(cx, cy),
                    end = Offset(endX, endY),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        drawShockwaveRing(
            center = Offset(cx, cy),
            radius = (86f + (p * 1.4f % 1f) * 140f).dp.toPx(),
            color = meta.accent,
            strokeWidth = 2.dp.toPx(),
            alpha = (1f - (p * 1.4f % 1f)) * 0.55f
        )
    }
}

@Composable
internal fun Svip1FoxFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.45f
        // Floating emerald-mint spirit wisps & silver sparkles
        for (i in 0 until 26) {
            val angle = i * 0.55f + p * 3.8f
            val radius = (78f + (i % 5) * 32f + sin(p * 8f + i) * 14f).dp.toPx()
            val sx = cx + cos(angle).toFloat() * radius
            val sy = cy + sin(angle).toFloat() * radius * 0.85f - p * 26.dp.toPx()
            if (i % 3 == 0) {
                drawSparkleStar(Offset(sx, sy), (4f + (i % 3) * 1.8f).dp.toPx(), meta.secondary.copy(alpha = 0.9f))
            } else {
                drawCircle(
                    color = meta.primary.copy(alpha = 0.65f),
                    radius = (2.2f + (i % 3)).dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 2: Frost-Flame Wolf (electric lightning arcs & orange-gold fire sparks)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip2WolfBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        val flash = if ((p in 0.08f..0.18f) || (p in 0.42f..0.52f) || (p in 0.72f..0.80f)) 1f else 0.45f
        // Electric blue frost lightning arcs striking outward
        for (b in 0 until 4) {
            val startX = size.width * (0.16f + b * 0.22f)
            val endX = cx + cos(b * 1.7f + p * 9f).toFloat() * 140.dp.toPx()
            drawLightningBolt(
                start = Offset(startX, size.height * 0.08f),
                end = Offset(endX, cy + 90.dp.toPx()),
                jitterSeed = (p * 18f).toInt() + b * 9,
                primary = meta.primary,
                core = Color.White,
                thickness = 3.2.dp.toPx(),
                alpha = flash
            )
        }
        drawShockwaveRing(
            center = Offset(cx, cy),
            radius = (96f + (p * 1.8f % 1f) * 150f).dp.toPx(),
            color = meta.primary,
            strokeWidth = 2.6.dp.toPx(),
            alpha = (1f - (p * 1.8f % 1f)) * 0.65f
        )
    }
}

@Composable
internal fun Svip2WolfFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.46f
        // Contrasting orange-gold fire sparks & frost crystals exploding around wolf
        for (i in 0 until 32) {
            val a = (i * 11.25f) * (PI / 180.0)
            val travel = ((p * 1.5f + (i % 6) * 0.14f) % 1f)
            val dist = (54f + travel * 205f).dp.toPx()
            val px = cx + cos(a).toFloat() * dist
            val py = cy + sin(a).toFloat() * dist
            val c = if (i % 2 == 0) meta.accent else if (i % 3 == 0) meta.secondary else meta.primary
            if (i % 4 == 0) {
                drawSparkleStar(Offset(px, py), (5f * (1f - travel * 0.4f)).dp.toPx(), c.copy(alpha = (1f - travel * 0.6f)))
            } else {
                drawCircle(
                    color = c.copy(alpha = (1f - travel * 0.7f).coerceIn(0f, 1f)),
                    radius = (2.8f + (i % 3) * 0.8f).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 3: Mystic Violet Serpent (magenta-purple energy waves & lavender mist)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip3SerpentBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Concentric royal violet & magenta energy waves
        for (w in 0..2) {
            val wp = (p * 1.6f + w * 0.33f) % 1f
            drawShockwaveRing(
                center = Offset(cx, cy),
                radius = (68f + wp * 190f).dp.toPx(),
                color = if (w % 2 == 0) meta.primary else meta.accent,
                strokeWidth = (3.4f - wp * 1.8f).dp.toPx(),
                alpha = (1f - wp) * 0.72f
            )
        }
        // Swirling lavender halo rings
        rotate(degrees = -p * 140f, pivot = Offset(cx, cy)) {
            drawOval(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, meta.primary.copy(alpha = 0.6f), meta.secondary.copy(alpha = 0.7f), Color.Transparent)
                ),
                topLeft = Offset(cx - 150.dp.toPx(), cy - 90.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(300.dp.toPx(), 180.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}

@Composable
internal fun Svip3SerpentFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Rising amethyst & magenta mist sparkles spiraling upward
        for (i in 0 until 28) {
            val spiral = p * 5.2f + i * 0.48f
            val r = (74f + (i % 4) * 32f).dp.toPx()
            val px = cx + cos(spiral).toFloat() * r
            val py = cy + sin(i * 1.3f + p * 3f) * 140.dp.toPx()
            drawSparkleStar(
                center = Offset(px, py),
                r = (3.5f + (i % 4) * 1.3f).dp.toPx(),
                color = if (i % 2 == 0) meta.secondary.copy(alpha = 0.88f) else meta.accent.copy(alpha = 0.85f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 4: Crimson-Magenta Pegasus (starlight bursts & ruby energy trails)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip4PegasusBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Radiant pink-crimson starburst rays rotating behind winged steed
        rotate(degrees = p * 90f, pivot = Offset(cx, cy)) {
            for (i in 0 until 10) {
                val a = (i * 36f) * (PI / 180.0)
                drawLine(
                    brush = Brush.radialGradient(
                        listOf(meta.primary.copy(alpha = 0.46f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 230.dp.toPx()
                    ),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a).toFloat() * 230.dp.toPx(), cy + sin(a).toFloat() * 230.dp.toPx()),
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        drawShockwaveRing(
            center = Offset(cx, cy),
            radius = (82f + (p * 1.7f % 1f) * 170f).dp.toPx(),
            color = meta.accent,
            strokeWidth = 3.dp.toPx(),
            alpha = (1f - (p * 1.7f % 1f)) * 0.65f
        )
    }
}

@Composable
internal fun Svip4PegasusFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Bursting ruby-pink starlight showers
        for (i in 0 until 32) {
            val a = (i * 11.25f) * (PI / 180.0)
            val wave = ((p * 1.4f + (i % 5) * 0.2f) % 1f)
            val d = (60f + wave * 210f).dp.toPx()
            val px = cx + cos(a).toFloat() * d
            val py = cy + sin(a).toFloat() * d
            drawSparkleStar(
                center = Offset(px, py),
                r = (4.5f + (i % 3) * 2.2f).dp.toPx() * (1f - wave * 0.35f),
                color = if (i % 2 == 0) meta.secondary.copy(alpha = 1f - wave * 0.6f)
                else meta.primary.copy(alpha = 1f - wave * 0.5f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 5: Blazing Inferno Phoenix (flame rings & rising ember explosions)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip5PhoenixBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Fiery orange-red heat halo + expanding molten rings
        drawCircle(
            brush = Brush.radialGradient(
                listOf(meta.secondary.copy(alpha = 0.48f), meta.primary.copy(alpha = 0.32f), Color.Transparent),
                center = Offset(cx, cy),
                radius = 230.dp.toPx()
            ),
            radius = 230.dp.toPx(),
            center = Offset(cx, cy)
        )
        for (r in 0..2) {
            val rp = (p * 1.9f + r * 0.33f) % 1f
            drawShockwaveRing(
                center = Offset(cx, cy),
                radius = (80f + rp * 195f).dp.toPx(),
                color = if (r % 2 == 0) meta.primary else meta.secondary,
                strokeWidth = (4f - rp * 2.5f).dp.toPx(),
                alpha = (1f - rp) * 0.72f
            )
        }
    }
}

@Composable
internal fun Svip5PhoenixFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Rising fiery ember particles drifting skyward across viewport
        for (i in 0 until 40) {
            val fx = ((i * 29) % 100) / 100f
            val rise = ((i * 19) % 100) / 100f + p * (0.95f + (i % 4) * 0.25f)
            val py = (1f - (rise % 1f)) * size.height
            val px = (fx * size.width + sin(p * 12f + i) * 20.dp.toPx()).coerceIn(0f, size.width)
            drawCircle(
                color = when (i % 3) {
                    0 -> meta.secondary.copy(alpha = 0.92f)
                    1 -> meta.primary.copy(alpha = 0.85f)
                    else -> meta.accent.copy(alpha = 0.82f)
                },
                radius = (2.2f + (i % 4) * 1.3f).dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}
