package net.kdt.pojavlaunch;

import android.content.Context;

import net.kdt.pojavlaunch.value.MinecraftAccount;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/** Yggdrasil / authlib-injector login for Ely.by and custom verification servers. */
public final class HgsAuthServer {
    public static final String ELY_BY_ALI = "https://authserver.ely.by/api/authlib-injector";
    private static final String AUTH_LIB_ARTIFACT = "https://authlib-injector.yushi.moe/artifact/latest.json";
    private static final String AUTH_LIB_MIRROR = "https://bmclapi2.bangbang93.com/mirrors/authlib-injector/artifact/latest.json";

    private HgsAuthServer() {}

    public static String normalizeAli(String input) {
        String s = input == null ? "" : input.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    public static MinecraftAccount login(String aliRaw, String username, String password) throws Exception {
        String ali = normalizeAli(aliRaw);
        if (ali.isEmpty()) throw new Exception("验证服务器地址为空");
        if (username == null || username.trim().isEmpty()) throw new Exception("请输入账号或邮箱");
        if (password == null || password.isEmpty()) throw new Exception("请输入密码");
        String url = ali + "/authserver/authenticate";
        JSONObject req = new JSONObject();
        JSONObject agent = new JSONObject();
        agent.put("name", "Minecraft");
        agent.put("version", 1);
        req.put("agent", agent);
        req.put("username", username.trim());
        req.put("password", password);
        req.put("clientToken", UUID.randomUUID().toString());
        req.put("requestUser", true);
        HttpResult res = postJson(url, req.toString());
        if (res.code < 200 || res.code >= 300) {
            String msg = "登录失败（HTTP " + res.code + "）";
            try {
                JSONObject j = new JSONObject(res.body);
                if (j.has("errorMessage")) msg = j.optString("errorMessage");
                else if (j.has("message")) msg = j.optString("message");
            } catch (Exception ignored) {}
            throw new Exception(msg);
        }
        JSONObject j = new JSONObject(res.body);
        String accessToken = j.optString("accessToken", "");
        if (accessToken.isEmpty()) throw new Exception("验证服务器未返回 accessToken");
        String name = null;
        String id = null;
        JSONObject selected = j.optJSONObject("selectedProfile");
        if (selected != null) {
            name = selected.optString("name", null);
            id = selected.optString("id", null);
        }
        if (name == null) {
            JSONArray avail = j.optJSONArray("availableProfiles");
            if (avail != null && avail.length() > 0) {
                JSONObject p = avail.getJSONObject(0);
                name = p.optString("name", null);
                id = p.optString("id", null);
            }
        }
        if (name == null && j.has("user")) {
            JSONObject user = j.optJSONObject("user");
            JSONArray props = user != null ? user.optJSONArray("properties") : null;
            if (props != null) {
                for (int i = 0; i < props.length(); i++) {
                    JSONObject p = props.getJSONObject(i);
                    if ("preferred_username".equals(p.optString("name"))) name = p.optString("value");
                }
            }
        }
        if (name == null || name.isEmpty()) name = username.trim();
        if (id != null && id.length() == 32 && !id.contains("-")) {
            id = id.substring(0, 8) + "-" + id.substring(8, 12) + "-" + id.substring(12, 16) + "-" + id.substring(16, 20) + "-" + id.substring(20);
        }
        MinecraftAccount acc = MinecraftAccount.load(name);
        if (acc == null) acc = new MinecraftAccount();
        acc.username = name;
        acc.accessToken = accessToken;
        acc.clientToken = j.optString("clientToken", "0");
        acc.profileId = id == null ? "00000000-0000-0000-0000-000000000000" : id;
        acc.isMicrosoft = false;
        acc.authType = "authlib";
        acc.authServerUrl = ali;
        acc.msaRefreshToken = "0";
        acc.expiresAt = 0;
        acc.save();
        return acc;
    }

    public static File authlibJar(Context ctx) {
        File dir = new File(Tools.DIR_DATA != null ? Tools.DIR_DATA : ctx.getFilesDir().getAbsolutePath(), "auth_libs");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "authlib-injector.jar");
    }

    /** Ensure authlib-injector.jar exists (downloaded on first use). Returns null when offline. */
    public static File ensureAuthlibJar(Context ctx) {
        File jar = authlibJar(ctx);
        if (jar.isFile() && jar.length() > 100000) return jar;
        try {
            JSONObject meta = fetchLatestMeta();
            String url = meta.getString("download_url");
            String sha = meta.optJSONObject("checksums") != null ? meta.optJSONObject("checksums").optString("sha256", "") : "";
            byte[] data = downloadBytes(url);
            if (!sha.isEmpty() && !sha.equalsIgnoreCase(sha256Hex(data))) {
                throw new IOException("authlib-injector 校验失败");
            }
            File tmp = new File(jar.getParentFile(), "authlib-injector.jar.tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) { out.write(data); }
            if (jar.exists()) jar.delete();
            if (!tmp.renameTo(jar)) throw new IOException("无法保存 authlib-injector.jar");
            return jar;
        } catch (Exception e) {
            return jar.isFile() && jar.length() > 100000 ? jar : null;
        }
    }

    public static String launchAgentArg(Context ctx, MinecraftAccount account) {
        if (account == null || account.authServerUrl == null || account.authServerUrl.trim().isEmpty()) return null;
        File jar = ensureAuthlibJar(ctx);
        if (jar == null) return null;
        return "-javaagent:" + jar.getAbsolutePath() + "=" + normalizeAli(account.authServerUrl);
    }

    private static JSONObject fetchLatestMeta() throws Exception {
        for (String u : new String[]{AUTH_LIB_ARTIFACT, AUTH_LIB_MIRROR}) {
            try {
                HttpResult r = get(u);
                if (r.code == 200) return new JSONObject(r.body);
            } catch (Exception ignored) {}
        }
        throw new IOException("无法获取 authlib-injector 下载信息");
    }

    private static byte[] downloadBytes(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setRequestProperty("User-Agent", "HexauraLauncher");
        try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) != -1) out.write(b, 0, n);
            return out.toByteArray();
        } finally {
            c.disconnect();
        }
    }

    private static String sha256Hex(byte[] data) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] d = md.digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static HttpResult get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "HexauraLauncher");
        return readResult(c);
    }

    private static HttpResult postJson(String url, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        c.setRequestProperty("User-Agent", "HexauraLauncher");
        try (OutputStream out = c.getOutputStream()) {
            out.write(body.getBytes(StandardCharsets.UTF_8));
        }
        return readResult(c);
    }

    private static HttpResult readResult(HttpURLConnection c) throws Exception {
        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String body = "";
        if (is != null) {
            try (InputStream in = is; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) != -1) out.write(b, 0, n);
                body = new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        }
        c.disconnect();
        return new HttpResult(code, body);
    }

    private static final class HttpResult {
        final int code;
        final String body;
        HttpResult(int code, String body) { this.code = code; this.body = body; }
    }
}
