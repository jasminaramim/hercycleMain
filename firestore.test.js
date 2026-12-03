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

test("Unauthenticated user cannot read or write profiles, periods, or daily logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("periods").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("periods").doc("p1").set({
      userId: ALICE_UID,
      startDateIso: "2026-11-10",
      flowIntensity: "MEDIUM",
      painLevel: 3,
      symptoms: ["CRAMPS"],
      mood: "CALM",
      notes: "",
      deleted: false,
      clientUpdatedAtMs: Date.now(),
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, and list UserProfile, PeriodRecord, and DailyLog", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // UserProfile create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Nadia",
      averageCycleLength: 28,
      averagePeriodDuration: 5,
      irregularCycle: false,
      languageCode: "bn",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // PeriodRecord create (without @DocumentId id field, with optional endDateIso omitted)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("period_1").set({
      userId: ALICE_UID,
      startDateIso: "2026-11-10",
      flowIntensity: "MEDIUM",
      painLevel: 4,
      symptoms: ["CRAMPS", "FATIGUE"],
      mood: "CALM",
      notes: "Day 1",
      deleted: false,
      clientUpdatedAtMs: 1700000000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // PeriodRecord update (adding endDateIso, preserving createdAt)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("period_1").update({
      endDateIso: "2026-11-15",
      flowIntensity: "LIGHT",
      clientUpdatedAtMs: 1700000005000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List periods
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").get()
  );

  // DailyLog create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc("2026-12-01").set({
      userId: ALICE_UID,
      dateIso: "2026-12-01",
      flowIntensity: "NONE",
      symptoms: ["HEADACHE"],
      mood: "HAPPY",
      painLevel: 2,
      energyLevel: 7,
      sleepHours: 7.5,
      waterGlasses: 6,
      discharge: "CREAMY",
      notes: "Felt energetic",
      deleted: false,
      clientUpdatedAtMs: 1700000010000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").get()
  );
});

test("Rejects ghost fields, @DocumentId id field, invalid dates, and immutable createdAt mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Reject extra 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("p_bad_id").set({
      id: "p_bad_id",
      userId: ALICE_UID,
      startDateIso: "2026-11-10",
      flowIntensity: "MEDIUM",
      painLevel: 2,
      symptoms: [],
      mood: "CALM",
      notes: "",
      deleted: false,
      clientUpdatedAtMs: 1700000000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid date format
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("p_bad_date").set({
      userId: ALICE_UID,
      startDateIso: "11/10/2026",
      flowIntensity: "MEDIUM",
      painLevel: 2,
      symptoms: [],
      mood: "CALM",
      notes: "",
      deleted: false,
      clientUpdatedAtMs: 1700000000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("p_future_ts").set({
      userId: ALICE_UID,
      startDateIso: "2026-11-10",
      flowIntensity: "MEDIUM",
      painLevel: 2,
      symptoms: [],
      mood: "CALM",
      notes: "",
      deleted: false,
      clientUpdatedAtMs: 1700000000000,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Create valid doc then attempt to mutate createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("p_ok").set({
      userId: ALICE_UID,
      startDateIso: "2026-11-10",
      flowIntensity: "MEDIUM",
      painLevel: 2,
      symptoms: [],
      mood: "CALM",
      notes: "",
      deleted: false,
      clientUpdatedAtMs: 1700000000000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("periods").doc("p_ok").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user access is strictly denied for Alice reading or writing Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 5000);
    await context.firestore().collection("users").doc(BOB_UID).collection("periods").doc("bob_p1").set({
      userId: BOB_UID,
      startDateIso: "2026-11-01",
      flowIntensity: "HEAVY",
      painLevel: 6,
      symptoms: ["CRAMPS"],
      mood: "SAD",
      notes: "Private",
      deleted: false,
      clientUpdatedAtMs: 1700000000000,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("periods").doc("bob_p1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("periods").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("periods").doc("bob_p1").update({
      notes: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
