const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_maryono";
const ADMIN_EMAIL = "maryono.skw@gmail.com";
const STAFF_UID = "staff_user_1";
const OTHER_UID = "staff_user_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validLogPayload(userId, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId,
    tanggal: "2026-12-31",
    jam: "08:05:12",
    bulanTahun: "2026-12",
    staffId: "p004",
    nik: "3216000000000004",
    nama: "MARYONO",
    jabatan: "Operator Pendukung / IT",
    divisi: "Pimpinan & Kesekretariatan",
    statusKehadiran: "Masuk",
    fotoSelfieBase64: "",
    lokasiGps: "-6.136000, 107.145000",
    latitude: -6.136,
    longitude: 107.145,
    jarakMeter: 12.5,
    dalamRadius: true,
    catatan: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Bootstrapped verified admin can manage admins and audit logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(`users/${STAFF_UID}/attendanceLogs`).doc("log_1").set(validLogPayload(STAFF_UID));
  });
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Admin can add a secondary admin
  await assertSucceeds(
    adminDb.collection("admins").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: "sekdes@sukawangi.id",
      nama: "SUGIHARTO",
      jabatan: "Sekretaris Desa",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Admin can list admins
  await assertSucceeds(adminDb.collection("admins").get());
  // Admin can read & update another user's log status/note
  await assertSucceeds(adminDb.collection(`users/${STAFF_UID}/attendanceLogs`).doc("log_1").get());
  await assertSucceeds(
    adminDb.collection(`users/${STAFF_UID}/attendanceLogs`).doc("log_1").update({
      statusKehadiran: "Dinas Luar",
      catatan: "Koreksi admin",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Admin can remove secondary admin, but cannot delete self
  await assertSucceeds(adminDb.collection("admins").doc(OTHER_UID).delete());
  await assertFails(adminDb.collection("admins").doc(ADMIN_UID).delete());
});

test("Email spoofing with email_verified=false is denied admin access", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("admins").get());
  await assertFails(
    spoofDb.collection("admins").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: ADMIN_EMAIL,
      nama: "Spoofer",
      jabatan: "Fake",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Non-admin cannot self-assign admin role or list admins", async () => {
  const userDb = testEnv.authenticatedContext(STAFF_UID, {
    email: "user@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(userDb.collection("admins").get());
  await assertSucceeds(userDb.collection("admins").doc(STAFF_UID).get()); // Own check returns non-existent doc cleanly
  await assertFails(
    userDb.collection("admins").doc(STAFF_UID).set({
      uid: STAFF_UID,
      email: "user@example.com",
      nama: "Regular User",
      jabatan: "Staf",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Dynamic admin added to /admins/{uid} gains admin read/update access", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(OTHER_UID).set({
      uid: OTHER_UID,
      email: "sekdes@sukawangi.id",
      nama: "SUGIHARTO",
      jabatan: "Sekretaris Desa",
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection(`users/${STAFF_UID}/attendanceLogs`).doc("log_a").set(validLogPayload(STAFF_UID));
  });
  const dynAdminDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "sekdes@sukawangi.id",
    email_verified: true,
  }).firestore();
  await assertSucceeds(dynAdminDb.collection(`users/${STAFF_UID}/attendanceLogs`).get());
  await assertSucceeds(dynAdminDb.collection(`users/${STAFF_UID}/attendanceLogs`).doc("log_a").update({
    catatan: "Terverifikasi Sekdes",
    updatedAt: new Date(Date.now() - 100),
  }));
});

test("Owner create validation rejects invalid status, extra keys, and future timestamps", async () => {
  const userDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const col = userDb.collection(`users/${STAFF_UID}/attendanceLogs`);
  await assertSucceeds(col.doc("ok_log").set(validLogPayload(STAFF_UID)));
  await assertFails(col.doc("bad_status").set(validLogPayload(STAFF_UID, { statusKehadiran: "Bolos" })));
  await assertFails(col.doc("ghost").set(validLogPayload(STAFF_UID, { isVerified: true })));
  await assertFails(col.doc("extra_id").set(validLogPayload(STAFF_UID, { id: "extra_id" })));
  await assertFails(col.doc("future_ts").set(validLogPayload(STAFF_UID, { createdAt: new Date(Date.now() + 60000) })));
});
