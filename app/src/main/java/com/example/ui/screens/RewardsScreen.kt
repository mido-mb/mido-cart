package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RewardsConfig
import com.example.data.model.Wallet
import com.example.data.util.CardCryptoUtils
import com.example.ui.components.MidoCoin3D
import com.example.ui.components.StampedBadge
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoGold
import com.example.ui.theme.MidoGoldDeep
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.MidoSuccessGreen
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun RewardsScreen(
    wallet: Wallet?,
    config: RewardsConfig,
    isBusy: Boolean,
    onClaimDailyReward: () -> Unit,
    onClaimSpinReward: (Long) -> Unit,
    onOpenMiniGame: () -> Unit,
    onRedeemGiftCode: (String, onSuccess: () -> Unit) -> Unit
) {
    val today = CardCryptoUtils.currentUtcEpochDay()
    val dailyClaimedToday = (wallet?.lastDailyClaimEpochDay ?: 0L) >= today
    val spinDoneToday = (wallet?.lastSpinEpochDay ?: 0L) >= today
    val miniGameClaimedToday = (wallet?.lastMiniGameEpochDay ?: 0L) >= today

    // Hard-to-earn weighted wheel slices clamped safely to developer's maxSpinReward
    val maxSpin = config.maxSpinReward.coerceIn(1L, 50L)
    val wheelSegments = remember(maxSpin) {
        listOf(
            0L,
            1L.coerceAtMost(maxSpin),
            2L.coerceAtMost(maxSpin),
            0L,
            1L.coerceAtMost(maxSpin),
            maxSpin,
            1L.coerceAtMost(maxSpin),
            3L.coerceAtMost(maxSpin)
        )
    }

    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastSpinResult by remember { mutableStateOf<Long?>(null) }
    var giftCodeInput by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "مركز المكافآت",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "كسب عملات MD COIN نادر وثمين — استفد من فرصتك اليومية.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 1. Daily Reward Card with Stamped Badge (inspired by video 00:13–00:15!)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MidoSkyBlue.copy(alpha = 0.14f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "المكافأة اليومية",
                                    tint = MidoSkyBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "المكافأة اليومية",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "هدية صغيرة مرة كل 24 ساعة: +${config.dailyRewardAmount} MD COIN",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = onClaimDailyReward,
                        enabled = !dailyClaimedToday && !isBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("claim_daily_reward_button")
                    ) {
                        MidoCoin3D(size = 22.dp, animateGleam = false)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (dailyClaimedToday) "تم الاستلام اليوم — عد غداً"
                            else "استلام +${config.dailyRewardAmount} MD COIN",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (dailyClaimedToday) {
                    StampedBadge(
                        label = "مُستلَم ✓",
                        color = MidoSuccessGreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                    )
                }
            }
        }

        // 1.5. Mini-Game Card (Coin Catcher: 1 to 5 MD COIN daily!)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MidoSkyBlue.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = "ميني قايم صيد العملات",
                                    tint = MidoSkyBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ميني قايم: صيد العملات",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (miniGameClaimedToday) {
                                    "استلمت مكافأة اليوم • متاح للتدريب الحر"
                                } else {
                                    "العب 15 ثانية واربح من 1 إلى 5 MD COIN!"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Button(
                        onClick = onOpenMiniGame,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (miniGameClaimedToday) MidoDeepBlue.copy(alpha = 0.78f) else MidoSkyBlue
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_minigame_button")
                    ) {
                        MidoCoin3D(size = 22.dp, goldVariant = !miniGameClaimedToday, animateGleam = false)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (miniGameClaimedToday) "إلعب للتدريب الحر"
                            else "ابدأ اللعبة (1 إلى 5 MD COIN)",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (miniGameClaimedToday) {
                    StampedBadge(
                        label = "مُستلَم ✓",
                        color = MidoSuccessGreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                    )
                }
            }
        }

        // 2. Lucky Spin Wheel Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MidoGoldDeep.copy(alpha = 0.14f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = "عجلة الحظ",
                                    tint = MidoGoldDeep,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "عجلة الحظ اليومية",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "أعلى جائزة ممكنة: $maxSpin MD COIN (فرصة واحدة يومياً)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Wheel + Metallic Rim + Top Pointer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(maxWidth = 280.dp, maxHeight = 280.dp)
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val count = wheelSegments.size
                            val sweep = 360f / count
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val center = Offset(cx, cy)
                            val outerRadius = size.minDimension / 2f - 10.dp.toPx()
                            val wheelRadius = outerRadius - 8.dp.toPx()
                            val topLeft = Offset(cx - wheelRadius, cy - wheelRadius)
                            val arcSize = Size(wheelRadius * 2f, wheelRadius * 2f)

                            // Soft outer shadow ring
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.28f),
                                radius = outerRadius + 3.dp.toPx(),
                                center = Offset(cx, cy + 4.dp.toPx())
                            )

                            // Outer metallic bezel
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF38BDF8), Color(0xFF0C3D75), Color(0xFF1E3A8A))
                                ),
                                radius = outerRadius,
                                center = center
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = outerRadius,
                                center = center,
                                style = Stroke(width = 1.8.dp.toPx())
                            )

                            val valuePaint = android.graphics.Paint().apply {
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                                isAntiAlias = true
                                textSize = 18.sp.toPx()
                            }
                            val unitPaint = android.graphics.Paint().apply {
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                                isAntiAlias = true
                                textSize = 10.sp.toPx()
                                letterSpacing = 0.06f
                            }

                            rotate(degrees = wheelRotation.value, pivot = center) {
                                // Colored segments
                                for (i in 0 until count) {
                                    val start = i * sweep - 90f
                                    val prize = wheelSegments[i]
                                    val isJackpot = prize == maxSpin
                                    val sliceColor = when {
                                        isJackpot -> MidoGold
                                        prize == 0L -> Color(0xFF0F294A)
                                        i % 2 == 0 -> MidoDeepBlue
                                        else -> MidoSkyBlue
                                    }
                                    drawArc(
                                        color = sliceColor,
                                        startAngle = start,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = topLeft,
                                        size = arcSize
                                    )
                                }

                                // Crisp slice divider lines
                                for (i in 0 until count) {
                                    val rad = (i * sweep - 90f) * (PI / 180.0)
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.85f),
                                        start = center,
                                        end = Offset(
                                            cx + (wheelRadius * cos(rad)).toFloat(),
                                            cy + (wheelRadius * sin(rad)).toFloat()
                                        ),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                }

                                // Inner border ring around wheel face
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.92f),
                                    radius = wheelRadius,
                                    center = center,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )

                                // Radial rotated labels — guaranteed zero overlap across slices or hub
                                for (i in 0 until count) {
                                    val prize = wheelSegments[i]
                                    val isJackpot = prize == maxSpin
                                    val midDeg = i * sweep - 90f + sweep / 2f
                                    val labelColor = if (isJackpot) {
                                        android.graphics.Color.rgb(66, 36, 4)
                                    } else if (prize == 0L) {
                                        android.graphics.Color.rgb(203, 213, 225)
                                    } else {
                                        android.graphics.Color.WHITE
                                    }
                                    valuePaint.color = labelColor
                                    unitPaint.color = labelColor

                                    val canvas = drawContext.canvas.nativeCanvas
                                    canvas.save()
                                    // Rotate so slice midpoint points along +Y/-Y cleanly toward rim
                                    canvas.rotate(midDeg + 90f, cx, cy)
                                    val radialY = cy - wheelRadius * 0.65f
                                    canvas.drawText(
                                        "$prize",
                                        cx,
                                        radialY + 2.dp.toPx(),
                                        valuePaint
                                    )
                                    canvas.drawText(
                                        "MD",
                                        cx,
                                        radialY + 14.dp.toPx(),
                                        unitPaint
                                    )
                                    canvas.restore()
                                }

                                // Center halo separating hub from slice dividers
                                drawCircle(
                                    color = Color.White,
                                    radius = 30.dp.toPx(),
                                    center = center
                                )
                            }

                            // Rim pegs around the metallic bezel (fixed to bezel for crisp look)
                            val pegRadius = outerRadius - 4.dp.toPx()
                            for (i in 0 until count) {
                                val rad = (i * sweep - 90f + wheelRotation.value) * (PI / 180.0)
                                val px = cx + (pegRadius * cos(rad)).toFloat()
                                val py = cy + (pegRadius * sin(rad)).toFloat()
                                drawCircle(
                                    color = if (i % 2 == 0) MidoGold else Color.White,
                                    radius = 3.2.dp.toPx(),
                                    center = Offset(px, py)
                                )
                            }

                            // Sleek top pointer pin with white border & gold rivet
                            val ptr = Path().apply {
                                moveTo(cx, 29.dp.toPx())
                                lineTo(cx - 12.dp.toPx(), 4.dp.toPx())
                                lineTo(cx + 12.dp.toPx(), 4.dp.toPx())
                                close()
                            }
                            drawPath(ptr, color = Color.White, style = Stroke(width = 4.dp.toPx()))
                            drawPath(ptr, color = Color(0xFFEF4444))
                            drawCircle(
                                color = MidoGold,
                                radius = 3.5.dp.toPx(),
                                center = Offset(cx, 10.dp.toPx())
                            )
                        }

                        // Center hub coin cleanly nested inside the white halo
                        MidoCoin3D(size = 54.dp, goldVariant = true)
                    }

                    if (lastSpinResult != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (lastSpinResult!! > 0L)
                                "مبروك! حصلت على +${lastSpinResult} MD COIN"
                            else "حظ أوفر في المحاولة القادمة!",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (lastSpinResult!! > 0L) MidoSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (isSpinning || spinDoneToday) return@Button
                            isSpinning = true
                            lastSpinResult = null
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            // Weighted toward small rewards (hard to earn!)
                            val roll = Random.nextInt(100)
                            val targetIndex = when {
                                roll < 30 -> 0 // 0 MD COIN
                                roll < 52 -> 1 // 1 MD COIN
                                roll < 68 -> 3 // 0 MD COIN
                                roll < 82 -> 4 // 1 MD COIN
                                roll < 91 -> 2 // 2 MD COIN
                                roll < 97 -> 7 // 3 MD COIN
                                else -> 5      // Jackpot (maxSpin MD COIN)
                            }
                            val prize = wheelSegments[targetIndex]
                            val sweep = 360f / wheelSegments.size
                            val sliceCenterAngle = targetIndex * sweep + sweep / 2f
                            val desiredFinalMod = (360f - sliceCenterAngle) % 360f
                            val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
                            val extra = (desiredFinalMod - currentMod + 360f) % 360f
                            val targetAngle = wheelRotation.value + 360f * 5f + extra

                            scope.launch {
                                wheelRotation.animateTo(
                                    targetValue = targetAngle,
                                    animationSpec = tween(
                                        durationMillis = 3600,
                                        easing = CubicBezierEasing(0.12f, 0.8f, 0.2f, 1f)
                                    )
                                )
                                isSpinning = false
                                lastSpinResult = prize
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClaimSpinReward(prize)
                            }
                        },
                        enabled = !spinDoneToday && !isSpinning && !isBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidoSkyBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("spin_wheel_button")
                    ) {
                        Text(
                            text = when {
                                isSpinning -> "جارٍ التدوير..."
                                spinDoneToday -> "تم التدوير اليوم — عد غداً"
                                else -> "أدِر العجلة الآن"
                            },
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (spinDoneToday && !isSpinning) {
                    StampedBadge(
                        label = "مُستخدَمة ✓",
                        color = MidoSkyLight,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                    )
                }
            }
        }

        // 3. Gift Code Redemption Card (once per account)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Redeem,
                                contentDescription = "كود هدية",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "تفعيل كود هدية",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الأكواد يصنعها المطور • كل حساب يستعمل الكود مرة واحدة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = giftCodeInput,
                    onValueChange = { giftCodeInput = it.uppercase().take(32) },
                    label = { Text("أدخل كود الهدية (مثال: MIDO2026)") },
                    leadingIcon = {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gift_code_input")
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        onRedeemGiftCode(giftCodeInput) {
                            giftCodeInput = ""
                        }
                    },
                    enabled = giftCodeInput.trim().length >= 4 && !isBusy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("redeem_gift_code_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "تفعيل الكود",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}
