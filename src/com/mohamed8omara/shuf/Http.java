package com.mohamed8omara.shuf;

import java.io.ByteArrayOutputStream;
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

    public static String get(String url) throws IOException {
        return get(url, null);
    }

    public static String getAuth(String url, String token) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(45000);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept-Encoding", "gzip");
        c.setRequestProperty("Authorization", "Bearer " + token);
        c.setInstanceFollowRedirects(true);
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (in == null) { c.disconnect(); throw new IOException("HTTP " + code); }
        String enc = c.getContentEncoding();
        if (enc != null && enc.toLowerCase().contains("gzip")) in = new GZIPInputStream(in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n; int total = 0;
        while ((n = in.read(buf)) > 0) { total += n; if (total > MAX_BYTES) throw new IOException("body over 200MB"); bos.write(buf, 0, n); }
        in.close(); c.disconnect();
        return new String(bos.toByteArray(), "UTF-8");
    }

    public static String get(String url, String referer) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(45000);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept-Encoding", "gzip");
        if (referer != null) c.setRequestProperty("Referer", referer);
        c.setInstanceFollowRedirects(true);
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (in == null) {
            c.disconnect();
            throw new IOException("HTTP " + code);
        }
        String enc = c.getContentEncoding();
        if (enc != null && enc.toLowerCase().contains("gzip")) in = new GZIPInputStream(in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        int total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > MAX_BYTES) throw new IOException("body over 200MB");
            bos.write(buf, 0, n);
        }
        try { in.close(); } catch (Exception ignored) { }
        c.disconnect();
        if (code >= 400) throw new IOException("HTTP " + code);
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}
