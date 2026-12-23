const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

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

function validProfile(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Rahim Creator",
    email: "rahim@example.com",
    photoUrl: "https://example.com/avatar.png",
    preferredLanguage: "BN",
    termsAccepted: true,
    guestMigratedCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProject(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    title: "দয়ালু ছেলে ও হরিণ",
    type: "VIDEO",
    language: "BN",
    prompt: "A kind boy helps a deer in a magical forest",
    content: "Scene 1: The boy meets the deer.",
    subtitle: "3D Cartoon Story",
    voiceStyle: "Male Warm",
    ageGroup: "10-15",
    videoStyle: "3D Cartoon",
    durationLabel: "0:30",
    scenePrompts: ["Boy enters forest", "Deer approaches gently"],
    favorite: false,
    source: "CLOUD",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write profiles or projects", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("projects").doc("p1").set(validProject(ALICE_UID)));
});

test("Owner can create, read, update, and delete own profile", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID);
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(ref.set(validProfile(ALICE_UID, created)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      displayName: "Rahim Updated",
      preferredLanguage: "BANGLISH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing users (PII protection)
  await assertFails(db.collection("users").get());

  // Reject mutating createdAt or injecting ghost fields
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, new Date(Date.now() + 60000)))
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access to profile and projects is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
    await adminDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").set(validProject(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hijack" }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").delete());
});

test("Owner can CRUD projects and list empty or populated subcollection", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = db.collection("users").doc(ALICE_UID).collection("projects");

  // Empty subcollection list must succeed (no resource.data reference in allow list)
  await assertSucceeds(projectsRef.get());

  const created = new Date(Date.now() - 10000);
  const pRef = projectsRef.doc("proj_001");
  await assertSucceeds(pRef.set(validProject(ALICE_UID, created)));
  await assertSucceeds(projectsRef.orderBy("createdAt", "desc").get());
  await assertSucceeds(pRef.get());

  // Partial favorite toggle update
  await assertSucceeds(
    pRef.update({
      favorite: true,
      title: "Updated Story",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field `id` on create (model uses @DocumentId)
  await assertFails(
    projectsRef.doc("proj_bad_id").set({
      ...validProject(ALICE_UID, created),
      id: "proj_bad_id",
    })
  );

  // Reject changing immutable type or source
  await assertFails(
    pRef.update({
      type: "STORY",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    pRef.update({
      source: "MIGRATED_GUEST",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid language enum
  await assertFails(
    projectsRef.doc("proj_bad_lang").set({
      ...validProject(ALICE_UID, created),
      language: "FR",
    })
  );

  // Reject invalid document ID characters
  await assertFails(projectsRef.doc("bad id with spaces!").set(validProject(ALICE_UID, created)));

  await assertSucceeds(pRef.delete());
});
