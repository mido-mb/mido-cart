package com.example.ui.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 15 distinct card artwork shapes & surface patterns.
 */
enum class CardPattern(
    val code: String,
    val labelAr: String,
    val descAr: String
) {
    CLASSIC_ORBS("orbs", "هالة دائرية", "تصميم بدوائر مضيئة ناعمة"),
    DIAGONAL_STRIPE("stripe", "خطوط مائلة", "خطوط معدنية رياضية متوازية"),
    WAVES("waves", "أمواج حريرية", "تموّجات انسيابية متداخلة"),
    MOUNTAIN_PEAKS("peaks", "قمم وكثبان", "تدرّج جبال وصحارى أنيقة"),
    RIBBON_SWEEP("ribbon", "أشرطة فاخرة", "منحنيات حريرية متقاطعة"),
    GEOMETRIC_GRID("grid", "شبكة هندسية", "خطوط مستقبلية دقيقة"),
    HEX_HONEYCOMB("hex", "درع سداسي", "نقش خلايا سداسية مصفحة"),
    CIRCUIT_TECH("circuit", "دوائر ذكية", "مسارات شريحة إلكترونية مضيئة"),
    SUNBURST_RAYS("rays", "أشعة ملكية", "أشعة ضوئية مشرقة من الزاوية"),
    MARBLE_VEINS("marble", "عروق رخام", "تشققات رخامية وذهبية راقية"),
    DIAMOND_FACETS("diamond", "أوجه ألماسية", "قطع كريستالية عاكسة للضوء"),
    STARFIELD_COSMIC("cosmic", "مجرة كونية", "نجوم ومدارات فضائية عميقة"),
    GOLD_FILIGREE("filigree", "زخرفة ملكية", "إطار مزدوج ونقوش كلاسيكية"),
    NEON_FRAME("neon", "إطار نيون", "حدود متوهجة وزوايا تقنية"),
    CROWN_IMPERIAL("crown", "تاج إمبراطوري", "أندر تصميم ملكي مرصّع")
}

enum class CardRarity(
    val labelAr: String,
    val badgeColor: Color
) {
    CLASSIC("أساسي", Color(0xFF0EA5E9)),
    RARE("مميز", Color(0xFF10B981)),
    EPIC("فاخر", Color(0xFF8B5CF6)),
    ULTRA("نادر جداً", Color(0xFFF59E0B)),
    LEGENDARY("أسطوري", Color(0xFFEF4444)),
    MYTHIC("خرافي", Color(0xFFFACC15))
}

data class CardPaletteSpec(
    val slug: String,
    val titleAr: String,
    val start: Color,
    val mid: Color,
    val end: Color,
    val accent: Color,
    val shimmer: Color,
    val content: Color = Color.White
)

object CardPaletteLibrary {
    // 20 rich curated colorways combined with 15 patterns = 300 distinct new card themes!
    val palettes: List<CardPaletteSpec> = listOf(
        CardPaletteSpec("azure", "أزرق سماوي", Color(0xFF0284C7), Color(0xFF0369A1), Color(0xFF082F49), Color(0xFF7DD3FC), Color(0xFFBAE6FD)),
        CardPaletteSpec("sapphire", "ياقوت أزرق", Color(0xFF1D4ED8), Color(0xFF1E3A8A), Color(0xFF0F172A), Color(0xFF93C5FD), Color(0xFFDBEAFE)),
        CardPaletteSpec("emerald", "زمردي", Color(0xFF059669), Color(0xFF065F46), Color(0xFF022C22), Color(0xFF6EE7B7), Color(0xFFA7F3D0)),
        CardPaletteSpec("jade", "يشم صيني", Color(0xFF0D9488), Color(0xFF115E59), Color(0xFF042F2E), Color(0xFF5EEAD4), Color(0xFFCCFBF1)),
        CardPaletteSpec("crimson", "قرمزي", Color(0xFFDC2626), Color(0xFF991B1B), Color(0xFF450A0A), Color(0xFFFCA5A5), Color(0xFFFEE2E2)),
        CardPaletteSpec("ruby", "روبي ملكي", Color(0xFFE11D48), Color(0xFF9F1239), Color(0xFF4C0519), Color(0xFFFDA4AF), Color(0xFFFFE4E6)),
        CardPaletteSpec("amber", "كهرمان", Color(0xFFD97706), Color(0xFF92400E), Color(0xFF451A03), Color(0xFFFCD34D), Color(0xFFFEF3C7)),
        CardPaletteSpec("gold", "ذهب خالص", Color(0xFFFACC15), Color(0xFFCA8A04), Color(0xFF713F12), Color(0xFFFEF9C3), Color(0xFFFFFFFF), Color(0xFF1F1302)),
        CardPaletteSpec("violet", "بنفسجي", Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0xFF2E1065), Color(0xFFC4B5FD), Color(0xFFEDE9FE)),
        CardPaletteSpec("orchid", "أوركيد", Color(0xFFC026D3), Color(0xFF86198F), Color(0xFF4A044E), Color(0xFFF0ABFC), Color(0xFFFAE8FF)),
        CardPaletteSpec("rose", "وردي مخملي", Color(0xFFEC4899), Color(0xFF9D174D), Color(0xFF500724), Color(0xFFF9A8D4), Color(0xFFFCE7F3)),
        CardPaletteSpec("obsidian", "أوبسيديان", Color(0xFF1F2937), Color(0xFF111827), Color(0xFF030712), Color(0xFFF59E0B), Color(0xFFFDE68A)),
        CardPaletteSpec("titanium", "تيتانيوم", Color(0xFF64748B), Color(0xFF334155), Color(0xFF0F172A), Color(0xFFE2E8F0), Color(0xFFFFFFFF)),
        CardPaletteSpec("copper", "نحاسي", Color(0xFFB45309), Color(0xFF7C2D12), Color(0xFF2C1006), Color(0xFFFDBA74), Color(0xFFFFEDD5)),
        CardPaletteSpec("sunset", "غروب ناري", Color(0xFFF97316), Color(0xFFEA580C), Color(0xFF7C2D12), Color(0xFFFED7AA), Color(0xFFFFF7ED)),
        CardPaletteSpec("cyber", "سايبر نيون", Color(0xFF0F172A), Color(0xFF4C1D95), Color(0xFF0E7490), Color(0xFF22D3EE), Color(0xFFA5F3FC)),
        CardPaletteSpec("mint", "نعناع ثلجي", Color(0xFF34D399), Color(0xFF0F766E), Color(0xFF064E3B), Color(0xFFA7F3D0), Color(0xFFECFDF5)),
        CardPaletteSpec("aurora", "أورورا", Color(0xFF0C4A6E), Color(0xFF0F766E), Color(0xFF4338CA), Color(0xFF5EEAD4), Color(0xFFE0E7FF)),
        CardPaletteSpec("platinum", "بلاتينيوم", Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF0F172A)),
        CardPaletteSpec("algeria", "جزائري فاخر", Color(0xFF006233), Color(0xFF004D27), Color(0xFF7F1D1D), Color(0xFFFFFFFF), Color(0xFFFCA5A5))
    )

    private val patternByCode: Map<String, CardPattern> = CardPattern.entries.associateBy { it.code }
    private val paletteBySlug: Map<String, CardPaletteSpec> = palettes.associateBy { it.slug }

    fun patternForThemeId(themeId: String): CardPattern {
        if (!themeId.startsWith("t_")) {
            return when (themeId) {
                "mido_gold", "obsidian_gold" -> CardPattern.GOLD_FILIGREE
                "diamond_ice" -> CardPattern.DIAMOND_FACETS
                "neon_cyber" -> CardPattern.NEON_FRAME
                "galaxy_purple", "violet_nebula" -> CardPattern.STARFIELD_COSMIC
                "ocean_aurora", "turquoise_lagoon" -> CardPattern.WAVES
                "carbon_black" -> CardPattern.HEX_HONEYCOMB
                "silver_platinum" -> CardPattern.DIAGONAL_STRIPE
                "algeria_green" -> CardPattern.SUNBURST_RAYS
                "amber_desert" -> CardPattern.MOUNTAIN_PEAKS
                else -> CardPattern.CLASSIC_ORBS
            }
        }
        val parts = themeId.split("_")
        if (parts.size < 4) return CardPattern.CLASSIC_ORBS
        return patternByCode[parts[2]] ?: CardPattern.CLASSIC_ORBS
    }

    fun visualsForGeneratedTheme(themeId: String): MidoCardVisuals? {
        if (!themeId.startsWith("t_")) return null
        val parts = themeId.split("_")
        if (parts.size < 4) return null
        val p = paletteBySlug[parts[3]] ?: return null
        return MidoCardVisuals(
            gradientStart = p.start,
            gradientMiddle = p.mid,
            gradientEnd = p.end,
            accent = p.accent,
            contentColor = p.content,
            shimmerColor = p.shimmer
        )
    }

    fun rarityForPrice(price: Long): CardRarity = when {
        price <= 200L -> CardRarity.CLASSIC
        price <= 5_000L -> CardRarity.RARE
        price <= 50_000L -> CardRarity.EPIC
        price <= 500_000L -> CardRarity.ULTRA
        price <= 10_000_000L -> CardRarity.LEGENDARY
        else -> CardRarity.MYTHIC
    }
}

/**
 * Draws the distinct geometric/luxury artwork pattern for each card theme.
 */
fun DrawScope.drawCardPatternOverlay(
    pattern: CardPattern,
    accent: Color,
    contentColor: Color
) {
    val w = size.width
    val h = size.height
    val whiteSoft = Color.White.copy(alpha = 0.12f)
    val accentSoft = accent.copy(alpha = 0.22f)

    when (pattern) {
        CardPattern.CLASSIC_ORBS -> {
            drawCircle(whiteSoft, radius = w * 0.45f, center = Offset(w * 0.90f, h * 0.14f))
            drawCircle(accentSoft, radius = w * 0.34f, center = Offset(w * 0.10f, h * 0.94f))
        }

        CardPattern.DIAGONAL_STRIPE -> {
            for (i in -2..7) {
                val x = i * (w / 6f)
                drawLine(
                    color = if (i % 2 == 0) accent.copy(alpha = 0.18f) else whiteSoft,
                    start = Offset(x, h),
                    end = Offset(x + h * 0.95f, 0f),
                    strokeWidth = if (i % 2 == 0) w * 0.045f else w * 0.02f
                )
            }
        }

        CardPattern.WAVES -> {
            for (k in 0..2) {
                val yBase = h * (0.42f + k * 0.2f)
                val path = Path().apply {
                    moveTo(0f, yBase)
                    cubicTo(w * 0.28f, yBase - h * 0.22f, w * 0.65f, yBase + h * 0.26f, w, yBase - h * 0.08f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path, color = (if (k == 1) accent else Color.White).copy(alpha = 0.09f + k * 0.03f))
            }
        }

        CardPattern.MOUNTAIN_PEAKS -> {
            val back = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.68f)
                lineTo(w * 0.25f, h * 0.40f)
                lineTo(w * 0.50f, h * 0.66f)
                lineTo(w * 0.78f, h * 0.32f)
                lineTo(w, h * 0.56f)
                lineTo(w, h)
                close()
            }
            val front = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.80f)
                lineTo(w * 0.32f, h * 0.58f)
                lineTo(w * 0.60f, h * 0.80f)
                lineTo(w * 0.88f, h * 0.54f)
                lineTo(w, h * 0.70f)
                lineTo(w, h)
                close()
            }
            drawPath(back, color = Color.White.copy(alpha = 0.11f))
            drawPath(front, color = accent.copy(alpha = 0.18f))
            drawCircle(accent.copy(alpha = 0.28f), radius = w * 0.085f, center = Offset(w * 0.80f, h * 0.24f))
        }

        CardPattern.RIBBON_SWEEP -> {
            val ribbon = Path().apply {
                moveTo(-w * 0.1f, h * 0.9f)
                cubicTo(w * 0.25f, h * 0.15f, w * 0.65f, h * 0.95f, w * 1.1f, h * 0.18f)
            }
            drawPath(ribbon, color = accent.copy(alpha = 0.24f), style = Stroke(width = w * 0.11f, cap = StrokeCap.Round))
            drawPath(ribbon, color = Color.White.copy(alpha = 0.16f), style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))
        }

        CardPattern.GEOMETRIC_GRID -> {
            val step = w / 10f
            for (i in 1..9) {
                drawLine(Color.White.copy(alpha = 0.09f), Offset(i * step, 0f), Offset(i * step, h), strokeWidth = 1.dp.toPx())
            }
            val rowStep = h / 6f
            for (j in 1..5) {
                drawLine(Color.White.copy(alpha = 0.09f), Offset(0f, j * rowStep), Offset(w, j * rowStep), strokeWidth = 1.dp.toPx())
            }
            for (i in 2..8 step 2) {
                for (j in 1..5 step 2) {
                    drawCircle(accent.copy(alpha = 0.42f), radius = 2.6.dp.toPx(), center = Offset(i * step, j * rowStep))
                }
            }
        }

        CardPattern.HEX_HONEYCOMB -> {
            val r = w * 0.085f
            val dx = r * 1.72f
            val dy = r * 1.48f
            for (row in 0..5) {
                for (col in 0..7) {
                    val cx = col * dx + if (row % 2 == 1) dx / 2f else 0f
                    val cy = row * dy
                    val hex = Path().apply {
                        for (s in 0..5) {
                            val a = (60.0 * s - 30.0) * (PI / 180.0)
                            val px = cx + (r * 0.9f * cos(a)).toFloat()
                            val py = cy + (r * 0.9f * sin(a)).toFloat()
                            if (s == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(hex, color = accent.copy(alpha = 0.14f), style = Stroke(width = 1.dp.toPx()))
                }
            }
        }

        CardPattern.CIRCUIT_TECH -> {
            val stroke = 1.5.dp.toPx()
            val lines = listOf(
                Pair(Offset(w * 0.55f, h * 0.15f), Offset(w * 0.80f, h * 0.15f)),
                Pair(Offset(w * 0.80f, h * 0.15f), Offset(w * 0.88f, h * 0.30f)),
                Pair(Offset(w * 0.62f, h * 0.42f), Offset(w * 0.95f, h * 0.42f)),
                Pair(Offset(w * 0.10f, h * 0.85f), Offset(w * 0.38f, h * 0.85f)),
                Pair(Offset(w * 0.38f, h * 0.85f), Offset(w * 0.48f, h * 0.68f)),
                Pair(Offset(w * 0.68f, h * 0.72f), Offset(w * 0.92f, h * 0.72f))
            )
            lines.forEach { (a, b) ->
                drawLine(accent.copy(alpha = 0.38f), a, b, strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(accent.copy(alpha = 0.62f), radius = 3.dp.toPx(), center = a)
                drawCircle(Color.White.copy(alpha = 0.55f), radius = 2.6.dp.toPx(), center = b)
            }
        }

        CardPattern.SUNBURST_RAYS -> {
            val origin = Offset(w * 0.88f, h * 0.12f)
            for (i in 0..9) {
                val a1 = (100f + i * 16f) * (PI / 180.0)
                val a2 = (100f + i * 16f + 7f) * (PI / 180.0)
                val ray = Path().apply {
                    moveTo(origin.x, origin.y)
                    lineTo(origin.x + (w * 1.4f * cos(a1)).toFloat(), origin.y + (w * 1.4f * sin(a1)).toFloat())
                    lineTo(origin.x + (w * 1.4f * cos(a2)).toFloat(), origin.y + (w * 1.4f * sin(a2)).toFloat())
                    close()
                }
                drawPath(ray, color = accent.copy(alpha = if (i % 2 == 0) 0.16f else 0.08f))
            }
        }

        CardPattern.MARBLE_VEINS -> {
            val vein1 = Path().apply {
                moveTo(w * 0.05f, 0f)
                cubicTo(w * 0.25f, h * 0.35f, w * 0.42f, h * 0.22f, w * 0.62f, h * 0.68f)
                cubicTo(w * 0.72f, h * 0.88f, w * 0.84f, h * 0.78f, w, h * 0.96f)
            }
            val vein2 = Path().apply {
                moveTo(w * 0.42f, 0f)
                cubicTo(w * 0.52f, h * 0.28f, w * 0.76f, h * 0.20f, w, h * 0.45f)
            }
            drawPath(vein1, color = accent.copy(alpha = 0.28f), style = Stroke(width = 2.6.dp.toPx()))
            drawPath(vein1, color = Color.White.copy(alpha = 0.22f), style = Stroke(width = 1.dp.toPx()))
            drawPath(vein2, color = accent.copy(alpha = 0.22f), style = Stroke(width = 1.8.dp.toPx()))
        }

        CardPattern.DIAMOND_FACETS -> {
            val shards = listOf(
                listOf(Offset(w * 0.50f, 0f), Offset(w * 0.82f, h * 0.38f), Offset(w * 0.58f, h * 0.65f)),
                listOf(Offset(w * 0.82f, h * 0.38f), Offset(w, 0f), Offset(w, h * 0.68f)),
                listOf(Offset(0f, h * 0.45f), Offset(w * 0.28f, h * 0.28f), Offset(w * 0.22f, h)),
                listOf(Offset(w * 0.36f, h), Offset(w * 0.58f, h * 0.65f), Offset(w * 0.84f, h))
            )
            shards.forEachIndexed { idx, pts ->
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    lineTo(pts[1].x, pts[1].y)
                    lineTo(pts[2].x, pts[2].y)
                    close()
                }
                drawPath(path, color = (if (idx % 2 == 0) Color.White else accent).copy(alpha = 0.14f))
                drawPath(path, color = Color.White.copy(alpha = 0.16f), style = Stroke(width = 0.9.dp.toPx()))
            }
        }

        CardPattern.STARFIELD_COSMIC -> {
            // Nebula rings
            rotate(degrees = -20f, pivot = Offset(w * 0.72f, h * 0.44f)) {
                drawOval(
                    color = accent.copy(alpha = 0.24f),
                    topLeft = Offset(w * 0.42f, h * 0.24f),
                    size = Size(w * 0.60f, h * 0.40f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            val stars = listOf(
                0.15f to 0.22f, 0.28f to 0.14f, 0.42f to 0.32f, 0.58f to 0.18f,
                0.76f to 0.24f, 0.88f to 0.36f, 0.68f to 0.58f, 0.82f to 0.78f,
                0.34f to 0.74f, 0.12f to 0.62f, 0.48f to 0.88f, 0.92f to 0.16f
            )
            stars.forEachIndexed { idx, (fx, fy) ->
                val r = if (idx % 3 == 0) 2.5.dp.toPx() else 1.4.dp.toPx()
                drawCircle(Color.White.copy(alpha = if (idx % 2 == 0) 0.7f else 0.42f), radius = r, center = Offset(w * fx, h * fy))
            }
        }

        CardPattern.GOLD_FILIGREE -> {
            val pad = 9.dp.toPx()
            drawRoundRect(
                color = accent.copy(alpha = 0.48f),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
            val pad2 = 14.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(pad2, pad2),
                size = Size(w - pad2 * 2f, h - pad2 * 2f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
            )
            drawCircle(accent.copy(alpha = 0.14f), radius = w * 0.24f, center = Offset(w * 0.84f, h * 0.5f), style = Stroke(1.2.dp.toPx()))
            drawCircle(accent.copy(alpha = 0.20f), radius = w * 0.17f, center = Offset(w * 0.84f, h * 0.5f), style = Stroke(1.2.dp.toPx()))
        }

        CardPattern.NEON_FRAME -> {
            val pad = 7.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(listOf(accent, Color.White, accent)),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx())
            )
            // Corner HUD brackets
            val len = 24.dp.toPx()
            val cPad = 14.dp.toPx()
            drawLine(accent.copy(alpha = 0.8f), Offset(cPad, cPad), Offset(cPad + len, cPad), strokeWidth = 2.2.dp.toPx())
            drawLine(accent.copy(alpha = 0.8f), Offset(cPad, cPad), Offset(cPad, cPad + len), strokeWidth = 2.2.dp.toPx())
            drawLine(accent.copy(alpha = 0.8f), Offset(w - cPad, h - cPad), Offset(w - cPad - len, h - cPad), strokeWidth = 2.2.dp.toPx())
            drawLine(accent.copy(alpha = 0.8f), Offset(w - cPad, h - cPad), Offset(w - cPad, h - cPad - len), strokeWidth = 2.2.dp.toPx())
        }

        CardPattern.CROWN_IMPERIAL -> {
            // Double royal frame
            val pad = 8.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(listOf(accent, Color.White, accent.copy(alpha = 0.6f))),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            // Orbital halo
            drawCircle(
                color = accent.copy(alpha = 0.16f),
                radius = h * 0.48f,
                center = Offset(w * 0.78f, h * 0.48f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Iconic crown silhouette watermark
            val cx = w * 0.78f
            val cy = h * 0.50f
            val cw = w * 0.22f
            val ch = h * 0.22f
            val crown = Path().apply {
                moveTo(cx - cw / 2f, cy + ch / 2f)
                lineTo(cx - cw * 0.58f, cy - ch * 0.22f)
                lineTo(cx - cw * 0.22f, cy + ch * 0.08f)
                lineTo(cx, cy - ch * 0.48f)
                lineTo(cx + cw * 0.22f, cy + ch * 0.08f)
                lineTo(cx + cw * 0.58f, cy - ch * 0.22f)
                lineTo(cx + cw / 2f, cy + ch / 2f)
                close()
            }
            drawPath(crown, color = accent.copy(alpha = 0.22f))
            drawPath(crown, color = Color.White.copy(alpha = 0.34f), style = Stroke(width = 1.3.dp.toPx()))
            // Sparkle gems
            val gems = listOf(cx - cw * 0.58f to cy - ch * 0.28f, cx to cy - ch * 0.55f, cx + cw * 0.58f to cy - ch * 0.28f)
            gems.forEach { (gx, gy) ->
                drawCircle(contentColor.copy(alpha = 0.5f), radius = 2.6.dp.toPx(), center = Offset(gx, gy))
            }
        }
    }
}
