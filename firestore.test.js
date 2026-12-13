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

test("Studio member-app access: allows reading studio workspace and member/payment collections without Firebase Auth while rejecting rogue studios", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(unauthDb.collection("studios").doc(STUDIO_ID).get());
  await assertSucceeds(
    unauthDb.collection("studios").doc(STUDIO_ID).collection("members").get()
  );
  await assertSucceeds(
    unauthDb.collection("studios").doc(STUDIO_ID).collection("payments").get()
  );
  await assertSucceeds(
    unauthDb.collection("studios").doc(STUDIO_ID).collection("fees").get()
  );
  await assertFails(unauthDb.collection("studios").doc(ROGUE_STUDIO_ID).get());
  await assertFails(
    unauthDb.collection("studios").doc(ROGUE_STUDIO_ID).collection("members").get()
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
      multiBranchMigrated: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("branches")
      .doc("WHITEFIELD")
      .set({
        branchId: "WHITEFIELD",
        code: "WFD",
        name: "Whitefield",
        address: "Whitefield Main Road, Bengaluru",
        city: "Bengaluru",
        phone: "+91 98765 43210",
        email: "whitefield@samyukthayoga.com",
        primary: true,
        active: true,
        managerNote: "",
      })
  );

  await assertSucceeds(
    db.collection("studios").doc(STUDIO_ID).collection("branches").get()
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("member_1")
      .set({
        userId: STUDIO_ID,
        branchId: "WHITEFIELD",
        name: "Sarah Jenkins",
        mobile: "9876543211",
        gender: "Female",
        plan: "Annual Premium",
        status: "Active",
        startDate: "10-12-2026",
        expires: "10-03-2027",
        dueDate: "12-01-2027",
        paidFees: "15980",
        offerPrice: "7990",
        dueAmount: "0",
        feeRecords: [{ id: "f1", amount: "7990", paidDate: "02-12-2026", method: "UPI", note: "" }],
        trainerName: "Priya Sharma",
        assessmentDate: "08-12-2026",
        fitnessGoals: "Improve spinal mobility and core endurance",
        trainerAssessment: "Good shoulder alignment, mild hamstring tightness",
        fitnessActionPlan: "Daily Surya Namaskar A + Yin stretches 15 mins",
        assessmentHistory: [
          {
            date: "08-12-2026",
            trainerName: "Priya Sharma",
            fitnessGoals: "Improve spinal mobility",
            trainerAssessment: "Baseline mobility checked",
            fitnessActionPlan: "Morning flow 4x/week"
          }
        ],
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
        status: "Inactive",
        trainerName: "Kavya Nair",
        assessmentDate: "10-12-2026",
        fitnessGoals: "Build breath stamina and balance",
        trainerAssessment: "Noticeable hip opening progress",
        fitnessActionPlan: "Add Nadi Shodhana 10 mins post-practice",
        assessmentHistory: [
          {
            date: "08-12-2026",
            trainerName: "Priya Sharma",
            trainerAssessment: "Baseline mobility checked"
          },
          {
            date: "10-12-2026",
            trainerName: "Kavya Nair",
            trainerAssessment: "Noticeable hip opening progress"
          }
        ],
        updatedAt: new Date(Date.now() + 5000),
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("members")
      .doc("member_1")
      .collection("assessments")
      .doc("assess_1")
      .set({
        trainerName: "Priya Sharma",
        assessmentDate: "08-12-2026",
        fitnessGoals: "Mobility",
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
        branchId: "WHITEFIELD",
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
        branchId: "WHITEFIELD",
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
        branchId: "WHITEFIELD",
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
        branchId: "WHITEFIELD",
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
        branchId: "WHITEFIELD",
        classType: "Morning Hatha Yoga",
        coach: "Priya Sharma",
        day: "Monday",
        startTime: "07:00",
        endTime: "08:00",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("study_materials")
      .doc("mat_1")
      .set({
        userId: STUDIO_ID,
        title: "9 obstacles to your progression",
        subtitle: "Patanjalis guidance",
        summary: "Overview of obstacles in yoga practice.",
        bodyContent: "Full guided explanation.",
        contentType: "Video",
        resourceUrl: "https://samyukthayoga.com/media/Patanjali%20advice.mp4",
        coverImageUrl: "https://samyukthayoga.com/media/co.jpg",
        durationMinutes: 1,
        level: "All Levels",
        author: "Priya Sharma",
        published: true,
        featured: false,
        sortOrder: 0,
        tags: ["philosophy", "patanjali"],
        category: "Yoga Philosophy",
        branchId: "ALL",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    db
      .collection("studios")
      .doc(STUDIO_ID)
      .collection("mindfulness_materials")
      .doc("mind_1")
      .set({
        userId: STUDIO_ID,
        title: "Evening Yoga Nidra",
        subtitle: "Restorative Body Scan",
        description: "Unwind after evening practice.",
        category: "Sleep & Yoga Nidra",
        mediaType: "AUDIO",
        mediaUrl: "https://example.com/nidra.mp3",
        durationLabel: "15 min",
        instructor: "Priya Sharma",
        postureCue: "Supine with palms open",
        sourceKind: "CLOUD_LINK",
        branchId: "ALL",
        published: true,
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
