const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kira_123";
const BOB_UID = "bob_kira_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validConfigPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    activePresetId: "sakura_dream",
    themeStyle: "SAKURA",
    darkMode: "SYSTEM",
    useDynamicColor: false,
    gridColumns: 4,
    gridRows: 5,
    iconShape: "SQUIRCLE",
    iconScale: 1.0,
    showLabels: true,
    glassBlurAlpha: 0.72,
    wallpaperId: "sakura",
    customWallpaperUri: "",
    dockPackages: ["com.android.dialer", "com.android.chrome"],
    pinnedHomePackages: ["com.android.settings"],
    enabledWidgets: ["CLOCK", "BATTERY", "MUSIC", "NOTES", "SEARCH"],
    mascotEnabled: true,
    mascotMoodStyle: "CHEERFUL",
    mascotPosX: 0.82,
    mascotPosY: 0.22,
    swipeUpAction: "OPEN_DRAWER",
    swipeDownAction: "OPEN_SPOTLIGHT",
    doubleTapAction: "OPEN_VAULT",
    vaultPinHash: "",
    vaultSalt: "",
    hiddenPackages: [],
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validPresetPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "My Sakura Setup",
    tagline: "Soft pastel pink anime workspace",
    themeStyle: "SAKURA",
    darkMode: "LIGHT",
    useDynamicColor: false,
    gridColumns: 4,
    gridRows: 5,
    iconShape: "FLOWER",
    iconScale: 1.05,
    showLabels: true,
    glassBlurAlpha: 0.75,
    wallpaperId: "sakura",
    enabledWidgets: ["CLOCK", "NOTES"],
    mascotEnabled: true,
    mascotMoodStyle: "CHEERFUL",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validNotePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    content: "Buy matcha latte & check schedule",
    completed: false,
    accentTag: "SAKURA",
    createdAt: timestamp,
    updatedAt: timestamp,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/launcherConfig`).doc("current").get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/launcherConfig`).doc("current").set(validConfigPayload(ALICE_UID)));
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/presets`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/quickNotes`).get());
});

test("Owner can create, read, partially update launcherConfig; immutable & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const configRef = aliceDb.collection(`users/${ALICE_UID}/launcherConfig`).doc("current");

  await assertSucceeds(configRef.set(validConfigPayload(ALICE_UID, created)));
  await assertSucceeds(configRef.get());

  // Valid partial update (applying preset / updating theme)
  await assertSucceeds(configRef.update({
    activePresetId: "cyber_neon",
    themeStyle: "CYBER_NEON",
    darkMode: "DARK",
    gridColumns: 5,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject mutating immutable createdAt
  await assertFails(configRef.update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject shadow/ghost field injection
  await assertFails(configRef.update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject invalid enum or out-of-bounds gridColumns
  await assertFails(configRef.update({
    gridColumns: 9,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject future timestamp tampering
  await assertFails(configRef.update({
    themeStyle: "MATCHA",
    updatedAt: new Date(Date.now() + 60000),
  }));
});

test("Owner can CRUD custom presets and quickNotes; invalid payloads rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Presets CRUD
  const presetRef = aliceDb.collection(`users/${ALICE_UID}/presets`).doc("preset_1");
  await assertSucceeds(presetRef.set(validPresetPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/presets`).get());
  await assertSucceeds(presetRef.update({
    name: "Sakura V2",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(presetRef.delete());

  // Reject preset with @DocumentId `id` injected into payload
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/presets`).doc("preset_bad").set({
      ...validPresetPayload(ALICE_UID, created),
      id: "preset_bad",
    })
  );

  // QuickNotes CRUD
  const noteRef = aliceDb.collection(`users/${ALICE_UID}/quickNotes`).doc("note_1");
  await assertSucceeds(noteRef.set(validNotePayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/quickNotes`).get());
  await assertSucceeds(noteRef.update({
    completed: true,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(noteRef.delete());

  // Reject oversized note content
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/quickNotes`).doc("note_big").set({
      ...validNotePayload(ALICE_UID, created),
      content: "a".repeat(200),
    })
  );
});

test("Cross-user access is strictly denied across all collections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection(`users/${BOB_UID}/launcherConfig`).doc("current").set(validConfigPayload(BOB_UID));
    await db.collection(`users/${BOB_UID}/presets`).doc("bob_preset").set(validPresetPayload(BOB_UID));
    await db.collection(`users/${BOB_UID}/quickNotes`).doc("bob_note").set(validNotePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/launcherConfig`).doc("current").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/launcherConfig`).doc("current").update({ themeStyle: "SAKURA", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.collection(`users/${BOB_UID}/presets`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/presets`).doc("bob_preset").delete());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/quickNotes`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/quickNotes`).doc("bob_note").delete());
});
