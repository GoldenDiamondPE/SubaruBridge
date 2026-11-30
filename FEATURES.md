# Feature status

The original Android transport and old private research-adapter car result are
different implementations. Neither a simulator pass nor a delivered media command
is evidence that the independent app works on the Subaru.

| Area | Current implementation | Verification still needed |
| --- | --- | --- |
| STARLINK | Independent Android RFCOMM / Rust SLIP-IP-TCP-HTTP, script-free UI, touch/result routes; 0.64 fixes reproduced response stalls and adds a ten-second seconds-clock refresh | Owner confirms initial 0.59 rendering with input/layout faults; current physical touch/refresh/reconnect remain required |
| Android connection recovery | Service-owned listener/session retries, Bluetooth off/on recovery, persistent Pause, bounded renewable session power and independent loopback fallback; Android 17 emulator lifecycle checks | Actual head-unit reconnect and long-drive observation |
| Unified Android workspace | One existing app ID for Garage, dashboard, integrations, head-unit checks, phone self-checks, original icon and developer mode | Earlier experimental MirrorLink/AirPlay/CarPlay receiver paths remain separate; iOS has native unified navigation; direct accessory transport remains separate |
| On-device diagnostic recorder | No-root foreground recording, private notes/markers, event timelines, explicit ZIP export; 10-minute/1-MiB sessions, 12-session retention, interrupted-run recovery | Metadata only; exact Bluetooth/USB packets need privileged external capture. Android scheduling and power behavior vary |
| Passive USB lab | USB state/accessory and interface counts, phone resource/permission samples, system settings links | Does not change USB functions or establish MirrorLink registration/certification |
| Android music | Generic MediaSession provider selection, advertised controls, toggle-only support, session-bound forms, metadata/timing | Real music apps and audio routing; streaming-provider capabilities vary |
| iPhone / Taurus music | Experimental Android AMS client, optional extended track reads, shared Rust decoder, separate source choice and bounded reconnect | Real iPhone pairing, service exposure, Taurus metadata/controls and car coexistence |
| iPhone companion | Native unified workspace and Garage; opt-in encrypted BLE route/battery service; existing bond delivered real companion data on Pixel 0.63 | Fresh-bond setup, route guidance, background/lock behavior and direct car transport |
| Direct iPhone connection | iOS 0.66 real EASession stream adapter, listen-only mode, shared Rust responder, factory absolute-URL fix and handshake counters | Real Subaru accessory protocol/exposure/authorization, iPhone framing, physical display/touch/reconnect; default protocol declaration remains empty |
| iPhone connection inspector | Android 0.63 expandable channel health, receive age, operation results and a bounded 40-event private timeline; compact summaries join opt-in recordings | Real iPhone discovery/authorization traces and physical reconnect verification; no packet capture or vehicle telemetry |
| Maps | Android notification directions; iPhone SubaruBridge-owned Apple Maps guidance, full Maps URL destination input and text-only route relay | Real phone navigation and head-unit rendering; no embedded live maps or interception of another iPhone app's running directions |
| Calls / messages | Android dialer/composer, confirmed notification replies; native iOS prompts/composer; Android 0.65 opt-in iPhone SMS/iMessage previews and incoming/missed-call/voicemail cards | Real iPhone ANCS authorization/delivery, caller details and Subaru refresh; no arbitrary inbox read or call-audio interception |
| Notifications | Android opt-in bounded memory feed; iOS app-owned local notifications; session-only ANCS text/call consumer on the shared GATT connection | [iPhone notification bench test](docs/iphone-notifications-065.md), privacy settings and factory hands-free coexistence |
| Ownership | Native Android and iOS Garage; private atomic storage, confirmed/approximate readings, correction trail and shared versioned Rust calculations | Physical iPhone validation; future business-schema migrations |
| Maintenance | 18 sourced rules with item-specific severe exceptions; offline fluids/capacity/torque/plug/tire references; uncertain history and owner intervals | Other vehicles/markets, exact VIN-specific filter fitments and CVT service fluid |
| Service book | Multi-item visits, dates/ranges, DIY/provider, cost breakdown, part/warranty notes, private photos/PDFs, search and printable history | Richer verified VIN-specific parts database |
| Maintenance reminders | Opt-in daily Android inexact alarm and local notification; configurable lead times and snoozes; saved changes trigger checks; unknown history and archived vehicles excluded | Physical notification and accelerated deep-idle receiver checks passed; reboot verification recorded in release testing; overnight delivery remains observational; iOS local calendar reminders implemented; physical delivery remains to test |
| Trips / fuel / expenses | Completed manual trips, reconciled estimates, full/partial/missed fills and derived operating/financing totals; editable records | Automatic GPS, routes, richer analytics and safeguards for auto recording |
| Ownership summaries | Shared monthly/yearly distance/cost/fuel charts, purchased-fuel and measured-cycle cost, recent confirmed-growth estimates; partial coverage remains explicit | Configurable widgets, cross-period comparisons and complete-cost coverage |
| Data ownership | Complete ZIP/optional encrypted SBBK backups with receipts, native conflict review, tested v1 storage migration, legacy JSON, CSV and printable HTML | Future platform adapter, CSV/GPX import and additional schema migrations |
| Themes / app SDK | Editable original dashboard configuration/templates | Versioned sandboxed packages, permissions and richer simulator |
| Media skins / virtual CDs | Planned on the common provider model | Provider APIs, content rights, actual rendering and verified parked restrictions |
| OBD-II / black box | Bounded local phone/transport recording and iPhone connection-health summaries; optional read-only vehicle telemetry design | Compatible OBD-II hardware, verified telemetry sources and platform permission/storage tests |
| MirrorLink / Pi / scrcpy | Earlier development copies preserved | Certification and descriptor acceptance remain unresolved; separate experiment |
| CarPlay | Research only | Receiver hardware, licensing/authentication and verified display path |

Android 0.60 corrects a reproduced legacy-browser layout that covered taps,
passes native browser-to-app touch tests, and fixes immediate startup
cancellation and backup screen recreation.
The [bug backlog](docs/android-060.md) separates verified app fixes from pending
physical-car checks. Version 0.61 adds the experimental iPhone/Pixel companion;
see [setup, implementation and limits](docs/iphone-companion-061.md). Hardware
verification remains distinct from the component and simulator checks.

## Remaining platform scope

| System | Next deliverable and dependency |
| --- | --- |
| Ownership analytics | Monthly/yearly trip/cost/fuel charts, purchased-fuel summaries, measured cycle fuel cost and labeled mileage forecasts implemented; comparisons and user-arranged widgets remain |
| Maintenance references | Verified 2017 US notes and offline specifications implemented; extend exact VIN-specific parts fitment, other model years/markets and manufacturer revisions |
| Attachments and backups | Implemented on Android 0.58 with transaction, corruption, stale-review, migration and encryption tests; iOS implementation deferred |
| Automatic trips | Explicit location/background permission, vehicle selection, battery-efficient GPS, route/parking storage and GPX; platform and device checks |
| Read-only diagnostics | Optional supported OBD-II hardware, verified PID support, DTC/readiness history and gauges; no ECU writes or code clearing |
| Black box | Phone/transport recordings and iPhone connection-health summaries implemented; extend only with verified telemetry sources, retention and privacy controls |
| Head-unit dashboard | Ownership widgets, media apps, notification grouping and static fallbacks; independent car render/touch/reconnect evidence |
| Media expansion | Provider capability model, queues, virtual CDs, skins, radio/self-hosted sources and listening history; official APIs, rights and parked-state limits |
| Screensavers and wheel shortcuts | Idle/static clock designs and event inspector first; verified rendering/input and a trusted parked signal for animations |
| App ecosystem | Versioned manifests, restricted permissions, original examples and simulator; compatible distribution on both mobile platforms |
| Native platform integration | Signed iOS Garage checks, Android/iOS widgets and automation; platform-specific APIs and signed device testing |
| Protocol tools | App-owned iPhone connection event inspector implemented; capture import/redaction, packet decoding and replay remain future work |

This is an incremental development backlog. A planned system is not described as
implemented merely because a placeholder, model or simulator exists.

Shared data formats and Rust calculation/protocol code are preferred where they
help both platforms. Native adapters remain necessary. Android notification
access, arbitrary Classic RFCOMM and third-party media-session control must not
be presented as ordinary iOS-app capabilities.

See [the roadmap](ROADMAP.md) and [platform details](docs/apps.md).

The immediate focus is the [0.64 head-unit input/refresh check](docs/android-064.md).
The latest phone relay observation does not establish Subaru touch or audio.
