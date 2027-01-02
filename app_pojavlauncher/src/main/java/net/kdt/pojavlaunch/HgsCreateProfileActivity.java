package net.kdt.pojavlaunch;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.fragments.NeoForgeInstallFragment;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.modloaders.FabricVersion;
import net.kdt.pojavlaunch.modloaders.FabriclikeUtils;
import net.kdt.pojavlaunch.modloaders.ForgeDownloadTask;
import net.kdt.pojavlaunch.modloaders.ForgeUtils;
import net.kdt.pojavlaunch.modloaders.ModloaderDownloadListener;
import net.kdt.pojavlaunch.modloaders.NeoForgeDownloadTask;
import net.kdt.pojavlaunch.modloaders.OptiFineDownloadTask;
import net.kdt.pojavlaunch.modloaders.OptiFineUtils;
import net.kdt.pojavlaunch.mirrors.DownloadMirror;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.utils.DownloadUtils;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** New portrait ZL2Plus-style profile creator; replaces old yellow Pojav profile type selection. */
public class HgsCreateProfileActivity extends HgsPortraitActivity {
    private static final String[] LOADERS = {"原版", "Fabric", "Quilt", "Forge", "NeoForge", "OptiFine"};
    private static final String[] LOADER_TAGS = {"", "Fabric", "Quilt", "Forge", "NeoForge", "OptiFine"};

    private LinearLayout mContent;
    private EditText mNameEdit;
    private TextView mStatus;
    private int mLoader = 0;
    private String mName = "";
    private String mGameVersion = "";
    private String mLoaderVersion = "";
    private OptiFineUtils.OptiFineVersion mOptiFineSelection;
    private boolean mBusy = false;

    private FabricVersion[] mFabricGames, mQuiltGames;
    private LinkedHashMap<String, List<String>> mForgeGroups, mNeoForgeGroups;
    private List<String> mOptiFineGames;
    private LinkedHashMap<String, List<OptiFineUtils.OptiFineVersion>> mOptiFineGroups;

    private final ActivityResultLauncher<Intent> mVanillaVersionPicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String v = result.getData().getStringExtra(HgsVersionSelectActivity.EXTRA_VERSION);
                    if (v != null && !v.isEmpty()) {
                        mGameVersion = v;
                        mLoaderVersion = "";
                        autoFillName();
                        rebuild();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "新建配置", true, true, true));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mContent = HgsUi.contentColumn(this);
        sv.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        rebuild();
    }

    private String suggestedName() {
        String game = mGameVersion == null ? "" : mGameVersion;
        if (mLoader == 0) return game;
        return LOADER_TAGS[mLoader] + (game.isEmpty() ? "" : " " + game);
    }

    private void autoFillName() {
        String suggested = suggestedName();
        if (mName == null || mName.trim().isEmpty() || isOldSuggested(mName)) {
            mName = suggested;
        }
    }

    private boolean isOldSuggested(String name) {
        String n = name.trim();
        if (n.isEmpty()) return true;
        if (n.equals(mGameVersion)) return true;
        for (int i = 1; i < LOADER_TAGS.length; i++) {
            if (n.equals(LOADER_TAGS[i])) return true;
            if (mGameVersion != null && !mGameVersion.isEmpty() && n.equals(LOADER_TAGS[i] + " " + mGameVersion)) return true;
        }
        return false;
    }

    private void setStatus(String text, boolean error) {
        if (mStatus == null) return;
        mStatus.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
        mStatus.setText(text == null ? "" : text);
        mStatus.setTextColor(error ? 0xFFFF8080 : HgsUi.MUTED);
        if (text != null && !text.isEmpty()) {
            if (error) HgsUi.toast(this, text);
        }
    }

    private void rebuild() {
        mContent.removeAllViews();
        mContent.addView(pageIntro("选择加载器与游戏版本创建新配置；创建的配置可在「版本管理」中切换和编辑。"));
        mStatus = HgsUi.text(this, "", 12.5f, HgsUi.MUTED, false);
        mStatus.setVisibility(View.GONE);
        mStatus.setPadding(HgsUi.dp(this, 4), HgsUi.dp(this, 0), HgsUi.dp(this, 4), HgsUi.dp(this, 6));

        LinearLayout nameCard = HgsUi.section(this);
        nameCard.addView(HgsUi.header(this, "配置名称"));
        mNameEdit = new EditText(this);
        mNameEdit.setText(mName == null ? "" : mName);
        mNameEdit.setHint("留空时按加载器与版本自动命名");
        mNameEdit.setHintTextColor(HgsUi.MUTED);
        mNameEdit.setTextColor(HgsUi.TEXT);
        mNameEdit.setTextSize(15f);
        mNameEdit.setSingleLine(true);
        mNameEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        mNameEdit.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        mNameEdit.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        nameCard.addView(mNameEdit, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mNameEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { mName = s.toString(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        mContent.addView(nameCard);

        LinearLayout loaderCard = HgsUi.section(this);
        loaderCard.addView(HgsUi.header(this, "加载器类型"));
        LinearLayout[] loaderRows = {HgsUi.row(this), HgsUi.row(this)};
        loaderRows[1].setPadding(0, HgsUi.dp(this, 7), 0, 0);
        for (int i = 0; i < LOADERS.length; i++) {
            final int idx = i;
            TextView chip = HgsUi.text(this, LOADERS[i], 13f, idx == mLoader ? HgsUi.ON_PRIMARY : HgsUi.TEXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, HgsUi.dp(this, 9), 0, HgsUi.dp(this, 9));
            chip.setBackground(HgsUi.round(idx == mLoader ? HgsUi.GOLD : HgsUi.VARIANT,
                    idx == mLoader ? HgsUi.GOLD : HgsUi.OUTLINE, 16, this, 1));
            chip.setOnClickListener(v -> {
                if (mBusy || mLoader == idx) return;
                mLoader = idx;
                mGameVersion = "";
                mLoaderVersion = "";
                mOptiFineSelection = null;
                mName = suggestedName();
                setStatus(null, false);
                rebuild();
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.setMarginEnd(i % 3 == 2 ? 0 : HgsUi.dp(this, 6));
            loaderRows[i / 3].addView(chip, clp);
        }
        loaderCard.addView(loaderRows[0]);
        loaderCard.addView(loaderRows[1]);
        mContent.addView(loaderCard);

        LinearLayout verCard = HgsUi.section(this);
        verCard.addView(HgsUi.header(this, "版本选择"));
        String gameSummary = mGameVersion == null || mGameVersion.isEmpty() ? "尚未选择" : mGameVersion;
        verCard.addView(HgsUi.rowButton(this, R.drawable.ic_zl_game, "游戏版本", gameSummary, this::chooseGameVersion));
        if (mLoader != 0) {
            verCard.addView(HgsUi.divider(this));
            String loaderSummary;
            if (mLoader == 5) loaderSummary = mLoaderVersion == null || mLoaderVersion.isEmpty() ? "选择游戏版本后选择 OptiFine 版本" : mLoaderVersion;
            else loaderSummary = mLoaderVersion == null || mLoaderVersion.isEmpty() ? ("选择游戏版本后选择 " + LOADERS[mLoader] + " 版本") : mLoaderVersion;
            verCard.addView(HgsUi.rowButton(this, R.drawable.ic_zl_mods, LOADERS[mLoader] + " 版本", loaderSummary, this::chooseLoaderVersion));
        }
        mContent.addView(verCard);

        mContent.addView(mStatus);

        String createLabel;
        if (mLoader == 0) createLabel = "创建原版配置";
        else if (mLoader == 1 || mLoader == 2) createLabel = "创建配置";
        else createLabel = "下载安装器并继续";
        TextView create = HgsUi.text(this, createLabel, 16f, HgsUi.ON_PRIMARY, true);
        create.setGravity(Gravity.CENTER);
        create.setPadding(0, HgsUi.dp(this, 14), 0, HgsUi.dp(this, 14));
        create.setBackground(HgsUi.round(HgsUi.GOLD, 0, 22, this, 0));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = HgsUi.dp(this, 2);
        clp.bottomMargin = HgsUi.dp(this, 12);
        create.setOnClickListener(v -> createProfile());
        mContent.addView(create, clp);

        LinearLayout importCard = HgsUi.section(this);
        importCard.addView(HgsUi.header(this, "整合包"));
        importCard.addView(HgsUi.rowButton(this, R.drawable.ic_zl_modpack, "导入整合包（.mrpack / .zip）", "前往下载中心的整合包页面导入本地整合包文件", () -> {
            Intent i = new Intent(this, HgsDownloadActivity.class);
            i.putExtra(HgsDownloadActivity.EXTRA_CATEGORY, 5);
            startActivity(i);
        }));
        mContent.addView(importCard);
    }

    private void chooseGameVersion() {
        if (mBusy) return;
        switch (mLoader) {
            case 0:
                mVanillaVersionPicker.launch(new Intent(this, HgsVersionSelectActivity.class));
                break;
            case 1:
            case 2:
                if (mLoader == 1 ? mFabricGames != null : mQuiltGames != null) {
                    FabricVersion[] games = mLoader == 1 ? mFabricGames : mQuiltGames;
                    showFabricGameList(games);
                } else {
                    loadFabricGames(mLoader == 1);
                }
                break;
            case 3:
                if (mForgeGroups != null) showGroupedGameList("选择 Forge 游戏版本", mForgeGroups, false);
                else loadForgeVersions();
                break;
            case 4:
                if (mNeoForgeGroups != null) showGroupedGameList("选择 NeoForge 游戏版本", mNeoForgeGroups, false);
                else loadNeoForgeVersions();
                break;
            case 5:
                if (mOptiFineGroups != null) {
                    showChoiceList("选择 OptiFine 游戏版本", mOptiFineGames, idx -> {
                        mGameVersion = mOptiFineGames.get(idx);
                        mLoaderVersion = "";
                        mOptiFineSelection = null;
                        autoFillName();
                        rebuild();
                    });
                } else loadOptiFineVersions();
                break;
        }
    }

    private void chooseLoaderVersion() {
        if (mBusy) return;
        if (mGameVersion == null || mGameVersion.isEmpty()) {
            HgsUi.toast(this, "请先选择游戏版本");
            return;
        }
        switch (mLoader) {
            case 1:
            case 2:
                loadFabricLoaderVersions(mLoader == 2);
                break;
            case 3: {
                if (mForgeGroups == null) return;
                List<String> list = mForgeGroups.get(mGameVersion);
                if (list == null || list.isEmpty()) { HgsUi.toast(this, "该游戏版本没有可用的 Forge 版本"); return; }
                showChoiceList("选择 Forge 版本", list, idx -> {
                    mLoaderVersion = list.get(idx);
                    autoFillName();
                    rebuild();
                });
                break;
            }
            case 4: {
                if (mNeoForgeGroups == null) return;
                List<String> list = mNeoForgeGroups.get(mGameVersion);
                if (list == null || list.isEmpty()) { HgsUi.toast(this, "该游戏版本没有可用的 NeoForge 版本"); return; }
                showChoiceList("选择 NeoForge 版本", list, idx -> {
                    mLoaderVersion = list.get(idx);
                    autoFillName();
                    rebuild();
                });
                break;
            }
            case 5: {
                if (mOptiFineGroups == null) return;
                List<OptiFineUtils.OptiFineVersion> list = mOptiFineGroups.get(mGameVersion);
                if (list == null || list.isEmpty()) { HgsUi.toast(this, "该游戏版本没有可用的 OptiFine 版本"); return; }
                List<String> names = new ArrayList<>();
                for (OptiFineUtils.OptiFineVersion v : list) names.add(v.versionName);
                showChoiceList("选择 OptiFine 版本", names, idx -> {
                    mOptiFineSelection = list.get(idx);
                    mLoaderVersion = mOptiFineSelection.versionName;
                    autoFillName();
                    rebuild();
                });
                break;
            }
        }
    }

    private void showFabricGameList(FabricVersion[] games) {
        List<String> items = new ArrayList<>();
        List<FabricVersion> list = new ArrayList<>();
        if (games != null) {
            for (FabricVersion v : games) {
                if (v == null || v.version == null) continue;
                list.add(v);
                items.add(v.version + (v.stable ? "" : "  · 测试版"));
            }
        }
        if (items.isEmpty()) { HgsUi.toast(this, "没有可用的游戏版本列表"); return; }
        showChoiceList("选择 " + LOADER_TAGS[mLoader] + " 游戏版本", items, idx -> {
            mGameVersion = list.get(idx).version;
            mLoaderVersion = "";
            autoFillName();
            rebuild();
        });
    }

    private void loadFabricGames(boolean fabric) {
        setStatus("正在获取 " + (fabric ? "Fabric" : "Quilt") + " 支持的版本列表…", false);
        new Thread(() -> {
            try {
                FabricVersion[] games = (fabric ? FabriclikeUtils.FABRIC_UTILS : FabriclikeUtils.QUILT_UTILS).downloadGameVersions();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setStatus(null, false);
                    if (fabric) mFabricGames = games; else mQuiltGames = games;
                    if (games == null || games.length == 0) { HgsUi.toast(this, "获取版本列表失败，请检查网络"); return; }
                    showFabricGameList(games);
                });
            } catch (Exception e) {
                runOnUiThread(() -> setStatus("获取版本失败：" + e.getMessage(), true));
            }
        }, "HgsCreate-FabricGames").start();
    }

    private void loadFabricLoaderVersions(boolean quilt) {
        setStatus("正在获取 " + (quilt ? "Quilt" : "Fabric") + " 加载器版本…", false);
        final String game = mGameVersion;
        new Thread(() -> {
            try {
                FabricVersion[] loaders = (quilt ? FabriclikeUtils.QUILT_UTILS : FabriclikeUtils.FABRIC_UTILS).downloadLoaderVersions(game);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setStatus(null, false);
                    if (loaders == null || loaders.length == 0) { HgsUi.toast(this, "该游戏版本没有可用的加载器版本"); return; }
                    List<String> items = new ArrayList<>();
                    List<FabricVersion> list = new ArrayList<>();
                    for (FabricVersion v : loaders) {
                        if (v == null || v.version == null) continue;
                        list.add(v);
                        items.add(v.version + (v.stable ? "" : "  · 测试版"));
                    }
                    showChoiceList("选择 " + LOADER_TAGS[mLoader] + " 加载器版本", items, idx -> {
                        mLoaderVersion = list.get(idx).version;
                        autoFillName();
                        rebuild();
                    });
                });
            } catch (Exception e) {
                runOnUiThread(() -> setStatus("获取加载器版本失败：" + e.getMessage(), true));
            }
        }, "HgsCreate-FabricLoaders").start();
    }

    private void loadForgeVersions() {
        setStatus("正在获取 Forge 版本列表…", false);
        new Thread(() -> {
            try {
                List<String> raw = ForgeUtils.downloadForgeVersions();
                LinkedHashMap<String, List<String>> groups = new LinkedHashMap<>();
                if (raw != null) {
                    for (String full : raw) {
                        if (full == null) continue;
                        int dash = full.indexOf('-');
                        if (dash <= 0) continue;
                        String game = full.substring(0, dash);
                        List<String> lst = groups.get(game);
                        if (lst == null) { lst = new ArrayList<>(); groups.put(game, lst); }
                        lst.add(full);
                    }
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setStatus(null, false);
                    mForgeGroups = groups;
                    if (groups.isEmpty()) { HgsUi.toast(this, "获取 Forge 版本列表失败，请检查网络"); return; }
                    showGroupedGameList("选择 Forge 游戏版本", groups, false);
                });
            } catch (Exception e) {
                runOnUiThread(() -> setStatus("获取 Forge 版本失败：" + e.getMessage(), true));
            }
        }, "HgsCreate-Forge").start();
    }

    private void loadNeoForgeVersions() {
        setStatus("正在获取 NeoForge 版本列表…", false);
        new Thread(() -> {
            try {
                List<String> raw = NeoForgeInstallFragment.downloadNeoForgeVersions();
                LinkedHashMap<String, List<String>> groups = new LinkedHashMap<>();
                List<String> ordered = new ArrayList<>();
                if (raw != null) {
                    for (int i = raw.size() - 1; i >= 0; i--) ordered.add(raw.get(i));
                    for (String version : ordered) {
                        if (version == null) continue;
                        String gameVersion;
                        try {
                            String[] parts = version.split("\\.");
                            if (Integer.parseInt(parts[1]) < 25) gameVersion = "1." + parts[0] + "." + parts[1];
                            else gameVersion = parts[0] + "." + parts[1];
                        } catch (Throwable t) { continue; }
                        List<String> lst = groups.get(gameVersion);
                        if (lst == null) { lst = new ArrayList<>(); groups.put(gameVersion, lst); }
                        lst.add(version);
                    }
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setStatus(null, false);
                    mNeoForgeGroups = groups;
                    if (groups.isEmpty()) { HgsUi.toast(this, "获取 NeoForge 版本列表失败，请检查网络"); return; }
                    showGroupedGameList("选择 NeoForge 游戏版本", groups, false);
                });
            } catch (Exception e) {
                runOnUiThread(() -> setStatus("获取 NeoForge 版本失败：" + e.getMessage(), true));
            }
        }, "HgsCreate-NeoForge").start();
    }

    private void loadOptiFineVersions() {
        setStatus("正在获取 OptiFine 版本列表…", false);
        new Thread(() -> {
            try {
                OptiFineUtils.OptiFineVersions versions = OptiFineUtils.downloadOptiFineVersions();
                LinkedHashMap<String, List<OptiFineUtils.OptiFineVersion>> groups = new LinkedHashMap<>();
                List<String> games = new ArrayList<>();
                if (versions != null && versions.minecraftVersions != null && versions.optifineVersions != null) {
                    for (int i = 0; i < versions.minecraftVersions.size(); i++) {
                        String game = versions.minecraftVersions.get(i);
                        List<OptiFineUtils.OptiFineVersion> list = i < versions.optifineVersions.size() ? versions.optifineVersions.get(i) : null;
                        if (game == null || list == null || list.isEmpty()) continue;
                        games.add(game);
                        groups.put(game, list);
                    }
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setStatus(null, false);
                    mOptiFineGames = games;
                    mOptiFineGroups = groups;
                    if (games.isEmpty()) { HgsUi.toast(this, "获取 OptiFine 版本列表失败，请检查网络"); return; }
                    showChoiceList("选择 OptiFine 游戏版本", games, idx -> {
                        mGameVersion = games.get(idx);
                        mLoaderVersion = "";
                        mOptiFineSelection = null;
                        autoFillName();
                        rebuild();
                    });
                });
            } catch (Exception e) {
                runOnUiThread(() -> setStatus("获取 OptiFine 版本失败：" + e.getMessage(), true));
            }
        }, "HgsCreate-OptiFine").start();
    }

    private void showGroupedGameList(String title, LinkedHashMap<String, List<String>> groups, boolean unused) {
        List<String> games = new ArrayList<>(groups.keySet());
        showChoiceList(title, games, idx -> {
            mGameVersion = games.get(idx);
            mLoaderVersion = "";
            autoFillName();
            rebuild();
        });
    }

    private void showChoiceList(String title, List<String> items, java.util.function.Consumer<Integer> onPick) {
        if (items == null || items.isEmpty()) {
            HgsUi.toast(this, "没有可选项");
            return;
        }
        ScrollView sv = new ScrollView(this);
        LinearLayout list = HgsUi.column(this);
        int pad = HgsUi.dp(this, 12);
        list.setPadding(pad, HgsUi.dp(this, 6), pad, pad);
        sv.addView(list);
        final androidx.appcompat.app.AlertDialog[] holder = new androidx.appcompat.app.AlertDialog[1];
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            TextView row = HgsUi.text(this, items.get(i), 14.5f, HgsUi.TEXT, false);
            row.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 11), HgsUi.dp(this, 12), HgsUi.dp(this, 11));
            row.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 14, this, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = HgsUi.dp(this, 6);
            row.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                onPick.accept(idx);
            });
            list.addView(row, lp);
        }
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(sv)
                .setNegativeButton("取消", null)
                .create();
        holder[0] = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            int h = (int) (getResources().getDisplayMetrics().heightPixels * 0.62f);
            dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92f), h);
        }
    }

    private String uniqueProfileName(String name) {
        if (!profileNameExists(name)) return name;
        int n = 2;
        while (profileNameExists(name + " (" + n + ")")) n++;
        return name + " (" + n + ")";
    }

    private boolean profileNameExists(String name) {
        for (MinecraftProfile p : LauncherProfiles.mainProfileJson.profiles.values()) {
            if (p.name != null && p.name.equals(name)) return true;
        }
        return false;
    }

    private void createProfile() {
        if (mBusy) return;
        String name = mName == null ? "" : mName.trim();
        if (name.isEmpty()) name = suggestedName();
        if (name.isEmpty()) name = "新配置";
        if (mGameVersion == null || mGameVersion.isEmpty()) {
            HgsUi.toast(this, "请选择游戏版本");
            return;
        }
        if (mLoader != 0 && (mLoaderVersion == null || mLoaderVersion.isEmpty())) {
            HgsUi.toast(this, "请选择加载器版本");
            return;
        }
        final String finalName = name;
        if (mLoader == 0) {
            createProfileWithVersion(finalName, mGameVersion, "default");
        } else if (mLoader == 1 || mLoader == 2) {
            mBusy = true;
            setStatus("正在创建 " + LOADER_TAGS[mLoader] + " 配置…", false);
            final String game = mGameVersion, loaderVer = mLoaderVersion;
            final boolean quilt = mLoader == 2;
            new Thread(() -> {
                try {
                    FabriclikeUtils utils = quilt ? FabriclikeUtils.QUILT_UTILS : FabriclikeUtils.FABRIC_UTILS;
                    String json = DownloadUtils.downloadString(DownloadMirror.mapUrl(utils.createJsonDownloadUrl(game, loaderVer)));
                    JSONObject obj = new JSONObject(json);
                    String versionId = obj.getString("id");
                    File dir = new File(Tools.DIR_HOME_VERSION, versionId);
                    if (!dir.exists()) dir.mkdirs();
                    Tools.write(new File(dir, versionId + ".json").getAbsolutePath(), json);
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        mBusy = false;
                        createProfileWithVersion(finalName, versionId, quilt ? "quilt" : "fabric");
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        mBusy = false;
                        setStatus("创建失败：" + e.getMessage(), true);
                    });
                }
            }, "HgsCreate-FabricProfile").start();
        } else if (mLoader == 3) {
            downloadInstallerAndLaunch(new ForgeDownloadTask(new UiModloaderListener(), mLoaderVersion), "Forge", true);
        } else if (mLoader == 4) {
            downloadInstallerAndLaunch(new NeoForgeDownloadTask(new UiModloaderListener(), mLoaderVersion), "NeoForge", false);
        } else if (mLoader == 5) {
            if (mOptiFineSelection == null) { HgsUi.toast(this, "请选择 OptiFine 版本"); return; }
            downloadInstallerAndLaunch(new OptiFineDownloadTask(mOptiFineSelection, new UiModloaderListener(), this), "OptiFine", false);
        }
    }

    private void createProfileWithVersion(String name, String versionId, String icon) {
        LauncherProfiles.load();
        MinecraftProfile p = new MinecraftProfile();
        p.name = uniqueProfileName(name);
        p.lastVersionId = versionId;
        if (icon != null && !"default".equals(icon)) p.icon = icon;
        LauncherProfiles.insertMinecraftProfile(p);
        LauncherProfiles.write();
        String key = null;
        for (Map.Entry<String, MinecraftProfile> e : LauncherProfiles.mainProfileJson.profiles.entrySet()) {
            if (e.getValue() == p) { key = e.getKey(); break; }
        }
        if (key != null) {
            LauncherPreferences.DEFAULT_PREF.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, key).apply();
            try { ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, key); } catch (Throwable ignored) {}
        }
        HgsUi.toast(this, "已创建配置：" + p.name);
        setResult(RESULT_OK);
        finish();
    }

    private void downloadInstallerAndLaunch(Runnable downloadTask, String label, boolean forge) {
        mBusy = true;
        setStatus("正在下载 " + label + " 安装器…", false);
        new Thread(downloadTask, "HgsCreate-" + label).start();
    }

    private final class UiModloaderListener implements ModloaderDownloadListener {
        @Override
        public void onDownloadFinished(File downloadedFile) {
            runOnUiThread(() -> {
                mBusy = false;
                if (isFinishing() || isDestroyed()) return;
                try {
                    Intent intent = new Intent(HgsCreateProfileActivity.this, JavaGUILauncherActivity.class);
                    if (downloadedFile != null && downloadedFile.getName().contains("forge-installer")) {
                        ForgeUtils.addAutoInstallArgs(intent, downloadedFile, true);
                    } else if (downloadedFile != null && downloadedFile.getName().contains("neoforge-installer")) {
                        intent.putExtra("javaArgs", "-jar " + downloadedFile.getAbsolutePath() + " --install-client");
                        intent.putExtra("openLogOutput", true);
                    } else if (downloadedFile != null && downloadedFile.getName().contains("optifine-installer")) {
                        OptiFineUtils.addAutoInstallArgs(intent, downloadedFile);
                    }
                    startActivity(intent);
                    finish();
                } catch (Throwable t) {
                    setStatus("启动安装器失败：" + t.getMessage(), true);
                }
            });
        }

        @Override
        public void onDataNotAvailable() {
            runOnUiThread(() -> {
                mBusy = false;
                setStatus("下载失败：安装器数据不可用，请稍后重试", true);
            });
        }

        @Override
        public void onDownloadError(Exception e) {
            runOnUiThread(() -> {
                mBusy = false;
                setStatus("下载失败：" + (e == null ? "未知错误" : e.getMessage()), true);
            });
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
}
