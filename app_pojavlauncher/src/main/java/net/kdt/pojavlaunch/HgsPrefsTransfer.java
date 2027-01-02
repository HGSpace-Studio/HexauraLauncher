package net.kdt.pojavlaunch;

import android.content.Context;
import android.content.SharedPreferences;

import net.kdt.pojavlaunch.prefs.LauncherPreferences;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Export / import launcher preferences (ZL2Plus-style settings transfer). */
public final class HgsPrefsTransfer {
    private HgsPrefsTransfer() {}

    public static void exportTo(Context ctx, OutputStream out) throws Exception {
        SharedPreferences sp = LauncherPreferences.DEFAULT_PREF;
        JSONObject prefs = new JSONObject();
        if (sp != null) {
            Map<String, ?> all = sp.getAll();
            for (Map.Entry<String, ?> e : all.entrySet()) {
                Object v = e.getValue();
                if (v instanceof Boolean) prefs.put(e.getKey(), (Boolean) v);
                else if (v instanceof Integer) prefs.put(e.getKey(), (Integer) v);
                else if (v instanceof Long) prefs.put(e.getKey(), (Long) v);
                else if (v instanceof Float) prefs.put(e.getKey(), (double) (Float) v);
                else if (v instanceof String) prefs.put(e.getKey(), (String) v);
            }
        }
        JSONObject root = new JSONObject();
        root.put("format", 1);
        root.put("launcher", "Hexaura Launcher");
        root.put("prefs", prefs);
        out.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    public static int importFrom(Context ctx, InputStream in) throws Exception {
        byte[] buf = in.readAllBytes();
        JSONObject root = new JSONObject(new String(buf, StandardCharsets.UTF_8));
        JSONObject prefs = root.optJSONObject("prefs");
        if (prefs == null) throw new Exception("不是有效的启动器设置文件");
        SharedPreferences sp = LauncherPreferences.DEFAULT_PREF;
        if (sp == null) throw new Exception("启动器尚未初始化");
        SharedPreferences.Editor editor = sp.edit();
        int count = 0;
        java.util.Iterator<String> keys = prefs.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object v = prefs.opt(key);
            if (v instanceof Boolean) editor.putBoolean(key, (Boolean) v);
            else if (v instanceof Integer) editor.putInt(key, (Integer) v);
            else if (v instanceof Long) editor.putLong(key, (Long) v);
            else if (v instanceof Double) editor.putInt(key, (int) Math.round((Double) v));
            else if (v instanceof String) editor.putString(key, (String) v);
            else continue;
            count++;
        }
        editor.apply();
        LauncherPreferences.loadPreferences(ctx.getApplicationContext());
        return count;
    }
}
