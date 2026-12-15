package com.winlator.cmod.wrapper;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.winlator.cmod.core.FileUtils;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class AutoDriverInstaller {
    public static final String DRIVER_ID = "banners-aio-turnip";
    public static final String ASSET_PATH = "drivers/banners-aio-turnip.zip";

    private static final String TAG = "AutoDriverInstaller";
    private static final String PREFS = "yakuza0_driver";
    private static final String KEY_DRIVER_ID = "installed_driver_id";
    private static final String KEY_DRIVER_NAME = "installed_driver_name";

    private AutoDriverInstaller() {
    }

    public static File driverContentDir(Context context) {
        return new File(context.getFilesDir(), "imagefs/contents/adrenotools");
    }

    public static String ensureInstalled(Context context) {
        File contentDir = driverContentDir(context);
        if (!contentDir.isDirectory() && !contentDir.mkdirs()) return failed(context);

        File target = new File(contentDir, DRIVER_ID);
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (isValidDriver(target)) {
            preferences.edit()
                    .putString(KEY_DRIVER_ID, DRIVER_ID)
                    .putString(KEY_DRIVER_NAME, readDriverName(target))
                    .apply();
            return DRIVER_ID;
        }

        File staging = new File(contentDir, DRIVER_ID + ".staging");
        FileUtils.delete(staging);
        if (!staging.mkdirs()) return failed(context);

        try (InputStream stream = context.getAssets().open(ASSET_PATH)) {
            if (!extract(stream, staging) || !isValidDriver(staging)) {
                FileUtils.delete(staging);
                return failed(context);
            }
            FileUtils.delete(target);
            if (!staging.renameTo(target)) {
                FileUtils.delete(staging);
                return failed(context);
            }
            preferences.edit()
                    .putString(KEY_DRIVER_ID, DRIVER_ID)
                    .putString(KEY_DRIVER_NAME, readDriverName(target))
                    .apply();
            Log.d(TAG, "Installed bundled Turnip driver at " + target.getAbsolutePath());
            return DRIVER_ID;
        } catch (IOException error) {
            Log.w(TAG, "Bundled driver asset could not be read", error);
            FileUtils.delete(staging);
            return failed(context);
        }
    }

    public static String installedDriverId(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_DRIVER_ID, "");
    }

    public static String installedDriverName(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (DRIVER_ID.equals(preferences.getString(KEY_DRIVER_ID, ""))) {
            return preferences.getString(KEY_DRIVER_NAME, "");
        }
        return "";
    }

    private static boolean extract(InputStream stream, File destination) {
        try (ZipInputStream zip = new ZipInputStream(stream)) {
            ZipEntry entry = zip.getNextEntry();
            while (entry != null) {
                if (!entry.isDirectory()) {
                    String name = entry.getName();
                    if (name.contains("..") || name.startsWith("/")) return false;
                    File output = new File(destination, name);
                    File parent = output.getParentFile();
                    if (parent != null && !parent.isDirectory() && !parent.mkdirs()) return false;
                    try (FileOutputStream out = new FileOutputStream(output)) {
                        byte[] buffer = new byte[65536];
                        int read;
                        while ((read = zip.read(buffer)) > 0) out.write(buffer, 0, read);
                    }
                }
                entry = zip.getNextEntry();
            }
            return true;
        } catch (IOException error) {
            Log.w(TAG, "Driver archive extraction failed", error);
            return false;
        }
    }

    private static boolean isValidDriver(File directory) {
        if (!directory.isDirectory()) return false;
        File meta = new File(directory, "meta.json");
        if (!meta.isFile()) return false;
        try {
            JSONObject json = new JSONObject(FileUtils.readString(meta));
            String libraryName = json.optString("libraryName", "");
            if (libraryName.isEmpty()) return false;
            return new File(directory, libraryName).isFile();
        } catch (Exception error) {
            return false;
        }
    }

    private static String readDriverName(File directory) {
        try {
            JSONObject json = new JSONObject(FileUtils.readString(new File(directory, "meta.json")));
            return json.optString("name", "");
        } catch (Exception error) {
            return "";
        }
    }

    private static String failed(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove(KEY_DRIVER_ID)
                .remove(KEY_DRIVER_NAME)
                .apply();
        return "";
    }
}
