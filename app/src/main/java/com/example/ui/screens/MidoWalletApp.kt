package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutGoogle
import com.example.data.model.UiState
import com.example.data.repository.WalletRepository
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.MidoSplashOverlay
import com.example.ui.viewmodel.WalletViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MidoDestination(
    val labelAr: String,
    val icon: ImageVector? = null
) {
    HOME("الرئيسية", Icons.Rounded.AccountBalanceWallet),
    SEND_QR("تحويل", Icons.Rounded.QrCodeScanner),
    TRADING("التداول", Icons.Rounded.ShowChart),
    REWARDS("المكافآت", Icons.Rounded.CardGiftcard),
    LEADERBOARD("الصدارة", Icons.Rounded.EmojiEvents),
    RECEIVE_QR("استلام QR"),
    THEMES("الثيمات"),
    SETTINGS("الإعدادات"),
    MINI_GAME("صيد العملات"),
    DEVELOPER("المطور")
}

private val primaryTabs = listOf(
    MidoDestination.HOME,
    MidoDestination.SEND_QR,
    MidoDestination.TRADING,
    MidoDestination.REWARDS,
    MidoDestination.LEADERBOARD
)

@Composable
fun MidoWalletApp(
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit
) {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedWalletShell(
                    user = user,
                    isDarkMode = isDarkMode,
                    onToggleTheme = onToggleTheme
                )
            }
        }

        // 2-second MIDO splash logo that dismisses immediately on tap
        MidoSplashOverlay(
            visible = showSplash,
            onDismiss = { showSplash = false }
        )
    }
}

@Composable
private fun AuthenticatedWalletShell(
    user: FirebaseUser,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val isDevVerified = user.isEmailVerified && user.email == WalletRepository.DEVELOPER_EMAIL

    val viewModel: WalletViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                WalletViewModel(
                    repository = WalletRepository(db),
                    currentUserId = user.uid,
                    displayNameFallback = user.displayName ?: user.email?.substringBefore("@") ?: "مستخدم ميدو",
                    userEmail = user.email ?: "",
                    isDeveloperVerified = isDevVerified
                )
            }
        }
    )

    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val rewardsConfig by viewModel.rewardsConfigState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val tradesState by viewModel.tradesState.collectAsStateWithLifecycle()
    val giftCodesState by viewModel.developerGiftCodesState.collectAsStateWithLifecycle()
    val privateCard by viewModel.privateCard.collectAsStateWithLifecycle()
    val cardRevealed by viewModel.cardDetailsRevealed.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val scannedRecipient by viewModel.scannedRecipient.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(MidoDestination.HOME) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Return to HOME on back from secondary destinations
    if (currentDestination != MidoDestination.HOME) {
        BackHandler {
            if (currentDestination == MidoDestination.SEND_QR && scannedRecipient != null) {
                viewModel.clearScannedRecipient()
            } else {
                currentDestination = MidoDestination.HOME
            }
        }
    }

    val currentWallet = (walletState as? UiState.Success)?.data
    val showChromeNav = currentDestination in primaryTabs

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showChromeNav && !useRail) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            primaryTabs.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        dest.icon?.let {
                                            Icon(it, contentDescription = dest.labelAr)
                                        }
                                    },
                                    label = { Text(dest.labelAr) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChromeNav && useRail) {
                        NavigationRail {
                            primaryTabs.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        dest.icon?.let {
                                            Icon(it, contentDescription = dest.labelAr)
                                        }
                                    },
                                    label = { Text(dest.labelAr) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxSize()
                        ) {
                            Crossfade(
                                targetState = currentDestination,
                                label = "destination_fade"
                            ) { dest ->
                                when (dest) {
                                    MidoDestination.HOME -> HomeScreen(
                                        walletState = walletState,
                                        transactionsState = transactionsState,
                                        privateCard = privateCard,
                                        cardRevealed = cardRevealed,
                                        isDeveloperVerified = isDevVerified,
                                        isDarkMode = isDarkMode,
                                        onToggleTheme = onToggleTheme,
                                        onSignOut = {
                                            viewModel.hideCardDetails()
                                            signOutGoogle(credentialManager, scope)
                                        },
                                        onToggleRevealCard = viewModel::toggleRevealCardDetails,
                                        onCardNumberCopied = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("تم نسخ رقم الكرت السري.")
                                            }
                                        },
                                        onOpenSendQr = { currentDestination = MidoDestination.SEND_QR },
                                        onOpenReceiveQr = { currentDestination = MidoDestination.RECEIVE_QR },
                                        onOpenRewards = { currentDestination = MidoDestination.REWARDS },
                                        onOpenThemes = { currentDestination = MidoDestination.THEMES },
                                        onOpenLeaderboard = { currentDestination = MidoDestination.LEADERBOARD },
                                        onOpenSettings = { currentDestination = MidoDestination.SETTINGS },
                                        onOpenDeveloperPanel = {
                                            if (isDevVerified) currentDestination = MidoDestination.DEVELOPER
                                        }
                                    )

                                    MidoDestination.RECEIVE_QR -> ReceiveQrScreen(
                                        wallet = currentWallet,
                                        onBack = { currentDestination = MidoDestination.HOME }
                                    )

                                    MidoDestination.SEND_QR -> QrSendFlowScreen(
                                        myBalance = currentWallet?.balance ?: 0L,
                                        scannedRecipient = scannedRecipient,
                                        isBusy = isBusy,
                                        onBack = { currentDestination = MidoDestination.HOME },
                                        onQrDecoded = viewModel::setScannedRecipient,
                                        onInvalidQr = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("رمز QR غير صالح لمحفظة ميدو.")
                                            }
                                        },
                                        onClearRecipient = viewModel::clearScannedRecipient,
                                        onConfirmTransfer = { amount, note ->
                                            viewModel.executeQrTransfer(amount, note) {
                                                currentDestination = MidoDestination.HOME
                                            }
                                        }
                                    )

                                    MidoDestination.TRADING -> TradingScreen(
                                        wallet = currentWallet,
                                        tradesState = tradesState,
                                        isBusy = isBusy,
                                        onOpenTrade = { direction, stake, entryPrice, durationSec, onOpened ->
                                            viewModel.openTrade(
                                                direction = direction,
                                                stake = stake,
                                                entryPrice = entryPrice,
                                                durationSec = durationSec,
                                                onOpened = onOpened
                                            )
                                        },
                                        onSettleTrade = { tradeId, exitPrice, onSettled ->
                                            viewModel.settleTrade(tradeId, exitPrice, onSettled)
                                        }
                                    )

                                    MidoDestination.REWARDS -> RewardsScreen(
                                        wallet = currentWallet,
                                        config = rewardsConfig,
                                        isBusy = isBusy,
                                        onClaimDailyReward = { viewModel.claimDailyReward() },
                                        onClaimSpinReward = { prize -> viewModel.claimSpinWheel(prize) },
                                        onOpenMiniGame = { currentDestination = MidoDestination.MINI_GAME },
                                        onRedeemGiftCode = { code, onOk ->
                                            viewModel.redeemGiftCode(code) { onOk() }
                                        }
                                    )

                                    MidoDestination.MINI_GAME -> MiniGameScreen(
                                        wallet = currentWallet,
                                        isBusy = isBusy,
                                        onBack = { currentDestination = MidoDestination.REWARDS },
                                        onClaimReward = { reward, score, onOk ->
                                            viewModel.claimMiniGameReward(reward, score) {
                                                onOk(it)
                                            }
                                        }
                                    )

                                    MidoDestination.LEADERBOARD -> LeaderboardScreen(
                                        leaderboardState = leaderboardState,
                                        currentUserId = user.uid
                                    )

                                    MidoDestination.THEMES -> ThemesStoreScreen(
                                        wallet = currentWallet,
                                        isBusy = isBusy,
                                        onBack = { currentDestination = MidoDestination.HOME },
                                        onUnlockTheme = viewModel::unlockTheme,
                                        onEquipTheme = viewModel::equipTheme
                                    )

                                    MidoDestination.SETTINGS -> SettingsScreen(
                                        wallet = currentWallet,
                                        userEmail = user.email ?: "",
                                        isDarkMode = isDarkMode,
                                        isBusy = isBusy,
                                        onBack = { currentDestination = MidoDestination.HOME },
                                        onToggleTheme = onToggleTheme,
                                        onOpenThemes = { currentDestination = MidoDestination.THEMES },
                                        onSaveProfile = { name, colorHex, avatarBase64 ->
                                            viewModel.updateProfile(name, colorHex, avatarBase64)
                                        },
                                        onSignOut = {
                                            viewModel.hideCardDetails()
                                            signOutGoogle(credentialManager, scope)
                                        },
                                        onPhotoError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )

                                    MidoDestination.DEVELOPER -> {
                                        if (isDevVerified) {
                                            DeveloperPanelScreen(
                                                leaderboardState = leaderboardState,
                                                giftCodesState = giftCodesState,
                                                rewardsConfig = rewardsConfig,
                                                isBusy = isBusy,
                                                onBack = { currentDestination = MidoDestination.HOME },
                                                onAdjustBalance = viewModel::developerAdjustBalance,
                                                onCreateGiftCode = viewModel::developerCreateGiftCode,
                                                onToggleGiftCode = viewModel::developerToggleGiftCode,
                                                onDeleteGiftCode = viewModel::developerDeleteGiftCode,
                                                onUpdateConfig = viewModel::developerUpdateRewardsConfig
                                            )
                                        } else {
                                            currentDestination = MidoDestination.HOME
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen celebratory «صحّا!» overlay
        CelebrationOverlay(
            event = celebration,
            onDismiss = viewModel::dismissCelebration
        )
    }
}
