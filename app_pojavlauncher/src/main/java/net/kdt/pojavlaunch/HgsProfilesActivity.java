package net.kdt.pojavlaunch;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.profiles.ProfileIconCache;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** New portrait ZL2Plus-style version/profile management screen. */
public class HgsProfilesActivity extends HgsPortraitActivity {
    private LinearLayout mContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "版本管理", true, true, true));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        mContent = HgsUi.contentColumn(this);
        sv.addView(mContent, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private static String loaderLabel(MinecraftProfile p) {
        String id = p.lastVersionId == null ? "" : p.lastVersionId.toLowerCase(Locale.ROOT);
        String icon = p.icon == null ? "" : p.icon.toLowerCase(Locale.ROOT);
        String name = p.name == null ? "" : p.name.toLowerCase(Locale.ROOT);
        String all = id + " " + icon + " " + name;
        if (all.contains("neoforge")) return "NeoForge";
        if (all.contains("forge")) return "Forge";
        if (all.contains("quilt")) return "Quilt";
        if (all.contains("fabric")) return "Fabric";
        if (all.contains("optifine")) return "OptiFine";
        return "原版";
    }

    private static int iconFor(MinecraftProfile p) {
        String label = loaderLabel(p);
        if ("OptiFine".equals(label)) return R.drawable.ic_zl_shader;
        if ("原版".equals(label)) return R.drawable.ic_zl_game;
        return R.drawable.ic_zl_mods;
    }

    private void render() {
        mContent.removeAllViews();
        mContent.addView(pageIntro("选择要启动的游戏配置；也可以新建配置、编辑、复制或删除版本。"));

        LauncherProfiles.load();
        String currentKey = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, "");
        Map<String, MinecraftProfile> profiles = LauncherProfiles.mainProfileJson.profiles;

        LinearLayout actions = HgsUi.section(this);
        TextView create = HgsUi.text(this, "＋ 新建配置", 16f, HgsUi.ON_PRIMARY, true);
        create.setGravity(Gravity.CENTER);
        create.setPadding(0, HgsUi.dp(this, 14), 0, HgsUi.dp(this, 14));
        create.setBackground(HgsUi.round(HgsUi.GOLD, 0, 22, this, 0));
        create.setOnClickListener(v -> startActivity(new Intent(this, HgsCreateProfileActivity.class)));
        actions.addView(create);
        actions.addView(HgsUi.space(this, 10));
        LinearLayout row = HgsUi.row(this);
        row.setGravity(Gravity.CENTER);
        TextView importPack = chip("导入整合包");
        importPack.setOnClickListener(v -> {
            Intent i = new Intent(this, HgsDownloadActivity.class);
            i.putExtra(HgsDownloadActivity.EXTRA_CATEGORY, 5);
            startActivity(i);
        });
        row.addView(importPack);
        actions.addView(row);
        mContent.addView(actions);

        if (profiles.isEmpty()) {
            LinearLayout empty = HgsUi.section(this);
            TextView tv = HgsUi.text(this, "暂无配置", 13f, HgsUi.MUTED, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, HgsUi.dp(this, 20), 0, HgsUi.dp(this, 20));
            empty.addView(tv);
            mContent.addView(empty);
            return;
        }

        List<Map.Entry<String, MinecraftProfile>> entries = new ArrayList<>(profiles.entrySet());
        entries.sort((a, b) -> {
            boolean ac = a.getKey().equals(currentKey), bc = b.getKey().equals(currentKey);
            if (ac != bc) return ac ? -1 : 1;
            String an = a.getValue().name == null ? "" : a.getValue().name;
            String bn = b.getValue().name == null ? "" : b.getValue().name;
            return an.compareToIgnoreCase(bn);
        });

        for (Map.Entry<String, MinecraftProfile> e : entries) {
            final String key = e.getKey();
            final MinecraftProfile p = e.getValue();
            boolean isCurrent = key.equals(currentKey);
            boolean isProtected = HgsProfileEditActivity.isProtectedProfile(key, p);
            String loader = loaderLabel(p);

            LinearLayout card = HgsUi.section(this);
            if (isCurrent) {
                card.setBackground(HgsUi.round(HgsUi.PRIMARY_CONTAINER, HgsUi.GOLD, 24, this, 1.5f));
            }
            LinearLayout top = HgsUi.row(this);
            ImageView icon = HgsUi.icon(this, iconFor(p), isCurrent ? HgsUi.GOLD_BRIGHT : HgsUi.GOLD);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(HgsUi.dp(this, 36), HgsUi.dp(this, 36));
            ilp.setMarginEnd(HgsUi.dp(this, 12));
            top.addView(icon, ilp);
            LinearLayout texts = HgsUi.column(this);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            String displayName = (p.name == null || p.name.trim().isEmpty()) ? (p.lastVersionId == null ? "未命名配置" : p.lastVersionId) : p.name;
            texts.addView(HgsUi.text(this, displayName, 17f, HgsUi.TEXT, true));
            String ver = p.lastVersionId == null ? "" : p.lastVersionId;
            TextView sub = HgsUi.text(this, loader + (ver.isEmpty() ? "" : " · " + ver), 12f, HgsUi.MUTED, false);
            sub.setSingleLine(true);
            sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
            sub.setPadding(0, HgsUi.dp(this, 3), 0, 0);
            texts.addView(sub);
            if (p.gameDir != null && !p.gameDir.isEmpty()) {
                TextView dir = HgsUi.text(this, "独立目录：" + p.gameDir, 11f, HgsUi.MUTED, false);
                dir.setSingleLine(true);
                dir.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
                dir.setPadding(0, HgsUi.dp(this, 2), 0, 0);
                texts.addView(dir);
            }
            top.addView(texts);
            if (isCurrent) {
                TextView badge = HgsUi.text(this, "当前", 11f, HgsUi.ON_PRIMARY, true);
                badge.setPadding(HgsUi.dp(this, 9), HgsUi.dp(this, 4), HgsUi.dp(this, 9), HgsUi.dp(this, 4));
                badge.setBackground(HgsUi.round(HgsUi.GOLD, 0, 12, this, 0));
                top.addView(badge);
            }
            card.addView(top);
            card.addView(HgsUi.space(this, 10));

            LinearLayout act = HgsUi.row(this);
            if (!isCurrent) {
                act.addView(chip("使用"), chipLp());
            }
            act.addView(chip("编辑"), chipLp());
            act.addView(chip("复制"), chipLp());
            if (!isProtected) act.addView(chip("删除"), chipLp());
            card.addView(act);

            View.OnClickListener useAction = v -> {
                if (isCurrent) return;
                LauncherPreferences.DEFAULT_PREF.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, key).apply();
                try { ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, key); } catch (Throwable ignored) {}
                HgsUi.toast(this, "已切换到 " + displayName);
                render();
            };
            if (!isCurrent) card.setOnClickListener(useAction);
            // chips are added in order: optional 使用, 编辑, 复制, 删除
            int idx = 0;
            if (!isCurrent) {
                View v = act.getChildAt(idx++);
                v.setOnClickListener(useAction);
            }
            act.getChildAt(idx++).setOnClickListener(v -> {
                Intent i = new Intent(this, HgsProfileEditActivity.class);
                i.putExtra(HgsProfileEditActivity.EXTRA_PROFILE_KEY, key);
                startActivity(i);
            });
            act.getChildAt(idx++).setOnClickListener(v -> duplicateProfile(key, p));
            if (!isProtected) {
                act.getChildAt(idx).setOnClickListener(v -> confirmDelete(key, p, isCurrent));
            }
            mContent.addView(card);
        }
    }

    private TextView chip(String label) {
        TextView tv = HgsUi.text(this, label, 13f, HgsUi.TEXT, true);
        tv.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 7), HgsUi.dp(this, 12), HgsUi.dp(this, 7));
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        return tv;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(HgsUi.dp(this, 6));
        return lp;
    }

    private void duplicateProfile(String key, MinecraftProfile src) {
        LauncherProfiles.load();
        MinecraftProfile copy = new MinecraftProfile(src);
        String base = (src.name == null || src.name.trim().isEmpty()) ? "配置" : src.name;
        String name = base + " 副本";
        int n = 2;
        while (profileNameExists(name)) { name = base + " 副本 " + n; n++; }
        copy.name = name;
        copy.hgsQuickPlayWorld = null;
        copy.hgsQuickPlayServer = null;
        LauncherProfiles.insertMinecraftProfile(copy);
        LauncherProfiles.write();
        HgsUi.toast(this, "已复制为「" + name + "」");
        render();
    }

    private boolean profileNameExists(String name) {
        for (MinecraftProfile p : LauncherProfiles.mainProfileJson.profiles.values()) {
            if (p.name != null && p.name.equals(name)) return true;
        }
        return false;
    }

    private void confirmDelete(String key, MinecraftProfile p, boolean wasCurrent) {
        if (LauncherProfiles.mainProfileJson.profiles.size() <= 1) {
            HgsUi.toast(this, "至少需要保留一个配置");
            return;
        }
        String name = (p.name == null || p.name.trim().isEmpty()) ? key : p.name;
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除配置")
                .setMessage("确定删除配置「" + name + "」吗？存档与游戏文件不会删除。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    LauncherProfiles.mainProfileJson.profiles.remove(key);
                    LauncherProfiles.write();
                    ProfileIconCache.dropIcon(key);
                    if (wasCurrent) {
                        String fallback = "";
                        for (String k : LauncherProfiles.mainProfileJson.profiles.keySet()) { fallback = k; break; }
                        LauncherPreferences.DEFAULT_PREF.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, fallback).apply();
                    }
                    try { ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, "deleted_profile"); } catch (Throwable ignored) {}
                    HgsUi.toast(this, "已删除配置");
                    render();
                }).show();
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
