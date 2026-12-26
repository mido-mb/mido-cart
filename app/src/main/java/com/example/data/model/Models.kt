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
    val avatarImageBase64: String = "",
    val balance: Long = 0L,
    val activeTheme: String = "royal_blue",
    val unlockedThemes: List<String> = listOf("royal_blue"),
    val lastDailyClaimEpochDay: Long = 0L,
    val lastSpinEpochDay: Long = 0L,
    val lastTransferTxId: String = "",
    val lastReceiveTxId: String = "",
    val lastGiftCode: String = "",
    val lastTradeId: String = "",
    val lastSettledTradeId: String = "",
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

@Keep
@IgnoreExtraProperties
data class TradePosition(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val direction: String = "buy",
    val stake: Long = 0L,
    val entryPrice: Double = 0.0,
    val exitPrice: Double? = null,
    val durationSec: Long = 10L,
    val status: String = "open",
    val payout: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val settledAt: Timestamp? = null
)

data class CardThemeOption(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val priceMc: Long,
    val patternCode: String = "orbs",
    val rarityTier: String = "CLASSIC"
)

object CardThemeCatalog {
    // 20 original legacy themes preserved 100% with exact firestore.rules prices
    private val legacyThemes: List<CardThemeOption> = listOf(
        CardThemeOption("royal_blue", "أزرق ميدو الملكي", "الكرت الكلاسيكي الفاخر", 0L, "orbs", "CLASSIC"),
        CardThemeOption("glacier_sky", "سماء الفجر", "تدرّج أزرق فاتح جليدي", 15L, "orbs", "CLASSIC"),
        CardThemeOption("emerald_forest", "زمرد الغابة", "أخضر زمردي عميق وفاخر", 20L, "orbs", "CLASSIC"),
        CardThemeOption("sunset_coral", "غروب مرجاني", "دفء الغروب البرتقالي والوردي", 25L, "orbs", "CLASSIC"),
        CardThemeOption("midnight_sapphire", "الياقوت الليلي", "فخامة الأزرق الداكن", 30L, "orbs", "CLASSIC"),
        CardThemeOption("violet_nebula", "سديم بنفسجي", "بنفسجي كوني غامض", 35L, "cosmic", "CLASSIC"),
        CardThemeOption("rose_quartz", "كوارتز وردي", "وردي ناعم أنيق", 40L, "orbs", "CLASSIC"),
        CardThemeOption("crimson_ruby", "ياقوت أحمر", "أحمر ملكي جريء", 45L, "orbs", "CLASSIC"),
        CardThemeOption("amber_desert", "كهرمان الصحراء", "ذهبي رملي من صحراء الجزائر", 50L, "peaks", "CLASSIC"),
        CardThemeOption("turquoise_lagoon", "فيروز البحيرة", "فيروزي صافٍ ومنعش", 55L, "waves", "CLASSIC"),
        CardThemeOption("ocean_aurora", "أورورا المحيط", "وميض سيان ومحيط هادئ", 60L, "waves", "CLASSIC"),
        CardThemeOption("mint_fresh", "نعناع منعش", "أخضر نعناعي خفيف ومشرق", 65L, "orbs", "CLASSIC"),
        CardThemeOption("carbon_black", "أسود كربوني", "أسود مطفي عصري", 75L, "hex", "CLASSIC"),
        CardThemeOption("silver_platinum", "فضي بلاتيني", "لمعة فضية راقية", 80L, "stripe", "CLASSIC"),
        CardThemeOption("algeria_green", "أخضر الجزائر", "أخضر وأبيض بفخر جزائري", 85L, "rays", "CLASSIC"),
        CardThemeOption("neon_cyber", "نيون سايبر", "نيون مستقبلي نابض", 90L, "neon", "CLASSIC"),
        CardThemeOption("galaxy_purple", "مجرة بنفسجية", "ألوان المجرة العميقة", 100L, "cosmic", "CLASSIC"),
        CardThemeOption("mido_gold", "ذهبي النخبة", "بطاقة ميدو الذهبية النادرة", 120L, "filigree", "CLASSIC"),
        CardThemeOption("diamond_ice", "ألماس جليدي", "بريق ألماسي بارد وفاخر", 150L, "diamond", "CLASSIC"),
        CardThemeOption("obsidian_gold", "أوبسيديان ذهبي", "أسود بركاني بخطوط ذهبية", 200L, "filigree", "CLASSIC")
    )

    // 15 distinct patterns × 20 rich palettes = 300 new expensive themes (total = 320 themes!)
    // Exact price tiers MUST match firestore.rules isNewPatternTheme() regex.
    private val patternTiers: List<Triple<String, Pair<String, String>, List<Long>>> = listOf(
        Triple("orbs", "هالة" to "RARE", listOf(500L, 500L, 500L, 500L, 1_000L, 1_000L, 1_000L, 1_000L, 2_500L, 2_500L, 2_500L, 2_500L, 5_000L, 5_000L, 5_000L, 5_000L, 10_000L, 10_000L, 10_000L, 10_000L)),
        Triple("stripe", "خطوط" to "RARE", listOf(500L, 1_000L, 1_000L, 2_500L, 2_500L, 2_500L, 5_000L, 5_000L, 5_000L, 10_000L, 10_000L, 10_000L, 25_000L, 25_000L, 25_000L, 25_000L, 50_000L, 50_000L, 50_000L, 50_000L)),
        Triple("waves", "أمواج" to "RARE", listOf(1_000L, 1_000L, 2_500L, 2_500L, 5_000L, 5_000L, 5_000L, 10_000L, 10_000L, 10_000L, 25_000L, 25_000L, 25_000L, 50_000L, 50_000L, 50_000L, 100_000L, 100_000L, 100_000L, 100_000L)),
        Triple("peaks", "قمم" to "EPIC", listOf(2_500L, 2_500L, 5_000L, 5_000L, 10_000L, 10_000L, 10_000L, 25_000L, 25_000L, 25_000L, 50_000L, 50_000L, 50_000L, 100_000L, 100_000L, 100_000L, 250_000L, 250_000L, 250_000L, 250_000L)),
        Triple("ribbon", "أشرطة" to "EPIC", listOf(5_000L, 5_000L, 10_000L, 10_000L, 25_000L, 25_000L, 25_000L, 50_000L, 50_000L, 50_000L, 100_000L, 100_000L, 100_000L, 250_000L, 250_000L, 250_000L, 500_000L, 500_000L, 500_000L, 500_000L)),
        Triple("grid", "شبكة" to "EPIC", listOf(10_000L, 10_000L, 25_000L, 25_000L, 50_000L, 50_000L, 50_000L, 100_000L, 100_000L, 100_000L, 250_000L, 250_000L, 250_000L, 500_000L, 500_000L, 500_000L, 1_000_000L, 1_000_000L, 1_000_000L, 1_000_000L)),
        Triple("hex", "درع سداسي" to "ULTRA", listOf(25_000L, 25_000L, 50_000L, 50_000L, 100_000L, 100_000L, 100_000L, 250_000L, 250_000L, 250_000L, 500_000L, 500_000L, 500_000L, 1_000_000L, 1_000_000L, 1_000_000L, 2_500_000L, 2_500_000L, 2_500_000L, 2_500_000L)),
        Triple("circuit", "شريحة" to "ULTRA", listOf(50_000L, 50_000L, 100_000L, 100_000L, 250_000L, 250_000L, 250_000L, 500_000L, 500_000L, 500_000L, 1_000_000L, 1_000_000L, 1_000_000L, 2_500_000L, 2_500_000L, 2_500_000L, 5_000_000L, 5_000_000L, 5_000_000L, 5_000_000L)),
        Triple("rays", "أشعة" to "ULTRA", listOf(100_000L, 100_000L, 250_000L, 250_000L, 500_000L, 500_000L, 500_000L, 1_000_000L, 1_000_000L, 1_000_000L, 2_500_000L, 2_500_000L, 2_500_000L, 5_000_000L, 5_000_000L, 5_000_000L, 10_000_000L, 10_000_000L, 10_000_000L, 10_000_000L)),
        Triple("marble", "رخام" to "LEGENDARY", listOf(250_000L, 250_000L, 500_000L, 500_000L, 1_000_000L, 1_000_000L, 1_000_000L, 2_500_000L, 2_500_000L, 2_500_000L, 5_000_000L, 5_000_000L, 5_000_000L, 10_000_000L, 10_000_000L, 10_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 25_000_000L)),
        Triple("diamond", "ألماس" to "LEGENDARY", listOf(500_000L, 500_000L, 1_000_000L, 1_000_000L, 2_500_000L, 2_500_000L, 2_500_000L, 5_000_000L, 5_000_000L, 5_000_000L, 10_000_000L, 10_000_000L, 10_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 50_000_000L)),
        Triple("cosmic", "مجرة" to "LEGENDARY", listOf(1_000_000L, 1_000_000L, 2_500_000L, 2_500_000L, 5_000_000L, 5_000_000L, 5_000_000L, 10_000_000L, 10_000_000L, 10_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L)),
        Triple("filigree", "زخرفة ملكية" to "MYTHIC", listOf(2_500_000L, 2_500_000L, 5_000_000L, 5_000_000L, 10_000_000L, 10_000_000L, 10_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L)),
        Triple("neon", "نيون" to "MYTHIC", listOf(5_000_000L, 5_000_000L, 10_000_000L, 10_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L)),
        Triple("crown", "تاج إمبراطوري" to "MYTHIC", listOf(10_000_000L, 10_000_000L, 25_000_000L, 25_000_000L, 25_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 50_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L, 100_000_000L))
    )

    private val paletteMeta: List<Pair<String, String>> = listOf(
        "azure" to "أزرق سماوي",
        "sapphire" to "ياقوت أزرق",
        "emerald" to "زمردي",
        "jade" to "يشم صيني",
        "crimson" to "قرمزي",
        "ruby" to "روبي ملكي",
        "amber" to "كهرمان",
        "gold" to "ذهب خالص",
        "violet" to "بنفسجي",
        "orchid" to "أوركيد",
        "rose" to "وردي مخملي",
        "obsidian" to "أوبسيديان",
        "titanium" to "تيتانيوم",
        "copper" to "نحاسي",
        "sunset" to "غروب ناري",
        "cyber" to "سايبر نيون",
        "mint" to "نعناع ثلجي",
        "aurora" to "أورورا",
        "platinum" to "بلاتينيوم",
        "algeria" to "جزائري فاخر"
    )

    private val generatedThemes: List<CardThemeOption> = buildList {
        patternTiers.forEach { (patternCode, labelAndRarity, prices) ->
            val (patternTitleAr, _) = labelAndRarity
            paletteMeta.forEachIndexed { idx, (slug, palNameAr) ->
                val price = prices[idx]
                val rarity = when {
                    price <= 5_000L -> "RARE"
                    price <= 50_000L -> "EPIC"
                    price <= 500_000L -> "ULTRA"
                    price <= 10_000_000L -> "LEGENDARY"
                    else -> "MYTHIC"
                }
                val id = "t_${price}_${patternCode}_${slug}"
                add(
                    CardThemeOption(
                        id = id,
                        titleAr = "$patternTitleAr $palNameAr",
                        subtitleAr = when (rarity) {
                            "MYTHIC" -> "إصدار خرافي نادر جداً"
                            "LEGENDARY" -> "تصميم أسطوري للمحافظ الكبرى"
                            "ULTRA" -> "نقش نادر فاخر"
                            "EPIC" -> "شكل هندسي متميز"
                            else -> "إصدار مميز بألوان مشرقة"
                        },
                        priceMc = price,
                        patternCode = patternCode,
                        rarityTier = rarity
                    )
                )
            }
        }
    }

    val all: List<CardThemeOption> = legacyThemes + generatedThemes

    private val byIdMap: Map<String, CardThemeOption> = all.associateBy { it.id }

    fun priceOf(themeId: String): Long =
        byIdMap[themeId]?.priceMc ?: 999999999L

    fun byId(themeId: String): CardThemeOption =
        byIdMap[themeId] ?: legacyThemes.first()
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
