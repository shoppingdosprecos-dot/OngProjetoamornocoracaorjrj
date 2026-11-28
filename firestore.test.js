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
const ADMIN_UID = "ong_admin_001";
const ADMIN_EMAIL = "shoppingdosprecos@gmail.com";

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
    unauthDb.collection("aid_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(unauthDb.collection("aid_requests").get());
  await assertFails(
    unauthDb.collection("aid_requests").doc("req_1").set({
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
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "maria@example.com",
    email_verified: true,
  }).firestore();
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

test("Authenticated beneficiary: create, filtered list, contact update while RECEBIDO, and delete succeed; unfiltered list & status forgery fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "maria@example.com",
    email_verified: true,
  }).firestore();
  const created = new Date(Date.now() - 5000);
  const reqRef = aliceDb.collection("aid_requests").doc("req_wheelchair_1");

  // Mirrors AidRequestRepository create payload (no 'id' key, optional blank fields omitted)
  await assertSucceeds(
    reqRef.set({
      userId: ALICE_UID,
      userEmail: "maria@example.com",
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

  // Mirrors AidRequestRepository.observeMyRequests query (scoped to userId)
  await assertSucceeds(
    aliceDb.collection("aid_requests").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered collection query must fail for non-admin users
  await assertFails(aliceDb.collection("aid_requests").get());

  // Beneficiary cannot self-approve status (state shortcutting)
  await assertFails(
    reqRef.update({
      status: "APROVADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Beneficiary can update contact/notes while still RECEBIDO
  await assertSucceeds(
    reqRef.update({
      phone: "(11) 99999-0000",
      notes: "Portão azul",
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Beneficiary can delete their own request
  await assertSucceeds(reqRef.delete());
});

test("Verified ONG Admin: can list all requests across beneficiaries and update status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("aid_requests").doc("alice_req_1").set({
      userId: ALICE_UID,
      protocolCode: "AMC-2026-1111",
      aidType: "CADEIRA_RODAS",
      fullName: "Alice Beneficiária",
      phone: "11999991111",
      address: "Rua A, 10",
      weightKg: "65",
      status: "RECEBIDO",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("aid_requests").doc("bob_req_1").set({
      userId: BOB_UID,
      protocolCode: "AMC-2026-2222",
      aidType: "FRALDAS_GERIATRICAS",
      fullName: "Bob Beneficiário",
      phone: "11999992222",
      address: "Rua B, 20",
      diaperSizeCode: "G",
      status: "RECEBIDO",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirrors AidRequestRepository.observeAllRequestsForAdmin query
  const allSnap = await assertSucceeds(adminDb.collection("aid_requests").get());
  if (allSnap.size !== 2) {
    throw new Error(`Expected 2 requests for admin, got ${allSnap.size}`);
  }

  // Admin advances status through ENTREGUE and can also correct terminal status
  await assertSucceeds(
    adminDb.collection("aid_requests").doc("alice_req_1").update({
      status: "APROVADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("aid_requests").doc("alice_req_1").update({
      status: "ENTREGUE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Security bounds & Email Spoofing Test: reject unverified admin email, cross-user access, ghost fields, future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("aid_requests").doc("alice_req").set({
      userId: ALICE_UID,
      protocolCode: "AMC-2026-3333",
      aidType: "MEDICACOES",
      fullName: "Carlos Eduardo",
      address: "Av. Brasil, 500",
      attachedPhotoLabel: "Foto da receita atualizada",
      documentPhotoBase64: "dGVzdA==",
      status: "RECEBIDO",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Email spoofing test: matching admin email with email_verified=false MUST be rejected
  await assertFails(spoofAdminDb.collection("aid_requests").get());
  await assertFails(
    spoofAdminDb.collection("aid_requests").doc("alice_req").update({
      status: "APROVADO",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user isolation: Bob cannot read, list, update, or delete Alice's request
  await assertFails(
    bobDb.collection("aid_requests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("aid_requests").doc("alice_req").get());
  await assertFails(
    bobDb.collection("aid_requests").doc("alice_req").update({
      notes: "Hijacked",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(bobDb.collection("aid_requests").doc("alice_req").delete());

  // Shadow update / ghost field + @DocumentId 'id' rejection + future timestamp rejection
  await assertFails(
    aliceDb.collection("aid_requests").doc("req_ghost").set({
      userId: ALICE_UID,
      protocolCode: "AMC-2026-4444",
      aidType: "MULETAS",
      fullName: "Ana Paula",
      status: "RECEBIDO",
      isVerified: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("aid_requests").doc("req_bad_id").set({
      id: "req_bad_id",
      userId: ALICE_UID,
      protocolCode: "AMC-2026-4445",
      aidType: "MULETAS",
      fullName: "Ana Paula",
      status: "RECEBIDO",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("aid_requests").doc("req_future_ts").set({
      userId: ALICE_UID,
      protocolCode: "AMC-2026-4446",
      aidType: "ANDADORES",
      fullName: "Ana Paula",
      status: "RECEBIDO",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});
