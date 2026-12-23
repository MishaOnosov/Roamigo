// AI assistance was used for implementation support.
// Run with isolated Auth, Firestore, Realtime Database and Functions emulators. Calls the deployed
// deleteAccount callable, and runs its steps directly to stop a deletion part-way.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createHash, randomUUID} from 'node:crypto';
import {db, functionsRequire, member, rtdb, value, waitForAbsent, waitForPresent} from './trip-member-helpers.mjs';

const {Timestamp} = functionsRequire('firebase-admin/firestore');
const {getAuth} = functionsRequire('firebase-admin/auth');
const {accountDataSteps, DELETED_USER_ID} = functionsRequire('./lib/accountDeletion.js');
assert.ok(process.env.FIREBASE_AUTH_EMULATOR_HOST);
assert.ok(process.env.VOTE_FUNCTIONS_URL);

async function account() {
  const response = await fetch(`http://${process.env.FIREBASE_AUTH_EMULATOR_HOST}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=emulator`, {
    method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({returnSecureToken: true}),
  });
  assert.equal(response.status, 200, await response.clone().text());
  const data = await response.json();
  return {uid: data.localId, token: data.idToken};
}
const accounts = (count) => Promise.all(Array.from({length: count}, account));

async function deleteAccount(actor, data = {}) {
  const response = await fetch(`${process.env.VOTE_FUNCTIONS_URL}/deleteAccount`, {
    method: 'POST',
    headers: {'Content-Type': 'application/json', ...(actor ? {Authorization: `Bearer ${actor.token}`} : {})},
    body: JSON.stringify({data}),
  });
  return response.json();
}
const succeeded = (response) => assert.deepEqual(response.result, {}, JSON.stringify(response));
const failed = (response, status) => assert.equal(response.error?.status, status, JSON.stringify(response));

// The Auth emulator does not sign its tokens, so a sign-in in the past only needs another payload.
function signedInSecondsAgo(actor, seconds) {
  const [header, payload] = actor.token.split('.');
  const claims = JSON.parse(Buffer.from(payload, 'base64url'));
  claims.auth_time = Math.floor(Date.now() / 1000) - seconds;
  return {...actor, token: `${header}.${Buffer.from(JSON.stringify(claims)).toString('base64url')}.`};
}

const hasAccount = (uid) => getAuth().getUser(uid).then(() => true, (error) => {
  assert.equal(error.code, 'auth/user-not-found');
  return false;
});
const at = (day) => Timestamp.fromDate(new Date(Date.UTC(2026, 0, day)));

// members[0] organises the trip, and the others joined on the following days.
async function tripOf(members, {id = randomUUID(), joinDays} = {}) {
  const trip = db.doc(`trips/${id}`);
  const uids = members.map(({uid}) => uid);
  await trip.set({name: 'Lisbon & Porto', ownerId: uids[0], memberIds: uids,
    travelMode: uids.length > 1 ? 'GROUP' : 'SOLO', travelerCount: uids.length});
  await Promise.all(uids.map((uid, i) => member(id, uid).set(
    {userId: uid, role: i === 0 ? 'OWNER' : 'EDITOR', joinTime: at(joinDays?.[i] ?? i + 1)})));
  for (const uid of uids) await waitForPresent(`tripMembers/${id}/${uid}`);
  return trip;
}
const vote = (trip, id, creator, status, extra = {}) => trip.collection('votes').doc(id).set({
  uid: id, tripId: trip.id, question: 'Where to?', status, createdByUserId: creator.uid,
  options: [{uid: 'YES', name: 'Yes'}, {uid: 'NO', name: 'No'}], creationTime: at(1),
  closingTime: null, winningOptionId: null, ...extra});
const ballots = (trip, id) => trip.collection('votes').doc(id).collection('ballots');
const ballot = (trip, id, {uid}, optionId) =>
  ballots(trip, id).doc(uid).set({userId: uid, optionId, updatedAt: at(2)});
const photo = (trip, id, {uid}) => trip.collection('photos').doc(id)
  .set({uploadedBy: uid, takenAt: 1, image: Buffer.from([1, 2, 3])});
const activity = (trip, id, {uid}, extra = {}) => trip.collection('activities').doc(id)
  .set({name: 'Tram 28', activityType: 'ACCEPTED', createdByUserId: uid, ...extra});

// Every document of the project that still contains the user's ID, as a field or in its path.
async function tracesOf(uid) {
  const traces = [];
  async function scan(collection) {
    for (const ref of await collection.listDocuments()) {
      const data = (await ref.get()).data();
      if (ref.path.includes(uid) || JSON.stringify(data ?? {}).includes(uid)) traces.push(ref.path);
      for (const child of await ref.listCollections()) await scan(child);
    }
  }
  for (const collection of await db.listCollections()) await scan(collection);
  return traces;
}

// Everything a user can leave behind: a trip of their own, one they organise, one they joined, and
// one they were removed from.
async function fullAccount() {
  const [alex, sam, mia] = await accounts(3);
  const solo = await tripOf([alex]);
  const organised = await tripOf([alex, sam, mia]);
  const joined = await tripOf([sam, alex]);
  const former = await tripOf([mia]);
  const emailHash = createHash('sha256').update(`${alex.uid}@example.com`).digest('hex');
  const samEmailHash = createHash('sha256').update(`${sam.uid}@example.com`).digest('hex');
  await Promise.all([
    activity(solo, 'a1', alex), photo(solo, 'p1', alex), vote(solo, 'v1', alex, 'OPEN'), ballot(solo, 'v1', alex, 'YES'),
    photo(organised, 'mine', alex), photo(organised, 'theirs', sam),
    activity(organised, 'mine', alex), activity(organised, 'theirs', sam),
    organised.collection('activityChanges').doc('c1').set({activityId: 'theirs', userId: alex.uid}),
    vote(organised, 'closed', alex, 'CLOSED', {resolvedOptionId: 'YES', resolvedByUserId: alex.uid}),
    ballot(organised, 'closed', alex, 'YES'), ballot(organised, 'closed', sam, 'NO'),
    vote(organised, 'suggestion-s1', alex, 'OPEN', {suggestionId: 's1'}),
    activity(organised, 's1', alex, {activityType: 'SUGGESTION', linkedVoteId: 'suggestion-s1'}),
    ballot(organised, 'suggestion-s1', alex, 'YES'), ballot(organised, 'suggestion-s1', mia, 'YES'),
    vote(joined, 'open', sam, 'OPEN'), ballot(joined, 'open', alex, 'NO'), photo(joined, 'mine', alex),
    photo(former, 'mine', alex), vote(former, 'closed', mia, 'CLOSED'), ballot(former, 'closed', alex, 'NO'),
    rtdb.ref(`locations/${joined.id}/${alex.uid}`).set({latitude: 38.7, longitude: -9.1, updatedAt: Date.now()}),
    db.doc(`tripInvitations/link-${organised.id}`).set({tripId: organised.id, inviterUserId: alex.uid, inviteeUserId: null, status: 'PENDING'}),
    db.doc(`tripInvitations/link-${joined.id}`).set({tripId: joined.id, inviterUserId: sam.uid, inviteeUserId: null, status: 'PENDING'}),
    db.doc(`directTripInvitations/sent-${alex.uid}`).set({tripId: organised.id, inviterUserId: alex.uid, inviteeUserId: 'friend', status: 'DECLINED'}),
    db.doc(`directTripInvitations/received-${organised.id}`).set({tripId: 'other', inviterUserId: sam.uid, inviteeUserId: alex.uid, status: 'PENDING'}),
    db.doc(`users/${mia.uid}/notifications/from-alex`).set({type: 'TRIP_INVITATION_RECEIVED', inviterUserId: alex.uid, inviterName: 'Alex'}),
    db.doc(`users/${mia.uid}/notifications/from-sam`).set({type: 'TRIP_INVITATION_RECEIVED', inviterUserId: sam.uid, inviterName: 'Sam'}),
    db.doc(`users/${alex.uid}`).set({uid: alex.uid, displayName: 'Alex'}),
    db.doc(`users/${alex.uid}/notifications/n1`).set({type: 'TRIP_VOTE_CREATED', isRead: false}),
    db.doc(`users/${sam.uid}`).set({uid: sam.uid, displayName: 'Sam'}),
    db.doc(`userSearchMetadata/${alex.uid}`).set({emailHash}),
    db.doc(`userEmailLookups/${emailHash}`).set({uid: alex.uid}),
    db.doc(`userEmailLookups/${samEmailHash}`).set({uid: sam.uid}),
    db.doc(`friendships/${alex.uid}_${sam.uid}`).set({participantIds: [alex.uid, sam.uid], senderUserId: alex.uid, recipientUserId: sam.uid, status: 'ACCEPTED'}),
    db.doc(`friendships/${mia.uid}_${sam.uid}`).set({participantIds: [mia.uid, sam.uid], senderUserId: mia.uid, recipientUserId: sam.uid, status: 'ACCEPTED'}),
  ]);
  return {alex, sam, mia, solo, organised, joined, former, samEmailHash};
}

async function assertDeleted({alex, sam, mia, solo, organised, joined, former, samEmailHash}) {
  assert.equal(await hasAccount(alex.uid), false);
  assert.deepEqual(await tracesOf(alex.uid), []);
  for (const trip of [solo, organised, joined]) {
    await waitForAbsent(`tripMembers/${trip.id}/${alex.uid}`);
    assert.equal(await value(`locations/${trip.id}/${alex.uid}`), null);
  }

  // Their own trip is gone with everything in it.
  assert.equal((await solo.get()).exists, false);
  assert.deepEqual(await solo.listCollections(), []);

  // The organised trip goes to Sam, who joined before Mia, and keeps its plan.
  const trip = (await organised.get()).data();
  assert.equal(trip.ownerId, sam.uid);
  assert.deepEqual(trip.memberIds, [sam.uid, mia.uid]);
  assert.deepEqual((await member(organised.id, sam.uid).get()).data(), {userId: sam.uid, role: 'OWNER', joinTime: at(2)});
  assert.equal((await member(organised.id, mia.uid).get()).get('role'), 'EDITOR');
  assert.deepEqual((await organised.collection('photos').get()).docs.map(({id}) => id), ['theirs']);
  const activities = organised.collection('activities');
  assert.equal((await activities.doc('mine').get()).get('createdByUserId'), DELETED_USER_ID);
  assert.equal((await activities.doc('theirs').get()).get('createdByUserId'), sam.uid);

  // The finished vote keeps its two choices and its outcome.
  const closed = (await organised.collection('votes').doc('closed').get()).data();
  assert.equal(closed.createdByUserId, DELETED_USER_ID);
  assert.equal(closed.resolvedByUserId, DELETED_USER_ID);
  assert.equal(closed.resolvedOptionId, 'YES');
  const kept = (await ballots(organised, 'closed').get()).docs;
  assert.deepEqual(kept.map((doc) => doc.get('optionId')).sort(), ['NO', 'YES']);
  for (const doc of kept) assert.equal(doc.get('userId'), doc.id);

  // The open vote is Sam's to close, together with its suggestion, without the old choice.
  assert.equal((await organised.collection('votes').doc('suggestion-s1').get()).get('createdByUserId'), sam.uid);
  assert.equal((await activities.doc('s1').get()).get('createdByUserId'), sam.uid);
  assert.deepEqual((await ballots(organised, 'suggestion-s1').get()).docs.map(({id}) => id), [mia.uid]);

  assert.deepEqual((await joined.get()).get('memberIds'), [sam.uid]);
  assert.equal((await joined.get()).get('ownerId'), sam.uid);
  assert.equal((await ballots(joined, 'open').get()).size, 0);
  assert.equal((await former.get()).get('ownerId'), mia.uid);
  assert.deepEqual((await ballots(former, 'closed').get()).docs.map((doc) => doc.get('optionId')), ['NO']);

  // Nothing of the friends is touched.
  assert.equal(await hasAccount(sam.uid), true);
  assert.equal((await db.doc(`users/${sam.uid}`).get()).get('displayName'), 'Sam');
  assert.equal((await db.doc(`userEmailLookups/${samEmailHash}`).get()).get('uid'), sam.uid);
  assert.equal((await db.doc(`friendships/${mia.uid}_${sam.uid}`).get()).exists, true);
  assert.equal((await db.doc(`users/${mia.uid}/notifications/from-sam`).get()).exists, true);
  assert.equal((await db.doc(`tripInvitations/link-${joined.id}`).get()).get('status'), 'PENDING');
}

test('deleting an account removes the user everywhere and leaves their friends their trips', async () => {
  const data = await fullAccount();
  succeeded(await deleteAccount(data.alex));
  await assertDeleted(data);
});

test('a repeated call after the account is gone succeeds', async () => {
  const data = await fullAccount();
  succeeded(await deleteAccount(data.alex));
  succeeded(await deleteAccount(signedInSecondsAgo(data.alex, 6 * 60)));
  await assertDeleted(data);
});

test('two calls at once end in the same state', async () => {
  const data = await fullAccount();
  await Promise.all([deleteAccount(data.alex), deleteAccount(data.alex)]);
  succeeded(await deleteAccount(data.alex));
  await assertDeleted(data);
});

test('a deletion stopped after any step keeps the sign-in and is finished by the next call', async () => {
  for (let done = 1; done <= accountDataSteps.length; done++) {
    const data = await fullAccount();
    for (const step of accountDataSteps.slice(0, done)) await step(db, data.alex.uid);
    assert.equal(await hasAccount(data.alex.uid), true);

    succeeded(await deleteAccount(data.alex));
    await assertDeleted(data);
  }
});

// recursiveDelete can remove the trip document and leave some of its content, which can then only be
// found through the noted trip ID.
test('a retry removes what is left of a partly deleted trip', async () => {
  const [alex, exMember] = await accounts(2);
  const trip = db.doc(`trips/${randomUUID()}`);
  await photo(trip, 'p1', exMember);
  await db.doc(`accountDeletions/${alex.uid}`).set({deletedTripIds: [trip.id]});

  succeeded(await deleteAccount(alex));

  assert.deepEqual(await trip.listCollections(), []);
  assert.equal((await db.doc(`accountDeletions/${alex.uid}`).get()).exists, false);
});

test('a trip noted for deletion that someone joined meanwhile is handed over instead', async () => {
  const [alex, sam] = await accounts(2);
  const trip = await tripOf([alex, sam]);
  await db.doc(`accountDeletions/${alex.uid}`).set({deletedTripIds: [trip.id]});

  succeeded(await deleteAccount(alex));

  assert.equal((await trip.get()).get('ownerId'), sam.uid);
});

test('more documents than one batch holds are all handled', async () => {
  const [alex, sam] = await accounts(2);
  const trip = await tripOf([sam, alex]);
  const writer = db.bulkWriter();
  for (let i = 0; i < 1050; i++) {
    writer.set(trip.collection('photos').doc(`p${i}`), {uploadedBy: alex.uid});
    writer.set(db.doc(`users/${alex.uid}/notifications/n${i}`), {isRead: false});
  }
  for (let i = 0; i < 550; i++) {
    writer.set(trip.collection('activities').doc(`a${i}`), {createdByUserId: alex.uid});
    writer.set(db.collection('friendships').doc(), {participantIds: [alex.uid, `friend${i}`]});
  }
  await writer.close();

  succeeded(await deleteAccount(alex));

  assert.equal((await trip.collection('photos').count().get()).data().count, 0);
  assert.equal((await trip.collection('activities').count().get()).data().count, 550);
  assert.deepEqual(await tracesOf(alex.uid), []);
});

test('the trip goes to whoever joined first, whatever the order of the list', async () => {
  const [alex, sam, mia] = await accounts(3);
  const trip = await tripOf([alex, sam, mia], {joinDays: [1, 9, 4]});
  succeeded(await deleteAccount(alex));
  assert.equal((await trip.get()).get('ownerId'), mia.uid);
});

test('members without an account or a member document do not leave the trip without an organiser', async () => {
  const [alex, sam] = await accounts(2);
  const trip = await tripOf([alex, {uid: 'no-longer-exists'}, sam]);
  await member(trip.id, sam.uid).delete();

  succeeded(await deleteAccount(alex));

  assert.equal((await trip.get()).get('ownerId'), sam.uid);
  const promoted = (await member(trip.id, sam.uid).get()).data();
  assert.equal(promoted.role, 'OWNER');
  assert.ok(promoted.joinTime instanceof Timestamp);
});

test('a trip whose other members have no account is kept, not deleted', async () => {
  const alex = await account();
  const trip = await tripOf([alex, {uid: 'no-longer-exists'}]);
  succeeded(await deleteAccount(alex));
  assert.equal((await trip.get()).get('ownerId'), 'no-longer-exists');
});

test('two members of a trip deleting their accounts at once leave no organiser without an account', async () => {
  const [alex, sam, mia] = await accounts(3);
  const trip = await tripOf([alex, sam, mia]);
  const results = await Promise.all([deleteAccount(alex), deleteAccount(sam)]);
  results.forEach(succeeded);
  assert.equal((await trip.get()).get('ownerId'), mia.uid);
  assert.deepEqual((await trip.get()).get('memberIds'), [mia.uid]);
});

test('an old sign-in is refused and nothing changes', async () => {
  const data = await fullAccount();
  const before = await tracesOf(data.alex.uid);

  failed(await deleteAccount(signedInSecondsAgo(data.alex, 6 * 60)), 'FAILED_PRECONDITION');

  assert.equal(await hasAccount(data.alex.uid), true);
  assert.deepEqual(await tracesOf(data.alex.uid), before);
  succeeded(await deleteAccount(signedInSecondsAgo(data.alex, 60)));
});

test('a signed-out caller is refused', async () => {
  failed(await deleteAccount(null), 'UNAUTHENTICATED');
});

test('a user ID in the request is ignored', async () => {
  const [alex, sam] = await accounts(2);
  await db.doc(`users/${sam.uid}`).set({uid: sam.uid, displayName: 'Sam'});

  succeeded(await deleteAccount(alex, {userId: sam.uid, uid: sam.uid}));

  assert.equal(await hasAccount(alex.uid), false);
  assert.equal(await hasAccount(sam.uid), true);
  assert.equal((await db.doc(`users/${sam.uid}`).get()).exists, true);
});
