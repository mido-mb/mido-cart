package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CardThemeCatalog
import com.example.data.model.GiftCode
import com.example.data.model.PrivateCard
import com.example.data.model.RewardsConfig
import com.example.data.model.TradePosition
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.data.util.CardCryptoUtils
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.security.MessageDigest

class WalletRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً.")

    private fun newSafeId(prefix: String = "tx"): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(24)}"

    private fun isCurrentUserDeveloper(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == DEVELOPER_EMAIL
    }

    // ---------- Real-Time Observations ----------

    fun observeWallet(userId: String): Flow<Wallet?> =
        db.collection("wallets").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    Wallet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.GET, "wallets/$userId", userId)
                throw error
            }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("wallets").document(userId).collection("transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    WalletTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logIfStillSignedIn(
                    error,
                    OperationType.LIST,
                    "wallets/$userId/transactions",
                    userId
                )
                throw error
            }

    fun observeRewardsConfig(userId: String): Flow<RewardsConfig> =
        db.collection("config").document("rewards")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) RewardsConfig()
                else snapshot.toObject(
                    RewardsConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: RewardsConfig()
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.GET, "config/rewards", userId)
                throw error
            }

    fun observeLeaderboard(userId: String): Flow<List<Wallet>> =
        db.collection("wallets")
            .orderBy("balance", Query.Direction.DESCENDING)
            .limit(25)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Wallet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.LIST, "wallets", userId)
                throw error
            }

    fun observeAllGiftCodesForDeveloper(userId: String): Flow<List<GiftCode>> =
        db.collection("giftCodes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    GiftCode::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.LIST, "giftCodes", userId)
                throw error
            }

    fun observeTrades(userId: String): Flow<List<TradePosition>> =
        db.collection("wallets").document(userId).collection("trades")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TradePosition::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logIfStillSignedIn(
                    error,
                    OperationType.LIST,
                    "wallets/$userId/trades",
                    userId
                )
                throw error
            }

    private fun logIfStillSignedIn(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(fsError ?: error, op, path)
        }
    }

    // ---------- Wallet & Owner-Only Private Card Initialization ----------

    private suspend fun ensureCardIndex(uid: String, number: String, last4: String) { try { val hash = MessageDigest.getInstance("SHA-256").digest(("mido-stk-v1:" + number).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }; db.collection("cardIndex").document(hash).set(mapOf("userId" to uid, "cardLast4" to last4.takeLast(4), "updatedAt" to FieldValue.serverTimestamp())).await() } catch (e: Exception) { if (e is CancellationException) throw e } }     suspend fun ensureWalletInitialized(displayNameFallback: String): Result<Wallet> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("المستخدم غير مسجل الدخول."))
        val walletRef = db.collection("wallets").document(uid)
        val privateCardRef = walletRef.collection("private").document("card")
        return try {
            val walletSnap = walletRef.get().await()
            val cardSnap = privateCardRef.get().await()

            if (walletSnap.exists()) {
                val existingWallet = walletSnap.toObject(
                    Wallet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: error("تعذّر قراءة المحفظة.")
                if (cardSnap.exists()) { cardSnap.getString("secretCardNumber")?.let { ensureCardIndex(uid, it, existingWallet.cardLast4) } } else if (!cardSnap.exists()) {
                    val number = CardCryptoUtils.generateSecretCardNumber()
                        .dropLast(4) + existingWallet.cardLast4.padStart(4, '0').takeLast(4)
                    privateCardRef.set(
                        mapOf(
                            "userId" to uid,
                            "secretCardNumber" to number,
                            "cvv" to CardCryptoUtils.generateCvv(),
                            "expiry" to CardCryptoUtils.generateExpiry(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(existingWallet)
            }

            val secretNumber = CardCryptoUtils.generateSecretCardNumber()
            val last4 = secretNumber.takeLast(4)
            val cleanName = displayNameFallback.trim().take(40).ifBlank { "مستخدم ميدو" }
            val devFlag = isCurrentUserDeveloper()
            val avatarHex = CardCryptoUtils.randomAvatarColorHex()

            val batch = db.batch()
            batch.set(
                walletRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "cardLast4" to last4,
                    "avatarColorHex" to avatarHex,
                    "balance" to 0L,
                    "activeTheme" to "royal_blue",
                    "unlockedThemes" to listOf("royal_blue"),
                    "lastDailyClaimEpochDay" to 0L,
                    "lastSpinEpochDay" to 0L,
                    "developerBadge" to devFlag,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                privateCardRef,
                mapOf(
                    "userId" to uid,
                    "secretCardNumber" to secretNumber,
                    "cvv" to CardCryptoUtils.generateCvv(),
                    "expiry" to CardCryptoUtils.generateExpiry(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            ensureCardIndex(uid, secretNumber, last4); val created = walletRef.get().await().toObject(
                Wallet::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: error("تعذّر إنشاء المحفظة.")
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, walletRef.path)
            Result.failure(e)
        }
    }

    suspend fun getOwnerPrivateCard(): Result<PrivateCard> {
        var path = "wallets/unknown/private/card"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("wallets").document(uid)
                .collection("private").document("card")
            path = docRef.path
            val snap = docRef.get().await()
            val card = snap.toObject(
                PrivateCard::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("لم يتم العثور على بيانات الكرت السرية."))
            Result.success(card)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    // ---------- Atomic QR Card-to-Card Transfer ----------

    suspend fun fetchWalletPublic(targetUid: String): Result<Wallet> {
        val path = "wallets/$targetUid"
        return try {
            requireUserId()
            val snap = db.collection("wallets").document(targetUid).get().await()
            val wallet = snap.toObject(
                Wallet::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("المحفظة الممسوحة غير موجودة."))
            Result.success(wallet)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun transferByQr(
        recipientUid: String,
        amount: Long,
        note: String = "تحويل عبر QR"
    ): Result<Wallet> {
        var path = "transfers"
        return try {
            val senderUid = requireUserId()
            require(recipientUid.isNotBlank() && recipientUid != senderUid) {
                "لا يمكنك التحويل إلى نفس محفظتك."
            }
            require(amount in 1L..1_000_000L) {
                "المبلغ يجب أن يكون بين 1 و 1,000,000 MD COIN."
            }
            val cleanNote = note.trim().take(80)
            val txId = newSafeId("qr")
            path = "transfers/$txId"

            val senderRef = db.collection("wallets").document(senderUid)
            val recipientRef = db.collection("wallets").document(recipientUid)
            val transferRef = db.collection("transfers").document(txId)
            val senderTxRef = senderRef.collection("transactions").document(txId)
            val recipientTxRef = recipientRef.collection("transactions").document(txId)

            val recipientWallet = db.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                val recipientSnap = tx.get(recipientRef)
                val sender = senderSnap.toObject(Wallet::class.java)
                    ?: error("محفظتك غير مهيأة بعد.")
                val recipient = recipientSnap.toObject(Wallet::class.java)
                    ?: error("المحفظة المستقبلة غير موجودة.")

                if (sender.balance < amount) {
                    error("رصيدك غير كافٍ لإتمام هذا التحويل.")
                }

                val newSenderBalance = sender.balance - amount
                val newRecipientBalance = recipient.balance + amount

                tx.set(
                    transferRef,
                    mapOf(
                        "senderUid" to senderUid,
                        "senderName" to sender.displayName.take(40).ifBlank { "مستخدم ميدو" },
                        "recipientUid" to recipientUid,
                        "recipientName" to recipient.displayName.take(40).ifBlank { "مستخدم ميدو" },
                        "amount" to amount,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    senderRef,
                    mapOf(
                        "balance" to newSenderBalance,
                        "lastTransferTxId" to txId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    recipientRef,
                    mapOf(
                        "balance" to newRecipientBalance,
                        "lastReceiveTxId" to txId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    senderTxRef,
                    mapOf(
                        "ownerUid" to senderUid,
                        "counterpartyUid" to recipientUid,
                        "counterpartyName" to recipient.displayName.take(60),
                        "type" to "transfer_out",
                        "amount" to -amount,
                        "title" to "إرسال إلى ${recipient.displayName}".take(80),
                        "referenceId" to txId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    recipientTxRef,
                    mapOf(
                        "ownerUid" to recipientUid,
                        "counterpartyUid" to senderUid,
                        "counterpartyName" to sender.displayName.take(60),
                        "type" to "transfer_in",
                        "amount" to amount,
                        "title" to "استلام من ${sender.displayName}".take(80),
                        "referenceId" to txId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                recipient
            }.await()

            Result.success(recipientWallet)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------- Hard-to-Earn Rewards ----------

    suspend fun claimDailyReward(): Result<Long> {
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val configRef = db.collection("config").document("rewards")
            val txId = newSafeId("daily")
            val txRef = walletRef.collection("transactions").document(txId)
            path = walletRef.path

            val today = CardCryptoUtils.currentUtcEpochDay()

            val reward = db.runTransaction { tx ->
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")
                if (wallet.lastDailyClaimEpochDay >= today) {
                    error("استلمت مكافأة اليوم بالفعل، عد غداً!")
                }
                val configSnap = tx.get(configRef)
                val rewardAmount = if (configSnap.exists()) {
                    (configSnap.getLong("dailyRewardAmount") ?: 3L).coerceIn(1L, 50L)
                } else 3L

                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to wallet.balance + rewardAmount,
                        "lastDailyClaimEpochDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to uid,
                        "counterpartyUid" to "",
                        "counterpartyName" to "ميدو",
                        "type" to "daily_reward",
                        "amount" to rewardAmount,
                        "title" to "المكافأة اليومية",
                        "referenceId" to "day_$today",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                rewardAmount
            }.await()

            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimSpinWheelReward(prizeAmount: Long): Result<Long> {
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val configRef = db.collection("config").document("rewards")
            val txId = newSafeId("spin")
            val txRef = walletRef.collection("transactions").document(txId)
            path = walletRef.path

            val today = CardCryptoUtils.currentUtcEpochDay()

            val awarded = db.runTransaction { tx ->
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")
                if (wallet.lastSpinEpochDay >= today) {
                    error("استخدمت عجلة الحظ اليوم بالفعل، عد غداً!")
                }
                val configSnap = tx.get(configRef)
                val maxSpin = if (configSnap.exists()) {
                    (configSnap.getLong("maxSpinReward") ?: 5L).coerceIn(1L, 50L)
                } else 5L

                val safePrize = prizeAmount.coerceIn(0L, maxSpin)

                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to wallet.balance + safePrize,
                        "lastSpinEpochDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to uid,
                        "counterpartyUid" to "",
                        "counterpartyName" to "عجلة الحظ",
                        "type" to "spin_wheel",
                        "amount" to safePrize,
                        "title" to if (safePrize > 0L) "ربح من عجلة الحظ" else "حظ أوفر في عجلة الحظ",
                        "referenceId" to "spin_$today",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                safePrize
            }.await()

            Result.success(awarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimMiniGameReward(rewardAmount: Long, score: Int): Result<Long> {
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val txId = newSafeId("game")
            val txRef = walletRef.collection("transactions").document(txId)
            path = walletRef.path

            val today = CardCryptoUtils.currentUtcEpochDay()
            val safeReward = rewardAmount.coerceIn(1L, 5L)

            val awarded = db.runTransaction { tx ->
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")
                if (wallet.lastMiniGameEpochDay >= today) {
                    error("استلمت مكافأة الميني قايم اليوم بالفعل، عد غداً!")
                }

                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to wallet.balance + safeReward,
                        "lastMiniGameEpochDay" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to uid,
                        "counterpartyUid" to "",
                        "counterpartyName" to "صيد العملات",
                        "type" to "mini_game",
                        "amount" to safeReward,
                        "title" to "مكافأة الميني قايم (نقاط: $score)",
                        "referenceId" to "minigame_$today",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                safeReward
            }.await()

            Result.success(awarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemGiftCode(rawCode: String): Result<Long> {
        val code = CardCryptoUtils.normalizeGiftCode(rawCode)
        if (code.length !in 4..32) {
            return Result.failure(IllegalArgumentException("أدخل كود هدية صحيح (4 إلى 32 حرف/رقم)."))
        }
        var path = "giftCodes/$code"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val codeRef = db.collection("giftCodes").document(code)
            val redemptionRef = codeRef.collection("redemptions").document(uid)
            val txId = newSafeId("gift")
            val txRef = walletRef.collection("transactions").document(txId)
            path = codeRef.path

            val reward = db.runTransaction { tx ->
                val codeSnap = tx.get(codeRef)
                if (!codeSnap.exists()) {
                    error("كود الهدية غير موجود.")
                }
                val gift = codeSnap.toObject(GiftCode::class.java)
                    ?: error("كود الهدية غير صالح.")
                if (!gift.active) {
                    error("هذا الكود متوقف حالياً.")
                }
                if (gift.usedCount >= gift.maxUses) {
                    error("انتهت جميع استخدامات هذا الكود.")
                }
                val redemptionSnap = tx.get(redemptionRef)
                if (redemptionSnap.exists()) {
                    error("لقد استخدمت هذا الكود من قبل (مرة واحدة لكل حساب).")
                }
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")

                tx.set(
                    redemptionRef,
                    mapOf(
                        "userId" to uid,
                        "code" to code,
                        "rewardAmount" to gift.rewardAmount,
                        "redeemedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    codeRef,
                    mapOf(
                        "usedCount" to gift.usedCount + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to wallet.balance + gift.rewardAmount,
                        "lastGiftCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to uid,
                        "counterpartyUid" to "",
                        "counterpartyName" to code,
                        "type" to "gift_code",
                        "amount" to gift.rewardAmount,
                        "title" to "كود هدية: $code".take(80),
                        "referenceId" to code,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                gift.rewardAmount
            }.await()

            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------- Card Themes ----------

    suspend fun equipTheme(themeId: String): Result<Unit> {
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            path = walletRef.path
            walletRef.update(
                mapOf(
                    "activeTheme" to themeId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        avatarColorHex: String,
        avatarImageBase64: String? = null
    ): Result<Unit> {
        val cleanName = displayName.trim().take(40)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("يرجى إدخال اسم حساب صالح."))
        }
        val cleanColor = if (avatarColorHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
            avatarColorHex
        } else {
            "#0EA5E9"
        }
        if (avatarImageBase64 != null && avatarImageBase64.length > 32_000) {
            return Result.failure(IllegalArgumentException("حجم الصورة كبير جداً، اختر صورة أصغر."))
        }
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            path = walletRef.path
            val payload = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "avatarColorHex" to cleanColor,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarImageBase64 != null) {
                payload["avatarImageBase64"] = avatarImageBase64
            }
            walletRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockAndEquipTheme(themeId: String): Result<Unit> {
        val theme = CardThemeCatalog.byId(themeId)
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val txId = newSafeId("theme")
            val txRef = walletRef.collection("transactions").document(txId)
            path = walletRef.path

            db.runTransaction { tx ->
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")
                if (themeId in wallet.unlockedThemes) {
                    error("هذا الثيم مفتوح بالفعل.")
                }
                if (wallet.balance < theme.priceMc) {
                    error("تحتاج ${theme.priceMc} MD COIN لفتح ثيم «${theme.titleAr}».")
                }
                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to wallet.balance - theme.priceMc,
                        "unlockedThemes" to (wallet.unlockedThemes + themeId),
                        "activeTheme" to themeId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to uid,
                        "counterpartyUid" to "",
                        "counterpartyName" to "متجر الثيمات",
                        "type" to "theme_unlock",
                        "amount" to -theme.priceMc,
                        "title" to "فتح ثيم: ${theme.titleAr}".take(80),
                        "referenceId" to themeId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------- Virtual MD COIN Trading ----------

    suspend fun openTrade(
        direction: String,
        stake: Long,
        entryPrice: Double,
        durationSec: Long
    ): Result<TradePosition> {
        val dir = if (direction == "sell") "sell" else "buy"
        if (stake !in 1L..100_000L) {
            return Result.failure(IllegalArgumentException("مبلغ الصفقة يجب أن يكون بين 1 و 100,000 MD COIN."))
        }
        if (durationSec !in setOf(10L, 20L, 30L, 60L)) {
            return Result.failure(IllegalArgumentException("اختر مدة صالحة (10 أو 20 أو 30 أو 60 ثانية)."))
        }
        val safeEntry = entryPrice.coerceIn(0.01, 999_999.0)
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val tradeId = newSafeId("trd")
            val tradeRef = walletRef.collection("trades").document(tradeId)
            val txId = newSafeId("trdx")
            val txRef = walletRef.collection("transactions").document(txId)
            path = tradeRef.path

            val label = if (dir == "buy") "شراء" else "بيع"
            val opened = db.runTransaction { tx ->
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")
                if (wallet.balance < stake) {
                    error("رصيدك غير كافٍ لفتح هذه الصفقة.")
                }

                tx.set(
                    tradeRef,
                    mapOf(
                        "ownerUid" to uid,
                        "direction" to dir,
                        "stake" to stake,
                        "entryPrice" to safeEntry,
                        "durationSec" to durationSec,
                        "status" to "open",
                        "payout" to 0L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to wallet.balance - stake,
                        "lastTradeId" to tradeId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to uid,
                        "counterpartyUid" to "",
                        "counterpartyName" to "منصة التداول",
                        "type" to "trade_stake",
                        "amount" to -stake,
                        "title" to "فتح صفقة $label (${durationSec}ث)".take(80),
                        "referenceId" to tradeId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                TradePosition(
                    id = tradeId,
                    ownerUid = uid,
                    direction = dir,
                    stake = stake,
                    entryPrice = safeEntry,
                    durationSec = durationSec,
                    status = "open",
                    payout = 0L
                )
            }.await()

            Result.success(opened)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun settleTrade(
        tradeId: String,
        exitPrice: Double
    ): Result<TradePosition> {
        val safeExit = exitPrice.coerceIn(0.01, 999_999.0)
        var path = "wallets"
        return try {
            val uid = requireUserId()
            val walletRef = db.collection("wallets").document(uid)
            val tradeRef = walletRef.collection("trades").document(tradeId)
            val txId = newSafeId("trds")
            val txRef = walletRef.collection("transactions").document(txId)
            path = tradeRef.path

            val settled = db.runTransaction { tx ->
                val tradeSnap = tx.get(tradeRef)
                val trade = tradeSnap.toObject(TradePosition::class.java)
                    ?: error("لم يتم العثور على الصفقة.")
                if (trade.status != "open") {
                    return@runTransaction trade
                }
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير جاهزة.")

                val diff = safeExit - trade.entryPrice
                val status = when {
                    kotlin.math.abs(diff) < 0.0001 -> "tie"
                    trade.direction == "buy" && diff > 0.0 -> "won"
                    trade.direction == "sell" && diff < 0.0 -> "won"
                    else -> "lost"
                }
                val payout = when (status) {
                    "won" -> trade.stake * 2L
                    "tie" -> trade.stake
                    else -> 0L
                }
                val label = if (trade.direction == "buy") "شراء" else "بيع"

                tx.update(
                    tradeRef,
                    mapOf(
                        "status" to status,
                        "exitPrice" to safeExit,
                        "payout" to payout,
                        "settledAt" to FieldValue.serverTimestamp()
                    )
                )

                if (payout > 0L) {
                    tx.update(
                        walletRef,
                        mapOf(
                            "balance" to wallet.balance + payout,
                            "lastSettledTradeId" to tradeId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "ownerUid" to uid,
                            "counterpartyUid" to "",
                            "counterpartyName" to "منصة التداول",
                            "type" to if (status == "won") "trade_win" else "trade_refund",
                            "amount" to payout,
                            "title" to if (status == "won") {
                                "ربح صفقة $label (×2)".take(80)
                            } else {
                                "استرجاع صفقة $label (تعادل)".take(80)
                            },
                            "referenceId" to tradeId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                trade.copy(
                    status = status,
                    exitPrice = safeExit,
                    payout = payout
                )
            }.await()

            Result.success(settled)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------- Server-Verified Developer Controls ----------

    suspend fun developerAdjustBalance(
        targetUid: String,
        delta: Long,
        reason: String
    ): Result<Long> {
        val path = "wallets/$targetUid"
        return try {
            val devUid = requireUserId()
            require(delta != 0L) { "قيمة التعديل يجب ألا تكون صفراً." }
            val walletRef = db.collection("wallets").document(targetUid)
            val txId = newSafeId("dev")
            val txRef = walletRef.collection("transactions").document(txId)
            val safeReason = reason.trim().take(60).ifBlank {
                if (delta > 0) "إضافة من المطور" else "خصم من المطور"
            }

            val updatedBalance = db.runTransaction { tx ->
                val wallet = tx.get(walletRef).toObject(Wallet::class.java)
                    ?: error("المحفظة غير موجودة.")
                val newBal = (wallet.balance + delta).coerceAtLeast(0L)
                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to newBal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "ownerUid" to targetUid,
                        "counterpartyUid" to devUid,
                        "counterpartyName" to "المطور",
                        "type" to "dev_adjust",
                        "amount" to delta,
                        "title" to safeReason.take(80),
                        "referenceId" to txId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                newBal
            }.await()

            Result.success(updatedBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun developerCreateGiftCode(
        rawCode: String,
        rewardAmount: Long,
        maxUses: Long,
        description: String
    ): Result<Unit> {
        val code = CardCryptoUtils.normalizeGiftCode(rawCode)
        if (code.length !in 4..32) {
            return Result.failure(IllegalArgumentException("الكود يجب أن يكون 4 إلى 32 حرف إنجليزي أو رقم."))
        }
        val path = "giftCodes/$code"
        return try {
            val devUid = requireUserId()
            require(rewardAmount in 1L..5000L) { "المكافأة يجب أن تكون بين 1 و 5000 MD COIN." }
            require(maxUses in 1L..100000L) { "عدد الاستخدامات يجب أن يكون بين 1 و 100,000." }
            val ref = db.collection("giftCodes").document(code)
            if (ref.get().await().exists()) {
                return Result.failure(IllegalStateException("هذا الكود موجود بالفعل."))
            }
            ref.set(
                mapOf(
                    "code" to code,
                    "rewardAmount" to rewardAmount,
                    "maxUses" to maxUses,
                    "usedCount" to 0L,
                    "active" to true,
                    "description" to description.trim().take(80),
                    "createdBy" to devUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun developerToggleGiftCode(code: String, active: Boolean): Result<Unit> {
        val path = "giftCodes/$code"
        return try {
            requireUserId()
            db.collection("giftCodes").document(code).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun developerDeleteGiftCode(code: String): Result<Unit> {
        val path = "giftCodes/$code"
        return try {
            requireUserId()
            db.collection("giftCodes").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun developerUpdateRewardsConfig(
        dailyRewardAmount: Long,
        maxSpinReward: Long,
        spinCooldownEnabled: Boolean
    ): Result<Unit> {
        val path = "config/rewards"
        return try {
            val devUid = requireUserId()
            require(dailyRewardAmount in 1L..50L) { "المكافأة اليومية بين 1 و 50 MD COIN." }
            require(maxSpinReward in 1L..50L) { "أقصى ربح للعجلة بين 1 و 50 MD COIN." }
            db.collection("config").document("rewards").set(
                mapOf(
                    "dailyRewardAmount" to dailyRewardAmount,
                    "maxSpinReward" to maxSpinReward,
                    "spinCooldownEnabled" to spinCooldownEnabled,
                    "updatedBy" to devUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEVELOPER_EMAIL = "mido11mb@gmail.com"
    }
}
