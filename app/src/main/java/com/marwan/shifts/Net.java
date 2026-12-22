package com.marwan.shifts;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * The only place the app talks to the network, and it talks twice: the release check and the prayer times.
 * Nothing else here, nothing about him is sent, and every call is bounded so a dead connection cannot hold a
 * screen or a background job open.
 */
final class Net {
    private Net() {}

    static final int TIMEOUT_MS = 8000;

    /** The app asks before it calls, so "مفيش نت" is immediate instead of a timeout. */
    static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            // getActiveNetworkInfo and NetworkInfo are deprecated since API 29; the capability check is the live one
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                android.net.Network n = cm.getActiveNetwork();
                if (n == null) return false;
                android.net.NetworkCapabilities cap = cm.getNetworkCapabilities(n);
                return cap != null && cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Throwable t) { return false; }
    }

    /** The body as text, or null when the call failed for any reason. No retries: the next scheduled check is the retry. */
    static String get(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("User-Agent", "Shiftaty/" + BuildConfig.VERSION_NAME);
            int code = c.getResponseCode();
            if (code < 200 || code > 299) return null;
            return read(c.getInputStream());
        } catch (Throwable t) {
            return null;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Throwable ignored) {}
        }
    }

    /**
     * Writes the body straight to a file, which is what a 0.8 MB APK needs. Returns the number of bytes written,
     * or -1 when it failed; a short file is deleted so a half download is never handed to the installer.
     */
    static long download(String url, File out) { return download(url, out, null); }

    /** How much of the file is down so far: the counter on the update question reads this. */
    interface Progress { void on(long done, long len); }

    static long download(String url, File out, Progress cb) {
        HttpURLConnection c = null;
        FileOutputStream o = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "Shiftaty/" + BuildConfig.VERSION_NAME);
            int code = c.getResponseCode();
            if (code < 200 || code > 299) return -1;
            InputStream in = c.getInputStream();
            o = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            long len = c.getContentLength();
            long done = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                o.write(buf, 0, n);
                done += n;
                if (cb != null) try { cb.on(done, len); } catch (Throwable ignored) {}
            }
            o.flush();
            // a body shorter than the length it announced is a broken file, not a small one: a half APK that reached
            // the installer would fail there with a message that says nothing about the network
            if (len > 0 && done != len) {
                try { out.delete(); } catch (Throwable ignored) {}
                return -1;
            }
            return done;
        } catch (Throwable t) {
            try { if (out != null) out.delete(); } catch (Throwable ignored) {}
            return -1;
        } finally {
            if (o != null) try { o.close(); } catch (Throwable ignored) {}
            if (c != null) try { c.disconnect(); } catch (Throwable ignored) {}
        }
    }

    static String read(InputStream in) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toString("UTF-8");
    }
}
