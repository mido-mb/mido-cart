package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TradePosition
import com.example.data.model.UiState
import com.example.data.model.Wallet
import com.example.data.util.CardCryptoUtils
import com.example.ui.components.MidoCoin3D
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.MidoErrorRed
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.MidoSuccessGreen
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private val tradeDurations = listOf(10L, 20L, 30L, 60L)
private val quickStakes = listOf(1L, 5L, 10L, 25L, 50L)

private const val CHART_POINT_COUNT = 44
private const val TICK_INTERVAL_SEC = 0.58f

/**
 * Zero-allocation 60 FPS chart simulation state.
 * Mutated inside withFrameNanos and read inside Canvas draw scope only.
 */
private class SmoothChartEngine {
    val history = DoubleArray(CHART_POINT_COUNT)
    var scrollFrac = 0f
    var livePrice = 100.0
    var targetPrice = 100.0
    var lastTickPrice = 100.0
    var displayMin = 92.0
    var displayMax = 108.0
    var elapsedSec = 0f
    var gridOffsetSteps = 0f
    var lastUiReadoutMs = 0L

    init {
        var p = 100.0
        for (i in 0 until CHART_POINT_COUNT) {
            p = (p + Random.nextDouble(-1.35, 1.35)).coerceIn(68.0, 148.0)
            history[i] = p
        }
        livePrice = history[CHART_POINT_COUNT - 1]
        lastTickPrice = history[CHART_POINT_COUNT - 2]
        targetPrice = nextTarget(livePrice)
        val lo = history.minOrNull() ?: 92.0
        val hi = history.maxOrNull() ?: 108.0
        val sp = (hi - lo).coerceAtLeast(4.0)
        displayMin = lo - sp * 0.16
        displayMax = hi + sp * 0.16
    }

    private fun nextTarget(prev: Double): Double {
        val delta = Random.nextDouble(-2.15, 2.15)
        val pull = (100.0 - prev) * 0.045
        return (prev + delta + pull).coerceIn(58.0, 162.0)
    }

    fun step(dtSec: Float, entryPrice: Double?) {
        val dt = dtSec.coerceIn(0f, 0.05f)
        elapsedSec += dt
        scrollFrac += dt / TICK_INTERVAL_SEC
        gridOffsetSteps += dt / TICK_INTERVAL_SEC

        // Smooth frame-rate-independent damping + tiny live micro-wave
        val damp = 1.0 - exp((-6.2 * dt).toDouble())
        val micro = sin((elapsedSec * 4.7f).toDouble()) * 0.045
        livePrice = (livePrice + (targetPrice - livePrice) * damp + micro * dt * 2.4)
            .coerceIn(55.0, 165.0)

        if (scrollFrac >= 1f) {
            scrollFrac -= 1f
            // Shift left in-place (zero allocations)
            System.arraycopy(history, 1, history, 0, CHART_POINT_COUNT - 1)
            history[CHART_POINT_COUNT - 1] = livePrice
            lastTickPrice = history[CHART_POINT_COUNT - 2]
            targetPrice = nextTarget(livePrice)
        }

        // Smoothly damp Y-axis bounds so vertical scale glides cleanly
        var minP = livePrice
        var maxP = livePrice
        for (i in 0 until CHART_POINT_COUNT) {
            val v = history[i]
            if (v < minP) minP = v
            if (v > maxP) maxP = v
        }
        if (entryPrice != null) {
            if (entryPrice < minP) minP = entryPrice
            if (entryPrice > maxP) maxP = entryPrice
        }
        val span = (maxP - minP).coerceAtLeast(3.5)
        val goalMin = minP - span * 0.16
        val goalMax = maxP + span * 0.16
        val axisDamp = 1.0 - exp((-4.8 * dt).toDouble())
        displayMin += (goalMin - displayMin) * axisDamp
        displayMax += (goalMax - displayMax) * axisDamp
    }

    fun startPrice(): Double = history[0]
}

@Composable
fun TradingScreen(
    wallet: Wallet?,
    tradesState: UiState<List<TradePosition>>,
    isBusy: Boolean,
    onOpenTrade: (
        direction: String,
        stake: Long,
        entryPrice: Double,
        durationSec: Long,
        onOpened: (TradePosition) -> Unit
    ) -> Unit,
    onSettleTrade: (
        tradeId: String,
        exitPrice: Double,
        onSettled: (TradePosition) -> Unit
    ) -> Unit
) {
    val balance = wallet?.balance ?: 0L
    val haptic = LocalHapticFeedback.current

    // Silky-smooth 60 FPS random-walk chart engine (zero per-frame allocations)
    val chartEngine = remember { SmoothChartEngine() }
    val frameTick = remember { mutableLongStateOf(0L) }

    var currentPrice by remember { mutableDoubleStateOf(chartEngine.livePrice) }
    var previousPrice by remember { mutableDoubleStateOf(chartEngine.lastTickPrice) }
    var priceChangePct by remember {
        val base = chartEngine.startPrice().coerceAtLeast(1.0)
        mutableDoubleStateOf(((currentPrice - base) / base) * 100.0)
    }

    var selectedDuration by remember { mutableLongStateOf(10L) }
    var stakeInput by remember { mutableStateOf("5") }
    var activeTrade by remember { mutableStateOf<TradePosition?>(null) }
    var remainingSec by remember { mutableIntStateOf(0) }
    var settlingTradeId by remember { mutableStateOf<String?>(null) }
    var lastResultText by remember { mutableStateOf<String?>(null) }
    var lastResultWon by remember { mutableStateOf<Boolean?>(null) }

    val parsedStake = stakeInput.trim().toLongOrNull() ?: 0L
    val isStakeValid = parsedStake in 1L..100_000L && parsedStake <= balance

    // True 60/120 FPS frame-synchronized animation loop
    LaunchedEffect(activeTrade?.entryPrice) {
        val activeEntry = activeTrade?.entryPrice
        var prevFrameNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (prevFrameNanos == 0L) {
                    prevFrameNanos = nowNanos
                    return@withFrameNanos
                }
                val dt = (nowNanos - prevFrameNanos) / 1_000_000_000f
                prevFrameNanos = nowNanos

                chartEngine.step(dt, activeEntry)
                frameTick.longValue = nowNanos

                // Update Compose text readouts smoothly at ~10 Hz to avoid unnecessary text layout work
                val nowMs = nowNanos / 1_000_000L
                if (nowMs - chartEngine.lastUiReadoutMs >= 100L) {
                    chartEngine.lastUiReadoutMs = nowMs
                    previousPrice = chartEngine.lastTickPrice
                    currentPrice = chartEngine.livePrice
                    val start = chartEngine.startPrice().coerceAtLeast(1.0)
                    priceChangePct = ((chartEngine.livePrice - start) / start) * 100.0
                }
            }
        }
    }

    // Active trade countdown & automatic settlement
    LaunchedEffect(activeTrade?.id) {
        val trade = activeTrade ?: return@LaunchedEffect
        remainingSec = trade.durationSec.toInt()
        while (remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (settlingTradeId == trade.id) return@LaunchedEffect
        settlingTradeId = trade.id
        val exit = currentPrice
        onSettleTrade(trade.id, exit) { settled ->
            activeTrade = null
            settlingTradeId = null
            lastResultWon = when (settled.status) {
                "won" -> true
                "tie" -> null
                else -> false
            }
            lastResultText = when (settled.status) {
                "won" -> "ربحت +${CardCryptoUtils.formatMc(settled.payout)} MD COIN (×2)!"
                "tie" -> "تعادل! تم إرجاع ${CardCryptoUtils.formatMc(settled.payout)} MD COIN"
                else -> "خسرت ${CardCryptoUtils.formatMc(settled.stake)} MD COIN — جرّب مرة أخرى"
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val isRising = currentPrice >= previousPrice
    val trendColor by animateColorAsState(
        targetValue = if (isRising) MidoSuccessGreen else MidoErrorRed,
        animationSpec = tween(250),
        label = "trend_color"
    )

    val orphanedOpenTrades = ((tradesState as? UiState.Success)?.data ?: emptyList())
        .filter { it.status == "open" && it.id != activeTrade?.id && it.id != settlingTradeId }

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header + Live Balance Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "التداول السريع",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MidoSuccessGreen.copy(alpha = pulseAlpha))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "سوق MD COIN المحاكي • مباشر",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        MidoCoin3D(size = 22.dp, animateGleam = false)
                        Spacer(Modifier.width(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = CardCryptoUtils.formatMc(balance),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 2. Live Animated Stock Chart Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Ticker row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "مؤشر MIDO / MD",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = String.format(Locale.US, "%.2f", currentPrice),
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = trendColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isRising) Icons.AutoMirrored.Rounded.TrendingUp
                                    else Icons.AutoMirrored.Rounded.TrendingDown,
                                    contentDescription = if (isRising) "صعود" else "هبوط",
                                    tint = trendColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    val sign = if (priceChangePct >= 0) "+" else ""
                                    Text(
                                        text = String.format(Locale.US, "%s%.2f%%", sign, priceChangePct),
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = trendColor
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 60 FPS Smooth-Scrolling Chart Canvas (zero per-frame object allocations)
                    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                    val labelArgb = android.graphics.Color.argb(170, 148, 163, 184)
                    val entryPrice = activeTrade?.entryPrice
                    val entryColor = if (activeTrade?.direction == "buy") MidoSuccessGreen else MidoErrorRed
                    val linePath = remember { Path() }
                    val fillPath = remember { Path() }
                    val arrowPath = remember { Path() }
                    val hDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }
                    val liveDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }
                    val entryDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f) }
                    val axisPaint = remember {
                        android.graphics.Paint().apply {
                            isAntiAlias = true
                            textAlign = android.graphics.Paint.Align.LEFT
                        }
                    }
                    val pillTextPaint = remember {
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            isAntiAlias = true
                            isFakeBoldText = true
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(trendColor.copy(alpha = 0.045f))
                        ) {
                            // Read frameTick inside draw phase ONLY so Compose redraws at full 60/120 FPS without recomposing the screen
                            @Suppress("UNUSED_EXPRESSION")
                            frameTick.longValue

                            val padTop = 18.dp.toPx()
                            val padBottom = 18.dp.toPx()
                            val padLeft = 8.dp.toPx()
                            val padRight = 58.dp.toPx()
                            val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                            val adjMin = chartEngine.displayMin
                            val adjMax = chartEngine.displayMax
                            val adjSpan = (adjMax - adjMin).coerceAtLeast(1.0)

                            fun yOf(price: Double): Float {
                                val norm = ((price - adjMin) / adjSpan).toFloat().coerceIn(0f, 1f)
                                return padTop + chartH * (1f - norm)
                            }

                            axisPaint.color = labelArgb
                            axisPaint.textSize = 10.5.sp.toPx()

                            val stepX = chartW / (CHART_POINT_COUNT - 1).coerceAtLeast(1)

                            // Scrolling vertical grid lines synced to continuous 60 FPS motion
                            val gridEvery = 6
                            val vShift = (chartEngine.gridOffsetSteps % gridEvery) * stepX
                            var gx = padLeft + chartW - vShift
                            while (gx >= padLeft) {
                                drawLine(
                                    color = gridColor.copy(alpha = 0.55f),
                                    start = Offset(gx, padTop),
                                    end = Offset(gx, padTop + chartH),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                                gx -= gridEvery * stepX
                            }

                            // Horizontal dashed grid lines + right-side price labels
                            for (step in 0..3) {
                                val frac = step / 3f
                                val pVal = adjMax - adjSpan * frac
                                val gy = padTop + chartH * frac
                                drawLine(
                                    color = gridColor,
                                    start = Offset(padLeft, gy),
                                    end = Offset(padLeft + chartW, gy),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = hDashEffect
                                )
                                drawContext.canvas.nativeCanvas.drawText(
                                    String.format(Locale.US, "%.1f", pVal),
                                    padLeft + chartW + 7.dp.toPx(),
                                    gy + 3.5.dp.toPx(),
                                    axisPaint
                                )
                            }

                            // Build smooth continuously scrolling Bezier spline path (no array allocations)
                            val scrollPx = chartEngine.scrollFrac * stepX
                            val liveTipX = padLeft + chartW - 6.dp.toPx()
                            val liveTipY = yOf(chartEngine.livePrice)

                            linePath.reset()
                            val hist = chartEngine.history
                            val x0 = (liveTipX - (CHART_POINT_COUNT - 1 + chartEngine.scrollFrac) * stepX)
                            val firstY = yOf(hist[0])
                            linePath.moveTo(x0.coerceAtLeast(padLeft), firstY)

                            var prevX = x0.coerceAtLeast(padLeft)
                            var prevY = firstY
                            for (i in 1 until CHART_POINT_COUNT) {
                                val rawX = padLeft + (i * stepX) - scrollPx
                                val currX = rawX.coerceIn(padLeft, liveTipX)
                                val currY = yOf(hist[i])
                                val midX = (prevX + currX) * 0.5f
                                linePath.cubicTo(midX, prevY, midX, currY, currX, currY)
                                prevX = currX
                                prevY = currY
                            }
                            // Final live segment gliding right into the 60 FPS moving tip
                            val lastMidX = (prevX + liveTipX) * 0.5f
                            linePath.cubicTo(lastMidX, prevY, lastMidX, liveTipY, liveTipX, liveTipY)

                            fillPath.reset()
                            fillPath.addPath(linePath)
                            fillPath.lineTo(liveTipX, padTop + chartH)
                            fillPath.lineTo(padLeft, padTop + chartH)
                            fillPath.close()

                            // Layered soft vertical area glow
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        trendColor.copy(alpha = 0.30f),
                                        trendColor.copy(alpha = 0.08f),
                                        trendColor.copy(alpha = 0.0f)
                                    ),
                                    startY = padTop,
                                    endY = padTop + chartH
                                )
                            )

                            // Subtle outer neon bloom under the main stroke
                            drawPath(
                                path = linePath,
                                color = trendColor.copy(alpha = 0.24f),
                                style = Stroke(
                                    width = 6.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Razor-sharp main chart stroke
                            drawPath(
                                path = linePath,
                                color = trendColor,
                                style = Stroke(
                                    width = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Active trade entry marker line
                            if (entryPrice != null) {
                                val ey = yOf(entryPrice)
                                drawLine(
                                    color = entryColor,
                                    start = Offset(padLeft, ey),
                                    end = Offset(padLeft + chartW, ey),
                                    strokeWidth = 1.8.dp.toPx(),
                                    pathEffect = entryDashEffect
                                )
                                drawCircle(
                                    color = entryColor,
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(padLeft + chartW, ey)
                                )
                            }

                            // Horizontal dashed live crosshair line
                            drawLine(
                                color = trendColor.copy(alpha = 0.65f),
                                start = Offset(padLeft, liveTipY),
                                end = Offset(padLeft + chartW, liveTipY),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = liveDashEffect
                            )

                            // Live price pill badge on right axis
                            val pillW = 50.dp.toPx()
                            val pillH = 20.dp.toPx()
                            val pillLeft = padLeft + chartW + 4.dp.toPx()
                            val pillTop = (liveTipY - pillH / 2f).coerceIn(4.dp.toPx(), size.height - pillH - 4.dp.toPx())
                            drawRoundRect(
                                color = trendColor,
                                topLeft = Offset(pillLeft, pillTop),
                                size = androidx.compose.ui.geometry.Size(pillW, pillH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            pillTextPaint.textSize = 10.sp.toPx()
                            drawContext.canvas.nativeCanvas.drawText(
                                String.format(Locale.US, "%.2f", chartEngine.livePrice),
                                pillLeft + pillW / 2f,
                                pillTop + pillH * 0.69f,
                                pillTextPaint
                            )

                            // Smooth continuous pulsing halo + crisp live tip with subtle direction arrow
                            val ripplePhase = (chartEngine.elapsedSec * 1.15f) % 1f
                            drawCircle(
                                color = trendColor.copy(alpha = (1f - ripplePhase) * 0.35f),
                                radius = (5.dp.toPx() + ripplePhase * 15.dp.toPx()),
                                center = Offset(liveTipX, liveTipY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 5.5.dp.toPx(),
                                center = Offset(liveTipX, liveTipY)
                            )
                            drawCircle(
                                color = trendColor,
                                radius = 3.6.dp.toPx(),
                                center = Offset(liveTipX, liveTipY)
                            )

                            // Tiny floating directional chevron above/below the tip
                            val tipRising = chartEngine.livePrice >= chartEngine.lastTickPrice
                            val chevOffsetY = if (tipRising) -11.dp.toPx() else 11.dp.toPx()
                            val chevHalfW = 4.dp.toPx()
                            val chevH = 4.5.dp.toPx()
                            arrowPath.reset()
                            if (tipRising) {
                                arrowPath.moveTo(liveTipX, liveTipY + chevOffsetY - chevH / 2f)
                                arrowPath.lineTo(liveTipX - chevHalfW, liveTipY + chevOffsetY + chevH / 2f)
                                arrowPath.lineTo(liveTipX + chevHalfW, liveTipY + chevOffsetY + chevH / 2f)
                            } else {
                                arrowPath.moveTo(liveTipX, liveTipY + chevOffsetY + chevH / 2f)
                                arrowPath.lineTo(liveTipX - chevHalfW, liveTipY + chevOffsetY - chevH / 2f)
                                arrowPath.lineTo(liveTipX + chevHalfW, liveTipY + chevOffsetY - chevH / 2f)
                            }
                            arrowPath.close()
                            drawPath(path = arrowPath, color = trendColor)
                        }
                    }

                    // Active trade live countdown bar
                    activeTrade?.let { trade ->
                        Spacer(Modifier.height(14.dp))
                        val diff = currentPrice - trade.entryPrice
                        val winningNow = when {
                            abs(diff) < 0.0001 -> null
                            trade.direction == "buy" -> diff > 0.0
                            else -> diff < 0.0
                        }
                        val statusColor = when (winningNow) {
                            true -> MidoSuccessGreen
                            false -> MidoErrorRed
                            null -> MidoSkyBlue
                        }
                        val statusLabel = when (winningNow) {
                            true -> "في الربح ▲"
                            false -> "في الخسارة ▼"
                            null -> "تعادل"
                        }
                        val dirAr = if (trade.direction == "buy") "شراء" else "بيع"
                        val progress = (remainingSec.toFloat() / trade.durationSec.toFloat().coerceAtLeast(1f))
                            .coerceIn(0f, 1f)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = statusColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "صفقة $dirAr جارية • ${CardCryptoUtils.formatMc(trade.stake)} MD COIN",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = statusLabel,
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = statusColor
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = statusColor,
                                    trackColor = statusColor.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "Entry: ${String.format(Locale.US, "%.2f", trade.entryPrice)}",
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (remainingSec > 0) "متبقي ${remainingSec} ث" else "جارٍ احتساب النتيجة...",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }

                    // Last settled result banner
                    if (activeTrade == null && lastResultText != null) {
                        Spacer(Modifier.height(12.dp))
                        val resColor = when (lastResultWon) {
                            true -> MidoSuccessGreen
                            false -> MidoErrorRed
                            null -> MidoSkyBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = resColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lastResultText!!,
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = resColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Recover any open trade left from a previous session
        if (orphanedOpenTrades.isNotEmpty() && activeTrade == null) {
            item {
                val pending = orphanedOpenTrades.first()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MidoSkyBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MidoSkyLight.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لديك صفقة مفتوحة (${CardCryptoUtils.formatMc(pending.stake)} MD COIN)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اضغط لإنهائها وحساب نتيجتها بالسعر الحالي.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                onSettleTrade(pending.id, currentPrice) { settled ->
                                    lastResultWon = when (settled.status) {
                                        "won" -> true
                                        "tie" -> null
                                        else -> false
                                    }
                                    lastResultText = when (settled.status) {
                                        "won" -> "ربحت +${CardCryptoUtils.formatMc(settled.payout)} MD COIN (×2)!"
                                        "tie" -> "تعادل! تم إرجاع ${CardCryptoUtils.formatMc(settled.payout)} MD COIN"
                                        else -> "خسرت ${CardCryptoUtils.formatMc(settled.stake)} MD COIN"
                                    }
                                }
                            },
                            modifier = Modifier.testTag("settle_pending_trade_button")
                        ) {
                            Text("إنهاء الصفقة", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Controls Card (Time + Amount + Green Buy / Red Sell)
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Time Selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "المدة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "اختر مدة الصفقة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tradeDurations.forEach { sec ->
                            val selected = selectedDuration == sec
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = activeTrade == null) {
                                        selectedDuration = sec
                                    }
                                    .testTag("trade_duration_${sec}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${sec} ث",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Stake / Amount input
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "كمية الإيداع (MD COIN) • الربح ×2",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        OutlinedTextField(
                            value = stakeInput,
                            onValueChange = { raw ->
                                stakeInput = raw.filter { it.isDigit() }.take(6)
                            },
                            enabled = activeTrade == null && !isBusy,
                            singleLine = true,
                            label = { Text("المبلغ بعملات MD COIN") },
                            supportingText = {
                                val helper = when {
                                    balance == 0L -> "رصيدك 0 — اجمع عملات من المكافآت أولاً."
                                    parsedStake > balance -> "المبلغ أكبر من رصيدك (${CardCryptoUtils.formatMc(balance)} MD COIN)."
                                    parsedStake > 0L -> "الربح المتوقع عند النجاح: +${CardCryptoUtils.formatMc(parsedStake * 2L)} MD COIN"
                                    else -> "أدخل مبلغاً أكبر من 0"
                                }
                                Text(
                                    text = helper,
                                    color = if (parsedStake > balance || balance == 0L) MidoErrorRed
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trade_stake_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickStakes) { amt ->
                                val selected = parsedStake == amt
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MidoSkyBlue.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (selected) BorderStroke(1.dp, MidoSkyBlue) else null,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = activeTrade == null && !isBusy) {
                                            stakeInput = amt.toString()
                                        }
                                        .testTag("trade_preset_${amt}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = "$amt MD",
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (selected) MidoSkyBlue
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Buy (Green) & Sell (Red) Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (activeTrade != null || !isStakeValid || isBusy) return@Button
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                lastResultText = null
                                onOpenTrade("buy", parsedStake, currentPrice, selectedDuration) { opened ->
                                    activeTrade = opened
                                }
                            },
                            enabled = activeTrade == null && isStakeValid && !isBusy,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidoSuccessGreen,
                                contentColor = Color.White,
                                disabledContainerColor = MidoSuccessGreen.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("trade_buy_button")
                        ) {
                            if (isBusy && activeTrade == null) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "شراء صعود",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "شراء",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (activeTrade != null || !isStakeValid || isBusy) return@Button
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                lastResultText = null
                                onOpenTrade("sell", parsedStake, currentPrice, selectedDuration) { opened ->
                                    activeTrade = opened
                                }
                            },
                            enabled = activeTrade == null && isStakeValid && !isBusy,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidoErrorRed,
                                contentColor = Color.White,
                                disabledContainerColor = MidoErrorRed.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("trade_sell_button")
                        ) {
                            if (isBusy && activeTrade == null) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "بيع هبوط",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "بيع",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                        }
                    }

                    // Simulation transparency note
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "تنبيه",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "حركة السهم محاكاة عشوائية للترفيه بعملات MD COIN الافتراضية فقط.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 4. Recent Trades History
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "سجل الصفقات",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "سجل الصفقات",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        when (tradesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = tradesState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            is UiState.Success -> {
                val list = tradesState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لا توجد صفقات بعد — اختر المبلغ والمدة ثم اضغط شراء أو بيع!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(22.dp)
                            )
                        }
                    }
                } else {
                    items(list, key = { it.id.ifBlank { "${it.direction}_${it.stake}_${it.entryPrice}" } }) { trade ->
                        TradeHistoryRow(trade = trade)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun TradeHistoryRow(trade: TradePosition) {
    val isBuy = trade.direction == "buy"
    val statusColor = when (trade.status) {
        "won" -> MidoSuccessGreen
        "lost" -> MidoErrorRed
        "tie" -> MidoSkyBlue
        else -> MidoSkyLight
    }
    val statusText = when (trade.status) {
        "won" -> "ربح +${CardCryptoUtils.formatMc(trade.payout)}"
        "lost" -> "خسارة -${CardCryptoUtils.formatMc(trade.stake)}"
        "tie" -> "تعادل"
        else -> "مفتوحة"
    }
    val timeText = trade.createdAt?.toDate()?.let { date ->
        SimpleDateFormat("dd/MM HH:mm", Locale.US).format(date)
    } ?: SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date())

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = (if (isBuy) MidoSuccessGreen else MidoErrorRed).copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isBuy) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = if (isBuy) "شراء" else "بيع",
                        tint = if (isBuy) MidoSuccessGreen else MidoErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (isBuy) "شراء" else "بيع"} • ${trade.durationSec} ث",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val exitStr = trade.exitPrice?.let { String.format(Locale.US, " → %.2f", it) } ?: ""
                    Text(
                        text = "${String.format(Locale.US, "%.2f", trade.entryPrice)}$exitStr  •  $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = statusText,
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
