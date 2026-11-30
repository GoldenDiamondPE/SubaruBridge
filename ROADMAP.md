# Development roadmap

Preserve the working Android, basic iOS and earlier private research paths.
Build the ownership system into SubaruBridge; do not create a separate tracker.

Android 0.57 consolidates everyday Garage, dashboard, integrations and diagnostic
recording in one app. The former root-ADB-armed recorder is replaced by bounded,
opt-in app metadata recording. Duplicate research apps can remain disabled with
their private data preserved. The original icon, recorder guide and remaining
experimental migration boundary are documented in [One Android app](docs/unified-android.md).
iOS 0.57 now includes the native unified workspace, shared Rust Garage and local
dashboard/diagnostic adapters. Complete signed-phone checks before claiming parity
in everyday operation. Direct iPhone-to-Subaru transport remains a separate milestone.

Current work prioritizes Android reliability and a matching iPhone companion.
The owner also requested a direct iPhone route. iOS 0.66 implements an accessory
stream adapter and fixes a startup URL rejection reproduced from the Android
handshake shape. The car must expose a usable Apple data protocol before this
can replace the Pixel; see [direct connection inference and test](docs/iphone-direct-066.md).
The immediate priority is physical head-unit touch and live display updates.
Android 0.64 addresses reproduced TCP response stalls and adds stronger transport
and browser checks; the [focused parked-car test](docs/android-064.md) gates further
head-unit claims. Broader feature expansion follows this input/display work.
Version 0.61 implements encrypted route/battery sharing and an optional AMS music
client on the same connection. Physical pairing, Taurus, background recovery and
factory audio coexistence are the next verification gate; see [the companion
guide](docs/iphone-companion-061.md). Direct iPhone transport remains unverified.
Track resolved bugs and physical verification in the
[Android 0.60 backlog](docs/android-060.md). A fresh car result gates further
head-unit compatibility claims.

Android 0.63 completes the first iPhone connection-inspector slice: expandable
channel health and a 40-event app-operation timeline, included in explicit private
exports. Opt-in recording adds five-second health summaries. Directions refreshes
take priority over optional extended music reads. These are app-owned connection
observations; decoded packet import/replay and vehicle telemetry remain future work.
The companion wire format is unchanged and works with the iOS 0.62 candidate.

Android 0.65 implements the receiving slice of iPhone texts and call alerts using
Apple's public ANCS service on that connection. Synthetic protocol/state, queue,
failure-isolation and dashboard checks are in place. The next gate is normal iOS
authorization and an actual incoming text/call, followed by parked Subaru display
and factory-audio checks. Garmin's public notification setup informs the permission
guide; no private Garmin protocol or watch identity is used. See
[notification setup and verification](docs/iphone-notifications-065.md).

1. **Media and STARLINK reliability:** fix reproducible Android player/control
   faults; bench-test the iPhone AMS adapter with Taurus; then test independent
   Subaru display, touch, audio coexistence and reconnect. Record evidence per layer.
2. **Ownership foundation:** the Android Garage now uses shared Rust vehicle,
   odometer, uncertain service history, maintenance, fuel and expense models,
   with atomic storage and explicit backup/restore. The native iOS adapter now
   uses the same engine and records-only backup format. Android 0.58 adds tested
   storage migration, receipts and complete/encrypted reviewed backups; those
   archive and receipt adapters remain subsequent iOS work.
   Ownership remains usable without a car.
3. **Authoritative maintenance:** Android 0.58 includes verified 2017 booklet
   notes and offline manual specifications. Extend exact VIN-specific filter/CVT
   fluid fitment and schedules for other vehicles. Unknown history stays unknown; estimates stay labeled.
4. **Everyday companion:** Android 0.58 implements reviewed/encrypted complete
   backups, receipts, clearer reminder diagnostics, fuel cost and mileage forecasts.
   Retain overnight reminder observation and extend cross-period comparisons.
   Custom maintenance, service-book details, lead times, snoozes and manual trips
   plus recorded monthly/yearly distance/cost charts are implemented; automatic GPS/routes follow
   explicit permission and battery-budget testing. Do not infer live ECU data.
5. **Infotainment framework:** capability-driven dashboard/widgets, provider-specific
   media features, configurable themes, virtual CDs, notifications and static
   fallbacks. Gate distracting features on reliable parked status.
6. **Cross-platform work:** preserve native Apple and Android conventions; share
   models and logic. Verify the ANCS text/call consumer with real iPhone notifications.
   Keep app-owned notifications, audio and telephone functions as separate adapters.
7. **Extensibility and advanced data:** documented restricted app/widget/theme SDK,
   richer desktop simulator, selective black-box recording and optional read-only
   OBD-II. Keep sensitive records local and access scoped.
8. **Other protocols:** resume MirrorLink and optional Pi/CarPlay bridge research
   when it can answer a specific question. No firmware or safety bypasses.

An iOS port is a first-class target, but feature availability follows verified OS
APIs and accessory capabilities. No physical test result is inferred from mocks.
