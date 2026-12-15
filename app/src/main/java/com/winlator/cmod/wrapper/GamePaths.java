package com.winlator.cmod.wrapper;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.Settings;

import java.io.File;
import java.util.Locale;

public final class GamePaths {

    private GamePaths() {
    }

    public static File resolveTreeUri(Uri uri) {
        if (uri == null) return null;
        try {
            String documentId = DocumentsContract.getTreeDocumentId(uri);
            if (documentId == null) return null;
            int separator = documentId.indexOf(':');
            if (separator < 0) return null;

            String volume = documentId.substring(0, separator);
            String relative = documentId.substring(separator + 1);
            if (volume.equalsIgnoreCase("home")) return null;

            File base;
            if (volume.equalsIgnoreCase("primary")) {
                base = Environment.getExternalStorageDirectory();
            } else {
                base = new File("/storage", volume);
            }
            if (!base.isDirectory()) return null;
            return relative.isEmpty() ? base : new File(base, relative);
        } catch (Throwable error) {
            return null;
        }
    }

    public static File findExecutable(File root) {
        if (root == null || !root.isDirectory()) return null;
        File direct = findChild(root, "Yakuza0.exe");
        if (direct != null && direct.isFile()) return direct;
        File media = findChild(root, "media");
        if (media != null && media.isDirectory()) {
            File nested = findChild(media, "Yakuza0.exe");
            if (nested != null && nested.isFile()) return nested;
        }
        return null;
    }

    public static String relativeWinePath(File root, File executable) {
        try {
            String relative = root.toURI().relativize(executable.toURI()).getPath();
            if (!relative.isEmpty()) return relative.replace('/', '\\');
        } catch (Throwable ignored) {
        }
        return executable.getName();
    }

    public static String displayPath(File file) {
        if (file == null) return "";
        String path = file.getAbsolutePath();
        String external = Environment.getExternalStorageDirectory().getAbsolutePath();
        if (path.equals(external)) return "Internal storage";
        if (path.startsWith(external + File.separator)) {
            return "Internal storage" + path.substring(external.length());
        }
        return path;
    }

    public static boolean hasAllFilesAccess() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager();
    }

    public static void requestAllFilesAccess(Activity activity) {
        try {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
        } catch (Throwable error) {
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            } catch (Throwable ignored) {
            }
        }
    }

    public static String extension(File file) {
        String name = file.getName().toLowerCase(Locale.ENGLISH);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1);
    }

    private static File findChild(File directory, String name) {
        File[] children = directory.listFiles();
        if (children == null) return null;
        for (File child : children) {
            if (child.getName().equalsIgnoreCase(name)) return child;
        }
        return null;
    }
}
