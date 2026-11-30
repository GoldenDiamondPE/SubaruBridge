---
layout: default
title: Head-unit touch and refresh update
---

# Android 0.64: touch responses and live refresh

This update concentrates on the Pixel-to-Subaru display path. The previous
physical photograph showed 0.59 rendering with layout/input faults. The owner
has not yet tested 0.63 in the car. Neither that earlier photograph nor the
successful iPhone/Pixel relay establishes touch on the current head unit.

## Reproduced transport failures

The original Rust TCP sender could leave a page queued forever after the browser
advertised a zero receive window and its later window-reopen update was lost.
It did not send window probes. Android 0.64 probes with one byte and backs off;
a responding receiver can remain paused without exhausting ordinary packet
retries. A silent peer still expires under the existing bounded idle policy.

The sender also ignored partial acknowledgements and retransmitted bytes the
receiver had already accepted. It now retains and retries only the unacknowledged
suffix. Both defects reproduce with synthetic packets before correction. They
can prevent page responses from completing; they have not been identified as
the cause of the owner's earlier touch failure.

These behaviors follow the [TCP window-probing and shrinking-window rules](https://www.rfc-editor.org/rfc/rfc9293.html#section-3.8.6).
No factory firmware, accessory identity or phone security changes are involved.

## Visible updates

The Android Home clock includes seconds and refreshes its read-only snapshot
every ten seconds. Its first response may come from the car's launcher POST;
subsequent refreshes use GET on the dashboard route. Touch/action results do not
automatically refresh or resubmit their POST. Music and navigation retain their
existing ten-second read-only refreshes. The screen remains script-free.

## Verification scope

The factory-address Android JNI fixture now transfers complete bootstrap pages,
three acknowledged touch forms, a phone read, a saved result, a subsequent
dashboard refresh and all five app pages over the Rust transport. It simulates
closed receive windows and lost reopening updates on the same TCP connection.
Fixtures are labeled separately from real Bluetooth observations.

The legacy-browser check additionally navigates all five app tiles using native
clicks, performs the existing nine-click diagnostic journey, and waits for a real
timed refresh with application JavaScript disabled. It checks that the displayed
clock changes and that launcher POST is followed by GET, not POST replay.
These are browser/component checks, not a physical head-unit result.

## Next parked-car check

1. Leave the Pixel Ready with 0.64 installed and open the Subaru's STARLINK app.
   The iPhone and Mac are not required for this display/input check.
2. Watch Home for at least 15 seconds. Its clock's seconds should advance after
   the ten-second refresh.
3. Tap Music, return Home, then open Check. Confirm each requested screen loads.
4. On Touch, press the test button three times, waiting for 1, 2 and 3. Continue
   through Phone and Results and save the result if those controls respond.
5. If anything fails, export the private report from the Pixel's Tools screen.
   Note which screen was visible, whether the clock changed, and which tap failed.
   The report lets us distinguish requests reaching the app from missing input.

Physical clock refresh, touch, layout and reconnect remain the acceptance gate.
