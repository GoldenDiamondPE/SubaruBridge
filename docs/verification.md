---
layout: default
title: Verified results
---

# Verified results

## Android 0.66.3 touch candidate

The Pixel 6 installed the signed APK in place. A desktop browser connected to
the Pixel preview opened the new Touch test button, recorded three simulated
taps and observed the clock advance ten seconds. The 24 layout checks passed.
In the standalone test page, a native checkbox click with scripts disabled
showed the local confirmation. The Android emulator verified that the phone
preview cannot consume a pending car check, that the car check appears once,
and that the button and plain link open separate counters at zero.

These results cover the software. The next parked test must check how the
factory browser handles the controls and whether the larger labels are clearer.

## Parked Legacy test on Android 0.66.2

The driver reported that the clock advanced and factory menus worked, but
the STARLINK dashboard ignored taps. The saved recording contained nine
successful dashboard refresh requests over Bluetooth. The rolling log included
one more after the recording. None opened an app, settings or the connection
check. Navigation seen on the phone preview was separate.

That confirms refresh on this car. The report does not show whether the car
browser received the taps. Test the new 0.66.3 controls on the parked car
before treating touch or physical display clarity as resolved.

## Android 0.66.1 dashboard visibility

The Pixel 6 updated in place to version code 67. A desktop WebKit test
rendered its Midnight grid at 800×480. The clock advanced ten seconds on
the first automatic refresh. The phone recorded three simulated browser
taps, four screens, one data check and a saved summary.

The static layout tests passed for all three themes in grid and list views
at 800×480, 800×400, 640×400 and 360×800. Midnight caption contrast on a
tile increased from 6.7:1 to 11.7:1, calculated from the source colors.
Panel brightness, glare and physical touch response still need a parked test.

## Android 0.66.0 on the Pixel 6

The locally signed release candidate updated 0.65-dev in place. The installed
package reported version code 66. Bluetooth permission remained granted and
the foreground STARLINK service returned to **Ready to connect**.

On the physical Pixel, the dashboard preview advanced by ten seconds without
manual refresh. Three separate taps on **Send test touch** produced counts
of 1, 2 and 3. The app was returned to Home, ready for the next car test.

The earlier vehicle recording included successful Bluetooth launcher lookup,
timestamp and launcher POST responses. It contained no accepted touch event
or subsequent dashboard GET in the recorded window. That leaves the cause of
the original freeze unresolved. Verify refresh, touch and reconnect on the
parked head unit before claiming a fix. To compare a new report locally, run
`python scripts/summarize_starlink_report.py PATH_TO_REPORT.zip` and keep the
original report private.

## Direct iPhone connection candidate 0.66 — 2026-11-29

The original Android startup was rechecked from the retained private November 25
recording: the selected reconstruction has 81 TCP/IP packets, with car-initiated
TCP followed by absolute-form launcher lookup and timestamp GETs. The iOS router
rejected these local absolute URLs. An original synthetic regression reproduced
five failing assertions before correction; the corrected startup now passes.

All 42 Swift component tests pass on the owner's Mac. The new accessory byte-pump
fixture uses the actual Rust engine, synthetic factory addressing, a fragmented
SYN, seven-byte output writes, zero-write backpressure, startup lookup/clock/POST,
a closed receive window and touch acknowledgments. A second packet journey
advances the phone clock, fetches Home with GET, acknowledges three touches and
retries the last form without counting it twice. Listen-only mode sends no app
bytes; write failure, bounds, session cleanup and no speculative preamble are
covered. No captured private bytes or bootstrap values enter the test source.
Comparison with Android also found that an iOS preview-listener construction
failure could leave the accessory handler unset. The handler is now assigned
before that optional listener is constructed, matching Android's independence.

GitHub Actions [passed all 42 component tests and nine simulator journeys](https://github.com/GoldenDiamondPE/SubaruBridge/actions/runs/46349313778)
on the iOS candidate. In the earlier local run, seven journeys passed initially,
the new direct panel required scrolling to its offscreen empty-state row, and
the existing Garage automation missed the padded edge of a native switch. The
test harness now scrolls before checking and taps the switch center. Both focused
rechecks pass. The failure screenshot/hierarchy confirmed the Garage control was
off; no production Garage behavior was changed for this harness correction.

The Apple SDK simulator build and unsigned arm64 device build pass. The 0.66 IPA
was transferred to Windows with a matching SHA-256; its plist declares iPhoneOS,
version 0.66.0/build 66, and an empty accessory protocol list. It has no embedded
provisioning profile, signature or test bundle and requires the owner's signing.
The 18 Python checks and shared original-asset checks pass.

After a cable change, Xcode reported the physical iPhone available and paired.
Its installed-app list showed SubaruBridge 0.62, with no original SUBARU STARLINK
entry from which to recover a protocol declaration. This establishes developer
access, not a Subaru data session. The Mac and iPhone were available, but the car
was not available for this session. No direct accessory stream, iPhone-specific
framing or physical Subaru display/touch/reconnect result is claimed. See
[inference and the next connection test](iphone-direct-066.md).

## iPhone text/call notification candidate 0.65 — 2026-11-29

The physical Pixel was updated in place to Android 0.65 using the retained local
signing key, with the owner's installed iOS 0.62 unchanged. Enabling iPhone texts
and call alerts discovered ANCS. Data Source and Notification Source subscriptions
both completed with GATT 0, alongside companion and media subscriptions.

The owner sent a real test text. The Pixel reported one ANCS event, one completed
preview, zero rejected notifications, no queued/unfinished attributes, and continued
fresh companion reads. Its native dashboard showed an iPhone Messages card with
sender and message preview, and Home showed one message alert. Only counts and
booleans are retained in this public account; notification contents are excluded.
Unauthenticated access to the release's personal preview route returned 403 as
expected; the native dashboard's authorized WebView was used for verification.

The host JDK suite passes 189 protocol/state checks. The emulator passes the full
11 component/UI suites including ANCS and existing integration fixtures. Added
ANCS coverage exercises subscription ordering, data before write completion,
fragmentation, invalid UIDs, source-only call fallback, independent-channel failure
and response-timeout isolation, stale data, session cleanup, escaped cards and
GET-only refresh. Android debug/test/release builds and both lint checks pass,
along with 16 Python tests, 61 live HTTP contracts and the 29-check WebKit 534.34
browser/app run. Additional synthetic Messages (800x480) and Phone (640x400)
renders pass horizontal layout checks and were visually reviewed.

The owner chose text-only hardware testing for now. Actual incoming/missed calls,
voicemail, preview privacy/locked-phone behavior and extended background recovery
still need phone tests. Real Subaru touch, notification refresh and simultaneous
factory audio remain unverified. See [setup and next checks](iphone-notifications-065.md).

## Head-unit response/refresh candidate 0.64 — 2026-11-29

Two TCP defects were reproduced before correction: missing zero-window probes
after a lost reopening update, and retransmission of acknowledged page bytes
after a partial ACK. The 97 shared Rust checks now pass, including five added
protocol regressions for these cases, responsive/silent closed-window peers and
a window closing partway through a response.

Android debug/test/release builds, both lint checks, all ten emulator suites with
integration fixtures, 61 live HTTP contracts and 16 Python checks pass. The
expanded factory-address JNI fixture completes bootstrap, three touch forms,
a phone read, saved results, dashboard refresh and all five app pages on one
connection, including simulated lost window-reopen updates. Its observations
are labeled as a factory fixture, separate from physical Bluetooth evidence.

The WebKit 534.34 browser/app run passes 29 checks: the existing layout cases,
native navigation to all five apps, the nine-click diagnostic journey and real
automatic refresh after launcher POST at 800x480 and 640x400. The clock advances
ten seconds with page JavaScript disabled; requests are POST then GET, and the
live pages do not overflow. These results do not emulate factory firmware.

The initial full Android run crashed because the previously reset emulator had
Nearby permission denied. The corrected fixture setup passes; service fixtures
now reject that missing prerequisite before requesting a foreground service.
This is not presented as a new production startup fix.

The owner has not yet tested 0.63 or this candidate in the car. Physical touch,
visible updates and reconnect remain open. Follow the
[0.64 parked-car check](android-064.md#next-parked-car-check).

Separately, the physical Pixel was upgraded to 0.63 and received companion data
with eight accepted updates and zero rejected; the owner confirmed installing
iOS 0.62. That phone relay result establishes neither Subaru input nor audio.

## Android connection inspector 0.63 — 2026-11-29

Android debug/test/release builds and both lint checks pass. All ten emulator
component/UI suites pass with Android integration fixtures enabled, including
the bounded 40-event inspector, operation-label sanitization, copied snapshots,
receive age, compact recorder summaries and native expand/collapse controls.
Companion reads take priority over queued optional music reads, deduplicate
against other companion reads and respect the 16-operation cap. The expanded
screen was visually inspected. All 61 live HTTP contracts, 16 Python checks,
shared iOS resources and browser-demo synchronization pass.

The previous iOS CI run failed its Garage export journey after looking for
Cancel inside a restored On My iPhone folder. Its screenshot and hierarchy
confirm the document picker and prepared backup were present. The regression
now recognizes both Save/Move layouts, checks the filename when exposed and
returns through Browse when needed before canceling. Runtime
selection also checks the requested device model: this Mac has two iOS 27.2
variants, one supporting only iPhone Duo. Failed simulator creation no longer
overwrites a saved dedicated QA device ID. Android connection tests request
fresh Activities to avoid waiting for an instance reused through single-top.

On the Mac, seven of eight journeys passed in the complete simulator run; the
Favorites test lost keyboard focus. Its focused rerun passed. After targeting
the trailing switch control and recognizing the current Files layout, the
revised Garage journey passed on iOS 27.2. The complete run was not a clean pass;
simulator focus reliability remains a test-harness concern.

The iOS app remains 0.62 with the same companion wire format. These are emulator,
simulator and synthetic checks; physical pairing, background recovery, iPhone
music authorization and Subaru audio/display/touch still require the parked
phone/car test. The owner's Pixel installation and Garage were preserved.

## iPhone relay recovery candidate 0.62 — 2026-11-29

Android debug/test/release builds, both lint checks, all nine standard emulator
instrumentation suites and 61 live HTTP contracts pass. The focused media and
companion checks also pass synthetic rejection of optional Service Changed
subscription (GATT 6), preservation of directions after optional music denial,
clearing after required companion denial, operation diagnostics and retry bounds.
The Android setup screen was visually inspected in the emulator.

Further review reproduced four additional failures before correction: a queued
connect ran after Disconnect; a received location's age stayed frozen; old-player
truncation flags survived switching players; and a queued reply could be confirmed
after its message expired. The corresponding native regressions pass after the
fixes. The full emulator run with Android integration fixtures includes ten
suites, synthetic MediaSession callbacks and confirmed RemoteInput delivery to a
test receiver; it never sends a real message. CI artifact names now follow the
built Android/iOS versions, and iOS diagnostics identify the current build.

On the Mac, 36 Swift component tests, the arm64 device Release build and two
iPhone 15 Plus simulator companion-setup journeys pass. The device IPA requires
the installer's signing/provisioning. Shared-resource checks, 14 Python tests
and the original-source audit pass.

These checks do not identify the operation that failed in the older physical
GATT 6 report, or establish a successful new iPhone/Pixel bond. Physical pairing,
music authorization, background behavior and factory audio coexistence remain
required. The existing Pixel installation rejected an update because its signing
certificate differs from the retained local build key; no uninstall or data clear
was performed. Preserve and verify a complete Garage backup before migration.
See the [phone test order](iphone-media-testing.md#062-recovery-candidate).

## Android/iPhone companion 0.61 — 2026-11-28

| Check | Result and scope |
| --- | --- |
| Shared Rust | 92 unit/integration checks pass, including strict companion frame validation and existing ownership/protocol regressions |
| Android native | Ten component/UI suites pass on the Android 17 emulator, including shared Rust/JNI snapshots, replay/expiry and native route rendering |
| Dashboard HTTP and old browser | 61 contracts and 26 legacy-browser cases pass; independent app handlers receive native form clicks with page JavaScript off |
| Build quality | Android debug/test/release builds and both lint checks pass |
| iOS shared models | 36 Swift component checks pass, including Maps URL decoding, snapshot serialization and synthetic route progress |
| iOS native interface | Eight simulator journeys pass, including private-by-default sharing, setup explanations and existing Garage/notification/diagnostic paths |
| iPhone packaging | An arm64 0.61.0 device IPA builds without signing; installation requires normal signing/provisioning |

These are local checks. GitHub artifact availability is determined by the
corresponding workflow run; no remote CI pass is implied by this table. The route
preview uses synthetic data from the actual Android renderer. Neither simulator
establishes encrypted BLE pairing, background navigation, AMS/Taurus playback,
simultaneous factory audio, or physical head-unit touch. Direct iPhone-to-Subaru
transport remains unverified. Follow [the companion setup/test](iphone-companion-061.md)
and [download directions](artifacts.md).

## Android 0.60 — 2026-11-28

| Check | Result and scope |
| --- | --- |
| Owner's 0.59 photo | Dashboard renders; sidebar overlap, scrollbar strips and non-working touch reported |
| Legacy layout before fix | WebKit 534.34 reproduces inline main, covered Music target and 805-pixel horizontal overflow |
| Legacy layout after fix | 24 theme/layout/viewport cases pass, including 800x480 and 800x400; tiles are exposed |
| Native browser input | Nine native clicks with page JavaScript disabled; Android confirms three touches, four screens, one data read and saved result |
| Final Android checks | All nine component/UI suites, 61 HTTP contracts, debug/release builds and both lint checks pass |
| Normal APK | Non-debuggable version 60 contains arm64-v8a/x86_64; signing certificate matches 0.59; emulator UI reaches Ready and survives rapid Pause/Resume |
| Source boundary | Ten regressions pass; 251 reviewed source/asset entries plus the inventory; no OEM app, keys, captures or private photo |
| Backup rotation | Real Activity recreation fails before the folder-ownership fix and passes afterward; readable archive and next transfer verified |
| Immediate Resume/Pause | Actual Android buttons reproduce foreground-start crash before correction; lifecycle checks pass after correction |
| Process termination | New emulator process returns Ready with a fresh persisted timestamp in 1.66 seconds; a stale file cannot satisfy the test |

These are scoped observations. The old-browser test is not the factory firmware.
Physical **0.60 touch and no-scrollbar appearance remain unverified**. No iOS
build or firmware modification is part of this update.

## Android/iOS 0.59 bug fixes — 2026-11-28

| Check | Result and scope |
| --- | --- |
| Physical factory test on 0.58 | Failed before rendering: Bluetooth opened, 896 bytes received, zero sent, no car HTTP request; factory install-STARLINK error reported |
| Factory address evidence | Earlier private car captures show head unit `192.168.0.1` talking to phone `192.168.1.1`; the old independent stack accepted only bench `192.168.1.2` |
| Address regression before fix | Three factory-dependent cases fail; synthetic factory SYN is discarded |
| Shared Rust after correction | 86 tests pass, including 22 protocol cases, factory HTTP/ICMP return addresses, peer pinning and the existing bench |
| Android 17/API 37 emulator | Full JNI, Garage, complete/encrypted restore, receipts, media, notifications, recorder, connection lifecycle and cold-launch suites pass; factory-address handshake/HTTP uses the actual JNI/router boundary |
| Foreground recovery | Failed open/accept, ended peers, Bluetooth off/on while the Activity is closed, permission loss, cancellation and explicit Pause/Resume pass |
| Process termination | Android recreates the listener service after deliberate process termination in the emulator; explicit Pause remains respected |
| Local HTTP | 61/61 route and privacy contract cases pass against the corrected Android build |
| Normal release installer | Non-debuggable APK signature matches the earlier installed key; normal UI starts/stops a recording and passes phone self-checks on the emulator |
| iOS | 32 Swift component tests and seven native simulator journeys pass; first-tap Garage export is corrected. An arm64 device IPA builds; public download requires signing |
| Source boundary | Ten policy regressions pass. Reviewed original sources/assets only; private reports, captures, provisioning profiles, keys and original STARLINK software remain excluded |

The 0.59 factory fix has **not** yet passed a physical head-unit test. Old bench
results did not establish its peer address. No private packet bytes are copied
into the public synthetic regressions. Repeat the parked-car startup test with
the new APK before attempting display, touch or app-level validation.

## Android 0.57 consolidation — 2026-11-27

The existing Android Garage, media adapters and independent STARLINK dashboard
now share the original app ID with an on-device recorder and developer view.
The old private apps are not bundled or required. Earlier protocol experiments
remain preserved separately; this is not a claim of complete MirrorLink, AirPlay,
CarPlay or iPhone parity.

| Check | Observed result |
| --- | --- |
| Android builds and lint | Both ABIs and test APK build; lint passes with no errors (existing advisory warnings remain) |
| Pixel 6 and x86-64 emulator component suites | Core, Garage, Apple-media decoder, Android integration, recorder and native navigation suites pass |
| HTTP contract | 61/61 on Pixel and 61/61 on emulator |
| Recorder regressions | Duplicate start, note sanitization, safe IDs, active-delete rejection, ZIP scope, interruption, byte/count limits and journal rotation pass |
| Phone-only recorder journey on Pixel | Start, private bench-test note, background operation, stop/save and actual Downloads ZIP verified; interrupted/saved outcomes stay distinct |
| Screen-off emulator recording | Fifteen passive samples over 70.7 seconds; bounded wake lock held during the test and released after the UI stop/save |
| Real Windows-to-Pixel Bluetooth bench | Five complete HTTP 200 responses, with earlier listener apps disabled |
| Wireshark cross-check | 157 RFCOMM frames in the test interval; 107 reconstructed IPv4 packets decode all five successful HTTP responses |
| Packaged launcher icon | Original adaptive icon rendered from the installed APK; round/themed resource available and reviewed |
| Private-data preservation | Older Lab/research data and current app records backed up before duplicates were disabled; no app data was cleared |
| Publication boundary | Ten regression cases pass; original-source audit excludes vendor applications, SDKs, captures, credentials and unreviewed binaries |

The radio peer is a synthetic Windows client, not the Subaru. The vehicle's
independent bootstrap, display, input, audio coexistence and reconnection remain
hardware checks. iPhone/Taurus playback and direct iOS transport are not verified
by these Android component tests. iOS development remains paused.

## Earlier results — 0.51-dev

Recorded 2026-11-26. Raw evidence remains private; only results are summarized here.

| Test | Result |
| --- | --- |
| Clean source-only Android build, JDK 17 / Gradle 9.4.1 / NDK 28.2 | Passed; both Android ABIs and test APK build |
| Rust protocol regressions on x86_64 Android emulator | 18 passed |
| JNI lifetime and local-route device tests | Passed on Pixel 6 and x86_64 emulator; 64 handle lifetimes each |
| Local HTTP contract tests | 51 passed on Pixel, 51 on emulator |
| Real Windows-to-Pixel Bluetooth transport | 112 complete HTTP responses, eight saved four-screen walkthroughs, no failed requests in this test |
| Radio reconnect and full app-process restart | Passed in that Bluetooth test |
| Legacy STARLINK applications | Stopped during the independent transport test |
| Interactive emulator with JavaScript disabled | Four screens, three confirmed touches, phone-data read and saved result verified |
| Phone-only private report export | ZIP integrity and own diagnostic contents verified |
| Publication-boundary and inventory regressions | Nine tests passed |
| Final Bluetooth keep-alive check | Timestamp, launcher POST and version succeeded on one TCP connection |
| Final closed-connection burst | 32 further HTTP responses completed |
| Offline transport metadata | Radio counters and source labels verified; bootstrap body excluded |

The radio run lasted approximately 128 seconds. It used a synthetic Windows peer,
not a Subaru emulator or the actual car. The final build also adds rejection of
control characters in paths and correct parsing of comma-separated Connection
tokens; those changes have targeted device regressions.
The app-owned offline diagnostics were then tested with a further 35 real-radio
transactions and a three-file private ZIP export. The byte counters were nonzero,
and synthetic bootstrap-body markers were absent from the saved metadata.

The deeper tests reproduced and fixed overlapping TCP reassembly and premature
active-flow exhaustion after completed closes. A listener-start intent delivered
to an existing activity is now handled, and the private test recorder checks the
listener's actual readiness rather than process existence.

**Still required:** run the independent app against the actual FB856UM head unit.
Verify its bootstrap, dashboard, three confirmed touches, saved result, appearance
changes and Bluetooth reconnect. Earlier car HTML delivery through a different
research runtime is not proof that this new app passes those checks.

This is a development preview. It is not feature parity with the discontinued
STARLINK app, and music, calls, messages, navigation and an iOS application are
not implemented by this release.


## 0.53 dashboard app development

- Android app and instrumentation builds complete for arm64 and x86-64.
- Emulator integration fixtures reached a real Android MediaSession callback and
  delivered exactly one confirmed RemoteInput reply to a synthetic receiver.
  Repeated and stale confirmations were rejected. No real SMS or call was sent.
- Intent construction, Maps query encoding, general-notification bounds and
  filtering, disabled-sharing cleanup, existing-notification reseeding and private
  report exclusion have targeted component checks.
- The local-route suite passes 61 checks on both the emulator and physical Pixel.
  Personal preview routes require an app-private session.
- Pause, leave and launcher-reopen reached Ready on the emulator.
- The legacy browser preview renders the dashboard at 800 by 480 without scripts.
- macOS CI passes ten Swift component tests, an unsigned Apple SDK simulator
  build and a cold iPhone-simulator launch. See the
  [iOS check run](https://github.com/GoldenDiamondPE/SubaruBridge/actions/runs/45930187043).

These are component and bench observations. Actual Spotify account playback,
Google Maps notifications, Bluetooth audio, phone/SMS delivery, physical iPhone
behavior and the new independent transport on the Subaru still need separate
verification. The earlier private research adapter's car result is not a result
for this implementation.

## 0.54 Android and Apple media foundation

- Both Android ABIs compile. Android CLI identifies the artifact as 0.54-dev / 54.
- The 26 Rust tests pass on Windows x86-64, native Apple-silicon macOS, the x86-64
  Android emulator and the physical arm64 Pixel. Eight cover the new AMS decoder;
  the 18 existing protocol regressions remain passing.
- The same original Rust library compiles for the arm64 iPhone target. This is a
  component build, not a new iPhone app or hardware transport test.
- Android instrumentation on Pixel and emulator passes decoder/JNI lifetime,
  metadata/capability/session cleanup and MediaSession tests, including controls
  reaching a real synthetic Android session. Stale targets and replay are rejected.
- The script-free local HTTP suite passes 61 checks on each Android device.
- Notification access was initially off on the Pixel. After normal on-screen
  permission setup, its full Android integration suite passed.

The iPhone GATT client, normal LE pairing, Taurus playback and simultaneous car
audio/data remain **hardware verification required**. No Taurus APK/IPA, patched
player code, audio stream, credential or personal capture is part of this source.

## 0.55–0.56 integrated Garage and ownership summaries

Recorded 2026-11-27. Tests use isolated fixtures or explicitly synthetic emulator
records. They do not add fictional history to the owner's phone Garage.

| Check | Observed result |
| --- | --- |
| Shared Rust core | 76 cases passed on Windows, native Apple-silicon macOS, physical arm64 Pixel and x86-64 Android emulator: 44 ownership, 6 analytics, 8 Apple-media decoder and 18 protocol cases |
| iPhone architecture | The same original Rust core compiled for arm64 iPhone; this is not a native iOS Garage screen or an iPhone transport result |
| Android build | 0.56-dev / version code 56, both ABIs and test APK built; inspected and installed with Android CLI |
| Full Android component/UI fixtures | Passed on Pixel and emulator: atomic persistence, interrupted/rejected writes, future/corrupt/deep JSON preservation, backup/conflict handling, concurrent saves, escaped exports, time-zone/unit/locale conversion, native forms and read-only summaries |
| Existing integrations | Existing JNI lifetime, media callbacks, confirmed synthetic notification reply, stale/replay rejection, Maps/call/SMS intent construction and notification bounds remain passing; no real call or SMS was sent |
| Script-free HTTP contracts | 61 passed on the final build on each Android device |
| Normal emulator UI | Created a demo vehicle and confirmed reading, saved one two-item service visit, recorded a completed manual trip, and viewed estimated mileage and the native summary chart |
| System file picker | Exported the demo Garage JSON and imported the same file; the saved revision and record counts did not change and the two-item visit was not duplicated |
| Local reminders | A counts-only maintenance notification appeared for the sample overdue records; its daily alarm was registered and restored after emulator reboot; reminders were switched off afterward |
| Visual inspection | Reviewed native phone screenshots and fixed unthemed navigation/chart controls plus content scrolling under the system status bar |
| Public design demo | Original source templates rendered at desktop and phone widths; theme/layout selection, app navigation, browser-only play/pause, safe directions feedback and screenshot selection were checked |
| Publication boundary | Ten regressions passed, including exact-byte enforcement for the individually reviewed synthetic screenshots; proprietary/private material stays excluded |

The 18 normal-condition manufacturer rules retain their official Subaru table
source and explicit applicability. Severe-condition footnotes, critical technical
specifications and parts compatibility are not guessed. Unknown service history
remains unknown; costs and mileage explain their recorded coverage.

**Still outstanding:** independent physical Subaru bootstrap, rendering, touch
and reconnect; iPhone/Taurus GATT playback; extended physical-phone idle reminder
timing; native iOS Garage; automatic GPS trips; read-only OBD-II/live telemetry;
receipt attachments and encrypted backups. The website is a design preview, not
a connected vehicle test or a claim of complete CarPlay/STARLINK feature parity.
