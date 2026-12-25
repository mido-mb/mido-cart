package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoMidnight
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Generates a real scannable QR code matrix with high error correction (H) so the central
 * MD COIN coin emblem looks like the attached video (00:07–00:11) while staying 100% scannable!
 */
@Composable
fun MidoQrCodeCanvas(
    content: String,
    modifier: Modifier = Modifier,
    moduleColor: Color = MidoMidnight,
    backgroundColor: Color = Color.White,
    goldEmblem: Boolean = false
) {
    val matrix = remember(content) {
        try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 1
            )
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            Array(height) { y -> BooleanArray(width) { x -> bitMatrix.get(x, y) } }
        } catch (_: Exception) {
            Array(25) { BooleanArray(25) { false } }
        }
    }

    // Assembling shutter reveal animation inspired by the attached video!
    val assembleProgress = remember(content) { Animatable(0f) }
    LaunchedEffect(content) {
        assembleProgress.snapTo(0f)
        assembleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(26.dp))
            .background(backgroundColor)
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rows = matrix.size
            val cols = if (rows > 0) matrix[0].size else 0
            if (rows == 0 || cols == 0) return@Canvas

            val cellW = size.width / cols
            val cellH = size.height / rows
            val centerR = rows / 2f
            val centerC = cols / 2f
            val maxDist = (centerR + centerC).coerceAtLeast(1f)
            val clearRadius = rows * 0.145f
            val p = assembleProgress.value

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (!matrix[r][c]) continue
                    val distFromCenter = abs(r - centerR) + abs(c - centerC)
                    // Reserve crisp circular center slot for the MD COIN coin emblem
                    val euclidean = kotlin.math.sqrt(
                        (r - centerR) * (r - centerR) + (c - centerC) * (c - centerC)
                    )
                    if (euclidean < clearRadius) continue

                    val threshold = (distFromCenter / maxDist) * 0.65f
                    val tileProgress = ((p - threshold) / 0.35f).coerceIn(0f, 1f)
                    if (tileProgress <= 0f) continue

                    val drawSizeW = cellW * 0.92f * tileProgress
                    val drawSizeH = cellH * 0.92f * tileProgress
                    val left = c * cellW + (cellW - drawSizeW) / 2f
                    val top = r * cellH + (cellH - drawSizeH) / 2f

                    // Accentuate finder patterns with deep royal blue
                    val isFinder = (r < 8 && c < 8) || (r < 8 && c >= cols - 8) || (r >= rows - 8 && c < 8)
                    val color = if (isFinder) MidoDeepBlue else moduleColor

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(drawSizeW, drawSizeH),
                        cornerRadius = CornerRadius(drawSizeW * 0.28f, drawSizeH * 0.28f)
                    )
                }
            }
        }

        // Gleaming MD COIN Coin centered directly inside the QR code
        Surface(
            shape = CircleShape,
            color = backgroundColor,
            shadowElevation = 4.dp,
            modifier = Modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                MidoCoin3D(size = 48.dp, goldVariant = goldEmblem)
            }
        }
    }
}

/**
 * Live CameraX + ML Kit QR scanner with zero-permission Photo Picker fallback
 * so users can scan either live or from a saved QR screenshot.
 */
@Composable
fun LiveQrScannerView(
    onQrDecoded: (String) -> Unit,
    onInvalidQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var lastScanHandled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val image = InputImage.fromFilePath(context, uri)
                val scanner = BarcodeScanning.getClient()
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val raw = barcodes.firstOrNull {
                            it.format == Barcode.FORMAT_QR_CODE && !it.rawValue.isNullOrBlank()
                        }?.rawValue
                        if (raw != null) {
                            onQrDecoded(raw)
                        } else {
                            onInvalidQr()
                        }
                    }
                    .addOnFailureListener { onInvalidQr() }
            } catch (_: Exception) {
                onInvalidQr()
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val lineFraction by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "line_y"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f)
                .clip(RoundedCornerShape(28.dp))
                .background(MidoMidnight),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                val executor = remember { Executors.newSingleThreadExecutor() }
                val barcodeScanner = remember { BarcodeScanning.getClient() }
                DisposableEffect(Unit) {
                    onDispose {
                        executor.shutdown()
                        barcodeScanner.close()
                    }
                }

                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(executor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null && !lastScanHandled) {
                                        val inputImage = InputImage.fromMediaImage(
                                            mediaImage,
                                            imageProxy.imageInfo.rotationDegrees
                                        )
                                        barcodeScanner.process(inputImage)
                                            .addOnSuccessListener { barcodes ->
                                                val match = barcodes.firstOrNull {
                                                    it.format == Barcode.FORMAT_QR_CODE &&
                                                        !it.rawValue.isNullOrBlank()
                                                }?.rawValue
                                                if (match != null && !lastScanHandled) {
                                                    lastScanHandled = true
                                                    onQrDecoded(match)
                                                }
                                            }
                                            .addOnCompleteListener { imageProxy.close() }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                                provider.unbindAll()
                                boundCamera = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            } catch (e: Exception) {
                                Log.w("QrScanner", "CameraX bind failed: ${e.message}")
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Viewfinder corners & laser beam
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = size.width * 0.14f
                    val corner = 34.dp.toPx()
                    val stroke = 4.dp.toPx()
                    val right = size.width - pad
                    val bottom = size.height - pad

                    // Top-left
                    drawLine(MidoSkyLight, Offset(pad, pad), Offset(pad + corner, pad), stroke, StrokeCap.Round)
                    drawLine(MidoSkyLight, Offset(pad, pad), Offset(pad, pad + corner), stroke, StrokeCap.Round)
                    // Top-right
                    drawLine(MidoSkyLight, Offset(right, pad), Offset(right - corner, pad), stroke, StrokeCap.Round)
                    drawLine(MidoSkyLight, Offset(right, pad), Offset(right, pad + corner), stroke, StrokeCap.Round)
                    // Bottom-left
                    drawLine(MidoSkyLight, Offset(pad, bottom), Offset(pad + corner, bottom), stroke, StrokeCap.Round)
                    drawLine(MidoSkyLight, Offset(pad, bottom), Offset(pad, bottom - corner), stroke, StrokeCap.Round)
                    // Bottom-right
                    drawLine(MidoSkyLight, Offset(right, bottom), Offset(right - corner, bottom), stroke, StrokeCap.Round)
                    drawLine(MidoSkyLight, Offset(right, bottom), Offset(right, bottom - corner), stroke, StrokeCap.Round)

                    // Scanning line
                    val lineY = pad + (bottom - pad) * lineFraction
                    drawLine(
                        color = MidoSkyBlue.copy(alpha = 0.9f),
                        start = Offset(pad + 8.dp.toPx(), lineY),
                        end = Offset(right - 8.dp.toPx(), lineY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Torch toggle button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable {
                            torchEnabled = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(torchEnabled)
                        }
                        .testTag("toggle_torch_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn
                        else Icons.Rounded.FlashlightOff,
                        contentDescription = "تشغيل الفلاش",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MidoSkyBlue.copy(alpha = 0.18f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "الكاميرا",
                                tint = MidoSkyLight,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "اسمح للكاميرا بمسح رمز QR",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "التحويل بين الكروت يتم عبر QR فقط لحماية رقم بطاقتك السري.",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MidoSkyBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("request_camera_button")
                    ) {
                        Text("تفعيل الكاميرا", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Zero-permission Photo Picker to decode a QR screenshot
        OutlinedButton(
            onClick = {
                lastScanHandled = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("pick_qr_image_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = "اختيار صورة QR",
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("اختر صورة QR من المعرض", fontWeight = FontWeight.Bold)
        }
    }
}
