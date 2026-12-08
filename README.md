# SYSTEM DOWN: IT Crisis Simulator

A native Kotlin game. You're the IT operator for a 90-second shift. Resolve support tickets before their deadlines and finish with at least 70% system health. If health reaches zero, the shift ends immediately.

## Open and run
1. Extract the ZIP. In Android Studio, open the `SystemDown` folder that contains `settings.gradle.kts`.
2. Sync using the included Gradle wrapper (8.9). Use a compatible Gradle JDK such as JDK 17 or 21. Install Android SDK Platform 35 if prompted. First sync may need internet access for Gradle and AndroidX.
3. Select an Android emulator or device (Android 7.0 / API 24 or later). Run the `app` configuration.

## Play
- Enter a callsign and start a shift. Tap a failing device on the network map or tap **Resolve** on its ticket.
- Choose the repair that matches the issue. Quick repairs and streaks earn more points; wrong repairs and missed deadlines hurt system health.
- Pause/Resume is in the top bar. Time also pauses when choosing a repair or when the app leaves the foreground.
- Results show score, integrity, resolved and missed tickets, and personal best. Use **Play again** to immediately start a fresh shift or **Share performance** to open Android's share sheet.
- Long-press **SYSTEM DOWN** during a shift for a one-time admin override. Assisted scores do not set personal bests.

## Course concepts
- `MainActivity`: mission menu and command-center HUD, rotation state, timer, repair dialogs, and replay.
- `ResultsActivity` + `DebriefFragment`: a second Activity receives the score and shift stats using Intent extras. The Fragment owns the report, score-sharing action, and replay button.
- `GameEngine`: Kotlin device list, active tickets, deadlines, health, streaks, and win/loss rules.
- `NetworkView`: Canvas-rendered network map, animated traffic/failures, and tap hit testing.
- `Ui`: shared native views and independent scrolling panels in landscape.
- Personal best is stored in Android `SharedPreferences`.

## Rubric evidence
1. Replay starts a new shift without closing the app.
2. Rotation preserves the countdown, score, health, and tickets. Landscape puts the map and controls side by side.
3. The results screen receives shift data; Play again returns a result to the game.
4. The Kotlin device list supplies the changing support-ticket queue.
5. A typed callsign appears during gameplay and in the report and share text.
6. Long-press discovers the one-time health override.
7. The game app bar has a working Pause/Resume button.
8. Share performance uses an implicit Android SEND intent.
12. The custom map overrides both onDraw and onTouchEvent.
13. Canvas shapes and colors render the command-center network.
14. Network traffic and outage signals animate.
15. AnimatorSet coordinates the title reveal and the score pulse.
16. A correct repair triggers a score pulse; repair feedback fades in.
17. A custom vector launcher icon is included.
18. The score, health, countdown, wave, and ticket deadlines update during play.

No camera or second-language feature is claimed. Standard ticket controls offer an alternative to map taps, but full TalkBack equivalence is not claimed.

## Reproduce emulator checks
`tests/EngineSmoke.kt` is the standalone rules smoke test. On an unlocked, disposable Android emulator in portrait, you can run the actual app checks using the separate QA package (no production data is touched):

```
gradlew.bat -Pqa :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w com.kadan.systemdown.qa.test/com.kadan.systemdown.ShiftQaRunner
```

The instrumentation run plays two shifts and takes several minutes. Normal Android Studio Run uses the production application ID, without `-Pqa`.

