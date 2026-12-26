package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PrivateCard
import com.example.data.model.UiState
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.data.util.CardCryptoUtils
import com.example.ui.components.AnimatedBalanceText
import com.example.ui.components.MidoCoin3D
import com.example.ui.components.MidoWalletCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoErrorRed
import com.example.ui.theme.MidoGoldDeep
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSkyLight
import com.example.ui.theme.MidoSuccessGreen
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    walletState: UiState<Wallet?>,
    transactionsState: UiState<List<WalletTransaction>>,
    privateCard: PrivateCard?,
    cardRevealed: Boolean,
    isDeveloperVerified: Boolean,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    onToggleRevealCard: () -> Unit,
    onCardNumberCopied: () -> Unit,
    onOpenSendQr: () -> Unit,
    onOpenReceiveQr: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDeveloperPanel: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Greeting Header with User Avatar & Settings Button
        item {
            val wallet = (walletState as? UiState.Success)?.data
            val userName = wallet?.displayName ?: "صديقنا"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSettings)
                        .padding(end = 6.dp)
                ) {
                    UserAvatar(
                        displayName = userName,
                        avatarColorHex = wallet?.avatarColorHex ?: "#0EA5E9",
                        avatarImageBase64 = wallet?.avatarImageBase64 ?: "",
                        size = 46.dp,
                        borderWidth = 2.dp,
                        borderColor = MidoSkyBlue.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "أهلاً، ${userName.split(" ").firstOrNull() ?: userName}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            if (isDeveloperVerified) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MidoGoldDeep.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = "حساب المطور",
                                            tint = MidoGoldDeep,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "المطور",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MidoGoldDeep
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "محفظة ميدو الرقمية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "إعدادات الحساب",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("home_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "تغيير المظهر",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // 2. Balance Counter AT THE TOP (explicitly requested by user!)
        item {
            val balance = (walletState as? UiState.Success)?.data?.balance ?: 0L
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MidoCoin3D(size = 30.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "رصيد عملات MD COIN",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (walletState is UiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(vertical = 10.dp)
                                .size(30.dp),
                            strokeWidth = 3.dp
                        )
                    } else {
                        AnimatedBalanceText(
                            balance = balance,
                            fontSizeSp = 40f,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3. Interactive Shimmering Wallet Card with Hidden Secret Number + «إظهار»
        item {
            val wallet = (walletState as? UiState.Success)?.data
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MidoWalletCard(
                    holderName = wallet?.displayName ?: "محفظة ميدو",
                    cardLast4 = wallet?.cardLast4 ?: "0000",
                    themeId = wallet?.activeTheme ?: "royal_blue",
                    revealed = cardRevealed,
                    privateCard = privateCard,
                    onToggleReveal = onToggleRevealCard,
                    onCopied = onCardNumberCopied
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "حماية",
                        tint = MidoSkyBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "رقم الكرت سري ومخصّص لصاحبه فقط • التحويل عبر QR فقط",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 4. Circular Quick Action Dock (modeled directly after video 00:00!)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickCircleAction(
                    icon = Icons.Rounded.QrCodeScanner,
                    label = "إرسال QR",
                    containerColor = MidoDeepBlue,
                    iconTint = Color.White,
                    testTag = "quick_send_qr",
                    onClick = onOpenSendQr
                )
                QuickCircleAction(
                    icon = Icons.Rounded.QrCode2,
                    label = "استلام QR",
                    containerColor = MidoSkyBlue,
                    iconTint = Color.White,
                    testTag = "quick_receive_qr",
                    onClick = onOpenReceiveQr
                )
                QuickCircleAction(
                    icon = Icons.Rounded.CardGiftcard,
                    label = "المكافآت",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.primary,
                    testTag = "quick_rewards",
                    onClick = onOpenRewards
                )
                QuickCircleAction(
                    icon = Icons.Rounded.Palette,
                    label = "الثيمات",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.primary,
                    testTag = "quick_themes",
                    onClick = onOpenThemes
                )
            }
        }

        // Optional quick row for Leaderboard & Developer Panel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenLeaderboard)
                        .testTag("home_leaderboard_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MidoGoldDeep.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "الصدارة",
                                    tint = MidoGoldDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "أغنى المحافظ",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ترتيب الصدارة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isDeveloperVerified) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MidoDeepBlue,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenDeveloperPanel)
                            .testTag("home_developer_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "لوحة المطور",
                                        tint = MidoSkyLight,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "لوحة المطور",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "عملات وأكواد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Transactions Section (matching video 00:00 bottom feed)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آخر العمليات",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (transactionsState is UiState.Success) {
                    Text(
                        text = "${transactionsState.data.size} عملية",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = transactionsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            is UiState.Success -> {
                val list = transactionsState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 30.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = "لا توجد عمليات",
                                    tint = MidoSkyBlue.copy(alpha = 0.65f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "لا توجد عمليات بعد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "ابدأ بجمع أول عملات MD COIN من المكافأة اليومية أو عجلة الحظ!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id.ifBlank { "${it.type}_${it.referenceId}_${it.title}" } }) { tx ->
                        TransactionRowCard(tx = tx)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickCircleAction(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            tonalElevation = 2.dp,
            modifier = Modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun TransactionRowCard(tx: WalletTransaction) {
    val isPositive = tx.amount >= 0L
    val accent = when (tx.type) {
        "transfer_in", "daily_reward", "mini_game", "gift_code", "trade_win" -> MidoSuccessGreen
        "spin_wheel" -> MidoGoldDeep
        "theme_unlock", "trade_refund" -> MidoSkyBlue
        "dev_adjust" -> MidoDeepBlue
        "trade_stake" -> MidoErrorRed
        else -> MidoErrorRed
    }
    val icon = when (tx.type) {
        "transfer_in" -> Icons.Rounded.SouthWest
        "transfer_out" -> Icons.AutoMirrored.Rounded.Send
        "daily_reward", "gift_code" -> Icons.Rounded.CardGiftcard
        "mini_game" -> Icons.Rounded.SportsEsports
        "spin_wheel" -> Icons.Rounded.Casino
        "theme_unlock" -> Icons.Rounded.Palette
        "dev_adjust" -> Icons.Rounded.AdminPanelSettings
        "trade_stake", "trade_win", "trade_refund" -> Icons.Rounded.ShowChart
        else -> Icons.AutoMirrored.Rounded.ArrowBack
    }
    val timeText = tx.createdAt?.toDate()?.let { date ->
        SimpleDateFormat("dd/MM HH:mm", Locale.US).format(date)
    } ?: SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date())

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tx.title,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = if (isPositive) "+${CardCryptoUtils.formatMc(tx.amount)} MD COIN"
                    else "${CardCryptoUtils.formatMc(tx.amount)} MD COIN",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isPositive) MidoSuccessGreen else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
