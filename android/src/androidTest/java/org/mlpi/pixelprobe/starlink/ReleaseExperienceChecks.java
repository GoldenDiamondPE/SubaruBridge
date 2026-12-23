package org.mlpi.pixelprobe.starlink;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import org.mlpi.pixelprobe.R;
import java.util.Collections;
import java.util.List;

final class ReleaseExperienceChecks {
    private static final List<String> CARDS = List.of("music", "navigation", "calls", "messages", "notifications");

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    static void run(Instrumentation instrument, Context context, Bundle results) throws Exception {
        SharedPreferences test = context.getSharedPreferences("release-layout-test", Context.MODE_PRIVATE);
        test.edit().clear().putBoolean("navigationFirst", true).commit();
        try {
            DashboardLayout choices = new DashboardLayout(test, CARDS);
            check(choices.order.get(0).equals("navigation"), "Legacy Maps-first order lost");
            Collections.swap(choices.order, 0, 1);
            choices.hidden.add("messages");
            check(choices.save(), "Layout write failed");
            DashboardLayout loaded = new DashboardLayout(test, CARDS);
            check(loaded.order.get(0).equals("music") && !loaded.visible("messages"), "Saved choices lost");
            loaded.reset();
            check(loaded.save(), "Reset write failed");
            loaded = new DashboardLayout(test, CARDS);
            check(loaded.order.equals(CARDS) && loaded.hidden.isEmpty(), "Reset used legacy override");
            test.edit().putString("cardLayout", "-calls,music,music,unknown").commit();
            loaded = new DashboardLayout(test, CARDS);
            check(loaded.order.equals(List.of("calls", "music", "navigation", "messages", "notifications"))
                    && !loaded.visible("calls"), "Invalid or missing stored cards were not reconciled");
        } finally {
            test.edit().clear().commit();
        }

        SharedPreferences apps = context.getSharedPreferences("subarubridge-apps", Context.MODE_PRIVATE);
        String oldLayout = apps.getString("cardLayout", null);
        try {
            apps.edit().putString("cardLayout", "calls,-messages,music,navigation,notifications").commit();
            String html = new CarUi(context).home(null);
            int calls = html.indexOf("id=\"tile-calls\"");
            check(calls >= 0 && calls < html.indexOf("id=\"tile-music\"")
                    && !html.contains("id=\"tile-messages\""), "Dashboard did not apply preferences");
            apps.edit().putString("cardLayout", "-music,-navigation,-calls,-messages,-notifications").commit();
            html = new CarUi(context).home(null);
            check(html.contains("No cards shown") && html.contains("id=\"start-basic\""), "Empty layout lost Check");
        } finally {
            apps.edit().putString("cardLayout", oldLayout).commit();
        }

        String summary = LinkDiagnostics.supportSummary(37, "Active: private fixture",
                StartupPolicy.Need.READY, true);
        check(summary.contains("Connection stage: active") && summary.contains("this session: yes")
                && !summary.contains("private fixture") && !summary.contains("instance"),
                "Support summary disclosed raw state or lost its stage");

        SharedPreferences connection = context.getSharedPreferences("subarubridge-connection", Context.MODE_PRIVATE);
        boolean hadIntro = connection.contains("introSeen");
        boolean oldIntro = connection.getBoolean("introSeen", false);
        connection.edit().putBoolean("introSeen", false).commit();
        Activity home = null;
        try {
            home = instrument.startActivitySync(new Intent(context, StarlinkActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            Activity screen = home;
            instrument.runOnMainSync(() -> {
                check(screen.findViewById(org.mlpi.pixelprobe.R.id.phone_primary_action) == null,
                        "Fresh launch bypassed guided setup");
                screen.findViewById(R.id.phone_tools).performClick();
                screen.findViewById(R.id.testing_directions).performClick();
                for (int step = 1; step <= 6; step++) {
                    TextView progress = screen.findViewById(R.id.testing_step);
                    check(progress.getText().toString().endsWith(step + " of 6"), "Guide order");
                    check((screen.findViewById(R.id.testing_car_touch) != null) == (step == 2),
                            "Car touch check must be on the second guide page");
                    check((screen.findViewById(R.id.testing_recorder) != null) == (step <= 4),
                            "Recorder shortcut should only appear on Pixel steps");
                    screen.findViewById(R.id.testing_next).performClick();
                }
                check(screen.findViewById(R.id.testing_directions) != null, "Guide did not return to Tools");
                screen.findViewById(org.mlpi.pixelprobe.R.id.phone_dashboard).performClick();
                View preview = screen.findViewById(org.mlpi.pixelprobe.R.id.phone_preview);
                check(preview != null, "Preview unavailable before Bluetooth setup");
            });
        } finally {
            if (home != null) instrument.runOnMainSync(home::finish);
            SharedPreferences.Editor restore = connection.edit();
            if (hadIntro) restore.putBoolean("introSeen", oldIntro); else restore.remove("introSeen");
            restore.commit();
        }
        results.putString("releaseExperience", "PASS: guided launch, offline preview, saved card layout, legacy migration, reset and redacted support summary");
    }
}
