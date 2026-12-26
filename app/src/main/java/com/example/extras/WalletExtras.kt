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

/** MIDO CART extras: coin-arrival notifications. */
object WalletExtras {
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
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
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
            }
        } catch (_: Exception) {}
    }

    private fun onMainResumed(a: Activity) {
        if (Build.VERSION.SDK_INT >= 33 && !askedNotifPermission &&
            a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askedNotifPermission = true
            a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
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

