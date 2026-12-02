# Ascend — personal transformation tracker (Android)

**Install:** `release/Ascend-2.0.apk` (Android 8+). It updates v1 ("Transform") in place and keeps your data — same package and signing key.

Glass/aurora UI with light and dark themes, an offline coach, Indian high-protein recipes, a private progress-photo vault, and an optional Claude-powered AI coach that can read your face/body photos and propose plan changes you apply in one tap.

- **Today** – greeting, segmented habit ring with the next action, coach insights carousel, dumbbell PPL workout with auto rest timer, nutrition, skin AM/PM, water, sleep, tip of the day.
- **Fuel** – calorie/protein rings, "suggested for you now" recipes (fit your calories left, protein gap, time and diet), recipe library with detail view, meal log.
- **Coach** – Insights (one-tap plan changes) + tips library · Ask AI (chat with your data; attach photos) · Photos (camera/gallery vault, before/after slider, "Analyse with AI").
- **Progress** – streaks, consistency heatmap, weekly check-in (weight, waist, 3 lifts), charts.
- **Wallet** – ₹4.5 L emergency fund at ₹15,000/month, spending log with budget and categories.
- **You & your plan** (avatar on Today) – profile, goal, diet, targets, schedule, workouts, skin steps, quick meals, money, theme, AI settings, backup.

**AI coach:** add your own Anthropic API key in Coach → Ask AI. Nothing is sent unless you send a message. See `docs/ARCHITECTURE.md`.

## Build
JDK 17+, Android SDK platform 35. `./gradlew assembleRelease` (signing from `keystore.properties`, not committed).
Tests: `./gradlew testDebugUnitTest` — 22 tests incl. Robolectric UI tests that write `screenshots/`.
