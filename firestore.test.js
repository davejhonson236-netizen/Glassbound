const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const INSPECTOR_UID = "inspector_graham_1";
const MEDIUM_UID = "medium_elias_2";
const INTRUDER_UID = "intruder_999";
const ROOM_CODE = "BW1924";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeInitialRoom(hostUid, role, ts) {
  return {
    roomCode: ROOM_CODE,
    hostUid,
    status: "WAITING",
    currentLevel: 1,
    inspectorUid: role === "INSPECTOR" ? hostUid : "",
    mediumUid: role === "MEDIUM" ? hostUid : "",
    inspectorName: role === "INSPECTOR" ? "Грэм" : "",
    mediumName: role === "MEDIUM" ? "Элиас" : "",
    memberUids: [hostUid],
    pencilPickedUp: false,
    guestbookRubbed: false,
    tuningForkPickedUp: false,
    deskGhostTuned: false,
    ghostAudioPlayed: false,
    phoneSolved: false,
    newspaperPickedUp: false,
    memoryCandlePickedUp: false,
    inspectorAtMirror: false,
    mediumAtMirror: false,
    newspaperHeldToMirror: false,
    mirrorFrostCleared: false,
    mirrorShardPickedUp: false,
    mirrorSynced: false,
    trunkUnlocked: false,
    brassKeyPickedUp: false,
    handkerchiefPickedUp: false,
    frontDoorInspected: false,
    clockUnlocked: false,
    clockGearsAligned: false,
    doorGhostTriggered: false,
    fireplaceGlyphsRevealed: false,
    clockWeightLeft: 3,
    clockWeightCenter: 3,
    clockWeightRight: 3,
    paintingShifted: false,
    studyKeyPickedUp: false,
    deductionOpen: false,
    inspectorSuspectPick: "",
    mediumSuspectPick: "",
    inspectorItemPick: "",
    mediumItemPick: "",
    inspectorConfirmed: false,
    mediumConfirmed: false,
    deductionSolved: false,
    studyDoorOpened: false,
    glyphNote1: "",
    glyphNote2: "",
    glyphNote3: "",
    glyphNote4: "",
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

test("Unauthenticated users cannot read or write rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("rooms").doc(ROOM_CODE).set(makeInitialRoom(INSPECTOR_UID, "INSPECTOR", ts)));
  await assertFails(unauthDb.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("rooms").get());
});

test("Host creates room, partner joins by code, intruder is blocked once ACTIVE", async () => {
  const inspectorDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const mediumDb = testEnv.authenticatedContext(MEDIUM_UID).firestore();
  const intruderDb = testEnv.authenticatedContext(INTRUDER_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Host creates room as Inspector
  await assertSucceeds(
    inspectorDb.collection("rooms").doc(ROOM_CODE).set(makeInitialRoom(INSPECTOR_UID, "INSPECTOR", created))
  );

  // Partner can fetch WAITING room by exact code and join as Medium
  await assertSucceeds(mediumDb.collection("rooms").doc(ROOM_CODE).get());
  await assertSucceeds(
    mediumDb.collection("rooms").doc(ROOM_CODE).update({
      mediumUid: MEDIUM_UID,
      mediumName: "Элиас",
      memberUids: [INSPECTOR_UID, MEDIUM_UID],
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Intruder cannot read or update ACTIVE room
  await assertFails(intruderDb.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(
    intruderDb.collection("rooms").doc(ROOM_CODE).update({
      pencilPickedUp: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Members can update puzzle state (Inspector + Medium Echo mechanics)
  await assertSucceeds(
    inspectorDb.collection("rooms").doc(ROOM_CODE).update({
      pencilPickedUp: true,
      clockWeightLeft: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    mediumDb.collection("rooms").doc(ROOM_CODE).update({
      tuningForkPickedUp: true,
      deskGhostTuned: true,
      memoryCandlePickedUp: true,
      mirrorFrostCleared: true,
      mirrorShardPickedUp: true,
      clockGearsAligned: true,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    inspectorDb.collection("rooms").doc(ROOM_CODE).update({
      ghostCheatField: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    inspectorDb.collection("rooms").doc(ROOM_CODE).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-bounds clock weight
  await assertFails(
    inspectorDb.collection("rooms").doc(ROOM_CODE).update({
      clockWeightLeft: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Terminal state locking prevents edits after COMPLETED", async () => {
  const inspectorDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const mediumDb = testEnv.authenticatedContext(MEDIUM_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    inspectorDb.collection("rooms").doc(ROOM_CODE).set(makeInitialRoom(INSPECTOR_UID, "INSPECTOR", ts))
  );
  await assertSucceeds(
    mediumDb.collection("rooms").doc(ROOM_CODE).update({
      mediumUid: MEDIUM_UID,
      mediumName: "Элиас",
      memberUids: [INSPECTOR_UID, MEDIUM_UID],
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertSucceeds(
    inspectorDb.collection("rooms").doc(ROOM_CODE).update({
      status: "COMPLETED",
      deductionSolved: true,
      studyDoorOpened: true,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Any subsequent write must fail
  await assertFails(
    mediumDb.collection("rooms").doc(ROOM_CODE).update({
      glyphNote1: "late edit",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Whispers subcollection enforces room membership and query alignment", async () => {
  const inspectorDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const mediumDb = testEnv.authenticatedContext(MEDIUM_UID).firestore();
  const intruderDb = testEnv.authenticatedContext(INTRUDER_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    inspectorDb.collection("rooms").doc(ROOM_CODE).set(makeInitialRoom(INSPECTOR_UID, "INSPECTOR", ts))
  );
  await assertSucceeds(
    mediumDb.collection("rooms").doc(ROOM_CODE).update({
      mediumUid: MEDIUM_UID,
      mediumName: "Элиас",
      memberUids: [INSPECTOR_UID, MEDIUM_UID],
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Member sends a whisper
  await assertSucceeds(
    mediumDb.collection("rooms").doc(ROOM_CODE).collection("whispers").doc("msg_1").set({
      senderUid: MEDIUM_UID,
      senderRole: "MEDIUM",
      senderName: "Элиас",
      text: "Символы: Луна, Ключ, Ворон, Песочные часы!",
      symbolTag: "MOON",
      memberUids: [INSPECTOR_UID, MEDIUM_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered query by memberUids succeeds for Inspector
  await assertSucceeds(
    inspectorDb
      .collection("rooms")
      .doc(ROOM_CODE)
      .collection("whispers")
      .where("memberUids", "array-contains", INSPECTOR_UID)
      .get()
  );

  // Unfiltered list query fails
  await assertFails(
    inspectorDb.collection("rooms").doc(ROOM_CODE).collection("whispers").get()
  );

  // Intruder cannot read msg_1 directly or query Inspector's whispers
  await assertFails(
    intruderDb.collection("rooms").doc(ROOM_CODE).collection("whispers").doc("msg_1").get()
  );
  await assertFails(
    intruderDb
      .collection("rooms")
      .doc(ROOM_CODE)
      .collection("whispers")
      .where("memberUids", "array-contains", INSPECTOR_UID)
      .get()
  );
  // Self-filtered query is statically allowed by rules and leaks 0 documents
  const intruderSnap = await assertSucceeds(
    intruderDb
      .collection("rooms")
      .doc(ROOM_CODE)
      .collection("whispers")
      .where("memberUids", "array-contains", INTRUDER_UID)
      .get()
  );
  if (!intruderSnap.empty) {
    throw new Error("Intruder query must return 0 documents");
  }
  await assertFails(
    intruderDb.collection("rooms").doc(ROOM_CODE).collection("whispers").doc("msg_2").set({
      senderUid: INTRUDER_UID,
      senderRole: "MEDIUM",
      senderName: "Хакер",
      text: "Привет",
      symbolTag: "",
      memberUids: [INSPECTOR_UID, MEDIUM_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Reject tampered future timestamps and unfiltered room list queries", async () => {
  const inspectorDb = testEnv.authenticatedContext(INSPECTOR_UID).firestore();
  const futureTs = new Date(Date.now() + 60000);
  await assertFails(
    inspectorDb.collection("rooms").doc(ROOM_CODE).set(makeInitialRoom(INSPECTOR_UID, "INSPECTOR", futureTs))
  );
  await assertFails(inspectorDb.collection("rooms").get());
  await assertSucceeds(
    inspectorDb.collection("rooms").where("memberUids", "array-contains", INSPECTOR_UID).get()
  );
});
