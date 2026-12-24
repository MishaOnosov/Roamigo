// AI assistance was used for implementation support.
// Run with isolated Auth, Firestore, Realtime Database and Functions emulators. Calls the updateTrip
// and leaveTrip callables of the Functions emulator.
import {test, before} from 'node:test';
import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {db, functionsRequire, rtdb, value, waitForAbsent, waitForPresent} from './trip-member-helpers.mjs';

const {Timestamp} = functionsRequire('firebase-admin/firestore');
assert.ok(process.env.FIREBASE_AUTH_EMULATOR_HOST);
assert.ok(process.env.VOTE_FUNCTIONS_URL);

const DAY = 24 * 60 * 60 * 1000;
// Today's midnight in UTC, far enough from the server's 25-hour margin for days in either direction.
const today = Math.floor(Date.now() / DAY) * DAY;

let owner, traveller, stranger;
async function account() {
  const response = await fetch(`http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=emulator`, {
    method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({returnSecureToken: true}),
  });
  assert.equal(response.status, 200, await response.clone().text());
  const data = await response.json();
  return {uid: data.localId, token: data.idToken};
}
before(async () => { [owner, traveller, stranger] = await Promise.all([account(), account(), account()]); });

async function call(name, data, actor) {
  const response = await fetch(`${process.env.VOTE_FUNCTIONS_URL}/${name}`, {
    method: 'POST',
    headers: {'Content-Type': 'application/json', ...(actor ? {Authorization: `Bearer ${actor.token}`} : {})},
    body: JSON.stringify({data}),
  });
  return response.json();
}
function failed(response, status) { assert.equal(response.error?.status, status, JSON.stringify(response)); }
function succeeded(response) { assert.ok(response.result, JSON.stringify(response)); return response.result; }

const lisbon = {name: 'Lisbon', latitude: 38.7, longitude: -9.1, countryCode: 'PT'};
const porto = {name: 'Porto', latitude: 41.1, longitude: -8.6, countryCode: 'PT', destinationId: 'geonames:2735943'};

// Stored as the app stores a new trip, so without a version.
async function trip(fields = {}) {
  const ref = db.collection('trips').doc();
  await ref.set({
    name: 'Lisbon', description: null, destinations: [lisbon], destinationIds: ['geonames:2267057'],
    startDate: Timestamp.fromMillis(today + 10 * DAY), endDate: Timestamp.fromMillis(today + 14 * DAY),
    flexibleDates: false, travelMode: 'GROUP', travelerCount: 3, status: 'PLANNED',
    ownerId: owner.uid, memberIds: [owner.uid, traveller.uid], createdAt: Timestamp.now(), ...fields,
  });
  return ref;
}
const edit = (ref, changes = {}) => ({
  tripId: ref.id, expectedVersion: 0, name: 'Lisbon & Porto', destinations: [lisbon, porto],
  startDate: today + 11 * DAY, endDate: today + 12 * DAY, ...changes,
});

test('the owner edits a trip that has no version yet, and nothing else changes', async () => {
  const ref = await trip();
  const before = (await ref.get()).data();

  const result = succeeded(await call('updateTrip', edit(ref, {name: '  Lisbon & Porto '}), owner));

  assert.equal(result.detailsVersion, 1);
  const {destinationId, ...storedPorto} = porto;
  assert.deepEqual((await ref.get()).data(), {
    ...before, name: 'Lisbon & Porto', destinations: [lisbon, storedPorto], destinationIds: ['', destinationId],
    startDate: Timestamp.fromMillis(today + 11 * DAY), endDate: Timestamp.fromMillis(today + 12 * DAY),
    detailsVersion: 1,
  });
});

test('destinations without IDs leave no destinationIds behind', async () => {
  const ref = await trip();
  succeeded(await call('updateTrip', edit(ref, {destinations: [{...lisbon, countryCode: null, destinationId: null}]}), owner));

  const data = (await ref.get()).data();
  assert.equal('destinationIds' in data, false);
  assert.equal('countryCode' in data.destinations[0], false);
});

for (const [who, actor, status] of [
  ['a member who is not the owner', () => traveller, 'PERMISSION_DENIED'],
  ['a stranger', () => stranger, 'PERMISSION_DENIED'],
  ['a signed-out caller', () => null, 'UNAUTHENTICATED'],
]) {
  test(`${who} cannot edit the trip`, async () => {
    const ref = await trip();
    const before = (await ref.get()).data();
    failed(await call('updateTrip', edit(ref), actor()), status);
    assert.deepEqual((await ref.get()).data(), before);
  });
}

test('an edit based on an older version is refused and overwrites nothing', async () => {
  const ref = await trip();
  succeeded(await call('updateTrip', edit(ref), owner));

  failed(await call('updateTrip', edit(ref, {name: 'Other device'}), owner), 'ABORTED');

  assert.equal((await ref.get()).get('name'), 'Lisbon & Porto');
  succeeded(await call('updateTrip', edit(ref, {name: 'Other device', expectedVersion: 1}), owner));
  assert.deepEqual([(await ref.get()).get('name'), (await ref.get()).get('detailsVersion')], ['Other device', 2]);
});

test('of two simultaneous edits, one is stored and the other is told', async () => {
  const ref = await trip();
  const responses = await Promise.all(['First', 'Second'].map((name) => call('updateTrip', edit(ref, {name}), owner)));

  assert.equal(responses.filter((response) => response.result).length, 1, JSON.stringify(responses));
  failed(responses.find((response) => response.error), 'ABORTED');
  assert.equal((await ref.get()).get('detailsVersion'), 1);
});

test('repeating an edit whose answer was lost succeeds without a new version', async () => {
  const ref = await trip();
  succeeded(await call('updateTrip', edit(ref), owner));

  assert.equal(succeeded(await call('updateTrip', edit(ref), owner)).detailsVersion, 1);
  assert.equal((await ref.get()).get('detailsVersion'), 1);
});

test('someone joining meanwhile is not a conflict, and stays in the trip', async () => {
  const ref = await trip();
  await ref.update({memberIds: [owner.uid, traveller.uid, stranger.uid]});
  succeeded(await call('updateTrip', edit(ref), owner));
  assert.ok((await ref.get()).get('memberIds').includes(stranger.uid));
});

test('a trip under way keeps its past start and can end later, but cannot get another past start', async () => {
  const start = today - 5 * DAY;
  const ref = await trip({startDate: Timestamp.fromMillis(start)});

  failed(await call('updateTrip', edit(ref, {startDate: today - 4 * DAY}), owner), 'INVALID_ARGUMENT');
  succeeded(await call('updateTrip', edit(ref, {startDate: start, endDate: today + 20 * DAY}), owner));
  assert.equal((await ref.get()).get('startDate').toMillis(), start);
});

test('an ended trip cannot be edited, and a trip cannot be ended by its dates', async () => {
  const ended = await trip({startDate: Timestamp.fromMillis(today - 9 * DAY), endDate: Timestamp.fromMillis(today - 5 * DAY)});
  failed(await call('updateTrip', edit(ended), owner), 'FAILED_PRECONDITION');

  const running = await trip({startDate: Timestamp.fromMillis(today - 9 * DAY)});
  failed(await call('updateTrip', edit(running, {startDate: today - 9 * DAY, endDate: today - 5 * DAY}), owner), 'INVALID_ARGUMENT');
});

test('a trip whose last day is today can still be edited', async () => {
  const ref = await trip({startDate: Timestamp.fromMillis(today - 2 * DAY), endDate: Timestamp.fromMillis(today)});
  succeeded(await call('updateTrip', edit(ref, {startDate: today - 2 * DAY}), owner));
});

test('a long name made from the cities is kept, but a new one is limited', async () => {
  const name = 'x'.repeat(300);
  const ref = await trip({name});
  succeeded(await call('updateTrip', edit(ref, {name}), owner));
  failed(await call('updateTrip', edit(ref, {name: 'y'.repeat(101), expectedVersion: 1}), owner), 'INVALID_ARGUMENT');
});

test('invalid edits are refused and change nothing', async () => {
  const ref = await trip();
  const before = (await ref.get()).data();
  const invalid = [
    {tripId: 'a/b'}, {expectedVersion: undefined}, {expectedVersion: -1}, {expectedVersion: 0.5}, {expectedVersion: '0'},
    {name: '  '}, {name: 3}, {name: 'x'.repeat(101)},
    {destinations: []}, {destinations: 'Lisbon'}, {destinations: Array(11).fill(lisbon)}, {destinations: [null]},
    {destinations: [{...lisbon, name: ' '}]}, {destinations: [{...lisbon, name: 'x'.repeat(257)}]},
    {destinations: [{...lisbon, latitude: 91}]}, {destinations: [{...lisbon, longitude: '9'}]},
    {destinations: [{...lisbon, countryCode: 'pt'}]}, {destinations: [{...lisbon, destinationId: 'x'.repeat(129)}]},
    {startDate: today + 13 * DAY}, {startDate: 'tomorrow'}, {endDate: 1e18}, {endDate: null},
  ];
  for (const changes of invalid) failed(await call('updateTrip', edit(ref, changes), owner), 'INVALID_ARGUMENT');
  failed(await call('updateTrip', null, owner), 'INVALID_ARGUMENT');
  assert.deepEqual((await ref.get()).data(), before);
});

test('a deleted trip cannot be edited', async () => {
  failed(await call('updateTrip', edit(db.collection('trips').doc()), owner), 'FAILED_PRECONDITION');
});

// The trip with member documents, the traveller's shared position and a pending link.
async function sharedTrip() {
  const ref = await trip();
  await Promise.all([owner, traveller].map(({uid}) => ref.collection('members').doc(uid)
    .set({userId: uid, role: uid === owner.uid ? 'OWNER' : 'EDITOR', joinTime: Timestamp.now()})));
  await waitForPresent(`tripMembers/${ref.id}/${traveller.uid}`);
  await rtdb.ref(`locations/${ref.id}/${traveller.uid}`).set({latitude: 38.7, longitude: -9.1, updatedAt: Date.now()});
  const link = db.collection('tripInvitations').doc();
  await link.set({tripId: ref.id, inviterUserId: owner.uid, status: 'PENDING', expirationTime: null});
  return {ref, link};
}

test('a member leaves: the membership and position go, their votes and the invite link stay', async () => {
  const {ref, link} = await sharedTrip();
  await ref.collection('votes').doc('v1').set({createdByUserId: traveller.uid});
  const direct = db.collection('directTripInvitations')
    .doc(createHash('sha256').update(JSON.stringify([ref.id, traveller.uid])).digest('hex'));
  await direct.set({tripId: ref.id, inviteeUserId: traveller.uid, status: 'PENDING', respondedAt: null});

  assert.deepEqual(succeeded(await call('leaveTrip', {tripId: ref.id}, traveller)), {left: true});

  const data = (await ref.get()).data();
  assert.deepEqual(data.memberIds, [owner.uid]);
  assert.deepEqual([data.travelMode, data.travelerCount], ['GROUP', 3]);
  assert.equal((await ref.collection('members').doc(traveller.uid).get()).exists, false);
  await waitForAbsent(`tripMembers/${ref.id}/${traveller.uid}`);
  await waitForAbsent(`locations/${ref.id}/${traveller.uid}`);
  assert.equal(await value(`tripMembers/${ref.id}/${owner.uid}`), true);
  assert.equal((await ref.collection('votes').doc('v1').get()).exists, true);
  assert.equal((await link.get()).get('status'), 'PENDING');
  assert.equal((await direct.get()).get('status'), 'REVOKED');
});

test('leaving again after a lost answer succeeds, also when the trip is gone', async () => {
  const {ref} = await sharedTrip();
  succeeded(await call('leaveTrip', {tripId: ref.id}, traveller));

  assert.deepEqual(succeeded(await call('leaveTrip', {tripId: ref.id}, traveller)), {left: false});
  assert.deepEqual(succeeded(await call('leaveTrip', {tripId: db.collection('trips').doc().id}, traveller)), {left: false});
});

test('the organiser cannot leave, a stranger changes nothing, and a caller must be signed in', async () => {
  const {ref} = await sharedTrip();

  failed(await call('leaveTrip', {tripId: ref.id}, owner), 'FAILED_PRECONDITION');
  assert.deepEqual(succeeded(await call('leaveTrip', {tripId: ref.id}, stranger)), {left: false});
  failed(await call('leaveTrip', {tripId: ref.id}, null), 'UNAUTHENTICATED');
  failed(await call('leaveTrip', {tripId: 'a/b'}, traveller), 'INVALID_ARGUMENT');

  assert.deepEqual((await ref.get()).get('memberIds'), [owner.uid, traveller.uid]);
});
