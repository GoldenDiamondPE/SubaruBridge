---
layout: default
title: iPhone, Pixel and Subaru
---

# iPhone → Pixel → Subaru

Updated 2026-11-29 for Android 0.65 / iOS 0.62. This is an experimental split connection. The iOS
app now has an opt-in encrypted route/battery service and SubaruBridge-owned
Apple Maps guidance. Android discovers it through the system pairing chooser
and can use Apple's optional Media Service on the same link. Neither device
needs a computer during normal use. Follow [the matching-build setup and
limits](iphone-companion-061.md). Companion data was received over the owner's
existing bond; fresh pairing and individual capabilities still need separate checks.

For the separate path that removes Android, iOS 0.66 now includes a direct
External Accessory adapter and startup/clock fixes. It still needs a real declared
Subaru protocol and physical verification; see [direct iPhone investigation](iphone-direct-066.md).

## What each link can do

| Path | Current implementation | Evidence still needed |
| --- | --- | --- |
| Pixel → Subaru | Original paired STARLINK data listener, local dashboard and recorder | Display, touch and reconnect on the actual factory unit |
| iPhone ↔ Pixel directions/status | Encrypted companion service, Apple Maps route text, battery, shared validation and expiry; data received on the owner's existing bond | Fresh pairing, physical guidance, background behavior, long reads and lock/reconnect |
| iPhone ↔ Pixel music | Optional AMS track information, extended reads and offered playback commands; Taurus is a test target when it publishes Now Playing | An authorized LE bond, actual iPhone service discovery and player responses |
| iPhone → Pixel → Subaru notifications | Android 0.65 opt-in ANCS Messages previews, bounded fragmented attributes, session cleanup and escaped cards | Real iPhone service exposure/authorization, text delivery, iOS preview privacy and Subaru refresh |
| iPhone → Pixel incoming-call alerts | ANCS incoming/missed/voicemail cards and passive Home hint; optional source-only category fallback | Real call event/update/removal and caller attributes; no Answer/Reject actions implemented |
| iPhone → Subaru music/call audio | Factory Bluetooth pairing is the first test path | Whether this head unit keeps iPhone A2DP/HFP active alongside Pixel STARLINK data |
| iPhone → Pixel → Subaru audio | Not implemented | Audio-receiver and hands-free-client roles, actual routing and latency; not just app-level messages |

Apple's [Media Service specification](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleMediaService_Reference/Specification/Specification.html)
defines metadata and remote commands. It is not an audio stream. A successful
command write does not prove that the player acted. Taurus compatibility must
be checked against the phone's actual Now Playing state, not a package name.

Apple's [Notification Center Service specification](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html)
defines authorized accessory notifications. Service availability is dynamic;
optional characteristics and message contents cannot be assumed. The 0.65 client
handles fragmented data, changed/removed notifications and disconnect cleanup;
see [implementation and test directions](iphone-notifications-065.md).
Phone-provided action labels must determine any future action presented to
the user. A call notification does not transport the conversation's audio.

The newer [Accessory Notifications framework](https://developer.apple.com/documentation/accessorynotifications)
offers another iOS extension path, but Apple currently limits customer use to
EU-located iPhones with EU Apple accounts. It is not a general substitute for
an ordinary app reading other apps' alerts. This project does not enable that
framework or claim eligibility.

Android's [Automotive Bluetooth documentation](https://source.android.com/docs/automotive/ivi_connectivity)
describes A2DP sink and HFP client roles for vehicle systems. Their presence in
Automotive does not establish their availability to an APK on a Pixel. Rebuilding
the Bluetooth stack, changing the ROM or forwarding protected audio is not part
of this release. Normal installation does not require root.

## Verification order

1. Run the Pixel's standalone STARLINK check while parked and save a private report.
2. Follow the [iPhone media bench test](iphone-media-testing.md). Record each
   discovered capability and offered command without assuming audio delivery.
3. Separately verify factory iPhone music and hands-free audio.
4. Combine iPhone audio with Pixel STARLINK. Record profile conflicts and which
   device the head unit selects after reconnecting.
5. Follow the [ANCS notification bench test](iphone-notifications-065.md) to verify
   normal authorization and incoming texts/calls. Previews are off by default;
   session content stays out of logs and disappears on disconnect.

No packet replay, safety-system commands or factory firmware changes are needed
for these tests. Preserve the existing native call controls and camera behavior.
