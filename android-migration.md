# Plan: Android from Flutter to Kotlin + Jetpack Compose (Material 3)

Status: in progress on branch `android/native`. Written 2026-12-04.

Progress:
- 2026-12-04: Phase 0 done except the install-over-Flutter check. Phase 1 step 1 (database)
  done: 6 JVM tests and 4 on-device tests (Android 17 emulator) pass against the Flutter
  fixtures. Toolchain: AGP 9.5.3, Gradle 9.9.3, Kotlin 2.3.20, compileSdk 37.2 (required by
  current AndroidX), targetSdk 36 (same as Flutter), minSdk 24, JDK 21 for Gradle.
- Found while doing it: Android's default SQLite corruption handler deletes the database
  file; the opener replaces it (as sqflite does). Confirmed on a device that Flutter keeps
  `files/patterns.db` in rollback-journal mode, prefs in
  `shared_prefs/FlutterSharedPreferences.xml`, and notification state in
  `shared_prefs/notification_plugin_cache.xml`.
- 2026-12-05: **Phase 0 checkpoint passed.** On a clean emulator (`PatternsUpgradeTest`,
  Android 17), Flutter 1.10.4+67 wrote real data through its own code (debug demo seed:
  34 journal entries, 30 OCD events, 15 ERP sessions, 11 delay sessions and more). The
  native debug build (versionCode 100) installed over it as an update, opened the database
  and showed the right counts; a full SQL dump before and after was identical and
  `FlutterSharedPreferences.xml` was unchanged. Rollback drill: the Flutter build installed
  back over native (`adb install -d`) and opened everything, data still identical.
- CI (`.github/workflows/android-native.yml`) passes, including the opener tests on API 24
  (minSdk) and API 35 emulators.
- Flutter's string lists in prefs are stored as the base64 list prefix + `!` + a JSON array
  (seen on device); Phase 1 step 2 must read that form.
- 2026-12-05: **Phase 1 step 2 (preferences) done.** `core/data/prefs`: `FlutterPreferenceCodec`
  (pure Kotlin) and `FlutterPreferences` (Android wrapper) read and write
  `FlutterSharedPreferences.xml` in Flutter's own format: `flutter.` prefix, Long ints,
  prefixed doubles, JSON lists (current) and Java-serialized lists (older installs, read
  only), same class allow-list as the plugin. Tested against a prefs file Flutter 1.10.4
  wrote on Android 17: 7 JVM tests (re-encoded lists match Flutter's stored strings byte for
  byte) and 3 device tests. Still to do when settings screens exist: native writes a setting,
  then a Flutter rollback build reads it.
- 2026-12-05: **Phase 1 step 3 (dates and journal text) done.** `core/data/codec`, ported
  from the Swift codecs and checked against the same Dart-made fixtures:
  - `DartDateTime` / `DartTimestamp`: Dart's `DateTime.parse` grammar and
    `toIso8601String()` output. Local values stay wall-clock, so results don't depend on the
    machine's zone (checked in UTC, Kolkata, Los Angeles and Chatham). Stored text is kept
    as-is unless a value changes. Core library desugaring is on for `java.time` on API 24-25.
  - `JournalContent` / `RichDocument` / `DartJson`: Quill Delta in `journal.content`, with
    Flutter's fallbacks (non-Delta text is legacy plain text), Dart's `jsonEncode` output and
    `trim()`. Unknown attributes (headers, links, embeds) survive an edit.
  - 12 JVM tests: all 29 date cases, all 19 journal cases re-save byte for byte as Flutter
    does, and every rich journal row in the v4/v9/v10 databases re-saves unchanged.
- 2026-12-05: **Phase 1 step 1, repositories, done.** `PatternsRepository` ports every
  `DbHelper` method (and the journal/program notifier logic) with Flutter's SQL copied
  as written, so even tied rows come back in the same order. Lists are Flows that update
  after writes. Row types (`OcdEntry`, `DelaySession`, ...) are generated from the frozen
  schema: every column nullable, date columns as `DartTimestamp`, enums and `== 1` flags
  through typed accessors (`RecordTypes.kt`). 10 JVM tests against the v1/v4/v9/v10
  databases, including: rewriting unchanged rows leaves the file byte for byte, journal
  saves keep `created_at`, ladders number their steps, `clearAll` keeps `user_version`.
- 2026-12-05: **Phase 1 steps 5 and 6 (materials, backups) done.**
  - `MaterialFileStore`: `filesDir/materials` (Flutter's folder), plain-file-name rule,
    staged restore with the same commit marker and crash recovery, recording sweep.
  - `BackupValidator` / `BackupCodec`: Flutter's JSON and zip formats, limits and messages.
    All 1,435 Flutter validation cases match, message for message. Restoring Flutter's
    `v10-backup.json`/`.zip` and exporting again gives Flutter's own export byte for byte, on
    the JVM and on an Android 17 device. Native bundles restore into a clean install; a
    failed restore leaves rows and media as they were; open lists refresh after a restore.
  - Android 14+ refuses zip entries containing `..` while opening the file, so such a backup
    fails with "Backup is not a valid archive" instead of Flutter's "Invalid material file
    name in backup". Both refuse it and write nothing.
- 2026-12-05: **Phase 1 step 2 finished (every preference key).** `AppPreferences`: every key
  Flutter stores, with Flutter's types, defaults and `initAppPreferences()` launch migrations
  (same "established install" rule). On the prefs file Flutter 1.10.4 wrote, the migrations
  change nothing. 6 device tests.
- 2026-12-05: **Phase 1 step 7 (strings) done, differently from the plan.** Not converted to
  `strings.xml`: 53 messages use ICU `select` (some nested), which resources can't express.
  Like iOS, the app reads Flutter's ARB files at runtime (`StringTable`, `IcuMessage`, a port
  of gen_l10n + intl's plural logic). Gradle copies only `lib/l10n/*.arb` into assets, so the
  ARB files stay the one source of text. All 14,280 Flutter-rendered cases in `l10n.json`
  match in all 6 languages. `locales_config.xml` (same 6 locales as Flutter; non-Brazilian
  Portuguese is deliberately not mapped to pt-BR) and `android:localeConfig` added.
- 2026-12-05: **Native fixes the French/Portuguese zero plural; Flutter and iOS keep it.**
  `=0`/`=1`/`=2` match exactly, as in standard ICU, so zero falls through to `other`
  ("0 entrées de journal"). The ARB files are unchanged. The l10n test checks two things: a
  Flutter-rules mode still reproduces all 14,280 cases, and the app's output differs only at
  zero in fr/pt-BR, in 23 messages (the 22 listed below plus `exportEntrySummary`).
- 2026-12-05: **Phase 1 checkpoint passed: Flutter writes, native edits, Flutter reads.**
  - `android-native/scripts/compat-check.sh` (like the iOS one): Flutter regenerates the
    fixtures, native edits Flutter's v10 database through `PatternsRepository` and writes
    `apple/Fixtures/android-out/`, then `test/native_android_fixtures_test.dart` reads it with
    Flutter's code. The native edits touch every table: an edited Flutter journal entry,
    rich and plain entries, OCD update/delete/insert, an ERP archive, a ladder with steps, a
    program task, and a material file. Flutter opens the database, every getter parses, its
    export equals native's, it keeps writing, and it restores native's backup zip with media.
  - On the emulator, over a real Flutter 1.10.4 install: native debug installed on top,
    `RoundTripOnDeviceTest` (only runs with `-e roundTrip true`) wrote a rich journal entry,
    an OCD entry, German, light mode and a 07:45 reminder in place. Flutter reinstalled with
    `adb install -r -d` opened in German and light mode, showed the entry with its bold text,
    and logged no errors.
- **Phase 1 is finished.** Next is Phase 2.
- 2026-12-05: **Look decided: the Material 3 concept** (a design board kept offline, light and
  dark), not Flutter's look. Roboto (system font), the concept's palette mapped onto M3
  roles, its stroke icons as vector drawables, a standard M3 navigation bar. Flutter's fonts
  are not bundled. Phase 3 screens follow the concept where it has a screen, and Flutter's
  content and flows everywhere else.
- 2026-12-05: **Phase 2 (app shell and platform services) done; checkpoint passed.**
  - Shell: `NavigationSuiteScaffold` (bar, rail or drawer by width), tab saved in
    `mobileSelectedTab` with Flutter's journal/insights events; first run and What's New
    route as in Flutter, with Phase 3 placeholders for those screens and the tabs. The
    analytics consent dialog uses Flutter's rules.
  - Edge-to-edge, predictive back (`enableOnBackInvokedCallback`), light/dark windows.
  - App lock: `BiometricPrompt` (biometrics or device PIN), the same lifecycle rules as
    Flutter's `_PrivacyScreen` (cover when not in front, re-lock after a real backgrounding,
    no re-prompt loop, fails closed). Rotation doesn't re-lock; a new process starts locked.
    The app-switcher snapshot is turned off on Android 13+, because the cover can't draw in
    time; Flutter's version doesn't reliably hide it either.
  - Language: the activity runs in the effective locale (`appLanguage`, else the device or
    per-app language), so ARB text, dates and Material labels agree; App Bundle language
    splits are off for that reason.
  - Notifications: AlarmManager with Flutter's IDs (1001, 1002) and channels, inexact like
    Flutter, own boot/update/time-change receiver. Flutter's alarms survive the update, so
    native cancels them (`cancelFlutterAlarms`, also on `MY_PACKAGE_REPLACED`).
  - Startup: Flutter's `main()` order: preference migrations, telemetry session and
    retention, first_open, scratch sweep, review counters, reminder re-arm, release note.
  - Analytics: `Telemetry` (local `tel_*` log, byte-identical lines), `UsageAnalytics`
    (same queue keys, payload, batching, consent rules, `platform: android`; release builds
    only), `AppEvents`, `ReviewSessions`.
  - Checkpoint on the emulator, over Flutter 1.10.4 with data: native opened in German,
    light mode, on the Journal tab; the 07:45 reminder was re-armed before first launch;
    App Lock asked for the PIN, re-locked after backgrounding. Dark mode and tablet rail
    checked. Rolling back to Flutter: clean start, Flutter re-arms its own reminder.
  - Release build signed with the Flutter upload certificate (SHA-256 89:98:99:85…), after
    fixing the keystore path (it is resolved from `android/app`, like Flutter).
  - Device tests no longer uninstall the app afterwards
    (`android.injected.androidTest.leaveApksInstalledAfterRun`): on the upgrade-test
    emulator the uninstall had deleted the seeded install (restored from a snapshot).
  - Not done yet: the practice timer notifications (2001, 2002) come with their screens in
    Phase 3, and so does the demo seed (debug only).
- 2026-12-05: **Phase 3 started. Step 1 (first run and onboarding) done.**
  - Navigation 3 (`navigation3` 1.2.2): a saved back stack above the tabs (`ui/nav/`), so
    rotation, a language change or process death keep the open screen. Predictive back
    comes with it.
  - Welcome (the concept's layout and art, Flutter's copy), "What would help right now?",
    the first-activity result screen with the reminder ask (time picker, then the
    notification permission, then Flutter's IDs and keys), What's New, and the import path
    (lands on Settings). Same preference keys and telemetry events as Flutter, checked on
    the emulator, plus 200% text, landscape and German/dark.
  - The four first-run activities open a stand-in until their screens are ported (delay,
    OCD event, ERP, Y-BOCS); debug builds can finish it to reach the result screen.
  - Startup now also cancels the daily reminder when it is off (Flutter only schedules).
  - Next: the Journal (step 2).
- 2026-12-06: **Debug funnel screen and demo seed ported (debug builds only).**
  - `Telemetry.counters()`, `recentEvents()` and `reset()` as in Dart; `DebugFunnelScreen`
    reads the counters and log Flutter already wrote. Until Settings is ported it opens from
    the tab stand-ins and the Settings stand-in; it moves to Settings' Debug section then.
  - `DemoSeed` ports `DemoSeedService`: same rows and counts, written at launch only when
    `debugSeedEnabled` is on and the data tables are empty. Days are calendar days
    (Dart subtracts 24-hour durations).
  - `AppContainer.repository`: one `PatternsRepository` for the screens, once the
    database is open.
- 2026-12-06: **Phase 3 step 2: Journal.**
  - `RichTextModel` edits the Quill Delta directly (bold, italic, bullets), keeping unknown
    attributes and embeds; `RichEditText` draws it in an `EditText`. Return on an empty
    bullet ends the list, as in Quill. 10 unit tests cover round trips and typing.
  - Journal list: search, date picker (today and earlier), 10-day strip, today's entry card,
    rich previews; a long press clears a day. Back closes the search first.
  - Editor: autosaves 2 s after typing stops, when the app goes to the background and when
    the screen closes (as on iOS; Flutter mobile only saves on Save). Save shows the quiet
    completion sheet, then returns to Today. Counts and usage events match Flutter.
  - Checked on the emulator: the stored Delta matches Flutter's format; rotation keeps the
    draft; German, dark mode and 200% text. The emulator's data was restored afterwards.
  - Fixes on the way: the analytics consent prompt is decided once per launch (it appeared
    on returning to Today after the first save); tab labels are capped like Flutter's
    (10.5sp up to 150%) so all five fit at 200% text.
  - Today is not part of this step: `TodayScreen` lives in `journal_screen.dart` but needs
    the analytics service (score, next step), so it is ported after Insights.
- 2026-12-06: **Phase 3 step 3: OCD tracker.**
  - Track tab: All / Obsessions / Compulsions (chips that scroll above 130% text), the
    "Pause an urge" card, and events newest first with type, time, distress and response.
    A row opens the event; its menu (and a TalkBack action) deletes it after confirming.
  - Event screen for new and existing events, in the concept's style: type, three fields,
    distress 0 to 10, Save. Rows are stored as Flutter stores them; an update keeps the
    original time. Saving counts toward the review prompt only, as in Flutter.
  - First run: "Write something down" now opens this screen (an obsession) and goes on to
    the result screen. "Pause an urge" opens a stand-in until the compulsion delay is ported.
  - Checked on the emulator: add, edit, delete, rotation, German and 200% text, and the
    first-run path; the emulator's data was restored afterwards.
- 2026-12-06: **Phase 3 step 4: Insights and Today.**
  - `AnalyticsService` is ported to `core/data` as `RecoveryInsights` (by way of the iOS
    port), with Flutter's formulas and rounding so the score doesn't change with the update;
    12 unit tests from the iOS suite. The repository gives one combined `activitySnapshot()`.
  - Insights: range menu (7, 30, 90 days, a year), Overview / Obsessions / Compulsions /
    ERP, and the cards in Flutter's order: practice score (or calm counts), mood, Y-BOCS,
    urge and ERP tiles, consistency, themes, practice activity (a teaser without Pro).
    Charts are drawn with Canvas; no chart library. Two columns at 840dp and wider.
  - Today: the first-run layout before any activity; after that the score ring, next step,
    the Pro card (hide for 7 days), continue practice, four quick actions and the daily
    check-in. Layout from the concept, content and order from Flutter.
  - Stand-ins until their steps: the self-check, ERP practice, exposure hierarchy,
    reflection and the paywall. Not yet: the report export button (done in step 5), the
    20-second "linger" review request (Phase 4), the tab tour.
  - Checked on the emulator: real data in German and dark mode, an empty install in English
    and light mode, 200% text. Long German tab labels switch to scrolling chips. The
    emulator's data was restored afterwards.
- 2026-12-07: **Phase 3 step 5: Settings, backup and the PDF report.**
  - Settings: every Flutter section and row in the concept's layout, with Flutter's text and
    messages: appearance, language (the activity restarts in the new language), calm
    insights, backup export, report, import, daily reminder and its time, privacy sheet,
    usage analytics, app lock (device authentication before turning it on), wipe, Pro rows,
    help, rate, feedback, version, and the debug-only Funnel link. First run's "Import
    existing data" now lands here.
  - Backup: export saves `patterns_backup.zip` through the system save screen; import takes
    a ZIP or JSON backup, shows the counts (Pro tool tables summed, as in Flutter) and
    replaces the data only after a destructive confirmation. Uses the existing `BackupCodec`.
  - Wipe: all rows, materials, recording scratch and every `flutter.` preference, then the
    reminder alarm is cancelled and the lock cleared, as in Flutter.
  - Report: `ReportRange` / `ReportFilter` / `ReportData` in `core/data` (3 unit tests), the
    export sheet (range chips, custom start and end, section switches, entry count) from
    Settings and from a new button on the Insights header, and `ReportPdf`, drawn with
    Android's `PdfDocument`: same sections, order, sizes and greys as Flutter, US Letter,
    48-point margins, long entries continue onto the next page. System fonts instead of the
    bundled Manrope, which also covers Japanese.
  - Until Phase 4: "Unlock Pro" and "Restore purchases" open the paywall stand-in. "Redeem a
    code" opens Google Play's redeem page, as Flutter does. "Replay the app tour" resets the
    flag; the tour itself isn't ported yet.
  - Checked on the emulator: report saved and read back (8 pages, German), export, wipe and
    import round trip with byte-identical data, the reminder with the permission prompt and
    alarm, the language change, 200% text. The emulator's data, permission and Downloads
    were restored afterwards.
  - Same as Flutter, noted for later: after a wipe, any setting saved before the next launch
    makes the launch migration treat the install as established (dark, English).
- 2026-12-07: **Phase 3 step 6: Practice tab, emergency toolkit, coping library.**
  - Practice tab (`RecoveryHubScreen`): the support card for a hard moment (emergency
    toolkit, coping library, compulsion delay; stacked above 130% text), then every tool
    under Assess, Plan, Practise and Review with Flutter's titles, subtitles and order. Pro
    tools show the lock line; without Pro a tap records `pro_feature_tapped` with the tool's
    entry point and opens the paywall stand-in. Two columns at 840dp and wider. The tab's
    placeholder (and its debug Funnel button) is gone; the Funnel stays in Settings.
  - Emergency toolkit, the breathing exercise (4-second phases, announced by TalkBack,
    instant with animations off), the coping library, and Practice Activity on its own page
    (the Insights card, shared). `SectionIntro` is ported for these and later tool screens.
  - Different from Flutter, the same as iOS: the coping library uses the translated
    `copingLibraryText` from the ARB files; Flutter hard-codes it in English.
  - Stand-ins until step 7: urge surfing (also "Surf the urge" in the toolkit, which saves
    nothing). Until step 8: exposure materials, structured programs, action planner,
    implementation intentions, response prevention, uncertainty training, behavioral
    experiments. The self-check, guided ERP, compulsion delay, hierarchy and reflection
    stand-ins from step 4 are reused.
  - Checked on the emulator in German and dark mode: the tab with and without Pro, every
    toolkit row, breathing, coping (open, "Got it" saves `sectionSeen_copingLibrary`), the
    paywall stand-in, 200% text, two columns in landscape. Long German tile labels
    hyphenate. The emulator's data, text size and rotation were restored afterwards.
- 2026-12-07: **Phase 3 step 7: the free tools.** Compulsion delay, guided ERP (plan list,
  plan editor, practice), urge surfing and the Y-BOCS self-check, with Flutter's text,
  defaults and stored values. First run no longer opens any stand-in.
  - Compulsion delay: compulsion suggestions from past tracker entries, 1, 5 or 15 minutes or
    a custom 1 to 60, the countdown with a stop sheet (Back opens it too), then the
    reflection. Saves a `delay_sessions` row, `first_compulsion_delay_*` milestones and a
    review-prompt practice, then the quiet completion sheet.
  - Guided ERP: the concept's layout (the latest plan as a green card with Start, every plan
    as a row with edit and archive in its menu, the last four sessions, "Create ERP plan").
    The editor has the five exercises, their guide and cues, the three fields (situation and
    response required) and 1, 5, 15 minutes or custom. Practice: plan review and anxiety
    before, countdown, reflection with outcome, what happened and learning. Sessions,
    `erp_session_started` and `first_exposure_completed` match Flutter.
  - Urge surfing: past surfs and the surf flow (1, 3 or 5 minutes, the urge's peak is kept
    while observing). From the emergency toolkit it still saves nothing.
  - Y-BOCS: intro with the last five results (delete asks first), the symptom checklist, the
    ten questions, results (total and band, subtotals, types, themes, next steps), and
    "Save to history". Stored exactly as Flutter stores it (severity index, comma lists).
  - First run: "Practise responding differently" opens the ready-made two-minute plan
    (`_firstRunErpPlan`), "Understand my patterns" opens the self-check; closing after a save
    shows the result screen, as in Flutter. The stand-in's debug "Finish" button is gone.
  - Practice timer notifications (delay `2001`, ERP `2002`, channel `practice_timer`): only
    scheduled while the app is in the background and cancelled on return, so they never
    duplicate the in-app end. Notification permission is asked at Begin, never in first run.
    The timers run on the clock, so a window that ended in the background opens on the
    reflection.
  - Different from Flutter: Back while surfing ends the surf and opens the reflection instead
    of discarding it. Segmented choices let long translations take two lines ("Reaktion
    nicht ausgeführt" was cut off), and the stacked large-text choices are gold like the row.
  - Checked on the emulator in German and dark mode: each tool end to end, with stored rows
    compared against Flutter's format; the delay notification after the app was in the
    background; first-run ERP and self-check to the result screen; 200% text; landscape;
    checklist ticks across rotation. The emulator's data, settings, rotation, text size and
    notification permission were restored afterwards.
- 2026-12-07: **Phase 3 step 8: the Pro tools.** Every Flutter screen now has a native
  version. The only stand-in left is the paywall, which Phase 4 replaces.
  - Exposure hierarchy (2678f01): ladders with their progress (hidden with calm insights),
    the builder (theme chips from the OCD tracks, steps that move up and down), and the
    detail with each step's status (`completedAt` only when Completed) and its materials.
  - Exposure materials (2678f01): scripts, links, images (photo picker, full-screen view
    with pinch zoom) and loop tapes recorded with the microphone (AAC in MPEG-4, played on a
    loop). Files are stored as `m_<micros>.<ext>` like Flutter; scratch recordings and
    picked copies are deleted on save or close, not on rotation.
  - Exposure reflection (2678f01): five fields, "what happened" required.
  - Response prevention: the log list and the form (outcome, distress 0 to 10, optional
    note). Its four outcomes wrap as chips, as Flutter's `Wrap` does, because a segmented
    row broke "Ausgeführt" mid-word.
  - Structured programs: the five OCD theme tracks (a track matching the newest self-check
    is marked, never hidden) and the two general programs. Opening one enrolls in it; the
    detail shows overall progress and weeks with their tasks, the first unfinished week open.
  - Behavioral experiments: plan (prediction, certainty in steps of 5% from 70, test), then
    record the outcome and what was learned, which completes it.
  - Action planner (date picker, completion toggle), if-then plans, uncertainty training
    (three exercises, willingness 0 to 10).
  - Stored rows match Flutter's: ordinals for enums, empty optional text as null, plan
    dates as `yyyy-MM-dd`, program progress as one row per ticked task.
  - Checked on the emulator in German and dark mode, with Pro on: each tool end to end,
    with rows compared against Flutter's format, plus 200% text. The emulator's data and
    text size were restored afterwards.
- 2026-12-08: **Conversational onboarding, part 1: model, analytics and the flow.**
  - Data (8d440be): questions, answers and their deterministic responses
    (`data/onboarding/`), the screen path with logical steps, resume, the toolkit and Today
    suggestions, and the onboarding paywall content. Health answers (`onb_profile_*`) and
    tool interests (`onb_interests`) are separate stores; the paywall package can read only
    the interests (a unit test checks it). Existing installs are marked complete on launch.
  - Analytics: new events carry only a step number; the worker allowlist and its tests were
    updated in `backend/analytics` (not deployed yet).
  - UI (`ui/onboarding/conversation/`): welcome with Doodle, six questions each followed by
    a response with Doodle and, on some, an "Example" preview of a real tool (Pro labelled),
    the founder's text, privacy with the analytics opt-in (off by default) and the support
    link, the Pro step (skipped until Play Billing, Phase 4), and a toolkit that opens a
    real tool. The four first-run tools keep their result screen and reminder.
  - "Need immediate access to tools?" keeps the activity-first choices unchanged.
  - Draft translations for all languages; `docs/onboarding-copy-review.md` lists what needs
    a clinical review before release.
  - Checked on the emulator: every step, Back with a changed answer, resuming after the app
    was killed, skip-all, immediate access, the tool launch, German with dark mode at 200%
    text, landscape, and an existing install going straight to Today. Data restored after.
- 2026-12-08: **Conversational onboarding, part 2: personalisation.**
  - Today: a first suggestion from the answers (people who came through the questions), a
    "Suggested for you" pair once there is activity (Pro tools tagged, opening the paywall
    when locked), and "Make Patterns yours" for people with no answers (immediate access and
    existing installs). Closing the card hides it for good; skipping the questions never
    shows it.
  - Values (`ValuesReminder`): one value on Today's greeting line about one day in three,
    and a line before Compulsion Delay and Guided ERP start (never during the timer, never
    in first run). Hidden on a day with an OCD entry at distress 7 or more, and when the
    reminder is off.
  - Settings › Your preferences: each answer with its summary, edited with the onboarding
    question screen, the values reminder switch, and a reset that deletes the answers and
    interests (nothing else). "Show the welcome screens" now restarts the conversation.
  - Checked on the emulator in German and dark mode with the existing-user data, and in
    English on a fresh install: the invite flow, suggestions, the locked Pro tool, the
    values line, editing, the switch, reset, the hidden card after a restart, and 200%
    text. Data restored after.
  - Next: the onboarding paywall goes live with Play Billing (Phase 4), then iOS.
- 2026-12-08: **Onboarding: the tools question removed.** "Which tools are you most interested
  in exploring?" and its response made Patterns look mostly locked, and nothing depended on
  them for support. Gone with them: the separate tool-interest store and the paywall's
  personalised variants. The onboarding Pro step now shows the same standard copy to everyone
  and has no input at all. The flow is 9 steps, 10 with the Pro step.
  - Segmented pickers (duration, outcomes): every segment takes the tallest one's height, so a
    wrapped label ("Eigene Dauer") no longer breaks the row's outline.
- 2026-12-08: **Conversational onboarding done on Android** (apart from the Pro step, which
  waits for Play Billing in Phase 4). Device tests (`OnboardingFlowOnDeviceTest`, Compose UI
  test): every question to its response and a tool launch from the toolkit, skipping the
  questions, Back with a changed answer, resuming after the screen is rebuilt, and immediate
  access. They write the app's onboarding settings, so back up a personal device first.
  - Next: iOS (the same flow in SwiftUI), then Phase 4.
- 2026-12-09: **Phase 4, part 1: Play Billing, the paywall and the review prompt.**
  - `PlayBillingGateway` (Billing 9.1): the one-time `com.maskedsyntax.patterns.pro`. An
    accepted purchase (this package, the Pro product, purchased, a token: Flutter's
    `isAcceptablePurchase`) sets `proUnlocked`, then is acknowledged; a refused one is never
    acknowledged. Pending purchases say so and unlock when they complete. The store is
    checked on launch and on return to the app (15-minute spacing), so redeemed codes land;
    the flag is never cleared because the store is unreachable. Connecting waits at most
    10 seconds.
  - Pro state is observable (`AppContainer.proUnlocked`), so open screens unlock at once.
    A wipe re-reads it and asks the store again.
  - Paywall (`ui/pro/PaywallScreen.kt`) replaces the stand-in: Flutter's per-entry-point
    headline and benefits, "Already bought Pro?" with Restore above the price, the store's
    price, the three load errors with Try again, and the "all set" / "welcome back" dialog.
    Full screen with a close button, so it survives rotation. Settings' Restore purchases
    now reports what the store found, as in Flutter.
  - The onboarding Pro step turns on wherever Google Play is installed; a price that can't
    load shows "not available" next to "Not now".
  - Review prompt (`PlayReview`, Play In-App Review 2.0.2) after 20 seconds on Insights,
    with Flutter's rules ported to `ReviewSessions.ineligibility` (24 hours installed, 2
    meaningful actions, 2 days, 30-day cooldown, 3 a year, 7-day failure backoff).
  - Checked on the emulator: its Play Store can't sell in-app products, so it shows
    "In-app purchases are unavailable" and Restore says it couldn't restore; tool-specific
    headlines, 200% text, landscape. Onboarding device tests pass through the Pro step.
  - Still to do for the Phase 4 checkpoint: a real purchase, restore on a fresh install,
    refund and offline launch with license testers. That needs a build on a Play testing
    track, which waits for your OK.
Checklist version (shared doc): https://claude.ai/artifact/69itshWJ1fKM1Y9dkYhFGv

## Goal

Replace the Flutter Android app with a native Kotlin app built on Jetpack Compose and
Material 3, so Patterns runs well on more devices (small phones, tablets, foldables,
ChromeOS). The native app ships as an **update over the Flutter app** and reads the
Flutter app's data in place. No user loses data, re-enters anything, or buys Pro again.

This follows the SwiftUI iOS rewrite (`apple/`, branch `ios/swiftui`). Reuse its rules,
fixtures and lessons wherever possible.

## Ground rules

- Same application ID `com.maskedsyntax.patterns`, same upload key, versionCode above the
  last Flutter build (currently 67).
- **Port first, redesign later.** Same screens, flows and copy as Flutter. Material 3
  components and adaptive layouts are in scope; new features are not.
- **Schema frozen at v10** for the first native release. No table or column changes, so a
  Flutter build can still be shipped over native if something goes wrong.
- **Keep Flutter's names:** database columns, `flutter.`-prefixed preference keys,
  notification IDs and channel ID, backup keys.
- The Flutter `android/` host stays buildable until native has been live and stable,
  because it is the rollback path.
- Multiple journal entries per day (schema v11, planned for 2.1 on all platforms) waits
  until native Android has shipped on v10.

## Decisions already made

| Topic | Decision | Why |
| --- | --- | --- |
| Database library | **SQLDelight** | Opened every Flutter schema (v1, v4, v9, v10) without changing the file. Room only works with fully nullable mirror classes and adds `room_master_table` + WAL. See "Database test" below. |
| UI | Jetpack Compose + Material 3, gold brand color scheme | Dynamic color only as an opt-in setting. |
| minSdk | 24 (same as Flutter today) | Can't go lower: Compose UI 1.13 and Navigation 3 require API 24. Current Flutter users are all on 24+. |
| Newer-file guard | Show a "please update" screen, never touch the file | Same as iOS (`PatternsDatabase.swift`). SQLDelight's default is a crash. |
| Repo | Stays in the public `patterns` repo | Mobile and watch code stays open source. The Tauri desktop app is a separate private repo. |

## Project layout

During the migration both apps live side by side:

```
android/            Flutter host (unchanged; used for Flutter releases and rollback builds)
android-native/     New Gradle project
  app/              Compose UI, navigation, Android integrations
  core/data/        SQLDelight database, preferences, materials, backups, codecs (no Android UI)
```

`core/model` and `core/testing` modules get added when there is code to put in them;
for now tests read `apple/Fixtures/flutter/` directly through Gradle.

`core/data` stays free of Compose so it can be reused later by a Wear OS app. After
native has been stable for one release cycle, `android-native/` replaces `android/`.

## Phases

Each phase ends with a checkpoint. Don't start the next phase until the current one's
checkpoint passes.

### Phase 0: Setup

- Create `android-native/` with Gradle version catalog, Kotlin, Compose BOM, Material 3,
  SQLDelight, Hilt (or manual DI), kotlinx-serialization, JUnit + Robolectric.
- Same `applicationId`, signing config reading `android/key.properties`, R8 enabled,
  `minSdk 24`, current `targetSdk`.
- CI job: build, unit tests, lint.
- Point `core/testing` at `apple/Fixtures/flutter/` (read the files in place, do
  not duplicate them).

Checkpoint: an empty Compose app builds in CI and installs over a Flutter debug build
without a signature error.

### Phase 1: Data layer (the critical part)

All of this is plain Kotlin in `core/data`, tested against Flutter-written files before
any screen exists.

1. **Database**
    - Copy the 18 `CREATE TABLE` statements from `lib/database/db_helper.dart` into `.sq`
      files unchanged. Flutter's `_onUpgrade` steps become `1.sqm` to `9.sqm`.
    - Open `filesDir/patterns.db` (Flutter's app support directory, not `databases/`).
    - Version handling: `0` + no tables = create; `< 10` = run upgrade steps; `10` = open
      as is; `> 10` = return a "newer data" result the UI turns into a friendly screen.
    - Repositories with the same method names as Dart's `DbHelper` / Swift's repositories.
2. **Preferences**: read and write `FlutterSharedPreferences.xml` with the `flutter.`
   prefix. Decode Flutter's encodings (ints as Long, doubles and string lists as prefixed
   strings). Port every key in `lib/app_preferences.dart` and `lib/services/review_prompt.dart`.
3. **Dates**: codec for Dart's ISO 8601 local timestamps (no time zone), byte-for-byte
   identical output. Use `apple/Fixtures/flutter/dates.json`.
4. **Journal rich text**: Quill Delta codec (parse, render model, serialize) that keeps
   unknown attributes and handles legacy plain-text entries. Use `journal-content.json`.
5. **Materials**: `filesDir/materials/` store with the confinement rules from
   `lib/services/material_file_store.dart`.
6. **Backups**: export and import of the v10 backup zip, accepting older `schema_version`
   values and rejecting newer ones, with Flutter's messages. Use `v10-backup.zip` and
   `validation-cases.json`.
7. **Strings**: convert the ARB files to `strings.xml` / `<plurals>` with a script; check
   against `l10n.json`. Fix the `pt` vs `pt-BR` gap in `locales_config.xml`.

Checkpoint: fixture tests pass for v1, v4, v9, v10 databases, preferences, dates, Delta
content and backups; a round trip (Flutter writes, native reads and writes, Flutter reads)
passes, mirroring `apple/scripts/compat-check.sh`.

### Phase 2: App shell and platform services

- Navigation with `NavigationSuiteScaffold` (bottom bar, rail or drawer by window size).
- Theme: Material 3 colour scheme from the Material 3 concept (kept offline), light and
  dark, Roboto (changed from "Flutter's fonts bundled" on 2026-12-05).
- Edge-to-edge and predictive back from the start.
- App lock with `androidx.biometric`, honouring `appLockEnabled`.
- Notifications: cancel the Flutter plugin's old alarms, reschedule the daily reminder from
  prefs with the same IDs and the `daily_reminder` channel, own boot receiver.
- Per-app language using `appLanguage`.
- Analytics: same consent-gated payload as `lib/services/telemetry.dart` /
  `usage_analytics.dart`, same platform field.

Checkpoint: installed over a Flutter build with real data, the app opens, keeps the lock,
language and reminder, and shows the right tab.

### Phase 3: Screens

Port in this order, so the app is usable early and Pro tools come last:

1. First run and onboarding (`first_run.dart`, `onboarding_screen.dart`, `first_run_result_screen.dart`)
2. Journal with the Delta editor (`journal_screen.dart`): the largest UI task
3. OCD tracker (`ocd_tracker_screen.dart`)
4. Insights / analytics with Canvas charts (`analytics_screen.dart`, `recovery_metrics_screen.dart`),
   then the Today tab (`TodayScreen` in `journal_screen.dart`), which uses the same analytics
5. Settings, backup export/import, PDF report (`settings_screen.dart`, `pdf_report_service.dart`)
6. Recovery hub, emergency toolkit, coping library
7. Free tools: compulsion delay, urge surfing, ERP exercises, Y-BOCS
8. Pro tools: exposure hierarchy, exposure materials (record + play audio), response
   prevention, structured programs, behavioral experiments, exposure reflection,
   action planner, implementation intentions, uncertainty training

Each screen: match the Flutter screenshot in `android-screenshots/`, adapt to large
screens (list-detail where it makes sense), TalkBack labels, 200% font scale.

Not ported: `main_marketing.dart` and `lib/marketing_animations/`, desktop pairing
(`pro_pairing_service.dart`). `debug_funnel_screen.dart` is ported, debug builds only.

Checkpoint: every Flutter screen has a native equivalent; manual test plan
(`MANUAL_TEST_PLAN.txt`) passes on a phone and a tablet.

### Phase 4: Pro and billing

- Play Billing Library for `com.maskedsyntax.patterns.pro` (one-time).
- On launch: `queryPurchasesAsync`, acknowledge unacknowledged purchases, set
  `proUnlocked`. Never clear the cached flag because the store is unreachable.
- Paywall shows the store's price (no hard-coded prices), same as Flutter.
- `backend/play-rtdn` stays as the backup acknowledger; no change needed.
- In-app review prompt with the same `rating_*` rules.

Checkpoint: purchase, restore on a fresh install, refund handling and offline launch all
verified with license testers.

### Phase 5: Device coverage and performance

- Test matrix: small phone (API 24), mid-range phone, tablet, foldable, ChromeOS or
  desktop windowing, Android 16 large-screen behaviour.
- Baseline Profiles, startup time, APK size; 16 KB page-size alignment for any native libs.
- Accessibility pass: TalkBack, font scale, contrast in both themes.

Checkpoint: no layout breaks on the matrix; cold start not slower than the Flutter build.

### Phase 6: Release

1. Upgrade drill: install native over several past Flutter versionCodes with real data.
2. Rollback drill: build Flutter with a higher versionCode, install over native, confirm
   all data opens.
3. Internal testing, then closed testing; read the Play pre-launch report.
4. Update the Play Data safety form if SDKs changed.
5. Staged production rollout (for example 5%, 20%, 50%, 100%), watching crashes, ANRs and
   reviews; keep the Flutter rollback build ready.
6. After one stable release cycle: move `android-native/` to `android/`, remove the Flutter
   Android host, then start schema v11 work (multiple journal entries) on all platforms.

## Database test (2026-12-04)

Run on the JVM against `apple/Fixtures/flutter/` with Room 2.8.5 and SQLDelight 2.4.1;
then the real Flutter `DbHelper.exportAll()` read the files back.

| Check | Room (mirror classes) | SQLDelight |
| --- | --- | --- |
| Opens v1, v4, v9, v10 and upgrades to 10 | Yes | Yes |
| Rows match Flutter's export | Yes | Yes |
| `trigger` column (SQL keyword) | Yes | Yes |
| Flutter reads the file afterwards | Yes | Yes |
| File left as Flutter wrote it | No (`room_master_table`, WAL) | Yes |
| Ordinary Kotlin classes (`id: Long = 0`, unique index, non-null fields) | Crash on open | n/a |

All 15 historical versions of `db_helper.dart` upgrade to the same v10 schema, so one
data model covers every user. Repeat the check on a real device in Phase 1.

## Risks

| Risk | Mitigation |
| --- | --- |
| Data not found or misread after update | Phase 1 fixture tests + upgrade drill before any release |
| Journal formatting lost | Delta codec keeps unknown attributes; round-trip tests |
| Reminders stop or fire twice | Cancel old alarms, same IDs and channel, test after reboot |
| Pro not recognised | Cached flag kept; restore on launch; license-tester checks |
| Newer data opened by older build | "Please update" screen, file untouched |
| Native release goes badly | Staged rollout + ready Flutter rollback build (schema v10) |

## Decisions (2026-12-06)

- **Plural bug (French and Portuguese zero):** fixed only in the native Android code. The
  shared ARB files, Flutter and iOS stay as they are; the l10n test's zero exception stays.
- **Wear OS:** after the port, not part of it.
- **minSdk:** stays 24 (see the table above).
- **Debug funnel screen:** ported as a debug-only screen, like Flutter's.

## Open questions

(none right now)

## Android 2.0 What's New (2026-12-09)

What's New and the update notification now describe the native Android 2.0 release
(`whatsNew20Android*` keys, drafted in all locales; release id `patterns_2_0`, as on iOS).
The 1.10 keys stay for Flutter. Stale "stand-in" comments in `Routes.kt` removed.

## Release build check (2026-12-09)

`bundleRelease` failed in R8: play:review-ktx refers to
`com.google.android.gms.common.annotation.NoNullnessRewrite`, which it doesn't ship.
Added a `-dontwarn` rule. Signed 2.0.0 (100) bundle smoke-tested as a release APK on the
emulator: onboarding with the Pro step, paywall, journal autosave, restore after the
process was killed, every tab, Settings and Your preferences. No crashes.
