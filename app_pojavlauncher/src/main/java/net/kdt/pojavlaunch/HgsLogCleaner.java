package net.kdt.pojavlaunch;

import android.content.Context;

import java.io.File;

import net.kdt.pojavlaunch.prefs.LauncherPreferences;

/** Cleans launcher/game logs older than the configured retention (days). */
public final class HgsLogCleaner {
    private HgsLogCleaner() {}

    public static void cleanup(Context ctx) {
        try {
            int days = 7;
            if (LauncherPreferences.DEFAULT_PREF != null) {
                days = LauncherPreferences.DEFAULT_PREF.getInt("hgs_log_retention", 7);
            }
            if (days < 1) days = 1;
            long cutoff = System.currentTimeMillis() - days * 24L * 3600L * 1000L;
            File logs = new File(Tools.DIR_GAME_NEW, "logs");
            deleteOld(logs, cutoff);
            File crash = new File(Tools.DIR_GAME_NEW, "crash-reports");
            deleteOld(crash, cutoff);
        } catch (Throwable ignored) {
        }
    }

    private static void deleteOld(File dir, long cutoff) {
        if (dir == null || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile() && f.lastModified() < cutoff) f.delete();
        }
    }
}
