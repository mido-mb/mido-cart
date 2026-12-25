package com.example.extras

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.sin

/** MIDO CART extras: fingerprint lock, coin-arrival notifications,
 * monthly statement and a simple simulated trading system (MD COIN only). */
object WalletExtras {
    @Volatile var unlocked = false
    private var startedCount = 0
    private var listener: ListenerRegistration? = null
    private var listenedUid: String? = null
    private var askedNotifPermission = false

    fun firestore(context: Context): FirebaseFirestore = try {
        val id = context.applicationContext.getString(R.string.firestore_database_id)
        if (id.isBlank() || id == "(default)") FirebaseFirestore.getInstance()
        else FirebaseFirestore.getInstance(FirebaseApp.getInstance(), id)
    } catch (_: Exception) { FirebaseFirestore.getInstance() }

    fun init(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity) { startedCount++ }
            override fun onActivityStopped(a: Activity) {
                startedCount--
                if (startedCount <= 0) { startedCount = 0; unlocked = false }
            }
            override fun onActivityResumed(a: Activity) {
                if (a.javaClass.name == "com.example.MainActivity") onMainResumed(a)
            }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        try {
            FirebaseAuth.getInstance().addAuthStateListener { auth ->
                val uid = auth.currentUser?.uid
                if (uid != listenedUid) { listenedUid = uid; startCoinListener(app, uid) }
                if (uid != null) Trading.settleIfExpired(app)
            }
        } catch (_: Exception) {}
    }

    private fun onMainResumed(a: Activity) {
        addEntryButtons(a)
        if (Build.VERSION.SDK_INT >= 33 && !askedNotifPermission &&
            a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askedNotifPermission = true
            a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
        val signedIn = try { FirebaseAuth.getInstance().currentUser != null } catch (_: Exception) { false }
        if (signedIn && !unlocked && biometricAvailable(a)) {
            a.startActivity(Intent(a, FingerprintLockActivity::class.java))
        } else unlocked = true
    }

    fun biometricAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 28) return false
        val bm = context.getSystemService(BiometricManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= 30)
            bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
        else bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun addEntryButtons(a: Activity) {
        val decor = a.window.decorView as? ViewGroup ?: return
        if (decor.findViewWithTag<View>("mido_extras_buttons") != null) return
        val density = a.resources.displayMetrics.density
        val box = LinearLayout(a).apply {
            tag = "mido_extras_buttons"; orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        fun btn(label: String, target: Class<*>) = Button(a).apply {
            text = label; textSize = 14f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#123B7A"))
            setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
            setOnClickListener { a.startActivity(Intent(a, target)) }
        }
        box.addView(btn("👤 البروفيل", ProfileEditActivity::class.java))
        box.addView(btn("📈 تداول", TradingActivity::class.java))
        box.addView(btn("🧾 كشف شهري", MonthlyStatementActivity::class.java))
        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END)
        params.bottomMargin = (185 * density).toInt()
        params.marginEnd = (14 * density).toInt()
        decor.addView(box, params)
    }

    private fun startCoinListener(context: Context, uid: String?) {
        listener?.remove(); listener = null
        if (uid == null) return
        val prefs = context.getSharedPreferences("mido_extras", Context.MODE_PRIVATE)
        listener = firestore(context).collection("wallets").document(uid)
            .collection("transactions")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val initialized = prefs.getBoolean("coins_init_$uid", false)
                var lastSeen = prefs.getLong("coins_last_$uid", 0L)
                var maxSeen = lastSeen
                for (doc in snap.documents) {
                    val ts = doc.getTimestamp("createdAt")?.toDate()?.time ?: continue
                    if (ts > maxSeen) maxSeen = ts
                    val amount = doc.getLong("amount") ?: 0L
                    if (initialized && ts > lastSeen && amount > 0) {
                        notifyCoins(context, amount, doc.getString("title") ?: "")
                    }
                }
                prefs.edit().putBoolean("coins_init_$uid", true)
                    .putLong("coins_last_$uid", maxSeen).apply()
            }
    }

    private fun notifyCoins(context: Context, amount: Long, title: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel("coins", "وصول العملات", NotificationManager.IMPORTANCE_HIGH))
        val open = Intent().setClassName(context, "com.example.MainActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, 3, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(context, "coins")
            .setSmallIcon(R.drawable.ic_mido_cart)
            .setContentTitle("🪙 وصلتك عملات جديدة")
            .setContentText("دخل لحسابك +$amount MD COIN" + if (title.isNotBlank()) " — $title" else "")
            .setAutoCancel(true).setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH).build()
        try { nm.notify((System.currentTimeMillis() % 100000).toInt(), notif) } catch (_: Exception) {}
    }
}

class WalletExtrasInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        (context?.applicationContext as? Application)?.let { WalletExtras.init(it) }
        return true
    }
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(u: Uri): String? = null
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, a: Array<out String>?): Int = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<out String>?): Int = 0
}

private fun screen(activity: Activity, title: String): LinearLayout {
    val root = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(56, 56, 56, 56); background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor("#050B1E"), Color.parseColor("#123B7A"), Color.parseColor("#4C1D95"), Color.parseColor("#0E7490")))
    }
    root.addView(ImageView(activity).apply {
        setImageResource(R.drawable.md_coin)
        layoutParams = LinearLayout.LayoutParams(260, 260)
    })
    root.addView(TextView(activity).apply {
        text = title; textSize = 27f; gravity = Gravity.CENTER
        setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD); setPadding(0, 24, 0, 16)
    })
    root.alpha = 0f; root.translationY = 60f; activity.setContentView(ScrollView(activity).apply { addView(root) }); root.animate().alpha(1f).translationY(0f).setDuration(650).start()
    return root
}

private fun label(activity: Activity, text: String, size: Float = 17f, color: String = "#D0D5DD") =
    TextView(activity).apply {
        this.text = text; textSize = size; gravity = Gravity.CENTER
        setTextColor(Color.parseColor(color)); setPadding(0, 10, 0, 10)
    }

class FingerprintLockActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = screen(this, "🔐 MIDO CART مقفل")
        root.addView(label(this, "استعمل بصمتك باش تفتح المحفظة"))
        root.addView(Button(this).apply {
            text = "فتح بالبصمة"; textSize = 19f; setOnClickListener { prompt() }
        })
        prompt()
    }
    @Deprecated("Locked") override fun onBackPressed() {}
    private fun prompt() {
        if (Build.VERSION.SDK_INT < 28) { WalletExtras.unlocked = true; finish(); return }
        val builder = BiometricPrompt.Builder(this)
            .setTitle("فتح MIDO CART")
            .setSubtitle("حط بصمتك باش تكمل")
        if (Build.VERSION.SDK_INT >= 30) builder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        else builder.setDeviceCredentialAllowed(true)
        builder.build().authenticate(CancellationSignal(), mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    WalletExtras.unlocked = true; finish()
                }
                override fun onAuthenticationError(code: Int, msg: CharSequence?) {
                    Toast.makeText(this@FingerprintLockActivity, msg ?: "عاود المحاولة", Toast.LENGTH_SHORT).show()
                }
            })
    }
}

class MonthlyStatementActivity : Activity() {
    private var monthOffset = 0
    private lateinit var body: TextView
    private var shareText = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = screen(this, "🧾 الكشف الشهري")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        row.addView(Button(this).apply { text = "الشهر اللي قبل"; setOnClickListener { monthOffset--; load() } })
        row.addView(Button(this).apply { text = "الشهر اللي بعد"; setOnClickListener { if (monthOffset < 0) { monthOffset++; load() } } })
        root.addView(row)
        body = label(this, "جاري التحميل..."); root.addView(body)
        root.addView(Button(this).apply {
            text = "مشاركة الكشف"; setOnClickListener {
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, shareText)
                }, "الكشف الشهري"))
            }
        })
        load()
    }
    private fun load() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) { body.text = "لازم تسجل الدخول أولاً"; return }
        body.text = "جاري التحميل..."
        val cal = Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) }
        val year = cal.get(Calendar.YEAR); val month = cal.get(Calendar.MONTH)
        WalletExtras.firestore(this).collection("wallets").document(uid)
            .collection("transactions").get()
            .addOnSuccessListener { snap ->
                var income = 0L; var outcome = 0L; val lines = mutableListOf<String>()
                val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                val docs = snap.documents.sortedByDescending {
                    it.getTimestamp("createdAt")?.toDate()?.time ?: 0L }
                for (doc in docs) {
                    val date = doc.getTimestamp("createdAt")?.toDate() ?: continue
                    val c = Calendar.getInstance().apply { time = date }
                    if (c.get(Calendar.YEAR) != year || c.get(Calendar.MONTH) != month) continue
                    val amount = doc.getLong("amount") ?: 0L
                    if (amount >= 0) income += amount else outcome += -amount
                    val sign = if (amount >= 0) "+" else ""
                    lines.add("${fmt.format(date)}  $sign$amount MD COIN  ${doc.getString("title") ?: doc.getString("type") ?: ""}")
                }
                val monthName = SimpleDateFormat("MMMM yyyy", Locale("ar")).format(cal.time)
                shareText = "كشف MIDO CART — $monthName\nالداخل: +$income MD COIN\nالخارج: -$outcome MD COIN\nالصافي: ${income - outcome} MD COIN\n\n" +
                    if (lines.isEmpty()) "ما كاش عمليات في هذا الشهر" else lines.joinToString("\n")
                body.text = shareText
            }
            .addOnFailureListener { body.text = "فشل تحميل الكشف. تحقق من الإنترنت." }
    }
}

object Trading {
    fun priceAt(epochSec: Long): Double {
        val t = epochSec.toDouble()
        return 100.0 + 8.0 * sin(t / 47.0) + 5.0 * sin(t / 13.0 + 1.7) + 3.0 * sin(t / 5.0 + 0.6)
    }
    fun settleIfExpired(context: Context) {
        val prefs = context.getSharedPreferences("mido_trade", Context.MODE_PRIVATE)
        val endAt = prefs.getLong("endAt", 0L)
        if (endAt == 0L || System.currentTimeMillis() < endAt) return
        settle(context) {}
    }
    fun settle(context: Context, done: (String) -> Unit) {
        val prefs = context.getSharedPreferences("mido_trade", Context.MODE_PRIVATE)
        val uid = prefs.getString("uid", null) ?: return done("")
        val stake = prefs.getLong("stake", 0L)
        val up = prefs.getBoolean("up", true)
        val startPrice = prefs.getFloat("startPrice", 0f).toDouble()
        val endAt = prefs.getLong("endAt", 0L)
        if (stake <= 0 || endAt == 0L) return done("")
        val endPrice = priceAt(endAt / 1000)
        val win = if (up) endPrice > startPrice else endPrice < startPrice
        prefs.edit().clear().apply()
        if (!win) {
            done("📉 خسرت الصفقة. السعر راح من %.2f إلى %.2f وخسرت %d MD COIN".format(startPrice, endPrice, stake))
            return
        }
        val payout = stake * 18 / 10
        credit(context, uid, payout, "trade_win", "ربح التداول 📈",
            "صفقة رابحة: السعر من %.2f إلى %.2f".format(startPrice, endPrice)) { ok ->
            done(if (ok) "🎉 ربحت الصفقة! دخلك +$payout MD COIN" else "ربحت بصح فشل الإيداع، تواصل مع المطور")
        }
    }
    fun credit(context: Context, uid: String, delta: Long, type: String, title: String,
               description: String, done: (Boolean) -> Unit) {
        val db = WalletExtras.firestore(context)
        val walletRef = db.collection("wallets").document(uid)
        val txId = UUID.randomUUID().toString()
        db.runTransaction { tx ->
            val snap = tx.get(walletRef)
            val balance = snap.getLong("balance") ?: 0L
            if (balance + delta < 0) throw IllegalStateException("insufficient")
            tx.update(walletRef, "balance", balance + delta)
            tx.set(walletRef.collection("transactions").document(txId), mapOf(
                "id" to txId, "type" to type, "amount" to delta, "title" to title,
                "description" to description, "counterpartyName" to "MIDO Trading",
                "counterpartyCardLast4" to "", "status" to "completed",
                "createdAt" to FieldValue.serverTimestamp(), "metadata" to emptyMap<String, String>()))
            null
        }.addOnSuccessListener { done(true) }.addOnFailureListener { done(false) }
    }
}

class ChartView(context: Context) : View(context) {
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.currentTimeMillis() / 1000
        val prices = (59 downTo 0).map { Trading.priceAt(now - it) }
        val min = prices.min() - 1; val max = prices.max() + 1
        val paint = Paint().apply {
            color = if (prices.last() >= prices.first()) Color.parseColor("#2ECC71") else Color.parseColor("#E74C3C")
            strokeWidth = 5f; style = Paint.Style.STROKE; isAntiAlias = true
        }
        for (i in 1 until prices.size) {
            val x1 = width * (i - 1) / 59f; val x2 = width * i / 59f
            val y1 = (height - (prices[i - 1] - min) / (max - min) * height).toFloat()
            val y2 = (height - (prices[i] - min) / (max - min) * height).toFloat()
            canvas.drawLine(x1, y1, x2, y2, paint)
        }
    }
}

class TradingActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var priceLabel: TextView
    private lateinit var status: TextView
    private lateinit var chart: ChartView
    private var durationSec = 60
    private val ticker = object : Runnable {
        override fun run() { refresh(); handler.postDelayed(this, 1000) }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = screen(this, "📈 تداول MIDO")
        root.addView(label(this, "سهم تجريبي يطلع ويهبط. اختر شحال تحط والوقت، وتوقع الاتجاه. الربح ×1.8 — بعملات MD COIN برك، ماشي دراهم حقيقية."))
        priceLabel = label(this, "", 30f, "#FFFFFF"); root.addView(priceLabel)
        chart = ChartView(this).apply { layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 420) }
        root.addView(chart)
        val amount = EditText(this).apply {
            hint = "شحال تحط؟ (MD COIN)"; inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); gravity = Gravity.CENTER
        }
        root.addView(amount)
        val times = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf(30 to "30 ثانية", 60 to "دقيقة", 300 to "5 دقائق").forEach { (sec, text) ->
            times.addView(Button(this).apply {
                this.text = text
                setOnClickListener { durationSec = sec; status.text = "الوقت المختار: $text" }
            })
        }
        root.addView(times)
        val dirs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        dirs.addView(Button(this).apply {
            text = "⬆️ يطلع"; textSize = 19f
            setOnClickListener { placeTrade(amount.text.toString().toLongOrNull() ?: 0, true) }
        })
        dirs.addView(Button(this).apply {
            text = "⬇️ يهبط"; textSize = 19f
            setOnClickListener { placeTrade(amount.text.toString().toLongOrNull() ?: 0, false) }
        })
        root.addView(dirs)
        status = label(this, "الوقت المختار: دقيقة"); root.addView(status)
        Trading.settleIfExpired(this)
    }
    override fun onResume() { super.onResume(); handler.post(ticker) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(ticker) }
    private fun refresh() {
        val now = System.currentTimeMillis() / 1000
        val price = Trading.priceAt(now); val prev = Trading.priceAt(now - 10)
        priceLabel.text = "%.2f %s".format(price, if (price >= prev) "⬆️" else "⬇️")
        priceLabel.setTextColor(if (price >= prev) Color.parseColor("#2ECC71") else Color.parseColor("#E74C3C"))
        chart.invalidate()
        val prefs = getSharedPreferences("mido_trade", MODE_PRIVATE)
        val endAt = prefs.getLong("endAt", 0L)
        if (endAt > 0) {
            val left = (endAt - System.currentTimeMillis()) / 1000
            if (left > 0) status.text = "⏳ صفقة جارية: ${prefs.getLong("stake", 0)} MD COIN ${if (prefs.getBoolean("up", true)) "⬆️" else "⬇️"} — بقى $left ثانية"
            else Trading.settle(this) { msg -> if (msg.isNotBlank()) status.text = msg }
        }
    }
    private fun placeTrade(stake: Long, up: Boolean) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) { status.text = "لازم تسجل الدخول أولاً"; return }
        if (stake <= 0) { status.text = "دخل مبلغ صحيح بـ MD COIN"; return }
        val prefs = getSharedPreferences("mido_trade", MODE_PRIVATE)
        if (prefs.getLong("endAt", 0L) > System.currentTimeMillis()) {
            status.text = "عندك صفقة جارية، استنى حتى تكمل"; return
        }
        status.text = "جاري فتح الصفقة..."
        Trading.credit(this, uid, -stake, "trade_stake", "صفقة تداول 📈",
            "حطيت $stake MD COIN على ${if (up) "الطلوع" else "الهبوط"} لمدة $durationSec ثانية") { ok ->
            if (!ok) { status.text = "ما عندكش رصيد كافي ولا فشلت العملية"; return@credit }
            prefs.edit().putString("uid", uid).putLong("stake", stake)
                .putBoolean("up", up)
                .putFloat("startPrice", Trading.priceAt(System.currentTimeMillis() / 1000).toFloat())
                .putLong("endAt", System.currentTimeMillis() + durationSec * 1000L).apply()
            status.text = "✅ تفتحت الصفقة: $stake MD COIN ${if (up) "⬆️ يطلع" else "⬇️ يهبط"}"
        }
    }
}
