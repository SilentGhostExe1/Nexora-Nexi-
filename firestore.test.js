const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const PROJECT_DOC = "proj_001";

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

async function seedAliceProject() {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).set({
      userId: ALICE_UID,
      name: "SyncMuse Alpha",
      description: "Core workspace",
      accentKey: "teal",
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users cannot read or write any path", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).set({
      userId: ALICE_UID,
      name: "Nope",
      description: "",
      accentKey: "teal",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("User profile create, partial update, shadow field & cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      language: "fr",
      themeMode: "dark",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      language: "es",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read/write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      displayName: "Bob",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Projects and Tasks enforce ownership, parent existence, and keysets", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Task creation fails if parent project does not exist
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      title: "Orphan task",
      description: "",
      status: "TODO",
      priority: "MEDIUM",
      assignee: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await seedAliceProject();

  // Owner list empty subcollection succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").get()
  );

  // Owner create valid task succeeds (no `id` field)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      title: "Implement streaming",
      description: "Use generateContentStream",
      status: "TODO",
      priority: "HIGH",
      assignee: "Alice",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").doc("t2").set({
      id: "t2",
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      title: "Bad id field",
      description: "",
      status: "TODO",
      priority: "LOW",
      assignee: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial status update succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").doc("t1").update({
      status: "DONE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").doc("t1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot list or read Alice's tasks
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("tasks").get()
  );
});

test("Code snippets, Messages, and Meeting terminal state guard", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 4000);
  await seedAliceProject();

  // Snippet create & AI review update
  const snippetRef = alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("snippets").doc("s1");
  await assertSucceeds(
    snippetRef.set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      title: "Agent.kt",
      language: "Kotlin",
      code: "fun greet() = println(\"Hi\")",
      description: "Entry helper",
      aiReview: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    snippetRef.update({
      aiReview: "Clean concise function.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Chat message create (with optional fields omitted) & update denied
  const msgRef = alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("messages").doc("m1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      role: "user",
      content: "Bonjour SyncMuse !",
      createdAt: ts,
    })
  );
  await assertFails(msgRef.update({ content: "Tampered" }));

  // Meeting create ACTIVE -> update notes -> ENDED -> cannot reopen to ACTIVE
  const meetRef = alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("meetings").doc("meet1");
  await assertSucceeds(
    meetRef.set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      title: "Sprint Sync",
      roomCode: "SM-AB12CD",
      notes: "Initial agenda",
      aiSummary: "",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    meetRef.update({
      notes: "Decided on Kotlin Compose",
      status: "ENDED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cannot reopen ENDED meeting or overwrite notes
  await assertFails(
    meetRef.update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    meetRef.update({
      notes: "Retroactive edit",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Can still save AI summary on ended meeting
  await assertSucceeds(
    meetRef.update({
      aiSummary: "Summary: Compose chosen.",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Private and group chat message channels validate sender metadata", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  await seedAliceProject();

  const msgs = alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC).collection("messages");

  // Private agent chat message succeeds
  await assertSucceeds(
    msgs.doc("m_priv").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      role: "model",
      content: "Prêt pour ton audit Kotlin.",
      channelId: "agent_atlas_1",
      senderAgentId: "atlas_1",
      senderAgentName: "Atlas",
      senderAccentKey: "violet",
      createdAt: ts,
    })
  );

  // Group chat message succeeds
  await assertSucceeds(
    msgs.doc("m_grp").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      role: "model",
      content: "Je m'occupe du thread X.",
      channelId: "group",
      senderAgentId: "pulse_2",
      senderAgentName: "Pulse",
      senderAccentKey: "magenta",
      createdAt: ts,
    })
  );

  // Reject invalid channelId format or invalid accent key
  await assertFails(
    msgs.doc("m_bad_channel").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      role: "user",
      content: "Bad channel",
      channelId: "bad/channel!",
      createdAt: ts,
    })
  );
  await assertFails(
    msgs.doc("m_bad_accent").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      role: "model",
      content: "Bad accent",
      channelId: "group",
      senderAgentName: "Nova",
      senderAccentKey: "neon_pink",
      createdAt: ts,
    })
  );
});

test("Messages accept timing telemetry and Missions accept multi-hour autonomy fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  await seedAliceProject();

  const projRef = alice.collection("users").doc(ALICE_UID).collection("projects").doc(PROJECT_DOC);
  await assertSucceeds(
    projRef.collection("messages").doc("m_trace").set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      role: "model",
      content: "Executive analysis complete.",
      channelId: "main",
      senderAgentId: "",
      senderAgentName: "Nexora Nexi",
      senderAccentKey: "cyan",
      durationMs: 2400,
      thoughtDurationMs: 900,
      traceSteps: "DONE|Audit|1",
      createdAt: ts,
    })
  );

  const missionRef = projRef.collection("missions").doc("mis_1");
  await assertSucceeds(
    missionRef.set({
      userId: ALICE_UID,
      projectId: PROJECT_DOC,
      agentId: "",
      agentName: "Nexora Nexi",
      title: "Overnight Market Research",
      prompt: "Analyze competitive landscape",
      status: "QUEUED",
      progress: 0,
      currentStep: "Queued",
      logs: "Initialized",
      result: "",
      runInBackground: true,
      speedProfile: "DEEP",
      durationMode: "OVERNIGHT",
      targetHours: 8,
      startedAtMs: 1700000000000,
      finishedAtMs: 0,
      thoughtDurationMs: 0,
      cyclesCompleted: 0,
      totalCycles: 6,
      stepsText: "PENDING|Cycle 1|0",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    missionRef.update({
      status: "RUNNING",
      progress: 35,
      currentStep: "Cycle 2/6",
      logs: "Cycle 1 done",
      cyclesCompleted: 2,
      thoughtDurationMs: 4200,
      stepsText: "DONE|Cycle 1|4\nRUNNING|Cycle 2|0",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    missionRef.update({
      durationMode: "FOREVER",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

