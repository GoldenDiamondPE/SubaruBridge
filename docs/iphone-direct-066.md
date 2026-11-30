---
layout: default
title: Direct iPhone connection investigation
---

# Direct iPhone → Subaru candidate 0.66

iOS 0.66 adds a real External Accessory stream adapter behind the original shared
Rust packet engine. It is a connection investigation build, not a verified direct
Subaru replacement. The default build has **no confirmed Subaru accessory protocol
name**. A name genuinely advertised by the car, or supplied by its manufacturer,
must be declared in the signed app before a matching session can open. Installing
this IPA alone does not establish direct compatibility.

## What the Android handshakes establish

The retained November 25 Android original-app recording contains 81 reconstructed
IPv4 packets on the selected application channel, all TCP. The car initiates the
connection from the factory peer address to the phone's virtual HTTP endpoint.
The observed sequence is a TCP SYN/SYN-ACK/ACK, then absolute-form requests for
`/kvs/launcher_url_vehicle/` and `/timestamp/`. When launcher lookup returns 404,
the original app path attempts the retired backend through CONNECT and closes.
Later recordings establish the car's POST to the selected original local launcher.
Raw captures, original request bodies and device identifiers remain private.

**Inference:** the strongest first direct-iPhone experiment is to reuse the same
server-side SLIP/IP/TCP/HTTP engine behind an iOS-supported accessory data stream.
The car should initiate its request sequence; no speculative app preamble is
needed. The Android MicroServer SDP UUID identifies a Classic Bluetooth service,
not an Apple reverse-DNS accessory protocol. The selected Android SDP exchanges
do not establish the iPhone protocol name or its authorization/framing.

This investigation reproduced a concrete iOS defect: the Swift router rejected
the factory-style absolute local URLs with HTTP 400. The new regression failed
with five assertions before correction. The router now accepts absolute-form
requests only for its fixed local HTTP origin, while rejecting remote hosts,
credentials, other ports, fragments and malformed paths. Launcher lookup, clock,
local launcher POST and touch forms now pass through the iOS byte adapter and
actual Rust engine using original synthetic factory-shaped packets.

## What the new adapter does

- Opens one `EASession` only when the selected connected accessory advertises a
  protocol explicitly declared by the app. Session refusal remains visible.
- Schedules both streams on the main run loop, waits for opening, handles partial
  reads/writes and zero-write backpressure, bounds queued output, and advances the
  shared TCP timers. Disconnect/error/background closes streams and clears queues.
- Offers a listen-only mode that never instantiates a responder or sends app
  bytes, plus an experimental dashboard responder for the inferred framing.
- Displays stages and byte, SLIP-block, HTTP, launcher-lookup, timestamp, launcher
  page and check-form counts. A successful stream opening is not labeled as a
  successful Subaru screen or touch result.
- Shows a seconds clock and ten-second GET refresh on Home. Touch POST results
  have no automatic refresh, so they cannot replay a submitted action.
- Includes only stages/counters in diagnostics. Protocol names can be explicitly
  shared from the availability screen; raw packets and accessory identifiers are
  excluded from diagnostic exports.

The candidate requires the app in the foreground for the connection test. It
keeps the phone awake during an active session and restores the prior idle setting
when stopped. General background/locked-phone operation is not implemented by
this foreground test build. Native iPhone apps/Garage remain available; remote
head-unit app actions are a subsequent capability after transport is verified.

## Next parked-car test

1. Sign and install 0.66 normally, retaining the existing bundle identity for an
   update. Open **Connect directly to Subaru** from Home. No Pixel is involved.
2. Test the Subaru USB data port with a known data-capable cable, then test
   Bluetooth separately. Use **Inspect connected accessories**. The Bluetooth
   picker shows only iAP data accessories; ordinary audio pairing is a separate
   capability. An empty list is not proof of incompatibility.
3. If an accessory appears, inspect its advertised protocols and use **Share
   observed protocol names**. With no declared match, session buttons remain
   disabled rather than implying a connection. Build a candidate containing only
   a genuinely observed/supported protocol, then retest normal iOS authorization.
4. Once a match is available, begin listen-only mode and record whether streams
   open and bytes/SLIP blocks arrive when STARLINK opens. This checks the inferred
   framing before enabling the experimental dashboard responder.
5. In dashboard mode, check launcher lookup → timestamp → launcher page. Confirm
   visible Home clock changes, then three separate touch acknowledgments. Record
   the last HTTP result and queue progress if the screen stalls.
6. Check USB/Bluetooth disconnect and reconnect separately. Call/audio handling
   uses the Subaru's supported factory iPhone profiles; it is not an app-created
   audio relay. iPhone system-wide message/notification access does not follow
   automatically from the Android ANCS consumer.

## Configure a known protocol for a build

Place the observed reverse-DNS names in a private JSON array. Then on the Mac:

```sh
SUBARUBRIDGE_ACCESSORY_PROTOCOLS_FILE=/private/observed-protocols.json \
  bash ios/scripts/package-device.sh unsigned
```

The helper validates and deduplicates the names into a separate generated plist;
it does not change the tracked default, create authorization, or convert a UUID
into an accessory protocol. The resulting IPA still requires normal signing.
No accessory identity, authentication material or private vendor code is bundled.

Apple documents the [accessory stream model](https://developer.apple.com/documentation/externalaccessory),
[protocol declarations](https://developer.apple.com/documentation/bundleresources/information-property-list/uisupportedexternalaccessoryprotocols)
and [iAP-only Bluetooth picker](https://developer.apple.com/documentation/externalaccessory/eaaccessorymanager/showbluetoothaccessorypicker(withnamefilter:completion:)).
Manufacturer authorization and actual car interface exposure remain independent
of the inferred application handshake.

See [verification](verification.md) for recorded test results. The owner made the
Mac available but had no Subaru test available during this development session.
