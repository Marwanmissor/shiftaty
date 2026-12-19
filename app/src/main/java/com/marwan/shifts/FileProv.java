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
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        File x = f(u);
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        c.addRow(new Object[]{x.getName(), x.length()});
        return c;
    }
    @Override public String getType(Uri u) { String n = u.getLastPathSegment(); if (n == null) n = ""; return n.endsWith(".apk") ? "application/vnd.android.package-archive" : n.endsWith(".pdf") ? "application/pdf" : n.endsWith(".json") ? "application/json" : n.endsWith(".ics") ? "text/calendar" : n.endsWith(".zip") ? "application/zip" : "image/png"; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
