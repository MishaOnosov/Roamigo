// AI assistance was used for implementation support.
import {onCall, HttpsError} from "firebase-functions/v2/https";
import {FieldValue, getFirestore, Timestamp} from "firebase-admin/firestore";
import {callableOptions, documentId} from "./callable.js";
import {removeMember, requireOwner, userIdOf} from "./tripInvitations.js";

// Clients can never change a trip or its members (see firestore.rules): the owner edits the trip
// and a member leaves it here, with the Admin SDK.

// Mirror the constants in model/trip/Trip.kt and model/trip/TripChanges.kt.
const MAX_DESTINATIONS = 10;
const MAX_LOCATION_NAME_LENGTH = 256;
const MAX_DESTINATION_ID_LENGTH = 128;
const MAX_TRIP_NAME_LENGTH = 100;

// The last instant a Firestore timestamp can hold, 9999-12-31T23:59:59Z.
const MAX_TIMESTAMP_MS = 253402300799000;
// A day is stored as the instant it starts in the zone of whoever chose it, which the server does
// not know. It lasts at most 25 hours, when the clocks go back, so once they have passed the day is
// over in every zone where it is still that day at this instant.
const LONGEST_DAY_MS = 25 * 60 * 60 * 1000;

const dayIsOver = (startMs: number, nowMs: number) => startMs + LONGEST_DAY_MS <= nowMs;

interface Destination {
  name: string;
  latitude: number;
  longitude: number;
  countryCode?: string;
}

interface TripDetails {
  name: string;
  destinations: Destination[];
  // One per destination, empty for a destination without one.
  destinationIds: string[];
  startMs: number;
  endMs: number;
}

function invalid(message: string): HttpsError {
  return new HttpsError("invalid-argument", message);
}

function coordinate(value: unknown, limit: number): number {
  if (typeof value !== "number" || !Number.isFinite(value) || Math.abs(value) > limit) {
    throw invalid("Invalid destination coordinates");
  }
  return value;
}

function dayStart(value: unknown): number {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < 0 ||
      value > MAX_TIMESTAMP_MS) {
    throw invalid("Invalid date");
  }
  return value;
}

function destination(value: unknown): Destination & {destinationId: string} {
  const input = (value ?? {}) as Record<string, unknown>;
  const {name, countryCode, destinationId} = input;
  if (typeof name !== "string" || !name.trim() || name.length > MAX_LOCATION_NAME_LENGTH) {
    throw invalid("Invalid destination name");
  }
  const hasCountry = countryCode !== undefined && countryCode !== null;
  if (hasCountry && (typeof countryCode !== "string" || !/^[A-Z]{2}$/.test(countryCode))) {
    throw invalid("Invalid destination country");
  }
  const hasId = destinationId !== undefined && destinationId !== null;
  if (hasId &&
      (typeof destinationId !== "string" || destinationId.length > MAX_DESTINATION_ID_LENGTH)) {
    throw invalid("Invalid destination ID");
  }
  return {
    name,
    latitude: coordinate(input.latitude, 90),
    longitude: coordinate(input.longitude, 180),
    ...(hasCountry ? {countryCode: countryCode as string} : {}),
    destinationId: hasId ? destinationId as string : "",
  };
}

function requestedDetails(data: Record<string, unknown>): TripDetails {
  if (typeof data.name !== "string" || !data.name.trim()) throw invalid("Invalid trip name");
  const {destinations} = data;
  if (!Array.isArray(destinations) || destinations.length < 1 ||
      destinations.length > MAX_DESTINATIONS) {
    throw invalid("Invalid destinations");
  }
  const parsed = destinations.map(destination);
  const startMs = dayStart(data.startDate);
  const endMs = dayStart(data.endDate);
  if (endMs < startMs) throw invalid("The trip ends before it starts");
  return {
    name: data.name.trim(),
    destinations: parsed.map(({destinationId: _, ...stored}) => stored),
    destinationIds: parsed.map((entry) => entry.destinationId),
    startMs,
    endMs,
  };
}

// A trip that was never edited has no version, which counts as 0.
function versionOf(trip: FirebaseFirestore.DocumentData): number {
  return typeof trip.detailsVersion === "number" ? trip.detailsVersion : 0;
}

/** Whether [trip] already stores the requested details, as after an edit whose answer was lost. */
function stores(trip: FirebaseFirestore.DocumentData, details: TripDetails): boolean {
  const destinations: Destination[] = trip.destinations;
  const ids: unknown[] = Array.isArray(trip.destinationIds) ? trip.destinationIds : [];
  return trip.name === details.name &&
    trip.startDate.toMillis() === details.startMs &&
    trip.endDate.toMillis() === details.endMs &&
    destinations.length === details.destinations.length &&
    details.destinations.every((wanted, index) => {
      const stored = destinations[index];
      return stored.name === wanted.name && stored.latitude === wanted.latitude &&
        stored.longitude === wanted.longitude && stored.countryCode === wanted.countryCode &&
        (ids[index] ?? "") === details.destinationIds[index];
    });
}

// Only the owner edits a trip, but they may do it from two devices. The caller sends the version it
// opened, so an edit made meanwhile is reported instead of overwritten. Members joining or leaving
// do not change the version, because an edit never touches them.
export const updateTrip = onCall(callableOptions, async (request) => {
  const userId = userIdOf(request);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const tripId = documentId(data.tripId);
  const {expectedVersion} = data;
  if (typeof expectedVersion !== "number" || !Number.isSafeInteger(expectedVersion) ||
      expectedVersion < 0) {
    throw invalid("Invalid trip version");
  }
  const details = requestedDetails(data);
  const db = getFirestore();
  const tripRef = db.doc(`trips/${tripId}`);

  const detailsVersion = await db.runTransaction(async (transaction) => {
    const trip = (await transaction.get(tripRef)).data();
    // Not "not-found", which the app cannot tell from a function that is not deployed yet.
    if (!trip) throw new HttpsError("failed-precondition", "The trip no longer exists");
    requireOwner(trip, userId);
    const version = versionOf(trip);
    if (stores(trip, details)) return version;
    if (version !== expectedVersion) {
      throw new HttpsError("aborted", "The trip was changed since it was opened");
    }
    const now = Date.now();
    if (dayIsOver(trip.endDate.toMillis(), now)) {
      throw new HttpsError("failed-precondition", "The trip has ended");
    }
    // What the trip already stores is accepted as it is: a trip under way keeps its past start, and
    // a name made from many cities may be longer than one the owner may type.
    if (details.startMs !== trip.startDate.toMillis() && dayIsOver(details.startMs, now)) {
      throw invalid("The trip cannot start in the past");
    }
    if (dayIsOver(details.endMs, now)) throw invalid("The trip cannot end in the past");
    if (details.name !== trip.name && details.name.length > MAX_TRIP_NAME_LENGTH) {
      throw invalid("The trip name is too long");
    }
    transaction.update(tripRef, {
      name: details.name,
      destinations: details.destinations,
      destinationIds: details.destinationIds.some((id) => id)
        ? details.destinationIds : FieldValue.delete(),
      startDate: Timestamp.fromMillis(details.startMs),
      endDate: Timestamp.fromMillis(details.endMs),
      detailsVersion: version + 1,
    });
    return version + 1;
  });
  return {detailsVersion};
});

// A member leaves by themselves. Someone who is not a member, or a trip that is gone, is what they
// asked for already, so a retry after a lost answer succeeds. The invite links of the organiser keep
// working: leaving is the person's own choice, and it must not take the links away from others.
export const leaveTrip = onCall(callableOptions, async (request) => {
  const userId = userIdOf(request);
  const tripId = documentId(request.data?.tripId);
  const db = getFirestore();
  const tripRef = db.doc(`trips/${tripId}`);
  const left = await db.runTransaction(async (transaction) => {
    const trip = (await transaction.get(tripRef)).data();
    if (!trip) return false;
    if (trip.ownerId === userId) {
      throw new HttpsError("failed-precondition", "The organiser cannot leave the trip");
    }
    return removeMember(transaction, tripRef, trip, userId);
  });
  return {left};
});
