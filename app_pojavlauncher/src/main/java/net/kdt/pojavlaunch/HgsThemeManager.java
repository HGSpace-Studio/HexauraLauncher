package net.kdt.pojavlaunch;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import net.kdt.pojavlaunch.prefs.LauncherPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Runtime pixel themes, custom launcher background and in-game cursor selection. */
public final class HgsThemeManager {
    public static final String PREF_THEME = "hgs_theme";
    public static final String PREF_CURSOR = "hgs_mouse_cursor";
    public static final String PREF_BACKGROUND_CUSTOM = "hgs_background_custom";
    private static final String BACKGROUND_FILE = "hgs_background.img";
    public static final String PREF_BACKGROUND_VIDEO = "hgs_background_video";
    private static final String BACKGROUND_VIDEO_FILE = "hgs_background.mp4";

    public static final class Theme {
        public final String id;
        public final String displayName;
        public final int bg, surface, variant, outline, primary, onPrimary, accent, text, secondary;

        Theme(String id, String displayName, int bg, int surface, int variant, int outline,
              int primary, int onPrimary, int accent, int text, int secondary) {
            this.id = id;
            this.displayName = displayName;
            this.bg = bg;
            this.surface = surface;
            this.variant = variant;
            this.outline = outline;
            this.primary = primary;
            this.onPrimary = onPrimary;
            this.accent = accent;
            this.text = text;
            this.secondary = secondary;
        }

        Theme(String id, String displayName, String bg, String surface, String variant, String outline,
              String primary, String onPrimary, String accent, String text, String secondary) {
            this.id = id;
            this.displayName = displayName;
            this.bg = Color.parseColor(bg);
            this.surface = Color.parseColor(surface);
            this.variant = Color.parseColor(variant);
            this.outline = Color.parseColor(outline);
            this.primary = Color.parseColor(primary);
            this.onPrimary = Color.parseColor(onPrimary);
            this.accent = Color.parseColor(accent);
            this.text = Color.parseColor(text);
            this.secondary = Color.parseColor(secondary);
        }
    }

    private static final List<Theme> THEMES = new ArrayList<>();
    static {
        THEMES.add(new Theme("crab", "暗夜暖阳", "#0B0A09", "#12100E", "#1A1714", "#2E2822",
                "#B8935A", "#17110A", "#7E9B7A", "#E8E0D4", "#9B8F80"));
        THEMES.add(new Theme("ocean", "深海蓝", "#071421", "#0B1E32", "#12314D", "#1E4A72",
                "#58D6FF", "#06202C", "#7CF0D4", "#EFFAFF", "#8FB4D0"));
        THEMES.add(new Theme("sunset", "像素日落", "#1B1214", "#291A1B", "#392424", "#5C3A34",
                "#F2A65A", "#2A1608", "#E07A5F", "#FFF3E6", "#D9B5A6"));
        THEMES.add(new Theme("mint", "薄荷绿", "#0C1917", "#132625", "#1C3734", "#2C544F",
                "#7CF0D4", "#08201C", "#FFD447", "#F2FFFC", "#9BC9C1"));
        THEMES.add(new Theme("midnight", "经典黑金", "#111214", "#1B1C20", "#26272D", "#3C3E46",
                "#E8C15A", "#1A1608", "#B8C4D4", "#F7F7F7", "#A5A8B0"));
    }

    private HgsThemeManager() {
    }

    private static int mixColor(int c1, int c2, float ratio) {
        int r = Math.round(Color.red(c1) * (1 - ratio) + Color.red(c2) * ratio);
        int g = Math.round(Color.green(c1) * (1 - ratio) + Color.green(c2) * ratio);
        int b = Math.round(Color.blue(c1) * (1 - ratio) + Color.blue(c2) * ratio);
        return Color.rgb(r, g, b);
    }

    public static Theme createCustomTheme(int primary) {
        return new Theme("custom", "自定义", 0xFF0B0A09, 0xFF12100E,
                mixColor(0xFF12100E, primary, 0.20f), mixColor(0xFF2E2822, primary, 0.38f),
                primary, 0xFF17110A, mixColor(primary, 0xFFFFFFFF, 0.18f),
                0xFFE8E0D4, mixColor(0xFF9B8F80, primary, 0.45f));
    }

    public static int customColorFromPrefs() {
        int color = 0xFFB8935A;
        if (LauncherPreferences.DEFAULT_PREF != null) {
            String hex = LauncherPreferences.DEFAULT_PREF.getString("hgs_custom_color", "#B8935A");
            try { color = Color.parseColor(hex); } catch (Throwable ignored) {}
        }
        return color;
    }

    public static Theme getTheme(Context context) {
        String id = "crab";
        if (LauncherPreferences.DEFAULT_PREF != null) {
            id = LauncherPreferences.DEFAULT_PREF.getString(PREF_THEME, "crab");
        }
        if ("custom".equals(id)) return createCustomTheme(customColorFromPrefs());
        for (Theme theme : THEMES) {
            if (theme.id.equals(id)) return theme;
        }
        return THEMES.get(0);
    }

    public static Theme getThemeById(String id) {
        for (Theme theme : THEMES) {
            if (theme.id.equals(id)) return theme;
        }
        return THEMES.get(0);
    }

    public static String themeName(String id) {
        if ("custom".equals(id)) return "自定义";
        return getThemeById(id).displayName;
    }

    public static String cursorName(String value) {
        if ("crab".equals(value)) return "像素小蟹";
        if ("arrow".equals(value)) return "像素箭头";
        if ("custom".equals(value)) return "自定义图片";
        return "透明（基岩触控）";
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static GradientDrawable rounded(int fill, int stroke, int radiusDp, Context context, int strokeDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        if (strokeDp > 0) drawable.setStroke(dp(context, strokeDp), stroke);
        return drawable;
    }

    /** Runtime theme overlay resource for the given theme id. */
    public static int themeOverlayRes(String themeId) {
        if ("ocean".equals(themeId)) return R.style.ThemeOverlay_Hgs_Ocean;
        if ("sunset".equals(themeId)) return R.style.ThemeOverlay_Hgs_Sunset;
        if ("mint".equals(themeId)) return R.style.ThemeOverlay_Hgs_Mint;
        if ("midnight".equals(themeId)) return R.style.ThemeOverlay_Hgs_Midnight;
        return R.style.ThemeOverlay_Hgs_Crab;
    }

    /** Apply the selected theme overlay to an Activity/Context before its views are inflated. */
    public static void applyThemeOverlay(Context context) {
        if (context == null) return;
        Theme theme = getTheme(context);
        context.getTheme().applyStyle(themeOverlayRes(theme.id), true);
    }

    public static void applyLauncherActivity(Activity activity) {
        Theme theme = getTheme(activity);
        Window window = activity.getWindow();
        window.setStatusBarColor(theme.bg);
        window.setNavigationBarColor(theme.bg);
        View content = activity.findViewById(android.R.id.content);
        if (content != null) content.setBackgroundColor(theme.bg);
        View topBar = activity.findViewById(R.id.top_bar);
        if (topBar instanceof MaterialCardView) {
            ((MaterialCardView) topBar).setCardBackgroundColor(theme.surface);
        }
        View account = activity.findViewById(R.id.account_spinner);
        if (account != null) account.setBackgroundColor(theme.surface);
        View settings = activity.findViewById(R.id.setting_button);
        if (settings instanceof MaterialButton) {
            ((MaterialButton) settings).setIconTint(null);
        }
    }

    public static void applyMainMenu(View root, Context context) {
        Theme theme = getTheme(context);
        root.setBackgroundColor(theme.bg);
        ImageView background = root.findViewById(R.id.home_background_image);
        View scrim = root.findViewById(R.id.home_background_scrim);
        Bitmap custom = loadCustomBackground(context);
        boolean hasVideo = hasCustomVideo(context);
        View videoContainer = root.findViewById(R.id.home_background_video_container);
        android.widget.VideoView videoView = root.findViewById(R.id.home_background_video);
        if (videoContainer != null && videoView != null) {
            if (hasVideo) {
                videoContainer.setVisibility(View.VISIBLE);
                String path = videoBackgroundFile(context).getAbsolutePath();
                if (!path.equals(videoView.getTag())) {
                    videoView.setTag(path);
                    videoView.setVideoPath(path);
                }
                final float volume = (LauncherPreferences.DEFAULT_PREF != null
                        ? LauncherPreferences.DEFAULT_PREF.getInt("hgs_bg_video_volume", 0) : 0) / 100f;
                videoView.setOnPreparedListener(mp -> {
                    mp.setLooping(true);
                    mp.setVolume(volume, volume);
                    if (videoContainer instanceof android.widget.FrameLayout && mp.getVideoWidth() > 0 && mp.getVideoHeight() > 0) {
                        int cw = videoContainer.getWidth(), ch = videoContainer.getHeight();
                        if (cw > 0 && ch > 0) {
                            float sc = Math.max(cw / (float) mp.getVideoWidth(), ch / (float) mp.getVideoHeight());
                            android.widget.FrameLayout.LayoutParams vlp = new android.widget.FrameLayout.LayoutParams(
                                    Math.round(mp.getVideoWidth() * sc), Math.round(mp.getVideoHeight() * sc));
                            vlp.gravity = android.view.Gravity.CENTER;
                            videoView.setLayoutParams(vlp);
                        }
                    }
                    videoView.start();
                });
            } else {
                videoContainer.setVisibility(View.GONE);
                if (videoView.isPlaying()) videoView.stopPlayback();
                videoView.setTag(null);
            }
        }
        int bgOpacity = 80;
        int bgBlur = 0;
        if (LauncherPreferences.DEFAULT_PREF != null) {
            bgOpacity = LauncherPreferences.DEFAULT_PREF.getInt("hgs_bg_opacity", 80);
            bgBlur = LauncherPreferences.DEFAULT_PREF.getInt("hgs_bg_blur", 0);
        }
        if (background != null) {
            if (custom != null) background.setImageBitmap(custom);
            else background.setImageResource(R.drawable.hgs_default_background);
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                if (bgBlur > 0) {
                    float radius = bgBlur * context.getResources().getDisplayMetrics().density;
                    background.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(radius, radius, android.graphics.Shader.TileMode.CLAMP));
                } else {
                    background.setRenderEffect(null);
                }
            }
        }
        if (scrim != null) {
            int alpha = Math.max(40, Math.min(255, Math.round(255f * (bgOpacity / 100f) * ((custom != null || hasVideo) ? 0.90f : 0.82f))));
            scrim.setBackgroundColor(Color.argb(alpha, Color.red(theme.bg), Color.green(theme.bg), Color.blue(theme.bg)));
        }
        ImageView logo = root.findViewById(R.id.home_account_avatar);
        if (logo != null) logo.setBackground(rounded(theme.variant, theme.outline, 14, context, 1));
        colorText(root.findViewById(R.id.home_account_name), theme.text);
        colorText(root.findViewById(R.id.home_account_type), theme.secondary);
        tintImage(root.findViewById(R.id.home_account_chevron), theme.primary);
        styleCard(root, R.id.home_account_card, theme, context);
        View accCardView = root.findViewById(R.id.home_account_card);
        if (accCardView instanceof MaterialCardView) {
            ((MaterialCardView) accCardView).setRadius(dp(context, 24));
        }
        colorText(root.findViewById(R.id.home_skin_hint), theme.secondary);
        styleCard(root, R.id.servers_card, theme, context);
        styleCard(root, R.id.saves_card, theme, context);
        styleCard(root, R.id.resource_center_button, theme, context);
        styleCard(root, R.id.more_card, theme, context);
        tintImage(root.findViewById(R.id.saves_arrow), theme.primary);
        tintImage(root.findViewById(R.id.more_arrow), theme.primary);
        colorText(root.findViewById(R.id.servers_summary), theme.secondary);
        colorText(root.findViewById(R.id.saves_summary), theme.secondary);
        colorText(root.findViewById(R.id.servers_title), theme.text);
        colorText(root.findViewById(R.id.saves_title), theme.text);
        colorText(root.findViewById(R.id.resource_title), theme.text);
        colorText(root.findViewById(R.id.more_title), theme.text);
        int[] actionIds = {R.id.custom_control_button, R.id.install_jar_button, R.id.share_logs_button, R.id.open_files_button};
        for (int id : actionIds) {
            View view = root.findViewById(id);
            if (view instanceof MaterialButton) {
                MaterialButton button = (MaterialButton) view;
                button.setBackgroundTintList(ColorStateList.valueOf(theme.variant));
                button.setTextColor(theme.text);
                button.setIconTint(null);
            }
        }
        View bottom = root.findViewById(R.id._background_display_view);
        if (bottom != null) {
            GradientDrawable bar = new GradientDrawable();
            bar.setShape(GradientDrawable.RECTANGLE);
            bar.setColor(theme.surface);
            bar.setStroke(dp(context, 2), theme.outline);
            float radius = dp(context, 20);
            bar.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
            bottom.setBackground(bar);
        }
        View play = root.findViewById(R.id.play_button);
        if (play instanceof MaterialButton) {
            MaterialButton button = (MaterialButton) play;
            button.setBackgroundTintList(ColorStateList.valueOf(theme.variant));
            button.setTextColor(theme.primary);
            button.setIconTint(ColorStateList.valueOf(theme.primary));
            button.setStrokeColor(ColorStateList.valueOf(theme.primary));
            button.setStrokeWidth(dp(context, 2));
            button.setCornerRadius(dp(context, 16));
            button.setRippleColor(ColorStateList.valueOf(theme.primary));
        }
        View edit = root.findViewById(R.id.edit_profile_button);
        if (edit instanceof MaterialButton) {
            ((MaterialButton) edit).setIconTint(null);
        }
    }

    private static void styleCard(View root, int id, Theme theme, Context context) {
        View view = root.findViewById(id);
        if (!(view instanceof MaterialCardView)) return;
        MaterialCardView card = (MaterialCardView) view;
        card.setCardBackgroundColor(theme.surface);
        card.setStrokeColor(theme.outline);
        card.setRadius(dp(context, 20));
        card.setStrokeWidth(Math.max(1, dp(context, 1)));
        card.setRippleColor(ColorStateList.valueOf(Color.argb(40, 255, 255, 255)));
    }

    private static void tintImage(View view, int color) {
        if (view instanceof ImageView) ((ImageView) view).setImageTintList(ColorStateList.valueOf(color));
    }

    private static void colorText(View view, int color) {
        if (view instanceof TextView) ((TextView) view).setTextColor(color);
    }

    public static void applyAbout(Activity activity) {
        Theme theme = getTheme(activity);
        Window window = activity.getWindow();
        window.setStatusBarColor(theme.bg);
        window.setNavigationBarColor(theme.bg);
        View root = activity.findViewById(R.id.hgs_about_root);
        if (root == null) root = activity.findViewById(android.R.id.content);
        styleTree(root, theme, activity);
        View version = activity.findViewById(R.id.hgs_about_version);
        if (version instanceof TextView) ((TextView) version).setTextColor(theme.secondary);
        View website = activity.findViewById(R.id.hgs_about_website);
        if (website instanceof MaterialButton) ((MaterialButton) website).setTextColor(theme.primary);
    }

    private static void styleTree(View view, Theme theme, Context context) {
        if (view == null) return;
        if (!(view instanceof MaterialCardView)) view.setBackgroundColor(0);
        if (view instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) view;
            card.setCardBackgroundColor(theme.surface);
            card.setStrokeColor(theme.outline);
            card.setRippleColor(ColorStateList.valueOf(Color.argb(36, 255, 255, 255)));
        } else if (view instanceof MaterialButton) {
            MaterialButton button = (MaterialButton) view;
            button.setBackgroundTintList(ColorStateList.valueOf(theme.variant));
            button.setTextColor(theme.text);
        }
        if (view.getId() == R.id.hgs_about_root) {
            view.setBackgroundColor(theme.bg);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) styleTree(group.getChildAt(i), theme, context);
        }
    }

    public static void applyResourceCenter(View root, Context context) {
        Theme theme = getTheme(context);
        if (root != null) root.setBackgroundColor(theme.bg);
        if (root == null) return;
        View overlay = root.findViewById(R.id.search_mod_overlay);
        if (overlay instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) overlay;
            card.setCardBackgroundColor(theme.surface);
            card.setStrokeColor(theme.outline);
        }
        int[] chipIds = {R.id.chip_category_mod, R.id.chip_category_resourcepack, R.id.chip_category_shader, R.id.chip_category_modpack};
        for (int id : chipIds) {
            View chipView = root.findViewById(id);
            if (!(chipView instanceof Chip)) continue;
            Chip chip = (Chip) chipView;
            chip.setChipBackgroundColor(new ColorStateList(new int[][]{
                    new int[]{android.R.attr.state_checked}, new int[]{}
            }, new int[]{theme.variant, theme.surface}));
            chip.setTextColor(new ColorStateList(new int[][]{
                    new int[]{android.R.attr.state_checked}, new int[]{}
            }, new int[]{theme.primary, theme.secondary}));
            chip.setChipStrokeColor(new ColorStateList(new int[][]{
                    new int[]{android.R.attr.state_checked}, new int[]{}
            }, new int[]{theme.primary, theme.outline}));
            chip.setChipStrokeWidth(dp(context, 1));
        }
        View filter = root.findViewById(R.id.search_mod_filter);
        if (filter instanceof MaterialButton) ((MaterialButton) filter).setIconTint(null);
    }

    public static void applySettingsRoot(View root, Context context) {
        Theme theme = getTheme(context);
        if (root != null) {
            root.setBackgroundColor(theme.bg);
            final int iconSize = Math.round(44f * context.getResources().getDisplayMetrics().density);
            root.getViewTreeObserver().addOnGlobalLayoutListener(() -> scalePreferenceIcons(root, iconSize));
        }
    }

    private static void scalePreferenceIcons(View view, int size) {
        if (view instanceof android.widget.ImageView) {
            android.widget.ImageView iv = (android.widget.ImageView) view;
            if (iv.getId() == android.R.id.icon) {
                android.view.ViewGroup.LayoutParams lp = iv.getLayoutParams();
                if (lp != null && (lp.width != size || lp.height != size)) {
                    lp.width = size;
                    lp.height = size;
                    iv.setLayoutParams(lp);
                }
                iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                iv.setPadding(0, 0, 0, 0);
            }
            return;
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) scalePreferenceIcons(vg.getChildAt(i), size);
        }
    }

    public static File backgroundFile(Context context) {
        return new File(context.getFilesDir(), BACKGROUND_FILE);
    }

    public static boolean hasCustomBackground(Context context) {
        File file = backgroundFile(context);
        return file.isFile() && file.length() > 0;
    }

    public static void saveCustomBackground(Context context, InputStream input) throws IOException {
        File temp = new File(context.getFilesDir(), BACKGROUND_FILE + ".tmp");
        try (InputStream in = input; FileOutputStream out = new FileOutputStream(temp)) {
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        }
        File target = backgroundFile(context);
        if (target.exists()) target.delete();
        if (!temp.renameTo(target)) throw new IOException("无法保存背景图片");
        File oldVideo = videoBackgroundFile(context);
        if (oldVideo.exists()) oldVideo.delete();
        if (LauncherPreferences.DEFAULT_PREF != null) {
            LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_BACKGROUND_CUSTOM, true)
                    .putBoolean(PREF_BACKGROUND_VIDEO, false).apply();
        }
    }

    public static void clearCustomBackground(Context context) {
        File file = backgroundFile(context);
        if (file.exists()) file.delete();
        File video = videoBackgroundFile(context);
        if (video.exists()) video.delete();
        if (LauncherPreferences.DEFAULT_PREF != null) {
            LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_BACKGROUND_CUSTOM, false)
                    .putBoolean(PREF_BACKGROUND_VIDEO, false).apply();
        }
    }

    public static File videoBackgroundFile(Context context) {
        return new File(context.getFilesDir(), BACKGROUND_VIDEO_FILE);
    }

    public static boolean hasCustomVideo(Context context) {
        if (LauncherPreferences.DEFAULT_PREF != null && !LauncherPreferences.DEFAULT_PREF.getBoolean(PREF_BACKGROUND_VIDEO, false)) return false;
        File file = videoBackgroundFile(context);
        return file.isFile() && file.length() > 0;
    }

    public static void saveCustomVideo(Context context, InputStream input) throws IOException {
        File temp = new File(context.getFilesDir(), BACKGROUND_VIDEO_FILE + ".tmp");
        try (InputStream in = input; FileOutputStream out = new FileOutputStream(temp)) {
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        }
        File target = videoBackgroundFile(context);
        if (target.exists()) target.delete();
        if (!temp.renameTo(target)) throw new IOException("无法保存背景视频");
        if (LauncherPreferences.DEFAULT_PREF != null) {
            LauncherPreferences.DEFAULT_PREF.edit().putBoolean(PREF_BACKGROUND_VIDEO, true)
                    .putBoolean(PREF_BACKGROUND_CUSTOM, true).apply();
        }
    }

    public static Bitmap loadCustomBackground(Context context) {
        File file = backgroundFile(context);
        if (!file.isFile()) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int maxSide = 1440;
            int sample = 1;
            while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Drawable getMouseCursorDrawable(Context context) {
        String mode = "transparent";
        if (LauncherPreferences.DEFAULT_PREF != null) {
            mode = LauncherPreferences.DEFAULT_PREF.getString(PREF_CURSOR, "transparent");
        }
        if ("custom".equals(mode)) {
            Bitmap custom = HgsCustomAssets.loadCustomCursor(context);
            if (custom != null) {
                android.graphics.drawable.BitmapDrawable drawable = new android.graphics.drawable.BitmapDrawable(context.getResources(), custom);
                drawable.setTargetDensity(context.getResources().getDisplayMetrics());
                return drawable;
            }
            mode = "transparent";
        }
        int res;
        if ("crab".equals(mode)) res = R.drawable.ic_cursor_pixel_crab;
        else if ("arrow".equals(mode)) res = R.drawable.ic_cursor_pixel_arrow;
        else res = R.drawable.ic_mouse_pointer;
        return ResourcesCompat.getDrawable(context.getResources(), res, context.getTheme());
    }
}
