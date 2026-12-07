const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_karyavah_1";
const BOB_UID = "bob_karyavah_2";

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

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any Shakha collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("attendance").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("collections").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mediaItems").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notices").get());
});

test("UserProfile: valid create/update succeeds; cross-user, shadow fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "সমীর বারুই",
      shakhaName: "বিবেকানন্দ প্রাতঃ শাখা",
      nagarName: "দক্ষিণ কলকাতা",
      shakhaTime: "সকাল ৬:০০ - ৭:০০",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      shakhaName: "কেশব প্রাতঃ শাখা",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ shakhaName: "Hijack", updatedAt: pastDate(500) }));

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
});

test("Swayamsevak members: CRUD, query list, PII isolation, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const memberRef = aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_01");
  await assertSucceeds(
    memberRef.set({
      name: "অরুণ সেন",
      phone: "9876543210",
      address: "বেহালা, কলকাতা",
      ageGroup: "TARUN",
      responsibility: "মুখ্যশিক্ষক",
      bloodGroup: "O+",
      joinedDate: "2024-01-15",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertSucceeds(memberRef.update({ responsibility: "কার্যবাহ", updatedAt: pastDate(1000) }));

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_01").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("members").get());

  // Invalid enum or extra @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_02").set({
      id: "mem_02",
      name: "Bad",
      phone: "",
      address: "",
      ageGroup: "TARUN",
      responsibility: "",
      bloodGroup: "",
      joinedDate: "2026-12-06",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_03").set({
      name: "Bad Enum",
      phone: "",
      address: "",
      ageGroup: "INVALID",
      responsibility: "",
      bloodGroup: "",
      joinedDate: "2026-12-06",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_04").set({
      name: "Future",
      phone: "",
      address: "",
      ageGroup: "BAL",
      responsibility: "",
      bloodGroup: "",
      joinedDate: "2026-12-06",
      active: true,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  await assertSucceeds(memberRef.delete());
});

test("Attendance, WeeklyCollection, MediaNoteItem, and NoticeItem: valid payloads & bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Attendance
  const attRef = aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("att_2026_12_06");
  await assertSucceeds(
    attRef.set({
      dateKey: "2026-12-06",
      year: 2026,
      month: 12,
      presentMemberIds: ["mem_01", "mem_02"],
      totalMembers: 10,
      presentCount: 2,
      notes: "রবিবার বিশেষ শাখা",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(attRef.update({ presentCount: 3, presentMemberIds: ["mem_01", "mem_02", "mem_03"], updatedAt: pastDate(1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("attendance").get());

  // WeeklyCollection
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_01");
  await assertSucceeds(
    colRef.set({
      dateKey: "2026-12-06",
      weekLabel: "সপ্তাহ ১ - ডিসেম্বর ২০২৬",
      year: 2026,
      month: 12,
      amount: 250.0,
      donorName: "সম্মিলিত সংগ্রহ",
      category: "SAPTAHIK",
      notes: "সাপ্তাহিক চাঁদা",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_neg").set({
      dateKey: "2026-12-06",
      weekLabel: "Bad",
      year: 2026,
      month: 12,
      amount: -50,
      donorName: "Test",
      category: "SAPTAHIK",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // MediaNoteItem
  const mediaRef = aliceDb.collection("users").doc(ALICE_UID).collection("mediaItems").doc("media_01");
  await assertSucceeds(
    mediaRef.set({
      title: "গুরু পূর্ণিমা উৎসবের ছবি",
      content: "শাখা প্রাঙ্গণে উৎসব উদযাপন",
      mediaType: "PHOTO",
      mediaUri: "content://media/picker/1",
      photoThumbnailBase64: "",
      category: "উৎসব",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mediaItems").doc("media_01").get());

  // NoticeItem
  const noticeRef = aliceDb.collection("users").doc(ALICE_UID).collection("notices").doc("notice_01");
  await assertSucceeds(
    noticeRef.set({
      title: "জরুরি বৈঠক",
      message: "আগামীকাল সকাল ৬টায় সকল স্বয়ংসেবককে পূর্ণ গণবেশে উপস্থিত থাকতে অনুরোধ করা হচ্ছে।",
      priority: "URGENT",
      eventDate: "2026-12-07 06:00",
      notified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(noticeRef.update({ priority: "IMPORTANT", updatedAt: pastDate(500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notices").get());
});
