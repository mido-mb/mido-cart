const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_wallet_123";
const BOB_UID = "bob_wallet_456";
const DEV_UID = "dev_mido_999";
const DEV_EMAIL = "mido11mb@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function todayEpochDay() {
  return Math.floor(Date.now() / 86400000);
}

function walletPayload(uid, overrides = {}) {
  const ts = pastTime(10000);
  return {
    userId: uid,
    displayName: "ميدو",
    cardLast4: "4821",
    avatarColorHex: "#0EA5E9",
    balance: 0,
    activeTheme: "royal_blue",
    unlockedThemes: ["royal_blue"],
    lastDailyClaimEpochDay: 0,
    lastSpinEpochDay: 0,
    developerBadge: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function privateCardPayload(uid) {
  return {
    userId: uid,
    secretCardNumber: "4821559012344821",
    cvv: "739",
    expiry: "08/29",
    createdAt: pastTime(5000),
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied all access", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("wallets").get());
  await assertFails(unauth.collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID)));
  await assertFails(
    unauth.collection("wallets").doc(ALICE_UID).collection("private").doc("card").get()
  );
  await assertFails(unauth.collection("giftCodes").doc("MIDO2026").get());
});

test("Wallet creation enforces 0 MC starting balance and no self-assigned dev badge", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID))
  );

  // Reject non-zero initial balance
  await assertFails(
    alice.collection("wallets").doc(BOB_UID).set(walletPayload(BOB_UID, { balance: 100 }))
  );

  // Reject self-assigned developer badge
  await assertFails(
    testEnv
      .authenticatedContext("spoof_user", { email: "hacker@example.com", email_verified: true })
      .firestore()
      .collection("wallets")
      .doc("spoof_user")
      .set(walletPayload("spoof_user", { developerBadge: true }))
  );
});

test("Secret card credentials are strictly owner-only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const dev = testEnv.authenticatedContext(DEV_UID, {
    email: DEV_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).collection("private").doc("card").set(privateCardPayload(ALICE_UID))
  );

  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).collection("private").doc("card").get()
  );

  // Neither another user nor even the developer can read someone else's secret card!
  await assertFails(
    bob.collection("wallets").doc(ALICE_UID).collection("private").doc("card").get()
  );
  await assertFails(
    dev.collection("wallets").doc(ALICE_UID).collection("private").doc("card").get()
  );
  // Listing private subcollection is denied
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).collection("private").get()
  );
});

test("Daily reward & lucky spin enforce once per UTC day and cap", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("config").doc("rewards").set({
      dailyRewardAmount: 3,
      maxSpinReward: 5,
      spinCooldownEnabled: true,
      updatedBy: DEV_UID,
      updatedAt: pastTime(10000),
    });
    await db.collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const today = todayEpochDay();

  // Attempting to claim more than config dailyRewardAmount (3 MC) fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 10,
      lastDailyClaimEpochDay: today,
      updatedAt: pastTime(500),
    })
  );

  // Valid claim of 3 MC succeeds
  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 3,
      lastDailyClaimEpochDay: today,
      updatedAt: pastTime(500),
    })
  );

  // Second claim on the same day fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 6,
      lastDailyClaimEpochDay: today,
      updatedAt: pastTime(200),
    })
  );

  // Valid spin of +2 MC succeeds
  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 5,
      lastSpinEpochDay: today,
      updatedAt: pastTime(200),
    })
  );

  // Second spin same day fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 6,
      lastSpinEpochDay: today,
      updatedAt: pastTime(100),
    })
  );
});

test("Card theme unlock enforces exact MC cost", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set(
      walletPayload(ALICE_UID, { balance: 20 })
    );
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Wrong cost fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 19,
      activeTheme: "glacier_sky",
      unlockedThemes: ["royal_blue", "glacier_sky"],
      updatedAt: pastTime(500),
    })
  );

  // Exact cost (15 MC) for glacier_sky succeeds
  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 5,
      activeTheme: "glacier_sky",
      unlockedThemes: ["royal_blue", "glacier_sky"],
      updatedAt: pastTime(500),
    })
  );
});

test("Developer role requires verified email; spoofed unverified email is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID));
  });

  const spoofDev = testEnv.authenticatedContext("spoof_dev", {
    email: DEV_EMAIL,
    email_verified: false,
  }).firestore();

  const realDev = testEnv.authenticatedContext(DEV_UID, {
    email: DEV_EMAIL,
    email_verified: true,
  }).firestore();

  // Spoofed unverified email must fail
  await assertFails(
    spoofDev.collection("wallets").doc(ALICE_UID).update({
      balance: 500,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    spoofDev.collection("giftCodes").doc("MIDO10").set({
      code: "MIDO10",
      rewardAmount: 10,
      maxUses: 5,
      usedCount: 0,
      active: true,
      description: "هدية",
      createdBy: "spoof_dev",
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Real verified developer succeeds
  await assertSucceeds(
    realDev.collection("wallets").doc(ALICE_UID).update({
      balance: 50,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    realDev.collection("giftCodes").doc("MIDO10").set({
      code: "MIDO10",
      rewardAmount: 10,
      maxUses: 5,
      usedCount: 0,
      active: true,
      description: "هدية Launch",
      createdBy: DEV_UID,
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
});

test("Gift code redemption is atomic and one-time per account", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID, { balance: 0 }));
    await db.collection("giftCodes").doc("WELCOME5").set({
      code: "WELCOME5",
      rewardAmount: 5,
      maxUses: 10,
      usedCount: 0,
      active: true,
      description: "كود ترحيبي",
      createdBy: DEV_UID,
      createdAt: pastTime(10000),
      updatedAt: pastTime(10000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Regular user cannot list all gift codes
  await assertFails(alice.collection("giftCodes").get());

  // Atomic redemption batch succeeds
  const batch = alice.batch();
  batch.set(alice.collection("giftCodes").doc("WELCOME5").collection("redemptions").doc(ALICE_UID), {
    userId: ALICE_UID,
    code: "WELCOME5",
    rewardAmount: 5,
    redeemedAt: pastTime(500),
  });
  batch.update(alice.collection("giftCodes").doc("WELCOME5"), {
    usedCount: 1,
    updatedAt: pastTime(500),
  });
  batch.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 5,
    lastGiftCode: "WELCOME5",
    updatedAt: pastTime(500),
  });
  await assertSucceeds(batch.commit());

  // Re-redeeming same code fails
  const batch2 = alice.batch();
  batch2.set(alice.collection("giftCodes").doc("WELCOME5").collection("redemptions").doc(ALICE_UID), {
    userId: ALICE_UID,
    code: "WELCOME5",
    rewardAmount: 5,
    redeemedAt: pastTime(100),
  });
  batch2.update(alice.collection("giftCodes").doc("WELCOME5"), {
    usedCount: 2,
    updatedAt: pastTime(100),
  });
  batch2.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 10,
    lastGiftCode: "WELCOME5",
    updatedAt: pastTime(100),
  });
  await assertFails(batch2.commit());
});

test("Atomic QR card-to-card transfer succeeds; cheating/inflating balance fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID, { balance: 25 }));
    await db.collection("wallets").doc(BOB_UID).set(walletPayload(BOB_UID, { balance: 10, displayName: "سليم", cardLast4: "9012" }));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txId = "tx_qr_001";
  const ts = pastTime(500);

  // Trying to inflate own balance directly fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 9999,
      updatedAt: ts,
    })
  );

  // Valid atomic transfer of 10 MC from Alice -> Bob succeeds
  const batch = alice.batch();
  batch.set(alice.collection("transfers").doc(txId), {
    senderUid: ALICE_UID,
    senderName: "ميدو",
    recipientUid: BOB_UID,
    recipientName: "سليم",
    amount: 10,
    note: "تحويل QR",
    createdAt: ts,
  });
  batch.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 15,
    lastTransferTxId: txId,
    updatedAt: ts,
  });
  batch.update(alice.collection("wallets").doc(BOB_UID), {
    balance: 20,
    lastReceiveTxId: txId,
    updatedAt: ts,
  });
  batch.set(alice.collection("wallets").doc(ALICE_UID).collection("transactions").doc(txId), {
    ownerUid: ALICE_UID,
    counterpartyUid: BOB_UID,
    counterpartyName: "سليم",
    type: "transfer_out",
    amount: -10,
    title: "إرسال إلى سليم",
    referenceId: txId,
    createdAt: ts,
  });
  batch.set(alice.collection("wallets").doc(BOB_UID).collection("transactions").doc(txId), {
    ownerUid: BOB_UID,
    counterpartyUid: ALICE_UID,
    counterpartyName: "ميدو",
    type: "transfer_in",
    amount: 10,
    title: "استلام من ميدو",
    referenceId: txId,
    createdAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Leaderboard query succeeds for signed-in users
  await assertSucceeds(
    alice.collection("wallets").orderBy("balance", "desc").limit(25).get()
  );
});

test("Trading enforces atomic stake deduction, terminal settle lock, and exact payout cap", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("wallets").doc(ALICE_UID).set(walletPayload(ALICE_UID, { balance: 20 }));
    await db.collection("wallets").doc(BOB_UID).set(walletPayload(BOB_UID, { balance: 20, displayName: "سليم", cardLast4: "9012" }));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const tradeId = "trade_001";
  const ts = pastTime(500);

  // Open trade with stake 10 atomically succeeds
  const openBatch = alice.batch();
  openBatch.set(alice.collection("wallets").doc(ALICE_UID).collection("trades").doc(tradeId), {
    ownerUid: ALICE_UID,
    direction: "buy",
    stake: 10,
    entryPrice: 100.5,
    durationSec: 10,
    status: "open",
    payout: 0,
    createdAt: ts,
  });
  openBatch.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 10,
    lastTradeId: tradeId,
    updatedAt: ts,
  });
  openBatch.set(alice.collection("wallets").doc(ALICE_UID).collection("transactions").doc("tx_open_1"), {
    ownerUid: ALICE_UID,
    counterpartyUid: "",
    counterpartyName: "منصة التداول",
    type: "trade_stake",
    amount: -10,
    title: "فتح صفقة شراء",
    referenceId: tradeId,
    createdAt: ts,
  });
  await assertSucceeds(openBatch.commit());

  // Cross-user read denied
  await assertFails(
    bob.collection("wallets").doc(ALICE_UID).collection("trades").doc(tradeId).get()
  );

  // Oversized payout (more than 2x stake) denied
  const badWinBatch = alice.batch();
  badWinBatch.update(alice.collection("wallets").doc(ALICE_UID).collection("trades").doc(tradeId), {
    status: "won",
    exitPrice: 102.0,
    payout: 50,
    settledAt: pastTime(200),
  });
  badWinBatch.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 60,
    lastSettledTradeId: tradeId,
    updatedAt: pastTime(200),
  });
  await assertFails(badWinBatch.commit());

  // Valid winning settlement (exact 2x stake = 20) succeeds
  const winBatch = alice.batch();
  winBatch.update(alice.collection("wallets").doc(ALICE_UID).collection("trades").doc(tradeId), {
    status: "won",
    exitPrice: 102.0,
    payout: 20,
    settledAt: pastTime(200),
  });
  winBatch.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 30,
    lastSettledTradeId: tradeId,
    updatedAt: pastTime(200),
  });
  winBatch.set(alice.collection("wallets").doc(ALICE_UID).collection("transactions").doc("tx_win_1"), {
    ownerUid: ALICE_UID,
    counterpartyUid: "",
    counterpartyName: "منصة التداول",
    type: "trade_win",
    amount: 20,
    title: "ربح صفقة شراء",
    referenceId: tradeId,
    createdAt: pastTime(200),
  });
  await assertSucceeds(winBatch.commit());

  // Double-settlement denied (terminal lock)
  const doubleSettle = alice.batch();
  doubleSettle.update(alice.collection("wallets").doc(ALICE_UID).collection("trades").doc(tradeId), {
    status: "won",
    exitPrice: 103.0,
    payout: 20,
    settledAt: pastTime(100),
  });
  doubleSettle.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 50,
    lastSettledTradeId: tradeId,
    updatedAt: pastTime(100),
  });
  await assertFails(doubleSettle.commit());

  // Open trade exceeding balance denied
  const tooBig = alice.batch();
  tooBig.set(alice.collection("wallets").doc(ALICE_UID).collection("trades").doc("trade_big"), {
    ownerUid: ALICE_UID,
    direction: "sell",
    stake: 500,
    entryPrice: 101.0,
    durationSec: 20,
    status: "open",
    payout: 0,
    createdAt: pastTime(100),
  });
  tooBig.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: -470,
    lastTradeId: "trade_big",
    updatedAt: pastTime(100),
  });
  await assertFails(tooBig.commit());
});

test("Profile editing and capped 1000 MD COIN tiered card theme unlock rules", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set(
      walletPayload(ALICE_UID, { balance: 1500 })
    );
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner can update displayName, avatarColorHex, and compressed avatarImageBase64
  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).update({
      displayName: "ميدو الملك",
      avatarColorHex: "#10B981",
      avatarImageBase64: "dGVzdF9hdmF0YXJfYmFzZTY0",
      updatedAt: pastTime(500),
    })
  );

  // Another user cannot edit Alice's profile
  await assertFails(
    bob.collection("wallets").doc(ALICE_UID).update({
      displayName: "مخترق",
      updatedAt: pastTime(400),
    })
  );

  // Trying to unlock a 1,000 theme for only 100 fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 1400,
      activeTheme: "t_1000_crown_gold",
      unlockedThemes: ["royal_blue", "t_1000_crown_gold"],
      updatedAt: pastTime(300),
    })
  );

  // Old >1,000 theme IDs are now rejected by rules
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 500,
      activeTheme: "t_25000000_crown_gold",
      unlockedThemes: ["royal_blue", "t_25000000_crown_gold"],
      updatedAt: pastTime(250),
    })
  );

  // Paying exact 1,000 succeeds
  await assertSucceeds(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 500,
      activeTheme: "t_1000_crown_gold",
      unlockedThemes: ["royal_blue", "t_1000_crown_gold"],
      updatedAt: pastTime(200),
    })
  );
});

test("Mini-game enforces 1..5 MD COIN reward cap and once per UTC day", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set(
      walletPayload(ALICE_UID, { balance: 10 })
    );
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const today = Math.floor(Date.now() / 86400000);

  // Claiming more than 5 MD COIN fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 16,
      lastMiniGameEpochDay: today,
      updatedAt: pastTime(500),
    })
  );

  // Claiming 0 MD COIN fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 10,
      lastMiniGameEpochDay: today,
      updatedAt: pastTime(450),
    })
  );

  // Claiming valid 5 MD COIN once today succeeds
  const batch = alice.batch();
  batch.update(alice.collection("wallets").doc(ALICE_UID), {
    balance: 15,
    lastMiniGameEpochDay: today,
    updatedAt: pastTime(400),
  });
  batch.set(alice.collection("wallets").doc(ALICE_UID).collection("transactions").doc("game_test1"), {
    ownerUid: ALICE_UID,
    counterpartyUid: "",
    counterpartyName: "صيد العملات",
    type: "mini_game",
    amount: 5,
    title: "مكافأة الميني قايم (نقاط: 24)",
    referenceId: `minigame_${today}`,
    createdAt: pastTime(400),
  });
  await assertSucceeds(batch.commit());

  // Claiming a second time on the same UTC day fails
  await assertFails(
    alice.collection("wallets").doc(ALICE_UID).update({
      balance: 18,
      lastMiniGameEpochDay: today,
      updatedAt: pastTime(200),
    })
  );
});


