package com.marwan.shifts;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONObject;

/**
 * One photo of a roster month per hospital (plan 4, CORE-4). A photo lives at filesDir/photos/<hospital>_<yyyy-MM>.jpg,
 * where the month is the period's start. Backup carries the photos in a zip next to shifts.json; restore unpacks them
 * into photos.new and swaps them in only once the roster and the settings are committed (see ExportLayer).
 */
final class RosterPhoto {
    static final int REQ_PICK = 79;
    /**
     * The photo is kept at the size the camera took it: a roster is a table of small print, and a 1600-pixel copy of
     * it could not be read when zoomed. 4096 is the longest side a phone camera writes, so nothing real is lost, and
     * a very large image is still brought down to it rather than held in memory whole.
     */
    static final int MAX_SIDE = 4096;
    static final int JPEG_QUALITY = 92;
    /** A backup entry may now be a full-size photo, so the cap that guards the zip grows with it. */
    static final long JSON_CAP = 8000000L, PHOTO_CAP = 12000000L;
    static final int MAX_PHOTOS = 400;
    /** The name a backup photo must have, both when written and when restored. Nothing else is read from a zip. */
    static final Pattern NAME = Pattern.compile("[0-9]{1,2}_\\d{4}-\\d{2}\\.jpg");
    static final Pattern ENTRY = Pattern.compile("photos/([0-9]{1,2}_\\d{4}-\\d{2}\\.jpg)");

    /**
     * The hospital and month of the photo being picked, in statics so a result can find them again and in the
     * preferences so the result still finds them when the system killed the app while the gallery was open.
     */
    static int pendingHospital = -1;
    static String pendingMonth = null;
    static final String PICK_PREFS = "photo_pick";

    private static void rememberPick(Context c, int hospital, String month) {
        android.content.SharedPreferences.Editor e = c.getSharedPreferences(PICK_PREFS, Context.MODE_PRIVATE).edit();
        if (month == null) e.clear(); else e.putInt("h", hospital).putString("m", month);
        e.apply();
    }

    private RosterPhoto() {}

    // ---------- where things live ----------
    static File photos(Context c) { return new File(c.getFilesDir(), "photos"); }
    static File staging(Context c) { return new File(c.getFilesDir(), "photos.new"); }
    static File old(Context c) { return new File(c.getFilesDir(), "photos.old"); }

    static File file(Context c, int hospital, String month) {
        if (hospital < 0 || hospital > 99 || month == null || !month.matches("\\d{4}-\\d{2}"))
            throw new IllegalArgumentException("photo " + hospital + " " + month);
        return new File(photos(c), hospital + "_" + month + ".jpg");
    }

    /** The photo files a backup carries, in name order, at most MAX_PHOTOS. */
    static File[] list(Context c) {
        File[] fs = photos(c).listFiles();
        if (fs == null) return new File[0];
        List<File> out = new ArrayList<>();
        for (File f : fs) if (f.isFile() && NAME.matcher(f.getName()).matches()) out.add(f);
        // Comparator.comparing is API 24: on Android 5 to 7 it does not exist, so the comparison is written out
        java.util.Collections.sort(out, (x, y) -> x.getName().compareTo(y.getName()));
        return out.size() > MAX_PHOTOS ? out.subList(0, MAX_PHOTOS).toArray(new File[0]) : out.toArray(new File[0]);
    }

    static boolean hasPhotos(Context c) { return list(c).length > 0; }

    /** Removes every photo of one hospital. Called when the hospital is deleted. */
    static void deleteAll(Context c, int hospital) {
        File[] fs = photos(c).listFiles();
        if (fs == null) return;
        String prefix = hospital + "_";
        for (File f : fs) if (f.getName().startsWith(prefix) && f.getName().endsWith(".jpg")) f.delete();
    }

    // ---------- taking a photo ----------
    /**
     * Opens the viewer when a photo exists for this hospital and month, otherwise goes straight to the picker. Call it
     * from the settings lane's hospital row.
     */
    static void open(MainActivity a, int hospital, String month) {
        if (hospital < 0 || hospital > 99 || month == null || !month.matches("\\d{4}-\\d{2}")) return;
        pendingHospital = hospital;
        pendingMonth = month;
        File f = file(a, hospital, month);
        if (f.isFile()) PhotoViewer.show(a, hospital, month, f);
        else pick(a, hospital, month);
    }

    static void pick(MainActivity a, int hospital, String month) {
        // the photo grid is the system's window over the app, not a visit ending: the lock stays down for it
        a.lock.suppressNextPause = true;
        pendingHospital = hospital;
        pendingMonth = month;
        rememberPick(a, hospital, month);
        // Android 13 and up has the system's own photo grid, which shows the pictures rather than a list of files;
        // the document picker stays the fallback for an older phone and for one with no gallery app to answer
        Intent i = null;
        if (Build.VERSION.SDK_INT >= 33) {
            i = new Intent(android.provider.MediaStore.ACTION_PICK_IMAGES).setType("image/*");
            try {
                if (i.resolveActivity(a.getPackageManager()) == null) i = null;
            } catch (Throwable none) { i = null; }
        }
        if (i != null) {
            try { a.startActivityForResult(i, REQ_PICK); return; }
            catch (android.content.ActivityNotFoundException no) { /* fall through to the document picker */ }
        }
        Intent d = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        d.addCategory(Intent.CATEGORY_OPENABLE);
        d.setType("image/*");
        a.startActivityForResult(d, REQ_PICK);
    }

    /** Called from MainActivity.onActivityResult for REQ_PICK. The decode runs off the main thread. */
    static void onPicked(final MainActivity a, int res, Intent data) {
        int h = pendingHospital;
        String m = pendingMonth;
        if (m == null) {
            // the statics are gone: the app was killed while the gallery was open, so the choice comes back from
            // the preferences instead of the photo being dropped without a word
            android.content.SharedPreferences sp = a.getSharedPreferences(PICK_PREFS, Context.MODE_PRIVATE);
            h = sp.getInt("h", -1);
            m = sp.getString("m", null);
        }
        rememberPick(a, -1, null);
        if (res != Activity.RESULT_OK || data == null || data.getData() == null || m == null) return;
        final Uri uri = data.getData();
        final int fh = h;
        final String fm = m;
        // the badge goes from «صورة +» to «صورة ✓» before the viewer opens, so the calendar and the settings show
        // the new photo the moment he comes back to them rather than on the next visit
        a.work(() -> save(a, uri, fh, fm), r -> { a.animNext = false; a.render(); open(a, fh, fm); });
    }

    /** Turns the photo a quarter turn clockwise, in place, atomically: a half-written file is no photo at all. */
    static boolean rotate90(File f) {
        if (f == null || !f.isFile()) return false;
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try {
            Bitmap src = BitmapFactory.decodeFile(f.getPath());
            if (src == null) return false;
            Matrix m = new Matrix();
            m.postRotate(90);
            Bitmap out = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
            if (out != src) src.recycle();
            try (FileOutputStream o = new FileOutputStream(tmp)) {
                if (!out.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, o)) return false;
            }
            out.recycle();
            return tmp.renameTo(f) || (f.delete() && tmp.renameTo(f));
        } catch (Throwable t) {
            return false;
        } finally {
            if (tmp.exists() && !tmp.equals(f)) tmp.delete();
        }
    }

    /**
     * Copies the photo somewhere the file provider can hand out, and opens the share sheet with it.
     * The copy runs off the screen thread: a page photo is a few megabytes and the screen stood still for the whole
     * of the copy before the sheet appeared. The sheet opens in the callback, on the UI thread, through a.chooser(),
     * which also catches the phone that has nothing to take a JPEG.
     */
    static void share(MainActivity a, int hospital, String month, File f) {
        a.work(() -> {
            try {
                File dir = new File(a.getCacheDir(), "export");
                dir.mkdirs();
                File out = new File(dir, "roster-photo-" + hospital + "-" + month + ".jpg");
                try (InputStream in = new java.io.FileInputStream(f); OutputStream os = new FileOutputStream(out)) {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                }
                return out;
            } catch (Throwable t) {
                // the copy failing is said where it was said before, a short toast, not the generic job dialog
                a.runOnUiThread(() -> Toast.makeText(a, Loc.s(R.string.photo_save_failed), Toast.LENGTH_SHORT).show());
                return null;
            }
        }, r -> {
            if (r == null) return;
            File out = (File) r;
            android.net.Uri u = android.net.Uri.parse("content://" + a.getPackageName() + ".files/" + out.getName());
            Intent send = new Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, u)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.chooser(send, R.string.photo_share);
        });
    }

    /**
     * The power-of-two sampling that brings a photo down to {@code maxSide}. The loop halved only while the NEXT
     * step still cleared the bound, so an 8000-wide phone photo cleared it at sample 1 and decoded whole: 8000 by
     * 6000 at four bytes a pixel is about 192MB, which is an OutOfMemoryError on most phones.
     */
    static int sampleFor(int longest, int maxSide) {
        int sample = 1;
        while (longest / sample > maxSide) sample *= 2;
        return sample;
    }

    /** Decodes, scales to MAX_SIDE on the longest side, applies the EXIF rotation and writes a JPEG atomically. */
    static File save(Context c, Uri uri, int hospital, String month) throws IOException {
        ContentResolver cr = c.getContentResolver();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream is = cr.openInputStream(uri)) {
            if (is == null) throw new IOException(Loc.s(R.string.photo_not_image));
            BitmapFactory.decodeStream(is, null, o);
        }
        if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException(Loc.s(R.string.photo_not_image));
        int longest = Math.max(o.outWidth, o.outHeight), sample = sampleFor(longest, MAX_SIDE);
        BitmapFactory.Options d = new BitmapFactory.Options();
        d.inSampleSize = sample;
        Bitmap src;
        try (InputStream is = cr.openInputStream(uri)) {
            src = BitmapFactory.decodeStream(is, null, d);
        }
        if (src == null) throw new IOException(Loc.s(R.string.photo_not_image));
        Matrix m = orientation(orientationOf(c, uri));
        float s = Math.min(1f, (float) MAX_SIDE / Math.max(src.getWidth(), src.getHeight()));
        if (s < 1f) m.postScale(s, s);
        Bitmap bm = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
        if (bm != src) src.recycle();
        File dir = photos(c);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException(Loc.s(R.string.photo_save_failed));
        File f = file(c, hospital, month), tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream os = new FileOutputStream(tmp)) {
            if (!bm.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, os)) throw new IOException(Loc.s(R.string.photo_save_failed));
            os.getFD().sync();
        } finally {
            bm.recycle();
        }
        if (!tmp.renameTo(f)) { tmp.delete(); throw new IOException(Loc.s(R.string.photo_save_failed)); }
        return f;
    }

    /** The EXIF orientation of a picked photo. The InputStream constructor exists from API 24; below that no rotation is applied. */
    static int orientationOf(Context c, Uri uri) {
        if (Build.VERSION.SDK_INT < 24) return ExifInterface.ORIENTATION_NORMAL;
        try (InputStream is = c.getContentResolver().openInputStream(uri)) {
            if (is == null) return ExifInterface.ORIENTATION_NORMAL;
            return new ExifInterface(is).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Exception e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    static Matrix orientation(int o) {
        Matrix m = new Matrix();
        switch (o) {
            case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90); break;
            case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180); break;
            case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270); break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.setScale(-1, 1); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.setScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: m.setRotate(90); m.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: m.setRotate(270); m.postScale(-1, 1); break;
            default: break;
        }
        return m;
    }

    // ---------- backup ----------
    /** Writes shifts.json and every photo as photos/<name> into a zip, streamed. The caller closes the stream. */
    static void writeZip(Context c, OutputStream os, String json) throws IOException {
        ZipOutputStream z = new ZipOutputStream(os);
        z.putNextEntry(new ZipEntry("shifts.json"));
        z.write(json.getBytes("UTF-8"));
        z.closeEntry();
        byte[] buf = new byte[65536];
        for (File f : list(c)) {
            z.putNextEntry(new ZipEntry("photos/" + f.getName()));
            try (InputStream in = new java.io.FileInputStream(f)) {
                int n;
                while ((n = in.read(buf)) != -1) z.write(buf, 0, n);
            }
            z.closeEntry();
        }
        z.finish();
    }

    // ---------- restore ----------
    /**
     * Reads a picked file: a zip (first two bytes "PK") has its photos unpacked into photos.new and its shifts.json
     * returned as the data object; a plain JSON file is read as before. Nothing outside photos.new is written.
     */
    static Object readPicked(Context c, Uri uri) throws Exception {
        InputStream is = c.getContentResolver().openInputStream(uri);
        if (is == null) throw new IOException(Loc.s(R.string.s94));
        try (InputStream in = is) {
            return readStream(c, in);
        }
    }

    static Object readStream(Context c, InputStream raw) throws Exception {
        BufferedInputStream in = new BufferedInputStream(raw);
        in.mark(2);
        int b0 = in.read(), b1 = in.read();
        in.reset();
        try {
            String text = b0 == 'P' && b1 == 'K' ? stageZip(c, in) : readCapped(in, JSON_CAP);
            JSONObject o = new JSONObject(text);
            if (!"shifts-planner".equals(o.optString("app"))) throw new IOException(Loc.s(R.string.s94));
            // the file says which format it is. A newer one is refused rather than half-read: it was written by a
            // version that knows fields this one does not, and reading it as if it did is how data gets lost
            int v = o.optInt("v", 0);
            // a file this build wrote is a file this build reads (reviewer M10): a partial file - one roster, or the
            // shifts without the settings - is stamped with the scope format, and the reader refused anything past 2,
            // so a one-roster backup could not be restored at all. A format this build does not know is still refused
            // rather than half read.
            if (v > BackupScope.FORMAT) throw new IOException(Loc.s(R.string.s94));
            return o.getJSONObject("data");
        } catch (Exception e) {
            discardStaged(c);
            throw e;
        }
    }

    /** Unpacks a zip into photos.new. Only shifts.json and names matching ENTRY are read; every other entry is skipped. */
    static String stageZip(Context c, InputStream in) throws IOException {
        File nw = staging(c);
        deleteTree(nw);
        if (!nw.mkdirs()) throw new IOException(Loc.s(R.string.photo_save_failed));
        String json = null;
        int count = 0;
        try (ZipInputStream z = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                String name = e.getName();
                if (!e.isDirectory()) {
                    if (name.equals("shifts.json")) {
                        json = readCapped(z, JSON_CAP);
                    } else {
                        Matcher m = ENTRY.matcher(name);
                        if (m.matches() && count < MAX_PHOTOS && copyCapped(z, new File(nw, m.group(1)), PHOTO_CAP)) count++;
                    }
                }
                z.closeEntry();
            }
        }
        if (json == null) throw new IOException(Loc.s(R.string.s94));
        // no photos in the zip: nothing is staged, so the photos on the phone are left alone
        if (count == 0) deleteTree(nw);
        return json;
    }

    static String readCapped(InputStream in, long cap) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long tot = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            tot += n;
            if (tot > cap) throw new IOException(Loc.s(R.string.s93));
            bo.write(buf, 0, n);
        }
        return new String(bo.toByteArray(), "UTF-8");
    }

    /** Copies one zip entry to a file. A photo over the cap is skipped (its partial file removed) and reported as false. */
    static boolean copyCapped(InputStream in, File f, long cap) throws IOException {
        long tot = 0;
        byte[] buf = new byte[8192];
        try (FileOutputStream os = new FileOutputStream(f)) {
            int n;
            while ((n = in.read(buf)) != -1) {
                tot += n;
                if (tot > cap) break;
                os.write(buf, 0, n);
            }
        }
        if (tot > cap) { f.delete(); return false; }
        return true;
    }

    /** Removes photos.new. Called when a restore is refused, cancelled or fails. */
    static void discardStaged(Context c) { deleteTree(staging(c)); }

    /** Called once the settings are committed: photos -> photos.old, photos.new -> photos. Does nothing without staged photos. */
    static void swapIn(Context c) throws IOException {
        File nw = staging(c);
        if (!nw.isDirectory()) return;
        File p = photos(c), o = old(c);
        deleteTree(o);
        if (p.exists() && !p.renameTo(o)) throw new IOException(Loc.s(R.string.photo_save_failed));
        if (!nw.renameTo(p)) throw new IOException(Loc.s(R.string.photo_save_failed));
    }

    /**
     * A file that carries one roster keeps the photos of the hospitals outside it: the caller names them, and they are
     * moved into the staging folder before the swap, so the set that lands is the file's own plus every photo it never
     * spoke about.
     */
    static void mergeIn(Context c, java.util.Set<Integer> keep) throws IOException {
        File nw = staging(c);
        if (!nw.isDirectory() || keep.isEmpty()) return;
        File[] have = photos(c).listFiles();
        if (have == null) return;
        for (File f : have) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9]{1,2})_\\d{4}-\\d{2}\\.jpg").matcher(f.getName());
            if (!m.matches()) continue;
            int n = Integer.parseInt(m.group(1));
            int id = ShiftStore.idOf(n < 10 ? (char) ('0' + n) : (char) ('a' + n - 10));
            if (id < 0 || !keep.contains(id)) continue;
            // copied, never moved: the staging tree is thrown away when a restore fails, and a moved photo went with
            // it - the rollback put back a tree that no longer held the hospitals the file never spoke about
            File to = new File(nw, f.getName());
            try (java.io.InputStream in = new java.io.FileInputStream(f)) { copyInto(in, to); }
        }
    }

    /**
     * One file copied into the staging tree, and nothing left of it if the copy does not finish: a half-written jpg
     * that stays behind is a photo the swap would install as a hospital's - a file cut in the middle, on a hospital
     * the backup never spoke about (Gemini, 90).
     */
    static void copyInto(java.io.InputStream in, File to) throws IOException {
        boolean done = false;
        try (java.io.OutputStream out = new java.io.FileOutputStream(to)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
            done = true;
        } finally {
            if (!done) to.delete();
        }
    }

    /** Puts the photos from before a restore back: photos.old becomes photos again, photos.new is removed. */
    static boolean putBack(Context c) {
        File p = photos(c), o = old(c);
        boolean ok = true;
        if (o.isDirectory()) {
            deleteTree(p);
            ok = o.renameTo(p);
        }
        deleteTree(staging(c));
        return ok;
    }

    /** After a restore is complete: the old photos are no longer needed. */
    static void dropOld(Context c) { deleteTree(old(c)); }

    /** At start-up with no journal: a leftover photos.old or photos.new is from a restore that finished or never started. */
    static void tidy(Context c) {
        deleteTree(staging(c));
        deleteTree(old(c));
    }

    static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        f.delete();
    }
}
