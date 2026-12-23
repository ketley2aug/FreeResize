package com.freesize.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.OutputStream;

/** Saves the in-memory input log to Downloads and optionally shares it. Nothing is sent anywhere automatically. */
final class LogExport {
    static void save(Activity a, boolean share) {
        String header = "FreeSize input log\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL
                + ", Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\nApp: 2.0.0-beta.1\n";
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, "freesize-input-log-" + System.currentTimeMillis() / 1000 + ".txt");
            v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
            v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            OutputStream out = a.getContentResolver().openOutputStream(uri);
            out.write(Diag.export(header).getBytes("UTF-8"));
            out.close();
            Toast.makeText(a, "Saved to Downloads", Toast.LENGTH_LONG).show();
            if (share) {
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    a.startActivity(Intent.createChooser(send, "Share log"));
                } catch (ActivityNotFoundException ignored) { }
            }
        } catch (Exception e) {
            Toast.makeText(a, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
