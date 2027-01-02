package net.kdt.pojavlaunch;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Tracks total / today / last-session / per-profile play time of the in-game Activity. */
public final class HgsPlayTimeManager {
    private static final String PREF = "hgs_playtime";
    private static final String K_TOTAL = "total_ms";
    private static final String K_LAUNCHES = "launches";
    private static final String K_SESSION_START = "session_start";
    private static final String K_SESSION_PROFILE = "session_profile";
    private static final String K_PROFILES = "profiles_json";
    private static final String K_TODAY = "today_ms";
    private static final String K_TODAY_DATE = "today_date";
    private static final String K_LAST = "last_session_ms";
    private static final long MAX_SESSION_MS = 12L * 3600L * 1000L;

    private HgsPlayTimeManager() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date());
    }

    /**
     * Begin an in-game timing segment. Only called from the game Activity (MainActivity),
     * never from the launcher UI. countLaunch should be true only once per game launch.
     */
    public static synchronized void startSession(Context ctx, String profile, boolean countLaunch) {
        SharedPreferences p = sp(ctx);
        if (p.getLong(K_SESSION_START, 0L) != 0L) {
            // Finalize a stale segment left behind by a killed process before starting a new one.
            endSession(ctx);
            p = sp(ctx);
        }
        String name = profile == null || profile.trim().isEmpty() ? "default" : profile.trim();
        long now = System.currentTimeMillis();
        SharedPreferences.Editor editor = p.edit().putLong(K_SESSION_START, now)
                .putString(K_SESSION_PROFILE, name);
        if (countLaunch) editor.putInt(K_LAUNCHES, p.getInt(K_LAUNCHES, 0) + 1);
        editor.apply();
    }

    public static synchronized void endSession(Context ctx) {
        SharedPreferences p = sp(ctx);
        long start = p.getLong(K_SESSION_START, 0L);
        if (start <= 0L) return;
        long now = System.currentTimeMillis();
        long elapsed = Math.max(0L, Math.min(MAX_SESSION_MS, now - start));
        long total = p.getLong(K_TOTAL, 0L) + elapsed;
        String profile = p.getString(K_SESSION_PROFILE, "default");
        String today = todayKey();
        long todayMs = today.equals(p.getString(K_TODAY_DATE, "")) ? p.getLong(K_TODAY, 0L) : 0L;
        todayMs += elapsed;
        String json = p.getString(K_PROFILES, "{}");
        try {
            org.json.JSONObject obj = new org.json.JSONObject(json);
            obj.put(profile, obj.optLong(profile, 0L) + elapsed);
            json = obj.toString();
        } catch (Exception ignored) {}
        p.edit().putLong(K_TOTAL, total).putString(K_PROFILES, json)
                .putLong(K_TODAY, todayMs).putString(K_TODAY_DATE, today)
                .putLong(K_LAST, elapsed)
                .putLong(K_SESSION_START, 0L).putString(K_SESSION_PROFILE, "").apply();
    }

    public static long getTotalMillis(Context ctx) {
        SharedPreferences p = sp(ctx);
        long total = p.getLong(K_TOTAL, 0L);
        long start = p.getLong(K_SESSION_START, 0L);
        if (start > 0L) {
            total += Math.max(0L, Math.min(MAX_SESSION_MS, System.currentTimeMillis() - start));
        }
        return total;
    }

    public static long getTodayMillis(Context ctx) {
        SharedPreferences p = sp(ctx);
        long today = todayKey().equals(p.getString(K_TODAY_DATE, "")) ? p.getLong(K_TODAY, 0L) : 0L;
        long start = p.getLong(K_SESSION_START, 0L);
        if (start > 0L) {
            today += Math.max(0L, Math.min(MAX_SESSION_MS, System.currentTimeMillis() - start));
        }
        return today;
    }

    public static long getLastSessionMillis(Context ctx) {
        return sp(ctx).getLong(K_LAST, 0L);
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
