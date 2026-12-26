package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardThemeCatalog
import com.example.data.model.CelebrationEvent
import com.example.data.model.PrivateCard
import com.example.data.util.CardCryptoUtils
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.CardPaletteLibrary
import com.example.ui.theme.MidoCyanGlow
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoGold
import com.example.ui.theme.MidoGoldDeep
import com.example.ui.theme.MidoGoldLight
import com.example.ui.theme.MidoMidnight
import com.example.ui.theme.MidoRoyalNavy
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.MidoStampRed
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.cardVisualsForTheme
import com.example.ui.theme.drawCardPatternOverlay
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Self-designed metallic MD COIN coin with gleaming bevel, engraved rim notches, and bold MD COIN monogram.
 */
@Composable
fun MidoCoin3D(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    goldVariant: Boolean = false,
    animateGleam: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "coin_gleam")
    val gleamShift by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gleam"
    )

    val outerLight = if (goldVariant) MidoGoldLight else MidoCyanGlow
    val outerMid = if (goldVariant) MidoGold else MidoSkyBlue
    val outerDark = if (goldVariant) MidoGoldDeep else MidoDeepBlue
    val innerText = if (goldVariant) Color(0xFF451A03) else Color.White

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "عملة MD COIN" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer rim bevel
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(outerLight, outerMid, outerDark),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = radius,
                center = center
            )

            // Engraved coin edge notches
            val notchCount = 24
            for (i in 0 until notchCount) {
                val angle = (i * 360f / notchCount) * (PI / 180f)
                val r1 = radius * 0.87f
                val r2 = radius * 0.94f
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(
                        center.x + (r1 * cos(angle)).toFloat(),
                        center.y + (r1 * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (r2 * cos(angle)).toFloat(),
                        center.y + (r2 * sin(angle)).toFloat()
                    ),
                    strokeWidth = (radius * 0.04f).coerceAtLeast(1f),
                    cap = StrokeCap.Round
                )
            }

            // Inner metallic face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(outerLight.copy(alpha = 0.9f), outerMid, outerDark),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.2f
                ),
                radius = radius * 0.80f,
                center = center
            )

            // Specular inner ring
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = radius * 0.72f,
                center = center,
                style = Stroke(width = (radius * 0.045f).coerceAtLeast(1f))
            )

            // Diagonal moving gleam highlight
            if (animateGleam) {
                val x = this.size.width * gleamShift
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        start = Offset(x - radius * 0.5f, 0f),
                        end = Offset(x + radius * 0.5f, this.size.height)
                    ),
                    start = Offset(x - radius * 0.35f, 0f),
                    end = Offset(x + radius * 0.35f, this.size.height),
                    strokeWidth = radius * 0.32f
                )
            }
        }

        // Crisp monogram stays LTR and razor sharp inside the inner ring
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            if (size <= 32.dp) {
                Text(
                    text = "MD",
                    color = innerText,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp,
                    lineHeight = (size.value * 0.36f).sp,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    softWrap = false
                )
            } else {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) {
                    Text(
                        text = "MD",
                        color = innerText,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.25f).sp,
                        lineHeight = (size.value * 0.25f).sp,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "COIN",
                        color = innerText.copy(alpha = 0.88f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.125f).sp,
                        lineHeight = (size.value * 0.135f).sp,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Custom geometric MIDO emblem used on splash screen and auth hero.
 */
@Composable
fun MidoLogoMark(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    accent: Color = MidoSkyLight
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left vertical pillar
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.10f, h * 0.14f),
            size = Size(w * 0.18f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        // Right vertical pillar
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.72f, h * 0.14f),
            size = Size(w * 0.18f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
        )
        // Central geometric V chevron
        val vPath = Path().apply {
            moveTo(w * 0.19f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.58f)
            lineTo(w * 0.81f, h * 0.22f)
        }
        drawPath(
            path = vPath,
            color = color,
            style = Stroke(width = w * 0.15f, cap = StrokeCap.Round)
        )
        // Coin dot nested in chevron crown
        drawCircle(
            color = accent,
            radius = w * 0.10f,
            center = Offset(w * 0.50f, h * 0.30f)
        )
    }
}

/**
 * 2-second MIDO splash screen matching the clean blue brand reveal in the video.
 * Dismisses immediately on tap!
 */
@Composable
fun MidoSplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    LaunchedEffect(visible) {
        if (visible) {
            delay(2000L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(420))
    ) {
        val scale = remember { Animatable(0.75f) }
        LaunchedEffect(Unit) {
            scale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MidoSkyBlue, MidoDeepBlue, MidoRoyalNavy)
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("mido_splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.scale(scale.value)
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(128.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(22.dp)) {
                        MidoLogoMark(modifier = Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.height(22.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "MIDO",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 46.sp,
                        letterSpacing = 8.sp,
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "محفظة ميدو الرقمية",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(48.dp))
                Text(
                    text = "المس في أي مكان للمتابعة",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/**
 * Animated tabular MD COIN balance counter with smooth spring ticker.
 */
@Composable
fun AnimatedBalanceText(
    balance: Long,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    fontSizeSp: Float = 42f
) {
    val animatedInt by animateIntAsState(
        targetValue = balance.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "balance_counter"
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = CardCryptoUtils.formatMc(animatedInt.toLong()),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp.sp,
                color = color,
                letterSpacing = (-1).sp
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "MD COIN",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (fontSizeSp * 0.44f).sp,
                color = MidoSkyBlue
            )
        }
    }
}

/**
 * Interactive shimmering wallet card modeled closely after the attached video (00:00).
 * Secret card number, CVV, and expiry stay masked until owner taps «إظهار».
 */
@Composable
fun MidoWalletCard(
    holderName: String,
    cardLast4: String,
    themeId: String,
    revealed: Boolean,
    privateCard: PrivateCard?,
    showRevealButton: Boolean = true,
    isStorePreview: Boolean = false,
    onToggleReveal: (() -> Unit)? = null,
    onCopied: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visuals = cardVisualsForTheme(themeId)
    val pattern = remember(themeId) { CardPaletteLibrary.patternForThemeId(themeId) }
    val themeInfo = CardThemeCatalog.byId(themeId)
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val shimmerProgress = if (!isStorePreview) {
        val infiniteTransition = rememberInfiniteTransition(label = "card_shimmer")
        val value by infiniteTransition.animateFloat(
            initialValue = -0.7f,
            targetValue = 1.7f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        )
        value
    } else {
        0.35f
    }

    val formattedNumber = if (revealed && privateCard != null) {
        CardCryptoUtils.formatCardNumber(privateCard.secretCardNumber, true)
    } else {
        CardCryptoUtils.formatCardNumber(cardLast4, false)
    }
    val cvvText = if (revealed && privateCard != null) privateCard.cvv else "•••"
    val expiryText = if (revealed && privateCard != null) privateCard.expiry else "••/••"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .then(
                if (!isStorePreview) {
                    Modifier
                        .graphicsLayer {
                            rotationX = tiltX
                            rotationY = tiltY
                            cameraDistance = 14f * density
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = { tiltX = 0f; tiltY = 0f },
                                onDragCancel = { tiltX = 0f; tiltY = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    tiltY = (tiltY + dragAmount.x * 0.06f).coerceIn(-10f, 10f)
                                    tiltX = (tiltX - dragAmount.y * 0.06f).coerceIn(-10f, 10f)
                                }
                            )
                        }
                } else Modifier
            )
            .shadow(
                elevation = if (isStorePreview) 8.dp else 18.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = visuals.gradientMiddle.copy(alpha = 0.45f),
                spotColor = visuals.gradientStart.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        visuals.gradientStart,
                        visuals.gradientMiddle,
                        visuals.gradientEnd
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 700f)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.08f),
                        visuals.accent.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        // Distinct theme artwork pattern + moving shimmer streak
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCardPatternOverlay(
                pattern = pattern,
                accent = visuals.accent,
                contentColor = visuals.contentColor
            )

            // Diagonal moving sheen
            val streakX = size.width * shimmerProgress
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        visuals.shimmerColor.copy(alpha = if (isStorePreview) 0.14f else 0.24f),
                        Color.Transparent
                    ),
                    start = Offset(streakX - 90f, 0f),
                    end = Offset(streakX + 90f, size.height)
                ),
                start = Offset(streakX - 110f, -40f),
                end = Offset(streakX + 110f, size.height + 40f),
                strokeWidth = 140f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Brand & Coin Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MidoCoin3D(
                        size = 34.dp,
                        goldVariant = themeId == "mido_gold",
                        animateGleam = false
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "كرت ميدو",
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = visuals.contentColor
                        )
                        Text(
                            text = themeInfo.titleAr,
                            fontSize = 11.sp,
                            color = visuals.contentColor.copy(alpha = 0.78f)
                        )
                    }
                }

                // Metallic chip graphic + contactless indicator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "رقم سري محمي",
                        tint = visuals.contentColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = visuals.contentColor.copy(alpha = 0.16f)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "MIDO MD COIN",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = visuals.contentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Middle Row: EMV-style chip + Card Number (forced LTR so digits keep proper order)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Stylized metallic EMV chip
                Canvas(modifier = Modifier.size(width = 40.dp, height = 29.dp)) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFFDE68A), Color(0xFFD4AF37), Color(0xFF92400E))
                        ),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawLine(
                        color = Color(0xFF78350F).copy(alpha = 0.55f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFF78350F).copy(alpha = 0.55f),
                        start = Offset(size.width * 0.35f, 0f),
                        end = Offset(size.width * 0.35f, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFF78350F).copy(alpha = 0.55f),
                        start = Offset(size.width * 0.65f, 0f),
                        end = Offset(size.width * 0.65f, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formattedNumber,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 1.5.sp,
                            color = visuals.contentColor
                        )
                        if (revealed && privateCard != null) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(visuals.contentColor.copy(alpha = 0.16f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        clipboardManager.setText(
                                            AnnotatedString(privateCard.secretCardNumber)
                                        )
                                        onCopied?.invoke()
                                    }
                                    .testTag("copy_card_number_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "نسخ رقم الكرت",
                                    tint = visuals.contentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Row: Holder, Expiry, CVV, and Reveal/Hide pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column {
                        Text(
                            text = "الصاحب",
                            fontSize = 10.sp,
                            color = visuals.contentColor.copy(alpha = 0.7f)
                        )
                        Text(
                            text = holderName.take(18),
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = visuals.contentColor
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column {
                                Text(
                                    text = "EXP",
                                    fontSize = 9.sp,
                                    color = visuals.contentColor.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = expiryText,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = visuals.contentColor
                                )
                            }
                            Column {
                                Text(
                                    text = "CVV",
                                    fontSize = 9.sp,
                                    color = visuals.contentColor.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = cvvText,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = visuals.contentColor
                                )
                            }
                        }
                    }
                }

                if (showRevealButton && onToggleReveal != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = visuals.contentColor.copy(alpha = 0.22f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleReveal()
                            }
                            .testTag("toggle_reveal_card_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (revealed) Icons.Rounded.VisibilityOff
                                else Icons.Rounded.Visibility,
                                contentDescription = if (revealed) "إخفاء" else "إظهار",
                                tint = visuals.contentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (revealed) "إخفاء" else "إظهار",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = visuals.contentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rotating 10-point geometric star badge from the attached video (00:05, 00:16, 00:43).
 */
@Composable
fun AnimatedStarBurst(
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    badgeColor: Color = Color.White,
    iconTint: Color = MidoDeepBlue
) {
    val infiniteTransition = rememberInfiniteTransition(label = "star_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension / 2f
            val innerR = outerR * 0.80f
            val points = 10
            val path = Path()
            for (i in 0 until points * 2) {
                val r = if (i % 2 == 0) outerR else innerR
                val theta = (i * PI / points) - PI / 2.0
                val x = cx + (r * cos(theta)).toFloat()
                val y = cy + (r * sin(theta)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                drawPath(path = path, color = badgeColor)
            }
        }
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "نجاح",
            tint = iconTint,
            modifier = Modifier.size(size * 0.44f)
        )
    }
}

/**
 * Full-screen celebratory «صحّا!» overlay directly modeled after the attached video (00:16–00:18).
 */
@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.72f)),
        exit = fadeOut(tween(240))
    ) {
        val current = event ?: return@AnimatedVisibility
        val bgColors = if (current.isGold) {
            listOf(Color(0xFFFDE047), Color(0xFFEAB308), Color(0xFFB45309))
        } else {
            listOf(MidoSkyLight, MidoSkyBlue, MidoDeepBlue)
        }
        val textColor = if (current.isGold) Color(0xFF271702) else Color.White
        val checkTint = if (current.isGold) Color(0xFFB45309) else MidoDeepBlue

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(bgColors))
                .testTag("celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                AnimatedStarBurst(
                    size = 128.dp,
                    badgeColor = Color.White,
                    iconTint = checkTint
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = current.titleAr,
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 48.sp,
                    color = textColor
                )
                Spacer(Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = current.amountText,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = textColor
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = current.subtitleAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(44.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (current.isGold) MidoMidnight else Color.White,
                        contentColor = if (current.isGold) Color.White else MidoDeepBlue
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .fillMaxWidth(0.7f)
                        .testTag("celebration_done_button")
                ) {
                    Text(
                        text = "تم",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            }
        }
    }
}

/**
 * Angled ink stamp badge inspired by the attached video's "PAYÉ" stamp animation (00:13–00:15).
 */
@Composable
fun StampedBadge(
    label: String,
    color: Color = MidoStampRed,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(2.0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(label) {
        alpha.animateTo(1f, tween(140))
        scale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        )
    }

    Box(
        modifier = modifier
            .rotate(-14f)
            .scale(scale.value)
            .alpha(alpha.value)
            .border(2.2.dp, color, RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontFamily = CairoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = color
        )
    }
}
