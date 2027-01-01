package net.kdt.pojavlaunch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Player-owned art assets: custom launcher logo, mouse cursor and Bedrock button textures. */
public final class HgsCustomAssets {
    public static final int REQ_ICON_PICK = 0x4831;
    private static final String LOGO_FILE = "hgs_logo.img";
    private static final String CURSOR_FILE = "hgs_cursor.img";
    private static final String ICON_DIR = "custom_icons";
    private static final String ICON_PREFIX = "custom:";
    public static final String PREF_LOGO_CUSTOM = "hgs_logo_custom";
    private static Runnable sIconCallback;

    private HgsCustomAssets() {
    }

    public static File logoFile(Context context) {
        return new File(context.getFilesDir(), LOGO_FILE);
    }

    public static File cursorFile(Context context) {
        return new File(context.getFilesDir(), CURSOR_FILE);
    }

    private static File iconDir(Context context) {
        File dir = new File(context.getFilesDir(), ICON_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static boolean hasCustomLogo(Context context) {
        File f = logoFile(context);
        return f.isFile() && f.length() > 0;
    }

    public static boolean hasCustomCursor(Context context) {
        File f = cursorFile(context);
        return f.isFile() && f.length() > 0;
    }

    public static void saveLogoFromUri(Context context, Uri uri) throws IOException {
        saveScaledPng(context, uri, logoFile(context), 512);
        if (net.kdt.pojavlaunch.prefs.LauncherPreferences.DEFAULT_PREF != null) {
            net.kdt.pojavlaunch.prefs.LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_LOGO_CUSTOM, true).apply();
        }
    }

    public static void clearCustomLogo(Context context) {
        File f = logoFile(context);
        if (f.exists()) f.delete();
        if (net.kdt.pojavlaunch.prefs.LauncherPreferences.DEFAULT_PREF != null) {
            net.kdt.pojavlaunch.prefs.LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_LOGO_CUSTOM, false).apply();
        }
    }

    public static void saveCursorFromUri(Context context, Uri uri) throws IOException {
        saveScaledPng(context, uri, cursorFile(context), 256);
        if (net.kdt.pojavlaunch.prefs.LauncherPreferences.DEFAULT_PREF != null) {
            net.kdt.pojavlaunch.prefs.LauncherPreferences.DEFAULT_PREF.edit().putString(HgsThemeManager.PREF_CURSOR, "custom").apply();
        }
    }

    public static void clearCustomCursor(Context context) {
        File f = cursorFile(context);
        if (f.exists()) f.delete();
    }

    public static Bitmap loadCustomLogo(Context context) {
        if (!hasCustomLogo(context)) return null;
        return decodeFileScaled(logoFile(context), 512);
    }

    public static Bitmap loadCustomCursor(Context context) {
        if (!hasCustomCursor(context)) return null;
        return decodeFileScaled(cursorFile(context), 256);
    }

    public static String importIcon(Context context, Uri uri) throws IOException {
        String name = "custom_" + System.currentTimeMillis() + ".png";
        File target = new File(iconDir(context), name);
        saveScaledPng(context, uri, target, 256);
        return ICON_PREFIX + name;
    }

    public static boolean isCustomIcon(String id) {
        return id != null && id.startsWith(ICON_PREFIX);
    }

    public static File iconFile(Context context, String id) {
        if (!isCustomIcon(id)) return null;
        String name = id.substring(ICON_PREFIX.length());
        if (name.contains("/") || name.contains("\\") || name.contains("..")) return null;
        return new File(iconDir(context), name);
    }

    public static List<String> listCustomIcons(Context context) {
        File[] files = iconDir(context).listFiles((dir, name) -> name.toLowerCase().endsWith(".png"));
        List<String> out = new ArrayList<>();
        if (files == null) return out;
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (File f : files) {
            if (out.size() >= 24) break;
            if (f.isFile() && f.length() > 0) out.add(ICON_PREFIX + f.getName());
        }
        return out;
    }

    public static void startIconPicker(Activity activity, Runnable onImported) {
        sIconCallback = onImported;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/png", "image/jpeg", "image/webp"});
        try {
            activity.startActivityForResult(intent, REQ_ICON_PICK);
        } catch (Exception e) {
            sIconCallback = null;
            Toast.makeText(activity, "无法打开图片选择器：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    public static boolean handleActivityResult(Activity activity, int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_ICON_PICK) return false;
        final Runnable callback = sIconCallback;
        sIconCallback = null;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return true;
        final Uri uri = data.getData();
        final Context app = activity.getApplicationContext();
        PojavApplication.sExecutorService.execute(() -> {
            final String[] result = new String[1];
            final String[] error = new String[1];
            try {
                result[0] = importIcon(app, uri);
            } catch (Exception e) {
                error[0] = e.getMessage();
            }
            activity.runOnUiThread(() -> {
                if (error[0] != null) {
                    Toast.makeText(activity, "自定义贴图导入失败：" + error[0], Toast.LENGTH_LONG).show();
                    return;
                }
                sLastImportedIcon = result[0];
                if (callback != null) callback.run();
                Toast.makeText(activity, "已导入自定义贴图", Toast.LENGTH_SHORT).show();
            });
        });
        return true;
    }

    public static Activity findActivity(Context c) {
        while (c instanceof android.content.ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((android.content.ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    private static volatile String sLastImportedIcon;

    public static String consumeLastImportedIcon() {
        String v = sLastImportedIcon;
        sLastImportedIcon = null;
        return v;
    }

    private static void saveScaledPng(Context context, Uri uri, File target, int maxSide) throws IOException {
        Bitmap bmp = decodeUriScaled(context, uri, maxSide);
        if (bmp == null) throw new IOException("无法读取图片");
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("无法保存图片");
        } finally {
            bmp.recycle();
        }
        if (target.exists()) target.delete();
        if (!temp.renameTo(target)) throw new IOException("无法写入图片文件");
    }

    private static Bitmap decodeUriScaled(Context context, Uri uri, int maxSide) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap decoded;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            decoded = BitmapFactory.decodeStream(in, null, opts);
        }
        if (decoded == null) return null;
        int w = decoded.getWidth(), h = decoded.getHeight();
        int max = Math.max(w, h);
        if (max > maxSide) {
            float scale = (float) maxSide / max;
            Bitmap scaled = Bitmap.createScaledBitmap(decoded, Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(h * scale)), true);
            if (scaled != decoded) decoded.recycle();
            return scaled;
        }
        return decoded;
    }

    private static Bitmap decodeFileScaled(File file, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
