package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Wallet
import com.example.data.util.CardCryptoUtils
import com.example.ui.components.MidoCoin3D
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.MidoCyanGlow
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoErrorRed
import com.example.ui.theme.MidoGold
import com.example.ui.theme.MidoGoldDeep
import com.example.ui.theme.MidoGoldLight
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.MidoSuccessGreen
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val ROUND_DURATION_SEC = 15f

/**
 * Converts final arcade score strictly into 1..5 MD COIN reward.
 */
fun scoreToMiniGameReward(score: Int): Long = when {
    score >= 22 -> 5L
    score >= 15 -> 4L
    score >= 9 -> 3L
    score >= 4 -> 2L
    else -> 1L
}

private enum class GamePhase {
    READY,
    PLAYING,
    FINISHED
}

private enum class FallingKind(val points: Int) {
    BLUE_COIN(1),
    GOLD_COIN(3),
    MINE(-2)
}

private class FallingItem(
    var xNorm: Float,
    var yNorm: Float,
    var speedY: Float,
    var radiusNorm: Float,
    var spin: Float,
    var kind: FallingKind,
    var alive: Boolean = true
)

private class BurstParticle(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var color: Color
)

private class ScorePopup(
    var xNorm: Float,
    var yNorm: Float,
    var label: String,
    var color: Color,
    var life: Float
)

private class CoinCatcherEngine {
    val items = ArrayList<FallingItem>(24)
    val particles = ArrayList<BurstParticle>(60)
    val popups = ArrayList<ScorePopup>(16)

    var paddleX = 0.5f // normalized 0..1
    var score = 0
    var timeLeft = ROUND_DURATION_SEC
    var spawnTimer = 0f
    var shakeTimer = 0f
    var redFlash = 0f
    var elapsed = 0f

    fun reset() {
        items.clear()
        particles.clear()
        popups.clear()
        paddleX = 0.5f
        score = 0
        timeLeft = ROUND_DURATION_SEC
        spawnTimer = 0.15f
        shakeTimer = 0f
        redFlash = 0f
        elapsed = 0f
    }

    private fun spawnOne() {
        val roll = Random.nextFloat()
        val kind = when {
            roll < 0.20f -> FallingKind.MINE
            roll < 0.42f -> FallingKind.GOLD_COIN
            else -> FallingKind.BLUE_COIN
        }
        val speed = when (kind) {
            FallingKind.GOLD_COIN -> Random.nextFloat() * 0.26f + 0.56f
            FallingKind.MINE -> Random.nextFloat() * 0.20f + 0.44f
            FallingKind.BLUE_COIN -> Random.nextFloat() * 0.22f + 0.42f
        }
        val radius = if (kind == FallingKind.GOLD_COIN) 0.046f else 0.052f
        items.add(
            FallingItem(
                xNorm = Random.nextFloat() * 0.80f + 0.10f,
                yNorm = -0.06f,
                speedY = speed,
                radiusNorm = radius,
                spin = Random.nextFloat() * 360f,
                kind = kind
            )
        )
    }

    private fun spawnBurst(x: Float, y: Float, color: Color) {
        repeat(9) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val spd = Random.nextFloat() * 0.26f + 0.10f
            particles.add(
                BurstParticle(
                    xNorm = x,
                    yNorm = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd - 0.12f,
                    life = 0.48f,
                    color = color
                )
            )
        }
    }

    /**
     * Returns true while playing, false when round ends.
     */
    fun step(
        dtRaw: Float,
        onEvent: (kind: FallingKind) -> Unit
    ): Boolean {
        val dt = dtRaw.coerceIn(0f, 0.05f)
        elapsed += dt
        timeLeft = (timeLeft - dt).coerceAtLeast(0f)
        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (redFlash > 0f) redFlash = (redFlash - dt * 2.4f).coerceAtLeast(0f)

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnOne()
            // Gently speed up spawns during final seconds
            val progress = 1f - (timeLeft / ROUND_DURATION_SEC)
            spawnTimer = (0.58f - progress * 0.24f).coerceAtLeast(0.30f)
        }

        val paddleHalfW = 0.125f
        val paddleTopY = 0.86f
        val paddleBotY = 0.94f

        for (i in items.indices) {
            val item = items[i]
            if (!item.alive) continue
            item.yNorm += item.speedY * dt
            item.spin += 140f * dt

            // Collision with catcher paddle
            val hitX = abs(item.xNorm - paddleX) <= (paddleHalfW + item.radiusNorm * 0.65f)
            val hitY = item.yNorm + item.radiusNorm >= paddleTopY && item.yNorm - item.radiusNorm <= paddleBotY
            if (hitX && hitY) {
                item.alive = false
                score = (score + item.kind.points).coerceAtLeast(0)
                val (pColor, label) = when (item.kind) {
                    FallingKind.BLUE_COIN -> MidoCyanGlow to "+1"
                    FallingKind.GOLD_COIN -> MidoGoldLight to "+3"
                    FallingKind.MINE -> MidoErrorRed to "-2"
                }
                spawnBurst(item.xNorm, paddleTopY, pColor)
                popups.add(ScorePopup(item.xNorm, paddleTopY - 0.04f, label, pColor, 0.72f))
                if (item.kind == FallingKind.MINE) {
                    shakeTimer = 0.22f
                    redFlash = 0.55f
                }
                onEvent(item.kind)
            } else if (item.yNorm > 1.12f) {
                item.alive = false
            }
        }
        items.removeAll { !it.alive }

        for (i in particles.indices) {
            val p = particles[i]
            p.xNorm += p.vx * dt
            p.yNorm += p.vy * dt
            p.vy += 0.55f * dt
            p.life -= dt
        }
        particles.removeAll { it.life <= 0f }

        for (i in popups.indices) {
            val pop = popups[i]
            pop.yNorm -= 0.16f * dt
            pop.life -= dt
        }
        popups.removeAll { it.life <= 0f }

        return timeLeft > 0f
    }
}

@Composable
fun MiniGameScreen(
    wallet: Wallet?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onClaimReward: (rewardAmount: Long, score: Int, onClaimed: (Long) -> Unit) -> Unit
) {
    BackHandler { onBack() }

    val today = CardCryptoUtils.currentUtcEpochDay()
    val claimedToday = (wallet?.lastMiniGameEpochDay ?: 0L) >= today

    val engine = remember { CoinCatcherEngine() }
    val frameTick = remember { mutableLongStateOf(0L) }

    var phase by remember { mutableStateOf(GamePhase.READY) }
    var displayScore by remember { mutableIntStateOf(0) }
    var displayTimeLeft by remember { mutableFloatStateOf(ROUND_DURATION_SEC) }
    var finalReward by remember { mutableLongStateOf(1L) }

    val haptic = LocalHapticFeedback.current

    // 60 FPS frame-synchronized game loop
    LaunchedEffect(phase) {
        if (phase != GamePhase.PLAYING) return@LaunchedEffect
        var prevNanos = 0L
        var lastHudMs = 0L
        while (phase == GamePhase.PLAYING) {
            withFrameNanos { nowNanos ->
                if (prevNanos == 0L) {
                    prevNanos = nowNanos
                    return@withFrameNanos
                }
                val dt = (nowNanos - prevNanos) / 1_000_000_000f
                prevNanos = nowNanos

                val stillRunning = engine.step(dt) { kind ->
                    when (kind) {
                        FallingKind.MINE -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        FallingKind.GOLD_COIN -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        FallingKind.BLUE_COIN -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                frameTick.longValue = nowNanos

                val nowMs = nowNanos / 1_000_000L
                if (nowMs - lastHudMs >= 65L || !stillRunning) {
                    lastHudMs = nowMs
                    displayScore = engine.score
                    displayTimeLeft = engine.timeLeft
                }
                if (!stillRunning) {
                    finalReward = scoreToMiniGameReward(engine.score)
                    phase = GamePhase.FINISHED
                }
            }
        }
    }

    val liveReward = scoreToMiniGameReward(displayScore)

    val coinTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val popupPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("minigame_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = "صيد العملات",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (claimedToday) "وضع التدريب الحر • الجائزة اليومية مُستلَمة"
                        else "اربح من 1 إلى 5 MD COIN يومياً",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MidoGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MidoGold.copy(alpha = 0.5f))
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        MidoCoin3D(size = 18.dp, goldVariant = true, animateGleam = false)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "+$liveReward MD",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (liveReward >= 4L) MidoGold else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2. Live Score + Timer Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "النقاط:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "$displayScore",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MidoSkyBlue
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "الوقت",
                            tint = if (displayTimeLeft <= 4f && phase == GamePhase.PLAYING) MidoErrorRed else MidoCyanGlow,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${kotlin.math.ceil(displayTimeLeft).toInt()} ثانية",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (displayTimeLeft <= 4f && phase == GamePhase.PLAYING) MidoErrorRed
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (displayTimeLeft / ROUND_DURATION_SEC).coerceIn(0f, 1f) },
                    color = if (displayTimeLeft <= 4f && phase == GamePhase.PLAYING) MidoErrorRed else MidoCyanGlow,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        // 3. 60 FPS Arcade Game Arena
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF050D22),
                                Color(0xFF0A1F44),
                                Color(0xFF06132B)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        color = MidoSkyLight.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .pointerInput(phase) {
                        if (phase != GamePhase.PLAYING) return@pointerInput
                        detectTapGestures { offset ->
                            engine.paddleX = (offset.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                        }
                    }
                    .pointerInput(phase) {
                        if (phase != GamePhase.PLAYING) return@pointerInput
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            engine.paddleX = (change.position.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                        }
                    }
                    .testTag("minigame_arena")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Read frameTick inside draw phase ONLY for true 60/120 FPS rendering
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick.longValue

                    val w = size.width
                    val h = size.height
                    val shakeX = if (engine.shakeTimer > 0f) {
                        sin(engine.elapsed * 75f) * 9.dp.toPx() * (engine.shakeTimer / 0.22f)
                    } else 0f

                    // Ambient radial glow at bottom rail
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(MidoSkyBlue.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(engine.paddleX * w + shakeX, h * 0.90f),
                            radius = w * 0.42f
                        ),
                        radius = w * 0.42f,
                        center = Offset(engine.paddleX * w + shakeX, h * 0.90f)
                    )

                    // Subtle horizontal lane guide rail
                    val railY = h * 0.90f
                    drawLine(
                        color = Color.White.copy(alpha = 0.12f),
                        start = Offset(16.dp.toPx(), railY),
                        end = Offset(w - 16.dp.toPx(), railY),
                        strokeWidth = 2.dp.toPx()
                    )

                    // Falling coins & hazard mines
                    for (i in engine.items.indices) {
                        val item = engine.items[i]
                        val cx = item.xNorm * w + shakeX
                        val cy = item.yNorm * h
                        val r = item.radiusNorm * w.coerceAtMost(h * 0.72f)

                        when (item.kind) {
                            FallingKind.BLUE_COIN -> {
                                drawCircle(
                                    color = MidoCyanGlow.copy(alpha = 0.26f),
                                    radius = r * 1.38f,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(MidoCyanGlow, MidoSkyBlue, MidoDeepBlue),
                                        center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                                        radius = r * 1.4f
                                    ),
                                    radius = r,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.78f),
                                    radius = r * 0.86f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = (r * 0.12f).coerceAtLeast(1.5f))
                                )
                                coinTextPaint.color = android.graphics.Color.WHITE
                                coinTextPaint.textSize = (r * 0.85f).coerceAtLeast(11f)
                                drawContext.canvas.nativeCanvas.drawText(
                                    "MD",
                                    cx,
                                    cy + r * 0.30f,
                                    coinTextPaint
                                )
                            }

                            FallingKind.GOLD_COIN -> {
                                drawCircle(
                                    color = MidoGoldLight.copy(alpha = 0.34f),
                                    radius = r * 1.55f,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFFFEF9C3), MidoGold, MidoGoldDeep),
                                        center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                                        radius = r * 1.45f
                                    ),
                                    radius = r,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    radius = r * 0.84f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = (r * 0.14f).coerceAtLeast(1.6f))
                                )
                                coinTextPaint.color = android.graphics.Color.rgb(69, 26, 3)
                                coinTextPaint.textSize = (r * 0.90f).coerceAtLeast(11f)
                                drawContext.canvas.nativeCanvas.drawText(
                                    "×3",
                                    cx,
                                    cy + r * 0.32f,
                                    coinTextPaint
                                )
                            }

                            FallingKind.MINE -> {
                                drawCircle(
                                    color = MidoErrorRed.copy(alpha = 0.25f),
                                    radius = r * 1.35f,
                                    center = Offset(cx, cy)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFFFCA5A5), MidoErrorRed, Color(0xFF7F1D1D)),
                                        center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                                        radius = r * 1.35f
                                    ),
                                    radius = r * 0.92f,
                                    center = Offset(cx, cy)
                                )
                                val cross = r * 0.36f
                                drawLine(
                                    color = Color.White,
                                    start = Offset(cx - cross, cy - cross),
                                    end = Offset(cx + cross, cy + cross),
                                    strokeWidth = (r * 0.18f).coerceAtLeast(2f)
                                )
                                drawLine(
                                    color = Color.White,
                                    start = Offset(cx + cross, cy - cross),
                                    end = Offset(cx - cross, cy + cross),
                                    strokeWidth = (r * 0.18f).coerceAtLeast(2f)
                                )
                            }
                        }
                    }

                    // Catcher Paddle (styled as a glowing miniature MIDO Wallet Card)
                    val paddleW = w * 0.25f
                    val paddleH = 22.dp.toPx()
                    val paddleLeft = (engine.paddleX * w - paddleW / 2f + shakeX)
                        .coerceIn(6.dp.toPx(), w - paddleW - 6.dp.toPx())
                    val paddleTop = h * 0.875f

                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(MidoDeepBlue, MidoSkyBlue, MidoCyanGlow)
                        ),
                        topLeft = Offset(paddleLeft, paddleTop),
                        size = Size(paddleW, paddleH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.72f),
                        topLeft = Offset(paddleLeft, paddleTop),
                        size = Size(paddleW, paddleH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    coinTextPaint.color = android.graphics.Color.WHITE
                    coinTextPaint.textSize = 10.sp.toPx()
                    drawContext.canvas.nativeCanvas.drawText(
                        "MIDO",
                        paddleLeft + paddleW / 2f,
                        paddleTop + paddleH * 0.67f,
                        coinTextPaint
                    )

                    // Burst particles
                    for (i in engine.particles.indices) {
                        val p = engine.particles[i]
                        drawCircle(
                            color = p.color.copy(alpha = (p.life / 0.48f).coerceIn(0f, 1f)),
                            radius = (4.5.dp.toPx() * (p.life / 0.48f)).coerceAtLeast(1f),
                            center = Offset(p.xNorm * w + shakeX, p.yNorm * h)
                        )
                    }

                    // Rising score popups
                    for (i in engine.popups.indices) {
                        val pop = engine.popups[i]
                        val alpha = ((pop.life / 0.72f) * 255).toInt().coerceIn(0, 255)
                        popupPaint.color = android.graphics.Color.argb(
                            alpha,
                            (pop.color.red * 255).toInt(),
                            (pop.color.green * 255).toInt(),
                            (pop.color.blue * 255).toInt()
                        )
                        popupPaint.textSize = 17.sp.toPx()
                        drawContext.canvas.nativeCanvas.drawText(
                            pop.label,
                            pop.xNorm * w + shakeX,
                            pop.yNorm * h,
                            popupPaint
                        )
                    }

                    // Hit flash vignette
                    if (engine.redFlash > 0f) {
                        drawRect(color = MidoErrorRed.copy(alpha = engine.redFlash * 0.25f))
                    }
                }

                // Ready Overlay
                this@Column.AnimatedVisibility(
                    visible = phase == GamePhase.READY,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xBB050D22)),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MidoCoin3D(size = 76.dp, goldVariant = true, animateGleam = true)
                                Text(
                                    text = "صيد العملات — 15 ثانية",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 23.sp,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "اسحب بطاقة MIDO يميناً ويساراً لالتقاط العملات الزرقاء (+1) والذهبية (+3) وتجنّب الكرات الحمراء (-2)!",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 14.sp,
                                    color = Color(0xFFCBD5E1),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        engine.reset()
                                        displayScore = 0
                                        displayTimeLeft = ROUND_DURATION_SEC
                                        phase = GamePhase.PLAYING
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = MidoSkyBlue),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .fillMaxWidth(0.75f)
                                        .testTag("minigame_start_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "ابدأ اللعب",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Finished Overlay
                this@Column.AnimatedVisibility(
                    visible = phase == GamePhase.FINISHED,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xCC050D22)),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MidoCoin3D(
                                    size = 76.dp,
                                    goldVariant = finalReward >= 4L,
                                    animateGleam = true
                                )
                                Text(
                                    text = if (finalReward >= 4L) "نتيجة رائعة!" else "انتهى الوقت!",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 25.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "نقاطك: $displayScore • جائزتك: +$finalReward MD COIN",
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (finalReward >= 4L) MidoGoldLight else MidoCyanGlow
                                )
                                Spacer(Modifier.height(6.dp))

                                if (!claimedToday) {
                                    Button(
                                        onClick = {
                                            onClaimReward(finalReward, displayScore) {
                                                onBack()
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = MidoSuccessGreen),
                                        modifier = Modifier
                                            .height(54.dp)
                                            .fillMaxWidth(0.82f)
                                            .testTag("minigame_claim_button")
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "استلام +$finalReward MD COIN",
                                                fontFamily = CairoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = Color.White
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "استلمت مكافأة الميني قايم اليوم بالفعل — عد غداً للمزيد!",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 13.sp,
                                        color = Color(0xFF94A3B8),
                                        textAlign = TextAlign.Center
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        engine.reset()
                                        displayScore = 0
                                        displayTimeLeft = ROUND_DURATION_SEC
                                        phase = GamePhase.PLAYING
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .fillMaxWidth(0.68f)
                                        .testTag("minigame_replay_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Replay,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "العب مجدداً",
                                        fontFamily = CairoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Compact Reward Tiers Strip (1..5 MD COIN)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = MidoSkyBlue,
                    modifier = Modifier.size(18.dp)
                )
                val tiers = listOf(1L to "0+", 2L to "4+", 3L to "9+", 4L to "15+", 5L to "22+")
                tiers.forEach { (coins, req) ->
                    val unlocked = liveReward >= coins
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (unlocked) {
                            if (coins >= 4L) MidoGold.copy(alpha = 0.22f) else MidoSkyBlue.copy(alpha = 0.18f)
                        } else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 5.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "$coins MD",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (unlocked) {
                                        if (coins >= 4L) MidoGoldDeep else MidoSkyBlue
                                    } else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = req,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
