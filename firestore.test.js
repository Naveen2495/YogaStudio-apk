const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDIO_ID = "samyuktha_studio_default";
const ROGUE_STUDIO_ID = "other_rogue_studio";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const ts = () => new Date(Date.now() - 2000);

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

test("Unauthorized paths: rejects reads and writes to rogue studios or legacy /users paths", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const created = ts();

  await assertFails(db.collection("users").doc("alice_123").get());
  await assertFails(
    db.collection("users").doc("alice_123").collection("members").get()
  );
  await assertFails(db.collection("studios").doc(ROGUE_STUDIO_ID).get());
  await assertFails(
    db.collection("studios").doc(ROGUE_STUDIO_ID).collection("members").get()
  );
  await assertFails(
    db
      .collection("studios")
      .doc(ROGUE_STUDIO_ID)
      .collection("members")
      .doc("m_intruder")
      .set({
        userId: ROGUE_STUDIO_ID,
        name: "Intruder",
        mobile: "1111111111",
        gender: "Male",
        plan: "Monthly Standard",
        status: "Active",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Unauthenticated access: rejects reads and writes to the studio workspace without credentials", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = ts();

  await assertFails(unauthDb.collection("studios").doc(STUDIO_ID).get());
  await assertFails(
    unauthDb.collection("studios").doc(STUDIO_ID).collection("members").get()
  );
  await assertFails(
    unauthDb
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("m_unauth")
      .set({
        userId: STUDIO_ID,
        name: "Unauthorized Caller",
        mobile: "9876543210",
        gender: "Female",
        plan: "Monthly Standard",
        status: "Active",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Studio workspace: allows valid CRUD on studio profile and all subcollections when authenticated", async () => {
  const db = testEnv.authenticatedContext("studio_uid_1", { email: "samyukthayoga@gmail.com" }).firestore();
  const created = ts();

  await assertSucceeds(
    db.collection("studios").doc(STUDIO_ID).set({
      userId: STUDIO_ID,
      centerName: "Samyuktha Yoga",
      slogan: "Realign, transform and thrive",
      email: "contact@samyukthayoga.com",
      phone: "+91 88922 13318",
      website: "www.samyukthayoga.com",
      logoUri: "",
      currency: "INR",
      activeRole: "ADMIN",
      seeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("member_1")
      .set({
        userId: STUDIO_ID,
        name: "Sarah Jenkins",
        mobile: "9876543211",
        gender: "Female",
        plan: "Annual Premium",
        status: "Active",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("member_1")
      .update({
        status: "Paused",
        updatedAt: ts(),
      })
  );

  await assertSucceeds(
    db.collection("studios").doc(STUDIO_ID).collection("members").get()
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("attendance")
      .doc("att_1")
      .set({
        userId: STUDIO_ID,
        name: "Sarah Jenkins",
        date: "2026-11-15",
        time: "07:05 AM",
        type: "Member",
        classType: "Morning Hatha Yoga",
        method: "Manual",
        status: "Present",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("leads")
      .doc("lead_1")
      .set({
        userId: STUDIO_ID,
        firstName: "Anjali",
        lastName: "Menon",
        mobile: "9845011223",
        status: "Pending",
        priority: 4,
        hasYogaMat: "No, borrow studio mat",
        notes: [],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("packages")
      .doc("pkg_1")
      .set({
        userId: STUDIO_ID,
        name: "Monthly Standard",
        type: "Monthly Package",
        duration: "1 Month",
        price: "3500",
        discountedPrice: "3000",
        description: "Unlimited yoga classes",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("yoga_classes")
      .doc("class_1")
      .set({
        userId: STUDIO_ID,
        name: "Morning Hatha Yoga",
        instructor: "Priya Sharma",
        startTime: "07:00",
        days: ["Mon", "Wed", "Fri"],
        capacity: 20,
        enrolled: 8,
        status: "Active",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("class_schedules")
      .doc("sched_1")
      .set({
        userId: STUDIO_ID,
        classType: "Morning Hatha Yoga",
        coach: "Priya Sharma",
        day: "Monday",
        startTime: "07:00",
        endTime: "08:00",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Shadow Update & Validation Guards: rejects ghost fields, spoofed userId, invalid status, or oversized strings", async () => {
  const db = testEnv.authenticatedContext("studio_uid_1", { email: "samyukthayoga@gmail.com" }).firestore();
  const created = ts();

  await assertFails(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("ghost_m")
      .set({
        userId: STUDIO_ID,
        name: "Sarah Jenkins",
        mobile: "9876543211",
        gender: "Female",
        plan: "Annual Premium",
        status: "Active",
        isSuperAdmin: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("bad_status_m")
      .set({
        userId: STUDIO_ID,
        name: "Sarah Jenkins",
        mobile: "9876543211",
        gender: "Female",
        plan: "Annual Premium",
        status: "HackedStatus",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("spoof_m")
      .set({
        userId: ROGUE_STUDIO_ID,
        name: "Sarah Jenkins",
        mobile: "9876543211",
        gender: "Female",
        plan: "Annual Premium",
        status: "Active",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("huge_m")
      .set({
        userId: STUDIO_ID,
        name: "A".repeat(200),
        mobile: "9876543211",
        gender: "Female",
        plan: "Annual Premium",
        status: "Active",
        createdAt: created,
        updatedAt: created,
      })
  );
});
