package net.kdt.pojavlaunch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Loads and caches player skins through the same SkinsRestorer mirror used by the HGSpaceland
 * client pack main menu mod (https://eclipse.skinsrestorer.net/mojang/uuid/{name} & /mojang/skin/{uuid}).
 */
public final class HgsSkinLoader {
    private static final String MIRROR = "https://eclipse.skinsrestorer.net";
    private static final String USER_AGENT = "HexauraLauncher/" + BuildConfig.VERSION_NAME + " (+https://www.hgspace.work)";
    private static final int TIMEOUT_MS = 7000;

    public static final class SkinResult {
        public final Bitmap bitmap;
        public final boolean slim;

        public SkinResult(Bitmap bitmap, boolean slim) {
            this.bitmap = bitmap;
            this.slim = slim;
        }
    }

    private HgsSkinLoader() {}

    private static File cacheDir(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "skin_cache");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static String safeName(String username) {
        return username.replaceAll("[^A-Za-z0-9_.-]", "_").toLowerCase(java.util.Locale.ROOT);
    }

    private static File pngFile(Context ctx, String username) {
        return new File(cacheDir(ctx), "skin-" + safeName(username) + ".png");
    }

    private static File modelFile(Context ctx, String username) {
        return new File(cacheDir(ctx), "skin-" + safeName(username) + ".model");
    }

    public static SkinResult defaultSkin(Context ctx) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            Bitmap bmp = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.hgs_default_skin, opts);
            if (bmp != null) return new SkinResult(bmp, false);
        } catch (Throwable ignored) {}
        Bitmap fallback = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        fallback.eraseColor(0xFF8B8B8B);
        return new SkinResult(fallback, false);
    }

    public static SkinResult loadCache(Context ctx, String username) {
        if (username == null || username.trim().isEmpty()) return null;
        try {
            File png = pngFile(ctx, username);
            if (!png.isFile() || png.length() < 100) return null;
            byte[] bytes = readFile(png);
            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bmp == null || bmp.getWidth() < 64 || bmp.getHeight() < 64) return null;
            boolean slim = false;
            try {
                File model = modelFile(ctx, username);
                if (model.isFile()) {
                    String m = new String(readFile(model), StandardCharsets.UTF_8).trim();
                    slim = "slim".equalsIgnoreCase(m);
                }
            } catch (Throwable ignored) {}
            return new SkinResult(bmp, slim);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void saveCache(Context ctx, String username, byte[] pngBytes, boolean slim) {
        if (username == null || username.trim().isEmpty() || pngBytes == null || pngBytes.length < 100) return;
        try {
            File png = pngFile(ctx, username);
            File tmp = new File(png.getParentFile(), png.getName() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(pngBytes);
            }
            if (png.exists()) png.delete();
            if (!tmp.renameTo(png)) tmp.delete();
            File model = modelFile(ctx, username);
            try (FileOutputStream out = new FileOutputStream(model)) {
                out.write((slim ? "slim" : "wide").getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {}
    }

    public static SkinResult fetch(String username) throws Exception {
        if (username == null || username.trim().isEmpty()) throw new IOException("empty username");
        String encoded = URLEncoder.encode(username.trim(), "UTF-8");
        JSONObject uuidResponse = getJson(MIRROR + "/mojang/uuid/" + encoded);
        if (!uuidResponse.optBoolean("exists", false) || !uuidResponse.has("uuid")) {
            throw new IOException("SkinsRestorer mirror has no UUID for " + username);
        }
        String uuid = uuidResponse.optString("uuid", "");
        JSONObject skinResponse = getJson(MIRROR + "/mojang/skin/" + URLEncoder.encode(uuid, "UTF-8"));
        if (!skinResponse.optBoolean("exists", false) || !skinResponse.has("skinProperty")) {
            throw new IOException("SkinsRestorer mirror has no skin for " + username);
        }
        JSONObject property = skinResponse.optJSONObject("skinProperty");
        if (property == null || !property.has("value")) throw new IOException("empty skin property");
        String decoded = new String(Base64.decode(property.optString("value", ""), Base64.DEFAULT), StandardCharsets.UTF_8);
        JSONObject texturesRoot = new JSONObject(decoded);
        JSONObject textures = texturesRoot.optJSONObject("textures");
        if (textures == null) throw new IOException("skin property has no textures");
        JSONObject skinObject = textures.optJSONObject("SKIN");
        if (skinObject == null || !skinObject.has("url")) throw new IOException("skin property has no SKIN url");
        String skinUrl = skinObject.optString("url", "");
        boolean slim = false;
        JSONObject metadata = texturesRoot.optJSONObject("metadata");
        if (metadata != null && "slim".equalsIgnoreCase(metadata.optString("model", ""))) slim = true;
        byte[] png = getBytes(skinUrl);
        if (png.length < 100) throw new IOException("empty skin texture");
        Bitmap bmp = BitmapFactory.decodeByteArray(png, 0, png.length);
        if (bmp == null || bmp.getWidth() < 64 || bmp.getHeight() < 64) throw new IOException("invalid skin texture");
        return new SkinResult(bmp, slim);
    }

    private static JSONObject getJson(String url) throws Exception {
        byte[] data = getBytes(url);
        String text = new String(data, StandardCharsets.UTF_8);
        return new JSONObject(text);
    }

    private static byte[] getBytes(String url) throws Exception {
        String u = url;
        if (u.startsWith("http://")) u = "https://" + u.substring("http://".length());
        HttpURLConnection conn = (HttpURLConnection) new URL(u).openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "*/*");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            conn.disconnect();
            throw new IOException("HTTP " + code + " for " + url);
        }
        try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > 4 * 1024 * 1024) throw new IOException("response too large");
            }
            return out.toByteArray();
        } finally {
            conn.disconnect();
        }
    }

    private static byte[] readFile(File file) throws IOException {
        try (InputStream in = new java.io.FileInputStream(file); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }
}
