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
// SVIP 6: Golden Flame Tiger (solar flames & roaring molten shockwaves)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip6TigerBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Solar flame rotating ring behind the tiger
        rotate(degrees = p * 210f, pivot = Offset(cx, cy)) {
            val ringR = 148.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(meta.primary, meta.secondary, meta.accent, meta.primary)
                ),
                radius = ringR,
                center = Offset(cx, cy),
                style = Stroke(width = 4.5.dp.toPx())
            )
            for (i in 0 until 12) {
                val a = (i * 30f) * (PI / 180.0)
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(meta.secondary, meta.accent, Color.Transparent),
                        start = Offset(cx + cos(a).toFloat() * ringR, cy + sin(a).toFloat() * ringR),
                        end = Offset(cx + cos(a).toFloat() * (ringR + 46.dp.toPx()), cy + sin(a).toFloat() * (ringR + 46.dp.toPx()))
                    ),
                    start = Offset(cx + cos(a).toFloat() * ringR, cy + sin(a).toFloat() * ringR),
                    end = Offset(cx + cos(a).toFloat() * (ringR + 46.dp.toPx()), cy + sin(a).toFloat() * (ringR + 46.dp.toPx())),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        drawShockwaveRing(
            center = Offset(cx, cy),
            radius = (88f + (p * 2.1f % 1f) * 195f).dp.toPx(),
            color = meta.primary,
            strokeWidth = 4.dp.toPx(),
            alpha = (1f - (p * 2.1f % 1f)) * 0.78f
        )
    }
}

@Composable
internal fun Svip6TigerFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.45f
        // Heavy golden-amber solar flame sparks blasting outward
        for (i in 0 until 38) {
            val a = (i * 9.47f) * (PI / 180.0)
            val travel = (p * 1.65f + (i % 5) * 0.2f) % 1f
            val dist = (60f + travel * 225f).dp.toPx()
            val px = cx + cos(a).toFloat() * dist
            val py = cy + sin(a).toFloat() * dist
            if (i % 3 == 0) {
                drawSparkleStar(Offset(px, py), (5.5f * (1f - travel * 0.35f)).dp.toPx(), meta.secondary)
            } else {
                drawCircle(
                    color = (if (i % 2 == 0) meta.primary else meta.accent).copy(alpha = 1f - travel * 0.65f),
                    radius = (3f + (i % 3) * 1.2f).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 7: Celestial Sun Lion (blinding starburst rays & royal gold shockwaves)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip7LionBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Blinding white-gold rotating starburst rays
        rotate(degrees = p * 75f, pivot = Offset(cx, cy)) {
            for (i in 0 until 14) {
                val a = (i * (360f / 14f)) * (PI / 180.0)
                val len = if (i % 2 == 0) size.maxDimension * 0.62f else size.maxDimension * 0.42f
                drawLine(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.65f), meta.primary.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = len
                    ),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a).toFloat() * len, cy + sin(a).toFloat() * len),
                    strokeWidth = if (i % 2 == 0) 14.dp.toPx() else 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        // Royal gold-purple expanding shockwaves
        for (r in 0..2) {
            val rp = (p * 1.7f + r * 0.33f) % 1f
            drawShockwaveRing(
                center = Offset(cx, cy),
                radius = (82f + rp * 235f).dp.toPx(),
                color = if (r % 2 == 0) meta.primary else meta.accent,
                strokeWidth = (4.5f - rp * 2.4f).dp.toPx(),
                alpha = (1f - rp) * 0.80f
            )
        }
    }
}

@Composable
internal fun Svip7LionFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Radiant white-gold celestial dust & violet accent sparkles
        for (i in 0 until 40) {
            val fx = ((i * 37) % 100) / 100f
            val fy = (((i * 53) % 100) / 100f + p * 0.85f) % 1f
            val x = (fx * size.width + sin(p * 8f + i) * 18.dp.toPx()).coerceIn(0f, size.width)
            val y = fy * size.height
            drawSparkleStar(
                center = Offset(x, y),
                r = (3.5f + (i % 4) * 1.6f).dp.toPx(),
                color = when (i % 3) {
                    0 -> Color.White.copy(alpha = 0.92f)
                    1 -> meta.primary.copy(alpha = 0.90f)
                    else -> Color(0xFFD8B4FE).copy(alpha = 0.85f)
                }
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = if (p < 0.22f) (1f - p / 0.22f) * 0.42f else 0f), Color.Transparent),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.55f
            ),
            radius = size.minDimension * 0.55f,
            center = Offset(cx, cy)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 8: Infernal Gold-Black Dragon (fire vortices & heavy ember particles)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip8InfernalDragonBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Dark obsidian-gold swirling fire vortex rings
        rotate(degrees = p * 260f, pivot = Offset(cx, cy)) {
            for (v in 0..2) {
                val vr = (118f + v * 36f).dp.toPx()
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, meta.accent, meta.primary, Color(0xFF1C1917), meta.primary, Color.Transparent)
                    ),
                    startAngle = v * 120f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(cx - vr, cy - vr * 0.72f),
                    size = androidx.compose.ui.geometry.Size(vr * 2f, vr * 1.44f),
                    style = Stroke(width = (7f - v * 1.5f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        // Jagged infernal gold lightning sparks
        if ((p in 0.12f..0.24f) || (p in 0.50f..0.60f)) {
            drawLightningBolt(
                start = Offset(cx - 120.dp.toPx(), size.height * 0.1f),
                end = Offset(cx - 40.dp.toPx(), cy + 60.dp.toPx()),
                jitterSeed = (p * 24f).toInt(),
                primary = meta.accent,
                core = meta.primary,
                thickness = 3.6.dp.toPx()
            )
            drawLightningBolt(
                start = Offset(cx + 120.dp.toPx(), size.height * 0.1f),
                end = Offset(cx + 40.dp.toPx(), cy + 60.dp.toPx()),
                jitterSeed = (p * 24f).toInt() + 7,
                primary = meta.accent,
                core = meta.primary,
                thickness = 3.6.dp.toPx()
            )
        }
    }
}

@Composable
internal fun Svip8InfernalDragonFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Heavy blazing gold & molten orange ember vortex rising across screen
        for (i in 0 until 48) {
            val fx = ((i * 23) % 100) / 100f
            val rise = ((i * 41) % 100) / 100f + p * (1.15f + (i % 4) * 0.3f)
            val py = (1f - (rise % 1f)) * size.height
            val px = (fx * size.width + cos(p * 10f + i) * 24.dp.toPx()).coerceIn(0f, size.width)
            drawCircle(
                color = when (i % 3) {
                    0 -> meta.primary.copy(alpha = 0.94f)
                    1 -> meta.accent.copy(alpha = 0.88f)
                    else -> Color(0xFFFFEDD5).copy(alpha = 0.85f)
                },
                radius = (2.5f + (i % 4) * 1.4f).dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 9: Rainbow Imperial Dragon (iridescent multi-color aura waves & crown)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip9RainbowDragonBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        val prismColors = listOf(
            Color(0xFF22D3EE),
            Color(0xFFFDE047),
            Color(0xFFF43F5E),
            Color(0xFFA855F7),
            Color(0xFF34D399),
            Color(0xFF22D3EE)
        )
        // Rotating prismatic imperial aura halo
        rotate(degrees = p * 165f, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.sweepGradient(prismColors, center = Offset(cx, cy)),
                radius = 164.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 6.dp.toPx()),
                alpha = 0.72f
            )
        }
        // Expanding multi-color aura waves
        for (w in 0..3) {
            val wp = (p * 1.8f + w * 0.25f) % 1f
            drawShockwaveRing(
                center = Offset(cx, cy),
                radius = (78f + wp * 225f).dp.toPx(),
                color = prismColors[w % prismColors.size],
                strokeWidth = (4.2f - wp * 2.2f).dp.toPx(),
                alpha = (1f - wp) * 0.82f
            )
        }
    }
}

@Composable
internal fun Svip9RainbowDragonFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    val prism = listOf(Color(0xFF22D3EE), Color(0xFFFDE047), Color(0xFFF43F5E), Color(0xFFC084FC), Color.White)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Sparkling prismatic diamond dust swirling around the imperial dragon
        for (i in 0 until 44) {
            val angle = i * 0.42f + p * 4.5f
            val r = (74f + (i % 6) * 34f).dp.toPx()
            val px = cx + cos(angle).toFloat() * r
            val py = cy + sin(angle).toFloat() * r * 0.92f
            drawSparkleStar(
                center = Offset(px, py),
                r = (3.8f + (i % 4) * 1.6f).dp.toPx(),
                color = prism[i % prism.size].copy(alpha = 0.92f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SVIP 10: Supreme Celestial Warrior & Twin Golden Dragons (grand full-screen!)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun Svip10WarriorBackVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Screen-wide vertical divine golden light beams descending from heavens
        for (b in 0..4) {
            val bx = size.width * (0.14f + b * 0.18f)
            val shimmer = 0.35f + 0.25f * sin(p * 12f + b * 1.4f)
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = shimmer), meta.primary.copy(alpha = shimmer * 0.7f), Color.Transparent)
                ),
                start = Offset(bx, 0f),
                end = Offset(bx, size.height),
                strokeWidth = (if (b == 2) 56.dp else 26.dp).toPx()
            )
        }
        // Rotating grand coronation sunburst
        rotate(degrees = p * 120f, pivot = Offset(cx, cy)) {
            for (i in 0 until 16) {
                val a = (i * (360f / 16f)) * (PI / 180.0)
                val len = size.maxDimension * 0.72f
                drawLine(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.52f), meta.primary.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = len
                    ),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(a).toFloat() * len, cy + sin(a).toFloat() * len),
                    strokeWidth = if (i % 2 == 0) 20.dp.toPx() else 9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        // Triple expanding supreme diamond-gold shockwaves
        for (r in 0..2) {
            val rp = (p * 1.6f + r * 0.33f) % 1f
            drawShockwaveRing(
                center = Offset(cx, cy),
                radius = (94f + rp * size.minDimension * 0.65f),
                color = if (r == 0) Color.White else meta.primary,
                strokeWidth = (5f - rp * 2.5f).dp.toPx(),
                alpha = (1f - rp) * 0.88f
            )
        }
    }
}

@Composable
internal fun Svip10WarriorFrontVfx(p: Float, meta: SvipEntryShowcaseMeta) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height * 0.44f
        // Intense screen-wide diamond-gold particle explosion & golden rain
        for (i in 0 until 58) {
            if (i < 26) {
                // Radial burst particles
                val a = (i * (360f / 26f)) * (PI / 180.0)
                val burst = (p * 1.4f + (i % 5) * 0.16f) % 1f
                val dist = (70f + burst * size.maxDimension * 0.52f)
                val x = cx + cos(a).toFloat() * dist
                val y = cy + sin(a).toFloat() * dist
                drawSparkleStar(
                    center = Offset(x, y),
                    r = (4.5f + (i % 4) * 2f).dp.toPx() * (1f - burst * 0.35f),
                    color = if (i % 2 == 0) Color.White.copy(alpha = 1f - burst * 0.55f)
                    else meta.primary.copy(alpha = 1f - burst * 0.5f)
                )
            } else {
                // Cascading diamond-gold starlight shower
                val fx = ((i * 41) % 100) / 100f
                val fy = (((i * 67) % 100) / 100f + p * (0.95f + (i % 3) * 0.3f)) % 1f
                val x = (fx * size.width + sin(p * 10f + i) * 20.dp.toPx()).coerceIn(0f, size.width)
                val y = fy * size.height
                drawSparkleStar(
                    center = Offset(x, y),
                    r = (3.4f + (i % 4) * 1.8f).dp.toPx(),
                    color = when (i % 3) {
                        0 -> Color.White.copy(alpha = 0.94f)
                        1 -> meta.primary.copy(alpha = 0.95f)
                        else -> Color(0xFFFDE68A).copy(alpha = 0.9f)
                    }
                )
            }
        }
    }
}
