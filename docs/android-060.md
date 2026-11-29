---
layout: default
title: Android 0.60 reliability update
---

# Android 0.60: startup cancellation and backup recovery

Install this APK over the existing app to retain its private Garage. Normal use
runs on the phone with no PC, root service or discontinued STARLINK app. This is
an Android update; the iOS build remains unchanged.

## Head-unit display and touch

The owner reports that **0.59 displays the dashboard**, but touch does not work
and white strips appear at the right and bottom. The photograph also shows the
sidebar covering content. This is partial physical rendering evidence; it is
not a successful touch or complete compatibility test.

Subaru's Gen 2 technical guide specifies **7-inch WVGA, 800 x 480**, for the
Fujitsu Ten navigation and display-audio family. Subaru bulletin 15-205-16R maps
the FB856UM faceplate to the 2017 Legacy/Outback display-audio unit. The earlier
owner-supplied chassis model is 13FSDANA-CA01; the resolution evidence is for the
matching factory family, not an independent lookup of that chassis label.

- [Subaru Gen 2 technical guide, display table, printed page 8](https://static.nhtsa.gov/odi/tsbs/2015/MC-10076137-2280.pdf)
- [Subaru bulletin 15-205-16R, revised 2020-12-21, faceplates on page 2](https://static.nhtsa.gov/odi/tsbs/2020/MC-10185092-0001.pdf)

An older WebKit test reproduces the photo's overlap: it treats the HTML `main`
element as inline. The sidebar covers the Music target and the page becomes
805 pixels wide in an 800-pixel viewport. Use a plain block container, explicit
legacy styles and non-interactive SVG artwork. The corrected home is 800 pixels
wide, every tile is exposed, and a shorter 800 x 400 viewport also fits. Long
list/developer screens retain scrolling with hidden scrollbar chrome.

A development-only old-browser check performs **nine native clicks** with
application JavaScript disabled during navigation. The Android app acknowledges
three touches, a phone-data read and a saved four-screen result. This validates
browser input through the app handlers; it cannot establish that the physical
head-unit digitizer/browser dispatches those same events. A new parked-car test
of 0.60 is required, especially if all controls remain unresponsive.

The firmware bulletin also lists touch-panel fixes. An applicable update might
help a factory touch fault, but firmware cannot replace the reproduced page fix.
The installed version and exact unit must be checked before considering a
firmware update. This APK does not modify the head unit's firmware.

## Other fixed bugs

- **Quick Resume then Pause could crash the app.** Reproduced through the real
  Android buttons: a pending foreground start was stopped before Android could
  promote it. Pause now queues a service command, and startup acknowledges its
  foreground obligation before processing the saved pause. A cancelled worker
  cannot stop its replacement or publish its connection state.
- **Rotating during backup preparation could break the next transfer.** The old
  screen's worker could delete the temporary folder inherited by the new screen.
  Transfer ownership now survives recreation. The new screen explains when a
  transfer should be retried; saved Garage records are preserved.
- **Window styling after a screen closes** uses the original view's insets
  controller and ignores finished screens.

The backup and immediate-cancellation regressions fail before their fixes and
pass afterward. All nine Android suites, 61 HTTP contracts, both builds and lint
checks pass. Tests use isolated synthetic records and transports. The normal
release APK reaches Ready and survives rapid Pause/Resume in the emulator.

## Readability

Odometers, maintenance distances and chart labels now use local thousands
separators, such as **81,000 mi**. Editable numbers and exported values retain
their canonical format, checked under US, German and French locales. The clearer
Home, daily destinations, connection labels, contrast and expandable Tools from
0.59 remain included.

## Bug backlog and verification

| Item | Current evidence | Remaining check |
| --- | --- | --- |
| Factory IP rejection / install-STARLINK screen | Fixed in 0.59; owner now reports the dashboard renders | Repeat startup and reconnect on 0.60 |
| Sidebar overlap and overflow | Reproduced in old WebKit, fixed block layout; 24 viewport/theme/layout cases pass | Confirm no bars on the car |
| Touch | Covered targets corrected; old-browser native clicks receive Android acknowledgements | Physical 0.60 touch remains required; complete failure is not claimed resolved |
| Failed listener or disconnected peer | Service recovery and background Bluetooth off/on pass in Android emulator | Actual car reconnect and long-drive observation |
| Rapid pause/resume | Twelve fresh listener restarts and immediate UI cancellation pass without crashing | Physical-phone everyday observation |
| Android ends the process | A new process returns Ready with a newer persisted status timestamp in the emulator | Vehicle-session recovery under actual phone power conditions |
| Rotating during a backup | Real Activity recreation preserves the completed archive and next transfer | Additional file providers may behave differently |
| Ownership storage and restore | Isolated migration, receipts, complete/encrypted backup, conflict review and locale checks pass | Future schema migrations when required |
| Maintenance reminders | Earlier physical Pixel notification, accelerated idle receiver and reboot checks passed | Extended idle/overnight delivery remains observational |

No parked-car success is inferred from emulator tests. The 0.58 report preceded
the factory-address correction, and the subsequent 0.59 photo confirms partial rendering with input/layout faults. Use the
[parked-car steps](android-059.md#parked-car-test) with the newest APK and export
its private report if startup still fails. Optional GPS, OBD-II and iPhone relay
work remain separate planned features, not completed bug fixes.
