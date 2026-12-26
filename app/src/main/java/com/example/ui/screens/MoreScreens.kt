package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardThemeCatalog
import com.example.data.model.GiftCode
import com.example.data.model.RewardsConfig
import com.example.data.model.UiState
import com.example.data.model.Wallet
import com.example.data.util.CardCryptoUtils
import com.example.ui.components.MidoCoin3D
import com.example.ui.components.MidoWalletCard
import com.example.ui.components.StampedBadge
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.CardRarity
import com.example.ui.theme.MidoDeepBlue
import com.example.ui.theme.MidoErrorRed
import com.example.ui.theme.MidoGold
import com.example.ui.theme.MidoGoldDeep
import com.example.ui.theme.MidoSkyBlue
import com.example.ui.theme.MidoSuccessGreen
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Richest Wallets Leaderboard — shows only public wallet fields (NO secret card numbers, NO emails).
 */
@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<Wallet>>,
    currentUserId: String
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "صدارة أغنى المحافظ",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "أعلى 25 محفظة في رصيد عملات MD COIN (الأرقام السرية مخفية بالكامل)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = leaderboardState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            is UiState.Success -> {
                val wallets = leaderboardState.data
                if (wallets.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("لا توجد محافظ بعد.")
                        }
                    }
                } else {
                    itemsIndexed(wallets, key = { _, w -> w.userId }) { index, wallet ->
                        val rank = index + 1
                        val isMe = wallet.userId == currentUserId
                        val medalColor = when (rank) {
                            1 -> MidoGold
                            2 -> Color(0xFF94A3B8)
                            3 -> Color(0xFFCD7F32)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isMe) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            tonalElevation = if (rank <= 3) 3.dp else 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (rank == 1) Modifier.border(
                                        1.5.dp,
                                        MidoGold.copy(alpha = 0.8f),
                                        RoundedCornerShape(22.dp)
                                    ) else Modifier
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = medalColor,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (rank == 1) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEvents,
                                                contentDescription = "المركز الأول",
                                                tint = Color(0xFF451A03),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "$rank",
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = if (rank <= 3) Color.White
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.width(10.dp))

                                UserAvatar(
                                    displayName = wallet.displayName,
                                    avatarColorHex = wallet.avatarColorHex,
                                    avatarImageBase64 = wallet.avatarImageBase64,
                                    size = 38.dp,
                                    borderWidth = 1.5.dp,
                                    borderColor = medalColor.copy(alpha = 0.8f)
                                )

                                Spacer(Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = wallet.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isMe) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "(أنت)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MidoSkyBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = CardThemeCatalog.byId(wallet.activeTheme).titleAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MidoCoin3D(
                                        size = 22.dp,
                                        goldVariant = rank == 1,
                                        animateGleam = false
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${CardCryptoUtils.formatMc(wallet.balance)} MD COIN",
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private data class ThemeFilterChip(val key: String, val labelAr: String)

private val themeFilterChips = listOf(
    ThemeFilterChip("ALL", "الكل"),
    ThemeFilterChip("OWNED", "مملوكة"),
    ThemeFilterChip("CLASSIC", "أساسي"),
    ThemeFilterChip("RARE", "مميز"),
    ThemeFilterChip("EPIC", "فاخر"),
    ThemeFilterChip("ULTRA", "نادر جداً"),
    ThemeFilterChip("LEGENDARY", "أسطوري"),
    ThemeFilterChip("MYTHIC", "خرافي")
)

private fun formatShortPrice(price: Long): String = when {
    price >= 1_000_000L -> {
        val m = price / 1_000_000.0
        if (m == m.toLong().toDouble()) "${m.toLong()}M" else String.format(java.util.Locale.US, "%.1fM", m)
    }
    price >= 1_000L -> {
        val k = price / 1_000.0
        if (k == k.toLong().toDouble()) "${k.toLong()}K" else String.format(java.util.Locale.US, "%.1fK", k)
    }
    else -> price.toString()
}

private fun rarityForTierKey(tier: String): CardRarity = when (tier) {
    "RARE" -> CardRarity.RARE
    "EPIC" -> CardRarity.EPIC
    "ULTRA" -> CardRarity.ULTRA
    "LEGENDARY" -> CardRarity.LEGENDARY
    "MYTHIC" -> CardRarity.MYTHIC
    else -> CardRarity.CLASSIC
}

@Composable
fun ThemesStoreScreen(
    wallet: Wallet?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUnlockTheme: (String) -> Unit,
    onEquipTheme: (String) -> Unit
) {
    val balance = wallet?.balance ?: 0L
    val unlocked = wallet?.unlockedThemes ?: listOf("royal_blue")
    val active = wallet?.activeTheme ?: "royal_blue"

    var selectedFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var sortDescending by remember { mutableStateOf(false) }

    val filteredThemes = remember(selectedFilter, searchQuery, sortDescending, unlocked) {
        val q = searchQuery.trim()
        val base = CardThemeCatalog.all.filter { opt ->
            val matchFilter = when (selectedFilter) {
                "ALL" -> true
                "OWNED" -> opt.id in unlocked
                else -> opt.rarityTier == selectedFilter
            }
            val matchSearch = q.isEmpty() ||
                opt.titleAr.contains(q, ignoreCase = true) ||
                opt.subtitleAr.contains(q, ignoreCase = true) ||
                opt.priceMc.toString().contains(q)
            matchFilter && matchSearch
        }
        if (sortDescending) base.sortedByDescending { it.priceMc } else base.sortedBy { it.priceMc }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("themes_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text(
                            text = "متجر الثيمات",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${CardThemeCatalog.all.size} ثيم مميز • مملوك ${unlocked.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        MidoCoin3D(size = 18.dp, animateGleam = false)
                        Spacer(Modifier.width(5.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = CardCryptoUtils.formatMc(balance),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Search + Sort toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(30) },
                    placeholder = { Text("ابحث عن ثيم أو سعر...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("themes_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (sortDescending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { sortDescending = !sortDescending }
                        .testTag("themes_sort_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = if (sortDescending) "الأغلى أولاً" else "الأرخص أولاً",
                            tint = if (sortDescending) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Rarity filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(themeFilterChips, key = { it.key }) { chip ->
                    val selected = selectedFilter == chip.key
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedFilter = chip.key }
                            .testTag("theme_filter_${chip.key}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = chip.labelAr,
                                fontFamily = CairoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "النتائج: ${filteredThemes.size} ثيم • الترتيب: ${if (sortDescending) "الأغلى أولاً" else "الأرخص أولاً"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(filteredThemes, key = { it.id }) { option ->
            val isUnlocked = option.id in unlocked
            val isActive = option.id == active
            val canAfford = balance >= option.priceMc
            val rarity = rarityForTierKey(option.rarityTier)

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (rarity == CardRarity.MYTHIC || rarity == CardRarity.LEGENDARY) {
                            Modifier.border(
                                1.2.dp,
                                rarity.badgeColor.copy(alpha = 0.55f),
                                RoundedCornerShape(26.dp)
                            )
                        } else Modifier
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        MidoWalletCard(
                            holderName = wallet?.displayName ?: "محفظة ميدو",
                            cardLast4 = wallet?.cardLast4 ?: "4821",
                            themeId = option.id,
                            revealed = false,
                            privateCard = null,
                            showRevealButton = false,
                            isStorePreview = true
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = option.titleAr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = rarity.badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = rarity.labelAr,
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = rarity.badgeColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = option.subtitleAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            when {
                                isActive -> {
                                    Text(
                                        text = "مُفعَّل ✓",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MidoSuccessGreen
                                    )
                                }
                                isUnlocked -> {
                                    OutlinedButton(
                                        onClick = { onEquipTheme(option.id) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text("تفعيل", fontWeight = FontWeight.Bold)
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onUnlockTheme(option.id) },
                                        enabled = canAfford && !isBusy,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = if (option.priceMc >= 10_000L) {
                                                    "${formatShortPrice(option.priceMc)} MD"
                                                } else {
                                                    "${CardCryptoUtils.formatMc(option.priceMc)} MD"
                                                },
                                                fontFamily = SpaceGroteskFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (!isUnlocked && option.priceMc >= 10_000L) {
                            Spacer(Modifier.height(4.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "السعر الكامل: ${CardCryptoUtils.formatMc(option.priceMc)} MD COIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rarity.badgeColor
                                )
                            }
                        }
                    }

                    if (isActive) {
                        StampedBadge(
                            label = "مُفعَّل ✓",
                            color = MidoSuccessGreen,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(18.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

/**
 * Server-Verified Developer Control Panel.
 * Access is strictly enforced by Firestore Security Rules using verified Google email.
 */
@Composable
fun DeveloperPanelScreen(
    leaderboardState: UiState<List<Wallet>>,
    giftCodesState: UiState<List<GiftCode>>,
    rewardsConfig: RewardsConfig,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAdjustBalance: (targetUid: String, delta: Long, reason: String) -> Unit,
    onCreateGiftCode: (code: String, reward: Long, maxUses: Long, desc: String, onDone: () -> Unit) -> Unit,
    onToggleGiftCode: (code: String, active: Boolean) -> Unit,
    onDeleteGiftCode: (code: String) -> Unit,
    onUpdateConfig: (daily: Long, maxSpin: Long, cooldown: Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("العملات", "الأكواد", "المكافآت")

    var adjustingWallet by remember { mutableStateOf<Wallet?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("dev_panel_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = "صلاحية المطور",
                tint = MidoGoldDeep,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "لوحة تحكم المطور",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> DeveloperBalancesTab(
                walletsState = leaderboardState,
                onSelectWallet = { adjustingWallet = it }
            )
            1 -> DeveloperGiftCodesTab(
                giftCodesState = giftCodesState,
                isBusy = isBusy,
                onCreate = onCreateGiftCode,
                onToggle = onToggleGiftCode,
                onDelete = onDeleteGiftCode
            )
            2 -> DeveloperRewardsConfigTab(
                config = rewardsConfig,
                isBusy = isBusy,
                onSave = onUpdateConfig
            )
        }
    }

    if (adjustingWallet != null) {
        val target = adjustingWallet!!
        var amountStr by remember(target.userId) { mutableStateOf("5") }
        var reasonStr by remember(target.userId) { mutableStateOf("") }
        var isAdd by remember(target.userId) { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { adjustingWallet = null },
            title = { Text("تعديل رصيد ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "الرصيد الحالي: ${CardCryptoUtils.formatMc(target.balance)} MD COIN",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { isAdd = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAdd) MidoSuccessGreen else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isAdd) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة")
                        }
                        Button(
                            onClick = { isAdd = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isAdd) MidoErrorRed else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (!isAdd) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خصم")
                        }
                    }
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() }.take(7) },
                        label = { Text("الكمية (MD COIN)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonStr,
                        onValueChange = { reasonStr = it.take(50) },
                        label = { Text("السبب (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = amountStr.toLongOrNull() ?: 0L
                        if (qty > 0L) {
                            onAdjustBalance(
                                target.userId,
                                if (isAdd) qty else -qty,
                                reasonStr
                            )
                            adjustingWallet = null
                        }
                    }
                ) {
                    Text("تأكيد")
                }
            },
            dismissButton = {
                TextButton(onClick = { adjustingWallet = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun DeveloperBalancesTab(
    walletsState: UiState<List<Wallet>>,
    onSelectWallet: (Wallet) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "اضغط على أي محفظة لإضافة أو خصم عملات MD COIN (يتحقق السيرفر من حسابك Google تلقائياً).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        when (walletsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { Text(walletsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                items(walletsState.data, key = { it.userId }) { wallet ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectWallet(wallet) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wallet.displayName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "•••• ${wallet.cardLast4}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${CardCryptoUtils.formatMc(wallet.balance)} MD COIN",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperGiftCodesTab(
    giftCodesState: UiState<List<GiftCode>>,
    isBusy: Boolean,
    onCreate: (String, Long, Long, String, () -> Unit) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var reward by remember { mutableStateOf("5") }
    var maxUses by remember { mutableStateOf("10") }
    var desc by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MidoSkyBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("إنشاء كود هدية جديد", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(32) },
                        label = { Text("الكود (إنجليزي وأرقام، مثال: MIDO5)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = reward,
                            onValueChange = { reward = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("القيمة MD COIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxUses,
                            onValueChange = { maxUses = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("عدد الاستخدامات") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it.take(60) },
                        label = { Text("وصف مختصر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val r = reward.toLongOrNull() ?: 1L
                            val m = maxUses.toLongOrNull() ?: 1L
                            onCreate(code, r, m, desc) {
                                code = ""
                                desc = ""
                            }
                        },
                        enabled = !isBusy && code.trim().length >= 4,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dev_create_code_button")
                    ) {
                        Text("إنشاء الكود", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (giftCodesState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { Text(giftCodesState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                items(giftCodesState.data, key = { it.code }) { item ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = item.code,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MidoDeepBlue
                                    )
                                }
                                Text(
                                    text = "+${item.rewardAmount} MD COIN • مستعمل: ${item.usedCount}/${item.maxUses}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = item.active,
                                onCheckedChange = { onToggle(item.code, it) }
                            )
                            IconButton(onClick = { onDelete(item.code) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "حذف الكود",
                                    tint = MidoErrorRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperRewardsConfigTab(
    config: RewardsConfig,
    isBusy: Boolean,
    onSave: (daily: Long, maxSpin: Long, cooldown: Boolean) -> Unit
) {
    var dailyStr by remember(config.dailyRewardAmount) {
        mutableStateOf(config.dailyRewardAmount.toString())
    }
    var spinMaxStr by remember(config.maxSpinReward) {
        mutableStateOf(config.maxSpinReward.toString())
    }
    var cooldown by remember(config.spinCooldownEnabled) {
        mutableStateOf(config.spinCooldownEnabled)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = MidoSkyBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("إعدادات المكافآت", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                    value = dailyStr,
                    onValueChange = { dailyStr = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("قيمة المكافأة اليومية (1 إلى 50 MD COIN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = spinMaxStr,
                    onValueChange = { spinMaxStr = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("أعلى جائزة في عجلة الحظ (1 إلى 50 MD COIN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تحديد مرة واحدة يومياً للعجلة")
                    Switch(checked = cooldown, onCheckedChange = { cooldown = it })
                }
                Button(
                    onClick = {
                        val d = (dailyStr.toLongOrNull() ?: 3L).coerceIn(1L, 50L)
                        val s = (spinMaxStr.toLongOrNull() ?: 5L).coerceIn(1L, 50L)
                        onSave(d, s, cooldown)
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MidoDeepBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("dev_save_config_button")
                ) {
                    Text("حفظ الإعدادات", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
