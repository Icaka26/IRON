const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_iron_123";
const BOB_UID = "bob_iron_456";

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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validUserProfile(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    displayName: "Alex Mercer",
    email: "alex@example.com",
    phone: "+15550192834",
    bio: "Chasing a 140kg bench.",
    dobDay: 14,
    dobMonth: 5,
    dobYear: 2001,
    gender: "MALE",
    weightKg: 76.0,
    heightCm: 180.0,
    weightUnit: "KG",
    heightUnit: "CM",
    activityLevel: "VERY_ACTIVE",
    allergies: ["Nut Allergy", "Lactose-Free"],
    goalPhase: "LEAN_BULK",
    dailyCalories: 2780,
    proteinTargetG: 165,
    carbsTargetG: 340,
    fatsTargetG: 78,
    onboardingCompleted: true,
    publicProfile: true,
    hideWeightStats: false,
    streakDays: 28,
    monthlyTrophies: 6,
    lifetimeTrophies: 24,
    trophyMonthKey: "2026-12",
    wearableSource: "Android Step Sensor",
    dailySteps: 11420,
    sleepMinutes: 465,
    waterLiters: 2.5,
    supplementsChecked: ["Creatine Monohydrate 5g"],
    mealReminders: true,
    preWorkoutReminders: true,
    hydrationReminders: true,
    trainingStartReminders: true,
    timerAlerts: true,
    socialAlerts: true,
    prAlerts: true,
    weeklyDigestEmail: true,
    monthlyRecapEmail: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAthleteProfile(uid, publicProfile = true) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    displayName: "Alex Mercer",
    bio: "Chasing a 140kg bench.",
    goalPhase: "LEAN_BULK",
    publicProfile,
    hideWeightStats: false,
    monthlyTrophies: 6,
    lifetimeTrophies: 24,
    trophyMonthKey: "2026-12",
    streakDays: 28,
    followersCount: 10,
    followingCount: 4,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied across all IRON collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("athleteProfiles").where("publicProfile", "==", true).get());
  await assertFails(unauth.collection("arenaPosts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("chatChannels").where("publicChannel", "==", true).get());
});

test("Private user profile: owner can create/update; other users denied (PII isolation)", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      dailySteps: 12500,
      updatedAt: pastDate(1000),
    })
  );

  // Tampering with immutable createdAt or adding shadow ghost field fails
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read or list fails
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
});

test("User subcollections (workoutPlans, workoutLogs, meals, progressEntries): owner-only isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("plan_1").set({
      userId: ALICE_UID,
      title: "Push Day Hypertrophy",
      splitType: "Push / Pull / Legs",
      daysPerWeek: 4,
      focusDay: "Push Day (Chest & Triceps)",
      exercises: [{ name: "Bench Press", sets: 4, reps: 8, targetWeightKg: 95.0, restSeconds: 90 }],
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("set_1").set({
      userId: ALICE_UID,
      exerciseName: "Bench Press",
      weightKg: 97.5,
      reps: 1,
      setNumber: 1,
      totalSets: 4,
      prType: "WEIGHT_PR",
      trophiesAwarded: 3,
      monthKey: "2026-12",
      completed: true,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").set({
      userId: ALICE_UID,
      mealSlot: "Post-Workout",
      title: "Nut-Free Steak & Rice",
      description: "Lean sirloin with jasmine rice.",
      calories: 720,
      proteinG: 54,
      carbsG: 78,
      fatsG: 18,
      allergySafeTags: ["Nut-Free", "Lactose-Free"],
      ingredients: ["200g Sirloin", "250g Jasmine Rice"],
      eaten: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("progressEntries").doc("prog_1").set({
      userId: ALICE_UID,
      dateLabel: "Dec 14, 2026",
      weightKg: 76.2,
      note: "Morning weigh-in",
      createdAt: ts,
    })
  );

  // Owner list queries succeed
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("workoutPlans").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("meals").get());

  // Bob cannot read or write Alice's private logs
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").get());
});

test("Public AthleteProfiles leaderboard: filtered query succeeds; unfiltered query fails; private profile hidden", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("athleteProfiles").doc(ALICE_UID).set(validAthleteProfile(ALICE_UID, true))
  );
  await assertSucceeds(
    bob.collection("athleteProfiles").doc(BOB_UID).set(validAthleteProfile(BOB_UID, false))
  );

  // Scoped leaderboard query matching allow list succeeds
  await assertSucceeds(
    bob.collection("athleteProfiles").where("publicProfile", "==", true).get()
  );
  // Unfiltered list fails
  await assertFails(bob.collection("athleteProfiles").get());
  // Private athlete profile cannot be read by another user
  await assertFails(alice.collection("athleteProfiles").doc(BOB_UID).get());
  // Follower count update by another athlete succeeds, but spoofing monthlyTrophies fails
  await assertSucceeds(
    bob.collection("athleteProfiles").doc(ALICE_UID).update({
      followersCount: 11,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("athleteProfiles").doc(ALICE_UID).update({
      monthlyTrophies: 999,
      updatedAt: pastDate(1000),
    })
  );
});

test("IRON Arena posts & comments: create, like, comment, and filtered feed query", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("arenaPosts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alex",
      postType: "PR_MILESTONE",
      title: "Alex — New Bench Press PR",
      body: "97.5 kg x 1 Rep (+3 Monthly Trophies)",
      visibility: "PUBLIC",
      prWeightKg: 97.5,
      prReps: 1,
      trophiesAwarded: 3,
      likesCount: 0,
      commentsCount: 0,
      likedByUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered feed query succeeds; unfiltered fails
  await assertSucceeds(bob.collection("arenaPosts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bob.collection("arenaPosts").get());

  // Bob can like & comment, cannot overwrite title or delete Alice's post
  await assertSucceeds(
    bob.collection("arenaPosts").doc("post_1").update({
      likesCount: 1,
      likedByUids: [BOB_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("arenaPosts").doc("post_1").update({
      title: "Hijacked Title",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bob.collection("arenaPosts").doc("post_1").delete());

  await assertSucceeds(
    bob.collection("arenaPosts").doc("post_1").collection("comments").doc("cmt_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Massive lift!",
      visibility: "PUBLIC",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alice.collection("arenaPosts").doc("post_1").collection("comments").where("visibility", "==", "PUBLIC").get()
  );
});

test("Chat channels & messages: community rooms public; DMs isolated to memberUids", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext("charlie_789").firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("chatChannels").doc("iron_global_arena").set({
      name: "IRON Strength Hall",
      channelType: "COMMUNITY",
      publicChannel: true,
      memberUids: [ALICE_UID],
      lastMessage: "Welcome to IRON",
      createdBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("chatChannels").doc("dm_alice_bob").set({
      name: "Alex & Bob",
      channelType: "DM",
      publicChannel: false,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessage: "Hit chest at 6?",
      createdBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Community query succeeds for everyone signed in
  await assertSucceeds(charlie.collection("chatChannels").where("publicChannel", "==", true).get());
  // DM query scoped to memberUids succeeds for Bob, but Charlie cannot read Alice & Bob's DM
  await assertSucceeds(bob.collection("chatChannels").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(charlie.collection("chatChannels").doc("dm_alice_bob").get());

  // Messages inside DM work for members and fail for non-members
  await assertSucceeds(
    bob.collection("chatChannels").doc("dm_alice_bob").collection("messages").doc("msg_1").set({
      channelId: "dm_alice_bob",
      senderId: BOB_UID,
      senderName: "Bob",
      text: "On my way!",
      publicChannel: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alice.collection("chatChannels").doc("dm_alice_bob").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlie.collection("chatChannels").doc("dm_alice_bob").collection("messages").doc("msg_1").get()
  );
});
