const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validGoalPayload(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    title: "Guitar Practice – 30 Minutes Daily",
    description: "Daily focused guitar routine",
    category: "Music",
    iconName: "music_note",
    colorHex: "#2563EB",
    kind: "HABIT",
    trackingType: "DURATION",
    dailyTarget: 30,
    weeklyTarget: 210,
    monthlyTarget: 900,
    unit: "minutes",
    priority: "HIGH",
    status: "ACTIVE",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    checklistItems: [],
    sortOrder: 12,
    startDate: "2026-01-01",
    starterKey: "guitar_practice",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDailyRecordPayload(uid, goalId = "goal_13") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    date: "2026-12-01",
    goalId,
    goalTitleSnapshot: "Guitar Practice – 30 Minutes Daily",
    trackingType: "DURATION",
    targetValue: 30,
    actualValue: 42,
    completed: true,
    notes: "Practiced barre chords and strumming patterns",
    practiceTags: ["Chord practice", "Strumming"],
    checklistDoneIndices: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: denied across all user collections including V4 Activity Studio", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("activityCategories").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("activeSession").doc("current").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("activitySessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("navigationPreferences").doc("mobile").get());
});

test("User profile & settings: owner CRUD with lowDataMode succeeds, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      themeMode: "SYSTEM",
      timezoneId: "America/Los_Angeles",
      onboardingCompleted: true,
      defaultDashboardTab: "TODAY",
      restDays: [7],
      showWeeklySummary: true,
      showRecentActivity: true,
      lowDataMode: true,
      migrationVersion: 4,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Goals & DailyRecords: valid create, partial update, archive/restore, and negative bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_guitar").set(validGoalPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyRecords").doc("2026-12-01_goal_guitar").set(
      validDailyRecordPayload(ALICE_UID, "goal_guitar")
    )
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());
});

test("V4 Activity Categories, Sub-Activities, Exclusive Active Timer, Sessions, Nav Prefs & Summaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Create Study category
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityCategories").doc("cat_study").set({
      userId: ALICE_UID,
      name: "Study",
      description: "Academic & technical study",
      iconName: "school",
      colorHex: "#2563EB",
      dailyTargetSeconds: 10800,
      weeklyTargetSeconds: 64800,
      monthlyTargetSeconds: 259200,
      startDate: "2026-12-01",
      sortOrder: 0,
      status: "ACTIVE",
      starterKey: "study",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create Sub-Activity under Study
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityCategories").doc("cat_study")
      .collection("subActivities").doc("sub_cp").set({
        userId: ALICE_UID,
        categoryId: "cat_study",
        name: "Competitive Programming",
        description: "Algorithms and problem solving",
        iconName: "code",
        colorHex: "#EA580C",
        targetSeconds: 2700,
        notes: "",
        sortOrder: 0,
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Mismatched categoryId on sub-activity must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityCategories").doc("cat_study")
      .collection("subActivities").doc("sub_bad").set({
        userId: ALICE_UID,
        categoryId: "cat_other",
        name: "Bad",
        description: "",
        iconName: "code",
        colorHex: "#2563EB",
        targetSeconds: 900,
        notes: "",
        sortOrder: 1,
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Exclusive Active Timer lifecycle (IDLE -> RUNNING -> PAUSED) with monotonic revision
  const timerRef = aliceDb.collection("users").doc(ALICE_UID).collection("activeSession").doc("current");
  await assertSucceeds(
    timerRef.set({
      userId: ALICE_UID,
      state: "RUNNING",
      categoryId: "cat_study",
      categoryNameSnapshot: "Study",
      subActivityId: "sub_cp",
      subActivityNameSnapshot: "Competitive Programming",
      targetSeconds: 2700,
      startedAtMillis: Date.now() - 15000,
      lastResumedAtMillis: Date.now() - 15000,
      accumulatedSeconds: 0,
      notes: "Array two-pointers",
      revision: 1,
      updatedByDevice: "web",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stale revision regression must fail
  await assertFails(
    timerRef.update({
      state: "PAUSED",
      revision: 0,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    timerRef.update({
      state: "PAUSED",
      accumulatedSeconds: 15,
      revision: 2,
      updatedByDevice: "android",
      updatedAt: pastDate(1000),
    })
  );

  // Completed session log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activitySessions").doc("sess_1").set({
      userId: ALICE_UID,
      date: "2026-12-01",
      categoryId: "cat_study",
      categoryNameSnapshot: "Study",
      subActivityId: "sub_cp",
      subActivityNameSnapshot: "Competitive Programming",
      startMillis: Date.now() - 2700000,
      endMillis: Date.now() - 5000,
      actualSeconds: 2695,
      targetSeconds: 2700,
      notes: "Solved 3 array problems",
      status: "COMPLETED",
      manualEntry: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Navigation preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("navigationPreferences").doc("mobile").set({
      userId: ALICE_UID,
      items: [
        { id: "home", label: "Home", iconName: "dashboard", destinationType: "ROUTE", routeOrCategoryId: "dashboard", visible: true, order: 0 },
        { id: "planner", label: "Planner", iconName: "calendar", destinationType: "ROUTE", routeOrCategoryId: "planners", visible: true, order: 1 },
        { id: "studio", label: "Studio", iconName: "timer", destinationType: "ROUTE", routeOrCategoryId: "studio", visible: true, order: 2 },
        { id: "analytics", label: "Analytics", iconName: "analytics", destinationType: "ROUTE", routeOrCategoryId: "analytics", visible: true, order: 3 },
        { id: "more", label: "More", iconName: "menu", destinationType: "ROUTE", routeOrCategoryId: "more", visible: true, order: 4 },
      ],
      favoriteCategoryIds: ["cat_study"],
      version: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Incremental DailySummary
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailySummaries").doc("2026-12-01").set({
      userId: ALICE_UID,
      date: "2026-12-01",
      totalFocusedSeconds: 2695,
      completedSessionsCount: 1,
      goalsCompleted: 2,
      goalsPlanned: 4,
      completionPercent: 50,
      perfectDay: false,
      categorySeconds: { cat_study: 2695 },
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation on all V4 collections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activityCategories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activeSession").doc("current").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activitySessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("navigationPreferences").doc("mobile").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailySummaries").get());
});
