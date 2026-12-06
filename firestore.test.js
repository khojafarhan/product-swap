const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_belgaum_01";
const BOB_UID = "bob_belgaum_02";
const CHARLIE_UID = "charlie_belgaum_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validListingPayload(ownerId, overrides = {}) {
  const now = pastDate(5000);
  return {
    ownerId,
    ownerName: "Aarav Kulkarni",
    title: "Samsung Galaxy A54 5G",
    description: "Well-maintained 128GB phone with original charger and case in Tilakwadi.",
    category: "Mobiles & Electronics",
    condition: "LIKE_NEW",
    area: "Tilakwadi",
    city: "Belgaum",
    listingType: "SWAP",
    wantedItem: "Mountain Bicycle or Hybrid Cycle",
    flexibleExchange: true,
    photos: ["data:image/jpeg;base64,/9j/4AAQSkZJRg=="],
    status: "ACTIVE",
    visibility: "PUBLIC",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSwapRequestPayload(listingId, ownerId, requesterId, overrides = {}) {
  const now = pastDate(4000);
  return {
    listingId,
    listingTitle: "Samsung Galaxy A54 5G",
    listingCategory: "Mobiles & Electronics",
    listingArea: "Tilakwadi",
    listingPhoto: "",
    requestType: "SWAP",
    ownerId,
    ownerName: "Aarav Kulkarni",
    requesterId,
    requesterName: "Sneha Patil",
    participantIds: [ownerId, requesterId],
    offeredListingId: "listing_bike_1",
    offeredItemTitle: "Hero Sprint 26T Bicycle",
    message: "Hi! I have a Hero Sprint cycle in Shahapur. Would love to swap.",
    status: "PENDING",
    ownerConfirmed: false,
    requesterConfirmed: false,
    lastMessageText: "Hi! I have a Hero Sprint cycle in Shahapur. Would love to swap.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

// --- 1. UNAUTHENTICATED DENIAL ---
test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("listings").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("swap_requests").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("listings").doc("item_unauth").set(validListingPayload(ALICE_UID))
  );
});

// --- 2. USER PROFILE ISOLATION ---
test("User profile: owner can create and update; other users denied; shadow fields blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Kulkarni",
      belgaumArea: "Tilakwadi",
      bio: "Belgaum cyclist & book lover",
      swapsCompleted: 0,
      itemsGivenFree: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      belgaumArea: "Shahapur",
      swapsCompleted: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      belgaumArea: "Camp",
      updatedAt: pastDate(500),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      belgaumArea: "Camp",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

// --- 3. MARKETPLACE LISTINGS ---
test("Listings: valid SWAP and FREE creates succeed; public filtered query works; unfiltered rejected; cross-user edit denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid SWAP listing
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_phone_1").set(validListingPayload(ALICE_UID))
  );

  // Valid FREE giveaway listing (wantedItem can be empty)
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_books_free").set(
      validListingPayload(ALICE_UID, {
        title: "Engineering Mathematics Textbooks",
        category: "Books & Education",
        listingType: "FREE",
        wantedItem: "",
        flexibleExchange: false,
        area: "Sadashiv Nagar",
      })
    )
  );

  // Invalid: SWAP listing with empty wantedItem rejected
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_swap").set(
      validListingPayload(ALICE_UID, { wantedItem: "" })
    )
  );

  // Invalid: @DocumentId "id" field in payload rejected
  await assertFails(
    aliceDb.collection("listings").doc("listing_with_id").set({
      id: "listing_with_id",
      ...validListingPayload(ALICE_UID),
    })
  );

  // Invalid: Unknown category rejected
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_cat").set(
      validListingPayload(ALICE_UID, { category: "Weapons" })
    )
  );

  // Filtered Kotlin queries succeed
  await assertSucceeds(
    bobDb.collection("listings").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    aliceDb.collection("listings").where("ownerId", "==", ALICE_UID).get()
  );

  // Unfiltered query fails
  await assertFails(bobDb.collection("listings").get());

  // Cross-user update & delete denied
  await assertFails(
    bobDb.collection("listings").doc("listing_phone_1").update({
      title: "Hijacked Phone",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("listings").doc("listing_phone_1").delete());

  // Owner updates status to COMPLETED -> terminal state locked!
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_phone_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("listings").doc("listing_phone_1").update({
      status: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );
});

// --- 4. SWAP & FREE REQUEST WORKFLOW + CHAT + NOTIFICATIONS ---
test("Swap Request lifecycle: create, accept, chat, two-party confirm, complete, terminal lock, and participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice creates listing
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_phone_1").set(validListingPayload(ALICE_UID))
  );

  // Alice cannot request her own listing
  await assertFails(
    aliceDb.collection("swap_requests").doc("req_self").set(
      validSwapRequestPayload("listing_phone_1", ALICE_UID, ALICE_UID)
    )
  );

  // Bob sends a swap request for Alice's phone
  await assertSucceeds(
    bobDb.collection("swap_requests").doc("req_1").set(
      validSwapRequestPayload("listing_phone_1", ALICE_UID, BOB_UID)
    )
  );

  // Bob notifies Alice (allowed because both are participants in req_1)
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "Sneha Patil",
      requestId: "req_1",
      listingTitle: "Samsung Galaxy A54 5G",
      type: "SWAP_REQUEST",
      title: "New Swap Request",
      body: "Sneha Patil offered Hero Sprint 26T Bicycle",
      read: false,
      createdAt: pastDate(2000),
    })
  );

  // Charlie cannot spam Alice's notifications for req_1
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_spam").set({
      recipientId: ALICE_UID,
      actorId: CHARLIE_UID,
      actorName: "Spammer",
      requestId: "req_1",
      listingTitle: "Samsung Galaxy A54 5G",
      type: "SWAP_REQUEST",
      title: "Spam",
      body: "Spam message",
      read: false,
      createdAt: pastDate(2000),
    })
  );

  // Alice reads & marks notification read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      read: true,
    })
  );

  // Participant-scoped query works for Alice and Bob; Charlie cannot read req_1
  await assertSucceeds(
    aliceDb.collection("swap_requests").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("swap_requests").doc("req_1").get());
  await assertFails(aliceDb.collection("swap_requests").get());

  // Bob cannot accept his own request (only owner can accept)
  await assertFails(
    bobDb.collection("swap_requests").doc("req_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Alice accepts the swap request
  await assertSucceeds(
    aliceDb.collection("swap_requests").doc("req_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Participants exchange chat messages in subcollection
  await assertSucceeds(
    aliceDb.collection("swap_requests").doc("req_1").collection("messages").doc("msg_1").set({
      requestId: "req_1",
      senderId: ALICE_UID,
      senderName: "Aarav Kulkarni",
      text: "Let's meet near RPD Cross in Tilakwadi at 5 PM!",
      participantIds: [ALICE_UID, BOB_UID],
      createdAt: pastDate(900),
    })
  );
  await assertSucceeds(
    bobDb.collection("swap_requests").doc("req_1").collection("messages")
      .where("participantIds", "array-contains", BOB_UID)
      .get()
  );
  // Charlie cannot read or send chat messages
  await assertFails(
    charlieDb.collection("swap_requests").doc("req_1").collection("messages").doc("msg_1").get()
  );

  // Update lastMessageText preview
  await assertSucceeds(
    aliceDb.collection("swap_requests").doc("req_1").update({
      lastMessageText: "Let's meet near RPD Cross in Tilakwadi at 5 PM!",
      updatedAt: pastDate(800),
    })
  );

  // Bob confirms exchange first (status stays ACCEPTED because owner hasn't confirmed yet)
  await assertSucceeds(
    bobDb.collection("swap_requests").doc("req_1").update({
      requesterConfirmed: true,
      status: "ACCEPTED",
      updatedAt: pastDate(600),
    })
  );

  // Alice confirms and marks transaction COMPLETED
  await assertSucceeds(
    aliceDb.collection("swap_requests").doc("req_1").update({
      ownerConfirmed: true,
      status: "COMPLETED",
      updatedAt: pastDate(400),
    })
  );

  // Terminal lock: no further updates allowed after COMPLETED
  await assertFails(
    aliceDb.collection("swap_requests").doc("req_1").update({
      lastMessageText: "Post-completion tamper",
      updatedAt: pastDate(100),
    })
  );
});
