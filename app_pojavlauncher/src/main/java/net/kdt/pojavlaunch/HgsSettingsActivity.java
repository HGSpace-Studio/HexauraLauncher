package net.kdt.pojavlaunch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.prefs.LauncherPreferences;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** ZL2Plus-style portrait settings hub: left category rail + Material cards. */
public class HgsSettingsActivity extends HgsPortraitActivity {
    private static final String[] CAT_NAMES = {"启动器", "游戏", "控制", "渲染器", "Java", "手柄", "关于"};
    private static final int[] CAT_ICONS = {
            R.drawable.ic_zl_launcher, R.drawable.ic_zl_game, R.drawable.ic_zl_control,
            R.drawable.ic_zl_renderer, R.drawable.ic_zl_java, R.drawable.ic_zl_gamepad, R.drawable.ic_zl_info
    };
    private static final int[] CUSTOM_COLORS = {
            0xFFB8935A, 0xFFE86A6A, 0xFFF29B4B, 0xFF7E9B7A, 0xFF58D6FF,
            0xFF7A8CFF, 0xFFC78BFF, 0xFFFF8AC4, 0xFFE8C15A, 0xFF58E0B0
    };
    private LinearLayout mContent;
    private LinearLayout mRail;
    private int mCategory = 0;

    private final ActivityResultLauncher<String[]> mBgPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importBackground(uri); });
    private final ActivityResultLauncher<String[]> mCursorPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importCursor(uri); });
    private final ActivityResultLauncher<String[]> mVideoPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> { if (uri != null) importVideo(uri); });
    private final ActivityResultLauncher<String> mExportLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) exportSettings(uri);
            });
    private final ActivityResultLauncher<String[]> mImportLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importSettings(uri);
            });

    private SharedPreferences sp() {
        return LauncherPreferences.DEFAULT_PREF != null ? LauncherPreferences.DEFAULT_PREF : getSharedPreferences("DefaultPrefs", MODE_PRIVATE);
    }

    private void reloadPrefs() {
        LauncherPreferences.loadPreferences(getApplicationContext());
    }

    private void putBool(String key, boolean v) {
        sp().edit().putBoolean(key, v).apply();
        reloadPrefs();
    }

    private void putInt(String key, int v) {
        sp().edit().putInt(key, v).apply();
        reloadPrefs();
    }

    private void putStr(String key, String v) {
        sp().edit().putString(key, v).apply();
        reloadPrefs();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.tintStatusBar(this);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "设置", true, true, true));
        LinearLayout body = HgsUi.row(this);
        body.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mRail = HgsUi.rail(this);
        body.addView(mRail);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        mContent = HgsUi.contentColumn(this);
        scroll.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(scroll, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        root.addView(body);
        setContentView(root);
        HgsUi.applyLauncherFullscreen(this);
        buildRail();
        showCategory(mCategory);
    }

    @Override
    protected void onResume() {
        super.onResume();
        HgsUi.applyLauncherFullscreen(this);
        showCategory(mCategory);
    }

    private void buildRail() {
        mRail.removeAllViews();
        for (int i = 0; i < CAT_NAMES.length; i++) {
            final int idx = i;
            mRail.addView(HgsUi.railItem(this, CAT_ICONS[i], CAT_NAMES[i], idx == mCategory, () -> {
                mCategory = idx;
                buildRail();
                showCategory(idx);
            }));
        }
    }

    private void showCategory(int idx) {
        mContent.removeAllViews();
        switch (idx) {
            case 0: buildLauncherPage(); break;
            case 1: buildGamePage(); break;
            case 2: buildControlPage(); break;
            case 3: buildRendererPage(); break;
            case 4: buildJavaPage(); break;
            case 5: buildGamepadPage(); break;
            default: buildAboutPage(); break;
        }
    }

    private LinearLayout pageIntro(String text) {
        LinearLayout card = HgsUi.section(this);
        card.setBackground(HgsUi.round(HgsUi.PRIMARY_CONTAINER, 0, 22, this, 0));
        LinearLayout r = HgsUi.row(this);
        r.addView(HgsUi.icon(this, R.drawable.ic_zl_info, HgsUi.GOLD), new LinearLayout.LayoutParams(HgsUi.dp(this, 20), HgsUi.dp(this, 20)));
        TextView tv = HgsUi.text(this, " " + text, 12.5f, HgsUi.TEXT, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(HgsUi.dp(this, 10));
        r.addView(tv, lp);
        card.addView(r);
        return card;
    }

    // ------------------------------------------------------------------ 启动器
    private void buildLauncherPage() {
        mContent.addView(pageIntro("在此导入或导出启动器设置，并调整主题与启动器外观。"));
        LinearLayout info = HgsUi.section(this);
        info.addView(HgsUi.header(this, "设置导入导出"));
        LinearLayout io = HgsUi.row(this);
        io.addView(chip("导出设置", v -> mExportLauncher.launch("hexaura-settings.json")), chipLp());
        io.addView(chip("导入设置", v -> mImportLauncher.launch(new String[]{"application/json", "*/*"})), chipLp());
        info.addView(io);
        mContent.addView(info);

        LinearLayout appearance = HgsUi.section(this);
        appearance.addView(HgsUi.header(this, "外观"));
        appearance.addView(HgsUi.rowButton(this, R.drawable.ic_zl_color, "颜色主题", "当前：" + currentThemeName(), this::showThemePicker));
        appearance.addView(HgsUi.divider(this));
        appearance.addView(HgsUi.rowButton(this, R.drawable.ic_zl_gallery, "启动器背景", "当前：" + currentBackgroundSummary(), this::showBackgroundDialog));
        appearance.addView(HgsUi.divider(this));
        appearance.addView(HgsUi.rowButton(this, R.drawable.ic_zl_pointer, "游戏鼠标指针", "当前：" + currentCursorSummary(), this::showCursorDialog));
        appearance.addView(HgsUi.divider(this));
        appearance.addView(HgsUi.rowSwitch(this, "全屏模式", "隐藏状态栏与导航栏，沉浸式竖屏界面", sp().getBoolean("hgs_fullscreen_launcher", true), v -> {
            putBool("hgs_fullscreen_launcher", v);
            recreate();
        }));
        int animSpeed = sp().getInt("hgs_anim_speed", 5);
        appearance.addView(HgsUi.rowSlider(this, "动画速度", "影响展开/折叠等界面动画速度", animSpeed, 0, 10, 1, v -> String.valueOf(v), v -> putInt("hgs_anim_speed", v)));
        mContent.addView(appearance);

        LinearLayout download = HgsUi.section(this);
        download.addView(HgsUi.header(this, "下载与日志"));
        download.addView(HgsUi.rowButton(this, R.drawable.ic_zl_download, "文件下载源", "当前：" + ("cn".equals(sp().getString("downloadSource", "default")) ? "优先使用镜像源（自动测速）" : "优先使用官方源"), this::showDownloadSourceDialog));
        int retention = sp().getInt("hgs_log_retention", 7);
        download.addView(HgsUi.rowSlider(this, "日志保留天数", "超过天数的启动器日志会自动清理", retention, 1, 14, 1, v -> v + " 天", v -> {
            putInt("hgs_log_retention", v);
            HgsLogCleaner.cleanup(getApplicationContext());
        }));
        download.addView(HgsUi.rowButton(this, R.drawable.ic_zl_log, "分享启动器日志", "导出最近的日志文件并分享", () -> Tools.shareLog(this)));
        mContent.addView(download);

        LinearLayout adv = HgsUi.section(this);
        adv.addView(HgsUi.header(this, "高级"));
        adv.addView(HgsUi.rowButton(this, R.drawable.ic_zl_time, "游玩时长统计", "累计游玩时长、启动次数与各版本统计", () -> startActivity(new Intent(this, HgsPlayTimeActivity.class))));
        adv.addView(HgsUi.divider(this));
        adv.addView(HgsUi.rowButton(this, R.drawable.ic_zl_settings, "原生高级选项（旧版页面）", "视频、控制、Java、手柄映射、实验性等全部原生选项", () -> {
            Intent i = new Intent(this, HgsLegacyPrefActivity.class);
            i.putExtra(HgsLegacyPrefActivity.EXTRA_FRAGMENT, "net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceFragment");
            startActivity(i);
        }));
        mContent.addView(adv);
    }

    private String currentBackgroundSummary() {
        if (HgsThemeManager.hasCustomVideo(this)) return "自定义视频";
        if (HgsThemeManager.hasCustomBackground(this)) return "自定义图片";
        return "默认像素星月海岛";
    }

    private String currentCursorSummary() {
        return HgsThemeManager.cursorName(sp().getString("hgs_mouse_cursor", "transparent"));
    }

    private void showBackgroundDialog() {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 16);
        box.setPadding(pad, HgsUi.dp(this, 6), pad, pad);
        box.addView(HgsUi.text(this, "启动器背景", 19f, HgsUi.TEXT, true));
        TextView cur = HgsUi.text(this, "当前：" + currentBackgroundSummary(), 12f, HgsUi.MUTED, false);
        cur.setPadding(0, HgsUi.dp(this, 4), 0, HgsUi.dp(this, 8));
        box.addView(cur);
        final androidx.appcompat.app.AlertDialog[] holder = new androidx.appcompat.app.AlertDialog[1];
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_gallery, "选择背景图片", "从相册选择一张图片作为主界面背景", () -> {
            if (holder[0] != null) holder[0].dismiss();
            mBgPicker.launch(new String[]{"image/*"});
        }));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_video, "选择背景视频", "MP4 视频循环播放，可静音/调音量", () -> {
            if (holder[0] != null) holder[0].dismiss();
            mVideoPicker.launch(new String[]{"video/*"});
        }));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_restore, "恢复默认背景", "清除自定义图片/视频，使用像素星月海岛默认背景", () -> {
            HgsThemeManager.clearCustomBackground(this);
            if (holder[0] != null) holder[0].dismiss();
            toast("已恢复默认像素星月海岛背景");
            showCategory(mCategory);
        }));
        box.addView(HgsUi.divider(this));
        int videoVol = sp().getInt("hgs_bg_video_volume", 0);
        box.addView(HgsUi.rowSlider(this, "视频背景音量", "0 为静音（默认），返回主界面后生效", videoVol, 0, 100, 5, v -> v + "%", v -> putInt("hgs_bg_video_volume", v)));
        int opacity = sp().getInt("hgs_bg_opacity", 80);
        box.addView(HgsUi.rowSlider(this, "背景不透明度", "越低越能透出背景画面", opacity, 20, 100, 5, v -> v + "%", v -> putInt("hgs_bg_opacity", v)));
        int blur = sp().getInt("hgs_bg_blur", 0);
        box.addView(HgsUi.rowSlider(this, "背景模糊效果", "Android 12+ 实时模糊背景（0 为关闭）", blur, 0, 40, 2, v -> v + "dp", v -> putInt("hgs_bg_blur", v)));
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(sv)
                .setNegativeButton("完成", null)
                .create();
        holder[0] = dialog;
        dialog.setOnDismissListener(d -> showCategory(mCategory));
        dialog.show();
    }

    private void showCursorDialog() {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 16);
        box.setPadding(pad, HgsUi.dp(this, 6), pad, pad);
        box.addView(HgsUi.text(this, "游戏鼠标指针", 19f, HgsUi.TEXT, true));
        TextView cur = HgsUi.text(this, "当前：" + currentCursorSummary(), 12f, HgsUi.MUTED, false);
        cur.setPadding(0, HgsUi.dp(this, 4), 0, HgsUi.dp(this, 8));
        box.addView(cur);
        final androidx.appcompat.app.AlertDialog[] holder = new androidx.appcompat.app.AlertDialog[1];
        String[] ids = {"transparent", "crab", "arrow"};
        String[] labels = {"透明（基岩触控）", "像素小蟹", "像素箭头"};
        for (int i = 0; i < ids.length; i++) {
            final String id = ids[i];
            boolean sel = id.equals(sp().getString("hgs_mouse_cursor", "transparent"));
            box.addView(HgsUi.rowButton(this, sel ? R.drawable.ic_zl_restore : R.drawable.ic_zl_pointer, (sel ? "● " : "○ ") + labels[i], "", () -> {
                putStr("hgs_mouse_cursor", id);
                if (holder[0] != null) holder[0].dismiss();
                showCategory(mCategory);
            }));
        }
        box.addView(HgsUi.divider(this));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_gallery, "自定义指针图片…", "从相册选择 PNG 图片（建议透明底小图）", () -> {
            if (holder[0] != null) holder[0].dismiss();
            mCursorPicker.launch(new String[]{"image/*"});
        }));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_restore, "清除自定义指针", "删除自定义图片并恢复透明（基岩触控）", () -> {
            HgsCustomAssets.clearCustomCursor(this);
            putStr("hgs_mouse_cursor", "transparent");
            if (holder[0] != null) holder[0].dismiss();
            toast("已清除自定义指针");
            showCategory(mCategory);
        }));
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this).setView(box).setNegativeButton("关闭", null).create();
        holder[0] = dialog;
        dialog.show();
    }

    private String currentThemeName() {
        String id = sp().getString("hgs_theme", "crab");
        if ("custom".equals(id)) return "自定义";
        return HgsThemeManager.themeName(id);
    }

    private void showDownloadSourceDialog() {
        String cur = sp().getString("downloadSource", "default");
        String[] labels = {"优先使用官方源（Mojang / Fabric / GitHub）", "优先使用镜像源（自动测速）"};
        int checked = "cn".equals(cur) ? 1 : 0;
        new MaterialAlertDialogBuilder(this)
                .setTitle("文件下载源")
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    putStr("downloadSource", which == 1 ? "cn" : "default");
                    sp().edit().putBoolean("hgs_download_source_v3", true).apply();
                    d.dismiss();
                    showCategory(mCategory);
                })
                .show();
    }

    private void showThemePicker() {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, "颜色主题", 20f, HgsUi.TEXT, true));
        String[] names = {"暗夜暖阳", "深海蓝", "像素日落", "薄荷绿", "经典黑金"};
        String[] ids = {"crab", "ocean", "sunset", "mint", "midnight"};
        String cur = sp().getString("hgs_theme", "crab");
        for (int i = 0; i < names.length; i++) {
            final String id = ids[i];
            LinearLayout r = HgsUi.row(this);
            r.setPadding(0, HgsUi.dp(this, 10), 0, HgsUi.dp(this, 10));
            r.setClickable(true);
            TextView tv = HgsUi.text(this, (id.equals(cur) ? "●  " : "○  ") + names[i], 16f, HgsUi.TEXT, false);
            r.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(HgsUi.icon(this, R.drawable.ic_zl_color, HgsThemeManager.getThemeById(id).primary));
            r.setOnClickListener(v -> {
                putStr("hgs_theme", id);
                recreate();
            });
            box.addView(r);
        }
        box.addView(HgsUi.divider(this));
        box.addView(HgsUi.text(this, "自定义主题色", 15f, HgsUi.GOLD_BRIGHT, true));
        LinearLayout palette = HgsUi.row(this);
        palette.setPadding(0, HgsUi.dp(this, 8), 0, 0);
        for (int c : CUSTOM_COLORS) {
            TextView dot = HgsUi.text(this, "  ", 16f, c, true);
            dot.setBackground(HgsUi.round(c, 0xFFFFFFFF, 16, this, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(HgsUi.dp(this, 30), HgsUi.dp(this, 30));
            lp.setMarginEnd(HgsUi.dp(this, 8));
            dot.setOnClickListener(v -> {
                putStr("hgs_custom_color", String.format("#%06X", 0xFFFFFF & c));
                putStr("hgs_theme", "custom");
                recreate();
            });
            palette.addView(dot, lp);
        }
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(palette);
        box.addView(hsv);
        new MaterialAlertDialogBuilder(this).setView(box).setNegativeButton("关闭", null).show();
    }

    // ------------------------------------------------------------------ 游戏
    private void buildGamePage() {
        mContent.addView(pageIntro("游戏运行相关：Java 运行时、内存分配、JVM 参数与文件校验。"));
        LinearLayout sec = HgsUi.section(this);
        sec.addView(HgsUi.header(this, "内存与启动"));
        int alloc = LauncherPreferences.PREF_RAM_ALLOCATION;
        if (alloc < 256) alloc = 1024;
        sec.addView(HgsUi.rowSlider(this, "游戏内存分配", "分配给 Minecraft 的最大内存", alloc, 256, 8192, 128, v -> v + " MB", v -> putInt("allocation", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowEditText(this, "自定义 JVM 参数", sp().getString("javaArgs", ""), InputType.TYPE_CLASS_TEXT, v -> putStr("javaArgs", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_zl_java, "Java 运行时管理", "下载、导入或删除 Java 运行时（JRE 8 / 17 / 21 / 25）", () -> {
            Intent i = new Intent(this, HgsLegacyPrefActivity.class);
            i.putExtra(HgsLegacyPrefActivity.EXTRA_FRAGMENT, "net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceJavaFragment");
            startActivity(i);
        }));
        mContent.addView(sec);
        LinearLayout check = HgsUi.section(this);
        check.addView(HgsUi.header(this, "文件校验与日志"));
        check.addView(HgsUi.rowSwitch(this, "检查游戏文件完整性", "启动前校验已下载文件的 SHA1", sp().getBoolean("checkLibraries", true), v -> putBool("checkLibraries", v)));
        check.addView(HgsUi.divider(this));
        check.addView(HgsUi.rowSwitch(this, "校验版本清单", "下载版本时校验版本 JSON 清单", sp().getBoolean("verifyManifest", true), v -> putBool("verifyManifest", v)));
        mContent.addView(check);
    }

    // ------------------------------------------------------------------ 控制
    private void buildControlPage() {
        mContent.addView(pageIntro("鼠标灵敏度、触控、手势、陀螺仪与按键布局。"));
        LinearLayout sec = HgsUi.section(this);
        sec.addView(HgsUi.header(this, "触控与按键"));
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_hgs_controls, "自定义控制键", "编辑按键布局、基岩外观、导入自定义贴图", () -> startActivity(new Intent(this, CustomControlsActivity.class))));
        sec.addView(HgsUi.rowSwitch(this, "隐藏按键编辑页浮窗球", "仅在按键编辑界面隐藏浮窗球；游戏中点击左下角打开菜单", sp().getBoolean("hgs_floating_ball_hidden", false), v -> putBool("hgs_floating_ball_hidden", v)));
        sec.addView(HgsUi.divider(this));
        int mouseSpeed = sp().getInt("mousespeed", 150);
        sec.addView(HgsUi.rowSlider(this, "视角灵敏度", "鼠标 / 触控视角转动速度（基岩预设 150%）", mouseSpeed, 25, 300, 5, v -> v + "%", v -> putInt("mousespeed", v)));
        int touchSens = sp().getInt("hgs_touch_sens", 100);
        sec.addView(HgsUi.rowSlider(this, "触控灵敏度", "屏幕滑动转动视角的额外倍率", touchSens, 25, 300, 5, v -> v + "%", v -> putInt("hgs_touch_sens", v)));
        sec.addView(HgsUi.rowSwitch(this, "反转视角 X 轴", "左右视角反向", sp().getBoolean("hgs_invert_x", false), v -> putBool("hgs_invert_x", v)));
        sec.addView(HgsUi.rowSwitch(this, "反转视角 Y 轴", "上下视角反向", sp().getBoolean("hgs_invert_y", false), v -> putBool("hgs_invert_y", v)));
        sec.addView(HgsUi.divider(this));
        int mouseScale = sp().getInt("mousescale", 100);
        sec.addView(HgsUi.rowSlider(this, "虚拟鼠标大小", "虚拟鼠标指针缩放", mouseScale, 25, 300, 5, v -> v + "%", v -> putInt("mousescale", v)));
        int btnScale = sp().getInt("buttonscale", 100);
        sec.addView(HgsUi.rowSlider(this, "按钮缩放", "所有自定义按键的整体缩放", btnScale, 50, 200, 5, v -> v + "%", v -> putInt("buttonscale", v)));
        int longPress = sp().getInt("timeLongPressTrigger", 300);
        sec.addView(HgsUi.rowSlider(this, "长按触发延迟", "长按按键触发的时间", longPress, 100, 1000, 50, v -> v + " ms", v -> putInt("timeLongPressTrigger", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowSwitch(this, "禁用双击交换副手", "关闭双击屏幕交换副手物品", sp().getBoolean("disableDoubleTap", false), v -> putBool("disableDoubleTap", v)));
        sec.addView(HgsUi.rowSwitch(this, "禁用手势", "关闭快捷手势操作", sp().getBoolean("disableGestures", false), v -> putBool("disableGestures", v)));
        sec.addView(HgsUi.rowSwitch(this, "键盘平移输入框", "软键盘弹出时平移输入框", sp().getBoolean("keyboardPanning", true), v -> putBool("keyboardPanning", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowSwitch(this, "强制启用 TouchController", "即使整合包未安装也加载 TouchController", sp().getBoolean("forceEnableTouchController", false), v -> putBool("forceEnableTouchController", v)));
        mContent.addView(sec);

        LinearLayout gyro = HgsUi.section(this);
        gyro.addView(HgsUi.header(this, "陀螺仪控制"));
        gyro.addView(HgsUi.rowSwitch(this, "启用陀螺仪", "使用设备陀螺仪转动视角", sp().getBoolean("enableGyro", false), v -> putBool("enableGyro", v)));
        int gs = sp().getInt("gyroSensitivity", 100);
        gyro.addView(HgsUi.rowSlider(this, "陀螺仪灵敏度", "", gs, 25, 300, 5, v -> v + "%", v -> putInt("gyroSensitivity", v)));
        int gr = sp().getInt("gyroSampleRate", 16);
        gyro.addView(HgsUi.rowSlider(this, "陀螺仪采样率", "", gr, 5, 50, 1, v -> v + " Hz", v -> putInt("gyroSampleRate", v)));
        gyro.addView(HgsUi.rowSwitch(this, "陀螺仪数值平滑", "减少陀螺仪抖动", sp().getBoolean("gyroSmoothing", true), v -> putBool("gyroSmoothing", v)));
        gyro.addView(HgsUi.rowSwitch(this, "反转陀螺仪 X 轴", "", sp().getBoolean("gyroInvertX", false), v -> putBool("gyroInvertX", v)));
        gyro.addView(HgsUi.rowSwitch(this, "反转陀螺仪 Y 轴", "", sp().getBoolean("gyroInvertY", false), v -> putBool("gyroInvertY", v)));
        mContent.addView(gyro);
    }

    // ------------------------------------------------------------------ 渲染器
    private void buildRendererPage() {
        mContent.addView(pageIntro("全局渲染器、分辨率缩放、性能与 Zink / Vulkan 选项。"));
        LinearLayout sec = HgsUi.section(this);
        sec.addView(HgsUi.header(this, "渲染器"));
        String currentRenderer = sp().getString("hgs_global_renderer", "");
        Tools.RenderersList list = Tools.getCompatibleRenderers(this);
        String disp = "跟随版本设置";
        for (int i = 0; i < list.rendererIds.size(); i++) {
            if (list.rendererIds.get(i).equals(currentRenderer)) disp = list.rendererDisplayNames[i];
        }
        final String curDisp = disp;
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_hgs_display, "全局渲染器", "当前：" + curDisp, () -> showRendererDialog(list)));
        int res = sp().getInt("resolutionRatio", Math.round(LauncherPreferences.PREF_SCALE_FACTOR * 100));
        if (res < 25) res = 100;
        sec.addView(HgsUi.rowSlider(this, "分辨率缩放", "越低的数值可提高性能，较高则增强画面质量", res, 25, 200, 5, v -> v + "%", v -> putInt("resolutionRatio", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowSwitch(this, "游戏全屏（忽略刘海）", "游戏内忽略刘海与挖孔屏安全区域", sp().getBoolean("ignoreNotch", true), v -> putBool("ignoreNotch", v)));
        sec.addView(HgsUi.rowSwitch(this, "持续性能模式", "提供更稳定的性能，可能降低响应速度并减少发热", sp().getBoolean("sustainedPerformance", LauncherPreferences.PREF_SUSTAINED_PERFORMANCE), v -> putBool("sustainedPerformance", v)));
        sec.addView(HgsUi.rowSwitch(this, "使用 SurfaceView 渲染", "使用单独的 Surface 图层（部分 Android 17 设备可能导致横屏异常）", sp().getBoolean("alternate_surface", false), v -> putBool("alternate_surface", v)));
        mContent.addView(sec);

        LinearLayout zink = HgsUi.section(this);
        zink.addView(HgsUi.header(this, "Zink / Vulkan"));
        zink.addView(HgsUi.rowSwitch(this, "使用系统 Vulkan 驱动程序", "使用系统内置 Vulkan 驱动（适用于 Adreno GPU），而不是默认的 Turnip 驱动", sp().getBoolean("zinkPreferSystemDriver", false), v -> putBool("zinkPreferSystemDriver", v)));
        zink.addView(HgsUi.rowSwitch(this, "Zink 垂直同步", "通过系统接口为 Zink 渲染器启用垂直同步", sp().getBoolean("vsync_in_zink", true), v -> putBool("vsync_in_zink", v)));
        zink.addView(HgsUi.rowSwitch(this, "强制垂直同步", "强制开启垂直同步", sp().getBoolean("force_vsync", LauncherPreferences.PREF_FORCE_VSYNC), v -> putBool("force_vsync", v)));
        zink.addView(HgsUi.divider(this));
        zink.addView(HgsUi.rowSwitch(this, "强制在高性能核心运行", "将 Minecraft 渲染线程绑定到高性能大核", sp().getBoolean("bigCoreAffinity", false), v -> putBool("bigCoreAffinity", v)));
        zink.addView(HgsUi.rowSwitch(this, "着色器日志记录", "将转换后的着色器代码输出到日志文件", sp().getBoolean("dump_shaders", false), v -> putBool("dump_shaders", v)));
        zink.addView(HgsUi.divider(this));
        zink.addView(HgsUi.rowButton(this, R.drawable.ic_zl_renderer, "MobileGlues 高级渲染设置", "GLSL 缓存、ANGLE、计算着色器扩展等", () -> {
            Intent i = new Intent(this, HgsLegacyPrefActivity.class);
            i.putExtra(HgsLegacyPrefActivity.EXTRA_FRAGMENT, "net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceVideoFragment");
            startActivity(i);
        }));
        mContent.addView(zink);
    }

    private void showRendererDialog(Tools.RenderersList list) {
        List<String> names = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        names.add("跟随版本设置");
        ids.add("");
        for (int i = 0; i < list.rendererIds.size(); i++) {
            names.add(list.rendererDisplayNames[i]);
            ids.add(list.rendererIds.get(i));
        }
        String cur = sp().getString("hgs_global_renderer", "");
        int checked = Math.max(0, ids.indexOf(cur));
        new MaterialAlertDialogBuilder(this)
                .setTitle("全局渲染器")
                .setSingleChoiceItems(names.toArray(new String[0]), checked, (d, which) -> {
                    putStr("hgs_global_renderer", ids.get(which));
                    d.dismiss();
                    showCategory(mCategory);
                })
                .show();
    }

    // ------------------------------------------------------------------ Java
    private void buildJavaPage() {
        mContent.addView(pageIntro("Java 运行时与 JVM 参数；Hexaura 内置 arm64 JRE 8 / 17 / 21 / 25。"));
        LinearLayout sec = HgsUi.section(this);
        sec.addView(HgsUi.header(this, "Java 运行时"));
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_zl_java, "管理 Java 运行时", "刷新 / 导入 / 查看已安装的 Java 运行时", () -> {
            Intent i = new Intent(this, HgsLegacyPrefActivity.class);
            i.putExtra(HgsLegacyPrefActivity.EXTRA_FRAGMENT, "net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceJavaFragment");
            startActivity(i);
        }));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowEditText(this, "自定义 JVM 参数", sp().getString("javaArgs", ""), InputType.TYPE_CLASS_TEXT, v -> putStr("javaArgs", v)));
        int alloc = LauncherPreferences.PREF_RAM_ALLOCATION < 256 ? 1024 : LauncherPreferences.PREF_RAM_ALLOCATION;
        sec.addView(HgsUi.rowSlider(this, "内存分配", "", alloc, 256, 8192, 128, v -> v + " MB", v -> putInt("allocation", v)));
        mContent.addView(sec);
        LinearLayout sec2 = HgsUi.section(this);
        sec2.addView(HgsUi.header(this, "安装器与工具"));
        sec2.addView(HgsUi.rowButton(this, R.drawable.ic_zl_java, "执行 Jar / 安装模组加载器", "Fabric / Forge / NeoForge / OptiFine / Quilt", () -> Tools.installMod(this, false)));
        mContent.addView(sec2);
    }

    // ------------------------------------------------------------------ 手柄
    private void buildGamepadPage() {
        mContent.addView(pageIntro("外接手柄映射、摇杆死区与 SDL 输入事件。"));
        LinearLayout sec = HgsUi.section(this);
        sec.addView(HgsUi.header(this, "手柄"));
        int dz = sp().getInt("gamepad_deadzone_scale", 100);
        sec.addView(HgsUi.rowSlider(this, "摇杆死区缩放", "调整外接手柄摇杆的死区范围", dz, 50, 200, 5, v -> v + "%", v -> putInt("gamepad_deadzone_scale", v)));
        sec.addView(HgsUi.rowSwitch(this, "强制通过 SDL 传递手柄事件", "手柄通过 SDL 事件直通给游戏", sp().getBoolean("gamepadPassthruForced", false), v -> putBool("gamepadPassthruForced", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_zl_gamepad, "手柄按键映射", "打开完整控制设置进行手柄按键重映射", () -> {
            Intent i = new Intent(this, HgsLegacyPrefActivity.class);
            i.putExtra(HgsLegacyPrefActivity.EXTRA_FRAGMENT, "net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceControlFragment");
            startActivity(i);
        }));
        mContent.addView(sec);
    }

    // ------------------------------------------------------------------ 关于
    private void buildAboutPage() {
        LinearLayout head = HgsUi.section(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.addView(HgsUi.icon(this, R.drawable.ic_hgs_logo, 0), new LinearLayout.LayoutParams(HgsUi.dp(this, 72), HgsUi.dp(this, 72)));
        TextView name = HgsUi.text(this, "Hexaura Launcher", 20f, HgsUi.TEXT, true);
        name.setGravity(Gravity.CENTER);
        head.addView(name);
        TextView ver = HgsUi.text(this, "小蟹启动器 · v" + HgsUpdateManager.currentVersionName(this) + " · HGSpace Studio MC 部门", 12f, HgsUi.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, HgsUi.dp(this, 4), 0, HgsUi.dp(this, 8));
        head.addView(ver);
        head.addView(chip("检查更新", v -> HgsUpdateManager.checkAndPrompt(this, false)));
        mContent.addView(head);
        LinearLayout about = HgsUi.section(this);
        about.addView(HgsUi.header(this, "关于与链接"));
        about.addView(HgsUi.rowButton(this, R.drawable.ic_zl_launcher, "关于小蟹启动器", "开发者、官网、QQ 群与免责声明", () -> startActivity(new Intent(this, HgsAboutActivity.class))));
        about.addView(HgsUi.rowButton(this, R.drawable.ic_zl_info, "官方网站", "www.hgspace.work", () -> Tools.openURL(this, "https://www.hgspace.work")));
        about.addView(HgsUi.rowButton(this, R.drawable.ic_zl_search, "GitHub 项目", "github.com/HGSpace-Studio/HexauraLauncher", () -> Tools.openURL(this, "https://github.com/HGSpace-Studio/HexauraLauncher")));
        about.addView(HgsUi.rowButton(this, R.drawable.ic_zl_info, "免责声明", "本应用与 Microsoft / Mojang 无关", () -> new MaterialAlertDialogBuilder(this)
                .setTitle("免责声明")
                .setMessage("Hexaura Launcher 与 Microsoft、Mojang 或 Minecraft 官方无任何关联。Minecraft 是 Microsoft 的商标。请使用正版账号游玩。")
                .setPositiveButton("确定", null).show()));
        mContent.addView(about);
    }

    // ------------------------------------------------------------------ chips & pickers
    private TextView chip(String label, android.view.View.OnClickListener click) {
        TextView tv = HgsUi.text(this, label, 14f, HgsUi.TEXT, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        tv.setPadding(HgsUi.dp(this, 16), HgsUi.dp(this, 11), HgsUi.dp(this, 16), HgsUi.dp(this, 11));
        tv.setOnClickListener(click);
        return tv;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(HgsUi.dp(this, 8));
        return lp;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void importCursor(Uri uri) {
        try {
            HgsCustomAssets.saveCursorFromUri(getApplicationContext(), uri);
            putStr("hgs_mouse_cursor", "custom");
            toast("自定义鼠标指针已应用");
            showCategory(mCategory);
        } catch (Exception e) {
            toast("指针设置失败：" + e.getMessage());
        }
    }

    private void importVideo(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new Exception("无法读取视频");
            HgsThemeManager.saveCustomVideo(getApplicationContext(), in);
            toast("视频背景已设置，返回主界面即可看到");
            showCategory(mCategory);
        } catch (Exception e) {
            toast("视频背景设置失败：" + e.getMessage());
        }
    }

    private void importBackground(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new Exception("无法读取图片");
            HgsThemeManager.saveCustomBackground(getApplicationContext(), in);
            toast("启动器背景已更新，返回主界面即可看到");
            showCategory(mCategory);
        } catch (Exception e) {
            toast("背景设置失败：" + e.getMessage());
        }
    }

    private void exportSettings(Uri uri) {
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new Exception("无法写入文件");
            HgsPrefsTransfer.exportTo(this, out);
            toast("设置已导出");
        } catch (Exception e) {
            toast("导出失败：" + e.getMessage());
        }
    }

    private void importSettings(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new Exception("无法读取文件");
            int count = HgsPrefsTransfer.importFrom(this, in);
            toast("已导入 " + count + " 项设置");
            recreate();
        } catch (Exception e) {
            toast("导入失败：" + e.getMessage());
        }
    }
}
