package net.kdt.pojavlaunch;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.multirt.MultiRTUtils;
import net.kdt.pojavlaunch.multirt.Runtime;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.profiles.ProfileIconCache;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** New portrait ZL2Plus-style profile editor (replaces Pojav ProfileEditorFragment). */
public class HgsProfileEditActivity extends HgsPortraitActivity {
    public static final String EXTRA_PROFILE_KEY = "profile_key";

    private String mKey;
    private MinecraftProfile mProfile;
    private boolean mProtected = false;
    private String mVersion;
    private String mGameDir;
    private String mJavaDir;
    private String mRenderer;
    private String mJavaArgs;

    private LinearLayout mContent;

    private final ActivityResultLauncher<Intent> mVersionPicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String v = result.getData().getStringExtra(HgsVersionSelectActivity.EXTRA_VERSION);
                    if (v != null && !v.isEmpty()) {
                        mVersion = v;
                        rebuild();
                    }
                }
            });

    private final ActivityResultLauncher<Intent> mFolderPicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String path = result.getData().getStringExtra(HgsFileManagerActivity.EXTRA_SELECTED_PATH);
                    if (path != null && !path.isEmpty()) {
                        String base = Tools.DIR_GAME_HOME;
                        if (base != null && path.startsWith(base)) {
                            String rel = path.substring(base.length());
                            mGameDir = rel.isEmpty() ? "." : "." + rel;
                        } else {
                            mGameDir = path;
                        }
                        mProfile.gameDir = mGameDir;
                        rebuild();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mKey = getIntent().getStringExtra(EXTRA_PROFILE_KEY);
        LauncherProfiles.load();
        if (mKey == null || !LauncherProfiles.mainProfileJson.profiles.containsKey(mKey)) {
            HgsUi.toast(this, "配置不存在或已被删除");
            finish();
            return;
        }
        mProfile = new MinecraftProfile(LauncherProfiles.mainProfileJson.profiles.get(mKey));
        mProtected = isProtectedProfile(mKey, mProfile);
        mVersion = mProfile.lastVersionId == null ? "" : mProfile.lastVersionId;
        mGameDir = mProfile.gameDir == null ? "" : mProfile.gameDir;
        mJavaDir = mProfile.javaDir == null ? "" : mProfile.javaDir;
        mRenderer = mProfile.pojavRendererName == null ? "" : mProfile.pojavRendererName;
        mJavaArgs = mProfile.javaArgs == null ? "" : mProfile.javaArgs;

        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "编辑配置", true, true, false));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mContent = HgsUi.contentColumn(this);
        sv.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        rebuild();
    }

    public static boolean isProtectedProfile(String key, MinecraftProfile p) {
        if (p == null) return false;
        String name = p.name == null ? "" : p.name;
        String dir = p.gameDir == null ? "" : p.gameDir;
        return "小蟹优化-1.0".equals(name) || dir.contains("小蟹优化-1.0");
    }

    private static String loaderTag(String versionId) {
        String v = versionId == null ? "" : versionId.toLowerCase(java.util.Locale.ROOT);
        if (v.contains("fabric")) return "Fabric";
        if (v.contains("quilt")) return "Quilt";
        if (v.contains("neoforge")) return "NeoForge";
        if (v.contains("forge")) return "Forge";
        if (v.contains("optifine")) return "OptiFine";
        return "原版";
    }

    private String runtimeName() {
        if (mJavaDir == null || mJavaDir.isEmpty()) return "跟随全局默认";
        if (mJavaDir.startsWith(Tools.LAUNCHERPROFILES_RTPREFIX)) {
            return mJavaDir.substring(Tools.LAUNCHERPROFILES_RTPREFIX.length());
        }
        return mJavaDir;
    }

    private String rendererDisplay() {
        if (mRenderer == null || mRenderer.isEmpty()) return "跟随全局设置";
        Tools.RenderersList list = Tools.getCompatibleRenderers(this);
        for (int i = 0; i < list.rendererIds.size(); i++) {
            if (list.rendererIds.get(i).equals(mRenderer)) return list.rendererDisplayNames[i];
        }
        return mRenderer;
    }

    private String gameDirDisplay() {
        if (mGameDir == null || mGameDir.isEmpty()) return "默认（.minecraft）";
        return mGameDir;
    }

    private void rebuild() {
        mContent.removeAllViews();

        LinearLayout intro = HgsUi.section(this);
        intro.addView(HgsUi.text(this, "独立设置该配置的游戏版本、目录、Java 运行时与渲染器；不需要的项保持跟随全局即可。", 12f, HgsUi.TEXT, false));
        mContent.addView(intro);

        LinearLayout basic = HgsUi.section(this);
        basic.addView(HgsUi.header(this, "基本信息"));
        TextView nameLabel = HgsUi.text(this, "配置名称", 14f, HgsUi.TEXT, false);
        basic.addView(nameLabel);
        EditText nameEdit = new EditText(this);
        nameEdit.setText(mProfile.name == null ? "" : mProfile.name);
        nameEdit.setHint("例如：Fabric 26.4.1");
        nameEdit.setHintTextColor(HgsUi.MUTED);
        nameEdit.setTextColor(HgsUi.TEXT);
        nameEdit.setTextSize(15f);
        nameEdit.setSingleLine(true);
        nameEdit.setEnabled(!mProtected);
        nameEdit.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        nameEdit.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = HgsUi.dp(this, 6);
        basic.addView(nameEdit, nlp);
        nameEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { mProfile.name = s.toString(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        if (mProtected) {
            TextView lockTip = HgsUi.text(this, "内置整合包「小蟹优化-1.0」不可修改名称、游戏目录或删除，可调整版本、Java、渲染器与 JVM 参数。", 11f, HgsUi.GOLD_BRIGHT, false);
            lockTip.setPadding(0, HgsUi.dp(this, 6), 0, 0);
            basic.addView(lockTip);
        }
        basic.addView(HgsUi.divider(this));
        String verSub = mVersion + " · " + loaderTag(mVersion);
        basic.addView(HgsUi.rowButton(this, R.drawable.ic_zl_game, "游戏版本", verSub, () ->
                mVersionPicker.launch(new Intent(this, HgsVersionSelectActivity.class))));
        basic.addView(HgsUi.divider(this));
        basic.addView(HgsUi.rowButton(this, R.drawable.ic_zl_folder, "游戏目录", gameDirDisplay(), () -> {
            if (mProtected) {
                HgsUi.toast(this, "内置整合包目录不可修改");
                return;
            }
            Intent i = new Intent(this, HgsFileManagerActivity.class);
            String start = Tools.getGameDirPath(mProfile).getAbsolutePath();
            i.putExtra(HgsFileManagerActivity.EXTRA_PATH, start);
            i.putExtra(HgsFileManagerActivity.EXTRA_SELECT_FOLDER, true);
            mFolderPicker.launch(i);
        }));
        if (!mProtected && !mGameDir.isEmpty()) {
            LinearLayout row = HgsUi.row(this);
            row.setGravity(Gravity.END);
            TextView reset = chip("恢复默认游戏目录");
            reset.setOnClickListener(v -> { mGameDir = ""; mProfile.gameDir = null; rebuild(); });
            row.addView(reset);
            basic.addView(row);
        }
        mContent.addView(basic);

        LinearLayout run = HgsUi.section(this);
        run.addView(HgsUi.header(this, "运行设置"));
        run.addView(HgsUi.rowButton(this, R.drawable.ic_zl_java, "Java 运行时", runtimeName(), this::showRuntimePicker));
        run.addView(HgsUi.divider(this));
        run.addView(HgsUi.rowButton(this, R.drawable.ic_zl_renderer, "渲染器", rendererDisplay(), this::showRendererPicker));
        run.addView(HgsUi.divider(this));
        TextView jvmLabel = HgsUi.text(this, "自定义 JVM 参数", 14f, HgsUi.TEXT, false);
        run.addView(jvmLabel);
        EditText jvmEdit = new EditText(this);
        jvmEdit.setText(mJavaArgs);
        jvmEdit.setHint("留空使用全局设置");
        jvmEdit.setHintTextColor(HgsUi.MUTED);
        jvmEdit.setTextColor(HgsUi.TEXT);
        jvmEdit.setTextSize(14f);
        jvmEdit.setSingleLine(true);
        jvmEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        jvmEdit.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        jvmEdit.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        jlp.topMargin = HgsUi.dp(this, 6);
        run.addView(jvmEdit, jlp);
        jvmEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { mJavaArgs = s.toString(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        mContent.addView(run);

        TextView save = HgsUi.text(this, "保存配置", 16f, HgsUi.ON_PRIMARY, true);
        save.setGravity(Gravity.CENTER);
        save.setPadding(0, HgsUi.dp(this, 14), 0, HgsUi.dp(this, 14));
        save.setBackground(HgsUi.round(HgsUi.GOLD, 0, 22, this, 0));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = HgsUi.dp(this, 4);
        slp.bottomMargin = HgsUi.dp(this, 10);
        save.setOnClickListener(v -> saveProfile());
        mContent.addView(save, slp);

        if (!mProtected) {
            TextView del = HgsUi.text(this, "删除此配置", 15f, 0xFFFF7A7A, true);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, HgsUi.dp(this, 13), 0, HgsUi.dp(this, 13));
            del.setBackground(HgsUi.round(HgsUi.VARIANT, 0xFF5A2E2E, 20, this, 1));
            del.setOnClickListener(v -> deleteProfile());
            mContent.addView(del);
        }
    }

    private TextView chip(String label) {
        TextView tv = HgsUi.text(this, label, 12.5f, HgsUi.GOLD_BRIGHT, true);
        tv.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 7), HgsUi.dp(this, 12), HgsUi.dp(this, 7));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        return tv;
    }

    private void showRuntimePicker() {
        List<String> labels = new ArrayList<>();
        List<String> values = new ArrayList<>();
        labels.add("跟随全局默认");
        values.add("");
        try {
            for (Runtime rt : MultiRTUtils.getInstalledRuntimes()) {
                if (rt.versionString == null) continue;
                labels.add(rt.name + "  ·  Java " + rt.javaVersion);
                values.add(Tools.LAUNCHERPROFILES_RTPREFIX + rt.name);
            }
        } catch (Throwable ignored) {}
        int checked = Math.max(0, values.indexOf(mJavaDir == null ? "" : mJavaDir));
        new MaterialAlertDialogBuilder(this)
                .setTitle("Java 运行时")
                .setSingleChoiceItems(labels.toArray(new String[0]), checked, (d, which) -> {
                    mJavaDir = values.get(which);
                    mProfile.javaDir = mJavaDir.isEmpty() ? null : mJavaDir;
                    d.dismiss();
                    rebuild();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showRendererPicker() {
        Tools.RenderersList list = Tools.getCompatibleRenderers(this);
        List<String> labels = new ArrayList<>();
        List<String> values = new ArrayList<>();
        labels.add("跟随全局设置");
        values.add("");
        for (int i = 0; i < list.rendererIds.size(); i++) {
            labels.add(list.rendererDisplayNames[i]);
            values.add(list.rendererIds.get(i));
        }
        int checked = Math.max(0, values.indexOf(mRenderer == null ? "" : mRenderer));
        new MaterialAlertDialogBuilder(this)
                .setTitle("渲染器")
                .setSingleChoiceItems(labels.toArray(new String[0]), checked, (d, which) -> {
                    mRenderer = values.get(which);
                    mProfile.pojavRendererName = mRenderer.isEmpty() ? null : mRenderer;
                    d.dismiss();
                    rebuild();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void saveProfile() {
        String name = mProfile.name == null ? "" : mProfile.name.trim();
        if (name.isEmpty()) {
            HgsUi.toast(this, "请填写配置名称");
            return;
        }
        if (mVersion == null || mVersion.trim().isEmpty()) {
            HgsUi.toast(this, "请选择游戏版本");
            return;
        }
        if (mProtected) {
            MinecraftProfile original = LauncherProfiles.mainProfileJson.profiles.get(mKey);
            if (original != null) {
                name = original.name;
                mGameDir = original.gameDir == null ? "" : original.gameDir;
            }
        }
        mProfile.name = name;
        mProfile.lastVersionId = mVersion.trim();
        mProfile.gameDir = mGameDir == null || mGameDir.trim().isEmpty() ? null : mGameDir.trim();
        mProfile.javaDir = mJavaDir == null || mJavaDir.trim().isEmpty() ? null : mJavaDir.trim();
        mProfile.pojavRendererName = mRenderer == null || mRenderer.trim().isEmpty() ? null : mRenderer.trim();
        mProfile.javaArgs = mJavaArgs == null || mJavaArgs.trim().isEmpty() ? null : mJavaArgs.trim().replaceAll("[\r\n]+", " ");
        LauncherProfiles.mainProfileJson.profiles.put(mKey, mProfile);
        LauncherProfiles.write();
        ProfileIconCache.dropIcon(mKey);
        try { ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, mKey); } catch (Throwable ignored) {}
        HgsUi.toast(this, "已保存配置");
        setResult(RESULT_OK);
        finish();
    }

    private void deleteProfile() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除配置")
                .setMessage("确定删除配置「" + (mProfile.name == null ? mKey : mProfile.name) + "」吗？存档与游戏文件不会删除。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    if (LauncherProfiles.mainProfileJson.profiles.size() <= 1) {
                        HgsUi.toast(this, "至少需要保留一个配置");
                        return;
                    }
                    boolean wasCurrent = mKey.equals(LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, ""));
                    LauncherProfiles.mainProfileJson.profiles.remove(mKey);
                    LauncherProfiles.write();
                    ProfileIconCache.dropIcon(mKey);
                    if (wasCurrent) {
                        String fallback = "";
                        for (String k : LauncherProfiles.mainProfileJson.profiles.keySet()) { fallback = k; break; }
                        LauncherPreferences.DEFAULT_PREF.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, fallback).apply();
                    }
                    try { ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, "deleted_profile"); } catch (Throwable ignored) {}
                    HgsUi.toast(this, "已删除配置");
                    setResult(RESULT_OK);
                    finish();
                })
                .show();
    }
}
