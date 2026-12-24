<!-- AI assistance was used for implementation support. -->
# Security

What Roamigo protects, who might attack it, what stops them and which risks are still open. How the
rules and functions work is in [architecture.md](architecture.md).

## What is protected

- Where people are while they share their location.
- Trip photos, which can carry coordinates.
- Who is on which trip, where it goes and when.
- Each account's name, picture and email address.

## Who might attack

- A signed-in person who is not a member of a trip, using a modified app or their own script.
- A member or former member who tries to do more than they are allowed.
- Another app on the same phone.
- Someone who gets hold of an invitation link.
- A compromised dependency or CI action.

## Defences

| Threat | Defence |
| --- | --- |
| Reading or changing someone else's trip | Firestore and Realtime Database rules deny by default and check membership |
| Joining without an invitation | Only Cloud Functions add members; invitation tokens are never readable by clients and expire after seven days |
| Storing oversized text that others download | Length limits in the rules, tested in `tests/firestore/text-limits.test.mjs` |
| Trip data copied off the phone by backup or device transfer | Backups are off and every storage area is excluded |
| Known flaws in server packages | Updated with `npm audit fix`; Dependabot proposes weekly updates, and no CI step audits |
| A CI action changed under a version tag | Actions are pinned to commits |
| Secrets committed by mistake | GitHub secret scanning with push protection |

## Open risks

- **No App Check.** Anyone who can sign in can call the backend from outside the app. Turning it on
  needs the Firebase project's owners to register the app.
- **Invitation links use `roamigo://`.** Another app can claim the scheme and receive a token. Fixing
  this needs verified `https` links, and so a domain.
- **Accounts can be looked up.** A signed-in user can list profiles, twenty per query, and check
  whether an email address has an account. Friend search depends on it. A rate-limited search
  function would replace it.
- **Dependabot pull requests are likely to fail CI**, because they get no Actions secrets and have no
  prioritised issue.
- **Moderate advisories** remain in packages that `firebase-admin` and `firebase-functions-test`
  depend on. `npm audit fix` cannot
  resolve them without a breaking change, and whether the functions reach that code has not been
  checked.

## Checking a change

Run the rule tests against the emulators (see [testing.md](testing.md)) after changing rules or
functions. A new field that a client can write needs a type check, a size limit and a test that the
limit is refused. Data from an intent is never trusted, including anything restored from saved state.
