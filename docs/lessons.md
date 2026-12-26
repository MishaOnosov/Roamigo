# Lessons

One line per mistake that happened, and what now prevents it. Turn a line into a test or hook when you can.

- Two agents declared the same shared text name. It built, then crashed the screen. Prevented by `SharedStringsTest`.
- A failed build looked like a pass because the command ended with `echo`. End check commands with `exit $rc` and read the output.
- A library update moved other locked versions and needed a newer Kotlin. Compare the lockfile and compile for iOS before building on a new dependency.
- `.firebaserc` defaults to the team's live project. Every Firebase command names its project with `--project`.
- A native iOS view inside Compose with no size draws nothing, and every check still passed. Give it a size and look at it; `.maestro/ios-map.yaml` opens the screen.
