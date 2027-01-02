package net.kdt.pojavlaunch;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** About screen rebuilt with the unified portrait ZL2Plus-style UI. */
public class HgsAboutActivity extends HgsPortraitActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.tintStatusBar(this);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "关于小蟹启动器", true, true, true));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout content = HgsUi.contentColumn(this);
        sv.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        LinearLayout head = HgsUi.section(this);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView studio = new ImageView(this);
        studio.setImageResource(R.drawable.ic_hgs_studio_horizontal);
        studio.setAdjustViewBounds(true);
        studio.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(HgsUi.dp(this, 210), ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = HgsUi.dp(this, 8);
        head.addView(studio, slp);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_hgs_logo);
        head.addView(logo, new LinearLayout.LayoutParams(HgsUi.dp(this, 64), HgsUi.dp(this, 64)));
        TextView name = HgsUi.text(this, "Hexaura Launcher · 小蟹启动器", 18f, HgsUi.TEXT, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, HgsUi.dp(this, 8), 0, 0);
        head.addView(name);
        TextView ver = HgsUi.text(this, "版本 " + BuildConfig.VERSION_NAME + " · HGSpace Studio MC 部门", 12f, HgsUi.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, HgsUi.dp(this, 4), 0, 0);
        head.addView(ver);
        content.addView(head);

        LinearLayout links = HgsUi.section(this);
        links.addView(HgsUi.header(this, "关于与链接"));
        TextView intro = HgsUi.text(this, "由 HGSpace Studio MC 部门打造，为哈蟹岛与手机 Java 版玩家定制的像素风启动器。", 13f, HgsUi.TEXT, false);
        intro.setPadding(0, HgsUi.dp(this, 4), 0, HgsUi.dp(this, 8));
        links.addView(intro);
        links.addView(HgsUi.rowButton(this, R.drawable.ic_zl_globe, "官方网站", "www.hgspace.work", () -> openUrl("https://www.hgspace.work")));
        links.addView(HgsUi.divider(this));
        links.addView(HgsUi.rowButton(this, R.drawable.ic_zl_search, "GitHub 项目", "github.com/HGSpace-Studio/HexauraLauncher", () -> openUrl("https://github.com/HGSpace-Studio/HexauraLauncher")));
        content.addView(links);

        LinearLayout qq = HgsUi.section(this);
        qq.addView(HgsUi.header(this, "QQ 玩家群（点击复制群号）"));
        qq.addView(HgsUi.rowButton(this, R.drawable.ic_zl_accounts, "群一", "737985666 · 点击复制", () -> copyGroup("737985666")));
        qq.addView(HgsUi.divider(this));
        qq.addView(HgsUi.rowButton(this, R.drawable.ic_zl_accounts, "群二", "1104906504 · 点击复制", () -> copyGroup("1104906504")));
        content.addView(qq);

        LinearLayout dev = HgsUi.section(this);
        dev.addView(HgsUi.header(this, "开发者成员"));
        LinearLayout devRow = HgsUi.row(this);
        devRow.setPadding(0, HgsUi.dp(this, 6), 0, HgsUi.dp(this, 6));
        devRow.setClickable(true);
        ImageView avatar = new ImageView(this);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setImageResource(R.drawable.hgs_dev_avatar);
        avatar.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        avatar.setClipToOutline(true);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(HgsUi.dp(this, 60), HgsUi.dp(this, 60));
        alp.setMarginEnd(HgsUi.dp(this, 14));
        devRow.addView(avatar, alp);
        LinearLayout devTexts = HgsUi.column(this);
        devTexts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        devTexts.addView(HgsUi.text(this, "灰白", 17f, HgsUi.TEXT, true));
        TextView login = HgsUi.text(this, "@h0mble · github.com/h0mble", 12.5f, HgsUi.GOLD_BRIGHT, false);
        login.setPadding(0, HgsUi.dp(this, 3), 0, 0);
        devTexts.addView(login);
        devRow.addView(devTexts);
        devRow.addView(HgsUi.icon(this, R.drawable.ic_zl_chevron_right, HgsUi.MUTED), new LinearLayout.LayoutParams(HgsUi.dp(this, 20), HgsUi.dp(this, 20)));
        devRow.setOnClickListener(v -> openUrl("https://github.com/h0mble"));
        dev.addView(devRow);
        TextView bio = HgsUi.text(this, "全栈开发者，专注于操作系统开发、Minecraft 启动器与其他项目开发。", 12.5f, HgsUi.MUTED, false);
        bio.setPadding(0, HgsUi.dp(this, 6), 0, 0);
        dev.addView(bio);
        content.addView(dev);

        LinearLayout disclaimer = HgsUi.section(this);
        disclaimer.addView(HgsUi.header(this, "免责声明"));
        disclaimer.addView(HgsUi.text(this, "Hexaura Launcher 与 Microsoft、Mojang Studios 或 Minecraft 官方无任何关联。Minecraft 是 Microsoft 的商标。请使用正版账号游玩。", 12.5f, HgsUi.MUTED, false));
        content.addView(disclaimer);
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            HgsUi.toast(this, url);
        }
    }

    private void copyGroup(String number) {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager != null) manager.setPrimaryClip(ClipData.newPlainText("QQ", number));
        HgsUi.toast(this, "已复制 QQ 群号：" + number);
    }
}
