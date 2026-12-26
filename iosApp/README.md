# iOS trial

The screens shared with the Android app, written in Compose Multiplatform in `shared/` and shown by
this app over sample data kept in memory. It starts at sign-in, which is a demo because Google sign-in
is not on iOS yet, then explains the permissions and opens Trips home. The new-trip button opens a
trial of "Where to next?" with sample cities. Screens that are not shared yet show a placeholder; maps
and live data are not part of the trial.

Open `iosApp.xcodeproj` in Xcode 27, pick an iPhone simulator and press Run. Xcode builds the Kotlin
code first, which needs Java. To run the shared tests:

```sh
./gradlew :shared:iosSimulatorArm64Test
```

For your own iPhone, pick a team under the target's Signing tab. A free Apple ID works for seven days.
