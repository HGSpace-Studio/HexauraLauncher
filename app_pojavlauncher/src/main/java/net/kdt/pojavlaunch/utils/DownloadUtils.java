package net.kdt.pojavlaunch.utils;

import android.util.Log;

import androidx.annotation.Nullable;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import net.kdt.pojavlaunch.*;
import org.apache.commons.io.*;

@SuppressWarnings("IOStreamConstructor")
public class DownloadUtils {
    public static final String USER_AGENT = Tools.APP_NAME;
    private static final int TIME_OUT = 10000;
    private static final int CONNECT_TIMEOUT = 15000;
    private static final int READ_TIMEOUT = 30000;
    private static final long RANGE_MIN_BYTES = 2L * 1024L * 1024L;
    private static final int MAX_RANGE_WORKERS = 4;

    public static void download(String url, OutputStream os) throws IOException {
        download(new URL(url), os);
    }

    public static void download(URL url, OutputStream os) throws IOException {
        InputStream is = null;
        try {
            HttpURLConnection conn = openGetConnection(url.toString(), TIME_OUT);
            conn.connect();
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("Server returned HTTP " + code
                        + ": " + conn.getResponseMessage());
            }
            is = conn.getInputStream();
            IOUtils.copy(is, os);
            conn.disconnect();
        } catch (IOException e) {
            throw new IOException("Unable to download from " + url, e);
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static String downloadString(String url) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        download(url, bos);
        bos.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    /** Download a file to disk, using ranged parallel connections when possible. */
    public static void downloadFile(String url, File out) throws IOException {
        FileUtils.ensureParentDirectory(out);
        try {
            downloadFileAccelerated(url, out, null, null);
        } catch (IOException e) {
            if (out.length() < 1) { // Only delete it if file is 0 bytes cause this file might already be downloaded and something else went wrong.
                Log.i("DownloadUtils", "Cleaning up failed download: " + out.getAbsolutePath());
                out.delete();
                throw e;
            }
        }
    }

    public static void downloadFileMonitored(String urlInput, File outputFile, @Nullable byte[] buffer,
                                             Tools.DownloaderFeedback monitor) throws IOException {
        FileUtils.ensureParentDirectory(outputFile);

        HttpURLConnection conn = openGetConnection(urlInput, CONNECT_TIMEOUT);
        conn.setReadTimeout(READ_TIMEOUT);
        conn.connect();
        int responseCode = conn.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_PARTIAL) {
            throw new IOException("Unable to download from " + urlInput + " : HTTP " + responseCode);
        }
        InputStream readStr = conn.getInputStream();
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            int current;
            int overall = 0;
            long length = parseContentLength(conn);

            if (buffer == null) buffer = new byte[65535];

            while ((current = readStr.read(buffer)) != -1) {
                overall += current;
                fos.write(buffer, 0, current);
                if (monitor != null) monitor.updateProgress(overall, (int) Math.min(Integer.MAX_VALUE, length));
            }
            conn.disconnect();
        } catch (IOException e) {
            throw new IOException("Unable to download from " + urlInput, e);
        }
    }

    /** Download from a mirror URL and fall back to the official URL on any mirror failure. */
    public static void downloadFileMirroredMonitored(String mirrorUrl, String officialUrl, File outputFile,
                                                     @Nullable byte[] buffer,
                                                     Tools.DownloaderFeedback monitor) throws IOException {
        if (mirrorUrl == null || mirrorUrl.equals(officialUrl)) {
            downloadFileMonitored(officialUrl, outputFile, buffer, monitor);
            return;
        }
        try {
            downloadFileAccelerated(mirrorUrl, outputFile, buffer, monitor);
        } catch (IOException mirrorError) {
            Log.w("DownloadUtils", "Mirror download failed, falling back to official source: " + mirrorError);
            if (outputFile.exists()) outputFile.delete();
            downloadFileMonitored(officialUrl, outputFile, buffer, monitor);
        }
    }

    /**
     * Download a single URL using multiple ranged connections for larger files.
     * Falls back to a plain single-stream download when ranges are not supported.
     */
    public static void downloadFileAccelerated(String urlInput, File outputFile, @Nullable byte[] buffer,
                                               @Nullable Tools.DownloaderFeedback monitor) throws IOException {
        FileUtils.ensureParentDirectory(outputFile);
        ProbeResult probe = null;
        try {
            probe = probe(urlInput);
        } catch (IOException ignored) {
        }
        if (probe != null && probe.rangeSupported && probe.totalLength >= RANGE_MIN_BYTES) {
            if (tryRangeDownload(urlInput, outputFile, probe.totalLength, monitor)) return;
            if (outputFile.exists()) outputFile.delete();
        }
        downloadFileMonitored(urlInput, outputFile, buffer, monitor);
    }

    /**
     * Race several candidate URLs (mirrors) and download from the first one that responds,
     * falling back to the remaining candidates sequentially.
     */
    public static void downloadFileAccelerated(String[] candidateUrls, File outputFile,
                                               @Nullable byte[] buffer,
                                               @Nullable Tools.DownloaderFeedback monitor) throws IOException {
        if (candidateUrls == null || candidateUrls.length == 0) throw new IOException("No download sources");
        FileUtils.ensureParentDirectory(outputFile);
        String fastest = null;
        if (candidateUrls.length > 1) fastest = pickFastestSource(candidateUrls);
        List<String> order = new ArrayList<>();
        if (fastest != null) order.add(fastest);
        for (String candidate : candidateUrls) {
            if (candidate != null && !candidate.isEmpty() && !order.contains(candidate)) order.add(candidate);
        }
        IOException lastError = null;
        for (String url : order) {
            try {
                downloadFileAccelerated(url, outputFile, buffer, monitor);
                return;
            } catch (IOException e) {
                lastError = e;
                Log.w("DownloadUtils", "Download source failed: " + url, e);
                if (outputFile.exists()) outputFile.delete();
            }
        }
        throw lastError != null ? lastError : new IOException("All download sources failed");
    }

    private static final class ProbeResult {
        final long totalLength;
        final boolean rangeSupported;

        ProbeResult(long totalLength, boolean rangeSupported) {
            this.totalLength = totalLength;
            this.rangeSupported = rangeSupported;
        }
    }

    private static ProbeResult probe(String url) throws IOException {
        HttpURLConnection conn = openGetConnection(url, 8000);
        conn.setRequestProperty("Range", "bytes=0-0");
        conn.setReadTimeout(8000);
        try {
            conn.connect();
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_PARTIAL) {
                long total = parseTotalLengthFromContentRange(conn.getHeaderField("Content-Range"));
                if (total <= 0) total = parseContentLength(conn);
                return new ProbeResult(total, total > 0);
            }
            if (code == HttpURLConnection.HTTP_OK) {
                return new ProbeResult(parseContentLength(conn), false);
            }
            throw new IOException("HTTP " + code);
        } finally {
            conn.disconnect();
        }
    }

    private static boolean tryRangeDownload(String url, File outputFile, long totalLength,
                                            @Nullable Tools.DownloaderFeedback monitor) {
        int workers = (int) Math.max(2, Math.min(MAX_RANGE_WORKERS, totalLength / (8L * 1024L * 1024L) + 1));
        long chunk = totalLength / workers;
        if (chunk < 512 * 1024) return false;
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        AtomicLong progress = new AtomicLong(0);
        AtomicBoolean failed = new AtomicBoolean(false);
        AtomicReference<IOException> firstError = new AtomicReference<>(null);
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(outputFile, "rw");
            raf.setLength(totalLength);
            final FileChannel channel = raf.getChannel();
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < workers; i++) {
                final long start = i * chunk;
                final long endExclusive = (i == workers - 1) ? totalLength : Math.min(totalLength, (i + 1) * chunk);
                futures.add(pool.submit(() -> {
                    IOException last = null;
                    for (int attempt = 0; attempt < 2 && !failed.get(); attempt++) {
                        try {
                            downloadRange(url, channel, start, endExclusive, progress, totalLength, monitor, failed);
                            return null;
                        } catch (IOException e) {
                            last = e;
                        }
                    }
                    if (last != null) {
                        if (firstError.compareAndSet(null, last)) failed.set(true);
                    }
                    return null;
                }));
            }
            pool.shutdown();
            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (Exception e) {
                    failed.set(true);
                    if (firstError.get() == null && e instanceof Exception) {
                        firstError.set(new IOException(e));
                    }
                }
            }
            boolean ok = !failed.get() && progress.get() >= totalLength;
            if (ok) {
                if (monitor != null) {
                    synchronized (monitor) {
                        monitor.updateProgress((int) Math.min(Integer.MAX_VALUE, totalLength),
                                (int) Math.min(Integer.MAX_VALUE, totalLength));
                    }
                }
                return true;
            }
            Log.w("DownloadUtils", "Ranged download incomplete, will fall back: " + firstError.get());
            return false;
        } catch (IOException e) {
            Log.w("DownloadUtils", "Ranged download failed, will fall back", e);
            return false;
        } finally {
            pool.shutdownNow();
            if (raf != null) {
                try {
                    raf.close();
                } catch (IOException ignored) {
                }
            }
            if (failed.get() || progress.get() < totalLength) {
                if (outputFile.exists()) outputFile.delete();
            }
        }
    }

    private static void downloadRange(String url, FileChannel channel, long start, long endExclusive,
                                      AtomicLong progress, long totalLength,
                                      @Nullable Tools.DownloaderFeedback monitor, AtomicBoolean failed) throws IOException {
        HttpURLConnection conn = openGetConnection(url, CONNECT_TIMEOUT);
        conn.setRequestProperty("Range", "bytes=" + start + "-" + (endExclusive - 1));
        conn.setReadTimeout(READ_TIMEOUT);
        conn.connect();
        try {
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_PARTIAL) {
                throw new IOException("Server ignored range request: HTTP " + code);
            }
            byte[] buffer = new byte[65536];
            long position = start;
            try (InputStream in = conn.getInputStream()) {
                // Read exactly the requested range: waiting for EOF can block on keep-alive connections
                // and leave the download stuck at 99% until the read timeout fires.
                while (position < endExclusive) {
                    if (failed.get()) throw new IOException("Cancelled");
                    int want = (int) Math.min(buffer.length, endExclusive - position);
                    int read = in.read(buffer, 0, want);
                    if (read == -1) break;
                    channel.write(ByteBuffer.wrap(buffer, 0, read), position);
                    position += read;
                    long done = progress.addAndGet(read);
                    if (monitor != null) {
                        synchronized (monitor) {
                            monitor.updateProgress((int) Math.min(Integer.MAX_VALUE, done),
                                    (int) Math.min(Integer.MAX_VALUE, totalLength));
                        }
                    }
                }
            }
            if (position != endExclusive) {
                throw new IOException("Short range read: " + position + " != " + endExclusive);
            }
        } finally {
            conn.disconnect();
        }
    }

    private static String pickFastestSource(String[] urls) {
        int count = Math.min(urls.length, 5);
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CompletionService<String> completion = new ExecutorCompletionService<>(pool);
        for (String url : urls) {
            completion.submit(() -> {
                if (probe(url) != null) return url;
                throw new IOException("Unreachable");
            });
        }
        long deadline = System.currentTimeMillis() + 6500;
        try {
            for (int i = 0; i < urls.length; i++) {
                long left = deadline - System.currentTimeMillis();
                if (left <= 0) break;
                Future<String> future = completion.poll(left, TimeUnit.MILLISECONDS);
                if (future == null) break;
                try {
                    String result = future.get();
                    if (result != null) return result;
                } catch (Exception ignored) {
                }
            }
        } catch (InterruptedException ignored) {
        } finally {
            pool.shutdownNow();
        }
        return null;
    }

    private static HttpURLConnection openGetConnection(String url, int timeout) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept-Encoding", "identity");
        conn.setConnectTimeout(timeout);
        conn.setReadTimeout(timeout);
        conn.setDoInput(true);
        conn.setUseCaches(false);
        conn.setInstanceFollowRedirects(true);
        return conn;
    }

    private static long parseContentLength(HttpURLConnection conn) {
        String header = conn.getHeaderField("Content-Length");
        if (header != null) {
            try {
                return Long.parseLong(header.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        long length = conn.getContentLength();
        return length < 0 ? -1 : length;
    }

    private static long parseTotalLengthFromContentRange(String contentRange) {
        if (contentRange == null) return -1;
        int slash = contentRange.lastIndexOf('/');
        if (slash < 0 || slash + 1 >= contentRange.length()) return -1;
        try {
            return Long.parseLong(contentRange.substring(slash + 1).trim());
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    public static <T> T downloadStringCached(String url, String cacheName, ParseCallback<T> parseCallback) throws IOException, ParseException{
        File cacheDestination = new File(Tools.DIR_CACHE, "string_cache/"+cacheName);
        if(cacheDestination.isFile() &&
                cacheDestination.canRead() &&
                System.currentTimeMillis() < (cacheDestination.lastModified() + 86400000)) {
            try {
                String cachedString = Tools.read(new FileInputStream(cacheDestination));
                return parseCallback.process(cachedString);
            }catch(IOException e) {
                Log.i("DownloadUtils", "Failed to read the cached file", e);
            }catch(ParseException e) {
                Log.i("DownloadUtils", "Failed to parse the cached file", e);
            }
        }
        String urlContent = DownloadUtils.downloadString(url);
        // if we download the file and fail parsing it, we will yeet outta there
        // and not cache the unparseable sting. We will return this after trying to save the downloaded
        // string into cache
        T parseResult = parseCallback.process(urlContent);

        boolean tryWriteCache;
        if(cacheDestination.exists()) {
            tryWriteCache = cacheDestination.canWrite();
        } else {
            tryWriteCache = FileUtils.ensureParentDirectorySilently(cacheDestination);
        }

        if(tryWriteCache) try {
            Tools.write(cacheDestination.getAbsolutePath(), urlContent);
        }catch(IOException e) {
            Log.i("DownloadUtils", "Failed to cache the string", e);
        }
        return parseResult;
    }

    private static <T> T downloadFile(Callable<T> downloadFunction) throws IOException{
        try {
            return downloadFunction.call();
        } catch (IOException e){
            throw e;
        }
        catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static boolean verifyFile(File file, String sha1) {
        return file.exists() && Tools.compareSHA1(file, sha1);
    }

    public static <T> T ensureSha1(File outputFile, @Nullable String sha1, Callable<T> downloadFunction) throws IOException {
        // Skip if needed
        if(sha1 == null) {
            // If the file exists and we don't know it's SHA1, don't try to redownload it.
            if(outputFile.exists()) return null;
            else return downloadFile(downloadFunction);
        }

        int attempts = 0;
        boolean fileOkay = verifyFile(outputFile, sha1);
        T result = null;
        while (attempts < 5 && !fileOkay){
            attempts++;
            downloadFile(downloadFunction);
            fileOkay = verifyFile(outputFile, sha1);
        }
        if(!fileOkay) throw new SHA1VerificationException("SHA1 verifcation failed after 5 download attempts");
        return result;
    }

    /**
     * Get the content length for a given URL.
     * @param url the URL to get the length for
     * @return the length in bytes or -1 if not available
     * @throws IOException if an I/O error occurs.
     */
    public static long getContentLength(String url) throws IOException {
        HttpURLConnection urlConnection = openGetConnection(url, TIME_OUT);
        urlConnection.setRequestMethod("HEAD");
        urlConnection.setDoInput(false);
        urlConnection.setDoOutput(false);
        urlConnection.connect();
        int responseCode = urlConnection.getResponseCode();
        if(responseCode >= 200 && responseCode <= 299) return urlConnection.getContentLength();
        return -1;
    }

    public interface ParseCallback<T> {
        T process(String input) throws ParseException;
    }
    public static class ParseException extends Exception {
        public ParseException(Exception e) {
            super(e);
        }
    }

    public static class SHA1VerificationException extends IOException {
        public SHA1VerificationException(String message) {
            super(message);
        }
    }
}
