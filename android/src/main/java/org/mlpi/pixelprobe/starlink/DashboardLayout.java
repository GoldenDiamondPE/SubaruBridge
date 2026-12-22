package org.mlpi.pixelprobe.starlink;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Phone-only preferences for the app-card launcher. The transport is unchanged. */
final class DashboardLayout {
    private static final String KEY = "cardLayout";
    private final SharedPreferences prefs;
    private final List<String> defaults;
    final List<String> order;
    final Set<String> hidden = new HashSet<>();

    DashboardLayout(Context context, List<String> defaults) {
        this(context.getSharedPreferences("subarubridge-apps", Context.MODE_PRIVATE), defaults);
    }

    DashboardLayout(SharedPreferences prefs, List<String> defaults) {
        this.prefs = prefs;
        this.defaults = List.copyOf(defaults);
        order = new ArrayList<>();
        String saved = prefs.getString(KEY, null);
        if (saved == null) {
            order.addAll(defaults);
            if (prefs.getBoolean("navigationFirst", false) && order.remove("navigation")) {
                order.add(0, "navigation");
            }
            return;
        }
        for (String entry : saved.split(",")) {
            boolean hide = entry.startsWith("-");
            String id = hide ? entry.substring(1) : entry;
            if (!defaults.contains(id) || order.contains(id)) continue;
            order.add(id);
            if (hide) hidden.add(id);
        }
        for (String id : defaults) if (!order.contains(id)) order.add(id);
    }

    void reset() {
        order.clear();
        order.addAll(defaults);
        hidden.clear();
    }

    boolean save() {
        List<String> entries = new ArrayList<>();
        for (String id : order) entries.add(hidden.contains(id) ? "-" + id : id);
        return prefs.edit().putString(KEY, String.join(",", entries)).commit();
    }

    boolean visible(String id) { return order.contains(id) && !hidden.contains(id); }
}
