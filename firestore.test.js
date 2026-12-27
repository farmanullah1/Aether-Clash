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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "AetherPilot",
    arcadeBestScore: 6400,
    survivalBestStreak: 5,
    survivalBestFighterId: "seraph",
    survivalPerFighterBest: { seraph: 5 },
    clearedComboTrials: ["seraph_edge"],
    fighterRecords: { seraph: { wins: 8, losses: 2, highestCombo: 7 } },
    dailyCurrentStreak: 3,
    dailyBestStreak: 4,
    dailyLastCompletedDateKey: "2026-12-21",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validBoardEntry(uid, boardType = "SURVIVAL_BEST", overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    uid,
    displayName: "AetherPilot",
    boardType,
    fighterId: "seraph",
    score: 5,
    createdAt: past,
    updatedAt: past,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(db.collection("leaderboards").where("boardType", "==", "SURVIVAL_BEST").get());
  await assertFails(
    db.collection("leaderboards").doc(`SURVIVAL_BEST_${ALICE_UID}`).set(validBoardEntry(ALICE_UID))
  );
});

test("Owner can create, read, partially update, and delete own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(ref.set(validProfile(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      survivalBestStreak: 7,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Cannot list /users collection
  await assertFails(aliceDb.collection("users").get());
  // Cannot mutate immutable createdAt or userId
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Shadow update with extra field rejected
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Future timestamp rejected
  await assertFails(
    ref.update({
      updatedAt: new Date(Date.now() + 120000),
    })
  );
  // Email inside displayName rejected
  await assertFails(
    ref.update({
      displayName: "alice@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(ref.delete());
});

test("Cross-user access to private profile is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      survivalBestStreak: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Leaderboards enforce deterministic doc ID, non-PII displayName, bounds, and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const entryId = `SURVIVAL_BEST_${ALICE_UID}`;

  // Valid create + filtered query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("leaderboards").doc(entryId).set(validBoardEntry(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("leaderboards").where("boardType", "==", "SURVIVAL_BEST").get()
  );

  // Unfiltered query rejected
  await assertFails(bobDb.collection("leaderboards").get());

  // Cross-user overwrite & delete rejected
  await assertFails(
    bobDb.collection("leaderboards").doc(entryId).update({
      score: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("leaderboards").doc(entryId).delete());

  // Wrong document ID rejected
  await assertFails(
    aliceDb.collection("leaderboards").doc("spoofed_id").set(validBoardEntry(ALICE_UID))
  );

  // Out-of-bounds score rejected
  await assertFails(
    aliceDb.collection("leaderboards").doc(entryId).update({
      score: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Extra @DocumentId "id" field rejected
  await assertFails(
    aliceDb.collection("leaderboards").doc(`ARCADE_BEST_${ALICE_UID}`).set(
      validBoardEntry(ALICE_UID, "ARCADE_BEST", { id: "bad", score: 5000 })
    )
  );

  // Valid owner update + delete succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboards").doc(entryId).update({
      score: 9,
      titleId: "COMBO_ARCHITECT",
      badgeId: "CROWN",
      borderColorId: "GOLD",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Invalid flair token rejected
  await assertFails(
    aliceDb.collection("leaderboards").doc(entryId).update({
      titleId: "alice@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("leaderboards").doc(entryId).delete());
});

test("Profile customization accepts bounded valid fields and rejects shadow or out-of-range values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID);
  const validCust = {
    fighterSkins: "kaelen:ASTRAL,seraph:EMBER",
    vfxHue: "SOLAR_GOLD",
    stageMood: "ECLIPSE",
    uiAccentTheme: "VIOLET_PLASMA",
    colorblindPalette: "BLUE_AMBER",
    matchRuleset: "3|60|50|1.0|TURBO_SPEED",
    titleId: "FRAME_WIZARD",
    badgeId: "BOLT",
    cardBorderId: "VIOLET",
    musicMood: "ARCADE_HYPER",
    sfxPack: "HEAVY_BASS",
    announcerPitch: 1.05,
    announcerSpeed: 1.12,
    updatedAtMillis: Date.now() - 2000,
  };
  await assertSucceeds(ref.set(validProfile(ALICE_UID, { customization: validCust })));

  // Reject out-of-range announcer pitch
  await assertFails(
    ref.update({
      customization: { ...validCust, announcerPitch: 3.5 },
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject extra shadow field inside customization
  await assertFails(
    ref.update({
      customization: { ...validCust, secretRole: "admin" },
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Wave 14 profile PB and progression sync fields validate bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(
    ref.set(
      validProfile(ALICE_UID, {
        towerBestTimes: { "1": 34, "2": 58 },
        drillBestStreaks: { DRILL_DEFENSE: 8, DRILL_PARRY: 5 },
        favoriteStageIds: ["zen_temple", "astral_nexus"],
        weeklyQuestStateRaw: "2026-W52|WIN_MATCHES:3|2026-W52_wins",
        tournamentChampionStreak: 2,
        tournamentBestChampionStreak: 4,
      })
    )
  );
  // Out-of-bounds tournament streak rejected
  await assertFails(
    ref.update({
      tournamentChampionStreak: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Oversized weeklyQuestStateRaw rejected
  await assertFails(
    ref.update({
      weeklyQuestStateRaw: "x".repeat(600),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

