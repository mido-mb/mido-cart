package com.example.extras

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/** Edit displayed name and profile picture. Saves to FirebaseAuth profile and
 * to the wallet document (displayName + profilePhotoBase64), plus a local copy. */
class ProfileEditActivity : Activity() {
    private lateinit var photo: ImageView
    private lateinit var nameInput: EditText
    private lateinit var status: TextView
    private var photoBase64: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(56, 56, 56, 56)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#050B1E"), Color.parseColor("#123B7A"),
                    Color.parseColor("#4C1D95"), Color.parseColor("#0E7490")))
        }
        root.addView(TextView(this).apply {
            text = "👤 تعديل البروفيل"; textSize = 27f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD); setPadding(0, 20, 0, 20)
        })
        photo = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(320, 320)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.md_coin)
            setOnClickListener { pickPhoto() }
        }
        root.addView(photo)
        root.addView(Button(this).apply {
            text = "📷 بدّل صورة البروفيل"; textSize = 18f; setOnClickListener { pickPhoto() }
        })
        nameInput = EditText(this).apply {
            hint = "الاسم الظاهر"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            gravity = Gravity.CENTER; textSize = 19f
        }
        root.addView(nameInput)
        status = TextView(this).apply {
            gravity = Gravity.CENTER; setTextColor(Color.parseColor("#D0D5DD")); setPadding(0, 14, 0, 14)
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "💾 حفظ التغييرات"; textSize = 19f; setOnClickListener { save() }
        })
        root.alpha = 0f; root.translationY = 60f
        setContentView(ScrollView(this).apply { addView(root) })
        root.animate().alpha(1f).translationY(0f).setDuration(650).start()
        loadCurrent()
    }

    private fun loadCurrent() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) { status.text = "لازم تسجل الدخول أولاً"; return }
        nameInput.setText(user.displayName ?: "")
        val local = File(filesDir, "profile_photo.jpg")
        if (local.exists()) BitmapFactory.decodeFile(local.path)?.let { photo.setImageBitmap(it) }
        WalletExtras.firestore(this).collection("wallets").document(user.uid).get()
            .addOnSuccessListener { doc ->
                doc.getString("displayName")?.takeIf { it.isNotBlank() }?.let { nameInput.setText(it) }
                doc.getString("profilePhotoBase64")?.takeIf { it.isNotBlank() }?.let { b64 ->
                    photoBase64 = b64
                    try {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { photo.setImageBitmap(it) }
                    } catch (_: Exception) {}
                }
            }
    }

    private fun pickPhoto() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }, 77)
    }

    @Deprecated("picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 77 || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {}
        Thread {
            try {
                val input = contentResolver.openInputStream(uri) ?: return@Thread
                val original = BitmapFactory.decodeStream(input); input.close()
                val size = 384
                val scaled = Bitmap.createScaledBitmap(original, size, size, true)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val bytes = out.toByteArray()
                FileOutputStream(File(filesDir, "profile_photo.jpg")).use { it.write(bytes) }
                photoBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                runOnUiThread { photo.setImageBitmap(scaled); status.text = "✅ تبدلت الصورة، اضغط حفظ" }
            } catch (e: Exception) {
                runOnUiThread { status.text = "فشل تحميل الصورة، عاود المحاولة" }
            }
        }.start()
    }

    private fun save() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) { status.text = "لازم تسجل الدخول أولاً"; return }
        val name = nameInput.text.toString().trim()
        if (name.isEmpty()) { status.text = "دخل اسم ظاهر"; return }
        status.text = "جاري الحفظ..."
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build())
        val data = mutableMapOf<String, Any>("displayName" to name)
        photoBase64?.let { data["profilePhotoBase64"] = it }
        WalletExtras.firestore(this).collection("wallets").document(user.uid)
            .update(data)
            .addOnSuccessListener {
                status.text = "🎉 تحفظ البروفيل: $name"
                Toast.makeText(this, "تحفظ البروفيل", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                WalletExtras.firestore(this).collection("wallets").document(user.uid)
                    .set(data, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener { status.text = "🎉 تحفظ البروفيل: $name" }
                    .addOnFailureListener { status.text = "فشل الحفظ، تحقق من الإنترنت" }
            }
    }
}
