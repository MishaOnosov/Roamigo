// AI assistance was used for implementation support.
// Run with: firebase emulators:exec --only firestore --project demo-roamigo 'node --test tests/firestore/text-limits.test.mjs'
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';

const project = 'demo-roamigo';
const host = process.env.FIRESTORE_EMULATOR_HOST;
assert.ok(host, 'Run this suite through the Firestore emulator');
const root = `projects/${project}/databases/(default)/documents`;
const str = stringValue => ({ stringValue });
const list = values => ({ arrayValue: { values } });
const user = 'writer';
const text = length => 'x'.repeat(length);

// Unsigned emulator-only ID tokens; never sent to a production Firebase endpoint.
function token(uid) {
  const encode = value => Buffer.from(JSON.stringify(value)).toString('base64url');
  const now = Math.floor(Date.now() / 1000);
  return `${encode({ alg: 'none', typ: 'JWT' })}.${encode({ sub: uid, user_id: uid, aud: project, iss: `https://securetoken.google.com/${project}`, iat: now, exp: now + 3600, firebase: { sign_in_provider: 'custom', identities: {} } })}.`;
}
const unique = prefix => `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2)}`;

async function commit(path, fields, auth, transforms = []) {
  const response = await fetch(`http://${host}/v1/${root}:commit`, {
    method: 'POST', headers: { Authorization: `Bearer ${auth}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ writes: [{ update: { name: `${root}/${path}`, fields },
      updateTransforms: transforms, currentDocument: { exists: false } }] }),
  });
  return response.status;
}

function createTrip(name, description = { nullValue: null }) {
  const destination = { mapValue: { fields: { name: str('Paris'), latitude: { doubleValue: 48.8 }, longitude: { doubleValue: 2.3 } } } };
  return commit(`trips/${unique('limits')}`, {
    name: str(name), description,
    destinations: list([destination]),
    startDate: { timestampValue: '2030-01-01T00:00:00Z' }, endDate: { timestampValue: '2030-01-05T00:00:00Z' },
    flexibleDates: { booleanValue: false }, travelMode: str('SOLO'), travelerCount: { integerValue: '1' },
    ownerId: str(user), memberIds: list([str(user)]), status: str('PLANNED'),
  }, token(user), [{ fieldPath: 'createdAt', setToServerValue: 'REQUEST_TIME' }]);
}

async function createVote(question, optionName = 'Yes', optionId = 'a') {
  const tripId = unique('votes');
  assert.equal(await commit(`trips/${tripId}`, { memberIds: list([str(user)]) }, 'owner'), 200);
  const option = (uid, name) => ({ mapValue: { fields: { uid: str(uid), name: str(name) } } });
  return commit(`trips/${tripId}/votes/vote`, {
    uid: str('vote'), tripId: str(tripId), question: str(question), createdByUserId: str(user),
    status: str('OPEN'), creationTime: { timestampValue: '2030-01-01T00:00:00Z' },
    closingTime: { nullValue: null }, winningOptionId: { nullValue: null },
    options: list([option(optionId, optionName), option('b', 'No')]),
  }, token(user));
}

test('a trip name and description are limited in length', async () => {
  assert.equal(await createTrip(text(2600), str(text(2000))), 200, 'at the limits');
  assert.equal(await createTrip(text(2601)), 403, 'name too long');
  assert.equal(await createTrip('Trip', str(text(2001))), 403, 'description too long');
});

test('a vote question and its options are limited in length', async () => {
  assert.equal(await createVote(text(500), text(256), text(128)), 200, 'at the limits');
  assert.equal(await createVote(text(501)), 403, 'question too long');
  assert.equal(await createVote('Dinner?', text(257)), 403, 'option too long');
  assert.equal(await createVote('Dinner?', 'Yes', text(129)), 403, 'option id too long');
});

function createFriendRequest(requestId) {
  const recipient = unique('friend');
  const [first, second] = [user, recipient].map(id => createHash('sha256').update(id).digest('hex')).sort();
  return commit(`friendships/${first}_${second}`, {
    requestId: str(requestId), senderUserId: str(user), recipientUserId: str(recipient),
    participantIds: list([str(user), str(recipient)]), status: str('PENDING'),
    respondedAt: { nullValue: null },
  }, token(user), [{ fieldPath: 'createdAt', setToServerValue: 'REQUEST_TIME' }]);
}

test('a friend request id is limited in length', async () => {
  assert.equal(await createFriendRequest(text(128)), 200, 'at the limit');
  assert.equal(await createFriendRequest(text(129)), 403, 'too long');
});
