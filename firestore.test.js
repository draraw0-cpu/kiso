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
    enabledWidgets: ["CLOCK", "BATTERY", "MUSIC", "NOTES", "SEARCH", "GAMESPACE"],
    mascotEnabled: true,
    mascotMoodStyle: "CHEERFUL",
    mascotPosX: 0.82,
    mascotPosY: 0.22,
    swipeUpAction: "OPEN_DRAWER",
    swipeDownAction: "OPEN_SPOTLIGHT",
    doubleTapAction: "OPEN_GAMESPACE",
    vaultPinHash: "",
    vaultSalt: "",
    hiddenPackages: [],
    gamePackages: ["com.miHoYo.GenshinImpact"],
    gameProfile: "PRO_GAMER",
    recentPackages: ["com.android.chrome"],
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validFolderPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Mạng xã hội",
    accentTag: "SORA",
    packages: ["com.android.chrome", "com.android.dialer"],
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot access config or folders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/launcherConfig`).doc("current").get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/folders`).get());
});

test("Owner can update Game Space fields, new presets, and App Folders cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const configRef = aliceDb.collection(`users/${ALICE_UID}/launcherConfig`).doc("current");

  await assertSucceeds(configRef.set(validConfigPayload(ALICE_UID, created)));
  await assertSucceeds(configRef.update({
    themeStyle: "GAMING_MECHA",
    gameProfile: "PRO_GAMER",
    gamePackages: ["com.miHoYo.GenshinImpact", "com.garena.game.kgvn"],
    recentPackages: ["com.miHoYo.GenshinImpact"],
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject invalid gameProfile
  await assertFails(configRef.update({
    gameProfile: "OVERCLOCK_999",
    updatedAt: new Date(Date.now() - 500),
  }));

  // AppFolder CRUD
  const folderRef = aliceDb.collection(`users/${ALICE_UID}/folders`).doc("folder_1");
  await assertSucceeds(folderRef.set(validFolderPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/folders`).get());
  await assertSucceeds(folderRef.update({
    name: "Anime & Games",
    packages: ["com.miHoYo.GenshinImpact"],
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(folderRef.delete());

  // Cross-user denial on folders
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/folders`).get());
});

function validLayoutBackupPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Setup Liquid Glass Tối Giản",
    visualSkin: "LIQUID_GLASS",
    gridColumns: 4,
    iconShape: "SQUIRCLE",
    iconScale: 1.0,
    showLabels: true,
    glassOpacity: 0.72,
    wallpaperId: "sakura",
    dockPackages: ["com.android.dialer", "com.android.chrome"],
    slotsJson: '[{"id":"w_clock","kind":"WIDGET","page":0,"col":0,"row":0,"spanX":4,"spanY":2,"widgetType":"CLOCK_WEATHER"}]',
    slotCount: 1,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

test("CloudLayoutBackup rules enforce ownership and strict schema validation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  // Unauthenticated read/write denied
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/layoutBackups`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/layoutBackups`).doc("bkp_unauth").set(validLayoutBackupPayload(ALICE_UID, created))
  );

  // Owner create, list, get, update, delete succeed
  const backupRef = aliceDb.collection(`users/${ALICE_UID}/layoutBackups`).doc("bkp_001");
  await assertSucceeds(backupRef.set(validLayoutBackupPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/layoutBackups`).get());
  await assertSucceeds(backupRef.get());
  await assertSucceeds(backupRef.update({
    name: "Setup Cyber Mono Pro",
    visualSkin: "CYBER_MONO",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject invalid visualSkin or oversized name
  await assertFails(backupRef.update({
    visualSkin: "UNKNOWN_SKIN",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(backupRef.update({
    name: "A".repeat(60),
    updatedAt: new Date(Date.now() - 500),
  }));

  // Cross-user Bob denied read, write, delete
  await assertFails(bobDb.collection(`users/${ALICE_UID}/layoutBackups`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/layoutBackups`).doc("bkp_001").delete());

  // Owner delete succeeds
  await assertSucceeds(backupRef.delete());
});
