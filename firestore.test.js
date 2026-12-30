const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTs(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserProfile(uid) {
  const ts = pastTs(3000);
  return {
    userId: uid,
    nickname: "Aarav",
    initials: "AR",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    country: "India",
    bio: "Live in Voice Club",
    genderAge: "♂ 24",
    diamonds: 1200,
    knightXp: 0,
    todaysPrize: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeRoom(roomId, ownerId) {
  return {
    roomId,
    voiceClubId: "VC-1001",
    title: "Sunset Lounge",
    headline: "Live Voice Stage",
    category: "Trending",
    roomState: "active",
    stageTheme: "SUNSET",
    roomLevel: 1,
    ownerId,
    updatedAt: pastTs(),
  };
}

function makePresence(roomId, uid, peerId = `vc-${roomId}-${uid}-m1ab2c`) {
  return {
    userId: uid,
    roomId,
    nickname: "Aarav",
    initials: "AR",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    country: "India",
    bio: "Here live",
    genderAge: "♂ 24",
    peerId,
    online: true,
    lastSeenAt: pastTs(),
  };
}

function makeSeat(roomId, seatNumber, occupantUid = "") {
  return {
    seatNumber,
    roomId,
    occupantUid,
    occupantName: occupantUid ? "Aarav" : "",
    initials: occupantUid ? "AR" : "",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    country: "India",
    bio: "",
    genderAge: "",
    peerId: occupantUid ? `vc-${roomId}-seat-${seatNumber}` : "",
    muted: false,
    hostMuted: false,
    locked: false,
    updatedAt: pastTs(),
  };
}

function makeBet(roomId, roundNumber, uid, slots, payout = 0) {
  const activeSlotCount = slots.filter((v) => v > 0).length;
  const totalBet = slots.reduce((a, b) => a + b, 0);
  return {
    roomId,
    roundNumber,
    userId: uid,
    nickname: "Aarav",
    initials: "AR",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    slot0: slots[0],
    slot1: slots[1],
    slot2: slots[2],
    slot3: slots[3],
    slot4: slots[4],
    slot5: slots[5],
    slot6: slots[6],
    slot7: slots[7],
    activeSlotCount,
    totalBet,
    payout,
    updatedAt: pastTs(),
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

test("Unauthenticated user: denied across all collections", async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(anonDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    anonDb.collection("rooms").where("roomState", "==", "active").get()
  );
  await assertFails(
    anonDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("presence")
      .where("online", "==", true)
      .get()
  );
});

test("Owner-only user profile and clock sync probe", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Aarav Live",
      updatedAt: pastTs(1000),
    })
  );

  // Reject cross-user reads/writes and user enumeration
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID))
  );
  await assertFails(aliceDb.collection("users").get());

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Tampered",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Clock sync probe
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clock")
      .doc("sync")
      .set({
        userId: ALICE_UID,
        serverTime: pastTs(),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clock")
      .doc("sync")
      .get()
  );
});

test("Shared active rooms, live presence, and 10 mic seat rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .set(makeRoom("room_sunset", ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("rooms").where("roomState", "==", "active").get()
  );
  // Unfiltered rooms list must fail
  await assertFails(bobDb.collection("rooms").get());

  // Live presence (including listener session peerId)
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("presence")
      .doc(ALICE_UID)
      .set(makePresence("room_sunset", ALICE_UID, "vc-room-alice-1"))
  );
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("presence")
      .doc(ALICE_UID)
      .update({
        peerId: "vc-room-alice-2",
        lastSeenAt: pastTs(500),
      })
  );
  await assertFails(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("presence")
      .doc(ALICE_UID)
      .update({
        peerId: "x".repeat(120),
        lastSeenAt: pastTs(500),
      })
  );
  await assertFails(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("presence")
      .doc(ALICE_UID)
      .set(makePresence("room_sunset", ALICE_UID))
  );
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("presence")
      .where("online", "==", true)
      .get()
  );

  // Seat 1 claimed by Alice (Host), Seat 2 claimed by Bob
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_1")
      .set(makeSeat("room_sunset", 1, ALICE_UID))
  );
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_2")
      .set(makeSeat("room_sunset", 2, BOB_UID))
  );
  // Bob cannot hijack Alice's occupied seat 1
  await assertFails(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_1")
      .update({
        occupantUid: BOB_UID,
        updatedAt: pastTs(1000),
      })
  );
  // Alice (Host on seat_1) can host-mute Bob on seat_2
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_2")
      .update({
        hostMuted: true,
        muted: true,
        updatedAt: pastTs(1000),
      })
  );
  // Bob can toggle his own isSpeaking flag on occupied seat 2
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_2")
      .update({
        isSpeaking: true,
        updatedAt: pastTs(1000),
      })
  );
  // Non-host Bob cannot create a pre-locked seat 5
  await assertFails(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_5")
      .set({
        ...makeSeat("room_sunset", 5, ""),
        locked: true,
        isSpeaking: false,
      })
  );
  // Alice (Room owner / Host) can create a locked empty seat 5 and remove+lock seat 2
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_5")
      .set({
        ...makeSeat("room_sunset", 5, ""),
        locked: true,
        isSpeaking: false,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_2")
      .update({
        occupantUid: "",
        occupantName: "",
        initials: "",
        muted: false,
        hostMuted: false,
        locked: true,
        isSpeaking: false,
        updatedAt: pastTs(1000),
      })
  );
  // Fixed 12-seat (4x3) grid: seat 12 allowed, seat 13 denied
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_12")
      .set(makeSeat("room_sunset", 12, BOB_UID))
  );
  await assertFails(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("seats")
      .doc("seat_13")
      .set(makeSeat("room_sunset", 13, BOB_UID))
  );
});

test("Live chat messages and 3D gift broadcasts prevent spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_sunset").collection("messages").add({
      roomId: "room_sunset",
      authorUid: ALICE_UID,
      authorName: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      roleBadge: "Host",
      text: "Welcome live!",
      giftLog: false,
      giftEmoji: "",
      createdAt: pastTs(),
    })
  );

  await assertFails(
    bobDb.collection("rooms").doc("room_sunset").collection("messages").add({
      roomId: "room_sunset",
      authorUid: ALICE_UID,
      authorName: "Spoof",
      initials: "SP",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      roleBadge: "",
      text: "Spoofed message",
      giftLog: false,
      giftEmoji: "",
      createdAt: pastTs(),
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("room_sunset").collection("gifts").add({
      roomId: "room_sunset",
      senderUid: BOB_UID,
      senderName: "Bob",
      giftId: "rocket",
      targetSeatIndex: 0,
      quantity: 1,
      createdAt: pastTs(),
    })
  );
});

test("Synchronized food-ring rounds are immutable and enforce strict 6-slot bet limit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const roundRef = aliceDb
    .collection("rooms")
    .doc("room_sunset")
    .collection("rounds")
    .doc("round_1001");

  await assertSucceeds(
    roundRef.set({
      roomId: "room_sunset",
      roundNumber: 1001,
      seed: "room_sunset:1001",
      winningSlot: 3,
      settled: true,
      createdByUid: ALICE_UID,
      createdAt: pastTs(),
    })
  );

  // Immutable settled round cannot be altered
  await assertFails(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("rounds")
      .doc("round_1001")
      .update({
        winningSlot: 0,
      })
  );

  // 6 distinct slots bet succeeds
  await assertSucceeds(
    roundRef
      .collection("bets")
      .doc(ALICE_UID)
      .set(makeBet("room_sunset", 1001, ALICE_UID, [50, 50, 50, 50, 50, 50, 0, 0], 0))
  );

  // 7 distinct slots bet MUST fail
  await assertFails(
    roundRef
      .collection("bets")
      .doc(ALICE_UID)
      .set(makeBet("room_sunset", 1001, ALICE_UID, [50, 50, 50, 50, 50, 50, 50, 0], 0))
  );

  // Cross-user bet write MUST fail
  await assertFails(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("rounds")
      .doc("round_1001")
      .collection("bets")
      .doc(ALICE_UID)
      .set(makeBet("room_sunset", 1001, ALICE_UID, [5, 0, 0, 0, 0, 0, 0, 0], 0))
  );

  // High-roller 3M (3,000,000) exact bet succeeds; 3,000,100 MUST fail
  await assertSucceeds(
    roundRef
      .collection("bets")
      .doc(ALICE_UID)
      .set(makeBet("room_sunset", 1001, ALICE_UID, [1000000, 1000000, 500000, 500000, 0, 0, 0, 0], 0))
  );
  await assertFails(
    roundRef
      .collection("bets")
      .doc(ALICE_UID)
      .set(makeBet("room_sunset", 1001, ALICE_UID, [3000000, 100, 0, 0, 0, 0, 0, 0], 0))
  );
  // Mismatched totalBet sum MUST fail
  await assertFails(
    roundRef
      .collection("bets")
      .doc(ALICE_UID)
      .set({
        ...makeBet("room_sunset", 1001, ALICE_UID, [1000000, 0, 0, 0, 0, 0, 0, 0], 0),
        totalBet: 100,
      })
  );
  // Clear bets (zeroed out) succeeds
  await assertSucceeds(
    roundRef
      .collection("bets")
      .doc(ALICE_UID)
      .set(makeBet("room_sunset", 1001, ALICE_UID, [0, 0, 0, 0, 0, 0, 0, 0], 0))
  );

  // Filtered list query succeeds
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("rounds")
      .doc("round_1001")
      .collection("bets")
      .where("roomId", "==", "room_sunset")
      .get()
  );
});

test("Lucky Pockets enforce single-claim-per-user and never over-claim pool", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const pocketRefAlice = aliceDb
    .collection("rooms")
    .doc("room_sunset")
    .collection("luckyPockets")
    .doc("lp_1");
  const pocketRefBob = bobDb
    .collection("rooms")
    .doc("room_sunset")
    .collection("luckyPockets")
    .doc("lp_1");

  const ts = pastTs(2000);
  await assertSucceeds(
    pocketRefAlice.set({
      roomId: "room_sunset",
      pocketId: "lp_1",
      senderUid: ALICE_UID,
      senderName: "Aarav",
      senderInitials: "AR",
      senderAvatarStartHex: 0xff3b82f6,
      senderAvatarEndHex: 0xff8b5cf6,
      message: "Best wishes! Grab fast!",
      totalDiamonds: 100,
      totalCount: 2,
      remainingDiamonds: 100,
      remainingCount: 2,
      status: "active",
      topClaimerUid: "",
      topClaimerName: "",
      topClaimAmount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Lucky Pocket chat card with luckyPocketId succeeds
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_sunset").collection("messages").add({
      roomId: "room_sunset",
      authorUid: ALICE_UID,
      authorName: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      roleBadge: "Host",
      text: "Best wishes! Grab fast!",
      giftLog: true,
      giftEmoji: "🧧",
      luckyPocketId: "lp_1",
      createdAt: pastTs(),
    })
  );

  // Updating pocket WITHOUT creating a claim document must fail
  await assertFails(
    pocketRefBob.update({
      remainingDiamonds: 60,
      remainingCount: 1,
      topClaimerUid: BOB_UID,
      topClaimerName: "Bob",
      topClaimAmount: 40,
      updatedAt: pastTs(1000),
    })
  );

  // Atomic batch: Bob claims 40 diamonds (slot 1 of 2)
  const bobBatch = bobDb.batch();
  bobBatch.set(pocketRefBob.collection("claims").doc(BOB_UID), {
    roomId: "room_sunset",
    pocketId: "lp_1",
    userId: BOB_UID,
    nickname: "Bob",
    initials: "BO",
    avatarStartHex: 0xff10b981,
    avatarEndHex: 0xff059669,
    amount: 40,
    claimedAt: pastTs(1000),
  });
  bobBatch.update(pocketRefBob, {
    remainingDiamonds: 60,
    remainingCount: 1,
    status: "active",
    topClaimerUid: BOB_UID,
    topClaimerName: "Bob",
    topClaimAmount: 40,
    updatedAt: pastTs(1000),
  });
  await assertSucceeds(bobBatch.commit());

  // Bob attempting a SECOND claim must fail
  const bobRetryBatch = bobDb.batch();
  bobRetryBatch.set(pocketRefBob.collection("claims").doc(BOB_UID), {
    roomId: "room_sunset",
    pocketId: "lp_1",
    userId: BOB_UID,
    nickname: "Bob",
    initials: "BO",
    avatarStartHex: 0xff10b981,
    avatarEndHex: 0xff059669,
    amount: 60,
    claimedAt: pastTs(500),
  });
  bobRetryBatch.update(pocketRefBob, {
    remainingDiamonds: 0,
    remainingCount: 0,
    status: "finished",
    topClaimerUid: BOB_UID,
    topClaimerName: "Bob",
    topClaimAmount: 60,
    updatedAt: pastTs(500),
  });
  await assertFails(bobRetryBatch.commit());

  // Alice grabs final 60 diamonds -> status becomes finished, Alice is Lucky Star
  const aliceBatch = aliceDb.batch();
  aliceBatch.set(pocketRefAlice.collection("claims").doc(ALICE_UID), {
    roomId: "room_sunset",
    pocketId: "lp_1",
    userId: ALICE_UID,
    nickname: "Aarav",
    initials: "AR",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    amount: 60,
    claimedAt: pastTs(500),
  });
  aliceBatch.update(pocketRefAlice, {
    remainingDiamonds: 0,
    remainingCount: 0,
    status: "finished",
    topClaimerUid: ALICE_UID,
    topClaimerName: "Aarav",
    topClaimAmount: 60,
    updatedAt: pastTs(500),
  });
  await assertSucceeds(aliceBatch.commit());

  // List queries succeed with matching filters
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("luckyPockets")
      .where("roomId", "==", "room_sunset")
      .get()
  );
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_sunset")
      .collection("luckyPockets")
      .doc("lp_1")
      .collection("claims")
      .where("roomId", "==", "room_sunset")
      .where("pocketId", "==", "lp_1")
      .get()
  );
});

test("Real payment link config and rechargeOrders enforce HTTPS, 12-digit UTR, catalog prices, and admin-only approval", async () => {
  const ADMIN_UID = "admin_uid_001";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "TAUFIKAHAMAD2005@GMAIL.COM",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();

  // Seed Alice profile with lowercase email
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      email: "alice@example.com",
    })
  );

  // Admin can query /users by email for Direct Seller Top-Up; Bob cannot
  await assertSucceeds(
    adminDb.collection("users").where("email", "==", "alice@example.com").get()
  );
  await assertFails(
    bobDb.collection("users").where("email", "==", "alice@example.com").get()
  );

  const configRef = adminDb.collection("settings").doc("paymentConfig");
  const ts = pastTs(2000);

  // Unauthenticated cannot read paymentConfig
  await assertFails(anonDb.collection("settings").doc("paymentConfig").get());

  // Non-admin cannot write paymentConfig
  await assertFails(
    aliceDb.collection("settings").doc("paymentConfig").set({
      defaultLink: "https://evil.example.com/pay",
      universalPaymentUrl: "https://evil.example.com/pay",
      pack100Url: "",
      pack250Url: "",
      pack500Url: "",
      pack1000Url: "",
      pack5000Url: "",
      pack10000Url: "",
      updatedByUid: ALICE_UID,
      updatedAt: ts,
    })
  );

  // Admin cannot save non-HTTPS payment URL (e.g. http://)
  await assertFails(
    configRef.set({
      defaultLink: "http://insecure.example.com/pay",
      universalPaymentUrl: "http://insecure.example.com/pay",
      pack100Url: "",
      pack250Url: "",
      pack500Url: "",
      pack1000Url: "",
      pack5000Url: "",
      pack10000Url: "",
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Admin cannot save invalid Merchant UPI ID
  await assertFails(
    configRef.set({
      upiId: "invalid-upi-id",
      merchantName: "Taufik Ahamad",
      defaultLink: "https://u.payu.in/PAYUMN/Drn2WYQtyMaA",
      universalPaymentUrl: "https://u.payu.in/PAYUMN/Drn2WYQtyMaA",
      pack100Url: "",
      pack250Url: "",
      pack500Url: "",
      pack1000Url: "",
      pack5000Url: "",
      pack10000Url: "",
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    })
  );

  // Admin saves valid Merchant UPI & PayU HTTPS paymentConfig; signed-in user can read it
  await assertSucceeds(
    configRef.set({
      upiId: "paytm.s27wxi1@pty",
      merchantName: "Taufik Ahamad",
      defaultLink: "https://u.payu.in/PAYUMN/Drn2WYQtyMaA",
      universalPaymentUrl: "https://u.payu.in/PAYUMN/Drn2WYQtyMaA",
      pack100Url: "",
      pack250Url: "",
      pack500Url: "",
      pack1000Url: "",
      pack5000Url: "",
      pack10000Url: "",
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("settings").doc("paymentConfig").get());

  // Reject invalid UTR (not 12 digits)
  await assertFails(
    aliceDb.collection("rechargeOrders").doc("ord_bad_utr").set({
      orderId: "ord_bad_utr",
      uid: ALICE_UID,
      userEmail: "alice@example.com",
      username: "Aarav",
      packageId: "diamond_50l",
      baseCoins: 5000000,
      bonusCoins: 0,
      packageCoins: 5000000,
      packageDiamonds: 5000000,
      amountINR: 550,
      paymentRef: "12345",
      utr: "12345",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
      timestamp: ts,
    })
  );

  // Reject tampered diamond/price package
  await assertFails(
    aliceDb.collection("rechargeOrders").doc("ord_tampered").set({
      orderId: "ord_tampered",
      uid: ALICE_UID,
      userEmail: "alice@example.com",
      username: "Aarav",
      packageId: "diamond_1cr",
      baseCoins: 10000000,
      bonusCoins: 0,
      packageCoins: 10000000,
      packageDiamonds: 10000000,
      amountINR: 110,
      paymentRef: "123456789012",
      utr: "123456789012",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
      timestamp: ts,
    })
  );

  // Alice creates a valid pending recharge order for 5,000,000 Diamonds (50L, ₹550)
  const aliceOrderRef = aliceDb.collection("rechargeOrders").doc("ord_valid_1");
  await assertSucceeds(
    aliceOrderRef.set({
      orderId: "ord_valid_1",
      uid: ALICE_UID,
      userEmail: "alice@example.com",
      username: "Aarav",
      packageId: "diamond_50l",
      baseCoins: 5000000,
      bonusCoins: 0,
      packageCoins: 5000000,
      packageDiamonds: 5000000,
      amountINR: 550,
      paymentRef: "412345678901",
      utr: "412345678901",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
      timestamp: ts,
    })
  );

  // Bob cannot read Alice's order, Alice can list her own orders
  await assertFails(bobDb.collection("rechargeOrders").doc("ord_valid_1").get());
  await assertSucceeds(
    aliceDb.collection("rechargeOrders").where("uid", "==", ALICE_UID).get()
  );

  // Non-admin cannot self-approve order
  await assertFails(
    aliceOrderRef.update({
      status: "approved",
      reviewedByUid: ALICE_UID,
      updatedAt: pastTs(500),
    })
  );

  // Admin can list all pending orders and atomically credit Alice (diamonds + coins) + mark approved
  await assertSucceeds(
    adminDb.collection("rechargeOrders").where("status", "==", "pending").get()
  );
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    diamonds: 1200 + 5000000,
    coins: 1200 + 5000000,
    updatedAt: pastTs(500),
  });
  approveBatch.update(adminDb.collection("rechargeOrders").doc("ord_valid_1"), {
    status: "approved",
    reviewedByUid: ADMIN_UID,
    updatedAt: pastTs(500),
  });
  await assertSucceeds(approveBatch.commit());

  // Admin cannot double-approve an already approved order
  await assertFails(
    adminDb.collection("rechargeOrders").doc("ord_valid_1").update({
      status: "approved",
      reviewedByUid: ADMIN_UID,
      updatedAt: pastTs(100),
    })
  );

  // Admin cannot mutate non-wallet profile fields of Alice
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      nickname: "Hacked",
      updatedAt: pastTs(100),
    })
  );
});

test("Permanent 7-digit /userIds index enforces uniqueness, ownership, immutability, and no listing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTs(2000);
  const aliceNumericId = "5048291";
  const badNumericId = "0482910"; // leading zero invalid

  // Seed Alice profile with empty numericId first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      numericId: "",
    })
  );

  // Invalid format rejected
  await assertFails(
    aliceDb.collection("userIds").doc(badNumericId).set({
      numericId: badNumericId,
      authUid: ALICE_UID,
      nickname: "Aarav",
      initials: "AR",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot reserve a numericId containing PII (email)
  await assertFails(
    aliceDb.collection("userIds").doc(aliceNumericId).set({
      numericId: aliceNumericId,
      authUid: ALICE_UID,
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice atomically reserves her 7-digit numericId and writes it to /users/{uid}
  const reserveBatch = aliceDb.batch();
  reserveBatch.set(aliceDb.collection("userIds").doc(aliceNumericId), {
    numericId: aliceNumericId,
    authUid: ALICE_UID,
    nickname: "Aarav",
    initials: "AR",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    country: "India",
    bio: "Live in Voice Club",
    genderAge: "♂ 24",
    createdAt: ts,
    updatedAt: ts,
  });
  reserveBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    numericId: aliceNumericId,
    updatedAt: pastTs(1000),
  });
  await assertSucceeds(reserveBatch.commit());

  // Unauthenticated get fails; signed-in get succeeds; list & delete fail
  await assertFails(anonDb.collection("userIds").doc(aliceNumericId).get());
  await assertSucceeds(bobDb.collection("userIds").doc(aliceNumericId).get());
  await assertFails(bobDb.collection("userIds").get());
  await assertFails(aliceDb.collection("userIds").doc(aliceNumericId).delete());

  // Duplicate create by Bob fails
  await assertFails(
    bobDb.collection("userIds").doc(aliceNumericId).set({
      numericId: aliceNumericId,
      authUid: BOB_UID,
      nickname: "Bob",
      initials: "BO",
      createdAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );

  // Owner can update display fields while preserving immutable authUid/numericId/createdAt
  await assertSucceeds(
    aliceDb.collection("userIds").doc(aliceNumericId).update({
      nickname: "Aarav Pro",
      updatedAt: pastTs(500),
    })
  );
  // Owner cannot change authUid or createdAt on /userIds
  await assertFails(
    aliceDb.collection("userIds").doc(aliceNumericId).update({
      authUid: BOB_UID,
      updatedAt: pastTs(200),
    })
  );
  // Bob cannot update Alice's /userIds doc
  await assertFails(
    bobDb.collection("userIds").doc(aliceNumericId).update({
      nickname: "Hijacked",
      updatedAt: pastTs(200),
    })
  );

  // Once numericId is set on /users/{uid}, changing it must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      numericId: "9998887",
      updatedAt: pastTs(200),
    })
  );
});

test("Permanent 6-digit /roomIds index and room host immutability + rechargeOrder numericId tracking", async () => {
  const ADMIN_UID = "admin_uid_001";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "taufikahamad2005@gmail.com",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(2000);
  const roomNumericId = "847173";
  const aliceNumericId = "5048291";

  // Invalid 7-digit or leading-zero roomId rejected
  await assertFails(
    aliceDb.collection("roomIds").doc("047173").set({
      roomId: "047173",
      ownerId: ALICE_UID,
      hostNumericId: aliceNumericId,
      createdAt: ts,
    })
  );

  // Atomic room creation reserving /roomIds/{6-digit} and /rooms/{6-digit}
  const createRoomBatch = aliceDb.batch();
  createRoomBatch.set(aliceDb.collection("roomIds").doc(roomNumericId), {
    roomId: roomNumericId,
    ownerId: ALICE_UID,
    hostNumericId: aliceNumericId,
    createdAt: ts,
  });
  createRoomBatch.set(aliceDb.collection("rooms").doc(roomNumericId), {
    ...makeRoom(roomNumericId, ALICE_UID),
    voiceClubId: roomNumericId,
    hostAuthUid: ALICE_UID,
    hostNumericId: aliceNumericId,
    updatedAt: ts,
  });
  await assertSucceeds(createRoomBatch.commit());

  // Duplicate /roomIds create, list, update, and delete all fail
  await assertFails(
    bobDb.collection("roomIds").doc(roomNumericId).set({
      roomId: roomNumericId,
      ownerId: BOB_UID,
      hostNumericId: "6123456",
      createdAt: pastTs(500),
    })
  );
  await assertSucceeds(bobDb.collection("roomIds").doc(roomNumericId).get());
  await assertFails(bobDb.collection("roomIds").get());
  await assertFails(
    aliceDb.collection("roomIds").doc(roomNumericId).update({
      hostNumericId: "6123456",
    })
  );
  await assertFails(aliceDb.collection("roomIds").doc(roomNumericId).delete());

  // Updating room title succeeds, but changing hostAuthUid or hostNumericId fails
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomNumericId).update({
      title: "Golden Club Live",
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc(roomNumericId).update({
      hostAuthUid: BOB_UID,
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc(roomNumericId).update({
      hostNumericId: "6123456",
      updatedAt: pastTs(200),
    })
  );

  // rechargeOrder with matching authUid + 7-digit userNumericId succeeds; invalid userNumericId fails
  await assertFails(
    aliceDb.collection("rechargeOrders").doc("ord_bad_num_id").set({
      orderId: "ord_bad_num_id",
      uid: ALICE_UID,
      authUid: ALICE_UID,
      userNumericId: "12345",
      userEmail: "alice@example.com",
      username: "Aarav",
      packageId: "diamond_10l",
      baseCoins: 1000000,
      bonusCoins: 0,
      packageCoins: 1000000,
      packageDiamonds: 1000000,
      amountINR: 110,
      paymentRef: "987654321012",
      utr: "987654321012",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
      timestamp: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("rechargeOrders").doc("ord_with_num_id").set({
      orderId: "ord_with_num_id",
      uid: ALICE_UID,
      authUid: ALICE_UID,
      userNumericId: aliceNumericId,
      userEmail: "alice@example.com",
      username: "Aarav",
      packageId: "diamond_10l",
      baseCoins: 1000000,
      bonusCoins: 0,
      packageCoins: 1000000,
      packageDiamonds: 1000000,
      amountINR: 110,
      paymentRef: "987654321012",
      utr: "987654321012",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
      timestamp: ts,
    })
  );

  // Admin review preserves authUid & userNumericId; tampering fails
  await assertFails(
    adminDb.collection("rechargeOrders").doc("ord_with_num_id").update({
      status: "rejected",
      reviewedByUid: ADMIN_UID,
      userNumericId: "9999999",
      updatedAt: pastTs(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("rechargeOrders").doc("ord_with_num_id").update({
      status: "rejected",
      reviewedByUid: ADMIN_UID,
      updatedAt: pastTs(200),
    })
  );
});

test("User photoURL and Room roomAvatar enforce data URL format, size limits, and host/admin permissions", async () => {
  const ADMIN_UID = "admin_uid_001";
  const CHARLIE_UID = "charlie_789";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "TAUFIKAHAMAD2005@GMAIL.COM",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTs(2000);
  const validWebpDp = "data:image/webp;base64,UklGRh4AAABXRUJQVlA4TBEAAAAvAAAAAAfQ//73v/+BiOh/AAA=";
  const validJpegCover = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAAgGBgcGBQgHBwcJCQgK";

  // Valid photoURL on /users succeeds; http/https external URL and oversized data URL fail
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      photoURL: validWebpDp,
      numericId: "5048291",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoURL: "https://evil.example.com/avatar.png",
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoURL: "data:image/webp;base64," + "A".repeat(200010),
      updatedAt: pastTs(500),
    })
  );

  // Syncing photoURL to /userIds succeeds; bad URL fails
  await assertSucceeds(
    aliceDb.collection("userIds").doc("5048291").set({
      numericId: "5048291",
      authUid: ALICE_UID,
      nickname: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: validWebpDp,
      country: "India",
      bio: "Live in Voice Club",
      genderAge: "♂ 24",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("userIds").doc("5048291").update({
      photoURL: "javascript:alert(1)",
      updatedAt: pastTs(500),
    })
  );

  // Room created with valid roomAvatar succeeds; oversized or external URL fails
  const roomId = "739201";
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).set({
      ...makeRoom(roomId, ALICE_UID),
      hostAuthUid: ALICE_UID,
      hostNumericId: "5048291",
      roomAvatar: validJpegCover,
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc(roomId).update({
      roomAvatar: "http://example.com/cover.jpg",
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc(roomId).update({
      roomAvatar: "data:image/jpeg;base64," + "A".repeat(280010),
      updatedAt: pastTs(500),
    })
  );

  // Presence, Seat 1, and Chat message with photoURL succeed
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).collection("presence").doc(ALICE_UID).set({
      ...makePresence(roomId, ALICE_UID),
      photoURL: validWebpDp,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomId).collection("seats").doc("seat_1").set({
      ...makeSeat(roomId, 1, BOB_UID),
      photoURL: validWebpDp,
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).collection("messages").add({
      roomId,
      authorUid: ALICE_UID,
      authorName: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: validWebpDp,
      roleBadge: "Owner",
      text: "New DP synced!",
      giftLog: false,
      giftEmoji: "",
      createdAt: pastTs(),
    })
  );

  // Non-owner, non-Seat-1-host, non-admin (Charlie) CANNOT change roomAvatar
  await assertFails(
    charlieDb.collection("rooms").doc(roomId).update({
      roomAvatar: validWebpDp,
      updatedAt: pastTs(500),
    })
  );
  // Owner (Alice), Seat 1 Host (Bob), and Super Admin CAN change roomAvatar (including reset to "")
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).update({
      roomAvatar: validWebpDp,
      updatedAt: pastTs(400),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomId).update({
      roomAvatar: validJpegCover,
      updatedAt: pastTs(300),
    })
  );
  await assertSucceeds(
    adminDb.collection("rooms").doc(roomId).update({
      roomAvatar: "",
      updatedAt: pastTs(200),
    })
  );
});

test("Follow graph, global live presence, and SVIP 1-10 orders & admin grant rules", async () => {
  const ADMIN_UID = "admin_uid_001";
  const CHARLIE_UID = "charlie_789";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "TAUFIKAHAMAD2005@GMAIL.COM",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTs(2000);

  // Seed Alice & Bob profiles with svipLevel 0
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      numericId: "5048291",
      svipLevel: 0,
    })
  );
  await assertSucceeds(
    aliceDb.collection("userIds").doc("5048291").set({
      numericId: "5048291",
      authUid: ALICE_UID,
      nickname: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      svipLevel: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-admin CANNOT self-create or self-raise svipLevel > 0
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserProfile(BOB_UID),
      svipLevel: 5,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      svipLevel: 10,
      updatedAt: pastTs(1000),
    })
  );
  await assertFails(
    aliceDb.collection("userIds").doc("5048291").update({
      svipLevel: 3,
      updatedAt: pastTs(1000),
    })
  );

  // Follow/Followers: Alice follows Bob atomically
  const aliceFollowBatch = aliceDb.batch();
  aliceFollowBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID),
    {
      targetUid: BOB_UID,
      numericId: "6123456",
      nickname: "Bob",
      initials: "BO",
      avatarStartHex: 0xff10b981,
      avatarEndHex: 0xff059669,
      svipLevel: 0,
      createdAt: ts,
    }
  );
  aliceFollowBatch.set(
    aliceDb.collection("users").doc(BOB_UID).collection("followers").doc(ALICE_UID),
    {
      followerUid: ALICE_UID,
      numericId: "5048291",
      nickname: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      svipLevel: 0,
      createdAt: ts,
    }
  );
  await assertSucceeds(aliceFollowBatch.commit());

  // Signed-in users can read follow/follower lists for live counts; spoofed follower edge fails
  await assertSucceeds(
    charlieDb.collection("users").doc(BOB_UID).collection("followers").get()
  );
  await assertFails(
    charlieDb.collection("users").doc(BOB_UID).collection("followers").doc(ALICE_UID).set({
      followerUid: ALICE_UID,
      numericId: "5048291",
      nickname: "Spoof",
      initials: "SP",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      svipLevel: 0,
      createdAt: ts,
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("following").doc(CHARLIE_UID).set({
      targetUid: CHARLIE_UID,
      numericId: "7000001",
      nickname: "Charlie",
      initials: "CH",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      svipLevel: 0,
      createdAt: ts,
    })
  );

  // Global /presence/{userId}: owner upsert/delete allowed, non-owner denied, list online allowed
  await assertSucceeds(
    bobDb.collection("presence").doc(BOB_UID).set({
      userId: BOB_UID,
      numericId: "6123456",
      nickname: "Bob",
      initials: "BO",
      avatarStartHex: 0xff10b981,
      avatarEndHex: 0xff059669,
      svipLevel: 0,
      isOnline: true,
      currentRoomId: "847173",
      currentRoomTitle: "Sunset Lounge",
      lastActive: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("presence").where("isOnline", "==", true).get()
  );
  await assertSucceeds(aliceDb.collection("presence").doc(BOB_UID).get());
  await assertFails(anonDb.collection("presence").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("presence").get()); // unfiltered list denied
  await assertFails(
    charlieDb.collection("presence").doc(BOB_UID).update({
      currentRoomId: "999999",
      lastActive: pastTs(500),
    })
  );

  // SVIP Orders: reject tampered price and bad UTR
  await assertFails(
    aliceDb.collection("svipOrders").doc("svip_tampered").set({
      orderId: "svip_tampered",
      uid: ALICE_UID,
      authUid: ALICE_UID,
      userNumericId: "5048291",
      userEmail: "alice@example.com",
      username: "Aarav",
      svipLevel: 10,
      amountINR: 1000, // wrong price for SVIP 10
      paymentRef: "412345678901",
      utr: "412345678901",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("svipOrders").doc("svip_bad_utr").set({
      orderId: "svip_bad_utr",
      uid: ALICE_UID,
      authUid: ALICE_UID,
      userNumericId: "5048291",
      userEmail: "alice@example.com",
      username: "Aarav",
      svipLevel: 1,
      amountINR: 1000,
      paymentRef: "12345",
      utr: "12345",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid SVIP 1 (₹1,000) and SVIP 10 (₹19,599) orders succeed
  await assertSucceeds(
    aliceDb.collection("svipOrders").doc("svip_lvl1").set({
      orderId: "svip_lvl1",
      uid: ALICE_UID,
      authUid: ALICE_UID,
      userNumericId: "5048291",
      userEmail: "alice@example.com",
      username: "Aarav",
      svipLevel: 1,
      amountINR: 1000,
      paymentRef: "412345678901",
      utr: "412345678901",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("svipOrders").doc("svip_lvl10").set({
      orderId: "svip_lvl10",
      uid: ALICE_UID,
      authUid: ALICE_UID,
      userNumericId: "5048291",
      userEmail: "alice@example.com",
      username: "Aarav",
      svipLevel: 10,
      amountINR: 19599,
      paymentRef: "512345678901",
      utr: "512345678901",
      status: "pending",
      reviewedByUid: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or approve Alice's SVIP order; Alice cannot self-approve
  await assertFails(bobDb.collection("svipOrders").doc("svip_lvl10").get());
  await assertFails(
    aliceDb.collection("svipOrders").doc("svip_lvl10").update({
      status: "approved",
      reviewedByUid: ALICE_UID,
      updatedAt: pastTs(500),
    })
  );

  // Admin approves SVIP 10 order and atomically updates /users & /userIds svipLevel
  await assertSucceeds(
    adminDb.collection("svipOrders").where("status", "==", "pending").get()
  );
  const approveSvipBatch = adminDb.batch();
  approveSvipBatch.update(adminDb.collection("svipOrders").doc("svip_lvl10"), {
    status: "approved",
    reviewedByUid: ADMIN_UID,
    updatedAt: pastTs(500),
  });
  approveSvipBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    svipLevel: 10,
    updatedAt: pastTs(500),
  });
  approveSvipBatch.update(adminDb.collection("userIds").doc("5048291"), {
    svipLevel: 10,
    updatedAt: pastTs(500),
  });
  await assertSucceeds(approveSvipBatch.commit());

  // Admin direct SVIP grant (e.g., reset to 6) succeeds on /users & /userIds
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      svipLevel: 6,
      updatedAt: pastTs(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("userIds").doc("5048291").update({
      svipLevel: 6,
      updatedAt: pastTs(200),
    })
  );

  // SVIP entry banner message allowed for owner
  await assertSucceeds(
    aliceDb.collection("rooms").doc("847173").collection("messages").add({
      roomId: "847173",
      authorUid: ALICE_UID,
      authorName: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      roleBadge: "Member",
      text: "SVIP 6 Aarav has arrived in the room!",
      giftLog: false,
      giftEmoji: "",
      svipLevel: 6,
      entryBanner: true,
      createdAt: pastTs(),
    })
  );
});

test("SVIP 8-10 stealthMode and SVIP 7-10 Anti-Mute / Anti-Kick seat shield rules", async () => {
  const ADMIN_UID = "admin_uid_001";
  const OWNER_UID = "owner_001";
  const HOST_UID = "host_002";
  const SVIP6_UID = "svip6_003";
  const SVIP7_UID = "svip7_004";
  const SVIP8_UID = "svip8_005";

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "TAUFIKAHAMAD2005@GMAIL.COM",
      email_verified: true,
    })
    .firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const svip6Db = testEnv.authenticatedContext(SVIP6_UID).firestore();
  const svip7Db = testEnv.authenticatedContext(SVIP7_UID).firestore();
  const svip8Db = testEnv.authenticatedContext(SVIP8_UID).firestore();
  const ts = pastTs(2000);

  // Non-admin cannot create profile with stealthMode: true
  await assertFails(
    svip7Db.collection("users").doc(SVIP7_UID).set({
      ...makeUserProfile(SVIP7_UID),
      svipLevel: 0,
      stealthMode: true,
    })
  );

  // Seed SVIP 7 and SVIP 8 profiles (create with svipLevel 0, then admin grants tier)
  await assertSucceeds(
    svip7Db.collection("users").doc(SVIP7_UID).set({
      ...makeUserProfile(SVIP7_UID),
      svipLevel: 0,
      stealthMode: false,
    })
  );
  await assertSucceeds(
    svip8Db.collection("users").doc(SVIP8_UID).set({
      ...makeUserProfile(SVIP8_UID),
      svipLevel: 0,
      stealthMode: false,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(SVIP7_UID).update({
      svipLevel: 7,
      updatedAt: pastTs(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(SVIP8_UID).update({
      svipLevel: 8,
      updatedAt: pastTs(1000),
    })
  );

  // SVIP 7 CANNOT enable stealthMode
  await assertFails(
    svip7Db.collection("users").doc(SVIP7_UID).update({
      stealthMode: true,
      updatedAt: pastTs(500),
    })
  );
  // SVIP 8 CAN enable and disable stealthMode
  await assertSucceeds(
    svip8Db.collection("users").doc(SVIP8_UID).update({
      stealthMode: true,
      updatedAt: pastTs(500),
    })
  );
  await assertSucceeds(
    svip8Db.collection("users").doc(SVIP8_UID).update({
      stealthMode: false,
      updatedAt: pastTs(400),
    })
  );

  // Room owned by OWNER_UID, Seat 1 held by HOST_UID (regular moderator, NOT owner/admin)
  const roomId = "654321";
  await assertSucceeds(
    ownerDb.collection("rooms").doc(roomId).set({
      ...makeRoom(roomId, OWNER_UID),
      hostAuthUid: OWNER_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).collection("seats").doc("seat_1").set({
      ...makeSeat(roomId, 1, HOST_UID),
      svipLevel: 2,
    })
  );
  await assertSucceeds(
    svip6Db.collection("rooms").doc(roomId).collection("seats").doc("seat_2").set({
      ...makeSeat(roomId, 2, SVIP6_UID),
      svipLevel: 6,
    })
  );
  await assertSucceeds(
    svip7Db.collection("rooms").doc(roomId).collection("seats").doc("seat_3").set({
      ...makeSeat(roomId, 3, SVIP7_UID),
      svipLevel: 7,
    })
  );
  await assertSucceeds(
    svip8Db.collection("rooms").doc(roomId).collection("seats").doc("seat_4").set({
      ...makeSeat(roomId, 4, SVIP8_UID),
      svipLevel: 8,
    })
  );

  // Presence with stealthMode: true is accepted for SVIP 8
  await assertSucceeds(
    svip8Db.collection("rooms").doc(roomId).collection("presence").doc(SVIP8_UID).set({
      ...makePresence(roomId, SVIP8_UID),
      svipLevel: 8,
      stealthMode: true,
    })
  );

  // Regular Seat-1 host CAN mute SVIP 6 on seat_2
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).collection("seats").doc("seat_2").update({
      hostMuted: true,
      muted: true,
      updatedAt: pastTs(500),
    })
  );

  // Regular Seat-1 host CANNOT mute or kick SVIP 7 on seat_3
  await assertFails(
    hostDb.collection("rooms").doc(roomId).collection("seats").doc("seat_3").update({
      hostMuted: true,
      muted: true,
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    hostDb.collection("rooms").doc(roomId).collection("seats").doc("seat_3").update({
      occupantUid: "",
      occupantName: "",
      initials: "",
      peerId: "",
      svipLevel: 0,
      hostMuted: false,
      muted: false,
      updatedAt: pastTs(500),
    })
  );

  // Room Owner CAN override mute on SVIP 7 (seat_3)
  await assertSucceeds(
    ownerDb.collection("rooms").doc(roomId).collection("seats").doc("seat_3").update({
      hostMuted: true,
      muted: true,
      updatedAt: pastTs(400),
    })
  );

  // Super Admin CAN override kick on SVIP 8 (seat_4)
  await assertSucceeds(
    adminDb.collection("rooms").doc(roomId).collection("seats").doc("seat_4").update({
      occupantUid: "",
      occupantName: "",
      initials: "",
      peerId: "",
      svipLevel: 0,
      hostMuted: false,
      muted: false,
      updatedAt: pastTs(400),
    })
  );
});

test("Room /events entryEffect enforces anti-spoof SVIP tier, filtered listing, and immutability", async () => {
  const ADMIN_UID = "admin_evt_001";
  const REGULAR_UID = "regular_evt_002";
  const SVIP5_UID = "svip5_evt_003";
  const OTHER_UID = "other_evt_004";
  const roomId = "778899";

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "TAUFIKAHAMAD2005@GMAIL.COM",
      email_verified: true,
    })
    .firestore();
  const regularDb = testEnv.authenticatedContext(REGULAR_UID).firestore();
  const svip5Db = testEnv.authenticatedContext(SVIP5_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  const makeEntryEvent = (senderUid, svipLevel, overrides = {}) => ({
    roomId,
    type: "entryEffect",
    senderUid,
    senderName: "Aarav",
    initials: "AR",
    avatarStartHex: 0xfff59e0b,
    avatarEndHex: 0xffd97706,
    photoURL: "",
    svipLevel,
    createdAt: pastTs(500),
    ...overrides,
  });

  // Seed user docs (non-admin starts at svipLevel 0; admin promotes SVIP5_UID to 5)
  await assertSucceeds(
    regularDb.collection("users").doc(REGULAR_UID).set({
      ...makeUserProfile(REGULAR_UID),
      svipLevel: 0,
    })
  );
  await assertSucceeds(
    svip5Db.collection("users").doc(SVIP5_UID).set({
      ...makeUserProfile(SVIP5_UID),
      svipLevel: 0,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(SVIP5_UID).update({
      svipLevel: 5,
      updatedAt: pastTs(400),
    })
  );

  // Regular user (svipLevel 0) CANNOT spoof SVIP 1 or SVIP 10 entry event
  await assertFails(
    regularDb.collection("rooms").doc(roomId).collection("events").doc("evt_spoof_1").set(
      makeEntryEvent(REGULAR_UID, 1)
    )
  );
  await assertFails(
    regularDb.collection("rooms").doc(roomId).collection("events").doc("evt_spoof_10").set(
      makeEntryEvent(REGULAR_UID, 10)
    )
  );

  // SVIP 5 user CANNOT spoof SVIP 6 entry event
  await assertFails(
    svip5Db.collection("rooms").doc(roomId).collection("events").doc("evt_svip5_spoof6").set(
      makeEntryEvent(SVIP5_UID, 6)
    )
  );

  // Invalid type or spoofed senderUid is DENIED
  await assertFails(
    svip5Db.collection("rooms").doc(roomId).collection("events").doc("evt_bad_type").set(
      makeEntryEvent(SVIP5_UID, 5, { type: "otherEvent" })
    )
  );
  await assertFails(
    regularDb.collection("rooms").doc(roomId).collection("events").doc("evt_bad_sender").set(
      makeEntryEvent(SVIP5_UID, 5)
    )
  );

  // Invalid svipLevel bounds (0 or 11) are DENIED even for admin
  await assertFails(
    adminDb.collection("rooms").doc(roomId).collection("events").doc("evt_lvl_0").set(
      makeEntryEvent(ADMIN_UID, 0)
    )
  );
  await assertFails(
    adminDb.collection("rooms").doc(roomId).collection("events").doc("evt_lvl_11").set(
      makeEntryEvent(ADMIN_UID, 11)
    )
  );

  // Unauthenticated create is DENIED
  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    anonDb.collection("rooms").doc(roomId).collection("events").doc("evt_unauth").set(
      makeEntryEvent(SVIP5_UID, 5)
    )
  );

  // SVIP 5 user CAN broadcast SVIP 5 and lower tier (e.g., 3) entry events
  await assertSucceeds(
    svip5Db.collection("rooms").doc(roomId).collection("events").doc("evt_svip5_ok").set(
      makeEntryEvent(SVIP5_UID, 5)
    )
  );
  await assertSucceeds(
    svip5Db.collection("rooms").doc(roomId).collection("events").doc("evt_svip3_ok").set(
      makeEntryEvent(SVIP5_UID, 3)
    )
  );

  // Super Admin CAN broadcast SVIP 10 entry event even without a /users/{adminUid} doc
  await assertSucceeds(
    adminDb.collection("rooms").doc(roomId).collection("events").doc("evt_admin_10").set(
      makeEntryEvent(ADMIN_UID, 10, { senderName: "Emperor" })
    )
  );

  // Filtered list query succeeds for signed-in users; unfiltered list is DENIED
  await assertSucceeds(
    otherDb.collection("rooms").doc(roomId).collection("events")
      .where("roomId", "==", roomId)
      .where("type", "==", "entryEffect")
      .get()
  );
  await assertFails(
    otherDb.collection("rooms").doc(roomId).collection("events").get()
  );

  // Events are immutable: update and delete are DENIED even for sender and admin
  await assertFails(
    svip5Db.collection("rooms").doc(roomId).collection("events").doc("evt_svip5_ok").update({
      svipLevel: 1,
    })
  );
  await assertFails(
    adminDb.collection("rooms").doc(roomId).collection("events").doc("evt_admin_10").delete()
  );
});

test("10-Tier Nobility state, mirrored rank, admin assignment, and global announcements", async () => {
  const PLAYER_UID = "nobel_player_1";
  const OTHER_UID = "nobel_other_2";
  const ADMIN_UID = "nobel_admin_3";
  const NUMERIC_ID = "7384920";
  const roomId = "room_sunset";

  const playerDb = testEnv.authenticatedContext(PLAYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "taufikahamad2005@gmail.com",
    email_verified: true,
  }).firestore();

  const nowMs = Date.now();
  const makeNobility = (uid, rankIndex = 1, rankName = "Knight", extra = {}) => ({
    userId: uid,
    rankIndex,
    rankName,
    totalExp: 50000,
    monthlyExp: 25000,
    cycleStartAtMs: nowMs,
    cycleEndsAtMs: nowMs + 30 * 24 * 60 * 60 * 1000,
    protectedBadge: true,
    updatedAt: pastTs(200),
    ...extra,
  });

  // Seed user profile & userIds index
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).set({
      ...makeUserProfile(PLAYER_UID),
      numericId: NUMERIC_ID,
      nobilityRank: 0,
    })
  );
  await assertSucceeds(
    playerDb.collection("userIds").doc(NUMERIC_ID).set({
      numericId: NUMERIC_ID,
      authUid: PLAYER_UID,
      nickname: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: "",
      country: "India",
      bio: "Live",
      genderAge: "✦ Live",
      svipLevel: 0,
      nobilityRank: 0,
      createdAt: pastTs(400),
      updatedAt: pastTs(400),
    })
  );

  // Owner CAN write and read /users/{uid}/nobility/current
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").set(
      makeNobility(PLAYER_UID, 1, "Knight")
    )
  );
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").get()
  );

  // Other user CANNOT read or overwrite someone else's nobility doc
  await assertFails(
    otherDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").get()
  );
  await assertFails(
    otherDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").set(
      makeNobility(PLAYER_UID, 10, "SS-King")
    )
  );

  // Out-of-bounds rankIndex (11) or negative EXP is DENIED
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").set(
      makeNobility(PLAYER_UID, 11, "Invalid")
    )
  );
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").set(
      makeNobility(PLAYER_UID, 1, "Knight", { totalExp: -10 })
    )
  );

  // Super Admin CAN read, assign SS-King (10), and mirror nobilityRank on /users & /userIds
  await assertSucceeds(
    adminDb.collection("users").doc(PLAYER_UID).collection("nobility").doc("current").set(
      makeNobility(PLAYER_UID, 10, "SS-King", { totalExp: 250000000 })
    )
  );
  await assertSucceeds(
    adminDb.collection("users").doc(PLAYER_UID).update({
      nobilityRank: 10,
      updatedAt: pastTs(100),
    })
  );
  await assertSucceeds(
    adminDb.collection("userIds").doc(NUMERIC_ID).update({
      nobilityRank: 10,
      updatedAt: pastTs(100),
    })
  );

  // Other non-admin CANNOT alter player's nobilityRank on /users or /userIds
  await assertFails(
    otherDb.collection("users").doc(PLAYER_UID).update({
      nobilityRank: 0,
      updatedAt: pastTs(50),
    })
  );
  await assertFails(
    otherDb.collection("userIds").doc(NUMERIC_ID).update({
      nobilityRank: 0,
      updatedAt: pastTs(50),
    })
  );

  // Mirrored nobilityRank on presence, messages, and seats
  await assertSucceeds(
    playerDb.collection("rooms").doc(roomId).collection("presence").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      roomId,
      nickname: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      country: "India",
      bio: "Live",
      genderAge: "✦ Live",
      peerId: "",
      svipLevel: 0,
      nobilityRank: 10,
      online: true,
      lastSeenAt: pastTs(100),
    })
  );
  await assertFails(
    playerDb.collection("rooms").doc(roomId).collection("presence").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      roomId,
      nickname: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      country: "India",
      bio: "Live",
      genderAge: "✦ Live",
      peerId: "",
      svipLevel: 0,
      nobilityRank: 12,
      online: true,
      lastSeenAt: pastTs(100),
    })
  );
  await assertSucceeds(
    playerDb.collection("rooms").doc(roomId).collection("messages").add({
      roomId,
      authorUid: PLAYER_UID,
      authorName: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      roleBadge: "Member",
      text: "Hello Royal Club!",
      giftLog: false,
      giftEmoji: "",
      nobilityRank: 10,
      createdAt: pastTs(100),
    })
  );

  // Global Announcements: signed-in create/read OK; spoofed senderUid, bad rank, update/delete DENIED
  const makeAnn = (senderUid, rankIndex = 8, rankName = "King") => ({
    type: "nobilityAscension",
    senderUid,
    username: "Aarav",
    numericId: NUMERIC_ID,
    rankIndex,
    rankName,
    message: `Aarav has ascended to the Royal Nobility of ${rankName}!`,
    createdAt: pastTs(100),
  });
  await assertSucceeds(
    playerDb.collection("globalAnnouncements").doc("ann_1").set(makeAnn(PLAYER_UID, 8, "King"))
  );
  await assertSucceeds(
    playerDb.collection("globalAnnouncements").doc("ann_megawin").set({
      type: "megaWin",
      senderUid: PLAYER_UID,
      username: "Aarav",
      numericId: NUMERIC_ID,
      rankIndex: 0,
      rankName: "Greedy Wheel",
      message: "MEGA WIN! Aarav won 135M Diamonds in Greedy Wheel!",
      createdAt: pastTs(100),
    })
  );
  await assertSucceeds(
    otherDb.collection("globalAnnouncements").doc("ann_1").get()
  );
  await assertFails(
    otherDb.collection("globalAnnouncements").doc("ann_spoof").set(makeAnn(PLAYER_UID, 8, "King"))
  );
  await assertFails(
    playerDb.collection("globalAnnouncements").doc("ann_bad_rank").set(makeAnn(PLAYER_UID, 0, "None"))
  );
  await assertFails(
    playerDb.collection("globalAnnouncements").doc("ann_1").update({ rankIndex: 10 })
  );
  await assertFails(
    adminDb.collection("globalAnnouncements").doc("ann_1").delete()
  );
});

test("1-on-1 DM Message Request, 1-message limit, Accept/Decline/Block, and participant privacy", async () => {
  const CHARLIE_UID = "charlie_dm_3";
  const DAVE_UID = "dave_dm_4";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();

  const makeChatId = (u1, u2) => (u1 < u2 ? `${u1}__${u2}` : `${u2}__${u1}`);
  const makeChatDoc = (chatId, requesterUid, recipientUid, text, ts) => {
    const [aUid, bUid] = [requesterUid, recipientUid].sort();
    return {
      chatId,
      participants: [aUid, bUid],
      status: "pending",
      requestedBy: requesterUid,
      recipientUid,
      firstMessageSent: true,
      lastMessageText: text,
      lastMessageType: "text",
      lastSenderUid: requesterUid,
      lastMessageAt: ts,
      createdAt: ts,
      updatedAt: ts,
      aUid,
      aName: "Player A",
      aNumericId: "5048291",
      aInitials: "PA",
      aAvatarStartHex: 0xff3b82f6,
      aAvatarEndHex: 0xff8b5cf6,
      aPhotoURL: "",
      aSvipLevel: 3,
      aNobilityRank: 2,
      bUid,
      bName: "Player B",
      bNumericId: "6123456",
      bInitials: "PB",
      bAvatarStartHex: 0xff10b981,
      bAvatarEndHex: 0xff059669,
      bPhotoURL: "",
      bSvipLevel: 0,
      bNobilityRank: 0,
    };
  };
  const makeMsg = (chatId, messageId, senderUid, text, messageType = "text", inviteRoomId = "", inviteRoomTitle = "", ts = pastTs(200)) => ({
    messageId,
    chatId,
    senderUid,
    senderName: "Player",
    text,
    messageType,
    inviteRoomId,
    inviteRoomTitle,
    createdAt: ts,
  });

  // 1. Alice sends 1st Message Request to Bob atomically (status: pending + intro_request_msg)
  const abChatId = makeChatId(ALICE_UID, BOB_UID);
  const ts1 = pastTs(800);
  const reqBatch = aliceDb.batch();
  reqBatch.set(aliceDb.collection("privateChats").doc(abChatId), makeChatDoc(abChatId, ALICE_UID, BOB_UID, "Hi Bob!", ts1));
  reqBatch.set(
    aliceDb.collection("privateChats").doc(abChatId).collection("messages").doc("intro_request_msg"),
    makeMsg(abChatId, "intro_request_msg", ALICE_UID, "Hi Bob!", "text", "", "", ts1)
  );
  await assertSucceeds(reqBatch.commit());

  // 2. Non-participant (Charlie) CANNOT read chat or messages or list Alice's chats
  await assertFails(charlieDb.collection("privateChats").doc(abChatId).get());
  await assertFails(
    charlieDb.collection("privateChats").doc(abChatId).collection("messages").where("chatId", "==", abChatId).get()
  );
  await assertFails(
    charlieDb.collection("privateChats").where("participants", "array-contains", ALICE_UID).get()
  );

  // 3. Alice CANNOT send a 2nd message or roomInvite while status === 'pending'
  await assertFails(
    aliceDb.collection("privateChats").doc(abChatId).collection("messages").doc("msg_second").set(
      makeMsg(abChatId, "msg_second", ALICE_UID, "Second message!", "text")
    )
  );
  await assertFails(
    aliceDb.collection("privateChats").doc(abChatId).collection("messages").doc("msg_invite").set(
      makeMsg(abChatId, "msg_invite", ALICE_UID, "Join my room!", "roomInvite", "847173", "Sunset Lounge")
    )
  );

  // 4. Alice CANNOT self-accept her own request
  await assertFails(
    aliceDb.collection("privateChats").doc(abChatId).update({
      status: "accepted",
      lastMessageText: "Request accepted — you can now chat freely.",
      lastMessageType: "system",
      lastSenderUid: ALICE_UID,
      lastMessageAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );

  // 5. Bob (recipient) accepts atomically + writes sys_accepted notice
  const acceptTs = pastTs(400);
  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("privateChats").doc(abChatId), {
    status: "accepted",
    lastMessageText: "Request accepted — you can now chat freely.",
    lastMessageType: "system",
    lastSenderUid: BOB_UID,
    lastMessageAt: acceptTs,
    updatedAt: acceptTs,
  });
  acceptBatch.set(
    bobDb.collection("privateChats").doc(abChatId).collection("messages").doc("sys_accepted"),
    makeMsg(abChatId, "sys_accepted", BOB_UID, "Request accepted — you can now chat freely.", "system", "", "", acceptTs)
  );
  await assertSucceeds(acceptBatch.commit());

  // 6. Once accepted, both participants can send unlimited text & roomInvite messages
  const msgTs = pastTs(200);
  const aliceSendBatch = aliceDb.batch();
  aliceSendBatch.set(
    aliceDb.collection("privateChats").doc(abChatId).collection("messages").doc("msg_open_1"),
    makeMsg(abChatId, "msg_open_1", ALICE_UID, "Join Sunset Lounge!", "roomInvite", "847173", "Sunset Lounge", msgTs)
  );
  aliceSendBatch.update(aliceDb.collection("privateChats").doc(abChatId), {
    lastMessageText: "Room Invite: Sunset Lounge (ID: 847173)",
    lastMessageType: "roomInvite",
    lastSenderUid: ALICE_UID,
    lastMessageAt: msgTs,
    updatedAt: msgTs,
  });
  await assertSucceeds(aliceSendBatch.commit());
  await assertSucceeds(
    bobDb.collection("privateChats").doc(abChatId).collection("messages").where("chatId", "==", abChatId).get()
  );

  // 7. Decline flow: Alice sends request to Charlie, Charlie declines -> locked
  const acChatId = makeChatId(ALICE_UID, CHARLIE_UID);
  const acBatch = aliceDb.batch();
  acBatch.set(aliceDb.collection("privateChats").doc(acChatId), makeChatDoc(acChatId, ALICE_UID, CHARLIE_UID, "Hey Charlie", ts1));
  acBatch.set(
    aliceDb.collection("privateChats").doc(acChatId).collection("messages").doc("intro_request_msg"),
    makeMsg(acChatId, "intro_request_msg", ALICE_UID, "Hey Charlie", "text", "", "", ts1)
  );
  await assertSucceeds(acBatch.commit());
  await assertSucceeds(
    charlieDb.collection("privateChats").doc(acChatId).update({
      status: "declined",
      lastMessageText: "Message request declined.",
      lastMessageType: "system",
      lastSenderUid: CHARLIE_UID,
      lastMessageAt: pastTs(300),
      updatedAt: pastTs(300),
    })
  );
  await assertFails(
    aliceDb.collection("privateChats").doc(acChatId).collection("messages").doc("msg_after_decline").set(
      makeMsg(acChatId, "msg_after_decline", ALICE_UID, "Still there?")
    )
  );

  // 8. Block flow: Bob blocks Dave -> private blockedUsers doc + permanent block on new requests
  const blockTs = pastTs(300);
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("blockedUsers").doc(DAVE_UID).set({
      blockerUid: BOB_UID,
      blockedUid: DAVE_UID,
      blockedName: "Dave",
      blockedNumericId: "7001122",
      createdAt: blockTs,
    })
  );
  // Dave cannot read Bob's blockedUsers list
  await assertFails(
    daveDb.collection("users").doc(BOB_UID).collection("blockedUsers").doc(DAVE_UID).get()
  );
  // Blocked Dave is permanently denied from sending a new Message Request to Bob
  const dbChatId = makeChatId(DAVE_UID, BOB_UID);
  await assertFails(
    daveDb.collection("privateChats").doc(dbChatId).set(
      makeChatDoc(dbChatId, DAVE_UID, BOB_UID, "Spam msg", pastTs(100))
    )
  );
  // Delete on privateChats is strictly forbidden
  await assertFails(bobDb.collection("privateChats").doc(abChatId).delete());
});

test("Room & Global Top Gifters Leaderboards (Daily & Weekly) enforce owner writes, monotonic diamonds, date/week keys, and SVIP anti-spoof", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const dateKey = "2026-12-22";
  const weekKey = "2026-W52";
  const roomId = "room_sunset";

  // Seed Alice's profile with svipLevel: 3 and Bob's with svipLevel: 0
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      svipLevel: 3,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserProfile(BOB_UID),
      svipLevel: 0,
    });
  });

  const makeEntry = (uid, name, totalDiamonds, svipLevel = 0, nobilityRank = "None") => ({
    uid,
    name,
    numericId: "5048291",
    photoURL: "",
    initials: "AR",
    avatarStartHex: 0xff3b82f6,
    avatarEndHex: 0xff8b5cf6,
    svipLevel,
    nobilityRank,
    totalDiamonds,
    updatedAt: pastTs(500),
  });

  const roomDailyRef = (db, uid) =>
    db.collection("leaderboards").doc("rooms").collection(roomId).doc("daily").collection(dateKey).doc(uid);
  const roomWeeklyRef = (db, uid) =>
    db.collection("leaderboards").doc("rooms").collection(roomId).doc("weekly").collection(weekKey).doc(uid);
  const globalDailyRef = (db, uid) =>
    db.collection("leaderboards").doc("global").collection("all").doc("daily").collection(dateKey).doc(uid);
  const globalWeeklyRef = (db, uid) =>
    db.collection("leaderboards").doc("global").collection("all").doc("weekly").collection(weekKey).doc(uid);

  // 1. Atomic WriteBatch create across all 4 paths succeeds for Alice (svipLevel 3 matches user doc)
  const createBatch = aliceDb.batch();
  const aliceInitial = makeEntry(ALICE_UID, "Aarav", 50000, 3, "Knight");
  createBatch.set(roomDailyRef(aliceDb, ALICE_UID), aliceInitial);
  createBatch.set(roomWeeklyRef(aliceDb, ALICE_UID), aliceInitial);
  createBatch.set(globalDailyRef(aliceDb, ALICE_UID), aliceInitial);
  createBatch.set(globalWeeklyRef(aliceDb, ALICE_UID), aliceInitial);
  await assertSucceeds(createBatch.commit());

  // 2. Monotonic increment update across all 4 paths succeeds for Alice
  const updateBatch = aliceDb.batch();
  const aliceUpdated = makeEntry(ALICE_UID, "Aarav", 150000, 3, "Baron");
  updateBatch.set(roomDailyRef(aliceDb, ALICE_UID), aliceUpdated, { merge: true });
  updateBatch.set(roomWeeklyRef(aliceDb, ALICE_UID), aliceUpdated, { merge: true });
  updateBatch.set(globalDailyRef(aliceDb, ALICE_UID), aliceUpdated, { merge: true });
  updateBatch.set(globalWeeklyRef(aliceDb, ALICE_UID), aliceUpdated, { merge: true });
  await assertSucceeds(updateBatch.commit());

  // 3. Signed-in Bob can get & orderBy list all 4 paths
  await assertSucceeds(roomDailyRef(bobDb, ALICE_UID).get());
  await assertSucceeds(
    bobDb.collection("leaderboards").doc("rooms").collection(roomId).doc("daily").collection(dateKey)
      .orderBy("totalDiamonds", "desc").limit(50).get()
  );
  await assertSucceeds(
    bobDb.collection("leaderboards").doc("global").collection("all").doc("weekly").collection(weekKey)
      .orderBy("totalDiamonds", "desc").limit(50).get()
  );

  // 4. Unauthenticated read MUST fail
  await assertFails(roomDailyRef(unauthDb, ALICE_UID).get());
  await assertFails(globalDailyRef(unauthDb, ALICE_UID).get());

  // 5. Cross-user write MUST fail
  await assertFails(roomDailyRef(bobDb, ALICE_UID).set(makeEntry(ALICE_UID, "Tampered", 999999, 0)));
  await assertFails(globalWeeklyRef(bobDb, ALICE_UID).set(makeEntry(ALICE_UID, "Tampered", 999999, 0)));

  // 6. Decreasing totalDiamonds on update MUST fail
  await assertFails(roomDailyRef(aliceDb, ALICE_UID).set(makeEntry(ALICE_UID, "Aarav", 10000, 3, "Knight"), { merge: true }));
  await assertFails(globalDailyRef(aliceDb, ALICE_UID).set(makeEntry(ALICE_UID, "Aarav", 10000, 3, "Knight"), { merge: true }));

  // 7. Invalid dateKey / weekKey MUST fail
  await assertFails(
    aliceDb.collection("leaderboards").doc("rooms").collection(roomId).doc("daily").collection("2026-12").doc(ALICE_UID)
      .set(makeEntry(ALICE_UID, "Aarav", 1000, 3))
  );
  await assertFails(
    aliceDb.collection("leaderboards").doc("global").collection("all").doc("weekly").collection("2026-52").doc(ALICE_UID)
      .set(makeEntry(ALICE_UID, "Aarav", 1000, 3))
  );

  // 8. SVIP spoofing (Bob claims svipLevel 9 while user doc has 0) MUST fail
  await assertFails(roomDailyRef(bobDb, BOB_UID).set(makeEntry(BOB_UID, "Bob", 5000, 9)));
  await assertFails(globalDailyRef(bobDb, BOB_UID).set(makeEntry(BOB_UID, "Bob", 5000, 9)));

  // 9. Deleting leaderboard entries is strictly forbidden
  await assertFails(roomDailyRef(aliceDb, ALICE_UID).delete());
  await assertFails(globalWeeklyRef(aliceDb, ALICE_UID).delete());
});

test("Royal Boutique Style Store: owner-only frame/theme inventories, equippedFrame propagation, and host/admin-only room backgroundThemeId", async () => {
  const ADMIN_UID = "admin_uid_001";
  const CHARLIE_UID = "charlie_boutique_3";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "taufikahamad2005@gmail.com",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTs(1500);
  const roomId = "room_boutique_1";

  // Seed Alice profile & room owned by Alice
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      equippedFrame: "golden_laurel",
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).set({
      ...makeRoom(roomId, ALICE_UID),
      backgroundThemeId: "obsidian_gold_palace",
    })
  );

  // 1. Owner writes & reads /users/{uid}/inventory/frames and /themes
  const framesRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("frames");
  const themesRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("themes");
  await assertSucceeds(
    framesRef.set({
      userId: ALICE_UID,
      ownedFrameIds: ["golden_laurel", "imperial_ssking"],
      frameExpiriesMs: { golden_laurel: 0, imperial_ssking: Date.now() + 86400000 * 30 },
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    themesRef.set({
      userId: ALICE_UID,
      ownedThemeIds: ["obsidian_gold_palace", "midnight_royal_starfield"],
      themeExpiriesMs: { obsidian_gold_palace: 0, midnight_royal_starfield: 0 },
      updatedAt: ts,
    })
  );
  await assertSucceeds(framesRef.get());
  await assertSucceeds(themesRef.get());

  // 2. Cross-user read/write, invalid inventory doc ID, and delete MUST fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory").doc("frames").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory").doc("themes").set({
      userId: ALICE_UID,
      ownedThemeIds: ["emerald_sultanate"],
      themeExpiriesMs: { emerald_sultanate: 0 },
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("weapons").set({
      userId: ALICE_UID,
      ownedFrameIds: [],
      frameExpiriesMs: {},
      updatedAt: ts,
    })
  );
  await assertFails(framesRef.delete());

  // 3. equippedFrame allowed on users, presence, seats, messages, and leaderboards
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedFrame: "imperial_ssking",
      updatedAt: pastTs(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).collection("presence").doc(ALICE_UID).set({
      ...makePresence(roomId, ALICE_UID),
      equippedFrame: "imperial_ssking",
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomId).collection("seats").doc("seat_1").set({
      ...makeSeat(roomId, 1, BOB_UID),
      equippedFrame: "crimson_dragon",
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).collection("messages").add({
      roomId,
      authorUid: ALICE_UID,
      authorName: "Aarav",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      roleBadge: "Owner",
      text: "Check out my new frame!",
      giftLog: false,
      giftEmoji: "",
      equippedFrame: "imperial_ssking",
      createdAt: pastTs(400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboards").doc("global").collection("all").doc("daily").collection("2026-12-22").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Aarav",
      numericId: "5048291",
      photoURL: "",
      initials: "AR",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      svipLevel: 0,
      nobilityRank: "Knight",
      equippedFrame: "imperial_ssking",
      totalDiamonds: 50000,
      updatedAt: pastTs(400),
    })
  );

  // 4. Room backgroundThemeId: Owner (Alice), Seat 1 Host (Bob), and Super Admin CAN apply valid theme
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomId).update({
      backgroundThemeId: "crimson_velvet_vip",
      updatedAt: pastTs(400),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomId).update({
      backgroundThemeId: "emerald_sultanate",
      updatedAt: pastTs(300),
    })
  );
  await assertSucceeds(
    adminDb.collection("rooms").doc(roomId).update({
      backgroundThemeId: "celestial_imperial_aurora",
      updatedAt: pastTs(200),
    })
  );

  // 5. Non-host (Charlie) and invalid theme enum MUST fail
  await assertFails(
    charlieDb.collection("rooms").doc(roomId).update({
      backgroundThemeId: "midnight_royal_starfield",
      updatedAt: pastTs(100),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc(roomId).update({
      backgroundThemeId: "neon_invalid_theme",
      updatedAt: pastTs(100),
    })
  );
});

test("7-Day Daily Check-in Streak & Daily VIP Tasks enforce owner-only access, valid date keys, streak bounds, and no deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTs(1500);
  const dateKey = "2026-12-22";

  // Seed Alice profile for atomic reward claim batch
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID))
  );

  const checkInRef = (db, uid) =>
    db.collection("users").doc(uid).collection("dailyCheckIn").doc("state");
  const tasksRef = (db, uid, dk = dateKey) =>
    db.collection("users").doc(uid).collection("dailyTasks").doc(dk);

  // 1. Atomic Day 7 check-in batch (streak + diamonds + Golden Laurel 3-day trial frame) succeeds
  const claimDay7Batch = aliceDb.batch();
  claimDay7Batch.set(checkInRef(aliceDb, ALICE_UID), {
    userId: ALICE_UID,
    streakDay: 7,
    lastClaimDate: dateKey,
    totalClaims: 7,
    updatedAt: ts,
  });
  claimDay7Batch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("frames"),
    {
      userId: ALICE_UID,
      ownedFrameIds: ["golden_laurel"],
      frameExpiriesMs: { golden_laurel: Date.now() + 3 * 86400000 },
      updatedAt: ts,
    },
    { merge: true }
  );
  claimDay7Batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    diamonds: 21200,
    updatedAt: ts,
  });
  await assertSucceeds(claimDay7Batch.commit());
  await assertSucceeds(checkInRef(aliceDb, ALICE_UID).get());

  // 2. Daily VIP Tasks create, progress update, and atomic claim succeed
  await assertSucceeds(
    tasksRef(aliceDb, ALICE_UID).set({
      userId: ALICE_UID,
      dateKey,
      roomMinutes: 10,
      giftCount: 1,
      deliciousRounds: 1,
      socialActions: 1,
      claimedTaskIds: ["stay_10m", "send_gift"],
      updatedAt: pastTs(500),
    })
  );
  await assertSucceeds(tasksRef(aliceDb, ALICE_UID).get());

  // 3. Cross-user & unauthenticated read/write MUST fail
  await assertFails(checkInRef(bobDb, ALICE_UID).get());
  await assertFails(checkInRef(unauthDb, ALICE_UID).get());
  await assertFails(tasksRef(bobDb, ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dailyTasks").doc(dateKey).set({
      userId: ALICE_UID,
      dateKey,
      roomMinutes: 10,
      giftCount: 1,
      deliciousRounds: 1,
      socialActions: 1,
      claimedTaskIds: [],
      updatedAt: pastTs(300),
    })
  );

  // 4. Invalid streakDay (8), bad dateKey, invalid doc ID, over-sized claimedTaskIds, and delete MUST fail
  await assertFails(
    checkInRef(aliceDb, ALICE_UID).set({
      userId: ALICE_UID,
      streakDay: 8,
      lastClaimDate: dateKey,
      totalClaims: 8,
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCheckIn").doc("other").set({
      userId: ALICE_UID,
      streakDay: 1,
      lastClaimDate: dateKey,
      totalClaims: 1,
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    tasksRef(aliceDb, ALICE_UID, "2026-12").set({
      userId: ALICE_UID,
      dateKey: "2026-12",
      roomMinutes: 1,
      giftCount: 0,
      deliciousRounds: 0,
      socialActions: 0,
      claimedTaskIds: [],
      updatedAt: pastTs(200),
    })
  );
  await assertFails(
    tasksRef(aliceDb, ALICE_UID).set({
      userId: ALICE_UID,
      dateKey,
      roomMinutes: 10,
      giftCount: 1,
      deliciousRounds: 1,
      socialActions: 1,
      claimedTaskIds: ["a", "b", "c", "d", "e"],
      updatedAt: pastTs(200),
    })
  );
  await assertFails(checkInRef(aliceDb, ALICE_UID).delete());
  await assertFails(tasksRef(aliceDb, ALICE_UID).delete());
});

test("Global /presence/{uid} accepts valid equippedFrame and rejects oversized/invalid values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(1000);

  const validPresence = {
    userId: ALICE_UID,
    numericId: "5048291",
    nickname: "Aarav",
    initials: "AR",
    avatarStartHex: 0xfff59e0b,
    avatarEndHex: 0xff9333ea,
    photoURL: "",
    svipLevel: 5,
    equippedFrame: "golden_laurel",
    isOnline: true,
    currentRoomId: "123456",
    currentRoomTitle: "Royal Lounge",
    lastActive: ts,
  };

  // Owner can create/update presence with equippedFrame and another signed-in user can read/list online presence
  await assertSucceeds(aliceDb.collection("presence").doc(ALICE_UID).set(validPresence));
  await assertSucceeds(bobDb.collection("presence").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("presence").where("isOnline", "==", true).get());

  // Cross-user write rejected
  await assertFails(bobDb.collection("presence").doc(ALICE_UID).set(validPresence));

  // Oversized equippedFrame (> 40 chars) rejected
  await assertFails(
    aliceDb.collection("presence").doc(ALICE_UID).set({
      ...validPresence,
      equippedFrame: "a".repeat(41),
      lastActive: pastTs(500),
    })
  );

  // Non-string equippedFrame rejected
  await assertFails(
    aliceDb.collection("presence").doc(ALICE_UID).set({
      ...validPresence,
      equippedFrame: 12345,
      lastActive: pastTs(400),
    })
  );
});

test("Official Diamond Reseller system: admin grant, public directory, atomic zero-trust transfer, and anti-mint/anti-replay", async () => {
  const ADMIN_UID = "admin_uid_001";
  const ADMIN_EMAIL = "taufikahamad2005@gmail.com";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();
  const ts = pastTs(2000);

  // Seed Alice (50,000 diamonds) and Bob (1,000 diamonds)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      numericId: "5048291",
      diamonds: 50000,
      coins: 50000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserProfile(BOB_UID),
      numericId: "6077889",
      diamonds: 1000,
      coins: 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 1. Non-admin CANNOT self-grant Official Reseller or write /officialResellers
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isOfficialReseller: true,
      resellerTitle: "Fake Seller",
      updatedAt: pastTs(1500),
    })
  );
  await assertFails(
    aliceDb.collection("officialResellers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      numericId: "5048291",
      nickname: "Alice",
      initials: "AL",
      avatarStartHex: 0xfff59e0b,
      avatarEndHex: 0xffd97706,
      photoURL: "",
      svipLevel: 0,
      nobilityRank: 0,
      equippedFrame: "",
      resellerTitle: "Official Diamond Seller",
      isSuperAdmin: false,
      updatedAt: pastTs(1500),
    })
  );

  // 2. Super Admin grants Official Reseller to Alice and publishes her to /officialResellers
  const grantBatch = adminDb.batch();
  grantBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    isOfficialReseller: true,
    resellerTitle: "Official Diamond Seller",
    updatedAt: pastTs(1200),
  });
  grantBatch.set(adminDb.collection("officialResellers").doc(ALICE_UID), {
    userId: ALICE_UID,
    numericId: "5048291",
    nickname: "Alice",
    initials: "AL",
    avatarStartHex: 0xfff59e0b,
    avatarEndHex: 0xffd97706,
    photoURL: "",
    svipLevel: 0,
    nobilityRank: 0,
    equippedFrame: "",
    resellerTitle: "Official Diamond Seller",
    isSuperAdmin: false,
    updatedAt: pastTs(1200),
  });
  await assertSucceeds(grantBatch.commit());

  // Any signed-in user can read/list /officialResellers
  await assertSucceeds(bobDb.collection("officialResellers").get());

  // 3. Alice executes valid atomic 3-write diamond transfer of 10,000 to Bob
  const txId = "tx_valid_reseller_1";
  const txBatch = aliceDb.batch();
  txBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    diamonds: 40000,
    coins: 40000,
    updatedAt: pastTs(800),
  });
  txBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    diamonds: 11000,
    coins: 11000,
    lastTransferId: txId,
    updatedAt: pastTs(800),
  });
  txBatch.set(aliceDb.collection("diamondTransfers").doc(txId), {
    transferId: txId,
    senderUid: ALICE_UID,
    senderName: "Alice",
    recipientUid: BOB_UID,
    recipientName: "Bob",
    recipientNumericId: "6077889",
    amount: 10000,
    note: "UPI Recharge",
    isAdminMint: false,
    senderNewDiamonds: 40000,
    timestamp: pastTs(800),
  });
  await assertSucceeds(txBatch.commit());

  // Sender, recipient, and admin can read receipt; Charlie CANNOT
  await assertSucceeds(aliceDb.collection("diamondTransfers").doc(txId).get());
  await assertSucceeds(bobDb.collection("diamondTransfers").doc(txId).get());
  await assertSucceeds(adminDb.collection("diamondTransfers").doc(txId).get());
  await assertFails(charlieDb.collection("diamondTransfers").doc(txId).get());

  // 4. Receipt is immutable (no update or delete)
  await assertFails(aliceDb.collection("diamondTransfers").doc(txId).delete());
  await assertFails(
    aliceDb.collection("diamondTransfers").doc(txId).update({ amount: 5 })
  );

  // 5. Alice CANNOT mint diamonds to Bob without deducting her own balance
  const cheatTxId = "tx_cheat_mint_1";
  const cheatBatch = aliceDb.batch();
  cheatBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    diamonds: 21000,
    coins: 21000,
    lastTransferId: cheatTxId,
    updatedAt: pastTs(500),
  });
  cheatBatch.set(aliceDb.collection("diamondTransfers").doc(cheatTxId), {
    transferId: cheatTxId,
    senderUid: ALICE_UID,
    senderName: "Alice",
    recipientUid: BOB_UID,
    recipientName: "Bob",
    recipientNumericId: "6077889",
    amount: 10000,
    note: "Cheat",
    isAdminMint: false,
    senderNewDiamonds: 40000,
    timestamp: pastTs(500),
  });
  await assertFails(cheatBatch.commit());

  // 6. Alice CANNOT set isAdminMint: true
  await assertFails(
    aliceDb.collection("diamondTransfers").doc("tx_fake_admin_mint").set({
      transferId: "tx_fake_admin_mint",
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientUid: BOB_UID,
      recipientName: "Bob",
      recipientNumericId: "6077889",
      amount: 5000,
      note: "Fake",
      isAdminMint: true,
      senderNewDiamonds: 40000,
      timestamp: pastTs(400),
    })
  );

  // 7. Non-reseller Bob CANNOT create a diamondTransfer
  await assertFails(
    bobDb.collection("diamondTransfers").doc("tx_bob_unauth").set({
      transferId: "tx_bob_unauth",
      senderUid: BOB_UID,
      senderName: "Bob",
      recipientUid: ALICE_UID,
      recipientName: "Alice",
      recipientNumericId: "5048291",
      amount: 500,
      note: "Unauthorized",
      isAdminMint: false,
      senderNewDiamonds: 10500,
      timestamp: pastTs(300),
    })
  );

  // 8. Non-reseller CANNOT spoof isOfficialReseller in room chat messages
  await assertFails(
    bobDb.collection("rooms").doc("123456").collection("messages").add({
      roomId: "123456",
      authorUid: BOB_UID,
      authorName: "Bob",
      initials: "BO",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: "",
      roleBadge: "Member",
      text: "Buy from me!",
      giftLog: false,
      giftEmoji: "",
      svipLevel: 0,
      nobilityRank: 0,
      equippedFrame: "",
      isOfficialReseller: true,
      resellerTitle: "Official Seller",
      entryBanner: false,
      createdAt: pastTs(200),
    })
  );
});

test("2-tier Reseller Stock Wallet: separate resellerStock vs personal diamonds, Admin load/deduct, atomic customer recharge, and immutable /resellerLedger", async () => {
  const ADMIN_UID = "admin_uid_001";
  const ADMIN_EMAIL = "taufikahamad2005@gmail.com";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_uid").firestore();
  const ts = pastTs(4000);

  // Seed Alice (personal diamonds: 5,000, stock: 0) and Bob (diamonds: 1,000)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserProfile(ALICE_UID),
      numericId: "5048291",
      diamonds: 5000,
      coins: 5000,
      resellerStock: 0,
      totalCustomerRecharges: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserProfile(BOB_UID),
      numericId: "6077889",
      diamonds: 1000,
      coins: 1000,
      resellerStock: 0,
      totalCustomerRecharges: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin grants Alice Official Reseller status
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      isOfficialReseller: true,
      resellerTitle: "Official Diamond Seller",
      updatedAt: pastTs(3500),
    })
  );

  // 1. Non-admin Alice CANNOT self-credit resellerStock or create ADMIN_STOCK_LOAD
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      resellerStock: 500000,
      updatedAt: pastTs(3200),
    })
  );
  await assertFails(
    aliceDb.collection("resellerLedger").doc("led_fake_load").set({
      txId: "led_fake_load",
      type: "ADMIN_STOCK_LOAD",
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: ALICE_UID,
      toNumericId: "5048291",
      toName: "Alice",
      amount: 500000,
      note: "Self load",
      isAdminMint: true,
      senderNewStock: 0,
      targetNewStock: 500000,
      timestamp: pastTs(3200),
    })
  );

  // 2. Super Admin loads 500,000 into Alice's resellerStock (leaving personal diamonds untouched!)
  const loadBatch = adminDb.batch();
  loadBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    resellerStock: 500000,
    updatedAt: pastTs(3000),
  });
  loadBatch.set(adminDb.collection("resellerLedger").doc("led_admin_load_1"), {
    txId: "led_admin_load_1",
    type: "ADMIN_STOCK_LOAD",
    fromUid: ADMIN_UID,
    fromName: "Super Admin",
    toUid: ALICE_UID,
    toNumericId: "5048291",
    toName: "Alice",
    amount: 500000,
    note: "Initial stock",
    isAdminMint: true,
    senderNewStock: 0,
    targetNewStock: 500000,
    timestamp: pastTs(3000),
  });
  await assertSucceeds(loadBatch.commit());

  // 3. Super Admin deducts 100,000 correction from Alice's resellerStock -> 400,000
  const deductBatch = adminDb.batch();
  deductBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    resellerStock: 400000,
    updatedAt: pastTs(2500),
  });
  deductBatch.set(adminDb.collection("resellerLedger").doc("led_admin_deduct_1"), {
    txId: "led_admin_deduct_1",
    type: "ADMIN_STOCK_DEDUCT",
    fromUid: ADMIN_UID,
    fromName: "Super Admin",
    toUid: ALICE_UID,
    toNumericId: "5048291",
    toName: "Alice",
    amount: 100000,
    note: "Correction",
    isAdminMint: false,
    senderNewStock: 0,
    targetNewStock: 400000,
    timestamp: pastTs(2500),
  });
  await assertSucceeds(deductBatch.commit());

  // 4. Alice atomically recharges Bob 50,000 from resellerStock (personal diamonds stays 5,000!)
  const ledId = "led_recharge_cust_1";
  const rechargeBatch = aliceDb.batch();
  rechargeBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    resellerStock: 350000,
    totalCustomerRecharges: 1,
    updatedAt: pastTs(2000),
  });
  rechargeBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    diamonds: 51000,
    coins: 51000,
    lastTransferId: ledId,
    updatedAt: pastTs(2000),
  });
  rechargeBatch.set(aliceDb.collection("resellerLedger").doc(ledId), {
    txId: ledId,
    type: "CUSTOMER_RECHARGE",
    fromUid: ALICE_UID,
    fromName: "Alice",
    toUid: BOB_UID,
    toNumericId: "6077889",
    toName: "Bob",
    amount: 50000,
    note: "UPI Paid",
    isAdminMint: false,
    senderNewStock: 350000,
    targetNewStock: 0,
    timestamp: pastTs(2000),
  });
  await assertSucceeds(rechargeBatch.commit());

  // 5. Read permissions & immutability on /resellerLedger
  await assertSucceeds(aliceDb.collection("resellerLedger").doc(ledId).get());
  await assertSucceeds(bobDb.collection("resellerLedger").doc(ledId).get());
  await assertSucceeds(adminDb.collection("resellerLedger").doc(ledId).get());
  await assertFails(charlieDb.collection("resellerLedger").doc(ledId).get());
  await assertFails(aliceDb.collection("resellerLedger").doc(ledId).delete());
  await assertFails(aliceDb.collection("resellerLedger").doc(ledId).update({ amount: 1 }));

  // 6. Alice CANNOT recharge Bob without deducting resellerStock
  const cheatId = "led_cheat_stock_1";
  const cheatBatch = aliceDb.batch();
  cheatBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    diamonds: 61000,
    coins: 61000,
    lastTransferId: cheatId,
    updatedAt: pastTs(1500),
  });
  cheatBatch.set(aliceDb.collection("resellerLedger").doc(cheatId), {
    txId: cheatId,
    type: "CUSTOMER_RECHARGE",
    fromUid: ALICE_UID,
    fromName: "Alice",
    toUid: BOB_UID,
    toNumericId: "6077889",
    toName: "Bob",
    amount: 10000,
    note: "Cheat",
    isAdminMint: false,
    senderNewStock: 350000,
    targetNewStock: 0,
    timestamp: pastTs(1500),
  });
  await assertFails(cheatBatch.commit());

  // 7. Non-reseller Bob CANNOT create a CUSTOMER_RECHARGE entry
  await assertFails(
    bobDb.collection("resellerLedger").doc("led_bob_unauth").set({
      txId: "led_bob_unauth",
      type: "CUSTOMER_RECHARGE",
      fromUid: BOB_UID,
      fromName: "Bob",
      toUid: ALICE_UID,
      toNumericId: "5048291",
      toName: "Alice",
      amount: 1000,
      note: "Unauth",
      isAdminMint: false,
      senderNewStock: 0,
      targetNewStock: 0,
      timestamp: pastTs(1000),
    })
  );

  // 8. Alice CANNOT spoof isAdminMint: true on CUSTOMER_RECHARGE
  await assertFails(
    aliceDb.collection("resellerLedger").doc("led_fake_mint_1").set({
      txId: "led_fake_mint_1",
      type: "CUSTOMER_RECHARGE",
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: BOB_UID,
      toNumericId: "6077889",
      toName: "Bob",
      amount: 10000,
      note: "Fake mint",
      isAdminMint: true,
      senderNewStock: 350000,
      targetNewStock: 0,
      timestamp: pastTs(900),
    })
  );
});

test("Room 4-digit PIN lock, host kick/ban moderation, ban enforcement on presence/seats, and Super Admin immunity", async () => {
  const ADMIN_UID = "admin_mod_001";
  const HOST_UID = "host_mod_001";
  const GUEST_UID = "guest_mod_001";
  const BYSTANDER_UID = "bystander_mod_001";
  const roomId = "777444";

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "taufikahamad2005@gmail.com",
      email_verified: true,
    })
    .firestore();
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const bystanderDb = testEnv.authenticatedContext(BYSTANDER_UID).firestore();
  const ts = pastTs(3000);

  // Seed room owned by HOST_UID
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).set({
      ...makeRoom(roomId, HOST_UID),
      voiceClubId: roomId,
      hostAuthUid: HOST_UID,
      isPrivate: false,
      roomPin: "",
      updatedAt: ts,
    })
  );

  // 1. Non-host bystander CANNOT lock or update room settings
  await assertFails(
    bystanderDb.collection("rooms").doc(roomId).update({
      isPrivate: true,
      roomPin: "1234",
      updatedAt: pastTs(2500),
    })
  );

  // 2. Host CANNOT set invalid PIN formats (3 digits, alpha, or PIN while isPrivate=false)
  await assertFails(
    hostDb.collection("rooms").doc(roomId).update({
      isPrivate: true,
      roomPin: "123",
      updatedAt: pastTs(2400),
    })
  );
  await assertFails(
    hostDb.collection("rooms").doc(roomId).update({
      isPrivate: true,
      roomPin: "abcd",
      updatedAt: pastTs(2400),
    })
  );
  await assertFails(
    hostDb.collection("rooms").doc(roomId).update({
      isPrivate: false,
      roomPin: "1234",
      updatedAt: pastTs(2400),
    })
  );

  // 3. Host CAN set a valid 4-digit PIN lock
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).update({
      isPrivate: true,
      roomPin: "4829",
      updatedAt: pastTs(2300),
    })
  );

  // 4. Guest joins presence and takes Seat #2 before being kicked/banned
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("presence").doc(GUEST_UID).set({
      ...makePresence(roomId, GUEST_UID),
      lastSeenAt: pastTs(2200),
    })
  );
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("seats").doc("seat_2").set({
      ...makeSeat(roomId, 2, GUEST_UID),
      updatedAt: pastTs(2200),
    })
  );

  // 5. Bystander CANNOT kick or ban Guest, and cannot list bannedUsers
  await assertFails(
    bystanderDb.collection("rooms").doc(roomId).collection("kicks").doc(GUEST_UID).set({
      roomId,
      targetUid: GUEST_UID,
      kickedBy: BYSTANDER_UID,
      reason: "Unauthorized",
      isBan: false,
      timestamp: pastTs(2100),
    })
  );
  await assertFails(
    bystanderDb.collection("rooms").doc(roomId).collection("bannedUsers").doc(GUEST_UID).set({
      targetUid: GUEST_UID,
      bannedBy: BYSTANDER_UID,
      reason: "Unauthorized",
      nickname: "Guest",
      numericId: "2345678",
      initials: "GU",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: "",
      timestamp: pastTs(2100),
    })
  );
  await assertFails(
    bystanderDb.collection("rooms").doc(roomId).collection("bannedUsers").get()
  );

  // 6. Host CAN kick Guest, and Guest can read & clear their own kick signal
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).collection("kicks").doc(GUEST_UID).set({
      roomId,
      targetUid: GUEST_UID,
      kickedBy: HOST_UID,
      reason: "Removed by Host",
      isBan: false,
      timestamp: pastTs(2000),
    })
  );
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("kicks").doc(GUEST_UID).get()
  );
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("kicks").doc(GUEST_UID).delete()
  );

  // 7. Host CAN permanently ban Guest (ban doc)
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).collection("bannedUsers").doc(GUEST_UID).set({
      targetUid: GUEST_UID,
      bannedBy: HOST_UID,
      reason: "Banned by Host",
      nickname: "Guest",
      numericId: "2345678",
      initials: "GU",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: "",
      timestamp: pastTs(1900),
    })
  );

  // 8. Banned Guest can read their own ban doc, CANNOT list bans, and CANNOT write presence or claim a seat
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("bannedUsers").doc(GUEST_UID).get()
  );
  await assertFails(
    guestDb.collection("rooms").doc(roomId).collection("bannedUsers").get()
  );
  await assertFails(
    guestDb.collection("rooms").doc(roomId).collection("presence").doc(GUEST_UID).set({
      ...makePresence(roomId, GUEST_UID),
      lastSeenAt: pastTs(1800),
    })
  );
  await assertFails(
    guestDb.collection("rooms").doc(roomId).collection("seats").doc("seat_3").set({
      ...makeSeat(roomId, 3, GUEST_UID),
      updatedAt: pastTs(1800),
    })
  );

  // 9. Host CANNOT ban the room owner — Admin bypasses room locks & bans
  await assertFails(
    hostDb.collection("rooms").doc(roomId).collection("bannedUsers").doc(HOST_UID).set({
      targetUid: HOST_UID,
      bannedBy: HOST_UID,
      reason: "Invalid",
      nickname: "Host",
      numericId: "1234567",
      initials: "HO",
      avatarStartHex: 0xff3b82f6,
      avatarEndHex: 0xff8b5cf6,
      photoURL: "",
      timestamp: pastTs(1700),
    })
  );
  await assertSucceeds(
    adminDb.collection("rooms").doc(roomId).update({
      isPrivate: false,
      roomPin: "",
      updatedAt: pastTs(1600),
    })
  );

  // 10. Host unbans Guest -> Guest can join presence and claim an empty seat again
  await assertSucceeds(
    hostDb.collection("rooms").doc(roomId).collection("bannedUsers").doc(GUEST_UID).delete()
  );
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("presence").doc(GUEST_UID).set({
      ...makePresence(roomId, GUEST_UID),
      lastSeenAt: pastTs(1500),
    })
  );
  await assertSucceeds(
    guestDb.collection("rooms").doc(roomId).collection("seats").doc("seat_3").set({
      ...makeSeat(roomId, 3, GUEST_UID),
      updatedAt: pastTs(1500),
    })
  );
});





