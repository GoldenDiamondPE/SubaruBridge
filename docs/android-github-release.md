# SubaruBridge 0.66.3 for Android

**Release candidate. Current in-car verification is pending.**

SubaruBridge is an independent, local app for a legacy factory STARLINK
dashboard and for managing vehicle records. Garage, maintenance, and phone
dashboard preview work without an account, a car, or Bluetooth permissions.

## Compatibility and installation

- Android 11 or later on arm64 or x86-64.
- Connected testing targets the Fujitsu Ten FB856UM in the 2017 Subaru Legacy.
  Earlier software displayed the dashboard on that unit. This build still
  needs the physical display, touch, refresh, and reconnect checks. Other
  head units are unverified.
- Download `SubaruBridge-0.66.3-android.apk` and `SHA256SUMS.txt` from the
  same GitHub release. Verify the file digest before opening the APK.
- When Android prompts you, permit installation from the specific browser
  or file manager that opened the APK. You can revoke that permission after
  installation. On managed devices, installation policies may apply.
- Install over a build signed with the same distribution certificate. If
  Android rejects a signature mismatch, keep the original installation,
  export a complete Garage backup under **Backups & receipt data**, and
  verify the file can be restored in a separate test installation before
  replacing the old app. Garage backups carry records and receipts, while
  connection and dashboard app settings may need setting up again after a
  replacement. Use the same release certificate for future updates.

## Get started

Open **Try the dashboard** to explore the phone preview, or **Open Garage**
to manage maintenance and ownership. For the car, park first. Open **Connect
to my Subaru**, read the compatibility notes, pair in the Subaru's Bluetooth
settings, and select **Set up connection**. Allow Nearby devices when Android
asks. When the app shows **Ready to connect**, open **Apps → STARLINK** on the
head unit. Confirm the dashboard only when it actually appears.

Use **Dashboard cards** on Home or Tools to reorder or hide the five app
cards. **Save and preview** applies the order to both screens. **Restore
defaults** is saved with the same button. Use **Apps & integrations** to
enable optional music, directions, or notification sharing individually.
The iPhone relay is experimental and the direct iPhone connection has a
separate validation track.

## Privacy and support

Garage records and optional favorites stay on the phone. Backups go to the
destination you choose and can be encrypted. Notification access is optional.
Private notification content is displayed only while the phone is unlocked,
and is excluded from diagnostic exports. Actions that place calls or send
replies require confirmation on the phone. The app operates locally and
does not automatically send reports.

Tap **Copy support summary** to copy the build, Android API level, connection
stage and aggregate Bluetooth counters. A public issue should include this
summary, the head-unit model, and the step that failed. Review any text before
posting. Keep private recorder ZIPs, notification content, phone numbers,
vehicle identifiers, and raw captures out of public issues.

## Directions for testing

On the Pixel, open **Tools → Directions for testing** for the offline guide.
The first four pages link to **Record & diagnose**. Use Android Back to return
to the current step. Save one recording for startup, touch and colors, then
one for each reconnect test. The last two pages cover iPhone USB and Bluetooth
accessory discovery. The guide never starts a recording automatically.

## If the dashboard ignores taps

1. Start recording and keep the Subaru on the Home dashboard. Tap **Touch test**.
   If the counter opens, tap **Send test touch** three times and check for 1, 2, 3.
2. If Home ignores input, go to step 2 of **Directions for testing** on the Pixel
   and press **Show touch check on Subaru**. Only the next Bluetooth Home refresh
   on that connection can open it. The request expires after 30 seconds.
3. Tap the box. Note whether it checks or turns green. The box works locally,
   so the phone cannot tell us what you saw. Try **Open touch counter** and,
   if that fails, the plain link. Report which one opens the counter. An idle
   test page requests Home after 60 seconds.
4. Save the recording and your observation. Compare the clock, labels and
   icons in the same light as before.

## Candidate acceptance

On the parked FB856UM, compare Midnight and Daylight under the same lighting
and brightness. Check that the five icons, tile labels, selected sidebar
item and clock remain distinct, particularly on the reflective right side.
Confirm the page appears, its clock
advances within 15 seconds, three separate Touch Check taps count once each,
and the dashboard returns after Bluetooth disconnect and an accessory-power
cycle. Run the same workflow from a clean setup on an unmodified Android
phone. Update the supported list and this page only after these checks pass.
