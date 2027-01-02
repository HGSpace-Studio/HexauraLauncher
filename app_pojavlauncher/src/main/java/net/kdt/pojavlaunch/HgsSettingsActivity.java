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

import net.kdt.pojavlaunch.contracts.OpenDocumentWithExtension;
import net.kdt.pojavlaunch.multirt.MultiRTUtils;
import net.kdt.pojavlaunch.multirt.Runtime;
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
    private ScrollView mScroll;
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
    private final ActivityResultLauncher<Object> mRuntimeInstallLauncher = registerForActivityResult(
            new OpenDocumentWithExtension("xz"), uri -> {
                if (uri != null) {
                    Tools.installRuntimeFromUri(this, uri);
                    toast("开始导入 Java 运行时，导入完成后刷新列表即可看到");
                }
            });
    private boolean mRuntimeBusy = false;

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
        mScroll = scroll;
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
                if (mScroll != null) mScroll.post(() -> mScroll.scrollTo(0, 0));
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
            box.addView(HgsUi.rowButton(this, sel ? R.drawable.ic_zl_check : R.drawable.ic_zl_pointer, (sel ? "● " : "○ ") + labels[i], "", () -> {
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
        mContent.addView(pageIntro("游戏文件校验、启动兼容性与实验性选项；Java 运行时与内存分配位于「Java」分类。"));
        LinearLayout check = HgsUi.section(this);
        check.addView(HgsUi.header(this, "文件校验与日志"));
        check.addView(HgsUi.rowSwitch(this, "检查游戏文件完整性", "启动前校验已下载文件的 SHA1", sp().getBoolean("checkLibraries", true), v -> putBool("checkLibraries", v)));
        check.addView(HgsUi.divider(this));
        check.addView(HgsUi.rowSwitch(this, "校验版本清单", "下载版本时校验版本 JSON 清单", sp().getBoolean("verifyManifest", true), v -> putBool("verifyManifest", v)));
        mContent.addView(check);

        LinearLayout compat = HgsUi.section(this);
        compat.addView(HgsUi.header(this, "兼容性与实验性"));
        compat.addView(HgsUi.rowSwitch(this, "启用 Cosmetica 披风", "为 OptiFine 加载 Cosmetica（原 Arc）披风", sp().getBoolean("arc_capes", false), v -> putBool("arc_capes", v)));
        compat.addView(HgsUi.divider(this));
        compat.addView(HgsUi.rowSwitch(this, "强制运行 Sodium", "实验性：可能导致画面异常或崩溃，出现问题不提供帮助", sp().getBoolean("sodium_override", false), v -> {
            if (!v) {
                putBool("sodium_override", false);
                return;
            }
            new MaterialAlertDialogBuilder(this)
                    .setTitle("强制运行 Sodium")
                    .setMessage("使用 Sodium 可能导致画面异常与崩溃，且出现问题不会提供任何帮助。确定要启用吗？")
                    .setNegativeButton("取消", (d, w) -> showCategory(mCategory))
                    .setPositiveButton("仍然启用", (d, w) -> {
                        putBool("sodium_override", true);
                        showCategory(mCategory);
                    })
                    .setOnCancelListener(d -> showCategory(mCategory))
                    .show();
        }));
        mContent.addView(compat);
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
        sec.addView(HgsUi.rowSwitch(this, "启动时开启虚拟鼠标", "进入游戏时自动显示虚拟鼠标指针", sp().getBoolean("mouse_start", false), v -> putBool("mouse_start", v)));
        sec.addView(HgsUi.rowSwitch(this, "始终使用虚拟鼠标", "使用虚拟光标控制鼠标，而不是直接捕获指针", sp().getBoolean("always_grab_mouse", false), v -> putBool("always_grab_mouse", v)));
        sec.addView(HgsUi.divider(this));
        int btnScale = sp().getInt("buttonscale", 100);
        sec.addView(HgsUi.rowSlider(this, "按钮缩放", "所有自定义按键的整体缩放", btnScale, 80, 250, 5, v -> v + "%", v -> putInt("buttonscale", v)));
        sec.addView(HgsUi.rowSwitch(this, "按键标签全部大写", "关闭后允许自定义按键使用小写字母", sp().getBoolean("buttonAllCaps", true), v -> putBool("buttonAllCaps", v)));
        int longPress = sp().getInt("timeLongPressTrigger", 300);
        sec.addView(HgsUi.rowSlider(this, "长按触发延迟", "长按按键触发的时间", longPress, 100, 1000, 10, v -> v + " ms", v -> putInt("timeLongPressTrigger", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowSwitch(this, "禁用双击交换副手", "关闭双击屏幕交换副手物品", sp().getBoolean("disableDoubleTap", false), v -> putBool("disableDoubleTap", v)));
        sec.addView(HgsUi.rowSwitch(this, "禁用手势", "关闭快捷手势操作", sp().getBoolean("disableGestures", false), v -> putBool("disableGestures", v)));
        sec.addView(HgsUi.rowSwitch(this, "键盘平移输入框", "软键盘弹出时平移输入框", sp().getBoolean("keyboardPanning", true), v -> putBool("keyboardPanning", v)));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowSwitch(this, "强制启用 TouchController", "即使整合包未安装也加载 TouchController", sp().getBoolean("forceEnableTouchController", false), v -> putBool("forceEnableTouchController", v)));
        int vib = sp().getInt("touchControllerVibrateLength", 100);
        sec.addView(HgsUi.rowSlider(this, "TouchController 震动时长", "使用 TouchController 时的震动持续时间", vib, 10, 1000, 10, v -> v + " ms", v -> putInt("touchControllerVibrateLength", v)));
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
        mContent.addView(zink);

        LinearLayout mg = HgsUi.section(this);
        mg.addView(HgsUi.header(this, "MobileGlues 高级渲染设置"));
        String cache = sp().getString("mg_renderer_setting_glsl_cache_size", "128");
        mg.addView(HgsUi.rowEditText(this, "最大 GLSL 缓存大小（MB，默认 128）", cache, InputType.TYPE_CLASS_NUMBER, v -> {
            try {
                int n = Integer.parseInt(v.trim());
                if (n > 0 && n <= 4096) putStr("mg_renderer_setting_glsl_cache_size", String.valueOf(n));
            } catch (NumberFormatException ignored) {}
        }));
        mg.addView(HgsUi.divider(this));
        String[] angleLabels = {"尽可能禁用", "尽可能启用", "禁用", "启用"};
        String[] angleValues = {"0", "1", "2", "3"};
        String curAngle = sp().getString("mg_renderer_setting_angle", "1");
        int angleIdx = 1;
        for (int i = 0; i < angleValues.length; i++) if (angleValues[i].equals(curAngle)) angleIdx = i;
        final int fAngleIdx = angleIdx;
        mg.addView(HgsUi.rowButton(this, R.drawable.ic_zl_renderer, "使用 ANGLE 作为驱动", "当前：" + angleLabels[fAngleIdx], () ->
                showChoicePreference("使用 ANGLE 作为驱动", angleLabels, angleValues, curAngle, "1", "mg_renderer_setting_angle")));
        mg.addView(HgsUi.divider(this));
        String[] errLabels = {"自动", "不忽略错误", "忽略着色器 / 程序错误", "忽略着色器 / 程序 / 帧缓冲错误", "忽略全部错误"};
        String[] errValues = {"0", "1", "2", "3", "4"};
        String curErr = sp().getString("mg_renderer_setting_errorSetting", "0");
        int errIdx = 0;
        for (int i = 0; i < errValues.length; i++) if (errValues[i].equals(curErr)) errIdx = i;
        final int fErrIdx = errIdx;
        mg.addView(HgsUi.rowButton(this, R.drawable.ic_zl_info, "错误过滤", "当前：" + errLabels[fErrIdx], () ->
                showChoicePreference("错误过滤", errLabels, errValues, curErr, "0", "mg_renderer_setting_errorSetting")));
        mg.addView(HgsUi.divider(this));
        mg.addView(HgsUi.rowSwitch(this, "禁用 F3 中的 GPU 占用显示", "修复部分 Mali 设备打开 F3 时随机崩溃", sp().getBoolean("mg_renderer_setting_timerQueryExt", false), v -> putBool("mg_renderer_setting_timerQueryExt", v)));
        mg.addView(HgsUi.rowSwitch(this, "修复手持物品穿模（ANGLE）", "仅影响 ANGLE，可能影响性能", sp().getBoolean("mg_renderer_setting_angleDepthClearFixMode", false), v -> putBool("mg_renderer_setting_angleDepthClearFixMode", v)));
        mg.addView(HgsUi.divider(this));
        mg.addView(HgsUi.rowSwitch(this, "实验性：公开计算着色器扩展", "可能改善光影包异常；如无需要请关闭，可能导致崩溃", sp().getBoolean("mg_renderer_computeShaderext", false), v -> putBool("mg_renderer_computeShaderext", v)));
        mg.addView(HgsUi.rowSwitch(this, "实验性：公开 Direct State Access 扩展", "可能帮助 Iris 光影包，AcceleratedRendering 模组必需", sp().getBoolean("mg_renderer_dsaExt", false), v -> putBool("mg_renderer_dsaExt", v)));
        mContent.addView(mg);
    }

    private void showChoicePreference(String title, String[] labels, String[] values, String current, String defaultVal, String key) {
        int idx = 0;
        if (current == null) current = defaultVal;
        for (int i = 0; i < values.length; i++) if (values[i].equals(current)) idx = i;
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(labels, idx, (d, which) -> {
                    putStr(key, values[which]);
                    d.dismiss();
                    showCategory(mCategory);
                })
                .setNegativeButton("取消", null)
                .show();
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
        mContent.addView(pageIntro("Java 运行时、内存分配与 JVM 参数；Hexaura 内置 arm64 JRE，也可自行下载或导入 .xz 运行时。"));
        LinearLayout rt = HgsUi.section(this);
        rt.addView(HgsUi.header(this, "已安装的运行时"));
        List<Runtime> installed = new ArrayList<>();
        try {
            installed = MultiRTUtils.getInstalledRuntimes();
        } catch (Throwable t) {
            toast("读取运行时列表失败：" + t.getMessage());
        }
        if (installed.isEmpty()) {
            TextView empty = HgsUi.text(this, "暂无已安装的 Java 运行时", 13f, HgsUi.MUTED, false);
            empty.setPadding(0, HgsUi.dp(this, 10), 0, HgsUi.dp(this, 10));
            rt.addView(empty);
        } else {
            for (Runtime r : installed) {
                final Runtime fr = r;
                boolean valid = r.versionString != null;
                boolean isDefault = r.name.equals(LauncherPreferences.PREF_DEFAULT_RUNTIME);
                String summary = (isDefault ? "默认 · " : "") + (valid
                        ? ("Java " + r.javaVersion + " · " + r.versionString + " · " + r.arch)
                        : "运行时损坏或无法识别，建议删除");
                rt.addView(HgsUi.rowButton(this, R.drawable.ic_zl_java, r.name, summary, () -> showRuntimeDialog(fr)));
                rt.addView(HgsUi.divider(this));
            }
        }
        LinearLayout rtActions = HgsUi.row(this);
        rtActions.addView(chip("导入运行时 (.xz)", v -> mRuntimeInstallLauncher.launch(null)), chipLp());
        rtActions.addView(chip("刷新列表", v -> showCategory(mCategory)), chipLp());
        rt.addView(rtActions);
        mContent.addView(rt);

        LinearLayout dl = HgsUi.section(this);
        dl.addView(HgsUi.header(this, "下载运行时"));
        List<NewJREUtil.ExternalRuntime> downloadable = new ArrayList<>();
        try {
            downloadable = MultiRTUtils.getRuntimesToDownload();
        } catch (Throwable t) {
            // ignore
        }
        if (downloadable.isEmpty()) {
            TextView none = HgsUi.text(this, "当前架构所需运行时均已安装，或暂无可下载版本", 13f, HgsUi.MUTED, false);
            none.setPadding(0, HgsUi.dp(this, 10), 0, HgsUi.dp(this, 10));
            dl.addView(none);
        } else {
            for (NewJREUtil.ExternalRuntime ext : downloadable) {
                final NewJREUtil.ExternalRuntime fext = ext;
                dl.addView(HgsUi.rowButton(this, R.drawable.ic_zl_download, "Java " + ext.majorVersion + "（" + ext.name + "）",
                        ext.isDownloading ? "正在下载并安装…" : "点击下载并自动安装到运行时目录（需要联网）",
                        () -> confirmDownloadRuntime(fext)));
                dl.addView(HgsUi.divider(this));
            }
        }
        mContent.addView(dl);

        LinearLayout perf = HgsUi.section(this);
        perf.addView(HgsUi.header(this, "内存与 JVM"));
        perf.addView(HgsUi.rowSwitch(this, "自动选择 Java 运行时", "关闭后由启动器按默认运行时与版本要求手动选择", !sp().getBoolean("disable_autojre_select", false), v -> putBool("disable_autojre_select", !v)));
        perf.addView(HgsUi.divider(this));
        int deviceRam = Tools.getTotalDeviceMemory(this);
        int maxRam;
        if (Architecture.is32BitsDevice() || deviceRam < 2048) maxRam = Math.min(1024, deviceRam);
        else maxRam = deviceRam - (deviceRam < 3064 ? 800 : 1024);
        if (maxRam < 256) maxRam = 1024;
        int alloc = LauncherPreferences.PREF_RAM_ALLOCATION < 256 ? 1024 : LauncherPreferences.PREF_RAM_ALLOCATION;
        if (alloc > maxRam) alloc = maxRam;
        perf.addView(HgsUi.rowSlider(this, "内存分配", "分配给 Minecraft 的最大内存（上限随设备内存调整）", alloc, 256, maxRam, 128, v -> v + " MB", v -> putInt("allocation", v)));
        perf.addView(HgsUi.divider(this));
        perf.addView(HgsUi.rowEditText(this, "自定义 JVM 参数", sp().getString("javaArgs", ""), InputType.TYPE_CLASS_TEXT, v -> putStr("javaArgs", v)));
        mContent.addView(perf);

        LinearLayout sec2 = HgsUi.section(this);
        sec2.addView(HgsUi.header(this, "安装器与工具"));
        sec2.addView(HgsUi.rowButton(this, R.drawable.ic_zl_java, "执行 Jar / 安装模组加载器", "Fabric / Forge / NeoForge / OptiFine / Quilt", () -> Tools.installMod(this, false)));
        mContent.addView(sec2);
    }

    private void showRuntimeDialog(Runtime r) {
        boolean valid = r.versionString != null;
        boolean isDefault = r.name.equals(LauncherPreferences.PREF_DEFAULT_RUNTIME);
        List<String> labels = new ArrayList<>();
        final boolean canSetDefault = valid && !isDefault;
        if (canSetDefault) labels.add("设为默认运行时");
        labels.add("删除该运行时");
        new MaterialAlertDialogBuilder(this)
                .setTitle(r.name)
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    if (canSetDefault && which == 0) {
                        LauncherPreferences.PREF_DEFAULT_RUNTIME = r.name;
                        sp().edit().putString("defaultRuntime", r.name).apply();
                        reloadPrefs();
                        toast("已将 " + r.name + " 设为默认运行时");
                        showCategory(mCategory);
                    } else {
                        confirmDeleteRuntime(r);
                    }
                })
                .show();
    }

    private void confirmDeleteRuntime(Runtime r) {
        int count;
        try {
            count = MultiRTUtils.getInstalledRuntimes().size();
        } catch (Throwable t) {
            count = 0;
        }
        if (count < 2) {
            toast("至少需要保留一个 Java 运行时");
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除运行时")
                .setMessage("确定删除「" + r.name + "」吗？删除后需要重新下载或导入。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    if (mRuntimeBusy) {
                        toast("已有运行时任务进行中，请稍候");
                        return;
                    }
                    mRuntimeBusy = true;
                    new Thread(() -> {
                        String err = null;
                        try {
                            MultiRTUtils.removeRuntimeNamed(r.name);
                            List<Runtime> left = MultiRTUtils.getInstalledRuntimes();
                            if (r.name.equals(LauncherPreferences.PREF_DEFAULT_RUNTIME) && !left.isEmpty()) {
                                sp().edit().putString("defaultRuntime", left.get(0).name).apply();
                            }
                        } catch (Throwable t) {
                            err = t.getMessage();
                        }
                        mRuntimeBusy = false;
                        final String ferr = err;
                        runOnUiThread(() -> {
                            reloadPrefs();
                            toast(ferr == null ? "已删除 " + r.name : "删除失败：" + ferr);
                            showCategory(mCategory);
                        });
                    }).start();
                }).show();
    }

    private void confirmDownloadRuntime(NewJREUtil.ExternalRuntime ext) {
        if (mRuntimeBusy || ext.isDownloading) {
            toast("已有运行时任务进行中，请稍候");
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("下载 Java " + ext.majorVersion)
                .setMessage("将通过网络下载 " + ext.name + " 并安装到运行时目录，确定继续吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("下载", (d, w) -> {
                    mRuntimeBusy = true;
                    ext.isDownloading = true;
                    showCategory(mCategory);
                    new Thread(() -> {
                        String err = null;
                        try {
                            ext.downloadRuntime(HgsSettingsActivity.this);
                        } catch (Throwable t) {
                            err = t.getMessage();
                        }
                        ext.isDownloading = false;
                        mRuntimeBusy = false;
                        final String ferr = err;
                        runOnUiThread(() -> {
                            reloadPrefs();
                            toast(ferr == null ? "Java " + ext.majorVersion + " 安装完成" : "下载失败：" + ferr);
                            showCategory(mCategory);
                        });
                    }).start();
                }).show();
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
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_zl_gamepad, "手柄按键映射", "将手柄按钮映射到键盘按键（需连接手柄）", () -> startActivity(new Intent(this, HgsGamepadMapperActivity.class))));
        sec.addView(HgsUi.divider(this));
        sec.addView(HgsUi.rowButton(this, R.drawable.ic_zl_restore, "重置手柄按键映射", "清除所有手柄按键映射并恢复默认", () -> new MaterialAlertDialogBuilder(this)
                .setTitle("重置手柄按键映射")
                .setMessage("确定清除所有已保存的手柄按键映射吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("重置", (d, w) -> {
                    fr.spse.gamepad_remapper.Remapper.wipePreferences(this);
                    toast("已重置手柄按键映射");
                }).show()));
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
