// AI assistance was used for implementation support.
import {randomBytes} from "node:crypto";
import {HttpsError, onCall} from "firebase-functions/v2/https";
import {getAuth} from "firebase-admin/auth";
import {getDatabase} from "firebase-admin/database";
import {
  FieldValue, getFirestore, Timestamp, type DocumentData, type DocumentReference, type Firestore,
  type Query,
} from "firebase-admin/firestore";
import {callableOptions} from "./callable.js";
import {removeTrip} from "./tripDeletion.js";
import {userIdOf} from "./tripInvitations.js";
import {memberEntryUpdates} from "./tripMemberEntries.js";

// How old the last sign-in may be, as for the client SDK's own account operations.
const RECENT_SIGN_IN_SECONDS = 5 * 60;
// Below the 500 writes of one batch.
const BATCH_SIZE = 400;
const CONCURRENT_WRITES = 25;
const NOT_FOUND = 5; // gRPC status for a document that does not exist.

/** Stands in for the author of what stays in a trip. The same for everyone, so it links nothing. */
export const DELETED_USER_ID = "deleted-user";

/**
 * Deletes the caller's own account: their data first, the sign-in account last.
 *
 * The user always comes from the verified token, never from the request data. Every step finds what
 * is left to do by itself, so a call that crashed or timed out is finished by calling again, and
 * until the last step the user can still sign in to do that.
 */
export const deleteAccount = onCall(
  {...callableOptions, timeoutSeconds: 540, memory: "512MiB"},
  async (request) => {
    const userId = userIdOf(request);
    if (!isRecentSignIn(request.auth!.token.auth_time)) {
      // A retry after a lost answer may come late. The account is already gone and cannot sign in
      // again, so there is nothing left to protect or to delete.
      if (!await hasAccount(userId)) return {};
      throw new HttpsError("failed-precondition", "Recent sign-in required");
    }
    const db = getFirestore();
    await requireIndexes(db, userId);
    for (const step of accountDataSteps) await step(db, userId);
    // Already gone on a repeated call, which is the outcome asked for.
    await getAuth().deleteUser(userId).catch(ignoreMissingAccount);
    return {};
  });

function isRecentSignIn(authTime: unknown): boolean {
  return typeof authTime === "number" && Date.now() / 1000 - authTime <= RECENT_SIGN_IN_SECONDS;
}

async function hasAccount(userId: string): Promise<boolean> {
  return !!await getAuth().getUser(userId).catch(ignoreMissingAccount);
}

function ignoreMissingAccount(error: {code?: string}): undefined {
  if (error.code !== "auth/user-not-found") throw error;
}

// Everything that names the user inside trips and other people's inboxes. These are collection
// group queries because the user may have been removed from a trip that still holds their data.
// Each one needs its field override in firestore.indexes.json.
const references = {
  photos: (db: Firestore, userId: string) =>
    db.collectionGroup("photos").where("uploadedBy", "==", userId),
  ballots: (db: Firestore, userId: string) =>
    db.collectionGroup("ballots").where("userId", "==", userId),
  votesCreated: (db: Firestore, userId: string) =>
    db.collectionGroup("votes").where("createdByUserId", "==", userId),
  votesResolved: (db: Firestore, userId: string) =>
    db.collectionGroup("votes").where("resolvedByUserId", "==", userId),
  activities: (db: Firestore, userId: string) =>
    db.collectionGroup("activities").where("createdByUserId", "==", userId),
  activityChanges: (db: Firestore, userId: string) =>
    db.collectionGroup("activityChanges").where("userId", "==", userId),
  members: (db: Firestore, userId: string) =>
    db.collectionGroup("members").where("userId", "==", userId),
  sentNotifications: (db: Firestore, userId: string) =>
    db.collectionGroup("notifications").where("inviterUserId", "==", userId),
};

// A missing index fails its query. Finding that out before the first write leaves the account
// untouched instead of half deleted.
async function requireIndexes(db: Firestore, userId: string): Promise<void> {
  await Promise.all(Object.values(references)
    .map((query) => query(db, userId).select().limit(1).get()));
}

/** The steps before the sign-in account, in order. Each can be repeated on its own. */
export const accountDataSteps: ReadonlyArray<(db: Firestore, userId: string) => Promise<void>> = [
  // First, because the rules then stop the user's other devices from adding to those trips.
  leaveTrips,
  (db, userId) => deleteAll(db, references.photos(db, userId)),
  releaseBallots,
  releaseVotes,
  releaseActivities,
  deleteInvitations,
  (db, userId) => deleteAll(db, references.members(db, userId)),
  (db, userId) =>
    deleteAll(db, db.collection("friendships").where("participantIds", "array-contains", userId)),
  deleteDirectoryEntries,
  (db, userId) => db.recursiveDelete(db.doc(`users/${userId}`)),
  finishTrips,
];

// Remembers the trips handled so far, because a trip that was left or partly deleted can no longer
// be found from the user. Clients cannot read or write it (see firestore.rules).
const progressRef = (db: Firestore, userId: string) => db.doc(`accountDeletions/${userId}`);

async function tripIdsOf(db: Firestore, userId: string): Promise<Set<string>> {
  const trips = db.collection("trips");
  const found = await Promise.all([
    trips.where("memberIds", "array-contains", userId).select().get(),
    trips.where("ownerId", "==", userId).select().get(),
  ]);
  return new Set(found.flatMap((snapshot) => snapshot.docs.map((doc) => doc.id)));
}

const otherMembers = (trip: DocumentData, userId: string): string[] =>
  (Array.isArray(trip.memberIds) ? trip.memberIds : [])
    .filter((id: unknown): id is string => typeof id === "string" && !!id && id !== userId);

// Only a trip that belongs to nobody else may be deleted.
const isOnlyFor = (trip: DocumentData, userId: string): boolean =>
  otherMembers(trip, userId).length === 0 && trip.ownerId === userId;

async function leaveTrips(db: Firestore, userId: string): Promise<void> {
  for (const tripId of await tripIdsOf(db, userId)) await leaveTrip(db, tripId, userId);

  const progress = (await progressRef(db, userId).get()).data();
  for (const tripId of (progress?.deletedTripIds ?? []) as string[]) {
    // Someone may have joined since: the trip is then theirs, so it is left like any other.
    if (!await removeTrip(tripId, (trip) => isOnlyFor(trip, userId))) {
      await leaveTrip(db, tripId, userId);
    }
  }
  // The member trigger does this too, but only once.
  const left = ((progress?.leftTripIds ?? []) as string[])
    .map((tripId) => memberEntryUpdates({tripId, userId}, false));
  if (left.length > 0) await getDatabase().ref().update(Object.assign({}, ...left));
}

/**
 * Takes the user off a trip that has other members, handing it to the longest-standing one when the
 * user organises it. A trip that is only theirs is noted for deletion instead.
 */
async function leaveTrip(db: Firestore, tripId: string, userId: string): Promise<void> {
  const tripRef = db.doc(`trips/${tripId}`);
  await db.runTransaction(async (transaction) => {
    const trip = (await transaction.get(tripRef)).data();
    if (!trip) return;
    const others = otherMembers(trip, userId);
    const owns = trip.ownerId === userId;
    if (!owns && !trip.memberIds?.includes(userId)) return;
    if (isOnlyFor(trip, userId)) {
      transaction.set(progressRef(db, userId),
        {deletedTripIds: FieldValue.arrayUnion(tripId)}, {merge: true});
      return;
    }

    if (owns) {
      const members = await transaction.get(tripRef.collection("members"));
      const joined = new Map(members.docs.map((doc) => [doc.id, doc.get("joinTime")]));
      const ownerId = await successor(others, joined);
      transaction.update(tripRef, {ownerId, memberIds: FieldValue.arrayRemove(userId)});
      // A trip from before member documents existed may have none for them.
      transaction.set(tripRef.collection("members").doc(ownerId), {
        userId: ownerId, role: "OWNER", joinTime: joined.get(ownerId) ?? Timestamp.now(),
      });
    } else {
      transaction.update(tripRef, {memberIds: FieldValue.arrayRemove(userId)});
    }
    transaction.delete(tripRef.collection("members").doc(userId));
    transaction.set(progressRef(db, userId),
      {leftTripIds: FieldValue.arrayUnion(tripId)}, {merge: true});
  });
}

// The member who joined first. memberIds is in joining order, which settles equal or missing times.
// Members without a sign-in account are passed over while anyone else is left, so that the trip
// keeps an organiser who can act.
async function successor(others: string[], joined: Map<string, unknown>): Promise<string> {
  const accounts = await getAuth().getUsers(others.map((uid) => ({uid})));
  const existing = new Set(accounts.users.map((user) => user.uid));
  const rank = (uid: string): number => {
    const joinTime = joined.get(uid);
    return joinTime instanceof Timestamp ? joinTime.toMillis() : Number.MAX_SAFE_INTEGER;
  };
  const candidates = others.filter((uid) => existing.has(uid));
  return (candidates.length > 0 ? candidates : others)
    .reduce((first, uid) => rank(uid) < rank(first) ? uid : first);
}

/** Deletes every match, in batches, without loading their content (a photo is up to 1 MB). */
async function deleteAll(db: Firestore, query: Query): Promise<void> {
  for (;;) {
    const page = await query.select().limit(BATCH_SIZE).get();
    if (page.empty) return;
    const batch = db.batch();
    page.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
  }
}

/** Handles every match with a change that makes it stop matching. */
async function changeAll(
  query: Query, change: (ref: DocumentReference) => Promise<unknown>,
): Promise<void> {
  for (;;) {
    const page = await query.select().limit(CONCURRENT_WRITES).get();
    if (page.empty) return;
    await Promise.all(page.docs.map((doc) => change(doc.ref)));
  }
}

// In a closed vote the choice still counts, under a random ID that is different in every vote. An
// open vote is still being decided by the people who are in the trip, so the ballot is withdrawn.
async function releaseBallots(db: Firestore, userId: string): Promise<void> {
  await changeAll(references.ballots(db, userId), (ballotRef) =>
    db.runTransaction(async (transaction) => {
      const ballot = await transaction.get(ballotRef);
      if (!ballot.exists) return;
      const vote = await transaction.get(ballotRef.parent.parent!);
      if (vote.get("status") === "CLOSED") {
        const anonymousId = `deleted-${randomBytes(16).toString("hex")}`;
        transaction.create(ballotRef.parent.doc(anonymousId),
          {...ballot.data(), userId: anonymousId});
      }
      transaction.delete(ballotRef);
    }));
}

// Only its creator can close a vote (see firestore.rules), so an open one goes to the organiser.
// A suggestion and its first vote must name the same author, so they change together.
async function releaseVotes(db: Firestore, userId: string): Promise<void> {
  await changeAll(references.votesCreated(db, userId), (voteRef) =>
    db.runTransaction(async (transaction) => {
      const vote = await transaction.get(voteRef);
      if (vote.get("createdByUserId") !== userId) return;
      const tripRef = voteRef.parent.parent!;
      const ownerId = (await transaction.get(tripRef)).get("ownerId");
      const suggestionId = vote.get("suggestionId");
      const suggestion = typeof suggestionId === "string"
        ? await transaction.get(tripRef.collection("activities").doc(suggestionId)) : null;

      const createdByUserId = vote.get("status") === "OPEN" && typeof ownerId === "string" &&
        ownerId !== userId ? ownerId : DELETED_USER_ID;
      transaction.update(voteRef, {createdByUserId});
      if (suggestion?.get("createdByUserId") === userId) {
        transaction.update(suggestion.ref, {createdByUserId});
      }
    }));
  await changeAll(references.votesResolved(db, userId), (voteRef) =>
    voteRef.update({resolvedByUserId: DELETED_USER_ID}).catch(ignoreMissing));
}

async function releaseActivities(db: Firestore, userId: string): Promise<void> {
  await changeAll(references.activities(db, userId), (activityRef) =>
    activityRef.update({createdByUserId: DELETED_USER_ID}).catch(ignoreMissing));
  // They only stop the user's own edits from being applied twice.
  await deleteAll(db, references.activityChanges(db, userId));
}

// Another member may remove the activity, or the trip, at the same moment.
function ignoreMissing(error: {code?: number}): void {
  if (error.code !== NOT_FOUND) throw error;
}

async function deleteInvitations(db: Firestore, userId: string): Promise<void> {
  // The inbox entry of an invited friend repeats the user's name.
  await deleteAll(db, references.sentNotifications(db, userId));
  for (const collection of ["tripInvitations", "directTripInvitations"]) {
    for (const field of ["inviterUserId", "inviteeUserId"]) {
      await deleteAll(db, db.collection(collection).where(field, "==", userId));
    }
  }
}

async function deleteDirectoryEntries(db: Firestore, userId: string): Promise<void> {
  const lookups = await db.collection("userEmailLookups").where("uid", "==", userId).get();
  for (const lookup of lookups.docs) {
    // Another account that now has this email may take the entry over at the same moment.
    await db.runTransaction(async (transaction) => {
      const latest = await transaction.get(lookup.ref);
      if (latest.get("uid") === userId) transaction.delete(lookup.ref);
    });
  }
  await db.doc(`userSearchMetadata/${userId}`).delete();
}

// Another device may have created or joined a trip meanwhile. Stopping here keeps the account, so
// the next attempt handles that trip too.
async function finishTrips(db: Firestore, userId: string): Promise<void> {
  if ((await tripIdsOf(db, userId)).size > 0) {
    throw new HttpsError("aborted", "The account changed during its deletion; retry");
  }
  await progressRef(db, userId).delete();
}
