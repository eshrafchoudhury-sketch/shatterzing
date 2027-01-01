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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, offsetMs = -2000) {
  const ts = new Date(Date.now() + offsetMs);
  return {
    userId: uid,
    displayName: "ClayAce",
    highScore: 420,
    walletCoins: 150,
    totalMatchesPlayed: 8,
    totalWins: 5,
    totalDiscsShot: 145,
    bestCombo: 9,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicCard(uid, code = "SZ4K8P", offsetMs = -2000) {
  const ts = new Date(Date.now() + offsetMs);
  return {
    userId: uid,
    displayName: "ClayAce",
    friendCode: code,
    skillRating: 1120,
    rankTier: "SHARPSHOOTER",
    totalWins: 5,
    createdAt: ts,
    updatedAt: ts,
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

test("Private profiles remain strictly isolated to owner", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Public player cards allow bounded friend code lookup without PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    aliceDb.collection("public_players").doc(ALICE_UID).set(validPublicCard(ALICE_UID, "SZ4K8P"))
  );
  // Bob can look up Alice by friendCode with limit <= 10
  await assertSucceeds(
    bobDb.collection("public_players").where("friendCode", "==", "SZ4K8P").limit(1).get()
  );
  // Unbounded scan denied
  await assertFails(bobDb.collection("public_players").get());
  // Unauthenticated lookup denied
  await assertFails(
    unauthDb.collection("public_players").where("friendCode", "==", "SZ4K8P").limit(1).get()
  );
  // Bob cannot overwrite Alice's public card
  await assertFails(
    bobDb.collection("public_players").doc(ALICE_UID).update({
      displayName: "Spoofed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Mutual friend request & atomic acceptance creates both friends entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const reqId = `${ALICE_UID}_${BOB_UID}`;
  const ts = new Date(Date.now() - 3000);

  // Alice sends friend request to Bob
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      fromFriendCode: "AL1CE1",
      fromSkill: 1200,
      toUid: BOB_UID,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read Alice->Bob request
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());
  // Bob queries incoming requests properly
  await assertSucceeds(
    bobDb.collection("friend_requests").where("toUid", "==", BOB_UID).where("status", "==", "PENDING").get()
  );
  // Cannot force-add friend without accepted request
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID).set({
      friendUid: ALICE_UID,
      displayName: "Alice",
      friendCode: "AL1CE1",
      skillRating: 1200,
      createdAt: ts,
    })
  );

  // Bob atomically accepts request and writes both mutual friends docs
  const batch = bobDb.batch();
  batch.update(bobDb.collection("friend_requests").doc(reqId), {
    status: "ACCEPTED",
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(bobDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID), {
    friendUid: ALICE_UID,
    displayName: "Alice",
    friendCode: "AL1CE1",
    skillRating: 1200,
    createdAt: new Date(Date.now() - 1000),
  });
  batch.set(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID), {
    friendUid: BOB_UID,
    displayName: "Bob",
    friendCode: "B0B222",
    skillRating: 1150,
    createdAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Both Alice and Bob can list their own friends
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("friends").get());
  // Charlie cannot list Alice's friends
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("friends").get());
});

test("Coin gifts require accepted friendship, bounded amount, and receiver-only claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  // Non-friend gift denied
  await assertFails(
    aliceDb.collection("coin_gifts").doc("gift_nonfriend").set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: CHARLIE_UID,
      amount: 25,
      note: "Have fun!",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Seed accepted friendship between Alice and Bob
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendUid: BOB_UID,
      displayName: "Bob",
      friendCode: "B0B222",
      skillRating: 1100,
      createdAt: ts,
    });
  });

  // Out-of-bounds coin gift denied
  await assertFails(
    aliceDb.collection("coin_gifts").doc("gift_huge").set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: BOB_UID,
      amount: 9999,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid friend gift succeeds
  await assertSucceeds(
    aliceDb.collection("coin_gifts").doc("gift_1").set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: BOB_UID,
      amount: 25,
      note: "GG!",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot claim her own sent gift; Charlie cannot claim it
  await assertFails(
    aliceDb.collection("coin_gifts").doc("gift_1").update({
      status: "CLAIMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    charlieDb.collection("coin_gifts").doc("gift_1").update({
      status: "CLAIMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob queries pending gifts properly and claims gift_1
  await assertSucceeds(
    bobDb.collection("coin_gifts").where("toUid", "==", BOB_UID).where("status", "==", "PENDING").get()
  );
  await assertSucceeds(
    bobDb.collection("coin_gifts").doc("gift_1").update({
      status: "CLAIMED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Double-claim rejected
  await assertFails(
    bobDb.collection("coin_gifts").doc("gift_1").update({
      status: "CLAIMED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Receiver can delete claimed gift to keep database clean
  await assertSucceeds(bobDb.collection("coin_gifts").doc("gift_1").delete());
});
