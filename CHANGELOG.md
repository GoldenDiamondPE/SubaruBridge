# Changes

## 0.66.3 Android — Subaru touch and readability test

- Use native form buttons for the app tiles and a direct Touch test button.
  Keep the Check link and automatic Home refresh.
- Enlarge the clock, icons and labels. Remove small duplicate captions from
  the wide grid. The list and narrow layouts retain them.
- Let the parked user request a separate screen from the Pixel to test a
  local checkbox, a submit button and a plain link. Log the two navigation
  routes separately. Only the counter form records a confirmed test touch.

## 0.66.2 Android — directions for testing

- Open the offline parked test guide from the top of Tools. The Pixel steps
  show recording status and open the recorder without losing your place.
- Check the clock, touchscreen, colors and both reconnect scenarios. Separate
  iPhone steps explain how to inspect USB and Bluetooth data accessories.

## 0.66.1 Android — dashboard visibility

- Give each app a distinct icon color and make the selected sidebar item easier to see.
- Enlarge the clock and tile labels, align the status panels and shorten captions.
  The Notifications tile now reads Alerts. Its sharing settings are unchanged.
- Increase text and control contrast across Midnight, Daylight and Coast.

## 0.66.0 Android — setup and dashboard checks

- Add guided connection setup, a dashboard preview and direct access to Garage.
- Let drivers reorder or hide dashboard cards. Music and navigation integrations
  default to off unless explicitly enabled.
- Track display confirmation for each Bluetooth session and provide a support
  summary with connection counters. A local report reader separates phone
  preview events from Bluetooth requests.
- Check the package, version, release flags and signing certificate before
  staging an Android installer.

## 0.66.0 iOS — direct connection investigation

- Connect the shared Rust packet engine to an OS-authorized accessory stream,
  with bounded partial writes, receive-window recovery and foreground cleanup.
- Accept factory absolute requests for the fixed local HTTP origin. Return the
  local launcher, timestamp and script-free dashboard instead of a retired server.
- Carry Android's seconds clock, ten-second GET refresh and non-replayed touch
  forms into the iPhone responder. Verify a changing clock and three touches
  through synthetic accessory packets using the actual shared Rust engine.
- Keep the accessory responder available if the optional phone-preview listener
  cannot be created. Keep its setup independent as on Android.
- Leave the default accessory protocol list empty until a real protocol is known.
  Direct Subaru authorization, framing, visible updates and touch remain unverified.

## 0.64-dev — head-unit response and refresh reliability

- Recover queued pages when a zero TCP receive window reopens but its window
  update is lost. Use backed-off one-byte probes while preserving the idle limit.
- Honor partial acknowledgements and retransmit only the unacknowledged suffix.
  Synthetic regressions reproduce the missing probes and repeated bytes before
  correction; these are not a confirmed explanation of the earlier car failure.
- Show seconds on the Android Home clock and refresh its read-only snapshot every
  ten seconds. A launcher POST refreshes through GET; action POSTs are not replayed.
- Exercise full pages, touch acknowledgements, all app routes and refresh over
  the factory-address Rust/JNI transport. Extend native old-browser navigation
  and timed-refresh checks. Require Nearby permission before service fixtures.
- Physical Subaru touch and updates remain unverified; see the focused car test.

## 0.63-dev — iPhone connection inspector

- Add expandable live channel health and a bounded 40-event operation timeline in
  Android Apps & integrations. Explicit private reports include the timeline;
  opt-in recordings sample a compact summary every five seconds.
- Keep device names/addresses, route text, track details and raw attributes out of
  inspector metadata. Report missing, fresh and expired companion data separately.
- Prioritize companion reads behind an active operation, deduplicate only other
  companion reads, and retain the 16-operation queue cap. Optional extended music
  reads no longer suppress a directions refresh.
- Add retention, sanitization, copy-isolation, priority/deduplication/queue-limit,
  recorder-summary and native expand/collapse checks. iOS 0.62 remains compatible;
  physical two-phone and Subaru checks are still required.
- Select a simulator runtime that supports the requested iPhone model, and only
  save successfully created dedicated QA device IDs. Force fresh Android test
  Activities so a reused single-top Activity cannot stall instrumentation.
- Recognize both iOS Files export layouts, check the filename when exposed, and
  navigate back through Browse when a restored folder hides Cancel. Target the
  actual switch control in Garage journeys rather than its enclosing row label.

## 0.62-dev — iPhone relay recovery candidate

- Preserve companion/music sessions when an optional Service Changed subscription
  is rejected. Retain the exact failed operation and GATT result in private reports;
  the older report's GATT 6 alone cannot establish which subscription failed.
- Enforce five automatic reconnect retries per requested session. Explicit connect
  starts a new retry budget; queued playback commands are never replayed.
- Show iPhone connection status independently of the selected music source. Allow
  a paired iPhone directions connection without enabling music or changing sources.
- Show successful snapshot-read counts in the iOS companion. Refresh the read-only
  Home clock/battery each minute on both platform renderers.
- Keep Connect/Disconnect work in main-handler order so a queued connect cannot
  reopen a canceled session. Advance received location age using monotonic time.
- Clear the old player's truncation flags when changing players and recheck
  notification retention before confirming a queued message reply. All four
  regressions reproduce their failures before correction.
- Derive CI download names from built versions and correct stale iOS build labels.
- Physical iPhone pairing, media authorization and Subaru audio coexistence remain
  required. This candidate does not add direct iPhone-to-Subaru transport.

## 0.61-dev — Experimental iPhone companion

- Add Android system companion discovery and a native opt-in encrypted iPhone
  GATT route/battery service, with a shared bounded Rust JSON model and JNI/Swift
  adapters. Clear session data on disconnect; reject replay and expire stale data.
- Add Apple Maps destination planning, full Maps URL input, explicit guidance,
  location-age/off-route indication and text-only head-unit route cards. Locations
  and route history are not saved or forwarded. Planning requires internet.
- Extend AMS with optional full attribute reads, service-change rediscovery and
  remembered bounded reconnect. Preserve directions when switching music sources
  or when optional music authorization fails; never replay queued playback commands.
- Refresh read-only head-unit Music/Maps pages without resubmitting actions.
  Add native shared-model, rendering, URL/progress and companion setup checks.
- Retain Android 0.60 input/layout and lifecycle corrections. Physical phone
  pairing, Taurus, factory audio coexistence and head-unit touch remain unverified;
  no general iPhone notifications, audio repeater or direct iPhone car transport
  is claimed. See [the companion guide](docs/iphone-companion-061.md).

## 0.60-dev — Android head-unit compatibility and lifecycle fixes

- Reproduce the car photo’s sidebar overlap in old WebKit; replace unsupported
  inline main layout with a block container, expose covered taps, fit 800x480
  and shorter viewports, and remove native scrollbar chrome. Test native clicks
  through Android handlers; physical touch verification remains required.
- Fix a reproduced crash when Resume is immediately cancelled with Pause. Queue
  the pause, promote pending foreground starts first, and give each listener
  worker its own cancellation and completion ownership.
- Preserve backup transfer folders when an old worker finishes after screen
  recreation; explain interrupted transfers without changing saved records.
- Ignore late window styling on finished screens. Group displayed mileage and
  chart distances while preserving editable/exported numeric formats.
- Add real Activity recreation, immediate UI cancellation, twelve fresh-listener
  restart and locale regressions. Shared generated head-unit resources are kept
  consistent; no iOS build or iOS feature work is included. See
  [Android 0.60](docs/android-060.md) for the bug backlog and remaining car checks.

## 0.59-dev — Connection recovery and readable phone screens

- Fix factory packets silently discarded because the stack hard-coded the bench
  IP. Use the capture-confirmed head-unit address, preserve the bench, pin peers
  per session and construct replies/checksums for the selected address. Add
  fail-before/pass-after regressions and a real Android JNI HTTP exchange.
- Move Bluetooth off/on and listener/session recovery into the foreground service;
  use cancellable bounded retries, clean permission failures and a renewable
  active-session power lease. Respect explicit Pause across Activity and service
  restarts. Distinguish received STARLINK requests from a socket merely opening.
- Keep the phone preview independent of the car listener. Fall back to another
  authenticated loopback port on a conflict and update previews, origin checks,
  self-checks and developer HTTP tests to use the selected endpoint.
- Simplify Home, enlarge supporting labels, improve filled-control contrast and
  window/keyboard insets, and keep technical details expandable in Tools.
- Add native Android lifecycle regression checks with isolated transports and
  document computer-free recording/export and the parked-car test.
- Include the 0.58 ownership system. Investigate iPhone notification/audio roles
  and add companion setup guidance; actual iPhone relay and head-unit results
  remain separately required.
- Fix the first-tap iOS Garage export dialog by preparing its document before
  presentation; pass all seven native simulator journeys. Update the shared
  maintenance-source assertion and make resource checks consistent across hosts.

## 0.58-dev — Android ownership completion

- Verify the actual 2017 US manufacturer booklet, item-specific severe-service
  exceptions and offline owner-manual fluid/capacity/torque/plug/tire references.
- Add private JPEG/PNG/WebP and PDF receipts on saved vehicles, services, fuel,
  expenses and trips; preview, save copies and remove attachments locally.
- Add complete ZIP and optional password-encrypted SBBK backups, legacy JSON
  compatibility, native conflict review and atomic, tested v1 storage migration.
- Protect odometer correction history, currency meaning, receipt identity and
  stale reviews. Reject duplicate JSON keys, unsafe paths and damaged archives.
- Keep a stable daily reminder target, report permission/storage failures and
  recover after boot/time changes instead of silently swallowing exceptions.
- Add purchased-fuel totals/price, measured cycle fuel cost, fuel-economy charts
  and labeled mileage/service-date estimates using recent confirmed readings.
- Preserve the unified STARLINK/diagnostic/media paths. No iOS changes or OEM
  application code/assets are included.
## 0.57.0 iOS — Unified companion

- Add native Home, Garage, Dashboard and Tools navigation with the Android icon.
- Use the existing shared Rust maintenance, mileage, fuel and expense engine from
  Swift through the C interface. Keep one local Garage and Android-compatible
  JSON backup/restore, CSV export and printable service history.
- Add vehicle profiles, audited odometer corrections, uncertain multi-item service
  records, fuel logs, expenses, manual trips, custom intervals, charts and local
  maintenance reminders. Preserve the existing iPhone actions and preferences.
- Package the original head-unit templates for a loopback-only, JavaScript-free
  preview. Touch forms, settings and phone self-checks use the app's HTTP handler.
- Add bounded metadata recording, private notes, interrupted-run recovery and ZIP
  export. iOS saves a recording on backgrounding; it does not claim Android-style
  continuous background recording or raw Bluetooth capture.
- Reject duplicate JSON keys before native parsing can hide conflicting schema
  fields. Shared regression coverage protects both platform adapters.
- Direct Subaru accessory transport, Taurus control and other apps' iPhone
  notifications remain separate, unverified or platform-restricted capabilities.
- Pass 32 Swift component tests and all six native iPhone simulator journeys.
  Verify saved uncertain service history, relaunch persistence and the native
  export picker; archive/export and verify a development-signed arm64 IPA.
- Correct the headless icon renderer using an opaque Core Graphics bitmap and
  prevent localized grouping separators in the vehicle model year. Exclude the
  generated icon and private IPA artifacts from source control.
- No physical iPhone or car result is inferred from simulator and signing checks.

## 0.57-dev — Unified Android workspace

- Keep Garage, the original STARLINK dashboard, integrations and diagnostic tools
  in the existing app ID; add Home and Tools entries for Record & diagnose.
- Replace laptop-armed test recording with an opt-in, no-root foreground recorder,
  passive USB/phone sampling, event markers, private notes and saved timelines.
- Bound sessions to ten minutes/one MiB and twelve retained runs; preserve partial
  runs as interrupted, support explicit deletion and include sessions in ZIP export.
- Add phone-only self-checks and a developer view with permission/USB/resource
  state, system settings links and older-listener detection.
- Rotate bounded diagnostic journals instead of silently dropping new events when
  full. Keep the latest prior journal and propagate save/export failures.
- Use one shared private-report exporter and an original blue bridge-and-road
  adaptive icon, round icon and notification symbol, with Android themed-icon support.
- Preserve old private data and experimental protocol source. No vendor runtime,
  proprietary artwork or extracted application is included. iOS remains paused.
- Guard revoked Bluetooth permissions, explicitly enable native gesture-back
  callbacks, validate reminder broadcast actions and avoid timer catch-up bursts.
  Exclude local app data from automatic Android cloud/device transfer.

## 0.56-dev — Ownership summaries and time handling

- Add shared, read-only monthly/yearly aggregation and native trip-distance and
  operating-cost charts, with readable monthly details.
- Separate logged trips, confirmed odometer growth, fuel-cycle measurements,
  financing and undated services. Do not imply complete driving/cost coverage.
- Use native local calendar boundaries for timestamped records and preserve saved
  civil dates for services/expenses, including daylight-saving boundary tests.
- Refresh maintenance on return and system date/time changes. Keep a draft's
  original time zone and explicitly handle repeated or missing local hours.
- Guard portable revision counters and validate bounded strict JSON before native
  document parsing; keep malformed, oversized or future-schema input intact.
- Preserve recorded cents when the phone's locale uses a different currency format.
- Match Garage navigation and chart controls to the shared palette, and keep
  scrolling content clear of the phone's status and navigation bars.
- Add a public design demo using real synthetic-emulator screenshots and original
  head-unit templates, with three themes, two layouts and browser-only actions.
- Keep the existing Android media, STARLINK fallback and basic iOS source intact.

## 0.55-dev — Android Garage

- Integrate the shared ownership foundation with the working Android media and
  native basic iOS source, preserving the earlier development branches.
- Add native Android vehicle profiles, mileage/correction history, maintenance
  explanations and source references, services, fuel, expenses and manual trips.
- Persist one bounded state atomically; preserve invalid/future-version files.
- Add record edits, owner interval restoration, currency relabel protection and
  atomic optional odometer recording with fill-ups.
- Add opt-in local maintenance reminders and explicit JSON/CSV/offline HTML exports.
- Add vehicle-scoped owner maintenance, reminder lead times/snoozes and service
  book parts/labor/tax, DIY, part numbers, warranty notes and history search.
- Add isolated storage, corruption, failed/interrupted write, backup, concurrent
  mutation, export-escaping, reminder-filtering and native-form tests.

The independent STARLINK physical-car test, iPhone/Taurus service exposure,
automatic GPS, live vehicle diagnostics, critical technical specifications and
native iOS Garage UI remain outstanding. Component/emulator results do not certify
head-unit compatibility or manufacturer maintenance exceptions.
