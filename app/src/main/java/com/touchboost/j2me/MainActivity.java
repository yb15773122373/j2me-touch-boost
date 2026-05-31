package com.touchboost.j2me;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

import com.touchboost.core.GameIdGenerator;
import com.touchboost.core.ImportResult;
import com.touchboost.core.J2mePackageDraft;
import com.touchboost.core.J2mePackageImporter;
import com.touchboost.core.J2meRuntimeBridge;
import com.touchboost.core.JadParser;
import com.touchboost.core.JarManifestReader;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity implements GameLibraryView.Listener {
    private static final int REQUEST_JAR = 1001;
    private static final int REQUEST_JAD = 1002;

    private GameLibraryRepository repository;
    private GameLibraryView libraryView;
    private Uri pendingJarUri;
    private J2mePackageDraft pendingDraft;
    private boolean showingGame;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        repository = new GameLibraryRepository(this);
        libraryView = new GameLibraryView(this, this);
        setContentView(libraryView);
        refreshLibrary();
    }

    @Override
    public void onImportClicked() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_JAR);
    }

    @Override
    public void onGameClicked(GameLibraryEntry entry) {
        J2meRuntimeBridge runtimeBridge = new LoggingRuntimeBridge();
        showingGame = true;
        setContentView(new GameSurfaceView(this, runtimeBridge, entry.j2mePackage));
    }

    @Override
    public void onGameDeleteRequested(final GameLibraryEntry entry) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Game")
                .setMessage("Delete " + entry.j2mePackage.name + "?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            repository.delete(entry.j2mePackage.id);
                            refreshLibrary();
                        } catch (Exception e) {
                            showError("Delete failed");
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }

        if (requestCode == REQUEST_JAR) {
            handleJarSelected(data.getData());
        } else if (requestCode == REQUEST_JAD) {
            handleJadSelected(data.getData());
        }
    }

    private void handleJarSelected(Uri jarUri) {
        try {
            String fileName = displayName(jarUri);
            if (fileName == null || !fileName.toLowerCase().endsWith(".jar")) {
                showError("Please select a J2ME .jar file");
                return;
            }

            String id = generateId(jarUri);
            Map<String, String> manifest = readManifest(jarUri);
            ImportResult initial = new J2mePackageImporter().importPackage(
                    id,
                    fileName,
                    manifest,
                    null
            );
            if (!initial.isSuccess()) {
                showError("Import failed");
                return;
            }

            pendingDraft = initial.packageDraft;
            pendingJarUri = jarUri;

            if (repository.contains(id)) {
                showError("Game already exists");
                refreshLibrary();
                clearPendingImport();
                return;
            }

            askForOptionalJad();
        } catch (Exception e) {
            clearPendingImport();
            showError("Game package cannot be read");
        }
    }

    private void handleJadSelected(Uri jadUri) {
        try {
            Map<String, String> manifest = readManifest(pendingJarUri);
            Map<String, String> jad = new JadParser().parse(getContentResolver().openInputStream(jadUri));
            ImportResult result = new J2mePackageImporter().importPackage(
                    pendingDraft.id,
                    displayName(pendingJarUri),
                    manifest,
                    jad
            );
            if (!result.isSuccess()) {
                showError("Import failed");
                return;
            }
            repository.importGame(result.packageDraft, pendingJarUri, jadUri);
            clearPendingImport();
            refreshLibrary();
        } catch (Exception e) {
            clearPendingImport();
            showError("JAD cannot be read");
        }
    }

    private void askForOptionalJad() {
        new AlertDialog.Builder(this)
                .setTitle("Select JAD")
                .setMessage("Do you want to select an optional .jad metadata file?")
                .setPositiveButton("Select", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("*/*");
                        startActivityForResult(intent, REQUEST_JAD);
                    }
                })
                .setNegativeButton("Skip", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        importWithoutJad();
                    }
                })
                .show();
    }

    private void importWithoutJad() {
        try {
            repository.importGame(pendingDraft, pendingJarUri, null);
            clearPendingImport();
            refreshLibrary();
        } catch (Exception e) {
            clearPendingImport();
            showError("Import failed");
        }
    }

    private String generateId(Uri uri) throws Exception {
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IllegalStateException("Unable to open JAR");
        }
        try {
            return new GameIdGenerator().generate(input);
        } finally {
            input.close();
        }
    }

    private Map<String, String> readManifest(Uri uri) throws Exception {
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) {
            return new LinkedHashMap<>();
        }
        try {
            return new JarManifestReader().read(input);
        } finally {
            input.close();
        }
    }

    private void refreshLibrary() {
        try {
            List<GameLibraryEntry> entries = repository.load();
            libraryView.render(entries);
        } catch (Exception e) {
            showError("Game library cannot be read");
            libraryView.render(new ArrayList<GameLibraryEntry>());
        }
    }

    private String displayName(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null) {
            try {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0 && cursor.moveToFirst()) {
                    return cursor.getString(index);
                }
            } finally {
                cursor.close();
            }
        }
        String path = uri.getLastPathSegment();
        return path == null ? "game.jar" : path;
    }

    private void clearPendingImport() {
        pendingJarUri = null;
        pendingDraft = null;
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (showingGame) {
            showingGame = false;
            setContentView(libraryView);
            refreshLibrary();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    private void hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                            | android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }
}
