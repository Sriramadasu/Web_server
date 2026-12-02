# Transform — personal transformation tracker (Android)

Install: copy `release/Transform-1.0.apk` to your phone, open it, allow "install unknown apps" for your file manager/browser.

All data lives in one JSON file in the app's private storage. The app has **no internet permission** and is excluded from cloud backup. Use *Plan → Your data → Export* to save a backup file before changing phones.

## Screens
- **Today** – week strip, 5 daily habits, the day's dumbbell workout (tap set bubbles to tick; rest timer starts automatically, ±15 s / skip, vibrates when done; swap the workout for the day), nutrition rings, morning/night skin care, water glasses, sleep.
- **Meals** – log meals against 2,150 kcal / 125 g protein, quick-add templates.
- **Progress** – perfect-day + per-habit streaks, 17-week consistency heatmap, weekly check-in (weight, waist, 3 lifts) with animated charts.
- **Money** – ₹4.5 L emergency fund at ₹15,000/month (progress, ETA), monthly target, deposits; spending log with budget and category breakdown.
- **Plan** – edit everything: profile, targets, weekly schedule, workouts/exercises (sets, reps, rest, notes, order), skin-care steps, quick meals, check-in lifts, money targets, categories, theme (System/Light/Dark), backup export/import.

Default programme: Push A / Pull A / Legs A / Push B / Pull B / Legs B, Monday–Saturday, Sunday rest (home dumbbells).

## Build
Needs JDK 17+ and the Android SDK (platform 35). `./gradlew assembleRelease`.
Release signing reads `keystore.properties` (not committed); without it the release is signed with the debug key.
Tests: `./gradlew testDebugUnitTest` — logic tests plus Robolectric UI tests that drive the app and write screenshots to `screenshots/`.
