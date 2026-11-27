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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user: cannot read or write user profiles or aid_requests", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("aid_requests").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("req_1")
      .set({
        userId: ALICE_UID,
        protocolCode: "AMC-2026-1001",
        aidType: "CADEIRA_RODAS",
        fullName: "Maria Silva",
        status: "RECEBIDO",
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Authenticated owner: valid user profile create & update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Maria Silva",
      email: "maria@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Maria Aparecida Silva",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid Kotlin aid_request create, list, status update & delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const reqRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("aid_requests")
    .doc("req_wheelchair_1");

  // Mirrors AidRequestRepository create payload (no 'id' key, optional blank fields omitted)
  await assertSucceeds(
    reqRef.set({
      userId: ALICE_UID,
      protocolCode: "AMC-2026-4821",
      aidType: "CADEIRA_RODAS",
      fullName: "João Batista Souza",
      phone: "(11) 98765-4321",
      address: "Rua das Flores, 120 - Centro",
      weightKg: "72",
      attachedPhotoLabel: "Foto do RG (frente)",
      documentPhotoBase64: "dGVzdF9iYXNlNjQ=",
      status: "RECEBIDO",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirrors AidRequestRepository observeRequests query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Mirrors AidRequestRepository updateStatus partial update
  await assertSucceeds(
    reqRef.update({
      status: "EM_ANALISE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Advance to terminal state ENTREGUE
  await assertSucceeds(
    reqRef.update({
      status: "ENTREGUE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: cannot update once ENTREGUE
  await assertFails(
    reqRef.update({
      status: "APROVADO",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner can delete their own request
  await assertSucceeds(reqRef.delete());
});

test("Security bounds: reject extra 'id' field, invalid aidType, future timestamp, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reject 'id' field in payload when @DocumentId is used
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("req_bad_id")
      .set({
        id: "req_bad_id",
        userId: ALICE_UID,
        protocolCode: "AMC-2026-9999",
        aidType: "MULETAS",
        fullName: "Ana Paula",
        status: "RECEBIDO",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject unknown aidType
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("req_bad_type")
      .set({
        userId: ALICE_UID,
        protocolCode: "AMC-2026-9998",
        aidType: "INVALID_TYPE",
        fullName: "Ana Paula",
        status: "RECEBIDO",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("req_future_ts")
      .set({
        userId: ALICE_UID,
        protocolCode: "AMC-2026-9997",
        aidType: "ANDADORES",
        fullName: "Ana Paula",
        status: "RECEBIDO",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  // Seed Alice's document, verify Bob cannot read, list, update, or delete it
  await aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("aid_requests")
    .doc("alice_req")
    .set({
      userId: ALICE_UID,
      protocolCode: "AMC-2026-1111",
      aidType: "FRALDAS_GERIATRICAS",
      fullName: "Carlos Eduardo",
      phone: "11999998888",
      address: "Av. Brasil, 500",
      diaperSizeCode: "G",
      status: "RECEBIDO",
      createdAt: created,
      updatedAt: created,
    });

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("aid_requests").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("alice_req")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("alice_req")
      .update({
        status: "APROVADO",
        updatedAt: new Date(Date.now() - 100),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("aid_requests")
      .doc("alice_req")
      .delete()
  );
});
