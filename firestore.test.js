const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_parent_1";
const BOB_UID = "bob_teacher_2";
const CHARLIE_UID = "charlie_student_3";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("community_posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("live_rooms").where("visibility", "==", "PUBLIC").get()
  );
});

test("UserAccount & Multi-user Learners: owner CRUD succeeds, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Keluarga Budi",
      activeLearnerId: "learner_1",
      reminderEnabled: true,
      reminderHour: 16,
      reminderMinute: 30,
      weeklyGoalStars: 300,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyGoalStars: 500,
      updatedAt: pastDate(1000),
    })
  );

  // Create learner profile
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learners")
      .doc("learner_1")
      .set({
        userId: ALICE_UID,
        name: "Raka",
        gradeLevel: "Kelas 4 SD",
        role: "STUDENT",
        avatarSpecies: "STAR",
        avatarColor: "ORANGE",
        avatarAccessory: "GOGGLES",
        avatarFrame: "SKY",
        points: 120,
        streakDays: 3,
        quizzesCompleted: 4,
        totalCorrect: 18,
        totalQuestions: 20,
        badges: ["math_starter"],
        dailyMissionCount: 1,
        praiseStickers: ["Hebat Sekali!"],
        createdAt: created,
        updatedAt: created,
      })
  );

  // Owner list subcollection succeeds; Bob fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("learners").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("learners").get()
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learners")
      .doc("learner_1")
      .update({
        points: 200,
        isAdmin: true,
        updatedAt: pastDate(500),
      })
  );

  // Quiz attempt creation succeeds & future timestamp fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quiz_attempts")
      .doc("att_1")
      .set({
        userId: ALICE_UID,
        learnerId: "learner_1",
        learnerName: "Raka",
        moduleId: "math",
        moduleTitle: "Matematika Seru",
        score: 120,
        correctCount: 5,
        totalQuestions: 5,
        durationSeconds: 45,
        monthKey: "2026-11",
        offlineRecorded: false,
        createdAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quiz_attempts")
      .doc("att_future")
      .set({
        userId: ALICE_UID,
        learnerId: "learner_1",
        learnerName: "Raka",
        moduleId: "math",
        moduleTitle: "Matematika Seru",
        score: 120,
        correctCount: 5,
        totalQuestions: 5,
        durationSeconds: 45,
        monthKey: "2026-11",
        offlineRecorded: false,
        createdAt: new Date(Date.now() + 60000),
      })
  );
});

test("Leaderboard: public filtered query succeeds, unfiltered query & spoofing fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc("alice_learner_1").set({
      userId: ALICE_UID,
      learnerId: "learner_1",
      nickname: "Raka",
      avatarSpecies: "STAR",
      avatarColor: "ORANGE",
      avatarAccessory: "GOGGLES",
      tier: "PERUNGGU",
      points: 150,
      streakDays: 3,
      badgesCount: 2,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered query succeeds for another signed-in user
  await assertSucceeds(
    bobDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered query rejected
  await assertFails(bobDb.collection("leaderboard").get());

  // Bob cannot modify Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc("alice_learner_1").update({
      points: 99999,
      updatedAt: pastDate(500),
    })
  );
});

test("Community posts: create, filtered list, +1 appreciation, and owner edit rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "Ibu Sari",
      authorRole: "PARENT",
      avatarSpecies: "OWL",
      avatarColor: "TEAL",
      category: "Tips Belajar",
      title: "Belajar 15 Menit Setiap Sore",
      body: "Anak saya jadi semangat mengerjakan kuis matematika dengan sistem lencana!",
      likesCount: 0,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    bobDb.collection("community_posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(bobDb.collection("community_posts").get());

  // Bob can increment likesCount by exactly 1
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot jump likesCount by +10 or edit body
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      likesCount: 11,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      body: "Hacked",
      updatedAt: pastDate(500),
    })
  );
});

test("Classrooms & Real-Time Student Progress: teacher & student access aligned", async () => {
  const teacherDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const studentDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    teacherDb.collection("classrooms").doc("SD5A").set({
      teacherId: BOB_UID,
      teacherName: "Pak Budi",
      className: "Kelas 5A Cerdas",
      schoolName: "SDN Nusantara 01",
      classCode: "SD5A",
      studentCount: 0,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student joins & posts progress with matching teacherId
  await assertSucceeds(
    studentDb.collection("classrooms").doc("SD5A").update({
      studentCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    studentDb
      .collection("classrooms")
      .doc("SD5A")
      .collection("progress")
      .doc("charlie_prog")
      .set({
        userId: CHARLIE_UID,
        teacherId: BOB_UID,
        classCode: "SD5A",
        learnerName: "Dina",
        avatarSpecies: "CAT",
        avatarColor: "PINK",
        points: 240,
        accuracyPercent: 90,
        quizzesCompleted: 6,
        streakDays: 4,
        lastModuleTitle: "Sains & Alam",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Teacher can list progress where teacherId == BOB_UID
  await assertSucceeds(
    teacherDb
      .collection("classrooms")
      .doc("SD5A")
      .collection("progress")
      .where("teacherId", "==", BOB_UID)
      .get()
  );

  // Stranger cannot read Charlie's classroom progress
  await assertFails(
    strangerDb
      .collection("classrooms")
      .doc("SD5A")
      .collection("progress")
      .doc("charlie_prog")
      .get()
  );
});

test("Live Game Rooms: create, join participant, host advances, terminal state locked", async () => {
  const hostDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const playerDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    hostDb.collection("live_rooms").doc("ROOM99").set({
      hostId: BOB_UID,
      hostName: "Pak Budi",
      roomCode: "ROOM99",
      moduleId: "science",
      moduleTitle: "Sains & Alam",
      status: "WAITING",
      currentQuestionIndex: 0,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    playerDb
      .collection("live_rooms")
      .doc("ROOM99")
      .collection("participants")
      .doc("p_charlie")
      .set({
        userId: CHARLIE_UID,
        roomId: "ROOM99",
        nickname: "Dina",
        avatarSpecies: "CAT",
        avatarColor: "PINK",
        score: 0,
        answeredCount: 0,
        visibility: "PUBLIC",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Non-host cannot advance room status
  await assertFails(
    playerDb.collection("live_rooms").doc("ROOM99").update({
      status: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );

  // Host transitions WAITING -> ACTIVE -> FINISHED
  await assertSucceeds(
    hostDb.collection("live_rooms").doc("ROOM99").update({
      status: "ACTIVE",
      currentQuestionIndex: 1,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    hostDb.collection("live_rooms").doc("ROOM99").update({
      status: "FINISHED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: once FINISHED, no further updates allowed
  await assertFails(
    hostDb.collection("live_rooms").doc("ROOM99").update({
      status: "ACTIVE",
      updatedAt: pastDate(100),
    })
  );
});
