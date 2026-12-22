package org.lionsshare.trident.demo5;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

// Only two public share cards may be opened, with a temporary Android URI grant.
public final class Cards extends ContentProvider {
    public boolean onCreate() { return true; }
    private File card(Uri uri) {
        String path = uri.getPath();
        if (!"/crossing.png".equals(path) && !"/voyage.png".equals(path))
            throw new IllegalArgumentException("Unknown card");
        return new File(getContext().getCacheDir(), path.substring(1));
    }
    public String getType(Uri uri) { card(uri); return "image/png"; }
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(card(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri uri, String[] cols, String where, String[] args, String order) {
        File file = card(uri);
        if (cols == null) cols = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(cols);
        MatrixCursor.RowBuilder row = cursor.newRow();
        for (String col: cols) {
            if (OpenableColumns.DISPLAY_NAME.equals(col)) row.add(file.getName());
            else if (OpenableColumns.SIZE.equals(col)) row.add(file.length());
            else row.add(null);
        }
        return cursor;
    }
    public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
    public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
