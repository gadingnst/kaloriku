# KaloriKu: exam rubric map

UTS Pemrograman Bergerak (IF703, UNSIA), soal 1: "an Android application with activities and intents, testing,
debugging, and using support libraries, user interaction, delightful user experience, testing user interface". The
exam sheet is `docs/references/UTS-PB-IF703.pdf`; the design the app follows is `docs/mockup/`.

KaloriKu is a calorie log: photograph a plate, and the app lists each food on it with a short description, tags,
portion, kcal and protein/carbs/fat, lets you adjust each portion in half steps, and keeps the day's total against a
daily target, with a 7-day history.

**Where the intelligence comes from (soal 2, case study: Artificial Intelligence).** Recognising the food and
estimating portion, calories and macros is done by Claude Haiku 5.5, a vision language model by Anthropic, reached
through Nougate, an OpenAI-compatible gateway on the home network (its address is `nougate.url` in `local.properties`). The app
itself does not recognise anything: it downscales the photo, sends it with a prompt asking for JSON, reads the answer
defensively, and does the portion arithmetic and the log. The numbers are the model's estimates, and the screen says
so.

## Rubric items

| Rubric item | Where (files / classes) | How |
|---|---|---|
| **Activities** | `ui/MainActivity` (Today), `ui/CaptureActivity` (photo), `ui/ResultActivity` (analysis), `ui/HistoryActivity`, `ui/DetailActivity`, `ui/SettingsActivity`; declared in `AndroidManifest.xml` | Six activities, one per screen of the mockup, with `parentActivityName` set; `BaseActivity` holds what they share (edge-to-edge, insets). |
| **Explicit intents** | `MainActivity` → Capture / Settings; `BottomNav` → History; `MealRow` → `DetailActivity.intent(context, mealId)`; `CaptureActivity` → `ResultActivity.intent(context, photoPath)`; `ResultActivity` → `MainActivity.home()` | Data passed as extras (`meal_id`, `photo`); after saving, `FLAG_ACTIVITY_CLEAR_TOP` returns to Today and drops the scan screens. |
| **Implicit intents** | `CaptureActivity.pickPhoto` (`ACTION_GET_CONTENT`, `image/*`); `DetailActivity.share` (`ACTION_SEND`, `text/plain`, through `Intent.createChooser`); `CaptureActivity.askForCamera` (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS`) | The gallery and the share target are other apps chosen by the system. The manifest's `<queries>` makes the gallery visible to the app on Android 11+. |
| **Activity Result API / permissions** | `CaptureActivity`: `registerForActivityResult(GetContent)`, `registerForActivityResult(RequestPermission)` | The camera permission is asked for only when the person taps "Aktifkan kamera"; after repeated denials the button opens the app's settings page instead. |
| **Using support libraries** | `app/build.gradle.kts` | AndroidX AppCompat, Activity, Lifecycle (`ViewModel`, `SavedStateHandle`, `repeatOnLifecycle`), RecyclerView, ConstraintLayout, Core (`NestedScrollView`, `WindowInsetsCompat`), ExifInterface; Material Components 3 (`MaterialButton`, `FloatingActionButton`, `CircularProgressIndicator`, `LinearProgressIndicator`, `ChipGroup`, `ShapeableImageView`, `Snackbar`, `MaterialAlertDialogBuilder`); Room (`data/AppDatabase`, `MealDao`, `TypeConverter` for tags); CameraX (`camera-core`, `camera2`, `lifecycle`, `view`/`PreviewView`); Coil (thumbnails and photos); OkHttp + logging interceptor; kotlinx.serialization; Kotlin coroutines/Flow; Timber; View Binding. |
| **Debugging** | `KaloriApp`, `ServiceLocator.createAnalyzer`, `Timber` calls in every screen and in `NougateAnalyzer`; `buildTypes.debug` in `app/build.gradle.kts`; `src/debug/…/demo/DemoLog`, `DemoSeedActivity` | Debug build only: Timber `DebugTree` (tag = class name), OkHttp request/response lines with the `Authorization` header redacted, StrictMode thread and VM policies (log penalty). The debug build installs beside a release build (`applicationIdSuffix .debug`, label "KaloriKu Debug") and carries a demo week of real photos and real model answers (see "Demo week" below), offered as "Isi minggu contoh (debug)" on an empty History. Read it with `adb logcat --pid=$(adb shell pidof dev.gading.kaloriku.debug)`; an excerpt is below. |
| **User interaction** | `ResultActivity` (−/+ steppers), `SettingsActivity` (nickname field, typed target, goal buttons, keyboard "done"), `DayAdapter` (tap a day to open/close it), `DetailActivity` (share, delete with confirmation), `BottomNav` (tabs + raised camera button), `CaptureActivity` (camera / gallery) | Each stepper changes one food by 0.5 portion (0 to 3) and recomputes that food's kcal and macros and the plate's totals at once; a food set to 0× is left out when saving. |
| **Delightful user experience** | `ResultActivity.render` (loading, failed, no food, result), `MainActivity` / `HistoryActivity` empty states, `CaptureActivity.showCameraOff`, `util/Format`, `res/values/strings.xml`, `res/layout/*` | Loading state shows the photo and "AI lagi ngenalin makananmu…"; a failure gives a readable reason (no network, key refused, server status, cut-off answer) with "Coba lagi" and "Foto ulang"; a photo without food says so; empty Today and History explain what to do; the ring turns orange past the target and the text says by how much; numbers in Indonesian form (1.245 kkal, 18,5 g); confidence chip and an "AI estimate" note; screen-reader descriptions for the ring, each chart bar and each stepper. Layout, colours and copy follow `docs/mockup`. |
| **Testing (unit tests)** | `app/src/test/…`: `AnalysisParserTest` (16), `NougateAnalyzerTest` (8), `PortionsTest` (8), `DaysTest` (8), `SettingsRulesTest` (10), `DaySummaryTest` (6) | 56 JVM tests: parsing the model's JSON (code fences, trailing commas, numbers as text, missing fields, bad JSON), the HTTP request and every error reply against a local `MockWebServer`, the portion math on the mockup's own plate (665 kkal, P 18,5 · K 76,5 · L 30,7 g), day totals and macro targets, the 7-day chart, Indonesian dates and numbers, the 1.000–5.000 target rule, the greeting's nickname (trimmed, at most 20 characters) and photo downscaling. |
| **Testing the user interface (Espresso)** | `app/src/sharedTest/…/ui/`: `ScanFlowTest` (9), `TodayScreenTest` (7), `HistoryScreenTest` (5), `SettingsScreenTest` (6), `DetailScreenTest` (4); support in `TestSupport.kt` | 31 Espresso tests (with Espresso-Intents) that run unchanged on the JVM (Robolectric) and on a phone. `AppRule` swaps in an in-memory Room database, a fixed clock (Friday 18 December 2026, 12.40 WIB) and `FakeAnalyzer`, so no test touches the network or the app's real data. They cover the gallery's implicit intent, loading, retry after a failure, no food, the steppers, saving, the bottom bar, the 7-day chart, settings validation, the nickname reaching the Today greeting, the debug demo week, sharing and deleting. |

## Tests and results

Run from the repository root, with `local.properties` holding `sdk.dir`, `nougate.url` and `nougate.key` (copy `local.properties.example`).

| Command | What runs | Result (2026-12-18) |
|---|---|---|
| `./gradlew testDebugUnitTest` | 52 unit tests + the 28 Espresso tests on Robolectric | 80 tests, 0 failures |
| `./gradlew connectedDebugAndroidTest` | the 28 Espresso tests on a connected phone | 28 tests, 0 failures, on a Redmi Note 10S (M2101K7BNY, Android 13 / MIUI 14) |
| `./gradlew assembleDebug` | the debug APK | `app/build/outputs/apk/debug/app-debug.apk` |

Reports: `app/build/reports/tests/testDebugUnitTest/index.html` and `app/build/reports/androidTests/connected/debug/index.html`.

Notes for running on a phone:

- Turn off the three animation scales in Developer options first (window, transition, animator). The tests pass with
  them off; an endless progress spinner keeps Espresso waiting otherwise.
- `connectedDebugAndroidTest` uninstalls the app when it finishes, which removes its log. Install the debug APK again
  afterwards.
- MIUI asks "Install via USB" for both APKs; tap Install. MIUI also replaces the system share sheet's
  `ACTION_CHOOSER` with `miui.intent.action.MIUI_CHOOSER`, which `DetailScreenTest` accepts.

To check that the tests can fail, the portion step was set to 1.0 and the target range check was removed: 5 tests
failed (3 unit, 2 Espresso) until the code was restored.

## Debugging excerpt

A photo taken with the in-app camera on the phone (pointing at a table, so the model found no food), from
`adb logcat --pid=…`:

```
D CaptureActivity$takePhoto: Photo taken: 995776 bytes
I CaptureActivity$importAndAnalyze: Photo ready: 7e5feae7-….jpg (68686 bytes)
D NougateAnalyzer$analyze: POST https://llm.example.com/v1/chat/completions model=claudecode:claude-haiku-5-5 image=68686 bytes
D OkHttp  : --> POST https://llm.example.com/v1/chat/completions (92397-byte body)
D NougateAnalyzer$analyze: HTTP 200 in 4525 ms
I NougateAnalyzer$analyze: Detected 0 items, 0 kcal
```

## How the parts connect

```
CaptureActivity ──(CameraX photo | gallery ACTION_GET_CONTENT)──> PhotoStore (EXIF rotation, ≤1024 px JPEG)
      │ explicit intent + photo path
      v
ResultActivity ── ResultViewModel ── FoodAnalyzer
      │                                 └─ NougateAnalyzer: OkHttp POST /chat/completions (image + prompt)
      │                                      └─ AnalysisParser: JSON → FoodItem(name, description, tags, portion, kcal, P/K/L)
      │ Portions: 0.5 steps, totals
      v
MealLog ── Room (meals, meal_items) ──Flow──> MainActivity (today vs target), HistoryActivity (7 days), DetailActivity
Settings (SharedPreferences): nickname for the greeting, daily target 1.000–5.000, goals Turun 1700 / Jaga 2000 / Naik 2400
```

## Screenshots

From the debug build on the Redmi Note 10S, `docs/screenshots/`:

| File | Screen |
|---|---|
| `01-hari-ini.png` | Today with the demo week loaded and the nickname "Rina": two meals, 1.093 of 2.000 kkal |
| `02-foto-makanan.png` | Capture screen before the camera permission |
| `03-menganalisis.png` | Loading state while the model works |
| `04-hasil-deteksi.png` | Result: foods with description, P/K/L chips, tags, portion and steppers |
| `05-hasil-porsi-dan-simpan.png` | Bottom of the result: AI-estimate note, "Foto ulang" and "Simpan" |
| `06-detail-makan.png` | A saved meal of the demo week (ayam geprek), with its photo and share in the top bar |
| `07-riwayat.png` | History of the demo week: two days over the target in orange, day cards with photos |
| `08-pengaturan.png` | Settings: nickname "Rina", target 2.000 with "Jaga BB" |
| `09-pengaturan-validasi.png` | Settings refusing 999 kcal |
| `10-tidak-ada-makanan.png` | A photo from the in-app camera with no food in it |

Screenshots 01, 06 and 07 show the demo week (2026-12-18); 01 and 08 were retaken after the nickname was added. The plate in screenshots 03 to 05 is "Nasi Goreng Komplit.jpg" from Wikimedia Commons (CC0, public domain), chosen
through the phone's document picker.

## Demo week

The debug build carries a week of meals so the log looks lived-in for a demo: 23 photos of Indonesian food from
Wikimedia Commons (free licences, credits in `docs/CREDITS.md`), each sent through the app's own `NougateAnalyzer`
(same prompt, same parser) to Nougate with `claudecode:claude-haiku-5-5`. The names, descriptions, tags, portions,
kcal and macros are that model output, kept in `app/src/debug/assets/demo/meals.json`; the only change is that rows the
model gave no numbers for are left out, as a person stepping them to zero portion would. Meals are placed on the last
seven days ending today (2-4 a day, plausible times); a meal of today planned later than now is moved to just before
now.

Load it on a phone (this empties the log first):

```
adb shell am start -n dev.gading.kaloriku.debug/dev.gading.kaloriku.demo.DemoSeedActivity
```

The release build has no demo photos, no `meals.json` and no `DemoSeedActivity` (`src/release/…/DemoLog` does
nothing). To make the data again: `./gradlew :app:testDebugUnitTest --tests '*DemoPhotoAnalysis*'
-PdemoPhotos=<folder of JPEGs> -PdemoOut=<file.json>` (needs the LAN and the key).

Running real photos this way found two faults the fake analyzer could not: an answer with a trailing comma was refused,
and the model added "Total" or "whole plate" rows that made a plate count twice. Both are fixed (parser and prompt). In
about 45 real calls the answer failed to parse twice more and came back clean on a retry; the app shows "Coba lagi"
for that.

## Limits

- The kcal and macro values are the model's estimates from a photo, not measurements.
- Nougate is reached over the home LAN only: the phone must be on the same Wi-Fi.
- The Nougate key is compiled into the APK through `BuildConfig`, so anyone holding the APK can extract it. It comes
  from `local.properties` (never committed); use a short-lived key for any APK that leaves the house.
- Taking a photo with CameraX was checked by hand on the phone; the automated tests do not drive the camera.
