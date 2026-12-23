package org.mlpi.pixelprobe.starlink;

import java.util.List;

/** Offline directions. Paging through these steps never changes the car or recorder. */
final class TestingGuide {
    static final class Step {
        final String title, note;
        final boolean pixel;
        final String[] instructions;

        Step(String title, boolean pixel, String note, String... instructions) {
            this.title = title;
            this.pixel = pixel;
            this.note = note;
            this.instructions = instructions;
        }
    }

    private static final String RECONNECT =
            "Note whether Bluetooth reconnects on its own and how long it takes. If the dashboard stays closed, open Apps → STARLINK once.";
    private static final String RETEST =
            "Watch the clock for 15 seconds. Open Check → Touch on the car. One tap on Send test touch should add exactly one.";
    private static final String SAVE =
            "In Record & diagnose, add a private observation about any manual steps or errors. Tap Stop and save before the next test.";
    private static final String RECOVERY =
            "Keep the pairing and leave SubaruBridge running. Record a failure before restarting anything. Opening STARLINK manually is OK.";

    static final List<Step> STEPS = List.of(
        new Step("Startup and clock", true,
            "If Home never loads, note the last screen or error and stop and save. If the clock stalls, tap Refresh once after 15 seconds and note what changes.",
            "Park first. Pair the Pixel with the Subaru and leave the iPhone disconnected. Check for Ready to connect on Pixel Home. Keep the phone preview closed.",
            "Tap Record & diagnose, then Start recording. Wait for Recording, then use Android Back to return here.",
            "On the Subaru, open Apps → STARLINK. Confirm the display only if you see the dashboard on the car.",
            "Watch the clock without touching the screen for 15 seconds. It should update after about 10 seconds. Keep recording for the next step."),
        new Step("Touch and colors", true,
            "If a tap fails or skips a number, stop tapping. Note the button, time and visible result. Take a photo if possible. Recordings stop at 10 minutes or 1 MiB.",
            "On the Subaru, tap Touch test. If it opens, tap Send test touch three times. Wait for 1, then 2, then 3.",
            "If Home ignores taps, press Show touch check on Subaru on the Pixel. Keep recording and wait up to 15 seconds for the test page.",
            "Tap the box on the Subaru. Note if it checks or turns green. Try Open touch counter, then the plain link if needed. If neither opens, wait 60 seconds for Home.",
            "Return Home. Open Appearance and compare Midnight and Daylight at the same brightness. Check the clock, captions and rightmost icons in glare. Restore your theme.",
            "In Record & diagnose, tap Add private observation. Note the clock change, tap counts and clearer theme. Tap Stop and save.",
            "Only test reconnection once the dashboard works. If it never opened, save the error and retry startup instead."),
        new Step("Bluetooth reconnect", true, RECOVERY,
            "With the dashboard working, start a fresh recording in Record & diagnose. Use Android Back to return. Leave the car display on.",
            "Turn Pixel Bluetooth off. Wait for the Subaru to show it disconnected, then turn Bluetooth back on.",
            RECONNECT, RETEST, SAVE),
        new Step("Accessory power", true,
            "Keep reports private. To save a copy, choose Export private diagnostics ZIP in Record & diagnose. Review the file in Downloads before sharing.",
            "With the dashboard working again, start a new recording. Leave Pixel Bluetooth on and SubaruBridge running.",
            "While parked, switch the car’s accessory power off. Wait for both the screen to turn off and Bluetooth to disconnect. Restore accessory power.",
            RECONNECT, RETEST, SAVE),
        new Step("iPhone over USB", false,
            "The iOS 0.66 build checks for data accessories. It has no confirmed Subaru protocol, so the dashboard connection buttons may be unavailable.",
            "Save the Pixel recording. Turn Pixel Bluetooth off and keep it off for both iPhone tests. You can still read this guide offline.",
            "Disconnect the iPhone from car Bluetooth. Use a data cable to connect the unlocked iPhone to the Subaru USB data port.",
            "On iPhone, open SubaruBridge → Connect directly to Subaru. Keep the app in front. Tap Inspect connected accessories.",
            "Open Apps → STARLINK on the car and inspect again. Note the USB result, any protocol names and the exact car message."),
        new Step("iPhone over Bluetooth", false,
            "An empty list means the app saw no data accessory during this test. Audio pairing alone does not confirm a dashboard connection.",
            "Unplug USB. Connect the iPhone to the Subaru by Bluetooth. Leave the Pixel disconnected.",
            "In Connect directly to Subaru, tap Find Bluetooth data accessory. Select the Subaru if offered. Tap Inspect connected accessories.",
            "Open Apps → STARLINK and inspect again. Note what changed. If available, use Share observed protocol names to save them privately.",
            "Keep USB and Bluetooth results separate. Restore both phones’ previous Bluetooth settings when finished.")
    );
}
