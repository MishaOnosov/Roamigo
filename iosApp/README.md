# iOS trial

The screens shared with the Android app, written in Compose Multiplatform in `shared/` and shown by
this app over sample data kept in memory. It starts at sign-in, which is a demo because Google sign-in
is not on iOS yet, then explains the permissions and opens Trips home. The new-trip button opens a
trial of "Where to next?" with sample cities. Screens that are not shared yet show a placeholder; live
data is not part of the trial.

The maps are Apple's, and place search uses Apple's too, so neither needs a key. Photos taken or
picked are kept on the iPhone only, and sharing a location shows it on your own map only: nothing is
sent anywhere until the app talks to a server. The camera needs a real iPhone; the simulator has
none.

Open `iosApp.xcodeproj` in Xcode 27, pick an iPhone simulator and press Run. Xcode builds the Kotlin
code first, which needs Java. To run the shared tests:

```sh
./gradlew :shared:iosSimulatorArm64Test
```

For your own iPhone, pick a team under the target's Signing tab. A free Apple ID works for seven days.
