package net.kdt.pojavlaunch;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.kdt.pojavlaunch.authenticator.microsoft.MicrosoftBackgroundLogin;
import net.kdt.pojavlaunch.authenticator.microsoft.PresentedException;
import net.kdt.pojavlaunch.value.MinecraftAccount;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/** ZL2Plus-style portrait account manager: Microsoft / 离线 / Ely.by / 添加验证服务器 + 披风/彩色名称/导入导出. */
public class HgsAccountActivity extends HgsPortraitActivity {
    private LinearLayout mListContainer;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<TextView> mChromaViews = new CopyOnWriteArrayList<>();
    private final List<Integer> mChromaOffsets = new CopyOnWriteArrayList<>();
    private static final int[] PALETTE = {
            0xFFE8E0D4, 0xFFF0BE62, 0xFFE86A6A, 0xFFF29B4B, 0xFF7E9B7A,
            0xFF58D6FF, 0xFF7A8CFF, 0xFFC78BFF, 0xFFFF8AC4, 0xFFFFFFFF
    };
    private final Runnable mChromaTick = new Runnable() {
        @Override public void run() {
            float base = (System.currentTimeMillis() % 4000) / 4000f * 360f;
            for (int i = 0; i < mChromaViews.size(); i++) {
                TextView tv = mChromaViews.get(i);
                int off = i < mChromaOffsets.size() ? mChromaOffsets.get(i) : 0;
                tv.setTextColor(Color.HSVToColor(new float[]{(base + off) % 360f, 0.62f, 1f}));
            }
            mHandler.postDelayed(this, 50);
        }
    };

    private final ActivityResultLauncher<String> mExportLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) exportAccounts(uri);
            });
    private final ActivityResultLauncher<String[]> mImportLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importAccounts(uri);
            });
    private int mCapeGeneration = 0;
    private final java.util.Map<String, Bitmap> mCapePreviewCache = new java.util.HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        HgsThemeManager.applyThemeOverlay(this);
        HgsUi.tintStatusBar(this);
        LinearLayout root = HgsUi.column(this);
        root.setBackgroundColor(HgsUi.BG);
        root.addView(HgsUi.topBar(this, "账户列表", true, true, true));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        mListContainer = HgsUi.contentColumn(this);
        scroll.addView(mListContainer, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        HgsUi.applyLauncherFullscreen(this);
        renderAccounts();
        mHandler.post(mChromaTick);
    }

    @Override
    protected void onResume() {
        super.onResume();
        HgsUi.applyLauncherFullscreen(this);
        renderAccounts();
        mHandler.removeCallbacks(mChromaTick);
        mHandler.post(mChromaTick);
    }

    @Override
    protected void onPause() {
        mHandler.removeCallbacks(mChromaTick);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        mHandler.removeCallbacks(mChromaTick);
        super.onDestroy();
    }

    private void renderAccounts() {
        mListContainer.removeAllViews();
        mChromaViews.clear();
        mChromaOffsets.clear();
        String current = PojavProfile.getCurrentProfileName(this);
        List<MinecraftAccount> accounts = new ArrayList<>();
        try {
            for (String name : PojavProfile.getAllProfilesList()) {
                MinecraftAccount acc = MinecraftAccount.load(name);
                if (acc != null) accounts.add(acc);
            }
        } catch (Throwable ignored) {}
        if (accounts.isEmpty()) {
            LinearLayout empty = HgsUi.section(this);
            TextView tv = HgsUi.text(this, "还没有账户\n点击下方「添加账户」登录微软正版、离线账户、Ely.by 或验证服务器。", 14f, HgsUi.MUTED, false);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, HgsUi.dp(this, 26), 0, HgsUi.dp(this, 26));
            empty.addView(tv);
            mListContainer.addView(empty);
        } else {
            for (MinecraftAccount acc : accounts) {
                mListContainer.addView(buildAccountCard(acc, acc.username.equals(current)));
            }
        }
        // add account button
        LinearLayout addCard = HgsUi.section(this);
        addCard.setBackground(HgsUi.round(HgsUi.GOLD, 0, 26, this, 0));
        TextView add = HgsUi.text(this, "＋ 添加账户", 17f, HgsUi.ON_PRIMARY, true);
        add.setGravity(Gravity.CENTER);
        add.setPadding(0, HgsUi.dp(this, 14), 0, HgsUi.dp(this, 14));
        addCard.addView(add);
        addCard.setOnClickListener(v -> showAddAccountDialog());
        mListContainer.addView(addCard);
        // import/export row
        LinearLayout io = HgsUi.row(this);
        io.setPadding(0, 0, 0, HgsUi.dp(this, 10));
        TextView exp = chipButton("导出账户", 0, v -> mExportLauncher.launch("hexaura-accounts.json"));
        TextView imp = chipButton("导入账户", 0, v -> mImportLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.setMarginEnd(HgsUi.dp(this, 8));
        io.addView(exp, lp1);
        io.addView(imp, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mListContainer.addView(io);
    }

    private TextView chipButton(String label, int iconRes, View.OnClickListener click) {
        TextView tv = HgsUi.text(this, label, 14f, HgsUi.TEXT, true);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 16, this, 1));
        tv.setPadding(HgsUi.dp(this, 14), HgsUi.dp(this, 11), HgsUi.dp(this, 14), HgsUi.dp(this, 11));
        tv.setOnClickListener(click);
        return tv;
    }

    private LinearLayout buildAccountCard(MinecraftAccount acc, boolean current) {
        LinearLayout card = HgsUi.section(this);
        LinearLayout top = HgsUi.row(this);
        ImageView avatar = new ImageView(this);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 14, this, 1));
        Bitmap face = null;
        try { face = acc.getSkinFace(); } catch (Throwable ignored) {}
        if (face != null) avatar.setImageBitmap(face);
        else avatar.setImageResource(R.drawable.ic_hgs_logo);
        avatar.setPadding(HgsUi.dp(this, 4), HgsUi.dp(this, 4), HgsUi.dp(this, 4), HgsUi.dp(this, 4));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(HgsUi.dp(this, 60), HgsUi.dp(this, 60));
        alp.setMarginEnd(HgsUi.dp(this, 12));
        top.addView(avatar, alp);
        LinearLayout texts = HgsUi.column(this);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView nameView = HgsUi.text(this, acc.username, 18f, HgsUi.TEXT, true);
        int color = parseColor(acc.nameColor, HgsUi.TEXT);
        nameView.setTextColor(color);
        if (acc.chromaMode == 1) {
            mChromaViews.add(nameView);
            mChromaOffsets.add((mChromaViews.size() - 1) * 36);
        }
        texts.addView(nameView);
        String type = "离线账户";
        if (acc.isMicrosoft) type = "Microsoft 正版";
        else if (acc.authServerUrl != null && !acc.authServerUrl.isEmpty()) {
            if (HgsAuthServer.ELY_BY_ALI.equalsIgnoreCase(HgsAuthServer.normalizeAli(acc.authServerUrl))) type = "Ely.by";
            else type = "验证服务器 · " + shortHost(acc.authServerUrl);
        } else if (!"offline".equals(acc.authType)) type = "离线账户";
        TextView typeView = HgsUi.text(this, type + (current ? " · 当前账户" : ""), 12f, current ? HgsUi.GOLD_BRIGHT : HgsUi.MUTED, false);
        typeView.setPadding(0, HgsUi.dp(this, 4), 0, 0);
        texts.addView(typeView);
        top.addView(texts);
        // cape preview
        Bitmap cape = decodeCape(acc);
        if (cape != null) {
            ImageView cv = new ImageView(this);
            cv.setImageBitmap(cape);
            cv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            cv.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 8, this, 1));
            cv.setPadding(HgsUi.dp(this, 2), HgsUi.dp(this, 2), HgsUi.dp(this, 2), HgsUi.dp(this, 2));
            top.addView(cv, new LinearLayout.LayoutParams(HgsUi.dp(this, 36), HgsUi.dp(this, 52)));
        }
        card.addView(top);
        card.addView(HgsUi.space(this, 10));
        // action chips: two rows so every action stays visible on narrow screens
        LinearLayout actions = HgsUi.row(this);
        actions.setGravity(Gravity.START);
        if (!current) {
            actions.addView(chipButton("设为当前", 0, v -> selectAccount(acc)), chipParams(0));
        }
        actions.addView(chipButton("彩色名称", 0, v -> showColorDialog(acc)), chipParams(0));
        actions.addView(chipButton("披风", 0, v -> showCapeDialog(acc)), chipParams(0));
        card.addView(actions);
        LinearLayout actions2 = HgsUi.row(this);
        actions2.setGravity(Gravity.START);
        actions2.setPadding(0, HgsUi.dp(this, 7), 0, 0);
        actions2.addView(chipButton("编辑", 0, v -> showEditDialog(acc)), chipParams(0));
        actions2.addView(chipButton("删除", 0, v -> confirmDelete(acc)), chipParams(0));
        card.addView(actions2);
        return card;
    }

    private LinearLayout.LayoutParams chipParams(int right) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(HgsUi.dp(this, 6));
        return lp;
    }

    private String shortHost(String url) {
        try { return Uri.parse(url).getHost(); } catch (Throwable t) { return url; }
    }

    private int parseColor(String hex, int fallback) {
        if (hex == null || hex.trim().isEmpty()) return fallback;
        try { return Color.parseColor(hex.trim()); } catch (Throwable t) { return fallback; }
    }

    private Bitmap decodeCape(MinecraftAccount acc) {
        if (acc == null || !acc.isMicrosoft) return null;
        if (acc.capeBase64 == null || acc.capeBase64.isEmpty()) return null;
        try {
            byte[] b = Base64.decode(acc.capeBase64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Throwable t) { return null; }
    }

    private void selectAccount(MinecraftAccount acc) {
        PojavProfile.setCurrentProfile(this, acc.username);
        Toast.makeText(this, "已切换到 " + acc.username, Toast.LENGTH_SHORT).show();
        renderAccounts();
    }

    // ------------------------------------------------------------------ add account
    private void showAddAccountDialog() {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        TextView title = HgsUi.text(this, "添加账户", 20f, HgsUi.TEXT, true);
        title.setPadding(0, 0, 0, HgsUi.dp(this, 10));
        box.addView(title);
        final androidx.appcompat.app.AlertDialog[] holder = new androidx.appcompat.app.AlertDialog[1];
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_accounts, "Microsoft", "正版账户网页登录", () -> { if (holder[0] != null) holder[0].dismiss(); showMicrosoftLogin(); }));
        box.addView(HgsUi.divider(this));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_game, "离线", "输入 3–16 位用户名直接游玩", () -> { if (holder[0] != null) holder[0].dismiss(); showOfflineDialog(); }));
        box.addView(HgsUi.divider(this));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_globe, "Ely.by", "Ely.by 皮肤站账号登录", () -> { if (holder[0] != null) holder[0].dismiss(); showAuthServerDialog("Ely.by 登录", HgsAuthServer.ELY_BY_ALI); }));
        box.addView(HgsUi.divider(this));
        box.addView(HgsUi.rowButton(this, R.drawable.ic_zl_shield, "添加验证", "自定义 authlib-injector 验证服务器", () -> { if (holder[0] != null) holder[0].dismiss(); showAuthServerDialog("添加验证服务器", ""); }));
        holder[0] = new MaterialAlertDialogBuilder(this).setView(box).show();
    }

    private void dismissParentDialog(View box) {
        try {
            View p = (View) box.getParent();
            while (p != null && p.getParent() instanceof View && !(p instanceof android.widget.FrameLayout)) p = (View) p.getParent();
        } catch (Throwable ignored) {}
    }

    private void showOfflineDialog() {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, "离线账户", 20f, HgsUi.TEXT, true));
        EditText et = new EditText(this);
        et.setHint("用户名（3–16 位字母/数字/下划线）");
        et.setTextColor(HgsUi.TEXT);
        et.setHintTextColor(HgsUi.MUTED);
        et.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        et.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = HgsUi.dp(this, 12);
        box.addView(et, lp);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("添加", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = et.getText().toString().trim();
            if (!Pattern.matches("^[a-zA-Z0-9_]{3,16}$", name)) {
                Toast.makeText(this, "用户名需为 3–16 位字母、数字或下划线", Toast.LENGTH_SHORT).show();
                return;
            }
            if (MinecraftAccount.load(name) != null) {
                Toast.makeText(this, "同名账户已存在", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                MinecraftAccount acc = new MinecraftAccount();
                acc.username = name;
                acc.isMicrosoft = false;
                acc.authType = "offline";
                acc.save();
                PojavProfile.setCurrentProfile(this, name);
                dialog.dismiss();
                Toast.makeText(this, "已添加离线账户 " + name, Toast.LENGTH_SHORT).show();
                renderAccounts();
            } catch (Exception e) {
                Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }));
        dialog.show();
    }

    private void showAuthServerDialog(String title, String presetAli) {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, title, 20f, HgsUi.TEXT, true));
        EditText server = null;
        if (presetAli == null || presetAli.isEmpty()) {
            server = makeInput("验证服务器地址（authlib-injector API 根地址）", "https://example.com/api/yggdrasil");
            box.addView(server, inputLp());
        }
        EditText user = makeInput("账号 / 邮箱", "");
        box.addView(user, inputLp());
        EditText pass = makeInput("密码", "");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(pass, inputLp());
        TextView note = HgsUi.text(this, "将自动下载 authlib-injector，登录后启动游戏自动注入验证服务器；密码不会保存在设备上。", 11f, HgsUi.MUTED, false);
        note.setPadding(0, HgsUi.dp(this, 10), 0, 0);
        box.addView(note);
        final EditText serverField = server;
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("登录", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            final String ali = (serverField != null ? serverField.getText().toString() : presetAli);
            final String u = user.getText().toString();
            final String p = pass.getText().toString();
            dialog.dismiss();
            Toast.makeText(this, "正在登录 " + title + "…", Toast.LENGTH_SHORT).show();
            new Thread(() -> {
                try {
                    MinecraftAccount acc = HgsAuthServer.login(ali, u, p);
                    HgsAuthServer.ensureAuthlibJar(getApplicationContext());
                    runOnUiThread(() -> {
                        PojavProfile.setCurrentProfile(this, acc.username);
                        Toast.makeText(this, "登录成功：" + acc.username, Toast.LENGTH_SHORT).show();
                        renderAccounts();
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(this, "登录失败：" + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }).start();
        }));
        dialog.show();
    }

    private EditText makeInput(String hint, String text) {
        EditText et = new EditText(this);
        et.setHint(hint);
        if (text != null) et.setText(text);
        et.setTextColor(HgsUi.TEXT);
        et.setHintTextColor(HgsUi.MUTED);
        et.setTextSize(14f);
        et.setSingleLine(true);
        et.setBackground(HgsUi.round(HgsUi.VARIANT, HgsUi.OUTLINE, 12, this, 1));
        et.setPadding(HgsUi.dp(this, 12), HgsUi.dp(this, 10), HgsUi.dp(this, 12), HgsUi.dp(this, 10));
        return et;
    }

    private LinearLayout.LayoutParams inputLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = HgsUi.dp(this, 10);
        return lp;
    }

    private void showMicrosoftLogin() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout frame = new FrameLayout(this);
        WebView web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        frame.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dialog.setContentView(frame);
        final boolean[] handled = {false};
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleMsUrl(dialog, request.getUrl().toString(), handled);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleMsUrl(dialog, url, handled);
            }
        });
        CookieManager.getInstance().removeAllCookies(null);
        web.loadUrl("https://login.live.com/oauth20_authorize.srf?client_id=00000000402b5328&response_type=code&scope=service%3A%3Auser.auth.xboxlive.com%3A%3AMBI_SSL&redirect_uri=https%3A%2F%2Flogin.live.com%2Foauth20_desktop.srf");
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }

    private boolean handleMsUrl(Dialog dialog, String url, boolean[] handled) {
        if (handled[0] || url == null) return false;
        Uri parsed = Uri.parse(url);
        String code = parsed.getQueryParameter("code");
        boolean redirect = url.contains("oauth20_desktop.srf") || url.startsWith("ms-xal-00000000402b5328");
        if (redirect && code != null && !code.isEmpty()) {
            handled[0] = true;
            dialog.dismiss();
            Toast.makeText(this, "正在完成正版账户登录…", Toast.LENGTH_SHORT).show();
            new MicrosoftBackgroundLogin(false, code).performLogin(null, account -> {
                PojavProfile.setCurrentProfile(this, account.username);
                Toast.makeText(this, "登录成功：" + account.username, Toast.LENGTH_SHORT).show();
                renderAccounts();
            }, error -> {
                String msg = error instanceof PresentedException ? ((PresentedException) error).toString(this) : String.valueOf(error);
                Toast.makeText(this, "登录失败：" + msg, Toast.LENGTH_LONG).show();
            });
            return true;
        }
        if (redirect) {
            String err = parsed.getQueryParameter("error_description");
            if (err != null) {
                handled[0] = true;
                dialog.dismiss();
                Toast.makeText(this, "微软登录失败：" + err, Toast.LENGTH_LONG).show();
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ edit / color / cape / delete
    private void showEditDialog(MinecraftAccount acc) {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, "编辑账户", 20f, HgsUi.TEXT, true));
        EditText et = makeInput("显示名称 / 用户名", acc.username);
        et.setEnabled(acc.isLocal() || (!acc.isMicrosoft && (acc.authServerUrl == null || acc.authServerUrl.isEmpty())));
        box.addView(et, inputLp());
        TextView tip = HgsUi.text(this, "注：正版 / 验证服务器账户的游戏中用户名由服务器决定，这里修改的是启动器显示名。", 11f, HgsUi.MUTED, false);
        tip.setPadding(0, HgsUi.dp(this, 8), 0, 0);
        box.addView(tip);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newName = et.getText().toString().trim();
            if (!Pattern.matches("^[a-zA-Z0-9_]{3,16}$", newName)) {
                Toast.makeText(this, "用户名需为 3–16 位字母、数字或下划线", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!newName.equals(acc.username) && MinecraftAccount.load(newName) != null) {
                Toast.makeText(this, "已存在同名账户", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                String oldName = acc.username;
                if (newName.equals(oldName)) {
                    acc.save();
                    dialog.dismiss();
                    renderAccounts();
                    return;
                }
                File oldFile = new File(Tools.DIR_ACCOUNT_NEW, oldName + ".json");
                File newFile = new File(Tools.DIR_ACCOUNT_NEW, newName + ".json");
                if (newFile.exists()) {
                    Toast.makeText(this, "已存在同名账户", Toast.LENGTH_SHORT).show();
                    return;
                }
                boolean wasCurrent = oldName.equals(PojavProfile.getCurrentProfileName(this));
                acc.username = newName;
                try {
                    acc.save();
                } catch (Exception saveError) {
                    acc.username = oldName;
                    throw saveError;
                }
                if (MinecraftAccount.load(newName) == null) {
                    acc.username = oldName;
                    newFile.delete();
                    Toast.makeText(this, "保存失败：新账户文件无法读取", Toast.LENGTH_LONG).show();
                    return;
                }
                if (oldFile.exists()) oldFile.delete();
                if (wasCurrent) PojavProfile.setCurrentProfile(this, newName);
                dialog.dismiss();
                renderAccounts();
            } catch (Exception e) {
                Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }));
        dialog.show();
    }

    private void showColorDialog(MinecraftAccount acc) {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, "彩色名称", 20f, HgsUi.TEXT, true));
        EditText hex = makeInput("颜色（如 #F0BE62，留空为默认）", acc.nameColor == null ? "" : acc.nameColor);
        box.addView(hex, inputLp());
        LinearLayout palette = HgsUi.row(this);
        palette.setPadding(0, HgsUi.dp(this, 10), 0, 0);
        for (int c : PALETTE) {
            View dot = new View(this);
            dot.setBackground(HgsUi.round(c, 0xFFFFFFFF, 12, this, 1));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(HgsUi.dp(this, 30), HgsUi.dp(this, 30));
            dlp.setMarginEnd(HgsUi.dp(this, 8));
            dot.setOnClickListener(v -> hex.setText(String.format("#%06X", 0xFFFFFF & c)));
            palette.addView(dot, dlp);
        }
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.addView(palette);
        box.addView(hsv);
        SwitchCompat sw = new SwitchCompat(this);
        sw.setText("彩虹渐变用户名");
        sw.setTextColor(HgsUi.TEXT);
        sw.setChecked(acc.chromaMode == 1);
        sw.setPadding(0, HgsUi.dp(this, 12), 0, 0);
        box.addView(sw);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String s = hex.getText().toString().trim();
            if (!s.isEmpty() && !s.startsWith("#")) s = "#" + s;
            if (!s.isEmpty() && !Pattern.matches("^#[0-9a-fA-F]{6}$", s)) {
                Toast.makeText(this, "颜色格式应为 #RRGGBB", Toast.LENGTH_SHORT).show();
                return;
            }
            acc.nameColor = s;
            acc.chromaMode = sw.isChecked() ? 1 : 0;
            try { acc.save(); } catch (Exception e) { Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show(); }
            dialog.dismiss();
            renderAccounts();
        }));
        dialog.show();
    }

    private void showCapeDialog(MinecraftAccount acc) {
        LinearLayout box = HgsUi.column(this);
        int pad = HgsUi.dp(this, 18);
        box.setPadding(pad, HgsUi.dp(this, 10), pad, pad);
        box.addView(HgsUi.text(this, "官方披风 · " + acc.username, 19f, HgsUi.TEXT, true));
        if (!acc.isMicrosoft) {
            TextView msg = HgsUi.text(this,
                    "只有 Microsoft 正版账户可以在启动器中查看并装备自己账户拥有的 Mojang 官方披风。\n\n"
                            + "离线账户与第三方验证服务器账户没有 Mojang 官方披风，披风由对应服务器或皮肤站决定，启动器不会伪造披风或提供无效的披风图库。",
                    13f, HgsUi.MUTED, false);
            msg.setLineSpacing(HgsUi.dp(this, 2), 1.15f);
            msg.setPadding(0, HgsUi.dp(this, 10), 0, HgsUi.dp(this, 8));
            box.addView(msg);
            new MaterialAlertDialogBuilder(this).setView(box).setNegativeButton("关闭", null).show();
            return;
        }
        TextView cur = HgsUi.text(this, acc.capeName == null || acc.capeName.isEmpty() ? "当前未装备披风" : "当前已装备：" + acc.capeName, 13f, HgsUi.GOLD_BRIGHT, false);
        cur.setPadding(0, HgsUi.dp(this, 6), 0, HgsUi.dp(this, 8));
        box.addView(cur);
        TextView loading = HgsUi.text(this, "正在从 Mojang 官方接口获取该正版账户拥有的披风…", 13f, HgsUi.MUTED, false);
        box.addView(loading);
        final androidx.appcompat.app.AlertDialog[] dlgHolder = new androidx.appcompat.app.AlertDialog[1];
        ScrollView sv = new ScrollView(this);
        LinearLayout list = HgsUi.column(this);
        sv.addView(list);
        LinearLayout toolbar = HgsUi.row(this);
        TextView refresh = chipButton("刷新披风列表", 0, v -> {
            if (dlgHolder[0] != null) loadCapesForDialog(acc, dlgHolder[0], cur, loading, sv, list);
        });
        toolbar.addView(refresh, chipParams(0));
        box.addView(toolbar);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, HgsUi.dp(this, 330));
        slp.topMargin = HgsUi.dp(this, 8);
        sv.setVisibility(android.view.View.GONE);
        box.addView(sv, slp);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(box)
                .setNegativeButton("关闭", null)
                .create();
        dlgHolder[0] = dialog;
        dialog.show();
        loadCapesForDialog(acc, dialog, cur, loading, sv, list);
    }

    private void loadCapesForDialog(MinecraftAccount acc, androidx.appcompat.app.AlertDialog dialog, TextView cur, TextView loading, ScrollView sv, LinearLayout list) {
        final int gen = ++mCapeGeneration;
        loading.setVisibility(android.view.View.VISIBLE);
        loading.setText("正在从 Mojang 官方接口获取该正版账户拥有的披风…");
        sv.setVisibility(android.view.View.GONE);
        list.removeAllViews();
        new Thread(() -> {
            try {
                List<HgsCapes.Cape> capes = HgsCapes.fetchOwnedCapes(getApplicationContext(), acc);
                HgsCapes.syncActiveCapeCache(capes, acc);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || gen != mCapeGeneration) return;
                    cur.setText(acc.capeName == null || acc.capeName.isEmpty() ? "当前未装备披风" : "当前已装备：" + acc.capeName);
                    loading.setText(capes.isEmpty()
                            ? "该正版账户暂未拥有 Mojang 官方披风（未找到可装备的披风）"
                            : "已获取该账户拥有的全部披风（" + capes.size() + "）· 点击装备");
                    sv.setVisibility(capes.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
                    renderCapeRows(acc, dialog, cur, loading, sv, list, capes, gen);
                    renderAccounts();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || gen != mCapeGeneration) return;
                    loading.setText("获取披风失败：" + e.getMessage());
                });
            }
        }, "HgsCapeFetch").start();
    }

    private void renderCapeRows(MinecraftAccount acc, androidx.appcompat.app.AlertDialog dialog, TextView cur, TextView loading, ScrollView sv, LinearLayout list, List<HgsCapes.Cape> capes, int gen) {
        list.removeAllViews();
        for (HgsCapes.Cape cape : capes) {
            LinearLayout row = HgsUi.row(this);
            row.setPadding(HgsUi.dp(this, 10), HgsUi.dp(this, 8), HgsUi.dp(this, 10), HgsUi.dp(this, 8));
            row.setBackground(HgsUi.round(cape.active ? HgsUi.PRIMARY_CONTAINER : HgsUi.VARIANT,
                    cape.active ? HgsUi.GOLD : HgsUi.OUTLINE, 14, this, 1));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = HgsUi.dp(this, 6);
            list.addView(row, rlp);

            ImageView preview = new ImageView(this);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setBackground(HgsUi.round(HgsUi.SURFACE, HgsUi.OUTLINE, 8, this, 1));
            preview.setPadding(HgsUi.dp(this, 2), HgsUi.dp(this, 2), HgsUi.dp(this, 2), HgsUi.dp(this, 2));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(HgsUi.dp(this, 42), HgsUi.dp(this, 56));
            plp.setMarginEnd(HgsUi.dp(this, 12));
            row.addView(preview, plp);
            Bitmap cached = mCapePreviewCache.get(cape.url);
            if (cached != null) preview.setImageBitmap(cached);
            else if (cape.url != null && !cape.url.isEmpty()) {
                new Thread(() -> {
                    try {
                        byte[] data = HgsCapes.downloadBytes(cape.url);
                        Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
                        if (bmp != null) {
                            mCapePreviewCache.put(cape.url, bmp);
                            runOnUiThread(() -> {
                                if (gen == mCapeGeneration) preview.setImageBitmap(bmp);
                            });
                        }
                    } catch (Throwable ignored) {}
                }, "HgsCapePreview").start();
            }

            LinearLayout texts = HgsUi.column(this);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            texts.addView(HgsUi.text(this, cape.alias, 15f, HgsUi.TEXT, true));
            TextView state = HgsUi.text(this, cape.active ? "当前已装备" : "未装备 · 点击装备", 11.5f,
                    cape.active ? HgsUi.GOLD_BRIGHT : HgsUi.MUTED, false);
            state.setPadding(0, HgsUi.dp(this, 3), 0, 0);
            texts.addView(state);
            row.addView(texts);

            TextView action = chipButton(cape.active ? "卸下" : "装备", 0, v -> {
                if (cape.active) removeActiveCape(acc, dialog, cur, loading, sv, list);
                else equipCape(acc, cape, dialog, cur, loading, sv, list);
            });
            row.addView(action, chipParams(0));
            row.setOnClickListener(v -> {
                if (cape.active) removeActiveCape(acc, dialog, cur, loading, sv, list);
                else equipCape(acc, cape, dialog, cur, loading, sv, list);
            });
        }
    }

    private void equipCape(MinecraftAccount acc, HgsCapes.Cape cape, androidx.appcompat.app.AlertDialog dialog, TextView cur, TextView loading, ScrollView sv, LinearLayout list) {
        final int gen = mCapeGeneration;
        loading.setVisibility(android.view.View.VISIBLE);
        loading.setText("正在装备披风「" + cape.alias + "」…");
        new Thread(() -> {
            try {
                HgsCapes.equipCape(getApplicationContext(), acc, cape);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(this, "已装备披风：" + cape.alias, Toast.LENGTH_SHORT).show();
                    if (dialog.isShowing() && gen == mCapeGeneration) {
                        loadCapesForDialog(acc, dialog, cur, loading, sv, list);
                    }
                    renderAccounts();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    loading.setText("装备失败：" + e.getMessage());
                    Toast.makeText(this, "装备失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }, "HgsCapeEquip").start();
    }

    private void removeActiveCape(MinecraftAccount acc, androidx.appcompat.app.AlertDialog dialog, TextView cur, TextView loading, ScrollView sv, LinearLayout list) {
        final int gen = mCapeGeneration;
        loading.setVisibility(android.view.View.VISIBLE);
        loading.setText("正在卸下当前披风…");
        new Thread(() -> {
            try {
                HgsCapes.clearActiveCape(getApplicationContext(), acc);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Toast.makeText(this, "已卸下当前披风", Toast.LENGTH_SHORT).show();
                    if (dialog.isShowing() && gen == mCapeGeneration) {
                        loadCapesForDialog(acc, dialog, cur, loading, sv, list);
                    }
                    renderAccounts();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    loading.setText("卸下失败：" + e.getMessage());
                    Toast.makeText(this, "卸下失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }, "HgsCapeRemove").start();
    }

    private void confirmDelete(MinecraftAccount acc) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除账户")
                .setMessage("确定删除账户「" + acc.username + "」吗？账户文件会被移除。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    File f = new File(Tools.DIR_ACCOUNT_NEW, acc.username + ".json");
                    if (f.exists()) f.delete();
                    if (acc.username.equals(PojavProfile.getCurrentProfileName(this))) {
                        String fallback = "";
                        for (String name : PojavProfile.getAllProfilesList()) {
                            if (!name.equals(acc.username)) { fallback = name; break; }
                        }
                        PojavProfile.setCurrentProfile(this, fallback);
                    }
                    renderAccounts();
                })
                .show();
    }

    // ------------------------------------------------------------------ export / import accounts
    private void exportAccounts(Uri uri) {
        try {
            JSONArray arr = new JSONArray();
            for (String name : PojavProfile.getAllProfilesList()) {
                MinecraftAccount acc = MinecraftAccount.load(name);
                if (acc != null) arr.put(new JSONObject(Tools.GLOBAL_GSON.toJson(acc)));
            }
            JSONObject root = new JSONObject();
            root.put("format", 1);
            root.put("accounts", arr);
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new Exception("无法写入文件");
                out.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, "已导出 " + arr.length() + " 个账户（含披风、皮肤与彩色名称）", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "导出失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void importAccounts(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new Exception("无法读取文件");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) != -1) out.write(b, 0, n);
            String s = out.toString("UTF-8");
            JSONArray arr = new JSONArray();
            if (s.trim().startsWith("[")) arr = new JSONArray(s);
            else {
                JSONObject root = new JSONObject(s);
                if (root.has("accounts")) arr = root.getJSONArray("accounts");
                else arr.put(root);
            }
            int count = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                MinecraftAccount acc = Tools.GLOBAL_GSON.fromJson(o.toString(), MinecraftAccount.class);
                if (acc == null || acc.username == null || !Pattern.matches("^[a-zA-Z0-9_]{3,16}$", acc.username)) continue;
                acc.save();
                count++;
            }
            Toast.makeText(this, "已导入 " + count + " 个账户", Toast.LENGTH_LONG).show();
            renderAccounts();
        } catch (Exception e) {
            Toast.makeText(this, "导入失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
