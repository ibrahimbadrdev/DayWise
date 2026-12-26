const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, afterEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-daywise-fdfe154f-4ee5-415e-9bd6-acc5b593ed6a";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = () => new Date(Date.now() - 2000);
const futureDate = () => new Date(Date.now() + 60000);

function validHabit(userId, overrides = {}) {
  const ts = pastDate();
  return {
    userId,
    title: "Drink water",
    note: "After coffee",
    iconName: "WATER",
    targetDaysPerWeek: 7,
    createdAtDayKey: "2026-12-26",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validExpense(userId, overrides = {}) {
  const ts = pastDate();
  return {
    userId,
    amount: 125.5,
    categoryKey: "FOOD",
    note: "Lunch",
    dayKey: "2026-12-26",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPrefs(userId, overrides = {}) {
  const ts = pastDate();
  return {
    userId,
    themeMode: "system",
    currencyCode: "EGP",
    languageCode: "en",
    monthlyBudget: 5000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("./firestore.rules", "utf8"),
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

afterEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("unauthenticated users cannot read or write any path", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(unauth.collection("users/u1/habits").get());
  await assertFails(unauth.doc("users/u1/habits/h1").set(validHabit("u1")));
  await assertFails(unauth.doc("users/u1/expenses/e1").set(validExpense("u1")));
  await assertFails(unauth.doc("users/u1/settings/preferences").get());
  await assertFails(unauth.doc("other/doc").set({ a: 1 }));
});

test("owner can CRUD habits and cross-user access is denied", async () => {
  const u1 = testEnv.authenticatedContext("u1").firestore(DATABASE_ID);
  const u2 = testEnv.authenticatedContext("u2").firestore(DATABASE_ID);
  const habitRef = u1.doc("users/u1/habits/h1");

  await assertSucceeds(habitRef.set(validHabit("u1")));
  await assertSucceeds(u1.collection("users/u1/habits").get());
  await assertFails(u2.doc("users/u1/habits/h1").get());
  await assertFails(u2.collection("users/u1/habits").get());
  await assertFails(u2.doc("users/u1/habits/h1").delete());

  // Valid partial update preserving createdAt and createdAtDayKey
  await assertSucceeds(
    habitRef.update({
      title: "Drink 8 glasses",
      updatedAt: pastDate(),
    })
  );

  // Reject mutating immutable createdAtDayKey
  await assertFails(
    habitRef.update({
      createdAtDayKey: "2026-12-25",
      updatedAt: pastDate(),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    habitRef.update({
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Reject ghost field
  await assertFails(
    habitRef.update({
      extraField: "nope",
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(habitRef.delete());
});

test("habit validation rejects bad lengths, enums, future timestamps, and target bounds", async () => {
  const u1 = testEnv.authenticatedContext("u1").firestore(DATABASE_ID);
  await assertFails(u1.doc("users/u1/habits/bad1").set(validHabit("u1", { title: "" })));
  await assertFails(u1.doc("users/u1/habits/bad2").set(validHabit("u1", { title: "a".repeat(61) })));
  await assertFails(u1.doc("users/u1/habits/bad3").set(validHabit("u1", { iconName: "UNKNOWN" })));
  await assertFails(u1.doc("users/u1/habits/bad4").set(validHabit("u1", { targetDaysPerWeek: 8 })));
  await assertFails(u1.doc("users/u1/habits/bad5").set(validHabit("u1", { createdAt: futureDate() })));
  await assertFails(u1.doc("users/u1/habits/bad6").set(validHabit("u2")));
  await assertFails(u1.doc("users/u1/habits/bad7").set({ ...validHabit("u1"), id: "bad7" }));
});

test("habit_logs enforce deterministic doc ID and disallow updates", async () => {
  const u1 = testEnv.authenticatedContext("u1").firestore(DATABASE_ID);
  const validLogRef = u1.doc("users/u1/habit_logs/h1_2026-12-26");

  await assertSucceeds(
    validLogRef.set({
      userId: "u1",
      habitId: "h1",
      dayKey: "2026-12-26",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(u1.collection("users/u1/habit_logs").get());
  await assertFails(validLogRef.update({ dayKey: "2026-12-25" }));
  await assertFails(
    u1.doc("users/u1/habit_logs/wrong_id").set({
      userId: "u1",
      habitId: "h1",
      dayKey: "2026-12-26",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(validLogRef.delete());
});

test("expenses enforce positive bounded amounts and valid categories", async () => {
  const u1 = testEnv.authenticatedContext("u1").firestore(DATABASE_ID);
  const expRef = u1.doc("users/u1/expenses/e1");

  await assertSucceeds(expRef.set(validExpense("u1")));
  await assertSucceeds(u1.collection("users/u1/expenses").get());
  await assertSucceeds(expRef.update({ amount: 200, updatedAt: pastDate() }));

  await assertFails(u1.doc("users/u1/expenses/e2").set(validExpense("u1", { amount: 0 })));
  await assertFails(u1.doc("users/u1/expenses/e3").set(validExpense("u1", { amount: -10 })));
  await assertFails(u1.doc("users/u1/expenses/e4").set(validExpense("u1", { categoryKey: "CRYPTO" })));
  await assertFails(u1.doc("users/u1/expenses/e5").set(validExpense("u1", { dayKey: "26-12-2026" })));
  await assertFails(u1.doc("users/u1/expenses/e6").set(validExpense("u1", { createdAt: futureDate() })));
  await assertSucceeds(expRef.delete());
});

test("preferences allow only doc id 'preferences', deny list and delete", async () => {
  const u1 = testEnv.authenticatedContext("u1").firestore(DATABASE_ID);
  const prefRef = u1.doc("users/u1/settings/preferences");

  await assertSucceeds(prefRef.set(validPrefs("u1")));
  await assertSucceeds(prefRef.get());
  await assertSucceeds(prefRef.update({ currencyCode: "USD", updatedAt: pastDate() }));
  await assertFails(u1.collection("users/u1/settings").get());
  await assertFails(u1.doc("users/u1/settings/other").set(validPrefs("u1")));
  await assertFails(prefRef.delete());
  await assertFails(prefRef.update({ themeMode: "neon", updatedAt: pastDate() }));
});
