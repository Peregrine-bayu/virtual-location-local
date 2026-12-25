package com.hopefactory2021.fakegpslocation;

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

public final class UpdateFileProvider extends ContentProvider {
    static final String AUTHORITY = "com.hopefactory2021.fakegpslocation.updates";
    static final Uri APK_URI = Uri.parse("content://" + AUTHORITY + "/update.apk");
    static final String APK_NAME = "update.apk";

    static File updateDirectory(Context context) {
        return new File(context.getFilesDir(), "updates");
    }

    static File updateFile(Context context) {
        return new File(updateDirectory(context), APK_NAME);
    }

    static File temporaryFile(Context context) {
        return new File(updateDirectory(context), APK_NAME + ".download");
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return isApkUri(uri) ? "application/vnd.android.package-archive" : null;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
            String[] selectionArgs, String sortOrder) {
        if (!isApkUri(uri) || getContext() == null) {
            return null;
        }
        File file = updateFile(getContext());
        String[] columns = projection == null
                ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}
                : projection;
        MatrixCursor cursor = new MatrixCursor(columns, 1);
        Object[] row = new Object[columns.length];
        for (int index = 0; index < columns.length; index += 1) {
            if (OpenableColumns.DISPLAY_NAME.equals(columns[index])) {
                row[index] = APK_NAME;
            } else if (OpenableColumns.SIZE.equals(columns[index])) {
                row[index] = file.exists() ? file.length() : 0L;
            } else {
                row[index] = null;
            }
        }
        cursor.addRow(row);
        cursor.setNotificationUri(getContext().getContentResolver(), uri);
        return cursor;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!isApkUri(uri) || !"r".equals(mode) || getContext() == null) {
            throw new FileNotFoundException("Unsupported update URI or mode");
        }
        try {
            File directory = updateDirectory(getContext()).getCanonicalFile();
            File file = updateFile(getContext()).getCanonicalFile();
            String prefix = directory.getPath() + File.separator;
            if (!file.getPath().startsWith(prefix) || !file.isFile()) {
                throw new FileNotFoundException("Update package is unavailable");
            }
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (FileNotFoundException error) {
            throw error;
        } catch (Exception error) {
            throw new FileNotFoundException(error.getMessage());
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    private static boolean isApkUri(Uri uri) {
        return uri != null && AUTHORITY.equals(uri.getAuthority())
                && APK_NAME.equals(uri.getLastPathSegment());
    }
}
