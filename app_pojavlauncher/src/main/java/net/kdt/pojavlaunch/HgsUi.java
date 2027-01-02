package net.kdt.pojavlaunch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import net.kdt.pojavlaunch.prefs.LauncherPreferences;

import java.io.File;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Shared ZL-style portrait UI builders used by the redesigned Hexaura screens. */
public final class HgsUi {
    public static int BG = 0xFF0B0A09;
    public static int SURFACE = 0xFF12100E;
    public static int VARIANT = 0xFF1A1714;
    public static int OUTLINE = 0xFF2E2822;
    public static int GOLD = 0xFFB8935A;
    public static int GOLD_BRIGHT = 0xFFF0BE62;
    public static int TEXT = 0xFFE8E0D4;
    public static int MUTED = 0xFF9B8F80;
    public static int GREEN = 0xFF7E9B7A;
    public static int ON_PRIMARY = 0xFF17110A;
    public static int PRIMARY_CONTAINER = 0xFF2A2318;

    private static int mix(int c1, int c2, float ratio) {
        int r = Math.round(android.graphics.Color.red(c1) * (1 - ratio) + android.graphics.Color.red(c2) * ratio);
        int g = Math.round(android.graphics.Color.green(c1) * (1 - ratio) + android.graphics.Color.green(c2) * ratio);
        int b = Math.round(android.graphics.Color.blue(c1) * (1 - ratio) + android.graphics.Color.blue(c2) * ratio);
        return android.graphics.Color.rgb(r, g, b);
    }

    public static void applyTheme(Context ctx) {
        try {
            HgsThemeManager.Theme t = HgsThemeManager.getTheme(ctx);
            BG = t.bg;
            SURFACE = t.surface;
            VARIANT = t.variant;
            OUTLINE = t.outline;
            GOLD = t.primary;
            GOLD_BRIGHT = t.primary;
            TEXT = t.text;
            MUTED = t.secondary;
            GREEN = t.accent;
            ON_PRIMARY = t.onPrimary;
            PRIMARY_CONTAINER = mix(t.surface, t.primary, 0.22f);
        } catch (Throwable ignored) {}
    }

    private HgsUi() {}

    public static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable round(int fill, int strokeColor, float radiusDp, Context ctx, float strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(ctx, radiusDp));
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeColor);
        return d;
    }

    public static LinearLayout column(Context ctx) {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context ctx) {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static TextView text(Context ctx, String s, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLineSpacing(0, 1.12f);
        return tv;
    }

    public static View space(Context ctx, int hDp) {
        View v = new View(ctx);
        if (hDp == 0) {
            v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 1), 1));
        } else {
            v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, hDp)));
        }
        return v;
    }

    public static View divider(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(0x332E2822);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        lp.topMargin = dp(ctx, 8);
        lp.bottomMargin = dp(ctx, 8);
        v.setLayoutParams(lp);
        return v;
    }

    public static LinearLayout section(Context ctx) {
        LinearLayout card = column(ctx);
        card.setBackground(round(SURFACE, OUTLINE, 24, ctx, 1));
        int pad = dp(ctx, 18);
        card.setPadding(pad, dp(ctx, 14), pad, dp(ctx, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView header(Context ctx, String title) {
        TextView tv = text(ctx, title, 13f, GOLD_BRIGHT, true);
        tv.setPadding(0, dp(ctx, 4), 0, dp(ctx, 6));
        return tv;
    }

    public static ImageView icon(Context ctx, int res, int tint) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(res);
        if (tint != 0) iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    public interface Click { void run(); }

    public static View rowSwitch(Context ctx, String title, String summary, boolean checked, java.util.function.Consumer<Boolean> onChange) {
        LinearLayout r = row(ctx);
        int pad = dp(ctx, 6);
        r.setPadding(0, pad, 0, pad);
        r.setClickable(true);
        LinearLayout texts = column(ctx);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(text(ctx, title, 16f, TEXT, false));
        if (summary != null && !summary.isEmpty()) {
            TextView sub = text(ctx, summary, 12f, MUTED, false);
            sub.setPadding(0, dp(ctx, 3), dp(ctx, 8), 0);
            texts.addView(sub);
        }
        r.addView(texts);
        com.google.android.material.materialswitch.MaterialSwitch sw = new com.google.android.material.materialswitch.MaterialSwitch(ctx);
        sw.setChecked(checked);
        sw.setClickable(false);
        r.addView(sw);
        r.setOnClickListener(v -> {
            boolean nv = !sw.isChecked();
            sw.setChecked(nv);
            onChange.accept(nv);
        });
        return r;
    }

    public interface SliderFmt { String format(int value); }

    public static View rowSlider(Context ctx, String title, String summary, int value, int min, int max, int step,
                                 SliderFmt fmt, java.util.function.Consumer<Integer> onChange) {
        LinearLayout box = column(ctx);
        box.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));
        LinearLayout top = row(ctx);
        top.addView(topText(ctx, title));
        TextView val = text(ctx, fmt.format(value), 15f, GOLD_BRIGHT, true);
        top.addView(val);
        box.addView(top);
        if (summary != null && !summary.isEmpty()) {
            box.addView(text(ctx, summary, 12f, MUTED, false));
        }
        SeekBar sb = new SeekBar(ctx);
        sb.setBackgroundColor(0x00000000);
        int steps = Math.max(1, (max - min) / step);
        sb.setMax(steps);
        int progress = Math.max(0, Math.min(steps, Math.round((Math.max(min, Math.min(max, value)) - min) / (float) step)));
        sb.setProgress(progress);
        sb.setProgressTintList(ColorStateList.valueOf(GOLD));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(mix(VARIANT, OUTLINE, 0.45f)));
        sb.setThumbTintList(ColorStateList.valueOf(GOLD));
        sb.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), 0);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                int v = min + p * step;
                val.setText(fmt.format(v));
                if (fromUser) onChange.accept(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        box.addView(sb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 36)));
        return box;
    }

    private static TextView topText(Context ctx, String title) {
        TextView tv = text(ctx, title, 16f, TEXT, false);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return tv;
    }

    public static View rowButton(Context ctx, int iconRes, String title, String summary, Click onClick) {
        LinearLayout r = row(ctx);
        int pad = dp(ctx, 8);
        r.setPadding(0, pad, 0, pad);
        r.setClickable(true);
        if (iconRes != 0) {
            ImageView iv = icon(ctx, iconRes, GOLD_BRIGHT);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(ctx, 26), dp(ctx, 26));
            ilp.setMarginEnd(dp(ctx, 12));
            r.addView(iv, ilp);
        }
        LinearLayout texts = column(ctx);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(text(ctx, title, 16f, TEXT, false));
        if (summary != null && !summary.isEmpty()) {
            TextView sub = text(ctx, summary, 12f, MUTED, false);
            sub.setPadding(0, dp(ctx, 3), dp(ctx, 8), 0);
            texts.addView(sub);
        }
        r.addView(texts);
        ImageView chev = icon(ctx, R.drawable.ic_zl_chevron_right, mix(MUTED, GOLD, 0.35f));
        r.addView(chev, new LinearLayout.LayoutParams(dp(ctx, 18), dp(ctx, 18)));
        r.setOnClickListener(v -> onClick.run());
        return r;
    }

    public static View rowEditText(Context ctx, String title, String value, int inputType, java.util.function.Consumer<String> onSave) {
        LinearLayout box = column(ctx);
        box.setPadding(0, dp(ctx, 8), 0, dp(ctx, 8));
        box.addView(text(ctx, title, 16f, TEXT, false));
        EditText et = new EditText(ctx);
        et.setText(value == null ? "" : value);
        et.setTextSize(14f);
        et.setTextColor(TEXT);
        et.setHintTextColor(MUTED);
        et.setInputType(inputType);
        et.setSingleLine(true);
        et.setBackground(round(VARIANT, OUTLINE, 12, ctx, 1));
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        elp.topMargin = dp(ctx, 6);
        box.addView(et, elp);
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable saveRunnable = () -> onSave.accept(et.getText().toString());
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                handler.removeCallbacks(saveRunnable);
                handler.postDelayed(saveRunnable, 350);
            }
        });
        et.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                handler.removeCallbacks(saveRunnable);
                saveRunnable.run();
            }
        });
        et.setOnEditorActionListener((v, actionId, event) -> {
            handler.removeCallbacks(saveRunnable);
            saveRunnable.run();
            return false;
        });
        return box;
    }

    public static LinearLayout topBar(Activity activity, String title, boolean showBack, boolean showHome, boolean showQuickIcons) {
        Context ctx = activity;
        LinearLayout bar = row(ctx);
        bar.setBackgroundColor(BG);
        bar.setPadding(dp(ctx, 8), 0, dp(ctx, 8), 0);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 58));
        bar.setLayoutParams(barLp);
        if (showBack) {
            ImageView back = icon(ctx, R.drawable.ic_zl_back, TEXT);
            back.setPadding(dp(ctx, 12), dp(ctx, 14), dp(ctx, 12), dp(ctx, 14));
            back.setOnClickListener(v -> activity.finish());
            bar.addView(back, new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 52)));
        }
        if (showHome) {
            ImageView home = icon(ctx, R.drawable.ic_zl_home, TEXT);
            home.setPadding(dp(ctx, 12), dp(ctx, 14), dp(ctx, 12), dp(ctx, 14));
            home.setOnClickListener(v -> {
                Intent i = new Intent(ctx, LauncherActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                ctx.startActivity(i);
            });
            bar.addView(home, new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 52)));
        }
        TextView titleView = text(ctx, title, 19f, TEXT, true);
        titleView.setSingleLine(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(dp(ctx, 4));
        bar.addView(titleView, tlp);
        if (showQuickIcons) {
            int[] icons = {R.drawable.ic_zl_folder, R.drawable.ic_zl_gallery, R.drawable.ic_zl_download, R.drawable.ic_zl_settings};
            for (int i = 0; i < icons.length; i++) {
                final int idx = i;
                ImageView iv = icon(ctx, icons[i], TEXT);
                iv.setPadding(dp(ctx, 10), dp(ctx, 15), dp(ctx, 10), dp(ctx, 15));
                iv.setOnClickListener(v -> {
                    if (idx == 0) {
                        if (activity instanceof LauncherActivity) ((LauncherActivity) activity).openGameDirectoryQuick();
                        else {
                            Intent i2 = new Intent(ctx, HgsFileManagerActivity.class);
                            i2.putExtra(HgsFileManagerActivity.EXTRA_PATH, Tools.DIR_GAME_NEW);
                            ctx.startActivity(i2);
                        }
                    } else if (idx == 1) {
                        ctx.startActivity(new Intent(ctx, HgsGalleryActivity.class));
                    } else if (idx == 2) {
                        ctx.startActivity(new Intent(ctx, HgsDownloadActivity.class));
                    } else if (idx == 3) {
                        if (activity instanceof LauncherActivity) ((LauncherActivity) activity).openSettingsQuick();
                        else if (!(activity instanceof HgsSettingsActivity)) ctx.startActivity(new Intent(ctx, HgsSettingsActivity.class));
                    }
                });
                bar.addView(iv, new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 54)));
            }
        }
        return bar;
    }

    public static LinearLayout rail(Context ctx) {
        LinearLayout rail = column(ctx);
        rail.setBackgroundColor(BG);
        rail.setPadding(dp(ctx, 6), dp(ctx, 8), dp(ctx, 6), dp(ctx, 8));
        rail.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, 76), ViewGroup.LayoutParams.MATCH_PARENT));
        return rail;
    }

    public static View railItem(Context ctx, int iconRes, String label, boolean selected, Click onClick) {
        LinearLayout item = column(ctx);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(0, dp(ctx, 10), 0, dp(ctx, 8));
        if (selected) item.setBackground(round(PRIMARY_CONTAINER, mix(SURFACE, GOLD, 0.35f), 20, ctx, 1));
        ImageView iv = icon(ctx, iconRes, selected ? GOLD : MUTED);
        item.addView(iv, new LinearLayout.LayoutParams(dp(ctx, 24), dp(ctx, 24)));
        TextView tv = text(ctx, label, 11f, selected ? GOLD : MUTED, selected);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(ctx, 4), 0, 0);
        item.addView(tv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 6);
        item.setLayoutParams(lp);
        item.setOnClickListener(v -> onClick.run());
        return item;
    }

    public static LinearLayout contentColumn(Context ctx) {
        LinearLayout col = column(ctx);
        int pad = dp(ctx, 10);
        col.setPadding(pad, dp(ctx, 6), pad, dp(ctx, 24));
        return col;
    }

    public static void toast(Context ctx, String s) {
        Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show();
    }

    public static void tintStatusBar(Activity activity) {
        activity.getWindow().setStatusBarColor(SURFACE);
        activity.getWindow().setNavigationBarColor(BG);
    }


    public static void applySafeArea(Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (content == null) return;
        final int pl = content.getPaddingLeft(), pt = content.getPaddingTop(), pr = content.getPaddingRight(), pb = content.getPaddingBottom();
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            androidx.core.graphics.Insets cut = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            androidx.core.graphics.Insets bars = insets.getInsetsIgnoringVisibility(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            int top = Math.max(cut.top, bars.top);
            int bottom = Math.max(cut.bottom, bars.bottom);
            int left = Math.max(cut.left, bars.left);
            int right = Math.max(cut.right, bars.right);
            v.setPadding(pl + left, pt + top, pr + right, pb + bottom);
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(content);
    }

    public static void applyLauncherFullscreen(Activity activity) {
        boolean fs = true;
        if (LauncherPreferences.DEFAULT_PREF != null) {
            fs = LauncherPreferences.DEFAULT_PREF.getBoolean("hgs_fullscreen_launcher", true);
        }
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), !fs);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        if (fs) {
            c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            c.show(WindowInsetsCompat.Type.systemBars());
        }
    }
}
