const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_01";
const BOB_UID = "bob_other_02";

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

const past = () => new Date(Date.now() - 5000);
const now = () => new Date(Date.now() - 1000);

test("Unauthenticated users cannot read or write any workspace collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("units").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("missions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("letters").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("units").doc("dir_media").set({
      userId: ALICE_UID,
      name: "Unauthorized",
      level: "DIRECTORATE",
      parentId: "",
      code: "01",
      description: "",
      proposed: false,
      active: true,
      orderIndex: 1,
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_ferdosi").set({
      userId: ALICE_UID,
      fullName: "محسن فردوسی",
      phone: "",
      personnelCode: "",
      directManagerName: "مسئول معاونت",
      startDateJalali: "1405-10-01",
      accessRole: "SUPER_ADMIN",
      active: true,
      notes: "",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_ferdosi").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("employees").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_ferdosi").update({
      fullName: "Hijacked",
      updatedAt: now(),
    })
  );
});

test("Kotlin-aligned OrgUnit, Mission, and Shadow Update rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const root = aliceDb.collection("users").doc(ALICE_UID);

  // Valid mission create (NO @DocumentId `id` field)
  await assertSucceeds(
    root.collection("missions").doc("mis_01").set({
      userId: ALICE_UID,
      code: "م-1405-0001",
      title: "برگزاری نشست تبیینی",
      objectives: "هماهنگی سخنرانان",
      unitId: "dir_enlightenment",
      unitName: "مدیریت روشنگری و جهاد تبیین",
      ownerName: "محمود میرزایی",
      memberNames: ["علی قدیری کیا"],
      startDateJalali: "1405-10-01",
      endDateJalali: "1405-10-08",
      manualLocation: "سالن کنفرانس معاونت",
      priority: "IMPORTANT",
      status: "IN_PROGRESS",
      progressPercent: 40,
      resultSummary: "",
      linkedLetterNumber: "",
      linkedDecisionTitle: "",
      reports: [],
      history: ["1405/10/01 • ثبت اولیه"],
      attachments: [],
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    root.collection("missions").doc("mis_01").update({
      progressPercent: 80,
      status: "COMPLETED",
      updatedAt: now(),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    root.collection("missions").doc("mis_01").update({
      ghostAdminFlag: true,
      updatedAt: now(),
    })
  );

  // Reject future timestamp
  await assertFails(
    root.collection("missions").doc("mis_02").set({
      userId: ALICE_UID,
      code: "م-1405-0002",
      title: "Invalid future time",
      objectives: "",
      unitId: "",
      unitName: "",
      ownerName: "",
      memberNames: [],
      startDateJalali: "1405-10-01",
      endDateJalali: "1405-10-02",
      manualLocation: "",
      priority: "NORMAL",
      status: "INITIAL",
      progressPercent: 0,
      resultSummary: "",
      linkedLetterNumber: "",
      linkedDecisionTitle: "",
      reports: [],
      history: [],
      attachments: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Locked indicator number on Letter cannot be altered or deleted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("letters").doc("ltr_01");

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      indicatorNumber: "",
      letterNumber: "123",
      lockedNumber: false,
      letterType: "INCOMING",
      subject: "دعوتنامه شورای فرهنگی",
      summary: "دعوت برای جلسه هفتگی",
      sender: "دفتر مرکزی",
      recipient: "معاونت",
      letterDateJalali: "1405-10-01",
      receivedDateJalali: "1405-10-01",
      responseDeadlineJalali: "1405-10-05",
      priority: "NORMAL",
      confidentiality: "NORMAL",
      unitId: "dir_secretariat",
      unitName: "دبیرخانه مرکزی",
      assigneeName: "محسن فردوسی",
      status: "DRAFT",
      requiredActions: "",
      relatedReference: "",
      attachmentNames: [],
      aiExtracted: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Locking indicator number succeeds
  await assertSucceeds(
    ref.update({
      indicatorNumber: "1405/م/ح/1001",
      lockedNumber: true,
      status: "REGISTERED",
      updatedAt: now(),
    })
  );

  // Changing locked number fails
  await assertFails(
    ref.update({
      indicatorNumber: "1405/م/ح/9999",
      updatedAt: now(),
    })
  );

  // Unlocking fails
  await assertFails(
    ref.update({
      lockedNumber: false,
      updatedAt: now(),
    })
  );

  // Deleting locked letter fails
  await assertFails(ref.delete());
});

test("Activity logs are strictly append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").doc("log_01");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      action: "ثبت نامه",
      entityType: "مکاتبات اداری",
      entityTitle: "نامه آزمایشی",
      actorName: "محسن فردوسی",
      details: "توضیح",
      dateJalali: "1405-10-01",
      createdAt: past(),
    })
  );

  await assertFails(logRef.update({ action: "Tampered" }));
  await assertFails(logRef.delete());
});
