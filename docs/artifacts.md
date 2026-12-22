---
layout: default
title: Download builds and setup directions
---

# Download the latest companion builds

For the signed Android 0.66.0 candidate and upcoming GitHub Release workflow,
see [installation, compatibility and support](android-github-release.md).

Android and iOS 0.66.0 development candidates are on `feature/iphone-companion-061`.
GitHub Actions builds Android, iOS and the matching source/directions from each
commit. These are experimental development builds, not proof of phone/car
compatibility. A new source commit is not a downloadable build until its job
succeeds and uploads the artifact.

## Get the files

1. Open [Android and source builds](https://github.com/GoldenDiamondPE/SubaruBridge/actions/workflows/check-source.yml?query=branch%3Afeature%2Fiphone-companion-061)
   or [iPhone builds](https://github.com/GoldenDiamondPE/SubaruBridge/actions/workflows/ios.yml?query=branch%3Afeature%2Fiphone-companion-061).
2. Select the newest successful run for that branch. Use the 0.66.0 candidates.
   The older iOS 0.62 remains compatible with the Pixel relay.
   At the bottom of the run, open **Artifacts**. GitHub may require sign-in
   to download an Actions artifact.
3. Download and extract the matching ZIP:

| Artifact | Contents |
| --- | --- |
| `SubaruBridge-android-0.66.0` | Normal APK, debug APK, test APK, directions and SHA-256 checksums |
| `SubaruBridge-ios-0.66.0-requires-signing` | Device arm64 IPA requiring your signing/provisioning, directions and checksums |
| `SubaruBridge-source-and-directions` | Complete original source ZIP, build directions and phone setup guide |
| `ios-simulator-preview` | Simulator Home screenshot; not a phone/car test |

Artifacts are retained for 30 days; simulator screenshots for seven days.
Download a copy you want to keep. The source remains in Git history. Older
[release downloads](https://github.com/GoldenDiamondPE/SubaruBridge/releases)
are separate and must not be mistaken for the newest development build.

## Install Android

For a fresh CI installation, use `SubaruBridge-0.66.0-android-ci.apk`. Allow installation
from your browser/file manager only when Android asks. It runs on Android 11 or
later, with arm64 and x86_64 included. The Pixel 6 is a target device.

GitHub-hosted builds use a build-runner development signing key. They are intended
for fresh installation and may not update an existing locally signed installation
or another runner's build. If Android reports an incompatible signature, **do not
remove your current app until you have exported a complete Garage backup and
confirmed you can restore it**. A local APK updates an installation only when its
signing certificate matches that installed app. No signing key is in the public source or
download artifact. Builders should configure their own stable private key.

Open SubaruBridge, allow Nearby devices, turn on Bluetooth and wait for **Ready**.
Keep the Pixel unlocked for personal dashboard content during these checks.
Garage works independently with no car connection or account. For the car, pair
the Pixel using the factory Bluetooth settings, leave other STARLINK listener
apps closed, and open **Apps → STARLINK** while parked. Use **Check** to verify
display, touch and phone data; save a private report if something fails.

## Install iPhone and connect both phones

The current iPhone build requires **iOS 17 or later** and targets the owner's
**iPhone 15 Plus**. The original iPhone X does not support that OS requirement.
The downloadable IPA is an actual arm64 device build, but it is unsigned: sign
and provision it for your phone through your supported Xcode/device-signing
workflow. Opening the IPA in Files does not install it. The [iOS build guide](https://github.com/GoldenDiamondPE/SubaruBridge/blob/feature/iphone-companion-061/ios/README.md)
also explains building with your own Xcode signing account. Signing may require
a Mac/host; normal app operation afterward needs no PC or server.

Version 0.66 includes the [direct accessory connection investigation](iphone-direct-066.md).
Its default build has no confirmed Subaru accessory protocol name. Direct use
requires a real declared/advertised match and parked-car verification; downloading
the IPA does not establish a working direct connection. The Pixel relay remains
available with the same wire format.

Follow [the complete iPhone → Pixel → Subaru setup](iphone-companion-061.md).
On iPhone enable **Share with Pixel**; on Pixel select **Find iPhone companion**
and accept normal pairing on both phones. For navigation, plan a destination
and start guidance in the iPhone app, then open Maps on the Pixel/car dashboard.
For music, select iPhone media on Pixel and start Taurus on iPhone.
For text previews and call alerts, enable **iPhone texts & call alerts** on Pixel
and allow iPhone Bluetooth system notifications. Follow the
[notification permission and incoming-call test](iphone-notifications-065.md).

Route text and battery use the app-owned encrypted service. Music metadata and
offered commands depend on iPhone exposing Apple Media Service. Music and call
audio use the iPhone's normal direct Subaru Bluetooth pairing; simultaneous
audio and Pixel STARLINK still require a parked-car test. The ANCS consumer is
limited to Messages previews and call categories, with hardware delivery still
to verify. It does not relay call audio, Google Maps' running navigation or
full map imagery. Direct iPhone-to-Subaru data transport remains unverified.
