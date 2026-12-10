package kr.jijanggo.callcard;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class ImageProvider extends ContentProvider {
    public static final Uri URI = Uri.parse("content://kr.jijanggo.callcard.image/card.jpg");

    public static File file(Context c) { return new File(c.getFilesDir(), "card.jpg"); }

    public static void ensure(Context c) {
        File f = file(c);
        if (f.exists() && f.length() > 0) return;
        try (InputStream in = c.getAssets().open("card.jpg")) { copy(in, f); } catch (Exception ignored) { }
    }

    public static void resetDefault(Context c) {
        try (InputStream in = c.getAssets().open("card.jpg")) { copy(in, file(c)); } catch (Exception ignored) { }
    }

    public static boolean setFrom(Context c, Uri src) {
        try (InputStream in = c.getContentResolver().openInputStream(src)) {
            if (in == null) return false;
            copy(in, file(c));
            return true;
        } catch (Exception e) { return false; }
    }

    static void copy(InputStream in, File f) throws java.io.IOException {
        try (OutputStream out = new FileOutputStream(f)) {
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        ensure(getContext());
        return ParcelFileDescriptor.open(file(getContext()), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) { return "image/jpeg"; }

    @Override
    public Cursor query(Uri uri, String[] proj, String sel, String[] args, String sort) {
        File f = file(getContext());
        MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        c.addRow(new Object[]{"card.jpg", f.length()});
        return c;
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
