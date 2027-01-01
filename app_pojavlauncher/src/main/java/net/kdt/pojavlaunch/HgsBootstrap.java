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
    private static final String PREF_MAINMENU_VER = "hgs_mainmenu_ui_ver";
    private static final String PREF_CONTROLS_V2 = "hgs_controlmap_v6";
    private static final int MAINMENU_VER = 120;
    private static final String MAINMENU_ASSET = "hlauncher/hgspace-mainmenu-1.2.0.jar";
    private static final String MAINMENU_FILE = "hgspace-mainmenu-1.2.0.jar";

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
                removeLegacyDefaultProfiles(existingKey);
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
                    removeLegacyDefaultProfiles(key);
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

    /** Push the updated HGSpace main-menu UI mod into already-installed 小蟹优化 instances. */
    public static void ensureMainMenuUpdated(LauncherActivity activity) {
        SharedPreferences pref = LauncherPreferences.DEFAULT_PREF;
        try {
            LauncherProfiles.load();
            if (LauncherProfiles.mainProfileJson != null && LauncherProfiles.mainProfileJson.profiles != null) {
                String currentKey = pref != null ? pref.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, "") : "";
                String packKey = findProfileKey();
                if (packKey != null) {
                    removeLegacyDefaultProfiles(packKey);
                    MinecraftProfile cur = LauncherProfiles.mainProfileJson.profiles.get(currentKey);
                    if (cur == null || ("1.7.10".equals(cur.lastVersionId) && cur.name != null && cur.name.toLowerCase().contains("default"))) {
                        if (pref != null) pref.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, packKey).apply();
                    }
                    LauncherProfiles.write();
                }
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Unable to clean legacy profiles", throwable);
        }
        if (pref == null || pref.getInt(PREF_MAINMENU_VER, 0) >= MAINMENU_VER) return;
        try {
            LauncherProfiles.load();
            if (LauncherProfiles.mainProfileJson == null || LauncherProfiles.mainProfileJson.profiles == null) return;
            boolean updatedAny = false;
            for (Map.Entry<String, MinecraftProfile> entry : LauncherProfiles.mainProfileJson.profiles.entrySet()) {
                MinecraftProfile profile = entry.getValue();
                if (profile == null) continue;
                String name = profile.name == null ? "" : profile.name;
                String dir = profile.gameDir == null ? "" : profile.gameDir;
                if (!name.contains("小蟹优化") && !dir.contains("小蟹优化")) continue;
                File gameDir = Tools.getGameDirPath(profile);
                File modsDir = new File(gameDir, "mods");
                if (!modsDir.exists() && !modsDir.mkdirs()) continue;
                File target = new File(modsDir, MAINMENU_FILE);
                File[] existing = modsDir.listFiles((d, n) -> n.startsWith("hgspace-mainmenu-") && n.endsWith(".jar"));
                if (existing != null) {
                    for (File old : existing) {
                        if (!old.getName().equals(MAINMENU_FILE)) {
                            try { old.delete(); } catch (Throwable ignored) {}
                        }
                    }
                }
                if (!target.exists() || target.length() < 1000) {
                    try (InputStream in = activity.getAssets().open(MAINMENU_ASSET);
                         OutputStream out = new FileOutputStream(target)) {
                        byte[] buffer = new byte[16384];
                        int read;
                        while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                    }
                }
                updatedAny = true;
            }
            if (updatedAny || pref.getBoolean(PREF_DONE, false)) {
                pref.edit().putInt(PREF_MAINMENU_VER, MAINMENU_VER).apply();
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Unable to update hgspace-mainmenu mod", throwable);
        }
    }

    /** Replace the legacy English card drawer layout with the Chinese Bedrock-style control map. */
    public static void ensureDefaultControls(LauncherActivity activity) {
        SharedPreferences pref = LauncherPreferences.DEFAULT_PREF;
        if (pref == null || pref.getBoolean(PREF_CONTROLS_V2, false)) return;
        try {
            File def = new File(Tools.CTRLDEF_FILE);
            boolean stale = true; // versioned migration: upgrade the bundled default layout
            if (stale) {
                File mods = new File(Tools.CTRLMAP_PATH);
                if (!mods.exists()) mods.mkdirs();
                if (def.exists()) {
                    try { org.apache.commons.io.FileUtils.copyFile(def, new File(mods, "default_legacy.json")); } catch (Throwable ignored) {}
                }
                try (InputStream in = activity.getAssets().open("default.json");
                     OutputStream out = new FileOutputStream(def)) {
                    byte[] buffer = new byte[16384];
                    int read;
                    while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                }
            }
            pref.edit().putBoolean(PREF_CONTROLS_V2, true).apply();
        } catch (Throwable throwable) {
            Log.w(TAG, "Unable to update default control layout", throwable);
        }
    }

    /** Remove the old bundled "(Default) 1.7.10" profile, keeping only the 小蟹优化 profile. */
    private static void removeLegacyDefaultProfiles(String keepKey) {
        try {
            if (LauncherProfiles.mainProfileJson == null || LauncherProfiles.mainProfileJson.profiles == null) return;
            java.util.Iterator<Map.Entry<String, MinecraftProfile>> it = LauncherProfiles.mainProfileJson.profiles.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, MinecraftProfile> e = it.next();
                MinecraftProfile p = e.getValue();
                if (p == null || e.getKey().equals(keepKey)) continue;
                String name = p.name == null ? "" : p.name.trim();
                String ver = p.lastVersionId == null ? "" : p.lastVersionId.trim();
                if ("1.7.10".equals(ver) && (name.equalsIgnoreCase("(Default)") || name.equalsIgnoreCase("Default") || name.isEmpty())) {
                    it.remove();
                }
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Unable to remove legacy default profile", throwable);
        }
    }

    private static String findProfileKey() {
        if (LauncherProfiles.mainProfileJson == null || LauncherProfiles.mainProfileJson.profiles == null) return null;
        for (Map.Entry<String, MinecraftProfile> entry : LauncherProfiles.mainProfileJson.profiles.entrySet()) {
            if (entry.getValue() != null && PACK_NAME.equals(entry.getValue().name)) return entry.getKey();
        }
        return null;
    }
}
