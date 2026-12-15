package com.winlator.cmod.wrapper;

import android.app.AlertDialog;
import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class StorageBrowser {
    public interface Listener {
        void onSelected(File directory);
    }

    private StorageBrowser() {
    }

    public static void show(Context context, File start, Listener listener) {
        File directory = start;
        if (directory == null || !directory.isDirectory()) directory = new File("/storage");
        showDirectory(context, directory, listener);
    }

    private static void showDirectory(Context context, File directory, Listener listener) {
        File[] listed = directory.listFiles(File::isDirectory);
        List<File> children = new ArrayList<>();
        if (listed != null) {
            for (File child : listed) {
                if (child.canRead()) children.add(child);
            }
        }
        children.sort(Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));

        File parent = directory.getParentFile();
        List<String> labels = new ArrayList<>();
        if (parent != null) labels.add("..");
        for (File child : children) labels.add(child.getName());

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(GamePaths.displayPath(directory));
        builder.setItems(labels.toArray(new String[0]), (dialog, which) -> {
            if (parent != null && which == 0) {
                showDirectory(context, parent, listener);
            } else {
                int index = parent != null ? which - 1 : which;
                showDirectory(context, children.get(index), listener);
            }
        });
        builder.setPositiveButton("Use this folder", (dialog, which) -> listener.onSelected(directory));
        builder.setNegativeButton("Cancel", null);
        if (parent != null) {
            builder.setNeutralButton("Up", (dialog, which) -> showDirectory(context, parent, listener));
        }
        builder.show();
    }
}
