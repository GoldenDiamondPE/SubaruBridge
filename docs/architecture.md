---
layout: default
title: Architecture and limits
---

# Architecture and limits

```text
Paired head unit or synthetic peer
    Bluetooth Classic RFCOMM (Android)
    SLIP / IPv4 / TCP (Rust)
    Bounded HTTP framing (Rust + Java)
    Explicit local routes (Android)
    Original HTML/CSS dashboard + private result journal
```

Android's secure RFCOMM listener uses service UUID
`4213882b-44b9-45f4-ac4f-2c682bc800a7`. Only bonded peers are accepted.
Factory captures establish phone `192.168.1.1`, head unit `192.168.0.1`, HTTP
port 80. The older `192.168.1.2` address belongs to the synthetic bench client.
The original 0.58 stack incorrectly allowed only that bench address. Android
0.59 accepts either verified address and pins the first valid peer to one
Bluetooth session; replies and checksums use that peer. Unknown addresses and
mid-session address changes remain rejected.
These addresses live inside the SLIP stream, not on the phone's Wi-Fi network.
The preview server binds only loopback, preferring `127.0.0.1:8009` and falling
back to an assigned loopback port on a collision. Preview URLs, origin checks,
authentication and developer checks follow that endpoint. It shares the route
handler but cannot prevent the independent car listener from starting.

The original Rust transport has a 4096-byte SLIP frame cap, 16 flows, bounded
receive/reorder buffers, fixed-length HTTP, checksums, segmentation, acknowledgments,
retries and a ten-second pending-handler timeout. It supports the observed
IPv4/HTTP path, not general IP routing or a complete operating-system TCP stack.
IPv6, IP fragmentation, TCP extensions and chunked request bodies are not supported.
More interoperability testing remains necessary.

Android owns Bluetooth permissions, a connected-device foreground service,
notification, socket I/O and a bounded active-session wake lock. `CarLinkLoop`
owns cancellable listener/session recovery and waits through Bluetooth off/on
changes within the service. Explicit Pause is persisted and checked on restart.
`SessionPower` renews a twenty-minute lease every five minutes of an active
session; synchronized close prevents a timer from reacquiring a finished lease.
Renewal is regression-tested with a controlled clock; a real multi-hour drive
remains an observation to collect.
No root is needed for this transport. Rooted logging is separate and optional.

The local launcher handles the observed lookup, timestamp and absolute-form POST
without calling a retired cloud service. This is a new local application, not a
reimplementation of vendor identity or credential validation. Queries and bootstrap
bodies are not logged; event journals store only explicit diagnostic fields.
The private journal is capped at 1 MiB, rotates one previous journal and reports
storage failure rather than claiming an unsaved result succeeded.

An additional app-owned metadata journal is separately capped at 1 MiB. It stores
connection stages, byte counts, allowlisted route categories and response status,
with preview/Bluetooth source labels. It never records packet payloads, bootstrap
bodies, header values or device addresses. A full or unavailable metadata journal
is flagged in the exported report. These summaries cannot replace a raw HCI trace
when exact framing details are required.

The shared Rust C API returns owned byte buffers; the adapter must free each
once using the library function. Handles are registered rather than exposing raw
engine pointers. JNI copies bytes and releases buffers on the Android boundary.
The native iOS companion is developed separately. A small dependency-free Rust
AMS decoder also exposes a C API for the Android JNI adapter and future platform
adapters. It validates bounded entity updates without opening sockets or reading
device data itself.

## Unified diagnostic recording

`DeveloperActivity` provides the recorder and optional developer view within the
same APK. `RecorderService` is a user-started, ten-minute data-sync foreground
service for local log processing. A bounded partial wake lock keeps the chosen
test sampling while the screen sleeps; it is released on stop and expires after
the test limit. `SessionRecorder` stores schema-1 JSON/JSONL in app-private files,
caps each run at one MiB and retains twelve runs. Process death is recovered as
interrupted. Transport/check events, passive five-second samples and manual notes
remain distinguishable. No raw Bluetooth/USB capture is represented as collected.

`BoundedJournal` flushes the latest current/previous metadata and connection-check
journals. Report export includes those bounded files and the diagnostic sessions;
it excludes Garage storage, preview credentials and system captures. The phone
self-check uses isolated engine state and loopback requests; it sends nothing to
the physical vehicle. See [the unified Android guide](unified-android.md) for the
feature mapping, older-app boundary and portable event format.

Android's foreground-service requirements are documented by
[Android Developers](https://developer.android.com/develop/background-work/services/fgs/service-types).

## Vehicle ownership

The native Android Garage is independent of the Bluetooth service and HTML
router. `OwnershipStore` loads the sole versioned JSON state from the app's
no-backup private directory and sends a bounded command through JNI to
`sb_ownership_execute`. Rust validates the entire state, applies the command,
calculates summaries and returns the new state. Only successful changes are
committed atomically. App worker threads serialize file transactions; forms do
not perform disk or Rust work on the main thread.

No vehicle records enter HTTP routes or connection report journals. The owner
explicitly chooses backup/import destinations through Android's document picker.
Local notifications use a separate opt-in receiver and deferred daily inexact
alarm. They contain counts, rather than vehicle identifiers or private notes.
See [the shared model](../VEHICLE_DATABASE.md) and [ownership details](../OWNERSHIP_FOUNDATION.md).

## Media providers

The head-unit music page consumes a provider-neutral snapshot: source, opaque
session target, text metadata, timing, truncation state and offered commands.
Android MediaSession and the experimental iPhone AMS client supply that model.
Choosing iPhone media never falls back to an Android session. Action forms bind
their one-use grant to the displayed session. Replacing the selected player or
disconnecting invalidates the target.

The iPhone adapter uses a user-selected bonded device and serialized GATT
operations with connection/operation timeouts. Service changes clear the session
and require rediscovery by reconnecting. Commands are rechecked immediately
before sending and are never automatically retried. Stopping the car foreground
service closes the iPhone connection. Raw attributes, track titles and device
identifiers are excluded from the diagnostic journals.

This is a metadata/control connection, not an audio bridge or a general iOS
notification interface. Physical iPhone service exposure and car audio coexistence
remain separate verification tasks.

## Ownership storage additions in Android 0.58

A version-2 AtomicFile envelope keeps the Rust state and receipt metadata in one
source of truth. Receipt blobs use validated SHA-256 filenames; no imported
path is used. Native GarageDataActivity handles system file selection, private
PDF/image preview, complete/records-only export, password entry and conflict
review. Crypto, copying, decoding and Rust validation run on worker threads.

Pure Rust previewImport/applyImport preserve the odometer audit and currency
semantics. Android adds receipt identity and storage-generation checks. Complete
backup restore stages and verifies all blobs before atomically committing the
manifest. The shared business format remains independent of Android UI/storage
APIs; iOS receipt/encrypted-archive adapters remain subsequent work. See [the versioned format](ownership-backup-format.md).
## iPhone route/battery companion

Version 0.61 keeps the existing Android car transport and adds a narrow BLE
companion adapter. iOS publishes an encrypted read/notify characteristic; Android
uses system companion discovery and normal OS bonding. A shared strict Rust
snapshot schema validates both Swift serialization and Android JNI decoding.
Notifications invalidate a snapshot; serialized reads and a ten-second heartbeat
retrieve it. Sequence checks, 30-second monotonic expiry and disconnect cleanup
prevent old route data being represented as current. No coordinates or route
history cross this boundary. The route model is transient and does not duplicate
the Garage database.

The same Android GATT operation queue hosts optional Apple Media Service access,
extended attribute reads and service-change rediscovery. Directions do not depend
on music authorization. Read-only head-unit pages refresh without replaying
actions. Native iOS MapKit and location adapters supply explicitly started
guidance; they do not read another app's navigation. See [the wire format, privacy
and hardware limits](iphone-companion-061.md).

## Native iOS unified adapter

The iOS Swift package imports the same original Rust static library through a
small C module. OwnershipCore preserves integer JSON, validates before native
parsing and frees each returned buffer. GarageRepository uses one private file,
a transaction lock, atomic replacement, revision checks and the shared records-only JSON backup
format. Unsupported or corrupt files are preserved rather than reset.

Native SwiftUI Garage forms and charts operate independently of connectivity.
Notifications schedule local calendar checks from saved records; automatic live
mileage is not assumed. The loopback Network/WebKit preview uses the original
HTTP routes with scripts disabled. No Garage or credential routes are exposed.
The recorder uses monotonic elapsed session time, protected bounded files and
explicit ZIP export; it saves on backgrounding instead of pretending iOS has
Android's general foreground service. Accessory inventory is read-only pending
verification of an authorized iPhone data protocol and its framing.
