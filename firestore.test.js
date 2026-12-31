const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "rdfhh1682@gmail.com";
const ADMIN_UID = "admin_uid_1";
const ALICE_UID = "alice_researcher";
const BOB_UID = "bob_reader";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("sections").where("visibility", "==", "PUBLIC").where("softDeleted", "==", false).get());
  await assertFails(unauthDb.collection("library_sources").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("member_profiles").doc(ALICE_UID).get());
});

test("Self-registration blocks privilege escalation and allows pending reader", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("member_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أليس الباحثة",
      role: "GENERAL_ADMIN",
      status: "APPROVED",
      privacy: "MEMBERS_ONLY",
      directoryVisible: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("member_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      displayName: "أليس الباحثة",
      specialty: "أصول الفقه",
      bio: "",
      role: "READER",
      status: "PENDING",
      privacy: "MEMBERS_ONLY",
      directoryVisible: true,
      inviteCodeUsed: "",
      storageQuotaMb: 500,
      storageUsedMb: 0,
      canCreateSections: false,
      canEditNodes: false,
      canDeleteNodes: false,
      canReviewResearch: false,
      canManageLibrary: false,
      canUseAi: true,
      canManageUsers: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Bootstrap admin can manage sections, invitations, and settings", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("sections").doc("sec_root_1").set({
      parentId: "",
      title: "قسم أصول الاستدلال",
      content: "نص علمي تمهيدي",
      referencesText: "المصدر الأول ص 12",
      nodeType: "SECTION",
      visibility: "PUBLIC",
      sortOrder: 0,
      authorId: ADMIN_UID,
      authorName: "المدير العام",
      softDeleted: false,
      attachmentLabels: [],
      versionCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("invitations").doc("INVITE2026").set({
      code: "INVITE2026",
      createdBy: ADMIN_UID,
      targetRole: "RESEARCHER",
      active: true,
      maxUses: 10,
      usedCount: 0,
      note: "دعوة باحثين",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-user PII and private notes isolation", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      targetType: "GENERAL",
      targetId: "",
      targetTitle: "ملاحظة خاصة",
      noteText: "سرية",
      favorite: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get());
});

test("Filtered public queries succeed; unfiltered list fails for non-admin", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("sections").doc("sec_pub").set({
      parentId: "",
      title: "مبحث عام",
      content: "متن",
      referencesText: "",
      nodeType: "NODE",
      visibility: "PUBLIC",
      sortOrder: 0,
      authorId: ADMIN_UID,
      authorName: "المدير العام",
      softDeleted: false,
      attachmentLabels: [],
      versionCount: 1,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("sections").where("visibility", "==", "PUBLIC").where("softDeleted", "==", false).get()
  );
  await assertFails(bobDb.collection("sections").get());
});

test("Atomic redemption of SUPERVISOR invite code approves user with exact permissions", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("invitations").doc("SUP-2026").set({
      code: "SUP-2026",
      createdBy: ADMIN_UID,
      targetRole: "SUPERVISOR",
      active: true,
      maxUses: 3,
      usedCount: 0,
      note: "دعوة مشرف",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("invitations").doc("SUP-2026"), {
    usedCount: 1,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("member_profiles").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "alice_sup",
    displayName: "أليس المشرفة",
    specialty: "الحديث",
    bio: "",
    role: "SUPERVISOR",
    status: "APPROVED",
    privacy: "MEMBERS_ONLY",
    directoryVisible: true,
    inviteCodeUsed: "SUP-2026",
    storageQuotaMb: 500,
    storageUsedMb: 0,
    canCreateSections: true,
    canEditNodes: true,
    canDeleteNodes: false,
    canReviewResearch: true,
    canManageLibrary: true,
    canUseAi: true,
    canManageUsers: false,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());
});

test("Forging SUPERVISOR permissions using a READER invite code fails", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("invitations").doc("MBR-1001").set({
      code: "MBR-1001",
      createdBy: ADMIN_UID,
      targetRole: "READER",
      active: true,
      maxUses: 5,
      usedCount: 0,
      note: "دعوة عضو قارئ",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const batch = bobDb.batch();
  batch.update(bobDb.collection("invitations").doc("MBR-1001"), {
    usedCount: 1,
    updatedAt: ts,
  });
  batch.set(bobDb.collection("member_profiles").doc(BOB_UID), {
    userId: BOB_UID,
    username: "bob",
    displayName: "بوب",
    specialty: "",
    bio: "",
    role: "READER",
    status: "APPROVED",
    privacy: "MEMBERS_ONLY",
    directoryVisible: true,
    inviteCodeUsed: "MBR-1001",
    storageQuotaMb: 500,
    storageUsedMb: 0,
    canCreateSections: true,
    canEditNodes: true,
    canDeleteNodes: false,
    canReviewResearch: true,
    canManageLibrary: true,
    canUseAi: true,
    canManageUsers: false,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertFails(batch.commit());
});

test("Redeeming exhausted or inactive invite code fails; pending user can redeem valid code", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("invitations").doc("OLD-0001").set({
      code: "OLD-0001",
      createdBy: ADMIN_UID,
      targetRole: "RESEARCHER",
      active: false,
      maxUses: 2,
      usedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("invitations").doc("FULL-0002").set({
      code: "FULL-0002",
      createdBy: ADMIN_UID,
      targetRole: "RESEARCHER",
      active: true,
      maxUses: 1,
      usedCount: 1,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("invitations").doc("RES-7777").set({
      code: "RES-7777",
      createdBy: ADMIN_UID,
      targetRole: "RESEARCHER",
      active: true,
      maxUses: 5,
      usedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("member_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob",
      displayName: "بوب الباحث",
      specialty: "",
      bio: "",
      role: "READER",
      status: "PENDING",
      privacy: "MEMBERS_ONLY",
      directoryVisible: true,
      inviteCodeUsed: "",
      storageQuotaMb: 500,
      storageUsedMb: 0,
      canCreateSections: false,
      canEditNodes: false,
      canDeleteNodes: false,
      canReviewResearch: false,
      canManageLibrary: false,
      canUseAi: true,
      canManageUsers: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const inactiveBatch = bobDb.batch();
  inactiveBatch.update(bobDb.collection("invitations").doc("OLD-0001"), { usedCount: 1, updatedAt: ts });
  inactiveBatch.update(bobDb.collection("member_profiles").doc(BOB_UID), {
    role: "RESEARCHER", status: "APPROVED", inviteCodeUsed: "OLD-0001",
    canCreateSections: false, canEditNodes: false, canDeleteNodes: false,
    canReviewResearch: false, canManageLibrary: false, canUseAi: true, canManageUsers: false,
    updatedAt: ts,
  });
  await assertFails(inactiveBatch.commit());

  const fullBatch = bobDb.batch();
  fullBatch.update(bobDb.collection("invitations").doc("FULL-0002"), { usedCount: 2, updatedAt: ts });
  fullBatch.update(bobDb.collection("member_profiles").doc(BOB_UID), {
    role: "RESEARCHER", status: "APPROVED", inviteCodeUsed: "FULL-0002",
    canCreateSections: false, canEditNodes: false, canDeleteNodes: false,
    canReviewResearch: false, canManageLibrary: false, canUseAi: true, canManageUsers: false,
    updatedAt: ts,
  });
  await assertFails(fullBatch.commit());

  const validBatch = bobDb.batch();
  validBatch.update(bobDb.collection("invitations").doc("RES-7777"), { usedCount: 1, updatedAt: ts });
  validBatch.update(bobDb.collection("member_profiles").doc(BOB_UID), {
    role: "RESEARCHER", status: "APPROVED", inviteCodeUsed: "RES-7777",
    canCreateSections: false, canEditNodes: false, canDeleteNodes: false,
    canReviewResearch: false, canManageLibrary: false, canUseAi: true, canManageUsers: false,
    updatedAt: ts,
  });
  await assertSucceeds(validBatch.commit());
});

test("Only admin can delete invitations", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("invitations").doc("DEL-9999").set({
      code: "DEL-9999",
      createdBy: ADMIN_UID,
      targetRole: "READER",
      active: true,
      maxUses: 5,
      usedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("invitations").doc("DEL-9999").delete());

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collection("invitations").doc("DEL-9999").delete());
});

