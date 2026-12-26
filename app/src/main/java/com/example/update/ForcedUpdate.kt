package com.example.update

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageInstaller
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MidoCoin3D
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.MidoCyanGlow
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoErrorRed
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.MidoSuccessGreen
import com.example.ui.theme.MidoWalletTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Forced in-app update: checks the latest GitHub release on every app opening.
 * If newer, a non-dismissible polished Arabic screen downloads and installs it in-app. */
object ForcedUpdate {
    private const val REPO = "mido-cart"
    @Volatile private var lastCheck = 0L
    @Volatile private var pending: Triple<String, String, String>? = null

    fun check(activity: Activity) {
        pending?.let { launch(activity, it); return }
        val now = System.currentTimeMillis()
        if (now - lastCheck < 30_000) return
        lastCheck = now
        Thread {
            try {
                val conn = URL("https://api.github.com/repos/mido-mb/$REPO/releases/latest")
                    .openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "MidoForcedUpdate")
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                if (conn.responseCode != 200) return@Thread
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val tag = json.optString("tag_name")
                val current = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "0"
                if (!isNewer(tag, current)) return@Thread
                var apk = ""
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        if (a.optString("name").endsWith(".apk", true)) {
                            apk = a.optString("browser_download_url")
                            break
                        }
                    }
                }
                if (apk.isEmpty()) return@Thread
                val info = Triple(tag, apk, json.optString("body"))
                pending = info
                activity.runOnUiThread { if (!activity.isFinishing) launch(activity, info) }
            } catch (_: Exception) { }
        }.start()
    }

    private fun launch(activity: Activity, info: Triple<String, String, String>) {
        if (activity is ForcedUpdateActivity) return
        activity.startActivity(
            Intent(activity, ForcedUpdateActivity::class.java).apply {
                putExtra("version", info.first)
                putExtra("url", info.second)
                putExtra("notes", info.third)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        )
    }

    fun isNewer(latest: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V")
            .split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}

class ForcedUpdateInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val app = context?.applicationContext as? Application ?: return true
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) { if (a !is ForcedUpdateActivity) ForcedUpdate.check(a) }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        return true
    }
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(u: Uri): String? = null
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, a: Array<out String>?): Int = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<out String>?): Int = 0
}

private enum class UpdatePhase {
    IDLE,
    DOWNLOADING,
    NEEDS_PERMISSION,
    INSTALLING,
    ERROR
}

class ForcedUpdateActivity : ComponentActivity() {
    private var apkFile: File? = null

    private var phase by mutableStateOf(UpdatePhase.IDLE)
    private var progressPct by mutableIntStateOf(0)
    private var downloadedBytes by mutableLongStateOf(0L)
    private var totalBytes by mutableLongStateOf(0L)
    private var statusMessage by mutableStateOf("")
    private var currentVersionName by mutableStateOf("1.0")
    private var targetVersionName by mutableStateOf("")
    private var releaseNotes by mutableStateOf("")
    private var downloadingFlag = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        targetVersionName = intent.getStringExtra("version") ?: ""
        releaseNotes = intent.getStringExtra("notes") ?: ""
        currentVersionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }

        setContent {
            MidoWalletTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    // Forced update cannot be dismissed by Back gesture
                    BackHandler(enabled = true) { }
                    ForcedUpdateScreen(
                        currentVersion = currentVersionName,
                        targetVersion = targetVersionName,
                        notes = releaseNotes,
                        phase = phase,
                        progressPct = progressPct,
                        downloadedBytes = downloadedBytes,
                        totalBytes = totalBytes,
                        statusMessage = statusMessage,
                        onActionClick = {
                            when (phase) {
                                UpdatePhase.NEEDS_PERMISSION -> openInstallPermissionSettings()
                                UpdatePhase.DOWNLOADING, UpdatePhase.INSTALLING -> Unit
                                else -> startDownload()
                            }
                        }
                    )
                }
            }
        }
        handleInstallResult(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInstallResult(intent)
    }

    override fun onResume() {
        super.onResume()
        val f = apkFile
        if (f != null && f.exists() && canInstall() && phase == UpdatePhase.NEEDS_PERMISSION) {
            install(f)
        }
    }

    private fun canInstall() = Build.VERSION.SDK_INT < 26 || packageManager.canRequestPackageInstalls()

    private fun openInstallPermissionSettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (_: Exception) {
            phase = UpdatePhase.ERROR
            statusMessage = "تعذر فتح إعدادات التثبيت. فعّل الإذن يدوياً من إعدادات الهاتف."
        }
    }

    private fun startDownload() {
        if (downloadingFlag) return
        val url = intent.getStringExtra("url") ?: return
        downloadingFlag = true
        phase = UpdatePhase.DOWNLOADING
        progressPct = 0
        downloadedBytes = 0L
        totalBytes = 0L
        statusMessage = "جارٍ تجهيز التنزيل من خادم MIDO..."

        Thread {
            try {
                val dir = File(cacheDir, "updates").apply { mkdirs() }
                val out = File(dir, "update.apk")
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "MidoForcedUpdate")
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                val total = conn.contentLengthLong
                runOnUiThread { totalBytes = total }

                var lastUiPush = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(out).use { output ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            val now = System.currentTimeMillis()
                            if (now - lastUiPush >= 80L || (total > 0 && done >= total)) {
                                lastUiPush = now
                                val p = if (total > 0) ((done * 100L) / total).toInt().coerceIn(0, 100) else 0
                                val snapshotDone = done
                                runOnUiThread {
                                    downloadedBytes = snapshotDone
                                    progressPct = p
                                    statusMessage = if (total > 0) {
                                        "جارٍ تنزيل النسخة الجديدة..."
                                    } else {
                                        "جارٍ التنزيل..."
                                    }
                                }
                            }
                        }
                    }
                }
                apkFile = out
                runOnUiThread {
                    downloadingFlag = false
                    progressPct = 100
                    if (canInstall()) {
                        install(out)
                    } else {
                        phase = UpdatePhase.NEEDS_PERMISSION
                        statusMessage = "يرجى السماح لمحفظة ميدو بتثبيت التحديثات، ثم العودة إلى هذه الشاشة."
                        openInstallPermissionSettings()
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    downloadingFlag = false
                    phase = UpdatePhase.ERROR
                    statusMessage = "فشل تنزيل التحديث. تحقق من اتصالك بالإنترنت وأعد المحاولة."
                }
            }
        }.start()
    }

    private fun install(file: File) {
        try {
            phase = UpdatePhase.INSTALLING
            statusMessage = "جارٍ التحضير لتثبيت التحديث داخل التطبيق..."
            val installer = packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(packageName)
            val session = installer.openSession(installer.createSession(params))
            session.openWrite("update.apk", 0, file.length()).use { output ->
                FileInputStream(file).use { it.copyTo(output) }
                session.fsync(output)
            }
            val result = Intent(this, ForcedUpdateActivity::class.java)
                .setAction("com.example.update.INSTALL_RESULT")
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pending = PendingIntent.getActivity(
                this,
                7,
                result,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            session.commit(pending.intentSender)
            session.close()
        } catch (_: Exception) {
            phase = UpdatePhase.ERROR
            statusMessage = "تعذر بدء التثبيت. أعد المحاولة الآن."
        }
    }

    private fun handleInstallResult(intent: Intent?) {
        if (intent?.action != "com.example.update.INSTALL_RESULT") return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirm != null) startActivity(confirm)
            }
            PackageInstaller.STATUS_SUCCESS -> finish()
            else -> {
                phase = UpdatePhase.ERROR
                statusMessage = "لم يكتمل التثبيت. اضغط إعادة المحاولة لإكمال التحديث."
            }
        }
    }
}

@Composable
private fun ForcedUpdateScreen(
    currentVersion: String,
    targetVersion: String,
    notes: String,
    phase: UpdatePhase,
    progressPct: Int,
    downloadedBytes: Long,
    totalBytes: Long,
    statusMessage: String,
    onActionClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "update_ambient")
    val floatOffset by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_bob"
    )
    val haloPulse by infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress_shimmer"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (progressPct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "download_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF040B1A),
                        Color(0xFF071633),
                        Color(0xFF0B224B),
                        Color(0xFF061024)
                    )
                )
            )
    ) {
        // Ambient radial spotlights & crisp geometric orbit rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(MidoCyanGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.22f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.5f, h * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(MidoSkyBlue.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.82f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.85f, h * 0.82f)
            )
            // Subtle concentric radar arcs behind hero
            val center = Offset(w * 0.5f, h * 0.22f)
            drawCircle(
                color = MidoSkyLight.copy(alpha = 0.08f),
                radius = w * 0.28f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = MidoSkyLight.copy(alpha = 0.05f),
                radius = w * 0.42f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(12.dp))

            // Hero: Floating 3D MD COIN medallion + update badge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = floatOffset.dp)
                    .size(126.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(MidoCyanGlow.copy(alpha = haloPulse), Color.Transparent)
                            )
                        )
                )
                MidoCoin3D(size = 92.dp, animateGleam = true)
                Surface(
                    shape = CircleShape,
                    color = MidoSkyBlue,
                    border = BorderStroke(2.5.dp, Color(0xFF071633)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(38.dp)
                        .shadow(8.dp, CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = "تحديث متاح",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Required Update Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = MidoSkyBlue.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MidoCyanGlow.copy(alpha = 0.45f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MidoCyanGlow,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "تحديث إجباري • محفظة ميدو",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MidoSkyLight
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "نسخة جديدة متوفرة الآن",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 27.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "تم تحسين الأداء والأمان وإضافة مزايا جديدة. حدّث التطبيق الآن لمواصلة استخدام محفظتك بأمان.",
                fontFamily = CairoFontFamily,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            // Version Transition Badge (forced LTR so versions render cleanly)
            if (targetVersion.isNotBlank()) {
                val curDisplay = if (currentVersion.startsWith("v", true)) currentVersion else "v$currentVersion"
                val newDisplay = if (targetVersion.startsWith("v", true)) targetVersion else "v$targetVersion"
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = curDisplay,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MidoCyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MidoSuccessGreen.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, MidoSuccessGreen.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = newDisplay,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Glassmorphic Release Notes Card
            if (notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MidoSkyBlue.copy(alpha = 0.22f),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MidoCyanGlow,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "ما الجديد في هذا التحديث",
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }

                        val lines = notes.trim()
                            .take(650)
                            .lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 170.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            lines.forEach { line ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 8.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MidoCyanGlow)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = line.removePrefix("-").removePrefix("*").removePrefix("•").trim(),
                                        fontFamily = CairoFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                        color = Color(0xFFE2E8F0)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            // Progress & Status Card
            AnimatedVisibility(
                visible = phase != UpdatePhase.IDLE,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(180))
            ) {
                val cardAccent = when (phase) {
                    UpdatePhase.ERROR -> MidoErrorRed
                    UpdatePhase.NEEDS_PERMISSION -> Color(0xFFF59E0B)
                    UpdatePhase.INSTALLING -> MidoSuccessGreen
                    else -> MidoCyanGlow
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardAccent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = when (phase) {
                                        UpdatePhase.ERROR -> Icons.Rounded.ErrorOutline
                                        UpdatePhase.NEEDS_PERMISSION -> Icons.Rounded.Settings
                                        UpdatePhase.INSTALLING -> Icons.Rounded.VerifiedUser
                                        else -> Icons.Rounded.Download
                                    },
                                    contentDescription = null,
                                    tint = cardAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = statusMessage,
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }

                            if (phase == UpdatePhase.DOWNLOADING || phase == UpdatePhase.INSTALLING) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "$progressPct%",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = cardAccent
                                    )
                                }
                            }
                        }

                        if (phase == UpdatePhase.DOWNLOADING || phase == UpdatePhase.INSTALLING) {
                            // Sleek gradient progress bar with animated shimmer
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.12f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.03f))
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = if (phase == UpdatePhase.INSTALLING) {
                                                    listOf(MidoSuccessGreen, Color(0xFF34D399))
                                                } else {
                                                    listOf(MidoDeepBlue, MidoSkyBlue, MidoCyanGlow)
                                                }
                                            )
                                        )
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val sx = size.width * shimmerX
                                        drawLine(
                                            brush = Brush.linearGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.45f),
                                                    Color.Transparent
                                                ),
                                                start = Offset(sx - 40f, 0f),
                                                end = Offset(sx + 40f, size.height)
                                            ),
                                            start = Offset(sx - 30f, 0f),
                                            end = Offset(sx + 30f, size.height),
                                            strokeWidth = 50f
                                        )
                                    }
                                }
                            }

                            if (totalBytes > 0L) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${formatMb(downloadedBytes)} / ${formatMb(totalBytes)}",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontSize = 12.sp,
                                        color = Color(0xFF94A3B8),
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Glowing Gradient Action Button
            val buttonEnabled = phase != UpdatePhase.DOWNLOADING && phase != UpdatePhase.INSTALLING
            val buttonLabel = when (phase) {
                UpdatePhase.DOWNLOADING -> "جارٍ التنزيل..."
                UpdatePhase.INSTALLING -> "جارٍ التثبيت..."
                UpdatePhase.NEEDS_PERMISSION -> "السماح بالتثبيت"
                UpdatePhase.ERROR -> "إعادة المحاولة"
                UpdatePhase.IDLE -> "تنزيل التحديث وتثبيته"
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(
                        elevation = if (buttonEnabled) 16.dp else 0.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = MidoCyanGlow.copy(alpha = 0.5f),
                        spotColor = MidoSkyBlue.copy(alpha = 0.6f)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = if (buttonEnabled) {
                                listOf(Color(0xFF0284C7), MidoSkyBlue, Color(0xFF38BDF8))
                            } else {
                                listOf(Color(0xFF1E3A5F), Color(0xFF1E3A5F))
                            }
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (buttonEnabled) 0.35f else 0.10f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable(enabled = buttonEnabled, onClick = onActionClick)
                    .testTag("forced_update_action_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (!buttonEnabled) {
                        CircularProgressIndicator(
                            color = MidoSkyLight,
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = when (phase) {
                                UpdatePhase.NEEDS_PERMISSION -> Icons.Rounded.Settings
                                else -> Icons.Rounded.Download
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = buttonLabel,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = if (buttonEnabled) Color.White else Color(0xFFCBD5E1)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Security trust footer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "تحديث رسمي وآمن يتم التحقق منه قبل التثبيت",
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
