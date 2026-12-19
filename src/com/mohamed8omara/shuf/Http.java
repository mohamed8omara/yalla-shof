package com.mohamed8omara.shuf;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

public final class Http {
    public static final String UA = "ShufXtream/0.0.1 (Android)";

    public static class Result {
        public final String body;
        public final String url;
        public Result(String body, String url) { this.body = body; this.url = url; }
    }

    public static String swapScheme(String url) {
        if (url == null) return null;
        if (url.startsWith("https://")) return "http://" + url.substring(8);
        if (url.startsWith("http://")) return "https://" + url.substring(7);
        return null;
    }

    private static boolean looksTls(IOException e) {
        String m = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        return m.contains("tls") || m.contains("ssl") || m.contains("certificate")
                || m.contains("trust anchor") || m.contains("handshake")
                || e instanceof javax.net.ssl.SSLException
                || e.getCause() instanceof javax.net.ssl.SSLException;
    }

    /** Tries the URL as given; on a TLS/SSL failure retries once with the other scheme. */
    public static Result getAuto(String url, String referer) throws IOException {
        try {
            return new Result(get(url, referer), url);
        } catch (IOException e) {
            String alt = swapScheme(url);
            if (alt == null || !looksTls(e)) throw e;
            String body = get(alt, referer);
            return new Result(body, alt);
        }
    }
    private static final int MAX_BYTES = 200 * 1024 * 1024;

    /** Raw bytes for formats that are not text (XMLTV guides come gzipped). */
    public static byte[] getBytes(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(20000);
            c.setReadTimeout(60000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "gzip");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            String encoding = c.getContentEncoding();
            boolean gzip = encoding != null && encoding.toLowerCase(java.util.Locale.ROOT).contains("gzip");
            try (InputStream raw = c.getInputStream();
                 InputStream in = gzip ? new GZIPInputStream(raw) : raw) {
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                long total = 0;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > MAX_BYTES) throw new IOException("body over 200MB");
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        } finally {
            c.disconnect();
        }
    }

    public static String get(String url) throws IOException {
        return get(url, null);
    }

    public static String getAuth(String url, String token) throws IOException {
        return read(url, null, token);
    }

    public static String get(String url, String referer) throws IOException {
        return read(url, referer, null);
    }

    private static String read(String url, String referer, String token) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(20000);
            c.setReadTimeout(45000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "gzip");
            if (referer != null) c.setRequestProperty("Referer", referer);
            if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            if (code == 206) throw new IOException("incomplete or invalid JSON (0 chars)");
            String encoding = c.getContentEncoding();
            boolean gzip = encoding != null && encoding.toLowerCase(java.util.Locale.ROOT).contains("gzip");
            try (InputStream raw = c.getInputStream();
                 InputStream in = gzip ? new GZIPInputStream(raw) : raw;
                 java.io.Reader reader = new java.io.InputStreamReader(new java.io.FilterInputStream(in) {
                     long count;
                     private void account(int n) throws IOException {
                         if (n > 0 && (count += n) > MAX_BYTES) throw new IOException("body over 200MB");
                     }
                     @Override public int read() throws IOException {
                         int x = super.read(); account(x < 0 ? 0 : 1); return x;
                     }
                     @Override public int read(byte[] b, int off, int len) throws IOException {
                         int n = super.read(b, off, len); account(n); return n;
                     }
                 }, StandardCharsets.UTF_8)) {
                StringBuilder text = new StringBuilder();
                char[] buf = new char[16384];
                int n;
                while ((n = reader.read(buf)) != -1) text.append(buf, 0, n);
                return text.toString();
            } catch (OutOfMemoryError e) {
                throw new IOException("reply too large for device memory");
            }
        } finally { c.disconnect(); }
    }
}
