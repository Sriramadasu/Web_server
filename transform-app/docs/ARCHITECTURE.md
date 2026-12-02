# Ascend — product & architecture (v2)

## Product
One daily rhythm for a body + skin + money transformation: **Today → Fuel → Coach → Progress → Wallet**.
Principles: *one next action at a time*, *every recommendation is applicable in one tap*, *private by default*.

## Layers
| Layer | Package | Notes |
|---|---|---|
| Data | `data/` | Single `AppData` JSON document in app-private storage (atomic write, debounced). kotlinx.serialization. Excluded from cloud backup. |
| Domain logic | `data/Logic.kt`, `data/PlanFields.kt` | Pure functions: streaks, habit completion, money ETA. `PlanFields` is the **only** way a suggestion can change the plan — a closed whitelist with safe ranges (e.g. calories 1,200–4,500). |
| Offline coach | `coach/` | `CoachEngine` turns data into ranked insights: weight trend vs the goal's weekly window, protein pace, water pace, sleep debt, skin consistency, stalled lifts, progressive overload, savings/spend pace, check-in and photo cadence. `Recipes` ranks 18 Indian high-protein recipes by calories left, protein gap, time of day and diet. Deterministic, unit-tested, no network. |
| AI coach (optional) | `ai/` | `AiCoach` uses the official Anthropic Java SDK (`claude-opus-5-5` by default; Sonnet 5.5 selectable). Each request = coach persona + a context block rebuilt from local data + chat history; the latest attached photo goes as an image block. **Structured output** (JSON schema) returns `{reply, suggestions[]}`; suggestions are validated through `PlanFields` before an Apply button is shown. Server-side refusal fallback is enabled; SDK errors map to friendly messages. |
| Photos | `ai/PhotoStore.kt` | Camera (FileProvider) or Photo Picker → EXIF-rotated, downscaled to 1568 px JPEG in `filesDir/photos`. Never in the gallery, never in exports. |
| UI | `ui/` | Jetpack Compose + Material 3. Design system in `ui/components/Glass.kt` and `ui/theme/Theme.kt`. |

## Design system
- **Aurora backdrop**: four slowly drifting radial light-fields (teal, sky, violet, amber) over a deep base; glass panels pick up the colour shifts.
- **Glass**: translucent fill, lit diagonal edge, top sheen; a `dense` variant for overlays (nav bar, rest timer).
- **Type**: Sora (display) + Manrope (UI), OFL-licensed, bundled.
- **Motion**: intro mark trace + orb spring, staggered card entrances, sliding nav indicator, shared-element recipe card → detail, segmented habit ring, chart path drawing, theme cross-fade.
- **Brand**: "Ascend" — two rising peaks with a sunrise orb, aurora-gradient stroke.

## Privacy model
- Offline by default. The INTERNET permission is used only by the AI coach, which runs **only when the user sends a message**, with their own API key (private SharedPreferences, never exported).
- What is sent then: plan summary, last 14 days of logs, check-ins, money totals, and a photo if one is attached.

## Testing
- `LogicTest`, `CoachTest`: domain and coach rules.
- `AiCoachTest`: the real SDK request path against MockWebServer — asserts the image block, JSON schema, effort, fallback, and suggestion parsing/validation.
- `ScreenshotTest` (Robolectric, native graphics): drives onboarding, logging, recipes, coach, plan editing in light and dark; writes `screenshots/`.

## Roadmap
1. Reminders (workout, water, night skin care) via WorkManager notifications.
2. Per-set weight logging → automatic progressive-overload targets.
3. Home-screen widget (today's habit ring).
4. Encrypted export; optional end-to-end-encrypted sync.
5. On-device pose/face landmarks (ML Kit) for consistent photo framing and posture feedback.
