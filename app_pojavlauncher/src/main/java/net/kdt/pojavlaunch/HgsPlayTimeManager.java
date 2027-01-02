package net.kdt.pojavlaunch;

import android.media.MediaMetadataRetriever;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/** Tracks total / per-profile play time of the in-game Activity. */
public final class HgsPlayTimeManager {
    private static final String PREF = "hgs_playtime";
    private static final String K_TOTAL = "total_ms";
    private static final String K_LAUNCHES = "launches";
    private static final String K_SESSION_START = "session_start";
    private static final String K_SESSION_PROFILE = "session_profile";
    private static final String K_PROFILES = "profiles_json";

    private HgsPlayTimeManager() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static synchronized void startSession(Context ctx, String profile) {
        SharedPreferences p = sp(ctx);
        if (p.getLong(K_SESSION_START, 0L) != 0L) return;
        String name = profile == null || profile.trim().isEmpty() ? "default" : profile.trim();
        p.edit().putLong(K_SESSION_START, System.currentTimeMillis())
                .putString(K_SESSION_PROFILE, name)
                .putInt(K_LAUNCHES, p.getInt(K_LAUNCHES, 0) + 1).apply();
    }

    public static synchronized void endSession(Context ctx) {
        SharedPreferences p = sp(ctx);
        long start = p.getLong(K_SESSION_START, 0L);
        if (start <= 0L) return;
        long elapsed = Math.max(0L, System.currentTimeMillis() - start);
        if (elapsed > 24L * 3600L * 1000L) elapsed = 24L * 3600L * 1000L;
        long total = p.getLong(K_TOTAL, 0L) + elapsed;
        String profile = p.getString(K_SESSION_PROFILE, "default");
        String json = p.getString(K_PROFILES, "{}");
        try {
            org.json.JSONObject obj = new org.json.JSONObject(json);
            obj.put(profile, obj.optLong(profile, 0L) + elapsed);
            json = obj.toString();
        } catch (Exception ignored) {}
        p.edit().putLong(K_TOTAL, total).putString(K_PROFILES, json)
                .putLong(K_SESSION_START, 0L).putString(K_SESSION_PROFILE, "").apply();
    }

    public static long getTotalMillis(Context ctx) {
        SharedPreferences p = sp(ctx);
        long total = p.getLong(K_TOTAL, 0L);
        long start = p.getLong(K_SESSION_START, 0L);
        if (start > 0L) total += Math.max(0L, System.currentTimeMillis() - start);
        return total;
    }

    public static int getLaunchCount(Context ctx) {
        return sp(ctx).getInt(K_LAUNCHES, 0);
    }

    public static java.util.LinkedHashMap<String, Long> getPerProfile(Context ctx) {
        java.util.LinkedHashMap<String, Long> out = new java.util.LinkedHashMap<>();
        try {
            org.json.JSONObject obj = new org.json.JSONObject(sp(ctx).getString(K_PROFILES, "{}"));
            java.util.List<String> keys = new java.util.ArrayList<>();
            java.util.Iterator<String> it = obj.keys();
            while (it.hasNext()) keys.add(it.next());
            keys.sort((a, b) -> Long.compare(obj.optLong(b, 0), obj.optLong(a, 0)));
            for (String k : keys) out.put(k, obj.optLong(k, 0L));
        } catch (Exception ignored) {}
        return out;
    }

    public static void reset(Context ctx) {
        sp(ctx).edit().clear().apply();
    }

    public static String format(long ms) {
        long totalMin = ms / 60000L;
        long days = totalMin / (60 * 24);
        long hours = (totalMin / 60) % 24;
        long mins = totalMin % 60;
        if (days > 0) return days + " 天 " + hours + " 小时 " + mins + " 分";
        if (hours > 0) return hours + " 小时 " + mins + " 分";
        return mins + " 分钟";
    }

    public static String formatShort(long ms) {
        long sec = ms / 1000L;
        if (sec < 60) return sec + " 秒";
        return format(ms);
    }
}
