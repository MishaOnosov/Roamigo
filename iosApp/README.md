# iOS trial

One screen, "Where to next?", written in Compose Multiplatform in `shared/` and shown by this app.
It uses sample cities. Sign-in, maps and live data are not part of the trial, and the Android app
still has its own copy of the screen.

Open `iosApp.xcodeproj` in Xcode 27, pick an iPhone simulator and press Run. Xcode builds the Kotlin
code first, which needs Java. To run the shared tests:

```sh
./gradlew :shared:iosSimulatorArm64Test
```

For your own iPhone, pick a team under the target's Signing tab. A free Apple ID works for seven days.
