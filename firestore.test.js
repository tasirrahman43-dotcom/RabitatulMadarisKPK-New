const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "tasirrahman43@gmail.com";
const OWNER_UID = "madrasa_owner_a";
const OTHER_UID = "madrasa_owner_b";
const WIFAQ_ID = "WIFAQ-KPK-1001";
const COMP_ID = "comp_hifz_2027";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminSpoofCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Public users can read public announcements, competitions, results, events_news, and payment_config/official", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("announcements").doc("ann_1").set({
      title: "Annual Hifz Exam",
      body: "Registration open.",
      priority: "IMPORTANT",
      pinned: true,
      authorUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("competitions").doc(COMP_ID).set({
      title: "Hifz Competition",
      category: "HIFZ",
      venue: "Peshawar",
      eventDate: "2027-02-15",
      feeAmountPkr: 500,
      status: "OPEN",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("payment_config").doc("official").set({
      easypaisaNumber: "03451234567",
      easypaisaTitle: "Rabitatul Madaris KPK",
      jazzcashNumber: "03001234567",
      jazzcashTitle: "Rabitatul Madaris KPK",
      updatedByUid: ADMIN_UID,
      updatedAt: ts,
    });
    await db.collection("results").doc("res_1").set({
      competitionId: COMP_ID,
      competitionTitle: "Hifz Competition",
      category: "HIFZ",
      position: 1,
      studentName: "Abdullah",
      madrasaName: "Jamia Darul Uloom",
      district: "Peshawar",
      publishedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("events_news").doc("evt_1").set({
      type: "EVENT",
      title: "Seminar",
      body: "Details here.",
      authorUid: ADMIN_UID,
      authorName: "Admin",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const pub = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(pub.collection("announcements").get());
  await assertSucceeds(pub.collection("competitions").get());
  await assertSucceeds(pub.collection("payment_config").doc("official").get());
  await assertSucceeds(pub.collection("results").get());
  await assertSucceeds(pub.collection("events_news").get());
  await assertFails(pub.collection("payment_config").get());
});

test("Public directory only exposes approved madrasas; pending madrasas are protected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("madrasas").doc(WIFAQ_ID).set({
      ownerUid: OWNER_UID,
      wifaqNumber: WIFAQ_ID,
      name: "Jamia Approved",
      district: "Peshawar",
      city: "Peshawar",
      mohtamimName: "Maulana Ahmad",
      publicPhone: "03001112223",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("madrasas").doc("WIFAQ-KPK-2002").set({
      ownerUid: OTHER_UID,
      wifaqNumber: "WIFAQ-KPK-2002",
      name: "Jamia Pending",
      district: "Mardan",
      city: "Mardan",
      mohtamimName: "Maulana Bilal",
      publicPhone: "03009998887",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const pub = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(pub.collection("madrasas").where("status", "==", "approved").get());
  await assertFails(pub.collection("madrasas").get());
  await assertFails(pub.collection("madrasas").doc("WIFAQ-KPK-2002").get());

  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertSucceeds(otherDb.collection("madrasas").doc("WIFAQ-KPK-2002").get());
  await assertSucceeds(otherDb.collection("madrasas").where("ownerUid", "==", OTHER_UID).get());
});

test("Madrasa owner cannot self-approve or spoof email as admin", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = pastDate(5000);

  // Self-approved creation must fail
  await assertFails(
    ownerDb.collection("madrasas").doc(WIFAQ_ID).set({
      ownerUid: OWNER_UID,
      wifaqNumber: WIFAQ_ID,
      name: "Jamia Test",
      district: "Swat",
      city: "Mingora",
      mohtamimName: "Maulana Yusuf",
      publicPhone: "03451112233",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Pending creation succeeds
  await assertSucceeds(
    ownerDb.collection("madrasas").doc(WIFAQ_ID).set({
      ownerUid: OWNER_UID,
      wifaqNumber: WIFAQ_ID,
      name: "Jamia Test",
      district: "Swat",
      city: "Mingora",
      mohtamimName: "Maulana Yusuf",
      publicPhone: "03451112233",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner cannot update status to approved
  await assertFails(
    ownerDb.collection("madrasas").doc(WIFAQ_ID).update({
      status: "approved",
      updatedAt: pastDate(1000),
    })
  );

  // Unverified email spoofing admin cannot approve
  await assertFails(
    unverifiedAdminSpoofCtx().firestore().collection("madrasas").doc(WIFAQ_ID).update({
      status: "approved",
      updatedAt: pastDate(1000),
    })
  );

  // Verified admin can approve
  await assertSucceeds(
    adminCtx().firestore().collection("madrasas").doc(WIFAQ_ID).update({
      status: "approved",
      adminNotes: "Verified with Wifaq list",
      updatedAt: pastDate(1000),
    })
  );

  // Private madrasa_applications holding Gmail address
  await assertSucceeds(
    ownerDb.collection("madrasa_applications").doc("WIFAQ-KPK-3003").set({
      ownerUid: OWNER_UID,
      wifaqNumber: "WIFAQ-KPK-3003",
      madrasaName: "Jamia Private App",
      district: "Peshawar",
      tehsil: "Peshawar Saddar",
      nazimName: "Maulana Umar",
      mobileNumber: "03001234567",
      gmailAddress: "jamia.umar@gmail.com",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Public & other users cannot read private Gmail application record
  await assertFails(testEnv.unauthenticatedContext().firestore().collection("madrasa_applications").doc("WIFAQ-KPK-3003").get());
  await assertFails(testEnv.authenticatedContext(OTHER_UID).firestore().collection("madrasa_applications").doc("WIFAQ-KPK-3003").get());
  // Owner & verified admin can read
  await assertSucceeds(ownerDb.collection("madrasa_applications").doc("WIFAQ-KPK-3003").get());
  await assertSucceeds(adminCtx().firestore().collection("madrasa_applications").doc("WIFAQ-KPK-3003").get());
  // Unverified email spoof cannot approve private application
  await assertFails(unverifiedAdminSpoofCtx().firestore().collection("madrasa_applications").doc("WIFAQ-KPK-3003").update({
    status: "approved",
    updatedAt: pastDate(500),
  }));
});

test("Only approved madrasa can register students with exact fee; only admin can verify payment", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("madrasas").doc(WIFAQ_ID).set({
      ownerUid: OWNER_UID,
      wifaqNumber: WIFAQ_ID,
      name: "Jamia Approved",
      district: "Peshawar",
      city: "Peshawar",
      mohtamimName: "Maulana Ahmad",
      publicPhone: "03001112223",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("competitions").doc(COMP_ID).set({
      title: "Hifz Competition",
      category: "HIFZ",
      venue: "Peshawar",
      eventDate: "2027-02-15",
      feeAmountPkr: 500,
      status: "OPEN",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const baseReg = {
    ownerUid: OWNER_UID,
    madrasaId: WIFAQ_ID,
    madrasaName: "Jamia Approved",
    wifaqNumber: WIFAQ_ID,
    competitionId: COMP_ID,
    competitionTitle: "Hifz Competition",
    category: "HIFZ",
    studentName: "Muhammad Usman",
    fatherName: "Haji Tariq",
    age: 14,
    darja: "Hifz",
    feeAmountPkr: 500,
    paymentMethod: "EASYPAISA",
    senderAccountName: "Maulana Ahmad",
    senderPhone: "03451112223",
    transactionId: "EP987654321",
    paymentStatus: "PENDING_VERIFICATION",
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  };

  // Tampered fee fails
  await assertFails(ownerDb.collection("registrations").doc("reg_bad_fee").set({ ...baseReg, feeAmountPkr: 0 }));
  // Fake pre-verified status fails
  await assertFails(ownerDb.collection("registrations").doc("reg_bad_status").set({ ...baseReg, paymentStatus: "VERIFIED" }));
  // Valid registration succeeds
  await assertSucceeds(ownerDb.collection("registrations").doc("reg_1").set(baseReg));

  // Public and other users cannot read registrations (PII protected)
  await assertFails(testEnv.unauthenticatedContext().firestore().collection("registrations").doc("reg_1").get());
  await assertFails(testEnv.authenticatedContext(OTHER_UID).firestore().collection("registrations").doc("reg_1").get());
  // Owner can query own registrations
  await assertSucceeds(ownerDb.collection("registrations").where("ownerUid", "==", OWNER_UID).get());
  // Owner cannot verify own payment
  await assertFails(ownerDb.collection("registrations").doc("reg_1").update({
    paymentStatus: "VERIFIED",
    updatedAt: pastDate(500),
  }));

  // Admin can manually verify payment
  await assertSucceeds(adminCtx().firestore().collection("registrations").doc("reg_1").update({
    paymentStatus: "VERIFIED",
    adminNotes: "Matched TID in Easypaisa statement",
    verifiedByUid: ADMIN_UID,
    verifiedAt: pastDate(500),
    updatedAt: pastDate(500),
  }));
});

test("Only approved madrasas and admin can publish events_news", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("madrasas").doc(WIFAQ_ID).set({
      ownerUid: OWNER_UID,
      wifaqNumber: WIFAQ_ID,
      name: "Jamia Approved",
      district: "Peshawar",
      city: "Peshawar",
      mohtamimName: "Maulana Ahmad",
      publicPhone: "03001112223",
      status: "approved",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const ts = pastDate(1000);
  // Unapproved user cannot publish
  await assertFails(
    testEnv.authenticatedContext(OTHER_UID).firestore().collection("events_news").doc("e_fail").set({
      type: "NEWS",
      title: "Unauthorized",
      body: "Body text",
      authorUid: OTHER_UID,
      authorName: "Random",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Approved madrasa owner can publish
  await assertSucceeds(
    testEnv.authenticatedContext(OWNER_UID).firestore().collection("events_news").doc("e_ok").set({
      type: "EVENT",
      title: "Dastar Bandi",
      body: "Annual ceremony details.",
      authorUid: OWNER_UID,
      authorName: "Jamia Approved",
      madrasaId: WIFAQ_ID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
