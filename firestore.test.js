const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const ts = () => new Date(Date.now() - 2000);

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

test("Unauthenticated user cannot read or list members", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("donations").get());
});

test("Authenticated owner can create and read a valid member", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").set({
      userId: ALICE_UID,
      memberCode: "HP-001",
      fullName: "আব্দুল করিম",
      country: "সৌদি আরব",
      villageArea: "পূর্ব হীরাপাড়া",
      phone: "+966501234567",
      email: "karim@example.com",
      role: "executive",
      status: "active",
      monthlyFeeBdt: 1000,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").get()
  );
});

test("Shadow update with ghost field fails on members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_ghost").set({
      userId: ALICE_UID,
      memberCode: "HP-002",
      fullName: "রহিম উদ্দিন",
      country: "কাতার",
      villageArea: "মধ্য হীরাপাড়া",
      role: "member",
      status: "active",
      monthlyFeeBdt: 500,
      isAdminOverride: true,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );
});

test("Cross-user access to members, donations, aid_cases, and meetings is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("members").doc("bob_mem").set({
      userId: BOB_UID,
      memberCode: "HP-010",
      fullName: "বব রহমান",
      country: "ওমান",
      villageArea: "পশ্চিম হীরাপাড়া",
      phone: "+96890000000",
      role: "member",
      status: "active",
      monthlyFeeBdt: 500,
      createdAt: ts(),
      updatedAt: ts(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("members").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("members").doc("bob_mem").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("donations").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("aid_cases").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("meetings").get());
});

test("Donation terminal state lock: verified donation cannot be updated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("donations").doc("don_1");
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      donorName: "আব্দুল করিম",
      category: "monthly_subscription",
      amountBdt: 2000,
      paymentMethod: "bKash",
      receiptNo: "RCP-101",
      dateLabel: "১৩ নভেম্বর ২০২৬",
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Verify donation
  await assertSucceeds(
    docRef.update({
      status: "verified",
      updatedAt: ts(),
    })
  );

  // Subsequent mutation must fail
  await assertFails(
    docRef.update({
      notes: "Tampered",
      updatedAt: ts(),
    })
  );
});

test("Aid case terminal state lock: disbursed case cannot be modified", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("aid_cases").doc("aid_1");
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      beneficiaryName: "রহিমা বেগম",
      villageArea: "দক্ষিণ হীরাপাড়া",
      category: "medical",
      requestedAmountBdt: 15000,
      disbursedAmountBdt: 0,
      status: "pending",
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    docRef.update({
      status: "disbursed",
      disbursedAmountBdt: 15000,
      updatedAt: ts(),
    })
  );

  await assertFails(
    docRef.update({
      disbursedAmountBdt: 20000,
      updatedAt: ts(),
    })
  );
});

test("Meeting minutes require existing parent meeting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Orphaned minute without parent meeting fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meetings").doc("missing_mtg").collection("minutes").doc("note_1").set({
      userId: ALICE_UID,
      authorName: "করিম",
      content: "অনাথ নোট",
      kind: "discussion",
      createdAt: ts(),
    })
  );

  // Create meeting first, then minute succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meetings").doc("mtg_1").set({
      userId: ALICE_UID,
      title: "মাসিক সমন্বয় সভা",
      meetingDate: "২০ নভেম্বর ২০২৬",
      meetingTime: "রাত ৯:০০",
      platform: "ফাউন্ডেশন লাইভ রুম",
      roomCode: "HP-LIVE-01",
      status: "scheduled",
      attendeeCount: 12,
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meetings").doc("mtg_1").collection("minutes").doc("note_1").set({
      userId: ALICE_UID,
      authorName: "করিম",
      content: "শীতবস্ত্র বিতরণের বাজেট অনুমোদিত।",
      kind: "decision",
      createdAt: ts(),
    })
  );
});
