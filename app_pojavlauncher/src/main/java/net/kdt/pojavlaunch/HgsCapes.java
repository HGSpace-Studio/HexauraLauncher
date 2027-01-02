package net.kdt.pojavlaunch;

import android.content.Context;
import android.util.Base64;

import net.kdt.pojavlaunch.authenticator.microsoft.MicrosoftBackgroundLogin;
import net.kdt.pojavlaunch.authenticator.microsoft.PresentedException;
import net.kdt.pojavlaunch.value.MinecraftAccount;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Mojang official profile cape management for Microsoft accounts.
 * Uses the official Minecraft Services API:
 *   GET    /minecraft/profile
 *   PUT    /minecraft/profile/capes/active   {"capeId":"..."}
 *   DELETE /minecraft/profile/capes/active
 */
public final class HgsCapes {
    private static final String PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile";
    private static final String CAPE_ACTIVE_URL = "https://api.minecraftservices.com/minecraft/profile/capes/active";

    private HgsCapes() {}

    public static final class Cape {
        public final String id;
        public final String alias;
        public final String url;
        public final boolean active;

        Cape(String id, String alias, String url, boolean active) {
            this.id = id;
            this.alias = alias;
            this.url = url;
            this.active = active;
        }
    }

    private static final class ApiResponse {
        final int code;
        final String body;
        ApiResponse(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }

    private static ApiResponse request(String method, String url, String token, String jsonBody) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestMethod(method);
        conn.setRequestProperty("Authorization", "Bearer " + token);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "HexauraLauncher/" + BuildConfig.VERSION_NAME);
        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] payload = jsonBody.getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(payload.length);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(payload);
            }
        }
        int code = conn.getResponseCode();
        InputStream in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        String body = "";
        if (in != null) {
            try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = input.read(buf)) != -1) out.write(buf, 0, n);
                body = out.toString("UTF-8");
            }
        }
        conn.disconnect();
        return new ApiResponse(code, body);
    }

    private static String errorText(ApiResponse res, String fallback) {
        try {
            JSONObject j = new JSONObject(res.body);
            String msg = j.optString("errorMessage", "");
            if (msg.isEmpty()) msg = j.optString("error", "");
            if (msg.isEmpty()) msg = j.optString("message", "");
            if (!msg.isEmpty()) return msg;
        } catch (Throwable ignored) {}
        return fallback + "（HTTP " + res.code + "）";
    }

    private static String refreshToken(Context ctx, MinecraftAccount acc) throws Exception {
        if (acc == null || !acc.isMicrosoft) throw new Exception("该账户不是 Microsoft 正版账户");
        String refresh = acc.msaRefreshToken;
        if (refresh == null || refresh.isEmpty() || "0".equals(refresh)) {
            throw new Exception("正版登录已过期，请重新登录该 Microsoft 账户后再管理披风");
        }
        final CountDownLatch latch = new CountDownLatch(1);
        final MinecraftAccount[] updated = new MinecraftAccount[1];
        final Throwable[] failure = new Throwable[1];
        new MicrosoftBackgroundLogin(true, refresh).performLogin(null,
                account -> {
                    updated[0] = account;
                    latch.countDown();
                },
                error -> {
                    failure[0] = error;
                    latch.countDown();
                });
        if (!latch.await(60, TimeUnit.SECONDS)) {
            throw new Exception("刷新 Microsoft 登录超时，请检查网络后重试");
        }
        if (failure[0] != null) {
            String msg;
            if (failure[0] instanceof PresentedException) {
                msg = ((PresentedException) failure[0]).toString(ctx);
            } else {
                msg = failure[0].getMessage() != null ? failure[0].getMessage() : failure[0].getClass().getSimpleName();
            }
            throw new Exception("Microsoft 登录已失效：" + msg);
        }
        MinecraftAccount fresh = updated[0];
        if (fresh == null || fresh.accessToken == null || "0".equals(fresh.accessToken)) {
            throw new Exception("刷新 Microsoft 登录失败，请重新登录账户");
        }
        acc.accessToken = fresh.accessToken;
        if (fresh.msaRefreshToken != null && !fresh.msaRefreshToken.isEmpty()) acc.msaRefreshToken = fresh.msaRefreshToken;
        acc.expiresAt = fresh.expiresAt;
        if (fresh.profileId != null && !fresh.profileId.isEmpty()) acc.profileId = fresh.profileId;
        if (fresh.xuid != null && !fresh.xuid.isEmpty()) acc.xuid = fresh.xuid;
        acc.skinFaceBase64 = fresh.skinFaceBase64;
        try { acc.save(); } catch (Throwable ignored) {}
        return acc.accessToken;
    }

    private static String validToken(Context ctx, MinecraftAccount acc) throws Exception {
        if (acc == null || !acc.isMicrosoft) throw new Exception("只有 Microsoft 正版账户可以管理官方披风");
        String token = acc.accessToken;
        boolean present = token != null && !token.isEmpty() && !"0".equals(token);
        boolean notExpired = acc.expiresAt == 0 || System.currentTimeMillis() < acc.expiresAt - 60000L;
        if (present && notExpired) return token;
        return refreshToken(ctx, acc);
    }

    public static List<Cape> fetchOwnedCapes(Context ctx, MinecraftAccount acc) throws Exception {
        String token = validToken(ctx, acc);
        ApiResponse res = request("GET", PROFILE_URL, token, null);
        if (res.code == 401) {
            token = refreshToken(ctx, acc);
            res = request("GET", PROFILE_URL, token, null);
        }
        if (res.code == 404) throw new Exception("该 Microsoft 账户还没有创建 Minecraft 档案，请先在 minecraft.net 创建用户名");
        if (res.code < 200 || res.code >= 300) {
            throw new Exception("获取正版档案失败：" + errorText(res, "请求失败"));
        }
        JSONObject root = new JSONObject(res.body);
        JSONArray capesArray = root.optJSONArray("capes");
        List<Cape> out = new ArrayList<>();
        if (capesArray != null) {
            for (int i = 0; i < capesArray.length(); i++) {
                JSONObject o = capesArray.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                if (id.isEmpty()) continue;
                String alias = o.optString("alias", "");
                if (alias.isEmpty()) alias = o.optString("name", "披风");
                String url = o.optString("url", "");
                boolean active = "ACTIVE".equalsIgnoreCase(o.optString("state", ""));
                out.add(new Cape(id, alias, url, active));
            }
        }
        return out;
    }

    public static void equipCape(Context ctx, MinecraftAccount acc, Cape cape) throws Exception {
        if (cape == null || cape.id == null || cape.id.isEmpty()) throw new Exception("无效的披风");
        String token = validToken(ctx, acc);
        String payload = new JSONObject().put("capeId", cape.id).toString();
        ApiResponse res = request("PUT", CAPE_ACTIVE_URL, token, payload);
        if (res.code == 401) {
            token = refreshToken(ctx, acc);
            res = request("PUT", CAPE_ACTIVE_URL, token, payload);
        }
        if (res.code < 200 || res.code >= 300) {
            throw new Exception("装备披风失败：" + errorText(res, "请求失败"));
        }
        acc.capeId = cape.id;
        acc.capeName = cape.alias;
        acc.capeBase64 = "";
        if (cape.url != null && !cape.url.isEmpty()) {
            try {
                byte[] data = downloadBytes(cape.url);
                acc.capeBase64 = Base64.encodeToString(data, Base64.NO_WRAP);
            } catch (Throwable ignored) {}
        }
        try { acc.save(); } catch (Throwable ignored) {}
    }

    public static void clearActiveCape(Context ctx, MinecraftAccount acc) throws Exception {
        String token = validToken(ctx, acc);
        ApiResponse res = request("DELETE", CAPE_ACTIVE_URL, token, null);
        if (res.code == 401) {
            token = refreshToken(ctx, acc);
            res = request("DELETE", CAPE_ACTIVE_URL, token, null);
        }
        if (res.code < 200 || res.code >= 300) {
            throw new Exception("卸下披风失败：" + errorText(res, "请求失败"));
        }
        acc.capeId = "";
        acc.capeName = "";
        acc.capeBase64 = "";
        try { acc.save(); } catch (Throwable ignored) {}
    }

    /** Sync the locally cached active cape preview with the list returned by the profile API. */
    public static void syncActiveCapeCache(List<Cape> capes, MinecraftAccount acc) {
        try {
            Cape active = null;
            for (Cape cape : capes) {
                if (cape.active) { active = cape; break; }
            }
            if (active == null) {
                if (!acc.capeId.isEmpty() || !acc.capeBase64.isEmpty() || !acc.capeName.isEmpty()) {
                    acc.capeId = "";
                    acc.capeName = "";
                    acc.capeBase64 = "";
                    acc.save();
                }
                return;
            }
            if (!active.id.equals(acc.capeId) || acc.capeBase64.isEmpty()) {
                acc.capeId = active.id;
                acc.capeName = active.alias;
                if (active.url != null && !active.url.isEmpty()) {
                    try {
                        byte[] data = downloadBytes(active.url);
                        acc.capeBase64 = Base64.encodeToString(data, Base64.NO_WRAP);
                    } catch (Throwable ignored) {}
                }
                acc.save();
            }
        } catch (Throwable ignored) {}
    }

    public static byte[] downloadBytes(String url) throws Exception {
        String u = url;
        if (u.startsWith("http://")) u = "https://" + u.substring("http://".length());
        HttpURLConnection conn = (HttpURLConnection) new URL(u).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(25000);
        conn.setRequestProperty("User-Agent", "HexauraLauncher/" + BuildConfig.VERSION_NAME);
        try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            conn.disconnect();
        }
    }
}
