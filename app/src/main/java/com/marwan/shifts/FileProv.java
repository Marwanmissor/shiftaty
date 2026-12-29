package com.marwan.shifts;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

public class FileProv extends ContentProvider {
    /**
     * The file a uri names, looked for in the app's own folders first and then in the cache the share path still
     * writes to. The installer, the share sheet and the export all hand out a uri by name, so one provider serves
     * all of them and a file that moved from the cache to the app's folder did not break a single caller.
     */
    File f(Uri u) {
        android.content.Context c = getContext();
        String n = u.getLastPathSegment();
        String name = new File(n == null ? "" : n).getName();
        File[] dirs = {Store.update(c), Store.backup(c), Store.quran(c), new File(c.getCacheDir(), "export")};
        for (File d : dirs) {
            File x = new File(d, name);
            if (x.isFile()) return x;
        }
        return new File(Store.update(c), name);
    }
    @Override public boolean onCreate() { return true; }
    @Override public ParcelFileDescriptor openFile(Uri u, String m) throws FileNotFoundException {
        return ParcelFileDescriptor.open(f(u), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    /**
     * The columns the caller asked for, in the order it asked for them: a caller that projects SIZE alone reads the
     * first column as a number, and this answered with the name first, so it read the name as a size and failed (the
     * fourth review, item 7). No projection is the two columns the contract names.
     */
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        File x = f(u);
        String[] cols = p == null || p.length == 0
                ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : p;
        MatrixCursor c = new MatrixCursor(cols);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            String col = cols[i];
            if (OpenableColumns.SIZE.equals(col)) row[i] = x.length();
            else if (OpenableColumns.DISPLAY_NAME.equals(col)) row[i] = x.getName();
            else row[i] = null;
        }
        c.addRow(row);
        return c;
    }
    /**
     * The type of the file this uri names. A page photo is a JPEG and used to be answered as image/png, which is what
     * the share sheet's receiver reads before it decides how to open the file; anything this app does not write keeps
     * the old answer rather than a made-up one.
     */
    @Override public String getType(Uri u) {
        String n = u.getLastPathSegment();
        if (n == null) n = "";
        n = n.toLowerCase(java.util.Locale.US);
        if (n.endsWith(".apk")) return "application/vnd.android.package-archive";
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".ics")) return "text/calendar";
        if (n.endsWith(".zip")) return "application/zip";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".png")) return "image/png";
        return "image/png";
    }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
