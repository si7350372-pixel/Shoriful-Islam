const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_provider_1";
const BOB_UID = "bob_citizen_2";
const ADMIN_UID = "admin_mod_9";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProviderPayload(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    ownerId,
    fullName: "Karim Electronics",
    categoryId: "electronics_mechanic",
    mobileNumber: "01711000111",
    whatsappNumber: "01711000111",
    division: "Dhaka",
    district: "Dhaka",
    upazila: "Savar",
    addressDetail: "Savar Bazar, Main Road",
    bio: "TV, Fridge, AC and ceiling fan specialist with 10 years experience.",
    serviceHours: "9:00 AM - 9:00 PM",
    latitude: 23.8583,
    longitude: 90.2667,
    isApproved: false,
    sourceType: "COMMUNITY",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("providers").where("isApproved", "==", true).get());
  await assertFails(unauthDb.collection("providers").doc("prov_1").set(validProviderPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Provider registration enforces ownerId, pending approval, and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid pending registration succeeds (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_alice_1").set(validProviderPayload(ALICE_UID))
  );

  // Self-approval rejected for non-admin
  await assertFails(
    aliceDb.collection("providers").doc("prov_alice_bad").set(
      validProviderPayload(ALICE_UID, { isApproved: true })
    )
  );

  // Spoofed ownerId rejected
  await assertFails(
    aliceDb.collection("providers").doc("prov_spoof").set(validProviderPayload(BOB_UID))
  );

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("providers").doc("prov_extra_id").set(
      validProviderPayload(ALICE_UID, { id: "prov_extra_id" })
    )
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("providers").doc("prov_future_ts").set(
      validProviderPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Out-of-Bangladesh coordinates rejected
  await assertFails(
    aliceDb.collection("providers").doc("prov_bad_geo").set(
      validProviderPayload(ALICE_UID, { latitude: 40.7128, longitude: -74.006 })
    )
  );
});

test("Provider read/list isolation: approved public, unapproved owner/admin only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("providers").doc("prov_approved").set(
      validProviderPayload(ALICE_UID, { isApproved: true })
    );
    await db.collection("providers").doc("prov_pending").set(
      validProviderPayload(ALICE_UID, { isApproved: false })
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "si7350372@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_admin", {
    email: "si7350372@gmail.com",
    email_verified: false,
  }).firestore();

  // Matches Kotlin query: .whereEqualTo("isApproved", true)
  await assertSucceeds(bobDb.collection("providers").where("isApproved", "==", true).get());
  // Unfiltered query by non-admin rejected
  await assertFails(bobDb.collection("providers").get());

  // Bob can read approved, cannot read Alice's pending
  await assertSucceeds(bobDb.collection("providers").doc("prov_approved").get());
  await assertFails(bobDb.collection("providers").doc("prov_pending").get());

  // Alice can list her own submissions (.whereEqualTo("ownerId", uid))
  await assertSucceeds(aliceDb.collection("providers").where("ownerId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("providers").doc("prov_pending").get());

  // Verified admin can list all and approve
  await assertSucceeds(adminDb.collection("providers").get());
  await assertSucceeds(
    adminDb.collection("providers").doc("prov_pending").update({
      isApproved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unverified email spoof CANNOT act as admin
  await assertFails(spoofAdminDb.collection("providers").get());
  await assertFails(
    spoofAdminDb.collection("providers").doc("prov_pending").update({
      isApproved: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can edit profile fields but cannot self-approve or alter createdAt", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("providers").doc("prov_1").set(
      validProviderPayload(ALICE_UID, { isApproved: false })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid owner edit
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_1").update({
      bio: "Updated bio with AC gas refilling service",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot self-approve
  await assertFails(
    aliceDb.collection("providers").doc("prov_1").update({
      isApproved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot mutate createdAt
  await assertFails(
    aliceDb.collection("providers").doc("prov_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Another user cannot update Alice's provider
  await assertFails(
    bobDb.collection("providers").doc("prov_1").update({
      bio: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Reviews allow creation on existing providers and isolate edits to author", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("providers").doc("prov_1").set(
      validProviderPayload(ALICE_UID, { isApproved: true })
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    bobDb.collection("providers").doc("prov_1").collection("reviews").doc("rev_1").set({
      reviewerUid: BOB_UID,
      reviewerName: "Bob Rahman",
      rating: 5,
      comment: "Arrived quickly and fixed the fridge compressor!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // List reviews succeeds for signed-in user
  await assertSucceeds(bobDb.collection("providers").doc("prov_1").collection("reviews").get());

  // Out-of-range rating fails
  await assertFails(
    bobDb.collection("providers").doc("prov_1").collection("reviews").doc("rev_bad").set({
      reviewerUid: BOB_UID,
      reviewerName: "Bob Rahman",
      rating: 6,
      comment: "Invalid stars",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Orphan review on missing provider fails
  await assertFails(
    bobDb.collection("providers").doc("missing_prov").collection("reviews").doc("rev_orphan").set({
      reviewerUid: BOB_UID,
      reviewerName: "Bob Rahman",
      rating: 5,
      comment: "Orphan",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot edit Bob's review
  await assertFails(
    aliceDb.collection("providers").doc("prov_1").collection("reviews").doc("rev_1").update({
      comment: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User profiles and favorites remain strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Begum",
      languageMode: "BOTH",
      division: "Dhaka",
      district: "Dhaka",
      upazila: "Savar",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("prov_1").set({
      userId: ALICE_UID,
      providerId: "prov_1",
      providerName: "Karim Electronics",
      categoryId: "electronics_mechanic",
      createdAt: now,
    })
  );

  // Owner can list own favorites even when empty or populated
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("prov_1").delete());
});
