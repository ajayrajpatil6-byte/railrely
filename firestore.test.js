const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rail_123";
const BOB_UID = "bob_rail_456";
const CHARLIE_UID = "charlie_rail_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTicketPayload(sellerUid, now = new Date(Date.now() - 5000)) {
  return {
    sellerUid,
    sellerName: "Elena R.",
    buyerUid: "",
    buyerDisplayName: "",
    trainNumber: "2150",
    trainName: "Acela Express",
    fromCode: "NYC",
    fromName: "New York Penn",
    toCode: "BOS",
    toName: "Boston South",
    departureTimeLabel: "12:15",
    arrivalTimeLabel: "15:52",
    minutesUntilDeparture: 45,
    durationLabel: "3h 37m",
    classCode: "1A",
    coach: "E1",
    seatNumber: "14A",
    berthType: "Window",
    maskedPnr: "AC•••K1",
    originalFare: 195,
    relayPrice: 128,
    cancellationReason: "Meeting moved",
    platformNote: "Track 9",
    intermediateStops: "New Haven|Providence",
    status: "AVAILABLE",
    relayPassCode: "",
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated users cannot read or write tickets, alerts, or passes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("tickets").where("status", "==", "AVAILABLE").get()
  );
  await assertFails(
    unauthDb.collection("tickets").doc("t1").set(validTicketPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("alerts").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("passes").get()
  );
});

test("Ticket marketplace: create, filtered list, book, cancel/re-release, withdraw/relist", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice creates a valid ticket (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("tickets").doc("t1").set(validTicketPayload(ALICE_UID, now))
  );

  // Reject ticket containing extra @DocumentId `id` field or ghost field
  await assertFails(
    aliceDb.collection("tickets").doc("t_bad_id").set({
      ...validTicketPayload(ALICE_UID, now),
      id: "t_bad_id",
    })
  );

  // Reject ticket priced above original fare
  await assertFails(
    aliceDb.collection("tickets").doc("t_scalp").set({
      ...validTicketPayload(ALICE_UID, now),
      relayPrice: 250,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("tickets").doc("t_future").set(
      validTicketPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject unfiltered list query on top-level tickets collection
  await assertFails(bobDb.collection("tickets").get());

  // Allow aligned query matching Kotlin repository
  await assertSucceeds(
    bobDb.collection("tickets").where("status", "==", "AVAILABLE").get()
  );

  // Bob claims/books Alice's ticket
  await assertSucceeds(
    bobDb.collection("tickets").doc("t1").update({
      status: "BOOKED",
      buyerUid: BOB_UID,
      buyerDisplayName: "Bob T.",
      relayPassCode: "RLY-9K2M",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot read Bob's booked ticket or hijack it
  await assertFails(charlieDb.collection("tickets").doc("t1").get());
  await assertFails(
    charlieDb.collection("tickets").doc("t1").update({
      status: "BOOKED",
      buyerUid: CHARLIE_UID,
      buyerDisplayName: "Charlie",
      relayPassCode: "RLY-HACK",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot alter price while cancelling
  await assertFails(
    bobDb.collection("tickets").doc("t1").update({
      status: "AVAILABLE",
      buyerUid: "",
      buyerDisplayName: "",
      relayPassCode: "",
      relayPrice: 50,
      cancellationReason: "Changed plans",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cancels and re-releases back to the Live Board
  await assertSucceeds(
    bobDb.collection("tickets").doc("t1").update({
      status: "AVAILABLE",
      buyerUid: "",
      buyerDisplayName: "",
      relayPassCode: "",
      cancellationReason: "Re-released on departure date",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice withdraws and re-lists her ticket
  await assertSucceeds(
    aliceDb.collection("tickets").doc("t1").update({
      status: "WITHDRAWN",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Charlie cannot read Alice's withdrawn ticket
  await assertFails(charlieDb.collection("tickets").doc("t1").get());
  // Bob cannot relist Alice's ticket
  await assertFails(
    bobDb.collection("tickets").doc("t1").update({
      status: "AVAILABLE",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Alice relists
  await assertSucceeds(
    aliceDb.collection("tickets").doc("t1").update({
      status: "AVAILABLE",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Private passes & route alerts enforce strict per-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice creates private booking pass (contains phone PII)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("passes")
      .doc("t1")
      .set({
        ticketId: "t1",
        passengerName: "Alice Mercer",
        phone: "555-0199",
        idType: "Passport",
        relayPassCode: "RLY-7Q4N",
        trainSummary: "NYC → BOS #2150",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Bob cannot read or write Alice's private pass
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("passes").doc("t1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("passes").get()
  );

  // Alice creates and toggles route alert
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("alerts")
      .doc("a1")
      .set({
        fromCode: "NYC",
        toCode: "BOS",
        preferredClassCode: "ALL",
        maxPrice: 140,
        windowLabel: "Any today",
        active: true,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("alerts")
      .doc("a1")
      .update({
        active: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  // Bob cannot read or delete Alice's alert
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("alerts").doc("a1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("alerts").doc("a1").delete()
  );
});

test("User profiles enforce owner-only access and reject immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice M.",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
