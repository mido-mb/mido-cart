package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CelebrationEvent
import com.example.data.model.GiftCode
import com.example.data.model.PrivateCard
import com.example.data.model.QrPayPayload
import com.example.data.model.RewardsConfig
import com.example.data.model.TradePosition
import com.example.data.model.UiState
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.data.repository.WalletRepository
import com.example.data.util.CardCryptoUtils
import com.example.data.util.friendlyArabicError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WalletViewModel(
    private val repository: WalletRepository,
    val currentUserId: String,
    private val displayNameFallback: String,
    val userEmail: String,
    val isDeveloperVerified: Boolean
) : ViewModel() {

    val walletState: StateFlow<UiState<Wallet?>> = repository.observeWallet(currentUserId)
        .map<Wallet?, UiState<Wallet?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrRethrow(error)
            Log.w(TAG, "Error observing wallet", root)
            emit(UiState.Error(friendlyArabicError(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing transactions", root)
                emit(UiState.Error(friendlyArabicError(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val rewardsConfigState: StateFlow<RewardsConfig> =
        repository.observeRewardsConfig(currentUserId)
            .catch { error ->
                unwrapFirestoreErrorOrRethrow(error)
                emit(RewardsConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = RewardsConfig()
            )

    val leaderboardState: StateFlow<UiState<List<Wallet>>> =
        repository.observeLeaderboard(currentUserId)
            .map<List<Wallet>, UiState<List<Wallet>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing leaderboard", root)
                emit(UiState.Error(friendlyArabicError(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val tradesState: StateFlow<UiState<List<TradePosition>>> =
        repository.observeTrades(currentUserId)
            .map<List<TradePosition>, UiState<List<TradePosition>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing trades", root)
                emit(UiState.Error(friendlyArabicError(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val developerGiftCodesState: StateFlow<UiState<List<GiftCode>>> =
        if (isDeveloperVerified) {
            repository.observeAllGiftCodesForDeveloper(currentUserId)
                .map<List<GiftCode>, UiState<List<GiftCode>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreErrorOrRethrow(error)
                    emit(UiState.Error(friendlyArabicError(root)))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow<UiState<List<GiftCode>>>(UiState.Success(emptyList())).asStateFlow()
        }

    private val _privateCard = MutableStateFlow<PrivateCard?>(null)
    val privateCard: StateFlow<PrivateCard?> = _privateCard.asStateFlow()

    private val _cardDetailsRevealed = MutableStateFlow(false)
    val cardDetailsRevealed: StateFlow<Boolean> = _cardDetailsRevealed.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _scannedRecipient = MutableStateFlow<QrPayPayload?>(null)
    val scannedRecipient: StateFlow<QrPayPayload?> = _scannedRecipient.asStateFlow()

    private val _celebration = MutableStateFlow<CelebrationEvent?>(null)
    val celebration: StateFlow<CelebrationEvent?> = _celebration.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        initializeWallet()
    }

    fun initializeWallet() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.ensureWalletInitialized(displayNameFallback)
            _isBusy.value = false
            result.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun toggleRevealCardDetails() {
        val next = !_cardDetailsRevealed.value
        if (!next) {
            _cardDetailsRevealed.value = false
            return
        }
        if (_privateCard.value != null) {
            _cardDetailsRevealed.value = true
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.getOwnerPrivateCard()
            _isBusy.value = false
            result.onSuccess { card ->
                _privateCard.value = card
                _cardDetailsRevealed.value = true
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun hideCardDetails() {
        _cardDetailsRevealed.value = false
    }

    fun setScannedRecipient(payload: QrPayPayload) {
        if (payload.recipientUid == currentUserId) {
            _messages.tryEmit("لا يمكنك مسح رمز QR الخاص بمحفظتك للتحويل لنفسك.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.fetchWalletPublic(payload.recipientUid)
            _isBusy.value = false
            result.onSuccess { wallet ->
                _scannedRecipient.value = QrPayPayload(
                    recipientUid = wallet.userId,
                    displayName = wallet.displayName,
                    cardLast4 = wallet.cardLast4
                )
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun clearScannedRecipient() {
        _scannedRecipient.value = null
    }

    fun executeQrTransfer(amount: Long, note: String = "تحويل عبر QR", onSuccess: () -> Unit = {}) {
        val target = _scannedRecipient.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.transferByQr(target.recipientUid, amount, note)
            _isBusy.value = false
            result.onSuccess { recipient ->
                _scannedRecipient.value = null
                _celebration.value = CelebrationEvent(
                    titleAr = "صحّا!",
                    subtitleAr = "تم إرسال المبلغ إلى ${recipient.displayName} بنجاح",
                    amountText = "${CardCryptoUtils.formatMc(amount)} MD COIN",
                    isGold = true
                )
                onSuccess()
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun claimDailyReward(onClaimed: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimDailyReward()
            _isBusy.value = false
            result.onSuccess { amount ->
                _messages.tryEmit("مبروك! حصلت على +$amount MD COIN من المكافأة اليومية.")
                onClaimed(amount)
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun claimSpinWheel(prizeAmount: Long, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimSpinWheelReward(prizeAmount)
            _isBusy.value = false
            result.onSuccess { awarded ->
                if (awarded > 0L) {
                    _messages.tryEmit("ربحت +$awarded MD COIN من عجلة الحظ!")
                } else {
                    _messages.tryEmit("حظ أوفر غداً! هذه المرة 0 MD COIN.")
                }
                onDone(awarded)
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun claimMiniGameReward(rewardAmount: Long, score: Int, onClaimed: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimMiniGameReward(rewardAmount, score)
            _isBusy.value = false
            result.onSuccess { awarded ->
                _celebration.value = CelebrationEvent(
                    titleAr = "برافو!",
                    subtitleAr = "فزت بمكافأة الميني قايم (نقاطك: $score)",
                    amountText = "+$awarded MD COIN",
                    isGold = awarded >= 4L
                )
                onClaimed(awarded)
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun redeemGiftCode(code: String, onSuccess: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.redeemGiftCode(code)
            _isBusy.value = false
            result.onSuccess { amount ->
                _celebration.value = CelebrationEvent(
                    titleAr = "صحّا!",
                    subtitleAr = "تم تفعيل كود الهدية وإضافة الرصيد",
                    amountText = "+${CardCryptoUtils.formatMc(amount)} MD COIN",
                    isGold = false
                )
                onSuccess(amount)
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun equipTheme(themeId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.equipTheme(themeId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم تفعيل شكل الكرت الجديد.")
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun updateProfile(
        displayName: String,
        avatarColorHex: String,
        avatarImageBase64: String? = null,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfile(displayName, avatarColorHex, avatarImageBase64)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم حفظ تعديلات الحساب والصورة الشخصية بنجاح.")
                onSaved()
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun unlockTheme(themeId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.unlockAndEquipTheme(themeId)
            _isBusy.value = false
            result.onSuccess {
                _celebration.value = CelebrationEvent(
                    titleAr = "صحّا!",
                    subtitleAr = "تم فتح ثيم الكرت وتفعيله على محفظتك",
                    amountText = "ثيم جديد ✓",
                    isGold = themeId == "mido_gold"
                )
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    // ---------- Virtual MD COIN Trading ----------

    fun openTrade(
        direction: String,
        stake: Long,
        entryPrice: Double,
        durationSec: Long,
        onOpened: (TradePosition) -> Unit,
        onFailed: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.openTrade(direction, stake, entryPrice, durationSec)
            _isBusy.value = false
            result.onSuccess { trade ->
                onOpened(trade)
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
                onFailed()
            }
        }
    }

    fun settleTrade(
        tradeId: String,
        exitPrice: Double,
        onSettled: (TradePosition) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.settleTrade(tradeId, exitPrice)
            result.onSuccess { settled ->
                when (settled.status) {
                    "won" -> _celebration.value = CelebrationEvent(
                        titleAr = "صحّا! ربحت",
                        subtitleAr = "توقّعك كان صائباً — تمت مضاعفة الصفقة ×2",
                        amountText = "+${CardCryptoUtils.formatMc(settled.payout)} MD COIN",
                        isGold = true
                    )
                    "tie" -> _messages.tryEmit("انتهت الصفقة بالتعادل — تم استرجاع ${CardCryptoUtils.formatMc(settled.payout)} MD COIN.")
                    else -> _messages.tryEmit("للأسف انتهت الصفقة بخسارة ${CardCryptoUtils.formatMc(settled.stake)} MD COIN.")
                }
                onSettled(settled)
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    // ---------- Developer Actions ----------

    fun developerAdjustBalance(targetUid: String, delta: Long, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.developerAdjustBalance(targetUid, delta, reason)
            _isBusy.value = false
            result.onSuccess { newBal ->
                _messages.tryEmit("تم تحديث الرصيد بنجاح إلى ${CardCryptoUtils.formatMc(newBal)} MD COIN.")
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun developerCreateGiftCode(
        code: String,
        rewardAmount: Long,
        maxUses: Long,
        description: String,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.developerCreateGiftCode(code, rewardAmount, maxUses, description)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم إنشاء كود الهدية بنجاح.")
                onCreated()
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    fun developerToggleGiftCode(code: String, active: Boolean) {
        viewModelScope.launch {
            val result = repository.developerToggleGiftCode(code, active)
            result.onFailure { error -> _messages.tryEmit(friendlyArabicError(error)) }
        }
    }

    fun developerDeleteGiftCode(code: String) {
        viewModelScope.launch {
            val result = repository.developerDeleteGiftCode(code)
            result.onSuccess { _messages.tryEmit("تم حذف الكود.") }
                .onFailure { error -> _messages.tryEmit(friendlyArabicError(error)) }
        }
    }

    fun developerUpdateRewardsConfig(
        dailyRewardAmount: Long,
        maxSpinReward: Long,
        spinCooldownEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.developerUpdateRewardsConfig(
                dailyRewardAmount,
                maxSpinReward,
                spinCooldownEnabled
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم حفظ إعدادات المكافأة اليومية والعجلة.")
            }.onFailure { error ->
                _messages.tryEmit(friendlyArabicError(error))
            }
        }
    }

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable): Throwable {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        return fsError ?: error
    }

    private companion object {
        const val TAG = "WalletVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
