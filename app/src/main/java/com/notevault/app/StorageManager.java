package com.notevault.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class StorageManager {

    private static final String PREFS = "notevault_prefs";
    private static final String KEY_USE_SD = "use_sd";
    private static final String KEY_CUSTOM_PATH = "custom_path";
    private static final String KEY_DARK_THEME = "dark_theme";
    private static final String KEY_NOTE_TEXT_SIZE = "note_text_size";

    private final Context ctx;

    public StorageManager(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        // Ensure active directory and auto-migrate legacy files on startup
        migrateLegacyNotesIfNeeded();
    }

    private SharedPreferences prefs() {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isDarkTheme() {
        return prefs().getBoolean(KEY_DARK_THEME, true);
    }

    public void setDarkTheme(boolean v) {
        prefs().edit().putBoolean(KEY_DARK_THEME, v).commit();
    }

    public int getNoteTextSize() {
        int sz = prefs().getInt(KEY_NOTE_TEXT_SIZE, 14);
        if (sz != 14 && sz != 16 && sz != 18 && sz != 20) return 14;
        return sz;
    }

    public void setNoteTextSize(int sp) {
        if (sp != 14 && sp != 16 && sp != 18 && sp != 20) sp = 14;
        prefs().edit().putInt(KEY_NOTE_TEXT_SIZE, sp).commit();
    }

    public boolean isUseSd() {
        return prefs().getBoolean(KEY_USE_SD, false);
    }

    public void setUseSd(boolean v) {
        File prevDir = notesDir();
        prefs().edit().putBoolean(KEY_USE_SD, v).commit();
        File nextDir = notesDir();
        mergeNotesBetweenDirs(prevDir, nextDir);
    }

    public String getCustomPath() {
        return prefs().getString(KEY_CUSTOM_PATH, "");
    }

    public void setCustomPath(String path) {
        File prevDir = notesDir();
        prefs().edit().putString(KEY_CUSTOM_PATH, path).commit();
        File nextDir = notesDir();
        mergeNotesBetweenDirs(prevDir, nextDir);
    }

    /**
     * Returns the active NoteVault folder.
     * Automatically creates the folder if it does not exist.
     * 
     * 1. If custom path is set -> creates custom/NoteVault
     * 2. If Use SD Card is ON  -> creates SD_CARD/NoteVault (e.g. /storage/sdcard1/NoteVault)
     * 3. If Use SD Card is OFF -> creates Phone_Storage/NoteVault (e.g. /sdcard/NoteVault)
     */
    public File notesDir() {
        File targetDir = null;

        // 1. Custom path override
        String custom = getCustomPath();
        if (custom != null && !custom.trim().isEmpty()) {
            File base = new File(custom.trim());
            File f = base.getName().equalsIgnoreCase("NoteVault") ? base : new File(base, "NoteVault");
            if (tryMkdir(f)) {
                targetDir = f;
            }
        }

        // 2. MicroSD card (when toggle is ON)
        if (targetDir == null && isUseSd()) {
            File sd = findSdCard();
            if (sd != null) {
                File f = new File(sd, "NoteVault");
                if (tryMkdir(f)) {
                    targetDir = f;
                }
            }
        }

        // 3. Phone internal storage (when toggle is OFF, or if SD card is missing/unwritable)
        if (targetDir == null) {
            File phoneRoot = getPhoneStorageRoot();
            File f = new File(phoneRoot, "NoteVault");
            if (tryMkdir(f)) {
                targetDir = f;
            }
        }

        // 4. Ultimate fallback: private internal app files
        if (targetDir == null) {
            File internal = new File(ctx.getFilesDir(), "NoteVault");
            tryMkdir(internal);
            targetDir = internal;
        }

        return targetDir;
    }

    public File noteFile(String id) {
        return new File(notesDir(), id + ".json");
    }

    public File audioFile(String id) {
        return new File(notesDir(), id + ".3gp");
    }

    public String storageDescription() {
        File dir = notesDir();
        if (isUseSd()) {
            File sd = findSdCard();
            if (sd != null && dir.getAbsolutePath().startsWith(sd.getAbsolutePath())) {
                return "[microSD] " + dir.getAbsolutePath();
            }
            return "[SD missing -> phone] " + dir.getAbsolutePath();
        }
        return "[phone] " + dir.getAbsolutePath();
    }

    /**
     * Root directory for the phone's user-accessible internal storage.
     * Typically /sdcard or /storage/sdcard0 on BlackBerry 10.
     */
    public File getPhoneStorageRoot() {
        // 1. Standard primary shared storage (visible in BlackBerry File Manager under Device)
        try {
            File ext = Environment.getExternalStorageDirectory();
            if (ext != null && ext.exists() && ext.canWrite()) {
                return ext;
            }
        } catch (Exception e) {}

        // 2. Fallback to external files dir (Android/data/...)
        try {
            File extFiles = ctx.getExternalFilesDir(null);
            if (extFiles != null && extFiles.exists() && extFiles.canWrite()) {
                return extFiles;
            }
        } catch (Exception e) {}

        // 3. Fallback to private internal files
        return ctx.getFilesDir();
    }

    /**
     * Detects external removable MicroSD card on BlackBerry 10 and Android devices.
     */
    public File findSdCard() {
        String[] candidates = {
            "/accounts/1000/removable/sdcard",
            "/removable/sdcard",
            System.getenv("SECONDARY_STORAGE"),
            "/storage/sdcard1",
            "/removable_sdcard",
            "/mnt/sdcard1",
            "/mnt/extSdCard",
            "/mnt/extsd",
            "/storage/extSdCard"
        };

        for (String path : candidates) {
            if (path == null || path.trim().isEmpty()) continue;
            try {
                File f = new File(path.trim());
                if (f.exists() && f.isDirectory() && f.canWrite()) {
                    return f;
                }
            } catch (Exception e) {}
        }

        // Check getExternalFilesDirs on Android 4.4+ if available
        if (android.os.Build.VERSION.SDK_INT >= 19) {
            try {
                File[] dirs = ctx.getExternalFilesDirs(null);
                if (dirs != null && dirs.length >= 2 && dirs[1] != null && dirs[1].exists()) {
                    File cur = dirs[1];
                    for (int i = 0; i < 4 && cur != null; i++) {
                        cur = cur.getParentFile();
                    }
                    if (cur != null && cur.exists() && cur.canWrite()) {
                        return cur;
                    }
                }
            } catch (Exception e) {}
        }

        return null;
    }

    private boolean tryMkdir(File f) {
        if (f == null) return false;
        try {
            if (f.exists()) return f.isDirectory() && f.canWrite();
            return f.mkdirs();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Automatically merges missing or newer notes from all known NoteVault folders
     * (phone storage, SD card, Android/data, internal files) into the active folder
     * so notes are never lost across updates or storage toggles.
     */
    public void migrateLegacyNotesIfNeeded() {
        try {
            File currentDir = notesDir();
            if (currentDir == null || !currentDir.exists()) return;

            File sdRoot = findSdCard();
            File[] candidateDirs = new File[] {
                new File(getPhoneStorageRoot(), "NoteVault"),
                sdRoot != null ? new File(sdRoot, "NoteVault") : null,
                new File(ctx.getExternalFilesDir(null), "NoteVault"),
                new File(ctx.getFilesDir(), "NoteVault")
            };

            for (File oldDir : candidateDirs) {
                mergeNotesBetweenDirs(oldDir, currentDir);
            }
        } catch (Exception e) {
            // Fail silently during background migration check
        }
    }

    public void mergeNotesBetweenDirs(File fromDir, File toDir) {
        if (fromDir == null || toDir == null || !fromDir.exists() || !toDir.exists()) return;
        if (fromDir.getAbsolutePath().equals(toDir.getAbsolutePath())) return;
        File[] files = fromDir.listFiles();
        if (files == null) return;

        for (File src : files) {
            if (!src.isFile()) continue;
            String name = src.getName();
            if (name.endsWith(".json")) {
                File dest = new File(toDir, name);
                if (!dest.exists() || readUpdatedAt(src) > readUpdatedAt(dest)) {
                    copyFile(src, dest);
                }
            } else if (name.endsWith(".3gp")) {
                File dest = new File(toDir, name);
                if (!dest.exists()) {
                    copyFile(src, dest);
                }
            }
        }
    }

    private long readUpdatedAt(File jsonFile) {
        java.io.BufferedReader br = null;
        try {
            br = new java.io.BufferedReader(new java.io.FileReader(jsonFile));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            org.json.JSONObject obj = new org.json.JSONObject(sb.toString());
            return obj.optLong("updatedAt", jsonFile.lastModified());
        } catch (Exception e) {
            return jsonFile.lastModified();
        } finally {
            try { if (br != null) br.close(); } catch (Exception ignored) {}
        }
    }

    public static void copyFile(File src, File dest) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(src);
            out = new FileOutputStream(dest);
            byte[] buf = new byte[4096];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        } catch (Exception e) {
            // Ignore
        } finally {
            try { if (in != null) in.close(); } catch (Exception e) {}
            try { if (out != null) out.close(); } catch (Exception e) {}
        }
    }
}
