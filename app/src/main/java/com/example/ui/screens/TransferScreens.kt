package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QrPayPayload
import com.example.data.model.Wallet
import com.example.data.util.CardCryptoUtils
import com.example.ui.components.LiveQrScannerView
import com.example.ui.components.MidoCoin3D
import com.example.ui.components.MidoQrCodeCanvas
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoGold
import com.example.ui.theme.MidoGoldDeep
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Receive QR Screen modeled directly after the attached video (00:07–00:11).
 * NEVER embeds the secret card number inside the QR code — only public wallet UID metadata.
 */
@Composable
fun ReceiveQrScreen(
    wallet: Wallet?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = remember(wallet?.userId, wallet?.displayName, wallet?.cardLast4) {
        if (wallet == null) ""
        else CardCryptoUtils.encodePayQr(wallet.userId, wallet.displayName, wallet.cardLast4)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("receive_qr_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع"
                )
            }
            Text(
                text = "استلام عبر QR",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (qrPayload.isNotBlank()) {
                    MidoQrCodeCanvas(
                        content = qrPayload,
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .testTag("my_receive_qr_code"),
                        goldEmblem = wallet?.activeTheme == "mido_gold"
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = wallet?.displayName ?: "محفظة ميدو",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "•••• ${wallet?.cardLast4 ?: "0000"}",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MidoSkyBlue
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "امسح الرمز لإرسال عملات MD COIN مباشرة",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "خصوصية",
                        tint = MidoSkyBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "رقم بطاقتك السري لا يظهر داخل رمز QR أبداً",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                if (qrPayload.isNotBlank()) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "استلم عملات MD COIN على محفظة ميدو:\n$qrPayload"
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة رمز الدفع"))
                }
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("share_qr_button")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = "مشاركة", modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("مشاركة بيانات الاستلام", fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * QR-Only Send Flow:
 * Step 1: Live CameraX + ML Kit QR Scanner (or Photo Picker) — NO manual card number entry!
 * Step 2: Video's signature Rotary MD COIN Coin Dial (00:03–00:06) with fling-up launch gesture!
 */
@Composable
fun QrSendFlowScreen(
    myBalance: Long,
    scannedRecipient: QrPayPayload?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onQrDecoded: (QrPayPayload) -> Unit,
    onInvalidQr: () -> Unit,
    onClearRecipient: () -> Unit,
    onConfirmTransfer: (amount: Long, note: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (scannedRecipient != null) onClearRecipient() else onBack()
                },
                modifier = Modifier.testTag("send_qr_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع"
                )
            }
            Text(
                text = if (scannedRecipient == null) "مسح كرت QR" else "إرسال عملات MD COIN",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        if (scannedRecipient == null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "أمان",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "التحويل من كرت لكرت يتم عبر QR فقط للحفاظ على سرية الأرقام.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            LiveQrScannerView(
                onQrDecoded = { raw ->
                    val parsed = CardCryptoUtils.decodePayQr(raw)
                    if (parsed != null) onQrDecoded(parsed) else onInvalidQr()
                },
                onInvalidQr = onInvalidQr
            )
        } else {
            RotaryCoinTransferDial(
                recipient = scannedRecipient,
                myBalance = myBalance,
                isBusy = isBusy,
                onCancelRecipient = onClearRecipient,
                onConfirmTransfer = onConfirmTransfer
            )
        }
    }
}

/**
 * Directly inspired by the attached video (00:03–00:06):
 * Turn the circular coin ring to dial the MD COIN amount, then launch upward or tap Send!
 */
@Composable
private fun RotaryCoinTransferDial(
    recipient: QrPayPayload,
    myBalance: Long,
    isBusy: Boolean,
    onCancelRecipient: () -> Unit,
    onConfirmTransfer: (amount: Long, note: String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxAmount = myBalance.coerceAtLeast(0L)

    var selectedAmount by remember(maxAmount) {
        mutableLongStateOf(if (maxAmount >= 1L) 1L else 0L)
    }
    var dialAngle by remember { mutableFloatStateOf(0f) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var accumulatedAngle by remember { mutableFloatStateOf(0f) }
    var note by remember { mutableStateOf("") }
    val launchOffsetY = remember { Animatable(0f) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Recipient Avatar Chip (like video 00:03 top avatars)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MidoSkyBlue,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = recipient.displayName.firstOrNull()?.toString() ?: "م",
                                color = Color.White,
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = recipient.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "•••• ${recipient.cardLast4}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = "تغيير",
                    style = MaterialTheme.typography.labelLarge,
                    color = MidoSkyBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCancelRecipient)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "رصيدك المتاح: ${CardCryptoUtils.formatMc(myBalance)} MD COIN",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        // Giant Interactive Rotary Metallic Coin Dial
        Box(
            modifier = Modifier
                .size(250.dp)
                .pointerInput(maxAmount) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            lastAngle = (atan2(start.y - cy, start.x - cx) * 180f / PI).toFloat()
                        },
                        onDragEnd = {
                            if (launchOffsetY.value < -90f && selectedAmount in 1L..maxAmount && !isBusy) {
                                scope.launch {
                                    launchOffsetY.animateTo(-280f, spring(stiffness = Spring.StiffnessLow))
                                    onConfirmTransfer(selectedAmount, note.ifBlank { "تحويل عبر QR" })
                                    launchOffsetY.snapTo(0f)
                                }
                            } else {
                                scope.launch { launchOffsetY.animateTo(0f, spring()) }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val pos = change.position
                            val dist = kotlin.math.sqrt(
                                (pos.x - cx) * (pos.x - cx) + (pos.y - cy) * (pos.y - cy)
                            )
                            if (dist < size.width * 0.25f) {
                                // Center drag upward launches the coin!
                                scope.launch {
                                    launchOffsetY.snapTo(
                                        (launchOffsetY.value + dragAmount.y).coerceIn(-180f, 30f)
                                    )
                                }
                            } else {
                                // Outer ring drag dials the MD COIN amount!
                                val currentAngle =
                                    (atan2(pos.y - cy, pos.x - cx) * 180f / PI).toFloat()
                                var delta = currentAngle - lastAngle
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                lastAngle = currentAngle
                                dialAngle += delta
                                accumulatedAngle += delta

                                val stepDegrees = 22f
                                if (accumulatedAngle >= stepDegrees) {
                                    accumulatedAngle -= stepDegrees
                                    if (selectedAmount < maxAmount) {
                                        selectedAmount += 1L
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                } else if (accumulatedAngle <= -stepDegrees) {
                                    accumulatedAngle += stepDegrees
                                    if (selectedAmount > 1L) {
                                        selectedAmount -= 1L
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Outer progress ring track
            val sweep = if (maxAmount > 0L) {
                (selectedAmount.toFloat() / maxAmount.toFloat()).coerceIn(0.03f, 1f) * 360f
            } else 0f

            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                drawCircle(
                    color = MidoSkyLight.copy(alpha = 0.22f),
                    style = Stroke(width = stroke)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(MidoSkyLight, MidoSkyBlue, MidoGold, MidoSkyLight)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            // Center floating MD COIN coin displaying dialed amount
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, launchOffsetY.value.roundToInt()) }
                    .size(188.dp)
                    .shadow(16.dp, CircleShape, spotColor = MidoSkyBlue.copy(alpha = 0.5f))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFEF08A), MidoGold, MidoGoldDeep),
                            center = Offset(70f, 60f)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = CardCryptoUtils.formatMc(selectedAmount),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            color = Color(0xFF271702)
                        )
                        Text(
                            text = "MD COIN",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF78350F)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "اسحب للأعلى للإرسال",
                        tint = Color(0xFF78350F).copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "أدِر الحلقة لاختيار المبلغ أو اسحب العملة للأعلى للإرسال",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(14.dp))

        // Accessible Stepper + Quick Chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = selectedAmount > 1L) {
                        selectedAmount = (selectedAmount - 1L).coerceAtLeast(1L)
                    }
                    .testTag("dial_minus_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "إنقاص 1 MD COIN")
                }
            }

            listOf(1L, 5L, 10L, 25L).forEach { preset ->
                val enabled = maxAmount >= preset
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selectedAmount == preset) MidoDeepBlue
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = enabled) {
                            selectedAmount = preset
                        }
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "$preset",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (selectedAmount == preset) Color.White
                            else if (enabled) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = selectedAmount < maxAmount) {
                        selectedAmount = (selectedAmount + 1L).coerceAtMost(maxAmount)
                    }
                    .testTag("dial_plus_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "زيادة 1 MD COIN")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(60) },
            label = { Text("ملاحظة اختيارية") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transfer_note_input")
        )

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = {
                onConfirmTransfer(selectedAmount, note.ifBlank { "تحويل عبر QR" })
            },
            enabled = !isBusy && selectedAmount in 1L..maxAmount,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("confirm_qr_transfer_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                MidoCoin3D(size = 24.dp, goldVariant = true, animateGleam = false)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (maxAmount < 1L) "رصيدك غير كافٍ"
                    else "إرسال ${CardCryptoUtils.formatMc(selectedAmount)} MD COIN الآن",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}
