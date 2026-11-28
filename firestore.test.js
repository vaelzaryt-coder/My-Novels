const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_author_1";
const BOB_UID = "bob_author_2";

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

test("Unauthenticated access to novels, chapters, and profiles is denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("novels").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("novels").doc("tuo_novel").set({
      userId: ALICE_UID,
      title: "The Unsung One",
      status: "DRAFTING",
      favorite: true,
      archived: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update author profile, novels, volumes, and chapters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);

  // AuthorProfile create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      penName: "Vaelen Noctis",
      bio: "Dark fantasy novelist",
      avatarPreset: "default_author",
      dailyWordGoal: 1500,
      weeklyWordGoal: 10000,
      currentStreak: 7,
      todayWordCount: 840,
      weeklyWordCount: 6420,
      lastBackupLabel: "Synced",
      backupFrequency: "DAILY",
      autoBackupEnabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyWordGoal: 2000,
      todayWordCount: 1120,
      updatedAt: now,
    })
  );

  // Novel create & partial update (no `id` field inside payload)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_tuo").set({
      userId: ALICE_UID,
      title: "The Unsung One",
      subtitle: "Vengeance of the Fallen Hero",
      description: "An exiled champion returns through ash and betrayal.",
      genre: "Dark Fantasy",
      status: "DRAFTING",
      collectionName: "Ashen Crown Trilogy",
      coverKey: "tuo_cover",
      tags: ["dark-fantasy", "vengeance", "sword-and-sorcery"],
      targetWordCount: 90000,
      totalWordCount: 4250,
      chapterCount: 3,
      volumeCount: 1,
      favorite: true,
      archived: false,
      googleDocId: "",
      lastEditedEpochMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_tuo").update({
      totalWordCount: 4600,
      updatedAt: now,
    })
  );

  // Volume create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("volumes").doc("vol_1").set({
      userId: ALICE_UID,
      novelId: "novel_tuo",
      title: "Volume I: Ashes of the Fallen",
      summary: "The awakening in the Sunken Bastion.",
      orderIndex: 0,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Chapter create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapters").doc("chap_1").set({
      userId: ALICE_UID,
      novelId: "novel_tuo",
      volumeId: "vol_1",
      title: "Chapter I: The Obsidian Oath",
      content: "The bells of Vaelgard did not toll for heroes.",
      summary: "Kael awakens beneath the ruined citadel.",
      notes: "Establish crimson ember motif.",
      status: "REVISED",
      orderIndex: 0,
      wordCount: 9,
      targetWordCount: 2500,
      archived: false,
      googleDocId: "",
      lastEditedEpochMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chapters").doc("chap_1").update({
      content: "The bells of Vaelgard did not toll for fallen heroes.",
      wordCount: 10,
      updatedAt: now,
    })
  );

  // List subcollections (matches Kotlin snapshots queries)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("novels").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("volumes").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chapters").get());
});

test("Owner can create characters, world entries, story plans, quick notes, sessions, and backups", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("characters").doc("char_kael").set({
      userId: ALICE_UID,
      novelId: "novel_tuo",
      name: "Kaelen Veyr",
      role: "Fallen Champion",
      appearance: "Silver-streaked dark hair, obsidian mantle",
      personality: "Stoic, calculating, haunted",
      background: "Former Knight-Commander of Vaelgard",
      motivations: "Reclaim the stolen truth behind the Siege of Dusk",
      relationships: "Sworn rival to High Inquisitor Malakor",
      abilities: "Ashen Eclipse Blade",
      characterArc: "From vengeance toward reluctant redemption",
      importantEvents: "Betrayal at the Crimson Gate",
      personalNotes: "Keep dialogue sparse and measured.",
      portraitUri: "",
      linkedChapterIds: ["chap_1"],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("worldEntries").doc("world_1").set({
      userId: ALICE_UID,
      novelId: "novel_tuo",
      category: "KINGDOMS",
      title: "The Sunken Bastion of Vaelgard",
      summary: "Ancient fortress sunk into the Obsidian Rift.",
      details: "Built above a dormant rift of royal-blue starlight veins.",
      linkedEntityRefs: ["char_kael", "chap_1"],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("storyPlans").doc("plan_1").set({
      userId: ALICE_UID,
      novelId: "novel_tuo",
      kind: "TIMELINE_EVENT",
      title: "Fall of the Crimson Gate",
      description: "Seven years prior to Chapter 1.",
      chronologyOrder: 1,
      eraOrTimestamp: "Year 412 of the Iron Eclipse",
      statusLabel: "Canon",
      linkedChapterId: "chap_1",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quickNotes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Echoing bell motif",
      body: "Use silver bell chimes whenever the Oathbreaker speaks.",
      inbox: true,
      linkedNovelId: "novel_tuo",
      linkedChapterId: "",
      linkedTargetLabel: "The Unsung One",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      userId: ALICE_UID,
      novelId: "novel_tuo",
      chapterId: "chap_1",
      title: "Evening Sprint — Chapter I",
      actionType: "SESSION",
      wordsWritten: 640,
      durationMinutes: 25,
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bkp_1").set({
      userId: ALICE_UID,
      label: "Full Library Snapshot",
      provider: "CLOUD_STUDIO",
      scope: "FULL_LIBRARY",
      remoteId: "bkp_1",
      remoteUrl: "",
      sizeBytes: 18420,
      status: "COMPLETED",
      errorMessage: "",
      createdAt: past,
    })
  );
});

test("Cross-user access, ghost fields, future timestamps, and immutable field mutation are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_1").set({
      userId: ALICE_UID,
      title: "Alice Novel",
      status: "PLANNING",
      favorite: false,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("novels").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update / extra @DocumentId field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_2").set({
      id: "novel_2",
      userId: ALICE_UID,
      title: "Ghost ID",
      status: "PLANNING",
      favorite: false,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Immutable createdAt change denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("novels").doc("novel_future").set({
      userId: ALICE_UID,
      title: "Future Novel",
      status: "PLANNING",
      favorite: false,
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
