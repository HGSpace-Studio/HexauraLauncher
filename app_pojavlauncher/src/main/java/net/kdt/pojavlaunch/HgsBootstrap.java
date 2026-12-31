package net.kdt.pojavlaunch;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import net.kdt.pojavlaunch.modloaders.modpacks.api.CommonApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModLoader;
import net.kdt.pojavlaunch.modloaders.modpacks.api.NotificationDownloadListener;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

/** First-launch bootstrap that installs the bundled HGSpaceland modpack. */
public final class HgsBootstrap {
    private static final String TAG = "HgsBootstrap";
    private static final String PACK_ASSET = "hlauncher/xiaoxie-1.0.mrpack";
    private static final String PACK_NAME = "小蟹优化-1.0";
    private static final String PREF_DONE = "hgs_bundled_pack_v1";

    private HgsBootstrap() {
    }

    public static void ensureInstalled(LauncherActivity activity) {
        SharedPreferences pref = LauncherPreferences.DEFAULT_PREF;
        if (pref == null || pref.getBoolean(PREF_DONE, false)) return;

        try {
            LauncherProfiles.load();
            String existingKey = findProfileKey();
            if (existingKey != null) {
                pref.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, existingKey).apply();
                LauncherProfiles.write();
                pref.edit().putBoolean(PREF_DONE, true).apply();
                return;
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Unable to inspect existing profiles", throwable);
        }

        PojavApplication.sExecutorService.execute(() -> {
            File cacheFile = new File(Tools.DIR_CACHE, "xiaoxie-1.0.mrpack");
            try {
                try (InputStream in = activity.getAssets().open(PACK_ASSET);
                     OutputStream out = new FileOutputStream(cacheFile)) {
                    byte[] buffer = new byte[262144];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                }
                LauncherProfiles.load();
                ModLoader loaderInfo = new CommonApi(activity.getString(R.string.curseforge_api_key)).importModpack(cacheFile);
                cacheFile.delete();
                if (loaderInfo == null) throw new IOException("无法解析内置整合包");
                loaderInfo.getDownloadTask(new NotificationDownloadListener(activity, loaderInfo)).run();
                LauncherProfiles.load();
                String key = findProfileKey();
                if (key != null) {
                    pref.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, key).apply();
                    LauncherProfiles.write();
                }
                pref.edit().putBoolean(PREF_DONE, true).apply();
                new Handler(Looper.getMainLooper()).post(() -> {
                    Toast.makeText(activity, "小蟹优化-1.0 已内置安装完成", Toast.LENGTH_LONG).show();
                    try {
                        activity.recreate();
                    } catch (Throwable ignored) {
                    }
                });
            } catch (Throwable throwable) {
                Log.e(TAG, "Failed to install bundled modpack", throwable);
                try {
                    cacheFile.delete();
                } catch (Throwable ignored) {
                }
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(activity, "内置整合包安装失败: " + throwable.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private static String findProfileKey() {
        if (LauncherProfiles.mainProfileJson == null || LauncherProfiles.mainProfileJson.profiles == null) return null;
        for (Map.Entry<String, MinecraftProfile> entry : LauncherProfiles.mainProfileJson.profiles.entrySet()) {
            if (entry.getValue() != null && PACK_NAME.equals(entry.getValue().name)) return entry.getKey();
        }
        return null;
    }
}
