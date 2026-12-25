package com.example.ui.viewmodel


import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CelebrationEvent
import com.example.data.model.GiftCode
import com.example.data.model.PrivateCard
import com.example.data.model.QrPayPayload
import com.example.data.model.RewardsConfig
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
