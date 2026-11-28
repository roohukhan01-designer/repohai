# LUDO NIGHT (BY ROOHU) - offline build

Open this folder in Android Studio (Koala+ / JDK 17), let Gradle sync, then Run or Build > Build APK.
Modes: Quick Play (vs CPU), Pass & Play (2-4), Vs Computer (Easy/Medium/Hard). Online is intentionally not included.

- `engine/` pure Kotlin rules engine + AI (unit tests in app/src/test)
- UI is Jetpack Compose; board is drawn on a Canvas; sounds are synthesized (no audio assets)
- Portrait only. Change `applicationId` in app/build.gradle.kts if you need to keep an existing ID.
