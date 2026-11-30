---
layout: default
title: iPhone bridge experiments
---

# iPhone to Subaru: next experiments

For the current implementation and platform research, see the updated
[iPhone → Pixel → Subaru guide](iphone-pixel-subaru.md). Version 0.61 adds an
encrypted app-owned route/battery connection alongside the optional AMS client;
see [implementation and limits](iphone-companion-061.md). Android 0.65 adds a
public-ANCS text/call consumer; see [setup and verification](iphone-notifications-065.md).
Audio repeating is not implemented.

The native iOS companion builds and runs on the owner's iPhone 0.62 installation.
Its route/battery link uses normal Bluetooth bonding and encrypted GATT access;
companion data reached the Pixel over an existing bond. Fresh pairing, physical
guidance/background behavior and direct car transport still need separate checks.
Keep the Android RFCOMM transport, iPhone app actions and factory Bluetooth audio
as separate components when testing.

## Notification path worth evaluating

An ordinary iPhone app cannot read other apps' system-wide notifications. Apple
also documents the Apple Notification Center Service (ANCS), which exposes many
iOS notifications to authorized Bluetooth LE accessories. This is a different
interface from an iOS app's UserNotifications framework.

The 0.65 Pixel app acts as a normally paired BLE notification consumer. The owner's
iPhone exposed ANCS, accepted both subscriptions and delivered a real text preview
to the Pixel dashboard on 2026-11-29. Other devices still need their own service
and authorization check: Apple
says the service may appear or disappear, all ANCS characteristics require
authorization, and only Notification Source is mandatory.

The bounded, original decoder handles add/update/remove events and optional
fragmented attributes. Identifiers and content are scoped to the current session
and clear on disconnect. Notification actions remain future work pending the
phone's supplied action labels and a verified confirmation flow. ANCS actions are
not arbitrary message composition.

The bounded ANCS event/attribute consumer and passive dashboard cards are now
implemented with synthetic checks in 0.65. Actual iPhone authorization/delivery
and Subaru rendering are separate outstanding gates. No ANCS action is sent.

## Audio and calls

Test the factory iPhone A2DP/HFP pairing independently. Then test whether the
Fujitsu Ten unit can retain iPhone media/call profiles while a Pixel handles its
STARLINK data session. Do not assume the unit supports those simultaneous roles.
ANCS is not an audio or telephone-audio relay.

## Native iOS app checks still needed

On an authorized Mac/iPhone setup, sign the app normally and verify music-library
permission denial/grant, real library playback, Google Maps launch, call prompt,
SMS composer cancellation and sending to a consenting test recipient. Simulator
tests cannot establish these physical-device behaviors. Spotify remote control
needs a separate authorized integration; the current iOS app opens Spotify.

References: [Apple ANCS introduction](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Introduction/Introduction.html),
[ANCS characteristics and session rules](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html),
[External Accessory](https://developer.apple.com/documentation/externalaccessory),
[UserNotifications](https://developer.apple.com/documentation/usernotifications).
