package net.kdt.pojavlaunch;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import com.google.android.material.button.MaterialButton;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;


import net.kdt.pojavlaunch.mirrors.DownloadMirror;
import net.kdt.pojavlaunch.utils.DownloadUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Checks the latest GitHub release of HexauraLauncher, shows its release notes and updates the app:
 * download the release APK -> verify package name / version / signature -> launch the system installer
 * -> remove the cached APK once the new version is running.
 */
public final class HgsUpdateManager {
    private static final String TAG = "HgsUpdate";
    private static final String API_URL = "https://api.github.com/repos/HGSpace-Studio/HexauraLauncher/releases/latest";
    private static final String RELEASES_PAGE = "https://github.com/HGSpace-Studio/HexauraLauncher/releases";
    private static final String UPDATE_DIR = "updates";
    private static final long PROGRESS_UI_STEP_MS = 120L;

    private static final Handler sMainHandler = new Handler(Looper.getMainLooper());
    private static volatile boolean sAutoChecked = false;
    private static volatile ReleaseInfo sPendingRelease = null;
    private static volatile boolean sDownloading = false;

    private HgsUpdateManager() {
    }

    public static final class ReleaseInfo {
        public final String tagName;
        public final String name;
        public final String body;
        public final String htmlUrl;
        public final String apkUrl;
        public final String apkName;
        public final long apkSize;
        public final String matchedArch;

        ReleaseInfo(String tagName, String name, String body, String htmlUrl, String apkUrl, String apkName, long apkSize, String matchedArch) {
            this.tagName = tagName;
            this.name = name;
            this.body = body;
            this.htmlUrl = htmlUrl;
            this.apkUrl = apkUrl;
            this.apkName = apkName;
            this.apkSize = apkSize;
            this.matchedArch = matchedArch;
        }

        public String versionName() {
            return normalizeVersion(tagName != null && !tagName.isEmpty() ? tagName : name);
        }
    }

    private static String normalizeVersion(String value) {
        if (value == null) return "";
        String v = value.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        // "1.5.0 · xxx" -> take the leading version token
        int i = 0;
        while (i < v.length() && (Character.isDigit(v.charAt(i)) || v.charAt(i) == '.')) i++;
        return i > 0 ? v.substring(0, i) : v;
    }

    public static int compareVersions(String a, String b) {
        String[] pa = normalizeVersion(a).split("\\.");
        String[] pb = normalizeVersion(b).split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = 0, vb = 0;
            try {
                if (i < pa.length && !pa[i].isEmpty()) va = Integer.parseInt(pa[i].replaceAll("[^0-9]", ""));
                if (i < pb.length && !pb[i].isEmpty()) vb = Integer.parseInt(pb[i].replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignored) {
            }
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    public static String currentVersionName(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return info.versionName != null ? info.versionName : "0";
        } catch (Throwable ignored) {
            return "0";
        }
    }

    private static long currentVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= 28) return info.getLongVersionCode();
            return info.versionCode;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** Automatic check on launcher start (silent unless a newer release exists). */
    public static void autoCheck(Activity activity) {
        if (sAutoChecked || activity == null || activity.isFinishing()) return;
        sAutoChecked = true;
        try {
            SharedPreferences sp = activity.getSharedPreferences("hgs_update", Context.MODE_PRIVATE);
            long last = sp.getLong("last_auto_check_ms", 0L);
            long now = System.currentTimeMillis();
            long interval = 7L * 24L * 60L * 60L * 1000L;
            if (last > 0 && now >= last && now - last < interval) return;
            sp.edit().putLong("last_auto_check_ms", now).apply();
        } catch (Throwable ignored) {
        }
        sMainHandler.postDelayed(() -> checkAndPrompt(activity, true), 1500L);
    }

    /** Manual check from settings. */
    public static void checkAndPrompt(Activity activity, boolean silent) {
        if (activity == null || activity.isFinishing()) return;
        new Thread(() -> {
            ReleaseInfo info = null;
            Exception error = null;
            try {
                info = fetchLatestRelease(activity);
            } catch (Exception e) {
                error = e;
            }
            final ReleaseInfo result = info;
            final Exception failure = error;
            sMainHandler.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (failure != null) {
                    Log.w(TAG, "Update check failed", failure);
                    if (!silent) {
                        showCardDialog(activity, "检查更新失败", null,
                                "无法获取 GitHub 最新发行版信息：\n" + failure.getClass().getSimpleName()
                                        + (failure.getMessage() != null ? " " + failure.getMessage() : "")
                                        + "\n\n发布页：" + RELEASES_PAGE,
                                "打开网页", () -> openUrl(activity, RELEASES_PAGE),
                                "知道了", null, null, null);
                    }
                    return;
                }
                if (result == null || result.apkUrl == null) {
                    if (!silent) {
                        Toast.makeText(activity, "发布页没有可用的 APK 安装包", Toast.LENGTH_LONG).show();
                    }
                    return;
                }
                String current = currentVersionName(activity);
                if (compareVersions(result.versionName(), current) <= 0) {
                    if (!silent) {
                        Toast.makeText(activity, "当前已是最新版本（" + current + "）", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                showUpdateDialog(activity, result, current);
            });
        }, "HgsUpdateCheck").start();
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static GradientDrawable rounded(int fill, int stroke, int radiusDp, int strokeDp, Context context) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        if (strokeDp > 0) drawable.setStroke(dp(context, strokeDp), stroke);
        return drawable;
    }

    private static MaterialButton makeDialogButton(Activity activity, HgsThemeManager.Theme theme, String text, boolean primary) {
        MaterialButton button = new MaterialButton(activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setCornerRadius(dp(activity, 12));
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setMinHeight(dp(activity, 42));
        button.setMinimumHeight(dp(activity, 42));
        button.setPadding(dp(activity, 16), dp(activity, 6), dp(activity, 16), dp(activity, 6));
        if (primary) {
            button.setBackgroundTintList(ColorStateList.valueOf(theme.variant));
            button.setTextColor(theme.primary);
            button.setStrokeColor(ColorStateList.valueOf(theme.primary));
            button.setStrokeWidth(dp(activity, 2));
            button.setRippleColor(ColorStateList.valueOf(theme.primary));
        } else {
            button.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
            button.setTextColor(theme.secondary);
            button.setStrokeWidth(0);
            button.setRippleColor(ColorStateList.valueOf(theme.variant));
        }
        button.setIconTint(null);
        return button;
    }

    private static LinearLayout buildCardHeader(Activity activity, HgsThemeManager.Theme theme, int iconRes, String title, String subtitle) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(activity);
        icon.setImageResource(iconRes);
        header.addView(icon, new LinearLayout.LayoutParams(dp(activity, 40), dp(activity, 40)));
        LinearLayout titles = new LinearLayout(activity);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(activity, 12), 0, 0, 0);
        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(theme.text);
        tvTitle.setTextSize(20);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(tvTitle);
        if (!TextUtils.isEmpty(subtitle)) {
            TextView tvSub = new TextView(activity);
            tvSub.setText(subtitle);
            tvSub.setTextColor(theme.primary);
            tvSub.setTextSize(13);
            titles.addView(tvSub);
        }
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return header;
    }

    private static void styleDialogWindow(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window == null) return;
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        window.setDimAmount(0.62f);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    }

    private static Dialog showCardDialog(Activity activity, String title, String subtitle, String message,
                                         String positive, Runnable onPositive,
                                         String neutral, Runnable onNeutral,
                                         String negative, Runnable onNegative) {
        HgsThemeManager.Theme theme = HgsThemeManager.getTheme(activity);
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(activity);
        int pad = dp(activity, 18);
        root.setPadding(pad, pad, pad, pad);
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(theme.surface, theme.outline, 16, 2, activity));
        int cp = dp(activity, 20);
        card.setPadding(cp, cp, cp, dp(activity, 14));
        card.addView(buildCardHeader(activity, theme, R.drawable.ic_zl_download, title, subtitle));
        if (!TextUtils.isEmpty(message)) {
            TextView body = new TextView(activity);
            body.setText(message);
            body.setTextColor(theme.secondary);
            body.setTextSize(14);
            body.setLineSpacing(dp(activity, 2), 1.15f);
            body.setTextIsSelectable(true);
            LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bodyLp.topMargin = dp(activity, 14);
            if (message.length() > 420) {
                ScrollView scroll = new ScrollView(activity);
                scroll.addView(body);
                scroll.setPadding(0, dp(activity, 6), 0, dp(activity, 6));
                card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 320)));
            } else {
                card.addView(body, bodyLp);
            }
        }
        LinearLayout buttons = new LinearLayout(activity);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.leftMargin = dp(activity, 6);
        if (!TextUtils.isEmpty(negative)) {
            MaterialButton b = makeDialogButton(activity, theme, negative, false);
            b.setOnClickListener(v -> { dialog.dismiss(); if (onNegative != null) onNegative.run(); });
            buttons.addView(b);
        }
        if (!TextUtils.isEmpty(neutral)) {
            MaterialButton b = makeDialogButton(activity, theme, neutral, false);
            b.setOnClickListener(v -> { dialog.dismiss(); if (onNeutral != null) onNeutral.run(); });
            buttons.addView(b, btnLp);
        }
        if (!TextUtils.isEmpty(positive)) {
            MaterialButton b = makeDialogButton(activity, theme, positive, true);
            b.setOnClickListener(v -> { dialog.dismiss(); if (onPositive != null) onPositive.run(); });
            buttons.addView(b, btnLp);
        }
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(activity, 14);
        card.addView(buttons, rowLp);
        root.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(root);
        styleDialogWindow(dialog);
        dialog.show();
        return dialog;
    }

    private static void showUpdateDialog(Activity activity, ReleaseInfo info, String currentVersion) {
        HgsThemeManager.Theme theme = HgsThemeManager.getTheme(activity);
        String notes = prettyReleaseNotes(info.name, info.body);
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(activity);
        int pad = dp(activity, 18);
        root.setPadding(pad, pad, pad, pad);
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(theme.surface, theme.outline, 16, 2, activity));
        int cp = dp(activity, 20);
        card.setPadding(cp, cp, cp, dp(activity, 14));
        String archHint = TextUtils.isEmpty(info.matchedArch) ? "" : ("  ·  " + info.matchedArch);
        card.addView(buildCardHeader(activity, theme, R.drawable.ic_zl_download,
                "发现新版本", (info.tagName != null ? info.tagName : "v" + info.versionName())
                        + "  ·  当前 v" + currentVersion + archHint));
        TextView label = new TextView(activity);
        label.setText("更新内容");
        label.setTextColor(theme.secondary);
        label.setTextSize(13);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = dp(activity, 14);
        card.addView(label, labelLp);
        ScrollView scroll = new ScrollView(activity);
        TextView body = new TextView(activity);
        body.setText(TextUtils.isEmpty(notes) ? "（该发行版没有填写说明）" : notes);
        body.setTextColor(theme.text);
        body.setTextSize(14);
        body.setLineSpacing(dp(activity, 2), 1.15f);
        body.setTextIsSelectable(true);
        int sp = dp(activity, 8);
        scroll.setPadding(0, sp, 0, sp);
        scroll.addView(body);
        int scrollHeight = notes.length() > 420 ? dp(activity, 340) : ViewGroup.LayoutParams.WRAP_CONTENT;
        card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, scrollHeight));
        LinearLayout buttons = new LinearLayout(activity);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.leftMargin = dp(activity, 6);
        MaterialButton btnLater = makeDialogButton(activity, theme, "稍后", false);
        MaterialButton btnWeb = makeDialogButton(activity, theme, "发布页", false);
        MaterialButton btnUpdate = makeDialogButton(activity, theme, "立即更新", true);
        btnLater.setOnClickListener(v -> dialog.dismiss());
        btnWeb.setOnClickListener(v -> openUrl(activity, info.htmlUrl != null ? info.htmlUrl : RELEASES_PAGE));
        btnUpdate.setOnClickListener(v -> { dialog.dismiss(); prepareUpdate(activity, info); });
        buttons.addView(btnLater);
        buttons.addView(btnWeb, btnLp);
        buttons.addView(btnUpdate, btnLp);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(activity, 12);
        card.addView(buttons, rowLp);
        root.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(root);
        styleDialogWindow(dialog);
        dialog.show();
    }

    private static String prettyReleaseNotes(String name, String body) {
        String b = body == null ? "" : body.replace("\r", "");
        b = b.replaceAll("(?m)^#{1,6}\\s*", "");
        b = b.replace("**", "").replace("`", "");
        b = b.replaceAll("\\n{3,}", "\n\n");
        b = b.trim();
        if (!TextUtils.isEmpty(name) && !name.startsWith("Hexaura Launcher") && !b.startsWith(name)) {
            b = name + "\n\n" + b;
        }
        return b;
    }

    private static void openUrl(Context context, String url) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable ignored) {
        }
    }

    /** Canonical ABI name supported by our release packages, or "" when unknown. */
    private static String deviceAbi() {
        java.util.List<String> abis = new java.util.ArrayList<>();
        try {
            if (Build.VERSION.SDK_INT >= 21 && Build.SUPPORTED_ABIS != null) {
                for (String abi : Build.SUPPORTED_ABIS) if (abi != null) abis.add(abi);
            }
            if (abis.isEmpty()) {
                if (Build.CPU_ABI != null) abis.add(Build.CPU_ABI);
                if (Build.CPU_ABI2 != null) abis.add(Build.CPU_ABI2);
            }
        } catch (Throwable ignored) {}
        for (String abi : abis) {
            String a = abi.toLowerCase(Locale.ROOT);
            if (a.contains("arm64") || a.equals("aarch64")) return "arm64-v8a";
            if (a.contains("armeabi-v7") || a.equals("armeabi") || a.contains("armv7")) return "armeabi-v7a";
            if (a.equals("x86_64") || a.equals("x86-64")) return "x86_64";
        }
        return "";
    }

    /** Human-friendly Chinese label for an ABI. */
    private static String abiLabel(String abi) {
        if ("arm64-v8a".equals(abi)) return "ARMv8 (arm64-v8a)";
        if ("armeabi-v7a".equals(abi)) return "ARMv7 (armeabi-v7a)";
        if ("x86_64".equals(abi)) return "x86_64";
        return "通用";
    }

    /** Pick the asset that matches the device CPU architecture, falling back to the universal APK. */
    private static int scoreAssetForAbi(String assetName, String deviceAbi, String version) {
        String lower = assetName.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".apk")) return -1;
        if (!deviceAbi.isEmpty()) {
            if (lower.endsWith("-" + deviceAbi + ".apk") || lower.contains("-" + deviceAbi + "-")) return 100;
            if ("arm64-v8a".equals(deviceAbi) && (lower.contains("-arm64.") || lower.contains("-armv8.") || lower.contains("-aarch64."))) return 90;
            if ("armeabi-v7a".equals(deviceAbi) && (lower.contains("-armv7.") || lower.contains("-armeabi."))) return 90;
            if ("x86_64".equals(deviceAbi) && lower.contains("-x64.")) return 90;
        }
        if (!version.isEmpty() && lower.equals(("hexauralauncher-" + version + ".apk").toLowerCase(Locale.ROOT))) return 50;
        if (lower.contains("universal")) return 40;
        // Old single-APK releases: any remaining apk is the universal package
        return 10;
    }

    private static ReleaseInfo fetchLatestRelease(Context context) throws Exception {
        try {
            return fetchFromApi(context);
        } catch (Exception apiError) {
            Log.w(TAG, "GitHub API failed, trying releases.atom fallback", apiError);
            try {
                return fetchFromAtom(context);
            } catch (Exception atomError) {
                atomError.addSuppressed(apiError);
                throw atomError;
            }
        }
    }

    private static String[] buildMirrorUrls(String originalUrl) {
        java.util.List<String> list = new java.util.ArrayList<>();
        list.add(originalUrl);
        String[] proxies = {
                "https://gh-proxy.com/",
                "https://ghproxy.net/",
                "https://ghfast.top/",
                "https://github.moeyy.xyz/",
                "https://mirror.ghproxy.com/"
        };
        for (String proxy : proxies) list.add(proxy + originalUrl);
        return list.toArray(new String[0]);
    }

    private static String httpGetText(Context context, String url, String accept) throws Exception {
        return httpGetText(context, url, accept, 12000, 15000);
    }

    private static String httpGetText(Context context, String url, String accept, int connectTimeout, int readTimeout) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(connectTimeout);
        conn.setReadTimeout(readTimeout);
        conn.setRequestProperty("User-Agent", "HexauraLauncher/" + currentVersionName(context));
        conn.setRequestProperty("Accept", accept);
        conn.setInstanceFollowRedirects(true);
        int code = conn.getResponseCode();
        InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        String text = readAll(stream);
        conn.disconnect();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("HTTP " + code + (text != null && text.length() > 0 ? ": " + trimForMessage(text) : ""));
        }
        return text;
    }

    /** Fallback without GitHub API (which is rate limited / often blocked): parse the releases Atom feed. */
    private static ReleaseInfo fetchFromAtom(Context context) throws Exception {
        String[] urls = buildMirrorUrls("https://github.com/HGSpace-Studio/HexauraLauncher/releases.atom");
        Exception last = null;
        for (String url : urls) {
            try {
                String xml = httpGetText(context, url, "application/atom+xml, application/xml");
                int entryStart = xml.indexOf("<entry>");
                if (entryStart < 0) throw new IllegalStateException("atom feed里没有发行版条目");
                int entryEnd = xml.indexOf("</entry>", entryStart);
                String entry = entryEnd > 0 ? xml.substring(entryStart, entryEnd) : xml.substring(entryStart);
                String title = stripHtml(extractTag(entry, "title"));
                String link = extractAttr(extractTag(entry, "link"), "href");
                String content = extractTag(entry, "content");
                String notes = stripHtml(unescapeHtml(content));
                String tag = "";
                if (link != null) {
                    int idx = link.lastIndexOf("/releases/tag/");
                    if (idx >= 0) tag = link.substring(idx + "/releases/tag/".length()).trim();
                }
                if (tag.isEmpty()) throw new IllegalStateException("无法解析发行版标签");
                String version = normalizeVersion(tag);
                String apkName = "HexauraLauncher-" + version + ".apk";
                String apkUrl = "https://github.com/HGSpace-Studio/HexauraLauncher/releases/download/"
                        + tag + "/" + apkName;
                return new ReleaseInfo(tag, title, notes, link, apkUrl, apkName, 0, "通用包");
            } catch (Exception e) {
                last = e;
            }
        }
        throw last != null ? last : new IllegalStateException("Atom fetch failed");
    }

    private static String extractTag(String xml, String tag) {
        if (xml == null) return "";
        int start = xml.indexOf("<" + tag);
        if (start < 0) return "";
        int openEnd = xml.indexOf('>', start);
        if (openEnd < 0) return "";
        // Self-closing tag (e.g. <link ... href="..."/>) carries its data in attributes.
        if (openEnd > 0 && xml.charAt(openEnd - 1) == '/') return xml.substring(start, openEnd + 1);
        int close = xml.indexOf("</" + tag + ">", openEnd);
        if (close < 0) return "";
        return xml.substring(openEnd + 1, close);
    }

    private static String extractAttr(String tagXml, String attr) {
        if (tagXml == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile(attr + "\\s*=\\s*\"([^\"]*)\"").matcher(tagXml);
        if (m.find()) return unescapeHtml(m.group(1));
        m = java.util.regex.Pattern.compile(attr + "\\s*=\\s*'([^']*)'").matcher(tagXml);
        if (m.find()) return unescapeHtml(m.group(1));
        return null;
    }

    private static String unescapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&");
    }

    private static String stripHtml(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?is)<br\\s*/?>", "\n");
        s = s.replaceAll("(?is)</p>|</div>|</li>|</h[1-6]>", "\n");
        s = s.replaceAll("(?is)<li[^>]*>", "• ");
        s = s.replaceAll("(?s)<[^>]+>", "");
        s = unescapeHtml(s);
        s = s.replace("\r", "");
        s = s.replaceAll("[ \\t]+\n", "\n");
        s = s.replaceAll("\n{3,}", "\n\n");
        return s.trim();
    }

    private static ReleaseInfo fetchFromApi(Context context) throws Exception {
        String[] candidates = buildMirrorUrls(API_URL);
        Exception lastError = null;
        String text = null;
        for (String url : candidates) {
            try {
                text = httpGetText(context, url, "application/vnd.github+json", 8000, 12000);
                break;
            } catch (Exception e) {
                lastError = e;
            }
        }
        if (text == null) throw lastError != null ? lastError : new IllegalStateException("API request failed");
        JSONObject root = new JSONObject(text);
        String tag = root.optString("tag_name", "");
        String name = root.optString("name", "");
        String body = root.optString("body", "");
        String htmlUrl = root.optString("html_url", RELEASES_PAGE);
        String apkUrl = null, apkName = null;
        long apkSize = 0;
        String devAbi = deviceAbi();
        String matchedArch = "";
        int bestScore = -1;
        JSONArray assets = root.optJSONArray("assets");
        if (assets != null) {
            String version = normalizeVersion(tag);
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                String assetName = asset.optString("name", "");
                int score = scoreAssetForAbi(assetName, devAbi, version);
                if (score > bestScore) {
                    String url = asset.optString("browser_download_url", null);
                    if (url == null || url.isEmpty()) continue;
                    bestScore = score;
                    apkUrl = url;
                    apkName = assetName;
                    apkSize = asset.optLong("size", 0);
                    String lower = assetName.toLowerCase(Locale.ROOT);
                    if (!devAbi.isEmpty() && (lower.endsWith("-" + devAbi + ".apk") || lower.contains("-" + devAbi + "-"))) matchedArch = abiLabel(devAbi);
                    else if (score >= 40) matchedArch = "通用";
                    else matchedArch = abiLabel(devAbi);
                }
            }
        }
        Log.i(TAG, "Device ABI=" + devAbi + ", selected asset=" + apkName);
        return new ReleaseInfo(tag, name, body, htmlUrl, apkUrl, apkName, apkSize, matchedArch);
    }

    private static String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) != -1) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String trimForMessage(String text) {
        String s = text.replace('\n', ' ').trim();
        return s.length() > 160 ? s.substring(0, 160) + "…" : s;
    }

    /** Called from the update dialog. Checks the "install unknown apps" permission first when needed. */
    private static void prepareUpdate(Activity activity, ReleaseInfo info) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            sPendingRelease = info;
            showCardDialog(activity, "需要安装权限", null,
                    "系统需要允许「小蟹启动器」安装应用才能完成更新。授权后返回启动器会自动继续下载。",
                    "去授权", () -> {
                        try {
                            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + activity.getPackageName()));
                            activity.startActivity(intent);
                        } catch (Throwable t) {
                            Toast.makeText(activity, "无法打开授权页面：" + t.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    },
                    null, null,
                    "取消", () -> sPendingRelease = null);
            return;
        }
        sPendingRelease = null;
        startDownloadAndInstall(activity, info);
    }

    /** To be called from Activity.onResume: resumes a pending update after the user grants install permission. */
    public static void onActivityResume(Activity activity) {
        if (activity == null || sPendingRelease == null || sDownloading) return;
        ReleaseInfo info = sPendingRelease;
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) return;
        sPendingRelease = null;
        sMainHandler.postDelayed(() -> startDownloadAndInstall(activity, info), 300L);
    }

    private static void startDownloadAndInstall(Activity activity, ReleaseInfo info) {
        if (sDownloading) return;
        sDownloading = true;
        File dir = new File(activity.getCacheDir(), UPDATE_DIR);
        if (!dir.exists()) dir.mkdirs();
        for (File old : dir.listFiles()) {
            if (old.isFile()) old.delete();
        }
        String fileName = !TextUtils.isEmpty(info.apkName) ? info.apkName : ("HexauraLauncher-" + info.versionName() + ".apk");
        File target = new File(dir, fileName);

        // Progress dialog (custom card UI following the selected theme)
        HgsThemeManager.Theme theme = HgsThemeManager.getTheme(activity);
        Dialog progressDialog = new Dialog(activity);
        progressDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        progressDialog.setCancelable(false);
        FrameLayout rootView = new FrameLayout(activity);
        int outerPad = dp(activity, 18);
        rootView.setPadding(outerPad, outerPad, outerPad, outerPad);
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(theme.surface, theme.outline, 16, 2, activity));
        int cp = dp(activity, 20);
        card.setPadding(cp, cp, cp, cp);
        card.addView(buildCardHeader(activity, theme, R.drawable.ic_zl_download,
                "正在更新到 " + info.versionName(), "Hexaura Launcher"));
        TextView status = new TextView(activity);
        status.setText("正在下载安装包… 0%");
        status.setTextColor(theme.text);
        status.setTextSize(15);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(activity, 16);
        card.addView(status, statusLp);
        ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(true);
        bar.setMax(100);
        bar.setProgressTintList(ColorStateList.valueOf(theme.primary));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(theme.variant));
        bar.setIndeterminateTintList(ColorStateList.valueOf(theme.primary));
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = dp(activity, 8);
        card.addView(bar, barLp);
        TextView detail = new TextView(activity);
        detail.setGravity(Gravity.START);
        detail.setText("来源：GitHub Releases · "
                + (TextUtils.isEmpty(info.matchedArch) ? "自动匹配架构" : "已匹配 " + info.matchedArch + " 安装包")
                + " · 自动测速多源下载 · 下载后校验签名");
        detail.setTextColor(theme.secondary);
        detail.setTextSize(12);
        LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        detailLp.topMargin = dp(activity, 10);
        card.addView(detail, detailLp);
        rootView.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        progressDialog.setContentView(rootView);
        styleDialogWindow(progressDialog);
        progressDialog.show();

        new Thread(() -> {
            IOExceptionHolder error = new IOExceptionHolder();
            try {
                String[] sources = DownloadMirror.acceleratedSources(info.apkUrl);
                final long[] lastUi = new long[]{0L};
                final int[] lastPercent = new int[]{-1};
                DownloadUtils.downloadFileAccelerated(sources, target, null, (curr, max) -> {
                    long now = System.currentTimeMillis();
                    int percent = max > 0 ? (int) Math.min(100, Math.max(0, (curr * 100L) / max)) : -1;
                    if (percent == lastPercent[0] && now - lastUi[0] < PROGRESS_UI_STEP_MS) return;
                    lastPercent[0] = percent;
                    lastUi[0] = now;
                    sMainHandler.post(() -> {
                        if (!progressDialog.isShowing()) return;
                        bar.setIndeterminate(percent < 0);
                        if (percent >= 0) {
                            bar.setProgress(percent);
                            status.setText("正在下载安装包… " + percent + "%");
                        } else {
                            status.setText("正在下载安装包… " + (curr / (1024 * 1024)) + " MB");
                        }
                    });
                });
            } catch (Exception e) {
                error.exception = e;
            }
            sMainHandler.post(() -> {
                if (progressDialog.isShowing()) progressDialog.dismiss();
                sDownloading = false;
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (error.exception != null) {
                    if (target.exists()) target.delete();
                    Log.w(TAG, "Update download failed", error.exception);
                    showCardDialog(activity, "下载更新失败", null,
                            error.exception.getClass().getSimpleName()
                                    + (error.exception.getMessage() != null ? "：" + error.exception.getMessage() : "")
                                    + "\n\n可稍后重试，或前往 GitHub Releases 手动下载。",
                            "重试", () -> startDownloadAndInstall(activity, info),
                            "打开网页", () -> openUrl(activity, info.htmlUrl != null ? info.htmlUrl : RELEASES_PAGE),
                            "关闭", null);
                    return;
                }
                String problem = verifyDownloadedApk(activity, target, info);
                if (problem != null) {
                    if (target.exists()) target.delete();
                    showCardDialog(activity, "安装包校验失败", null,
                            problem + "\n\n安装包已删除，请稍后重试。",
                            "知道了", null, null, null, null, null);
                    return;
                }
                launchInstaller(activity, target);
            });
        }, "HgsUpdateDownload").start();
    }

    private static final class IOExceptionHolder {
        Exception exception;
    }

    /** @return null when the APK is valid for this app, otherwise a human readable problem. */
    private static String verifyDownloadedApk(Context context, File apk, ReleaseInfo info) {
        if (!apk.isFile() || apk.length() < 1024 * 1024) return "下载的文件不完整";
        PackageManager pm = context.getPackageManager();
        PackageInfo archive;
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
            } else {
                archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNATURES);
            }
        } catch (Throwable t) {
            return "无法解析安装包：" + t.getMessage();
        }
        if (archive == null) return "下载的文件不是有效的 APK";
        if (!context.getPackageName().equals(archive.packageName)) return "安装包包名不匹配：" + archive.packageName;
        long archiveCode = Build.VERSION.SDK_INT >= 28 ? archive.getLongVersionCode() : archive.versionCode;
        if (archiveCode <= currentVersionCode(context)) return "安装包版本不高于当前版本";
        if (!hasSameSigner(context, archive)) return "安装包签名与当前应用不一致";
        String expectedAbi = deviceAbi();
        if (!expectedAbi.isEmpty()) {
            try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(apk)) {
                boolean hasNative = false, hasMatch = false;
                java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    String n = en.nextElement().getName();
                    if (n.startsWith("lib/")) {
                        hasNative = true;
                        if (n.startsWith("lib/" + expectedAbi + "/")) { hasMatch = true; break; }
                    }
                }
                if (hasNative && !hasMatch) return "安装包架构与本机不匹配（本机 " + expectedAbi + "）";
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static boolean hasSameSigner(Context context, PackageInfo archive) {
        try {
            PackageManager pm = context.getPackageManager();
            PackageInfo current = Build.VERSION.SDK_INT >= 28
                    ? pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES)
                    : pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
            if (Build.VERSION.SDK_INT >= 28) {
                SigningInfo a = archive.signingInfo;
                SigningInfo c = current.signingInfo;
                if (a == null || c == null) return false;
                Signature[] apkSigs = a.hasMultipleSigners() ? a.getApkContentsSigners() : a.getSigningCertificateHistory();
                Signature[] curSigs = c.hasMultipleSigners() ? c.getApkContentsSigners() : c.getSigningCertificateHistory();
                if (apkSigs == null || curSigs == null || apkSigs.length == 0 || curSigs.length == 0) return false;
                Set<String> known = new HashSet<>();
                for (Signature s : curSigs) known.add(s.toCharsString());
                for (Signature s : apkSigs) {
                    if (!known.contains(s.toCharsString())) return false;
                }
                return true;
            } else {
                Signature[] apkSigs = archive.signatures;
                Signature[] curSigs = current.signatures;
                if (apkSigs == null || curSigs == null || apkSigs.length == 0 || curSigs.length == 0) return false;
                Set<String> known = new HashSet<>();
                for (Signature s : curSigs) known.add(s.toCharsString());
                for (Signature s : apkSigs) {
                    if (!known.contains(s.toCharsString())) return false;
                }
                return true;
            }
        } catch (Throwable t) {
            return false;
        }
    }

    private static void launchInstaller(Activity activity, File apk) {
        try {
            Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".hgsupdate", apk);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable t) {
            Log.w(TAG, "Unable to launch package installer", t);
            Toast.makeText(activity, "无法启动系统安装程序：" + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Deletes cached update APKs once the installed version is no longer older than the APK
     * (i.e. after the update was installed) or when the cached file is invalid.
     */
    public static void cleanupOldUpdates(Context context) {
        try {
            File dir = new File(context.getCacheDir(), UPDATE_DIR);
            File[] files = dir.listFiles();
            if (files == null) return;
            long currentCode = currentVersionCode(context);
            PackageManager pm = context.getPackageManager();
            for (File file : files) {
                if (!file.isFile()) continue;
                boolean delete = false;
                try {
                    PackageInfo archive = Build.VERSION.SDK_INT >= 28
                            ? pm.getPackageArchiveInfo(file.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES)
                            : pm.getPackageArchiveInfo(file.getAbsolutePath(), PackageManager.GET_SIGNATURES);
                    if (archive == null) {
                        delete = true;
                    } else {
                        long code = Build.VERSION.SDK_INT >= 28 ? archive.getLongVersionCode() : archive.versionCode;
                        if (code <= currentCode) delete = true;
                    }
                } catch (Throwable t) {
                    delete = true;
                }
                if (delete) {
                    //noinspection ResultOfMethodCallIgnored
                    file.delete();
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "cleanupOldUpdates failed", t);
        }
    }
}
