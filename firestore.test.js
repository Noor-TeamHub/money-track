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
const OWNER_UID = "owner_786";
const OWNER_EMAIL = "faizanikaseem@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function userProfilePayload(overrides = {}) {
  const ts = pastDate();
  return {
    email: "alice@example.com",
    displayName: "Alice",
    banned: false,
    banReason: "",
    ownerNotes: "",
    savingsGoalCents: 0,
    totalIncomeCents: 0,
    totalExpenseCents: 0,
    transactionCount: 0,
    paymentCount: 0,
    personalTrackCount: 0,
    personalSavedCents: 0,
    lastActiveEpochMs: Date.now() - 1000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write any MoneyTrack collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/personal_tracks`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/categories/cat_1`).set({
      name: "Food",
      kind: "EXPENSE",
      iconKey: "dining",
      colorHex: "#0E4839",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Regular user can register unbanned profile, create personal_tracks, and cannot list all users or self-ban", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const created = pastDate(10000);

  // Regular user cannot list all registered users
  await assertFails(aliceDb.collection("users").get());

  // Regular user cannot self-create with banned = true or ownerNotes
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).set(userProfilePayload({ banned: true }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).set(userProfilePayload({ ownerNotes: "Hacked" }))
  );

  // Valid user profile registration
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set(userProfilePayload({ createdAt: created, updatedAt: created }))
  );

  // Valid personal track creation & completion toggle
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/personal_tracks/pt_1`).set({
      title: "Emergency Fund",
      targetCents: 100000,
      savedCents: 25000,
      notes: "Monthly transfer",
      done: false,
      dueDateEpochMs: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/personal_tracks/pt_1`).update({
      savedCents: 100000,
      done: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Owner (verified admin email) can list all users, set up user data, ban/unban users, and view money history", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}`).set(
      userProfilePayload({ email: "bob@example.com", displayName: "Bob", createdAt: ts, updatedAt: ts })
    );
    await db.doc(`users/${BOB_UID}/transactions/tx_bob`).set({
      title: "Salary",
      amountCents: 350000,
      type: "INCOME",
      categoryId: "cat_salary",
      paymentMethod: "BANK",
      dateEpochMs: Date.now() - 2000,
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Spoofed admin email with email_verified: false MUST fail
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection(`users/${BOB_UID}/transactions`).get());

  // Verified Owner succeeds
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(ownerDb.collection(`users/${BOB_UID}/transactions`).get());
  await assertSucceeds(ownerDb.collection(`users/${BOB_UID}/personal_tracks`).get());

  // Owner sets up savings goal and bans Bob
  await assertSucceeds(
    ownerDb.doc(`users/${BOB_UID}`).update({
      banned: true,
      banReason: "Policy violation",
      ownerNotes: "Reviewed by owner",
      savingsGoalCents: 500000,
      updatedAt: pastDate(500),
    })
  );

  // Banned Bob cannot write transactions, personal_tracks, or unban himself
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    bobDb.doc(`users/${BOB_UID}`).update({
      banned: false,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    bobDb.doc(`users/${BOB_UID}/transactions/tx_new`).set({
      title: "Blocked Tx",
      amountCents: 1000,
      type: "EXPENSE",
      categoryId: "cat_1",
      paymentMethod: "CASH",
      dateEpochMs: Date.now(),
      notes: "",
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
});
