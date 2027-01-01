package net.kdt.pojavlaunch.mirrors;

import android.util.Log;

import androidx.annotation.Nullable;

import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.utils.DownloadUtils;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Download source selection between the official (international) servers and the Chinese mirrors
 * (BMCLAPI for Minecraft files, Aliyun Maven, domestic GitHub proxies).
 */
public class DownloadMirror {
    public static final int DOWNLOAD_CLASS_LIBRARIES = 0;
    public static final int DOWNLOAD_CLASS_METADATA = 1;
    public static final int DOWNLOAD_CLASS_ASSETS = 2;

    public static final String SOURCE_DEFAULT = "default";
    public static final String SOURCE_CN = "cn";

    private static final String BMCLAPI = "https://bmclapi2.bangbang93.com";
    private static final String ALIYUN_MAVEN = "https://maven.aliyun.com/repository/public";

    private static final String[] GITHUB_PROXIES = {
            "https://gh-proxy.com/",
            "https://ghproxy.net/",
            "https://ghfast.top/",
            "https://github.moeyy.xyz/",
            "https://mirror.ghproxy.com/"
    };

    /**
     * Download a file with the current mirror. If the file is missing on the mirror,
     * fall back to the official source.
     */
    public static void downloadFileMirrored(int downloadClass, String urlInput, File outputFile,
                                            @Nullable byte[] buffer, Tools.DownloaderFeedback monitor) throws IOException {
        String mapped = getMirrorMapping(downloadClass, urlInput);
        if (mapped.equals(urlInput)) {
            DownloadUtils.downloadFileMonitored(urlInput, outputFile, buffer, monitor);
            return;
        }
        // Domestic mode: race the mirror against the official source and download from whichever is faster.
        DownloadUtils.downloadFileAccelerated(new String[]{mapped, urlInput}, outputFile, buffer, monitor);
    }

    public static void downloadFileMirrored(int downloadClass, String urlInput, File outputFile) throws IOException {
        String mapped = getMirrorMapping(downloadClass, urlInput);
        if (mapped.equals(urlInput)) {
            DownloadUtils.downloadFile(urlInput, outputFile);
            return;
        }
        try {
            DownloadUtils.downloadFileAccelerated(new String[]{mapped, urlInput}, outputFile, null, null);
        } catch (IOException mirrorError) {
            Log.w("DownloadMirror", "Mirror and official race failed, retrying official: " + mirrorError);
            DownloadUtils.downloadFile(urlInput, outputFile);
        }
    }

    public static long getContentLengthMirrored(int downloadClass, String urlInput) {
        try {
            long length = DownloadUtils.getContentLength(getMirrorMapping(downloadClass, urlInput));
            if (length < 1) {
                return DownloadUtils.getContentLength(urlInput);
            } else {
                return length;
            }
        } catch (IOException ignored) {
            return -1L;
        }
    }

    public static String downloadStringMirrored(int downloadClass, String urlInput) throws IOException {
        String mapped = getMirrorMapping(downloadClass, urlInput);
        if (!mapped.equals(urlInput)) {
            try {
                String resultString = DownloadUtils.downloadString(mapped);
                if (Tools.isValidString(resultString)) return resultString;
            } catch (IOException e) {
                Log.w("DownloadMirror", "Failed to download string from mirror, falling back", e);
            }
        }
        return DownloadUtils.downloadString(urlInput);
    }

    /** Whether the domestic (Chinese) mirror mode is active. */
    public static boolean isMirrored() {
        String source = LauncherPreferences.PREF_DOWNLOAD_SOURCE;
        return source != null && !SOURCE_DEFAULT.equals(source);
    }

    public static String getSourceLabel() {
        return isMirrored() ? "国内镜像（自动测速）" : "国际官方";
    }

    /**
     * Map a Mojang/Maven/Fabric meta URL to its domestic mirror. Returns the input unchanged when
     * mirror mode is off or the host has no known mirror.
     */
    public static String mapUrl(String url) {
        if (url == null || !isMirrored()) return url;
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            String path = uri.getRawPath();
            if (host == null || path == null) return url;
            String mapped = mapHost(host, path);
            if (mapped == null) return url;
            String query = uri.getRawQuery();
            return query == null ? mapped : mapped + "?" + query;
        } catch (Throwable ignored) {
            return url;
        }
    }

    private static String mapHost(String host, String path) {
        switch (host) {
            case "piston-meta.mojang.com":
            case "launchermeta.mojang.com":
            case "launcher.mojang.com":
            case "piston-data.mojang.com":
                if (path.startsWith("/v1/") || path.startsWith("/mc/")) return BMCLAPI + path;
                return null;
            case "resources.download.minecraft.net":
                return BMCLAPI + "/assets" + path;
            case "libraries.minecraft.net":
            case "maven.fabricmc.net":
            case "maven.minecraftforge.net":
            case "maven.quiltmc.org":
                return BMCLAPI + "/maven" + path;
            case "maven.neoforged.net":
                if (path.startsWith("/releases")) return BMCLAPI + "/maven" + path.substring("/releases".length());
                return BMCLAPI + "/maven" + path;
            case "repo1.maven.org":
                if (path.startsWith("/maven2/")) return ALIYUN_MAVEN + path.substring("/maven2".length());
                return ALIYUN_MAVEN + path;
            case "meta.fabricmc.net":
                return BMCLAPI + "/fabric-meta" + path;
            case "meta.quiltmc.org":
                return BMCLAPI + "/quilt-meta" + path;
            default:
                return null;
        }
    }

    private static String getMirrorMapping(int downloadClass, String mojangUrl) {
        String mapped = mapUrl(mojangUrl);
        if (!mapped.equals(mojangUrl)) return mapped;
        // Fallback for URLs whose host is not recognised but that belong to a known class.
        if (!isMirrored() || mojangUrl == null) return mojangUrl;
        try {
            URI uri = URI.create(mojangUrl);
            String host = uri.getHost();
            String path = uri.getRawPath();
            if (host == null || path == null) return mojangUrl;
            if (downloadClass == DOWNLOAD_CLASS_ASSETS) {
                return BMCLAPI + "/assets" + path;
            }
            if (downloadClass == DOWNLOAD_CLASS_METADATA) {
                return BMCLAPI + path;
            }
            return mojangUrl;
        } catch (Throwable ignored) {
            return mojangUrl;
        }
    }

    /** Legacy helper kept for callers that used to query the source list directly. */
    public static String getVersionManifestUrl() {
        return mapUrl(LauncherPreferences.PREF_VERSION_REPOS);
    }

    /**
     * Candidate download URLs for large files hosted on GitHub releases (JRE etc).
     * Domestic mode prefers domestic GitHub proxies; all modes race the candidates.
     */
    public static String[] acceleratedSources(String directUrl) {
        if (directUrl == null) return new String[0];
        List<String> sources = new ArrayList<>();
        if (isMirrored()) {
            for (String proxy : GITHUB_PROXIES) sources.add(proxy + directUrl);
            sources.add(directUrl);
        } else {
            sources.add(directUrl);
            for (String proxy : GITHUB_PROXIES) sources.add(proxy + directUrl);
        }
        return sources.toArray(new String[0]);
    }
}
