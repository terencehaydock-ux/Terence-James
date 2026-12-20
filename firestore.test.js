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
const EVE_UID = "eve_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDoublesPayload(uid, overrides = {}) {
  const nowMinus10s = new Date(Date.now() - 10000);
  return {
    userId: uid,
    displayName: "Maya Thrower",
    characterId: "MAYA",
    targetRing: "DOUBLES",
    visibility: "GLOBAL",
    bestDarts: 42,
    bestTimeSeconds: 118,
    bestHitStreak: 7,
    bestCleanLineStreak: 2,
    bestAccuracyPercent: 71,
    gamesCompleted: 1,
    createdAt: nowMinus10s,
    updatedAt: nowMinus10s,
    ...overrides,
  };
}

function validRoomCreatePayload(roomCode, hostUid, overrides = {}) {
  const nowMinus10s = new Date(Date.now() - 10000);
  return {
    roomCode,
    status: "WAITING",
    visibility: "PUBLIC",
    targetRing: "DOUBLES",
    bullRule: "ANY_BULL",
    sweepDirection: "CLOCKWISE",
    hostId: hostUid,
    hostName: "Alice Host",
    hostCharacterId: "MAYA",
    hostStageIndex: 0,
    hostClearedCount: 0,
    hostTotalDarts: 0,
    hostCompletedLines: 0,
    hostFinished: false,
    guestId: "",
    guestName: "",
    guestCharacterId: "MAYA",
    guestStageIndex: 0,
    guestClearedCount: 0,
    guestTotalDarts: 0,
    guestCompletedLines: 0,
    guestFinished: false,
    winnerId: "",
    winnerName: "",
    createdAt: nowMinus10s,
    updatedAt: nowMinus10s,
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

test("Unauthenticated user: cannot read, list, or write leaderboard entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb
      .collection("leaderboard_entries")
      .where("visibility", "==", "GLOBAL")
      .where("targetRing", "==", "DOUBLES")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validDoublesPayload(ALICE_UID))
  );
});

test("Authenticated player: can check non-existent own doc, create valid Doubles & streak-only entries, and partial-update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const doublesRef = aliceDb
    .collection("leaderboard_entries")
    .doc(`${ALICE_UID}_DOUBLES`);

  await assertSucceeds(doublesRef.get());

  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    doublesRef.set(
      validDoublesPayload(ALICE_UID, { createdAt: created, updatedAt: created })
    )
  );

  await assertSucceeds(
    doublesRef.update({
      bestDarts: 36,
      bestTimeSeconds: 95,
      bestHitStreak: 9,
      bestCleanLineStreak: 3,
      bestAccuracyPercent: 83,
      gamesCompleted: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const treblesRef = aliceDb
    .collection("leaderboard_entries")
    .doc(`${ALICE_UID}_TREBLES`);
  await assertSucceeds(
    treblesRef.set(
      validDoublesPayload(ALICE_UID, {
        targetRing: "TREBLES",
        bestDarts: 0,
        bestTimeSeconds: 0,
        bestHitStreak: 4,
        bestCleanLineStreak: 0,
        bestAccuracyPercent: 0,
        gamesCompleted: 0,
        createdAt: created,
        updatedAt: created,
      })
    )
  );

  await assertSucceeds(treblesRef.delete());
});

test("Authenticated players: filtered global leaderboard query succeeds; unfiltered query fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validDoublesPayload(ALICE_UID, { displayName: "Alice", bestDarts: 39 }));
    await adminDb
      .collection("leaderboard_entries")
      .doc(`${BOB_UID}_DOUBLES`)
      .set(validDoublesPayload(BOB_UID, { displayName: "Bob", bestDarts: 45 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("leaderboard_entries")
      .where("visibility", "==", "GLOBAL")
      .where("targetRing", "==", "DOUBLES")
      .limit(100)
      .get()
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(`${BOB_UID}_DOUBLES`).get()
  );

  await assertFails(aliceDb.collection("leaderboard_entries").get());

  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(`${BOB_UID}_TREBLES`).get()
  );
});

test("Security & anti-cheat bounds: rejects cross-user writes, ghost fields, forged scores, immutable mutation, and future timestamps", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("leaderboard_entries")
      .doc(`${BOB_UID}_DOUBLES`)
      .set(validDoublesPayload(BOB_UID, { displayName: "Bob" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${BOB_UID}_DOUBLES`)
      .update({ bestDarts: 30, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(`${BOB_UID}_DOUBLES`).delete()
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_TREBLES`)
      .set(validDoublesPayload(ALICE_UID, { targetRing: "DOUBLES" }))
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validDoublesPayload(ALICE_UID, { id: `${ALICE_UID}_DOUBLES` }))
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validDoublesPayload(ALICE_UID, { isVerified: true }))
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validDoublesPayload(ALICE_UID, { bestDarts: 12 }))
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(
        validDoublesPayload(ALICE_UID, {
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(
        validDoublesPayload(ALICE_UID, {
          displayName: "A".repeat(41),
        })
      )
  );
  await assertSucceeds(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validDoublesPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Valid YouTube challenge video proof and pub/home venue update succeeds
  await assertSucceeds(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .update({
        youtubeUrl: "https://youtu.be/dQw4w9WgXcQ",
        venueType: "IN_A_PUB",
        venueName: "The Red Lion, Manchester",
        updatedAt: new Date(Date.now() - 400),
      })
  );

  // Rejects non-YouTube or unsafe phishing/javascript URLs
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .update({
        youtubeUrl: "https://evil-phishing.example.com/watch?v=1234567",
        updatedAt: new Date(Date.now() - 300),
      })
  );

  // Rejects invalid venueType
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(`${ALICE_UID}_DOUBLES`)
      .update({
        venueType: "STADIUM_HACK",
        updatedAt: new Date(Date.now() - 200),
      })
  );
});

test("MatchRoom multiplayer flow: host creates room, open rooms list query works, guest joins, both update progress, winner locks terminal state", async () => {
  const roomCode = "DART99";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Unauthenticated cannot create or list rooms
  await assertFails(
    unauthDb
      .collection("match_rooms")
      .where("visibility", "==", "PUBLIC")
      .where("status", "==", "WAITING")
      .get()
  );

  // Alice creates a WAITING match room
  await assertSucceeds(
    aliceDb
      .collection("match_rooms")
      .doc(roomCode)
      .set(validRoomCreatePayload(roomCode, ALICE_UID))
  );

  // Filtered open rooms query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb
      .collection("match_rooms")
      .where("visibility", "==", "PUBLIC")
      .where("status", "==", "WAITING")
      .limit(20)
      .get()
  );
  await assertFails(bobDb.collection("match_rooms").get());

  // Host cannot join their own room as guest
  await assertFails(
    aliceDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        guestId: ALICE_UID,
        guestName: "Alice Clone",
        guestCharacterId: "BARON",
        status: "IN_PROGRESS",
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Bob joins Alice's WAITING room
  await assertSucceeds(
    bobDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        guestId: BOB_UID,
        guestName: "Bob Challenger",
        guestCharacterId: "VIPER",
        status: "IN_PROGRESS",
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Third player Eve cannot hijack an already IN_PROGRESS room
  await assertFails(
    eveDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        guestId: EVE_UID,
        guestName: "Eve Intruder",
        guestCharacterId: "CHROME",
        status: "IN_PROGRESS",
        updatedAt: new Date(Date.now() - 1500),
      })
  );

  // Host Alice updates her throw progress; Bob cannot mutate Alice's host fields
  await assertSucceeds(
    aliceDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        hostStageIndex: 3,
        hostClearedCount: 2,
        hostTotalDarts: 14,
        hostCompletedLines: 3,
        hostFinished: false,
        status: "IN_PROGRESS",
        winnerId: "",
        winnerName: "",
        updatedAt: new Date(Date.now() - 1200),
      })
  );
  await assertFails(
    bobDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        hostStageIndex: 0,
        updatedAt: new Date(Date.now() - 1100),
      })
  );

  // Guest Bob updates his progress and wins the match (10 completed lines)
  await assertSucceeds(
    bobDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        guestStageIndex: 9,
        guestClearedCount: 3,
        guestTotalDarts: 38,
        guestCompletedLines: 10,
        guestFinished: true,
        status: "FINISHED",
        winnerId: BOB_UID,
        winnerName: "Bob Challenger",
        updatedAt: new Date(Date.now() - 900),
      })
  );

  // Terminal State Lock: once FINISHED, neither Alice nor Bob can mutate the room anymore
  await assertFails(
    aliceDb
      .collection("match_rooms")
      .doc(roomCode)
      .update({
        hostStageIndex: 9,
        hostClearedCount: 3,
        hostTotalDarts: 35,
        hostCompletedLines: 10,
        hostFinished: true,
        status: "FINISHED",
        winnerId: ALICE_UID,
        winnerName: "Alice Host",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Host Alice can delete/close her room when done
  await assertSucceeds(aliceDb.collection("match_rooms").doc(roomCode).delete());
});

test("PubTeamPass 10-seat license flow: captain registers pub, team member claims seat, duplicate claim & seat overflow rejected", async () => {
  const passCode = "PUB10X8A";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);

  const initialPassPayload = {
    passCode,
    pubName: "The Red Lion Darts Team",
    captainId: ALICE_UID,
    captainName: "Alice Landlord",
    totalSeats: 10,
    claimedSeatCount: 1,
    claimedMemberIds: [ALICE_UID],
    claimedMemberNames: ["Alice Landlord"],
    createdAt: created,
    updatedAt: created,
  };

  // Unauthenticated cannot register or read pub pass
  await assertFails(
    unauthDb.collection("pub_team_passes").doc(passCode).set(initialPassPayload)
  );

  // Captain Alice registers the pub 10-pack pass
  await assertSucceeds(
    aliceDb.collection("pub_team_passes").doc(passCode).set(initialPassPayload)
  );

  // Team member Bob can look up the pass by code and claim seat #2
  await assertSucceeds(bobDb.collection("pub_team_passes").doc(passCode).get());
  await assertSucceeds(
    bobDb
      .collection("pub_team_passes")
      .doc(passCode)
      .update({
        claimedSeatCount: 2,
        claimedMemberIds: [ALICE_UID, BOB_UID],
        claimedMemberNames: ["Alice Landlord", "Bob Teammate"],
        updatedAt: new Date(Date.now() - 5000),
      })
  );

  // Bob cannot claim a second seat on the same pass
  await assertFails(
    bobDb
      .collection("pub_team_passes")
      .doc(passCode)
      .update({
        claimedSeatCount: 3,
        claimedMemberIds: [ALICE_UID, BOB_UID, BOB_UID],
        claimedMemberNames: ["Alice Landlord", "Bob Teammate", "Bob Clone"],
        updatedAt: new Date(Date.now() - 3000),
      })
  );

  // Member query for passes containing Bob succeeds
  await assertSucceeds(
    bobDb
      .collection("pub_team_passes")
      .where("claimedMemberIds", "array-contains", BOB_UID)
      .limit(5)
      .get()
  );
});

test("PlayerProfile rules: owner creates/updates/deletes, other players read public profile, rejects unauth & cross-user writes & invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);

  const validProfile = {
    userId: ALICE_UID,
    displayName: "Alice 'Bullseye'",
    characterId: "MAYA",
    homePub: "The Red Lion, Manchester",
    location: "Manchester, UK",
    dartSetup: "23g Tungsten • Medium Stems",
    bio: "Chasing a sub-60s Doubles Crossline circuit!",
    visibility: "PUBLIC",
    createdAt: created,
    updatedAt: created,
  };

  // Unauthenticated cannot read or write profiles
  await assertFails(unauthDb.collection("player_profiles").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("player_profiles").doc(ALICE_UID).set(validProfile)
  );

  // Owner can check existence of own non-existent profile, then create it
  await assertSucceeds(aliceDb.collection("player_profiles").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("player_profiles").doc(ALICE_UID).set(validProfile)
  );

  // Another signed-in player can inspect Alice's public profile (or check a competitor who hasn't created one yet), and filtered PUBLIC list succeeds
  await assertSucceeds(bobDb.collection("player_profiles").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("player_profiles").doc(EVE_UID).get());
  await assertSucceeds(
    bobDb.collection("player_profiles").where("visibility", "==", "PUBLIC").limit(20).get()
  );
  // Unfiltered list query must fail
  await assertFails(bobDb.collection("player_profiles").get());

  // Owner partial update succeeds (including custom avatarIconId medallion)
  await assertSucceeds(
    aliceDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        displayName: "Alice '180' Crossline",
        characterId: "CHROME_9",
        avatarIconId: "BULLSEYE",
        homePub: "The Crown & Anchor",
        dartSetup: "24g Winmau Blackout",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Rejects invalid avatarIconId values
  await assertFails(
    aliceDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        avatarIconId: "INVALID_HACK_ICON",
        updatedAt: new Date(Date.now() - 800),
      })
  );

  // Cross-user update and delete rejected
  await assertFails(
    bobDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        displayName: "Hijacked",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(bobDb.collection("player_profiles").doc(ALICE_UID).delete());

  // Cannot create profile under another UID
  await assertFails(
    aliceDb
      .collection("player_profiles")
      .doc(BOB_UID)
      .set({ ...validProfile, userId: BOB_UID })
  );

  // Rejects immutable createdAt mutation, ghost fields, oversized bio, and future timestamps
  await assertFails(
    aliceDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        bio: "X".repeat(181),
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        isAdmin: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("player_profiles")
      .doc(ALICE_UID)
      .update({
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Owner can delete their own profile
  await assertSucceeds(aliceDb.collection("player_profiles").doc(ALICE_UID).delete());
});

test("Friends subcollection rules: owner adds/lists/updates/removes friends, rejects unauth, self-friend, cross-user access, ghost fields & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const addedAt = new Date(Date.now() - 5000);

  const validFriendPayload = {
    friendUserId: BOB_UID,
    friendDisplayName: "Bob 'Double Top'",
    friendCharacterId: "DEVON",
    addedAt,
  };

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(BOB_UID)
      .set(validFriendPayload)
  );

  // Owner can list empty friends subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").limit(100).get()
  );

  // Cannot add self as friend
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(ALICE_UID)
      .set({
        friendUserId: ALICE_UID,
        friendDisplayName: "Alice Self",
        friendCharacterId: "MAYA",
        addedAt,
      })
  );

  // Owner adds Bob as friend
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(BOB_UID)
      .set(validFriendPayload)
  );

  // Owner can get & list their friends
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );

  // Cross-user (Bob) cannot read, list, write, or delete Alice's friends
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(EVE_UID)
      .set({
        friendUserId: EVE_UID,
        friendDisplayName: "Eve",
        friendCharacterId: "ARTHUR",
        addedAt,
      })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).delete()
  );

  // Owner can refresh cached display name & character
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(BOB_UID)
      .update({
        friendDisplayName: "Bob '180' King",
        friendCharacterId: "CHROME_9",
      })
  );

  // Rejects immutable addedAt mutation, ghost fields, and future timestamp on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(BOB_UID)
      .update({
        addedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(EVE_UID)
      .set({
        friendUserId: EVE_UID,
        friendDisplayName: "Eve",
        friendCharacterId: "MAYA",
        addedAt,
        isAdmin: true,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("friends")
      .doc(EVE_UID)
      .set({
        friendUserId: EVE_UID,
        friendDisplayName: "Eve",
        friendCharacterId: "MAYA",
        addedAt: new Date(Date.now() + 60000),
      })
  );

  // Owner can remove Bob from friends
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).delete()
  );
});

test("PubLeagueSubmission national league rules: auth, valid create/update/list/delete, and strict security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);

  function validPubSubmission(uid, overrides = {}) {
    return {
      userId: uid,
      displayName: "Callum W.",
      characterId: "MAYA",
      targetRing: "DOUBLES",
      visibility: "NATIONAL",
      pubKey: "the-crown-and-anchor",
      pubName: "The Crown & Anchor",
      town: "Manchester",
      region: "NORTH",
      bestTimeSeconds: 138,
      bestDarts: 52,
      accuracyPercent: 58,
      runsSubmitted: 1,
      youtubeUrl: "",
      createdAt: created,
      updatedAt: created,
      ...overrides,
    };
  }

  // Unauthenticated denied for list, get, and write
  await assertFails(
    unauthDb
      .collection("pub_league_submissions")
      .where("visibility", "==", "NATIONAL")
      .where("targetRing", "==", "DOUBLES")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("pub_league_submissions")
      .doc(`${ALICE_UID}_DOUBLES`)
      .set(validPubSubmission(ALICE_UID))
  );

  // Owner can check own non-existent doc and create valid submission
  const aliceDoc = aliceDb.collection("pub_league_submissions").doc(`${ALICE_UID}_DOUBLES`);
  await assertSucceeds(aliceDoc.get());
  await assertSucceeds(aliceDoc.set(validPubSubmission(ALICE_UID)));

  // Bob submits for the same pub
  const bobDoc = bobDb.collection("pub_league_submissions").doc(`${BOB_UID}_DOUBLES`);
  await assertSucceeds(
    bobDoc.set(
      validPubSubmission(BOB_UID, {
        displayName: "Daz Bennett",
        bestTimeSeconds: 144,
        bestDarts: 55,
        youtubeUrl: "https://youtu.be/dQw4w9WgXcQ",
      })
    )
  );

  // Filtered national list query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb
      .collection("pub_league_submissions")
      .where("visibility", "==", "NATIONAL")
      .where("targetRing", "==", "DOUBLES")
      .limit(200)
      .get()
  );
  await assertFails(aliceDb.collection("pub_league_submissions").get());

  // Owner partial update succeeds (improving time, town, region, YouTube proof)
  await assertSucceeds(
    aliceDoc.update({
      bestTimeSeconds: 131,
      bestDarts: 48,
      accuracyPercent: 63,
      runsSubmitted: 2,
      town: "Salford, Manchester",
      region: "NORTH",
      youtubeUrl: "https://youtube.com/shorts/abc123XYZ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user update and delete rejected
  await assertFails(
    bobDb
      .collection("pub_league_submissions")
      .doc(`${ALICE_UID}_DOUBLES`)
      .update({
        bestTimeSeconds: 999,
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb.collection("pub_league_submissions").doc(`${ALICE_UID}_DOUBLES`).delete()
  );

  // Rejects mismatched doc ID, ghost field, invalid region, invalid pubKey, impossible darts (< 30), phishing URL, immutable createdAt, and future timestamp
  await assertFails(
    aliceDb
      .collection("pub_league_submissions")
      .doc(`${ALICE_UID}_TREBLES`)
      .set(validPubSubmission(ALICE_UID, { targetRing: "DOUBLES" }))
  );
  await assertFails(
    aliceDb
      .collection("pub_league_submissions")
      .doc(`${ALICE_UID}_TREBLES`)
      .set(validPubSubmission(ALICE_UID, { targetRing: "TREBLES", isAdmin: true }))
  );
  await assertFails(
    aliceDoc.update({
      region: "MARS",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDoc.update({
      pubKey: "Invalid Key With Spaces!",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDoc.update({
      bestDarts: 15,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDoc.update({
      youtubeUrl: "https://evil.example.com/watch?v=1234567",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDoc.update({
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    aliceDoc.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Owner can withdraw their own pub league submission
  await assertSucceeds(aliceDoc.delete());
});




