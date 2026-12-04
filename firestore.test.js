const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const ORG_1 = "org_rexon_1";
const SOC_1 = "soc_greenwood";
const SOC_2 = "soc_silveroak";
const FLAT_A101 = "flat_a101";
const FLAT_B202 = "flat_b202";

const OWNER_UID = "owner_alice_101";
const OWNER_EMAIL = "alice@example.com";
const TENANT_UID = "tenant_bob_202";
const TENANT_EMAIL = "bob@example.com";
const FAMILY_UID = "family_cara_101";
const FAMILY_EMAIL = "cara@example.com";
const OTHER_SOC_UID = "owner_dan_soc2";
const OTHER_SOC_EMAIL = "dan@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
}

async function seedCentralFixtures() {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const t = pastDate(20000);

    await db.collection("societies").doc(SOC_1).set({
      organizationId: ORG_1,
      name: "Greenwood Residences",
      address: "14 Park Avenue",
      city: "Pune",
      helplinePhone: "+91-20-5550100",
      securityGatePhone: "+91-20-5550199",
      officeEmail: "office@greenwood.example.com",
      visitorApprovalEnabled: true,
      updatedAt: t,
    });

    await db.collection("flats").doc(FLAT_A101).set({
      organizationId: ORG_1,
      societyId: SOC_1,
      towerId: "tower_a",
      towerName: "Tower A",
      wingId: "wing_east",
      wingName: "East Wing",
      flatNumber: "A-101",
      floor: 1,
      areaSqFt: 1450,
      occupancyType: "owner_occupied",
      intercomExt: "1101",
      parkingSlots: "P1-14",
      visitorApprovalEnabled: true,
      updatedAt: t,
    });

    await db.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      email: OWNER_EMAIL,
      displayName: "Alice Sharma",
      phone: "+91-9876543210",
      role: "flat_owner",
      organizationId: ORG_1,
      societyId: SOC_1,
      societyName: "Greenwood Residences",
      towerName: "Tower A",
      wingName: "East Wing",
      flatId: FLAT_A101,
      flatNumber: "A-101",
      status: "active",
      residentialAccess: true,
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("users").doc(FAMILY_UID).set({
      uid: FAMILY_UID,
      email: FAMILY_EMAIL,
      displayName: "Cara Sharma",
      role: "family_member",
      organizationId: ORG_1,
      societyId: SOC_1,
      societyName: "Greenwood Residences",
      flatId: FLAT_A101,
      flatNumber: "A-101",
      status: "active",
      residentialAccess: true,
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("users").doc(TENANT_UID).set({
      uid: TENANT_UID,
      email: TENANT_EMAIL,
      displayName: "Bob Verma",
      role: "tenant",
      organizationId: ORG_1,
      societyId: SOC_1,
      societyName: "Greenwood Residences",
      flatId: FLAT_B202,
      flatNumber: "B-202",
      status: "active",
      residentialAccess: true,
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("users").doc(OTHER_SOC_UID).set({
      uid: OTHER_SOC_UID,
      email: OTHER_SOC_EMAIL,
      displayName: "Dan Rao",
      role: "flat_owner",
      organizationId: "org_other",
      societyId: SOC_2,
      societyName: "Silveroak Towers",
      flatId: "flat_s2_301",
      flatNumber: "301",
      status: "active",
      residentialAccess: true,
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("notices").doc("notice_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      title: "Water Tank Maintenance",
      body: "Scheduled cleaning from 10 AM to 1 PM.",
      category: "Utilities",
      priority: "important",
      issuedBy: "Society Office",
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("announcements").doc("ann_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      title: "Annual General Meeting",
      body: "Clubhouse Hall, Sunday at 11 AM.",
      category: "Meeting",
      eventDateText: "Sun, 14 Dec",
      venue: "Clubhouse",
      pinned: true,
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("maintenance_bills").doc("bill_dec_a101").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      billingPeriod: "December 2026",
      dueDate: "2026-12-15",
      baseAmount: 3500,
      waterCharges: 450,
      sinkingFund: 550,
      penaltyAmount: 0,
      totalAmount: 4500,
      status: "unpaid",
      createdAt: t,
      updatedAt: t,
    });

    await db.collection("visitors").doc("vis_pending_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      visitorName: "Ramesh Courier",
      phone: "9988776655",
      purpose: "Delivery",
      gateName: "Main Gate",
      status: "pending_approval",
      createdByUid: "gate_staff",
      createdAt: t,
      updatedAt: t,
    });
  });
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
  await seedCentralFixtures();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(OWNER_UID).get());
  await assertFails(unauth.collection("societies").doc(SOC_1).get());
  await assertFails(unauth.collection("notices").where("societyId", "==", SOC_1).get());
  await assertFails(unauth.collection("complaints").doc("c1").set({ title: "Test" }));
});

test("Public user cannot self-register without valid verified invitation", async () => {
  const t = pastDate();
  const rogueDb = testEnv
    .authenticatedContext("rogue_uid", { email: "rogue@example.com", email_verified: true })
    .firestore();

  await assertFails(
    rogueDb.collection("users").doc("rogue_uid").set({
      uid: "rogue_uid",
      email: "rogue@example.com",
      displayName: "Rogue",
      role: "flat_owner",
      organizationId: ORG_1,
      societyId: SOC_1,
      societyName: "Greenwood Residences",
      flatId: FLAT_A101,
      flatNumber: "A-101",
      status: "active",
      residentialAccess: true,
      invitationId: "nonexistent",
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Verified resident can claim authorized invitation atomically", async () => {
  const t = pastDate(10000);
  const inviteId = "inv_new_owner";
  const newUid = "new_resident_uid";
  const newEmail = "newowner@example.com";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("resident_invitations").doc(inviteId).set({
      email: newEmail,
      displayName: "Priya Nair",
      role: "flat_owner",
      organizationId: ORG_1,
      societyId: SOC_1,
      societyName: "Greenwood Residences",
      towerName: "Tower A",
      wingName: "East Wing",
      flatId: FLAT_A101,
      flatNumber: "A-101",
      status: "pending",
      createdAt: t,
      updatedAt: t,
    });
  });

  const db = testEnv
    .authenticatedContext(newUid, { email: newEmail, email_verified: true })
    .firestore();

  // Can list own pending invitation
  await assertSucceeds(
    db.collection("resident_invitations").where("email", "==", newEmail).get()
  );

  // Batch claim succeeds
  const batch = db.batch();
  const now = pastDate(500);
  batch.set(db.collection("users").doc(newUid), {
    uid: newUid,
    email: newEmail,
    displayName: "Priya Nair",
    role: "flat_owner",
    organizationId: ORG_1,
    societyId: SOC_1,
    societyName: "Greenwood Residences",
    towerName: "Tower A",
    wingName: "East Wing",
    flatId: FLAT_A101,
    flatNumber: "A-101",
    status: "active",
    residentialAccess: true,
    invitationId: inviteId,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(db.collection("resident_invitations").doc(inviteId), {
    status: "accepted",
    acceptedByUid: newUid,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());
});

test("Resident profile update allows contact fields only and blocks role/org/flat escalation", async () => {
  await seedCentralFixtures();
  const aliceDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(OWNER_UID).update({
      displayName: "Alice S.",
      phone: "+91-9999988888",
      emergencyContact: "9988776655",
      updatedAt: pastDate(500),
    })
  );

  // Role escalation fails
  await assertFails(
    aliceDb.collection("users").doc(OWNER_UID).update({
      role: "society_admin",
      updatedAt: pastDate(500),
    })
  );

  // Switching flat fails
  await assertFails(
    aliceDb.collection("users").doc(OWNER_UID).update({
      flatId: FLAT_B202,
      updatedAt: pastDate(500),
    })
  );

  // Ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(OWNER_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Cross-society and cross-flat isolation is strictly enforced", async () => {
  await seedCentralFixtures();
  const aliceDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(TENANT_UID).firestore();
  const danDb = testEnv.authenticatedContext(OTHER_SOC_UID).firestore();

  // Alice can read own society, flat, notices, bills
  await assertSucceeds(aliceDb.collection("societies").doc(SOC_1).get());
  await assertSucceeds(aliceDb.collection("flats").doc(FLAT_A101).get());
  await assertSucceeds(
    aliceDb.collection("notices").where("organizationId", "==", ORG_1).where("societyId", "==", SOC_1).get()
  );
  await assertSucceeds(
    aliceDb.collection("maintenance_bills")
      .where("organizationId", "==", ORG_1)
      .where("societyId", "==", SOC_1)
      .where("flatId", "==", FLAT_A101)
      .get()
  );

  // Unfiltered list queries fail
  await assertFails(aliceDb.collection("notices").get());
  await assertFails(aliceDb.collection("maintenance_bills").get());

  // Bob (Flat B-202) cannot read Alice's flat or bills (Flat A-101)
  await assertFails(bobDb.collection("flats").doc(FLAT_A101).get());
  await assertFails(bobDb.collection("maintenance_bills").doc("bill_dec_a101").get());

  // Dan (Society 2) cannot read Society 1 notices or societies
  await assertFails(danDb.collection("societies").doc(SOC_1).get());
  await assertFails(danDb.collection("notices").doc("notice_1").get());
});

test("Family members, vehicles, visitors, payments, complaints, and support work with RBAC bounds", async () => {
  await seedCentralFixtures();
  const aliceDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const caraDb = testEnv.authenticatedContext(FAMILY_UID).firestore();
  const t = pastDate(500);

  // Owner can add family member & vehicle
  await assertSucceeds(
    aliceDb.collection("family_members").doc("fam_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      name: "Rohan Sharma",
      relation: "Son",
      phone: "9876500001",
      residentialAccess: true,
      status: "active",
      addedByUid: OWNER_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    aliceDb.collection("vehicles").doc("veh_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      vehicleNumber: "MH12AB1234",
      vehicleType: "Car",
      modelName: "Honda City",
      color: "Silver",
      parkingSlot: "P1-14",
      status: "active",
      addedByUid: OWNER_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Family member cannot add vehicles or submit payments, but can read
  await assertFails(
    caraDb.collection("vehicles").doc("veh_2").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      vehicleNumber: "MH12XY9999",
      vehicleType: "Bike",
      status: "active",
      addedByUid: FAMILY_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Resident can approve pending visitor, but cannot update again once approved
  await assertSucceeds(
    aliceDb.collection("visitors").doc("vis_pending_1").update({
      status: "approved",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.collection("visitors").doc("vis_pending_1").update({
      status: "rejected",
      updatedAt: pastDate(100),
    })
  );

  // Resident can pre-approve visitor
  await assertSucceeds(
    aliceDb.collection("visitors").doc("vis_pre_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      visitorName: "Neha Guest",
      purpose: "Guest",
      status: "approved",
      passCode: "4821",
      createdByUid: OWNER_UID,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Owner can submit maintenance payment confirmation for own flat bill
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      billId: "bill_dec_a101",
      billingPeriod: "December 2026",
      amountPaid: 4500,
      paymentMethod: "UPI",
      transactionRef: "UPI123456789",
      paidByUid: OWNER_UID,
      paidByName: "Alice Sharma",
      status: "pending_verification",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Resident cannot write notices or bills
  await assertFails(
    aliceDb.collection("notices").doc("notice_hack").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      title: "Fake",
      body: "Fake",
      category: "General",
      priority: "urgent",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Resident can create complaint & support ticket
  await assertSucceeds(
    aliceDb.collection("complaints").doc("comp_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      title: "Lobby Light Flickering",
      category: "Electrical",
      description: "First floor lobby light near lift is flickering.",
      priority: "Medium",
      status: "open",
      createdByUid: OWNER_UID,
      createdByName: "Alice Sharma",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("sup_1").set({
      organizationId: ORG_1,
      societyId: SOC_1,
      flatId: FLAT_A101,
      userId: OWNER_UID,
      userName: "Alice Sharma",
      subject: "Gate Intercom Sync",
      category: "Intercom",
      message: "Please verify our flat intercom extension 1101.",
      status: "open",
      createdAt: t,
      updatedAt: t,
    })
  );
});
