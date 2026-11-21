package com.ironmind.shayed.app.util

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Iron Mind Level Badges (Step 9).
 *
 * Configurable tier ranges, artwork, and descriptions in one unified file.
 * Level badges are purely in-app motivational milestones.
 * They are completely independent of achievement badges and have zero connection to coins.
 */
enum class LevelTierType {
    IRON, STEEL, SILVER, GOLD, DIAMOND
}

data class LevelTier(
    val type: LevelTierType,
    val minLevel: Int,
    val maxLevel: Int,
    val nameEn: String,
    val nameBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val nameRes: Int = 0
)

object LevelBadgeRules {

    val TIERS = listOf(
        LevelTier(
            type = LevelTierType.IRON,
            minLevel = 1,
            maxLevel = 4,
            nameEn = "Iron",
            nameBn = "লৌহ",
            subtitleEn = "Raw foundation. Unbending will begins here.",
            subtitleBn = "দৃঢ় ভিত্তি। এখান থেকেই অটল ইচ্ছাশক্তির সূচনা।",
            primaryColor = Color(0xFF71717A), // Metallic Zinc/Iron
            secondaryColor = Color(0xFF3F3F46),
            glowColor = Color(0xFF52525B).copy(alpha = 0.35f),
            nameRes = com.ironmind.shayed.app.R.string.tier_iron
        ),
        LevelTier(
            type = LevelTierType.STEEL,
            minLevel = 5,
            maxLevel = 9,
            nameEn = "Steel",
            nameBn = "ইস্পাত",
            subtitleEn = "Forged in routine. Resilience hardened under pressure.",
            subtitleBn = "রুটিনে তৈরি। চাপের মুখেও কঠিন সহনশীলতা।",
            primaryColor = Color(0xFF94A3B8), // Polished Slate Steel
            secondaryColor = Color(0xFF475569),
            glowColor = Color(0xFF64748B).copy(alpha = 0.4f),
            nameRes = com.ironmind.shayed.app.R.string.tier_steel
        ),
        LevelTier(
            type = LevelTierType.SILVER,
            minLevel = 10,
            maxLevel = 14,
            nameEn = "Silver",
            nameBn = "রৌপ্য",
            subtitleEn = "Refined clarity. Mastery over daily impulses.",
            subtitleBn = "বিশুদ্ধ স্বচ্ছতা। প্রাত্যহিক আবেগের ওপর নিয়ন্ত্রণ।",
            primaryColor = Color(0xFFE2E8F0), // Bright Metallic Silver
            secondaryColor = Color(0xFF94A3B8),
            glowColor = Color(0xFFCBD5E1).copy(alpha = 0.5f),
            nameRes = com.ironmind.shayed.app.R.string.tier_silver
        ),
        LevelTier(
            type = LevelTierType.GOLD,
            minLevel = 15,
            maxLevel = 19,
            nameEn = "Gold",
            nameBn = "স্বর্ণ",
            subtitleEn = "Unshakable discipline. Radiating calm authority.",
            subtitleBn = "অটল শৃঙ্খলা। শান্ত ও আত্মবিশ্বাসী নিয়ন্ত্রণ।",
            primaryColor = Color(0xFFF5B800), // Pure Iron Mind Gold
            secondaryColor = Color(0xFFB99A62),
            glowColor = Color(0xFFF5B800).copy(alpha = 0.55f),
            nameRes = com.ironmind.shayed.app.R.string.tier_gold
        ),
        LevelTier(
            type = LevelTierType.DIAMOND,
            minLevel = 20,
            maxLevel = Int.MAX_VALUE,
            nameEn = "Diamond",
            nameBn = "হীরক",
            subtitleEn = "Indestructible focus. A living emblem of self-command.",
            subtitleBn = "অবিনশ্বর মনোযোগ। আত্মনিয়ন্ত্রণের এক জীবন্ত প্রতীক।",
            primaryColor = Color(0xFF38BDF8), // Radiant Diamond Cyan with Gold Spark
            secondaryColor = Color(0xFF0284C7),
            glowColor = Color(0xFF38BDF8).copy(alpha = 0.65f),
            nameRes = com.ironmind.shayed.app.R.string.tier_diamond
        )
    )

    fun getTierForLevel(level: Int): LevelTier {
        val safeLevel = level.coerceAtLeast(1)
        return TIERS.firstOrNull { safeLevel in it.minLevel..it.maxLevel } ?: TIERS.last()
    }
}

/**
 * Custom Canvas vector artwork for level badges.
 * Built with black-silver-gold metallic aesthetic:
 * Iron/Steel render in cold metallic gray/slate;
 * Gold and Diamond radiate luminous specular gradients and auras.
 */
@Composable
fun LevelBadgeArtwork(
    tier: LevelTier,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    showGlow: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = size.toPx()
        val h = size.toPx()
        val center = Offset(w / 2f, h / 2f)

        // 1. Subtle glowing outer aura
        if (showGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tier.glowColor, Color.Transparent),
                    center = center,
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = center
            )
        }

        // 2. Shield / Crest outer path
        val shieldPath = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.22f)
            lineTo(w * 0.88f, h * 0.60f)
            cubicTo(
                w * 0.88f, h * 0.78f,
                w * 0.65f, h * 0.90f,
                w * 0.5f, h * 0.96f
            )
            cubicTo(
                w * 0.35f, h * 0.90f,
                w * 0.12f, h * 0.78f,
                w * 0.12f, h * 0.60f
            )
            lineTo(w * 0.12f, h * 0.22f)
            close()
        }

        // Outer Dark Border / Shadow
        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF202124), Color(0xFF0F0F12))
            )
        )

        // Shield Body Gradient
        val bodyGradient = Brush.linearGradient(
            colors = listOf(
                tier.primaryColor,
                tier.secondaryColor,
                Color(0xFF16161A)
            ),
            start = Offset(w * 0.2f, h * 0.1f),
            end = Offset(w * 0.8f, h * 0.9f)
        )
        drawPath(path = shieldPath, brush = bodyGradient)

        // Shield Outer Outline
        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(
                colors = listOf(tier.primaryColor, tier.secondaryColor)
            ),
            style = Stroke(width = w * 0.05f)
        )

        // 3. Inner Crest Emblem based on tier
        when (tier.type) {
            LevelTierType.IRON, LevelTierType.STEEL -> {
                // Crossbar / Anvil Chevron
                val chevronPath = Path().apply {
                    moveTo(w * 0.30f, h * 0.42f)
                    lineTo(w * 0.50f, h * 0.58f)
                    lineTo(w * 0.70f, h * 0.42f)
                }
                drawPath(
                    path = chevronPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            LevelTierType.SILVER -> {
                // Dual Wings / Precision Chevron
                val wingPath = Path().apply {
                    moveTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.72f, h * 0.38f)
                    moveTo(w * 0.34f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.66f, h * 0.50f)
                }
                drawPath(
                    path = wingPath,
                    color = Color.White,
                    style = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            LevelTierType.GOLD -> {
                // Golden Crown / Star Burst
                val starPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.30f)
                    lineTo(w * 0.55f, h * 0.46f)
                    lineTo(w * 0.70f, h * 0.50f)
                    lineTo(w * 0.55f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.70f)
                    lineTo(w * 0.45f, h * 0.54f)
                    lineTo(w * 0.30f, h * 0.50f)
                    lineTo(w * 0.45f, h * 0.46f)
                    close()
                }
                drawPath(
                    path = starPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFF5B800)),
                        center = center,
                        radius = w * 0.22f
                    )
                )
            }
            LevelTierType.DIAMOND -> {
                // Faceted Diamond Crest
                val diamondPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.45f)
                    lineTo(w * 0.50f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.45f)
                    close()
                }
                drawPath(
                    path = diamondPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFF38BDF8), Color(0xFF0284C7)),
                        center = center,
                        radius = w * 0.25f
                    )
                )
                // Diamond center facet line
                drawLine(
                    color = Color.White.copy(alpha = 0.9f),
                    start = Offset(w * 0.28f, h * 0.45f),
                    end = Offset(w * 0.72f, h * 0.45f),
                    strokeWidth = w * 0.04f
                )
            }
        }

        // 4. Subtle top metallic specular highlight arc
        drawArc(
            color = Color.White.copy(alpha = 0.3f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.18f, h * 0.12f),
            size = Size(w * 0.64f, h * 0.30f),
            style = Stroke(width = w * 0.03f, cap = StrokeCap.Round)
        )
    }
}
