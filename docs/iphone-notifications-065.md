---
layout: default
title: iPhone texts and call alerts
---

# iPhone → Pixel → Subaru notification candidate 0.65

Android 0.65 implements an opt-in consumer of Apple's public Notification Center
Service (ANCS). It displays SMS/iMessage notification previews and incoming-call,
missed-call and voicemail alerts on the Pixel dashboard and the same Subaru HTML
pages. iOS 0.62 remains compatible. No new IPA or Mac connection is required for
this system Bluetooth service. On 2026-11-29 the owner's iPhone exposed and
authorized ANCS, and a real text reached the Pixel Messages dashboard with sender
and preview. Actual call delivery and Subaru display/touch remain separate tests.

## Garmin comparison

Garmin's [iPhone notification troubleshooting](https://support.garmin.com/en-US/?faq=jusyWiwXtF4512Rb8jnLOA)
requires the device's Share System Notifications permission, app notifications
in Notification Center, and an appropriate Show Previews setting. Focus, summaries
and muted conversations can suppress delivery. Its [Lily 2 Active manual](https://www8.garmin.com/manuals/webhelp/GUID-FABAD210-C716-48B1-AB1D-A09097F1CED4/EN-US/GUID-FA862BB5-268D-4281-A140-E540A919E92D.html)
limits text-message quick replies to Android phones.

These documented behaviors are consistent with Apple's ANCS accessory interface;
they do not establish Garmin's private implementation or an interchangeable
Garmin pairing protocol. SubaruBridge independently implements Apple's published
service rather than impersonating a Garmin watch. ANCS carries notification data,
not call audio. Use the iPhone/Subaru factory hands-free connection for conversation
audio and call controls. Simultaneous Pixel STARLINK and iPhone audio still needs
a parked-car test.

## Set up both phones

1. On Pixel, open **Apps & integrations**, enable **iPhone texts & call alerts**,
   then choose **Connect paired iPhone data** and your normally paired iPhone.
   Nearby devices and Bluetooth must be enabled; SubaruBridge must be ready.
   Android notification-listener permission is only needed for the separate Android
   feeds, not ANCS.
2. Keep iPhone Bluetooth on and accept its normal request to display system
   notifications. In **Settings → Bluetooth → ⓘ beside Pixel**, enable **Share
   System Notifications** if offered. Reconnect from Pixel after granting permission.
   An absent switch or service is a diagnostic result, not proof of incompatibility.
3. In iPhone **Settings → Notifications → Messages**, enable notifications and
   Notification Center. Choose **Show Previews → When Unlocked** or **Always**
   according to your privacy preference. Keep the iPhone unlocked for the first
   preview test when using When Unlocked. Check Focus, Scheduled Summary and muted
   conversations if nothing arrives. A message that does not reach iPhone's
   Notification Center should not be expected in the Bluetooth feed.
4. Keep Pixel unlocked for personal content. Open **Messages** or **Phone** on its
   dashboard; these GET pages refresh every five seconds. Home refreshes every ten
   seconds and shows a passive incoming-call or message-count hint.

## Test in order

1. Expand **Show iPhone connection details**. Record only whether the notification
   service was found, source/data subscriptions succeeded, attribute access is
   available and event/preview counters advance. Reports exclude sender, caller,
   message, app identifiers and notification UIDs.
2. With someone you choose, receive a new benign SMS or iMessage while Messages
   is not foreground on iPhone. Confirm it appears in iPhone Notification Center,
   then as an escaped preview on Pixel. Dismiss it on iPhone and check removal.
3. Receive a test call. Check the Phone card and Home hint while ringing; answer
   or decline using normal iPhone/factory controls. Check removal and any missed-call
   notification separately. A call alert is not proof of audio routing.
4. Disconnect iPhone data and verify all its previews disappear. Reconnect and
   inspect existing-notification labeling. Turn the opt-in off and verify the cards
   immediately hide personal content. Check source/iPhone preview privacy settings.
5. Only after phone delivery works, repeat while parked on the Subaru. Confirm
   Home clock advancement, Messages/Phone refresh, touch response and factory audio
   coexistence. A phone preview or protocol fixture cannot establish these results.

## Implementation and limits

One existing GATT connection serializes companion, AMS and ANCS operations. Data
Source subscribes before Notification Source. Only Get Notification Attributes
commands are written, with at most one response stream outstanding; no notification
actions, answer/decline commands, SMS sending or arbitrary inbox reads are provided.
Other/social notifications first fetch only their app identifier. Message text is
then requested only for Apple's Messages app; call categories can fetch details
directly. Third-party social-message bodies are not fetched or mislabeled as SMS.

Responses are bounded to 1 KiB and assembled across arbitrary fragments with strict
UTF-8, UID, attribute-order and length validation. Title/subtitle limits are 128
bytes each; message previews are limited to 384 bytes. Missing/redacted text and
shortened previews are labeled. Notification changes/removals invalidate old reads.
An invalid-UID error retires only that revision. An incomplete or malformed stream
disables ANCS until reconnect to avoid mixing future responses. Optional ANCS denial
does not tear down directions or music; missing/denied attribute support can still
leave source-only call-category alerts.

At most 20 notification entries/fetches are retained in memory, with calls preferred
under message floods. General previews expire after 30 minutes, incoming calls after
two minutes if no removal arrives. All identifiers/content clear on disconnect or
reconfiguration; Pixel lock and the master toggle gate rendered personal content.
Nothing in this feed is persisted or included in diagnostic exports.

Source: [Apple ANCS specification](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Specification/Specification.html)
and [enumerations](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/Appendix/Appendix.html).

## Repeatable checks

```sh
python3 scripts/test_ancs_protocol.py
gradle -p android assembleDebug assembleDebugAndroidTest assembleRelease lintDebug lintRelease
adb -s emulator-5554 shell am instrument -w -e ancsOnly true org.subarubridge.app.test/org.mlpi.pixelprobe.starlink.BridgeCoreSmoke
```

The host suite needs JDK 17. Emulator fixtures are synthetic and stay in the test
APK. Do not run these fixture tests on a phone containing owner data. The full
native suite also includes ANCS regressions. Hardware evidence is recorded separately
in [verification](verification.md).
