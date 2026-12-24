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
    File f(Uri u) { String n = u.getLastPathSegment(); return new File(new File(getContext().getCacheDir(), "export"), new File(n == null ? "" : n).getName()); }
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
    @Override public String getType(Uri u) { String n = u.getLastPathSegment(); if (n == null) n = ""; return n.endsWith(".apk") ? "application/vnd.android.package-archive" : n.endsWith(".pdf") ? "application/pdf" : n.endsWith(".json") ? "application/json" : n.endsWith(".ics") ? "text/calendar" : n.endsWith(".zip") ? "application/zip" : "image/png"; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
