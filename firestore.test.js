const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "khatib_alice_01";
const BOB_UID = "khatib_bob_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSermonPayload(userId, nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId,
    title: "الصدق وأثره في المجتمع",
    topic: "الصدق والأمانة",
    hijriDate: "15 جمادى الآخرة 1448",
    gregorianDate: "2026-12-22",
    mosqueName: "مسجد النور",
    audienceId: "NEIGHBORHOOD",
    styleId: "SOFT_PREACHING",
    durationMinutes: 15,
    sourceModeId: "OFFLINE_TEMPLATE",
    verificationStatusId: "VERIFIED_LOCAL",
    diacriticsEnabled: true,
    pronunciationAlertsJson: "[]",
    sectionsJson: "[]",
    citationIdsJson: "[]",
    favorite: false,
    localUpdatedAtMs: nowMs,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLogPayload(userId, nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId,
    sermonId: "sermon_01",
    sermonTitle: "الصدق وأثره في المجتمع",
    mosqueName: "مسجد النور",
    deliveredAtMs: nowMs,
    hijriDate: "15 جمادى الآخرة 1448",
    reflectionNote: "تفاعل ممتاز من المصلين",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write sermons or mosque logs", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("sermons").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("sermons").doc("s1").set(validSermonPayload(ALICE_UID))
  );
  await assertFails(db.collection("users").doc(ALICE_UID).collection("mosqueLogs").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("mosqueLogs").doc("l1").set(validLogPayload(ALICE_UID))
  );
});

test("Owner can create, list, get, partially update, and delete own sermon", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID).collection("sermons").doc("sermon_01");

  await assertSucceeds(ref.set(validSermonPayload(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("sermons").get());

  await assertSucceeds(
    ref.update({
      title: "الصدق وأثره العظيم",
      favorite: true,
      localUpdatedAtMs: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/unknown field
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' field on create
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("sermons").doc("sermon_id_bad").set({
      ...validSermonPayload(ALICE_UID),
      id: "sermon_id_bad",
    })
  );

  // Reject future server timestamp
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("sermons").doc("sermon_future").set({
      ...validSermonPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access to sermons and mosqueLogs is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin.collection("users").doc(BOB_UID).collection("sermons").doc("bob_s1").set(validSermonPayload(BOB_UID));
    await admin.collection("users").doc(BOB_UID).collection("mosqueLogs").doc("bob_l1").set(validLogPayload(BOB_UID));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("sermons").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("sermons").doc("bob_s1").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("sermons").doc("bob_s1").update({ favorite: true }));
  await assertFails(alice.collection("users").doc(BOB_UID).collection("sermons").doc("bob_s1").delete());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("mosqueLogs").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("mosqueLogs").doc("bob_l1").get());
});

test("Owner can create, list, update reflectionNote, and delete own mosqueLog", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID).collection("mosqueLogs").doc("log_01");

  await assertSucceeds(ref.set(validLogPayload(ALICE_UID)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("mosqueLogs").get());

  await assertSucceeds(
    ref.update({
      reflectionNote: "الوقت كان مناسباً جداً",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject oversized title (> 200)
  await assertFails(
    ref.update({
      sermonTitle: "أ".repeat(201),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(ref.delete());
});
