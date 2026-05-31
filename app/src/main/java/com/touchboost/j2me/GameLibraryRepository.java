package com.touchboost.j2me;

import android.content.Context;
import android.net.Uri;

import com.touchboost.core.J2mePackage;
import com.touchboost.core.J2mePackageDraft;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class GameLibraryRepository {
    private static final String LIBRARY_FILE = "game-library.json";
    private static final int SCHEMA_VERSION = 1;

    private final Context context;

    public GameLibraryRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<GameLibraryEntry> load() throws IOException {
        File file = libraryFile();
        if (!file.exists()) {
            return new ArrayList<>();
        }

        try {
            JSONObject root = new JSONObject(readUtf8(file));
            JSONArray games = root.optJSONArray("games");
            List<GameLibraryEntry> entries = new ArrayList<>();
            if (games == null) {
                return entries;
            }
            for (int i = 0; i < games.length(); i++) {
                entries.add(fromJson(games.getJSONObject(i)));
            }
            return entries;
        } catch (JSONException e) {
            backupCorruptLibrary(file);
            save(new ArrayList<GameLibraryEntry>());
            return new ArrayList<>();
        }
    }

    public boolean contains(String id) throws IOException {
        for (GameLibraryEntry entry : load()) {
            if (entry.j2mePackage.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    public GameLibraryEntry importGame(
            J2mePackageDraft draft,
            Uri jarUri,
            Uri jadUri
    ) throws IOException {
        if (contains(draft.id)) {
            return findById(draft.id);
        }

        File gameDir = new File(context.getFilesDir(), "games/" + draft.id);
        if (!gameDir.exists() && !gameDir.mkdirs()) {
            throw new IOException("Unable to create game directory: " + gameDir);
        }

        File jarFile = new File(gameDir, "game.jar");
        File jadFile = jadUri == null ? null : new File(gameDir, "game.jad");
        try {
            copyUri(jarUri, jarFile);
            if (jadUri != null) {
                copyUri(jadUri, jadFile);
            }

            String jarPath = "games/" + draft.id + "/game.jar";
            String jadPath = jadUri == null ? null : "games/" + draft.id + "/game.jad";
            J2mePackage pkg = new J2mePackage(
                    draft.id,
                    draft.name,
                    draft.vendor,
                    draft.version,
                    jarPath,
                    jadPath,
                    draft.mainMidletClass
            );
            GameLibraryEntry entry = new GameLibraryEntry(pkg, nowIso8601(), null, "placeholder");
            List<GameLibraryEntry> entries = load();
            entries.add(entry);
            save(entries);
            return entry;
        } catch (IOException e) {
            deleteRecursively(gameDir);
            throw e;
        }
    }

    public GameLibraryEntry findById(String id) throws IOException {
        for (GameLibraryEntry entry : load()) {
            if (entry.j2mePackage.id.equals(id)) {
                return entry;
            }
        }
        return null;
    }

    public void delete(String id) throws IOException {
        List<GameLibraryEntry> kept = new ArrayList<>();
        for (GameLibraryEntry entry : load()) {
            if (!entry.j2mePackage.id.equals(id)) {
                kept.add(entry);
            }
        }
        deleteRecursively(new File(context.getFilesDir(), "games/" + id));
        save(kept);
    }

    private void save(List<GameLibraryEntry> entries) throws IOException {
        try {
            JSONObject root = new JSONObject();
            root.put("schemaVersion", SCHEMA_VERSION);
            JSONArray games = new JSONArray();
            for (GameLibraryEntry entry : entries) {
                games.put(toJson(entry));
            }
            root.put("games", games);
            writeUtf8(libraryFile(), root.toString(2));
        } catch (JSONException e) {
            throw new IOException("Unable to write game library JSON", e);
        }
    }

    private JSONObject toJson(GameLibraryEntry entry) throws JSONException {
        J2mePackage pkg = entry.j2mePackage;
        JSONObject object = new JSONObject();
        object.put("id", pkg.id);
        object.put("name", pkg.name);
        object.put("vendor", pkg.vendor);
        object.put("version", pkg.version);
        object.put("jarPath", pkg.jarPath);
        object.put("jadPath", pkg.jadPath == null ? JSONObject.NULL : pkg.jadPath);
        object.put("mainMidletClass", pkg.mainMidletClass == null ? JSONObject.NULL : pkg.mainMidletClass);
        object.put("importedAt", entry.importedAt);
        object.put("profileId", entry.profileId == null ? JSONObject.NULL : entry.profileId);
        object.put("runtimeStatus", entry.runtimeStatus);
        return object;
    }

    private GameLibraryEntry fromJson(JSONObject object) {
        J2mePackage pkg = new J2mePackage(
                object.optString("id"),
                object.optString("name", "Unknown"),
                object.optString("vendor", "Unknown"),
                object.optString("version", "Unknown"),
                object.optString("jarPath"),
                object.isNull("jadPath") ? null : object.optString("jadPath"),
                object.isNull("mainMidletClass") ? null : object.optString("mainMidletClass")
        );
        return new GameLibraryEntry(
                pkg,
                object.optString("importedAt"),
                object.isNull("profileId") ? null : object.optString("profileId"),
                object.optString("runtimeStatus", "placeholder")
        );
    }

    private void copyUri(Uri uri, File target) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IOException("Unable to open input stream: " + uri);
        }
        try {
            FileOutputStream output = new FileOutputStream(target);
            try {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                }
            } finally {
                output.close();
            }
        } finally {
            input.close();
        }
    }

    private File libraryFile() {
        return new File(context.getFilesDir(), LIBRARY_FILE);
    }

    private String readUtf8(File file) throws IOException {
        FileInputStream input = new FileInputStream(file);
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            input.close();
        }
    }

    private void writeUtf8(File file, String text) throws IOException {
        FileOutputStream output = new FileOutputStream(file);
        try {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        } finally {
            output.close();
        }
    }

    private void backupCorruptLibrary(File file) {
        File backup = new File(file.getParentFile(), LIBRARY_FILE + ".bak");
        if (backup.exists()) {
            backup.delete();
        }
        file.renameTo(backup);
    }

    private void deleteRecursively(File file) {
        if (!file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        file.delete();
    }

    private String nowIso8601() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }
}
