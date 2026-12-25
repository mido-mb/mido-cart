package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class RewardsConfig(
    @DocumentId val id: String = "rewards",
    val dailyRewardAmount: Long = 3L,
    val maxSpinReward: Long = 5L,
    val spinCooldownEnabled: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "مستخدم ميدو",
    val cardLast4: String = "0000",
    val avatarColorHex: String = "#0EA5E9",
    val balance: Long = 0L,
    val activeTheme: String = "royal_blue",
    val unlockedThemes: List<String> = listOf("royal_blue"),
    val lastDailyClaimEpochDay: Long = 0L,
    val lastSpinEpochDay: Long = 0L,
    val lastTransferTxId: String = "",
    val lastReceiveTxId: String = "",
    val lastGiftCode: String = "",
    val developerBadge: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateCard(
    @DocumentId val id: String = "card",
    val userId: String = "",
    val secretCardNumber: String = "",
    val cvv: String = "",
    val expiry: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val counterpartyUid: String = "",
    val counterpartyName: String = "",
    val type: String = "daily_reward",
    val amount: Long = 0L,
    val title: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val rewardAmount: Long = 1L,
    val maxUses: Long = 1L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    val description: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CardThemeOption(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val priceMc: Long
)

object CardThemeCatalog {
    // Exact prices mirrored in firestore.rules themePrice()
    val all: List<CardThemeOption> = listOf(
        CardThemeOption("royal_blue", "أزرق ميدو الملكي", "الكرت الكلاسيكي الفاخر", 0L),
        CardThemeOption("glacier_sky", "سماء الفجر", "تدرّج أزرق فاتح جليدي", 15L),
        CardThemeOption("emerald_forest", "زمرد الغابة", "أخضر زمردي عميق وفاخر", 20L),
        CardThemeOption("sunset_coral", "غروب مرجاني", "دفء الغروب البرتقالي والوردي", 25L),
        CardThemeOption("midnight_sapphire", "الياقوت الليلي", "فخامة الأزرق الداكن", 30L),
        CardThemeOption("violet_nebula", "سديم بنفسجي", "بنفسجي كوني غامض", 35L),
        CardThemeOption("rose_quartz", "كوارتز وردي", "وردي ناعم أنيق", 40L),
        CardThemeOption("crimson_ruby", "ياقوت أحمر", "أحمر ملكي جريء", 45L),
        CardThemeOption("amber_desert", "كهرمان الصحراء", "ذهبي رملي من صحراء الجزائر", 50L),
        CardThemeOption("turquoise_lagoon", "فيروز البحيرة", "فيروزي صافٍ ومنعش", 55L),
        CardThemeOption("ocean_aurora", "أورورا المحيط", "وميض سيان ومحيط هادئ", 60L),
        CardThemeOption("mint_fresh", "نعناع منعش", "أخضر نعناعي خفيف ومشرق", 65L),
        CardThemeOption("carbon_black", "أسود كربوني", "أسود مطفي عصري", 75L),
        CardThemeOption("silver_platinum", "فضي بلاتيني", "لمعة فضية راقية", 80L),
        CardThemeOption("algeria_green", "أخضر الجزائر", "أخضر وأبيض بفخر جزائري", 85L),
        CardThemeOption("neon_cyber", "نيون سايبر", "نيون مستقبلي نابض", 90L),
        CardThemeOption("galaxy_purple", "مجرة بنفسجية", "ألوان المجرة العميقة", 100L),
        CardThemeOption("mido_gold", "ذهبي النخبة", "بطاقة ميدو الذهبية النادرة", 120L),
        CardThemeOption("diamond_ice", "ألماس جليدي", "بريق ألماسي بارد وفاخر", 150L),
        CardThemeOption("obsidian_gold", "أوبسيديان ذهبي", "أسود بركاني بخطوط ذهبية", 200L)
    )

    fun priceOf(themeId: String): Long =
        all.firstOrNull { it.id == themeId }?.priceMc ?: 999999999L

    fun byId(themeId: String): CardThemeOption =
        all.firstOrNull { it.id == themeId } ?: all.first()
}

data class QrPayPayload(
    val recipientUid: String,
    val displayName: String,
    val cardLast4: String
)

data class CelebrationEvent(
    val titleAr: String,
    val subtitleAr: String,
    val amountText: String,
    val isGold: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
