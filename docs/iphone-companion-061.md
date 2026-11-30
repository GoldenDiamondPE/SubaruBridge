---
layout: default
title: iPhone companion setup
---

# iPhone directions and music through the Pixel

iOS 0.66 retains this Pixel companion connection and adds a separate
[direct accessory investigation](iphone-direct-066.md). iOS 0.62 remains compatible
with the Pixel; a direct Subaru link still needs its own protocol/hardware test.

Version 0.61 adds an experimental, local Bluetooth connection between the native
iPhone companion and the Android STARLINK app. The Pixel remains the car's data
connection. Neither phone needs a computer during normal operation. Physical
phone pairing, Taurus playback and simultaneous car audio still require testing.

The iOS 0.62 candidate includes this connection plus recovery and diagnostic
fixes. Android 0.65 adds an opt-in [iPhone notification consumer](iphone-notifications-065.md),
while retaining 0.64's transport/refresh fixes. Android 0.63 added a live connection inspector and prioritized directions
reads over optional music metadata, alongside the 0.62 disconnect-ordering and
location-age fixes. Start with the
[directions/battery bench](iphone-media-testing.md#062-recovery-candidate) before
enabling optional iPhone music. Physical pairing remains unverified.

## Included

- System companion-device discovery on Android and normal Bluetooth bonding.
- An opt-in, encrypted iPhone service for route instructions, destination,
  remaining distance, estimated time and phone battery/charging state.
- Apple Maps route planning in SubaruBridge, with user-started location guidance,
  off-route indication and location updates stopped on arrival or explicit Stop.
- Import a destination address or full Apple/Google Maps URL. Short links are
  rejected rather than fetched. Guidance is calculated by SubaruBridge using
  Apple Maps; another app's running navigation is not intercepted.
- Apple's optional Media Service (AMS) on the same connection for the active
  iPhone player's metadata and advertised controls. Taurus is a hardware test
  target, not a confirmed supported player. No Taurus or Spotify code is bundled.
- Optional extended AMS reads for shortened track details; unsupported reads
  leave the previous marked-shortened value intact.
- Remembered, user-enabled companion sharing; bounded Android reconnect after a
  link disconnect, service-change rediscovery and reconnect when the car listener
  resumes. Explicit Disconnect disables Android automatic reconnect. A setup or
  operation failure can still require a manual reconnect.
- Text-only head-unit directions and music pages refresh their read-only view
  every ten seconds. Action results never refresh a submitted command.
- Turning off music or switching to Android music preserves the independently
  enabled directions connection. Denied optional AMS access leaves directions
  available. Data disappears on disconnect or expiry.

## Phone setup

1. Install Android 0.65 and compatible iOS 0.62 candidates. The iOS device IPA requires normal signing for
   your phone; it is not a universal, directly installable IPA.
2. On the Pixel, allow Nearby devices, resume the car service on Home and enable
   **Navigation directions** in **Apps & integrations**. Keep the Pixel unlocked
   for personal dashboard content; locked-phone privacy gating still applies.
3. On iPhone, open **Home → Use iPhone with your Pixel** and enable **Share with
   Pixel**. Keep this screen open for initial discovery.
4. On Pixel choose **Find iPhone companion**, select the iPhone in Android's
   system chooser and confirm normal pairing on both phones. Report a refused
   bond or missing service instead of changing device identities.
5. In the iPhone screen enter an address or full Maps URL and choose **Plan route**.
   Allow location when asked, then plan again. Planning needs internet. Choose
   **Start guidance** for location-based progress; a preview is labeled separately.
6. Inspect **Maps** in the Pixel dashboard preview. Confirm the destination,
   instruction, distance, estimated time, battery and location age.
7. For music, enable **Music controls**, choose **iPhone media**, and start Taurus
   or another player on iPhone. The Music card shows the information and controls
   that iPhone actually exposes. Test one control and verify the phone responded.
8. Keep iPhone paired directly to the Subaru for factory music/call audio. Test
   whether the head unit can keep that audio role alongside Pixel STARLINK while
   parked. A metadata connection does not establish sound or hands-free audio.

Background Bluetooth advertising on iOS has discovery restrictions. Open the
iPhone app in the foreground for first discovery or recovery. The OS may suspend
or terminate apps; the implementation does not claim uninterrupted background
operation. Location guidance is active only after the user starts it and uses
the iOS location indicator. Routes are not restored after app termination.

## Wire format and privacy

Service UUID: `a3d5c1a0-24df-4a38-8c29-893c62137ef0`.
Snapshot characteristic: `a3d5c1a1-24df-4a38-8c29-893c62137ef0`.
The characteristic requires encrypted reads and encrypted notification subscription.
Only the session's first encrypted subscriber may read the companion snapshot.
Normal OS bonding is the authorization boundary; this is not an app-account or
cryptographic device-identity scheme.

Notifications are one-byte invalidations. Android serializes a subsequent GATT
read, including long reads, with AMS operations. iOS fixes the packet at offset
zero so a long read cannot mix two snapshots. Android also reads every ten seconds.
The UTF-8 JSON attribute is capped at 512 bytes and decoded by the same strict
Rust model on both platforms. Unknown fields, unsupported schemas, duplicates,
invalid types, units and lengths are rejected.

```json
{"schema":1,"sequence":1,"battery":86,"charging":true,"route":{"destination":"Synthetic library","instruction":"Turn left onto Example Street","distanceMeters":2500,"etaSeconds":360,"guidance":true,"ageSeconds":2}}
```

`route` and `battery` may be null. Sequence numbers must increase within a
connection; replayed packets do not renew freshness. Android expires snapshots
after 30 seconds using monotonic time. Guidance location age is independent of
Bluetooth freshness; 604800 indicates no recent guidance fix and displays as
unavailable. Distance and time remaining are estimates from progress on the
planned route, not a traffic-aware live ETA. Off-route status requests replanning
on the iPhone; automatic rerouting is not included.

The Pixel stores its chosen peer address privately for the requested reconnect.
Route text, iPhone battery and track details stay in session memory and are
excluded from diagnostic exports. Routes and coordinates are not saved to Garage,
and coordinates/route history are not sent to the Pixel. Apple receives the
destination/location necessary for its online route calculation. Android hides
personal dashboard data while locked. Disconnect, expiry or disabled sharing
removes the corresponding view. No cloud account, PC runtime, root or OEM app
is needed for this implementation.

## Remaining work

- Physical encrypted pairing, long-read behavior, AMS exposure and Taurus controls.
- Background/lock, Bluetooth-off/on and reconnect checks on both phones.
- Actual head-unit touch, layout and long-drive checks after the 0.60 fixes.
- Factory iPhone audio/hands-free alongside Pixel STARLINK data.
- ANCS SMS/iMessage previews and call alerts: Android consumer implemented in 0.65;
  [normal iOS authorization and incoming-event testing](iphone-notifications-065.md) remain required.
- Full map imagery, other apps' live directions, audio repeating, artwork and
  playlist browsing: not provided by this connection.
- Direct iPhone-to-Subaru transport: existing accessory inspector retained, but
  compatible factory protocol exposure remains unverified. It is not assumed to
  be an interchangeable substitute for the Android RFCOMM transport.

See [verified results](verification.md), [phone media testing](iphone-media-testing.md)
and [the feature backlog](https://github.com/GoldenDiamondPE/SubaruBridge/blob/feature/iphone-companion-061/FEATURES.md).
