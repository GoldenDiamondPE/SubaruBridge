---
layout: default
title: iPhone media test
---

# Test Taurus through the Pixel

## 0.63 connection inspector

On Android open **Apps & integrations → Show iPhone connection details**. This
shows companion freshness/receive age, music readiness, discovered services,
update counts, the last failed operation and the latest 40 app connection events.
The timeline rotates in memory and is lost on process restart. Save it using
**Tools → Export private report** after a failure. Entries identify an attempt,
relative time, stage, public operation label and GATT result; they contain no
phone names/addresses, raw attributes, route text or track metadata.

For longer observation, start **Record & diagnose → Start recording**. The existing
five-second phone samples now include compact iPhone health summaries, without
duplicating the whole 40-event timeline into every sample. Existing ten-minute,
one-MiB and twelve-recording limits still apply. This does not capture every
Bluetooth packet or establish physical pairing success. Android 0.63 retains the
same route/battery wire format as iOS 0.62.

## 0.62 recovery candidate

Start with directions/battery only so optional Apple Media Service access can be
checked separately. On Pixel enable **Navigation directions** and leave the car
listener Ready. On iPhone enable **Share with Pixel**, then use **Find iPhone
companion** on Pixel and confirm ordinary OS pairing. The iPhone's **Snapshots
read** counter should increase and Pixel should show **iPhone companion data
received**. A route is not required for the first battery/status exchange. Keep
the iPhone app visible for initial discovery. A successful subscription alone is
not proof of a decoded snapshot.

Then enable Music controls and select iPhone media on Pixel. If music authorization
fails, directions should continue. The 0.62 report records public service presence,
companion readiness, the last operation, and the last failed operation/GATT result;
no track text, route text or peer address is added. A failure at
`service-changed-subscribe` is optional and should no longer disconnect the link.
After five disconnect retries, explicitly reconnect from Apps & integrations.
**Connect paired iPhone data** can reconnect directions while Android music stays
selected. Discovery does not change your music source.

When testing later, record the iPhone snapshot count, Pixel's exact status, whether
Maps shows the planned route, and whether enabling music interrupts directions.
Export the Pixel's private report after a failure before restarting the app.

## Existing media bench procedure

This is a phone bench test first. A successful phone test does not establish
Subaru compatibility. Android 0.61 contains the experimental client and companion
discovery. No Taurus modification or account credentials are used. Install the
matching iOS companion to test encrypted discovery and route/battery sharing.

## Before the car

1. Open SubaruBridge on the Pixel. Allow Nearby devices if requested, enable
   Bluetooth, and leave the car connection **Ready**. Keep both phones unlocked.
2. Open **Use iPhone with your Pixel** in the iOS companion and enable sharing.
   On the Pixel choose **Find iPhone companion** and confirm normal Bluetooth
   pairing on both phones. Keep the iPhone app visible during discovery. If the
   pairing cannot complete, record that result; do not change accessory identities.
3. Open Taurus on the iPhone and start a track you are allowed to play. Check that
   the iPhone's own Now Playing controls show its title and Play/Pause state.
4. In SubaruBridge, open **Apps & integrations**. Enable **Music controls** and
   choose **iPhone media · experimental**. The existing companion connection is
   reconfigured. The paired-device picker can also reconnect a previously bonded
   phone (**Connect paired iPhone data** in 0.62). Confirm any normal Bluetooth authorization prompt.
5. Wait for the status. Record the exact message if it times out, cannot discover
   Apple Media Service, or returns a GATT error. These results concern the
   phone-to-phone connection, not the Subaru.
6. Open the Pixel's dashboard preview, then **Music**. Compare title, artist,
   album, state and position with the iPhone. Shortened text should be marked.
7. Try one offered control at a time: Pause, refresh and verify the iPhone paused;
   then Play, Next and Previous when offered. Record missing controls rather than
   assuming a button exists. Do not infer audio delivery from a successful request.
8. Switch to a different iPhone music app. An old Music-page form must be rejected
   if the reported player changed. Refresh to use the new player's controls.
9. Disconnect iPhone media. Refresh Music: old metadata and controls must disappear.
   Reconnect and confirm that old forms remain invalid.
10. Select Android music again. The Android player must work independently; a
    failed iPhone connection must never silently control it.

## Parked Subaru follow-up

Only after the phone bench works, pair the iPhone for the car's normal media and
hands-free audio, keep the Pixel's STARLINK connection, and test whether this
particular head unit permits both roles. Verify actual sound, Pause/Play and
reconnection independently. Leave factory restrictions and firmware intact.
Do not test calls or messages as part of the media check.

## Results to return privately

- Android build and both OS versions; Taurus version.
- Which pairing and connection steps completed; exact status/error.
- Whether title, artist, state and each offered command matched the iPhone.
- Whether the iPhone exposed AMS; whether a shortened-text marker appeared.
- Whether disconnect cleared content and stale commands were refused.
- For the separate car test: audio source, head-unit outcome and port if used.

Keep screenshots containing track history, paired-device names or notification
content private. This adapter's status includes accepted/rejected update counts;
the private report also includes its last GATT result and public characteristic
property bits. It does not export raw Bluetooth attributes or song history.
Export the report before force-stopping the app; the media status is held in memory.

A Classic Bluetooth pairing alone may be insufficient: AMS needs a working LE
bond and access to the iPhone's GATT database. Version 0.61 adds discovery of the
iPhone companion and normal LE bonding; service exposure still requires hardware
verification. A missing AMS service does not prove a Taurus problem. The route
service can remain connected independently. Service-solicitation advertising is
not included. Do not change Taurus, accessory identities or Subaru firmware.

For the separate route/battery, expiry and background checks, follow
[the companion guide](iphone-companion-061.md).

Reference: [Apple Media Service](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleMediaService_Reference/Introduction/Introduction.html).
