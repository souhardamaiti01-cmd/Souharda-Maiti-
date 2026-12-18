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

function validProfilePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    playerName: "Striker",
    avatar: "CROWN",
    coins: 1500,
    gems: 35,
    trophies: 0,
    xp: 0,
    matchesPlayed: 0,
    matchesWon: 0,
    currentWinStreak: 0,
    bestWinStreak: 0,
    totalPucksPocketed: 0,
    queensCovered: 0,
    unlockedStrikers: ["ROYAL_IVORY"],
    strikerLevels: { ROYAL_IVORY: 1 },
    unlockedPucks: ["TOURNAMENT_WOOD"],
    unlockedBoards: ["CLASSIC_BIRCH"],
    equippedStriker: "ROYAL_IVORY",
    equippedPuckSkin: "TOURNAMENT_WOOD",
    equippedBoardTheme: "CLASSIC_BIRCH",
    chestSlots: [],
    missions: [
      { id: "puck_hunter", progress: 0, claimed: false },
      { id: "arena_winner", progress: 0, claimed: false }
    ],
    luckyShotsRemaining: 1,
    lastDailyBonusClaimDay: 0,
    lastFreeLuckyShotDay: 0,
    lastDailyMissionsDay: 0,
    createdAt: timestamp,
    updatedAt: timestamp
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

test("Unauthenticated user: cannot read, list, create, or modify any user profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc("anon_1").set(validProfilePayload("anon_1")));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).update({ coins: 99999 }));
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID)));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ playerName: "Hijacked" }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Authenticated owner: valid create, get, and partial update payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerName: "DispoolAce",
      coins: 1900,
      matchesPlayed: 1,
      matchesWon: 1,
      currentWinStreak: 1,
      bestWinStreak: 1,
      lastDailyBonusClaimDay: 2026352,
      lastFreeLuckyShotDay: 2026352,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Validation & anti-tamper guards: reject ghost fields, immutable edits, invalid bounds, and collection list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Listing /users is strictly forbidden even for signed-in users
  await assertFails(aliceDb.collection("users").get());

  // Ghost / shadow field rejected on create
  const ghostPayload = { ...validProfilePayload(ALICE_UID), isAdmin: true };
  await assertFails(aliceDb.collection("users").doc("other_doc").set(ghostPayload));

  // Mutating immutable createdAt or userId rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid numeric bounds rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      matchesPlayed: 1,
      matchesWon: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("App release config: signed-in users can get /app_config/release; unauth reads, listing, and all client writes fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("app_config").doc("release").set({
      latestVersionCode: 10,
      latestVersionName: "1.10",
      releaseTitle: "New Arena & Bug Fixes",
      releaseNotes: "Updated strikers and smoother gameplay.",
      downloadUrl: "https://example.com/dispool-release",
      apkSizeLabel: "Dispool v1.10 APK • 29 MB",
      isForceUpdate: false,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_config").doc("release").get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("app_config").doc("release").get());
  await assertFails(aliceDb.collection("app_config").doc("other").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(
    aliceDb.collection("app_config").doc("release").set({
      latestVersionCode: 99,
      latestVersionName: "9.9",
      downloadUrl: "https://evil.example.com",
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("release").update({ latestVersionCode: 99 })
  );
  await assertFails(aliceDb.collection("app_config").doc("release").delete());
});
