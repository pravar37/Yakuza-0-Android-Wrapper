package com.winlator.cmod;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.IntRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.contentdialog.SaveEditDialog;
import com.winlator.cmod.contentdialog.SaveSettingsDialog;
import com.winlator.cmod.core.Callback;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.PreloaderDialog;
import com.winlator.cmod.inputcontrols.ControllerManager;
import com.winlator.cmod.saves.Save;
import com.winlator.cmod.saves.SaveManager;
import com.winlator.cmod.winhandler.WinHandler;
import com.winlator.cmod.wrapper.AutoDriverInstaller;
import com.winlator.cmod.wrapper.DeviceProfile;
import com.winlator.cmod.wrapper.GamePaths;
import com.winlator.cmod.wrapper.GamePreset;
import com.winlator.cmod.wrapper.HardwareProfiler;
import com.winlator.cmod.wrapper.PresetAdapter;
import com.winlator.cmod.wrapper.QualityAdapter;
import com.winlator.cmod.wrapper.QualityProfile;
import com.winlator.cmod.wrapper.StorageBrowser;
import com.winlator.cmod.wrapper.WrapperConfig;
import com.winlator.cmod.xenvironment.ImageFs;
import com.winlator.cmod.xenvironment.ImageFsInstaller;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.Executors;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.inputcontrols.ControlsProfile;
import com.winlator.cmod.inputcontrols.InputControlsManager;

public class MainActivity extends AppCompatActivity {
    public static final @IntRange(from = 1, to = 19) byte CONTAINER_PATTERN_COMPRESSION_LEVEL = 9;
    public static final byte PERMISSION_WRITE_EXTERNAL_STORAGE_REQUEST_CODE = 1;
    public static final byte OPEN_FILE_REQUEST_CODE = 2;
    public static final byte EDIT_INPUT_CONTROLS_REQUEST_CODE = 3;
    public static final byte OPEN_DIRECTORY_REQUEST_CODE = 4;

    public final PreloaderDialog preloaderDialog = new PreloaderDialog(this);

    private SharedPreferences sharedPreferences;
    private ContainerManager containerManager;
    private SaveManager saveManager;
    private SaveSettingsDialog saveSettingsDialog;
    private SaveEditDialog saveEditDialog;
    private Callback<Uri> openFileCallback;

    private View statusDot;
    private TextView statusTitle;
    private TextView statusPath;
    private TextView statusDetail;
    private TextView folderAction;
    private TextView deviceSoc;
    private TextView deviceGpu;
    private TextView deviceTier;
    private TextView deviceDriver;
    private TextView presetSummary;
    private TextView qualitySummary;
    private TextView runtimeNote;
    private Spinner presetSpinner;
    private Spinner qualitySpinner;
    private Button launchButton;
    private Button btnResetStability;
    private Button btnCheckFiles;
    private Switch switchOnscreenControls;
    private TextView frameRateLabel;
    private Switch switchFrameRate;
    private Switch switchShowFps;
    private Switch switchFullCutscenes;

    private static final String[] GRAPHICS_INI_DIRS = {
            "drive_c/users/" + ImageFs.USER + "/AppData/Roaming/Sega/Yakuza0",
            "drive_c/users/" + ImageFs.USER + "/AppData/Roaming/Sega/Yakuza0_GOG",
            "drive_c/users/" + ImageFs.USER + "/Application Data/Sega/Yakuza0",
            "drive_c/users/" + ImageFs.USER + "/Application Data/Sega/Yakuza0_GOG"
    };

    private HardwareProfiler.Detection detection;
    private String installedDriverId = "";
    private boolean launching;
    private boolean onscreenControls;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.AppTheme_Dark);
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.wrapper_background));
        getWindow().setNavigationBarColor(ContextCompat.getColor(this, R.color.wrapper_background));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        ControllerManager.getInstance().init(getApplicationContext());
        sharedPreferences = getSharedPreferences(WrapperConfig.PREFS, MODE_PRIVATE);
        onscreenControls = sharedPreferences.getBoolean(WrapperConfig.KEY_ONSCREEN_CONTROLS, true);
        GamePreset.setFrameRate(WrapperConfig.frameRate(this));

        setContentView(R.layout.main_activity);
        bindViews();

        saveManager = new SaveManager(this);
        containerManager = new ContainerManager(this);
        new InputControlsManager(this).loadProfiles(true);

        restorePreset();
        restoreQuality();
        refreshStatus();
        updateRuntimeNote();
        probeHardware();

        if (hasRuntimeAssets() && !requestAppPermissions()) {
            ImageFsInstaller.installIfNeeded(this, () -> {
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        launching = false;
        refreshStatus();
    }

    private void bindViews() {
        statusDot = findViewById(R.id.statusDot);
        statusTitle = findViewById(R.id.statusTitle);
        statusPath = findViewById(R.id.statusPath);
        statusDetail = findViewById(R.id.statusDetail);
        folderAction = findViewById(R.id.folderAction);
        deviceSoc = findViewById(R.id.deviceSoc);
        deviceGpu = findViewById(R.id.deviceGpu);
        deviceTier = findViewById(R.id.deviceTier);
        deviceDriver = findViewById(R.id.deviceDriver);
        presetSummary = findViewById(R.id.presetSummary);
        qualitySummary = findViewById(R.id.qualitySummary);
        runtimeNote = findViewById(R.id.runtimeNote);
        presetSpinner = findViewById(R.id.presetSpinner);
        qualitySpinner = findViewById(R.id.qualitySpinner);
        launchButton = findViewById(R.id.btnLaunch);
        btnResetStability = findViewById(R.id.btnResetStability);
        btnCheckFiles = findViewById(R.id.btnCheckFiles);
        switchOnscreenControls = findViewById(R.id.switchOnscreenControls);
        frameRateLabel = findViewById(R.id.frameRateLabel);
        switchFrameRate = findViewById(R.id.switchFrameRate);
        switchShowFps = findViewById(R.id.switchShowFps);
        switchFullCutscenes = findViewById(R.id.switchFullCutscenes);

        findViewById(R.id.cardFolder).setOnClickListener(view -> chooseFolder());
        launchButton.setOnClickListener(view -> launchGame());
        btnResetStability.setOnClickListener(view -> resetStabilityConfig());
        btnCheckFiles.setOnClickListener(view -> checkGameFiles());
        switchOnscreenControls.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onscreenControls = isChecked;
            sharedPreferences.edit().putBoolean(WrapperConfig.KEY_ONSCREEN_CONTROLS, onscreenControls).apply();
        });
        runtimeNote.setOnClickListener(view -> {
            String missing = missingRuntimeAsset();
            showRuntimeAssetsDialog(missing != null ? missing : "imagefs.txz");
        });
        switchOnscreenControls.setChecked(onscreenControls);
        switchFrameRate.setChecked(GamePreset.frameRate() == 60);
        switchFrameRate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int fps = isChecked ? 60 : 30;
            sharedPreferences.edit().putInt(WrapperConfig.KEY_FRAME_RATE, fps).apply();
            GamePreset.setFrameRate(fps);
            updateFrameRateLabel();
            updateQualitySummary();
            applyQuality(selectedQuality());
        });
        updateFrameRateLabel();
        switchShowFps.setChecked(WrapperConfig.showFps(this));
        switchShowFps.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean(WrapperConfig.KEY_SHOW_FPS, isChecked).apply();
            applyQuality(selectedQuality());
        });
        switchFullCutscenes.setChecked(WrapperConfig.fullCutscenes(this));
        switchFullCutscenes.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean(WrapperConfig.KEY_FULL_CUTSCENES, isChecked).apply();
            applyQuality(selectedQuality());
        });
    }

    private void restorePreset() {
        presetSpinner.setAdapter(new PresetAdapter(this));
        GamePreset saved = GamePreset.fromKey(sharedPreferences.getString(WrapperConfig.KEY_PRESET, GamePreset.AUTO.name()));
        presetSpinner.setSelection(saved.ordinal(), false);
        presetSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                sharedPreferences.edit().putString(WrapperConfig.KEY_PRESET, selectedPreset().name()).apply();
                bindHardware();
                updatePresetSummary();
                updateQualitySummary();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        updatePresetSummary();
    }

    private void restoreQuality() {
        qualitySpinner.setAdapter(new QualityAdapter(this));
        QualityProfile saved = QualityProfile.fromKey(sharedPreferences.getString(WrapperConfig.KEY_QUALITY_PROFILE, ""));
        if (saved != null) qualitySpinner.setSelection(saved.ordinal(), false);
        qualitySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                QualityProfile picked = selectedQuality();
                String savedKey = sharedPreferences.getString(WrapperConfig.KEY_QUALITY_PROFILE, "");
                updateQualitySummary();
                if (detection == null) return;
                if (savedKey.equals(picked.name())) return;
                if (savedKey.isEmpty() && picked == defaultQuality()) return;
                sharedPreferences.edit().putString(WrapperConfig.KEY_QUALITY_PROFILE, picked.name()).apply();
                applyQuality(picked);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        updateQualitySummary();
    }

    private QualityProfile selectedQuality() {
        int position = qualitySpinner.getSelectedItemPosition();
        QualityProfile[] profiles = QualityProfile.values();
        return position >= 0 && position < profiles.length ? profiles[position] : QualityProfile.P720_PERFORMANCE;
    }

    private QualityProfile defaultQuality() {
        DeviceProfile active = effectiveProfile();
        return QualityProfile.defaultFor(detection, active != null ? active.tier : GamePreset.AUTO);
    }

    private void selectDefaultQuality() {
        if (!sharedPreferences.getString(WrapperConfig.KEY_QUALITY_PROFILE, "").isEmpty()) return;
        if (effectiveProfile() == null) return;
        qualitySpinner.setSelection(defaultQuality().ordinal(), false);
        updateQualitySummary();
    }

    private String effectiveScreenSize(QualityProfile quality) {
        DeviceProfile active = effectiveProfile();
        boolean userChosen = !sharedPreferences.getString(WrapperConfig.KEY_QUALITY_PROFILE, "").isEmpty();
        if (!userChosen && active != null && selectedPreset() == GamePreset.AUTO && "960x540".equals(active.resolution)) {
            return active.resolution;
        }
        return quality.screenSize;
    }

    private void updateFrameRateLabel() {
        if (frameRateLabel == null) return;
        frameRateLabel.setText("FRAME RATE  " + GamePreset.frameRate());
    }

    private void updateQualitySummary() {
        if (qualitySummary == null) return;
        QualityProfile quality = selectedQuality();
        qualitySummary.setText(quality.summary(effectiveScreenSize(quality), GamePreset.frameRate()));
    }

    private void applyQuality(QualityProfile quality) {
        ContainerManager manager = new ContainerManager(this);
        int savedId = sharedPreferences.getInt(WrapperConfig.KEY_CONTAINER_ID, 0);
        Container container = savedId != 0 ? manager.getContainerById(savedId) : null;
        if (container == null && !manager.getContainers().isEmpty()) container = manager.getContainers().get(0);
        if (container == null) return;
        container.setScreenSize(effectiveScreenSize(quality));
        applyGraphicsIni(container, quality);
        container.saveData();
    }

    private GamePreset selectedPreset() {
        int position = presetSpinner.getSelectedItemPosition();
        GamePreset[] presets = GamePreset.values();
        return position >= 0 && position < presets.length ? presets[position] : GamePreset.AUTO;
    }

    private DeviceProfile effectiveProfile() {
        if (detection == null) return null;
        return DeviceProfile.create(detection, installedDriverId, selectedPreset());
    }

    private void updatePresetSummary() {
        if (presetSummary == null) return;
        DeviceProfile active = effectiveProfile();
        if (active == null) {
            presetSummary.setText("Detecting hardware…");
            return;
        }
        String prefix = selectedPreset() == GamePreset.AUTO
                ? "Auto (" + active.tier.tierName() + ") · "
                : "";
        presetSummary.setText(prefix + "DXVK " + active.dxvkVersion + "  ·  Box64 " + active.tier.box64Preset());
    }

    private void probeHardware() {
        Executors.newSingleThreadExecutor().execute(() -> {
            HardwareProfiler.Detection found = null;
            String driverId = "";
            try {
                found = HardwareProfiler.detect();
                if (found.adreno && found.autoPreset != GamePreset.COMPATIBILITY) {
                    driverId = AutoDriverInstaller.ensureInstalled(this);
                }
            } catch (Throwable error) {
                Log.w("MainActivity", "Hardware detection failed", error);
            }
            final HardwareProfiler.Detection result = found;
            final String installed = driverId;
            runOnUiThread(() -> {
                detection = result;
                installedDriverId = installed;
                bindHardware();
                updatePresetSummary();
                selectDefaultQuality();
            });
        });
    }

    private DeviceProfile detectProfileNow() {
        try {
            detection = HardwareProfiler.detect();
            installedDriverId = detection.adreno && detection.autoPreset != GamePreset.COMPATIBILITY
                    ? AutoDriverInstaller.ensureInstalled(this)
                    : "";
        } catch (Throwable error) {
            Log.w("MainActivity", "Hardware detection failed", error);
            return null;
        }
        runOnUiThread(() -> {
            bindHardware();
            updatePresetSummary();
            selectDefaultQuality();
        });
        return DeviceProfile.create(detection, installedDriverId, selectedPreset());
    }

    private void bindHardware() {
        if (detection == null) {
            deviceSoc.setText("Unknown");
            deviceGpu.setText("Unknown");
            deviceTier.setText("Compatibility");
            deviceDriver.setText("Detecting…");
            return;
        }
        DeviceProfile active = effectiveProfile();
        deviceSoc.setText(detection.soc);
        deviceGpu.setText(detection.gpu);
        deviceTier.setText(active != null ? active.tier.tierName() : detection.autoPreset.tierName());
        if (active == null) {
            deviceDriver.setText("Driver unavailable");
            return;
        }
        String status = active.driverStatus();
        if (!active.turnip && !AutoDriverInstaller.installedDriverName(this).isEmpty()) {
            status += " · Turnip AIO installed";
        }
        deviceDriver.setText(status);
    }

    private void refreshStatus() {
        File root = savedRoot();
        File executable = GamePaths.findExecutable(root);
        boolean ready = executable != null;

        int statusColor = ContextCompat.getColor(this, ready ? R.color.status_ready : R.color.status_missing);
        statusDot.setBackgroundTintList(ColorStateList.valueOf(statusColor));

        if (root == null) {
            statusTitle.setText(R.string.status_no_folder);
            statusPath.setText(R.string.hint_select_folder);
            statusDetail.setText("Select the Yakuza 0 folder that contains Yakuza0.exe.");
        } else {
            statusTitle.setText(ready ? R.string.status_ready : R.string.status_missing_exe);
            statusPath.setText(GamePaths.displayPath(root));
            statusDetail.setText(ready
                    ? "D:\\" + GamePaths.relativeWinePath(root, executable)
                    : "Yakuza0.exe is expected at the folder root or inside a subfolder.");
        }

        folderAction.setText(ready ? R.string.action_change_folder : R.string.action_select_folder);
        launchButton.setEnabled(ready);
    }

    private File savedRoot() {
        String saved = sharedPreferences.getString(WrapperConfig.KEY_GAME_PATH, "");
        if (saved.isEmpty()) return null;
        File root = new File(saved);
        return root.isDirectory() ? root : null;
    }

    private void chooseFolder() {
        if (!GamePaths.hasAllFilesAccess()) {
            requestGameFolderAccess();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.select_folder_title)
                .setItems(new String[]{"System folder picker", "Browse storage directly"}, (dialog, which) -> {
                    if (which == 0) {
                        launchSystemPicker();
                    } else {
                        browseStorage();
                    }
                })
                .setNeutralButton("Grant all files access", (dialog, which) -> GamePaths.requestAllFilesAccess(this))
                .show();
    }

    private void requestGameFolderAccess() {
        new AlertDialog.Builder(this)
                .setTitle("Allow file access")
                .setMessage("The wrapper needs all files access to read your game folder and find Yakuza0.exe.\n\nTurn on the switch on the next screen, then come back and select the folder again.")
                .setPositiveButton("Open settings", (dialog, which) -> GamePaths.requestAllFilesAccess(this))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void launchSystemPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, OPEN_DIRECTORY_REQUEST_CODE);
        } catch (ActivityNotFoundException error) {
            GamePaths.requestAllFilesAccess(this);
            showError("Folder picker unavailable", "Grant all files access and browse storage directly.");
        }
    }

    private void browseStorage() {
        if (!GamePaths.hasAllFilesAccess()) {
            GamePaths.requestAllFilesAccess(this);
            return;
        }
        StorageBrowser.show(this, Environment.getExternalStorageDirectory(), directory -> applySelectedRoot(directory, null));
    }

    private void applySelectedRoot(File root, @Nullable Uri uri) {
        File normalized = GamePaths.gameRoot(root);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(WrapperConfig.KEY_GAME_PATH, normalized.getAbsolutePath());
        if (uri != null) {
            editor.putString(WrapperConfig.KEY_GAME_URI, uri.toString());
        } else {
            editor.remove(WrapperConfig.KEY_GAME_URI);
        }
        editor.apply();

        refreshStatus();
        if (GamePaths.findExecutable(normalized) != null) return;

        if (!GamePaths.hasAllFilesAccess()) {
            requestGameFolderAccess();
            return;
        }

        File[] children = normalized.listFiles();
        if (children == null) {
            showError("Folder cannot be read",
                    "The wrapper cannot read this folder. Move the game to internal storage or grant all files access.\n\n"
                            + GamePaths.displayPath(normalized));
            return;
        }

        showError(getString(R.string.game_not_found_title),
                "Yakuza0.exe was not found in this folder or its subfolders.\n\n"
                        + GamePaths.displayPath(normalized));
    }

    private void launchGame() {
        if (launching) return;

        File root = savedRoot();
        File executable = GamePaths.findExecutable(root);
        if (executable == null) {
            refreshStatus();
            showError(getString(R.string.game_not_found_title),
                    "Select the folder that contains Yakuza0.exe.");
            return;
        }

        String missing = missingRuntimeAsset();
        if (missing != null) {
            showRuntimeAssetsDialog(missing);
            return;
        }

        sharedPreferences.edit().putString(WrapperConfig.KEY_PRESET, selectedPreset().name()).apply();

        launching = true;

        ImageFsInstaller.installIfNeeded(this, () -> {
            if (!ImageFs.find(this).isValid()) {
                failLaunch("The Winlator system files could not be installed.");
                return;
            }
            preloaderDialog.show(R.string.preparing_game);
            DeviceProfile active = effectiveProfile();
            if (active == null) active = detectProfileNow();
            if (active == null) {
                failLaunch("This device could not be identified. Restart the app and try again.");
                return;
            }
            prepareAndLaunch(root, executable, active);
        });
    }

    private void prepareAndLaunch(File root, File executable, DeviceProfile active) {
        ContainerManager manager = new ContainerManager(this);
        int savedId = sharedPreferences.getInt(WrapperConfig.KEY_CONTAINER_ID, 0);
        Container container = manager.getContainerById(savedId);

        if (container == null && !manager.getContainers().isEmpty()) {
            container = manager.getContainers().get(0);
        }

        if (container != null) {
            applyContainer(container, root, active);
            container.saveData();
            launchWithShortcut(container, root, executable, active);
            return;
        }

        try {
            JSONObject data = buildContainerData(root, active);
            ContentsManager contentsManager = new ContentsManager(this);
            manager.createContainerAsync(data, contentsManager, created -> {
                if (created == null) {
                    failLaunch("The dedicated container could not be created. Verify that the runtime assets are installed.");
                    return;
                }
                sharedPreferences.edit().putInt(WrapperConfig.KEY_CONTAINER_ID, created.id).apply();
                applyContainer(created, root, active);
                created.saveData();
                launchWithShortcut(created, root, executable, active);
            });
        } catch (JSONException error) {
            failLaunch("The container configuration is invalid.");
        }
    }

    private void applyContainer(Container container, File root, DeviceProfile active) {
        container.setName(WrapperConfig.CONTAINER_NAME);
        container.setScreenSize(effectiveScreenSize(selectedQuality()));
        container.setEnvVars(WrapperConfig.envVars(active.tier, active.mali));
        container.setGraphicsDriver(active.graphicsDriver());
        container.setGraphicsDriverConfig(active.graphicsDriverConfig());
        container.setDXWrapper(WrapperConfig.DXWRAPPER);
        container.setDXWrapperConfig(active.dxwrapperConfig());
        container.setDDrawWrapper("wined3d");
        container.setWinComponents(WrapperConfig.winComponents());
        container.setAudioDriver(WrapperConfig.AUDIO_DRIVER);
        container.setDrives(WrapperConfig.drives(root.getAbsolutePath()));
        container.setWineVersion(WrapperConfig.DEFAULT_WINE);
        container.setEmulator(WrapperConfig.EMULATOR);
        container.setBox64Version(WrapperConfig.BOX64_VERSION);
        container.setBox64Preset(active.tier.box64Preset());
        container.setFEXCoreVersion(WrapperConfig.FEXCORE_VERSION);
        container.setStartupSelection(WrapperConfig.STARTUP_SELECTION);
        container.setShowFPS(false);
        container.setFullscreenStretched(true);
        container.setInputType(WinHandler.DEFAULT_INPUT_TYPE);
        container.setPrimaryController(1);
        container.setLC_ALL("");
        container.setCPUList(WrapperConfig.cpuList());
        container.setWoW64Mode(false);
        applyGraphicsIni(container, selectedQuality());
    }

    private JSONObject buildContainerData(File root, DeviceProfile active) throws JSONException {
        JSONObject data = new JSONObject();
        data.put("name", WrapperConfig.CONTAINER_NAME);
        data.put("screenSize", effectiveScreenSize(selectedQuality()));
        data.put("envVars", WrapperConfig.envVars(active.tier, active.mali));
        data.put("graphicsDriver", active.graphicsDriver());
        data.put("graphicsDriverConfig", active.graphicsDriverConfig());
        data.put("dxwrapper", WrapperConfig.DXWRAPPER);
        data.put("dxwrapperConfig", active.dxwrapperConfig());
        data.put("wincomponents", WrapperConfig.winComponents());
        data.put("audioDriver", WrapperConfig.AUDIO_DRIVER);
        data.put("drives", WrapperConfig.drives(root.getAbsolutePath()));
        data.put("wineVersion", WrapperConfig.DEFAULT_WINE);
        data.put("emulator", WrapperConfig.EMULATOR);
        data.put("box64Version", WrapperConfig.BOX64_VERSION);
        data.put("box64Preset", active.tier.box64Preset());
        data.put("fexcoreVersion", WrapperConfig.FEXCORE_VERSION);
        data.put("startupSelection", (int) WrapperConfig.STARTUP_SELECTION);
        data.put("showFPS", false);
        data.put("fullscreenStretched", true);
        data.put("inputType", (int) WinHandler.DEFAULT_INPUT_TYPE);
        data.put("primaryController", 1);
        data.put("lc_all", "");
        data.put("cpuList", WrapperConfig.cpuList());
        data.put("wow64Mode", false);
        return data;
    }

    private void launchWithShortcut(Container container, File root, File executable, DeviceProfile active) {
        try {
            File desktopDirectory = container.getDesktopDir();
            if (!desktopDirectory.isDirectory() && !desktopDirectory.mkdirs()) {
                failLaunch("The container desktop directory could not be created.");
                return;
            }

            File desktopFile = new File(desktopDirectory, WrapperConfig.CONTAINER_NAME + ".desktop");
            if (!FileUtils.writeString(desktopFile, buildDesktopEntry(container, root, executable, active))) {
                failLaunch("The launch shortcut could not be written.");
                return;
            }

            int profileIndex = -1;
            ArrayList<ControlsProfile> profiles = new InputControlsManager(this).getProfiles(true);
            for (int i = 0; i < profiles.size(); i++) {
                if (profiles.get(i).id == WrapperConfig.CONTROLS_PROFILE_ID) {
                    profileIndex = i;
                    break;
                }
            }
            PreferenceManager.getDefaultSharedPreferences(this).edit()
                    .putBoolean("show_touchscreen_controls_enabled", onscreenControls)
                    .putInt("selected_profile_index", profileIndex)
                    .apply();

            Intent intent = new Intent(this, XServerDisplayActivity.class);
            intent.putExtra("container_id", container.id);
            intent.putExtra("shortcut_path", desktopFile.getAbsolutePath());
            intent.putExtra("shortcut_name", WrapperConfig.CONTAINER_NAME);
            intent.putExtra("onscreen_controls", onscreenControls);
            preloaderDialog.close();
            startActivity(intent);
        } catch (Throwable error) {
            Log.e("MainActivity", "Launch failed", error);
            failLaunch("The game could not be started.");
        }
    }

    private String buildDesktopEntry(Container container, File root, File executable, DeviceProfile active) {
        String target = "D:\\" + GamePaths.relativeWinePath(root, executable);
        String escapedTarget = target.replace("\\", "\\\\\\\\");
        String home = new File(ImageFs.find(this).getRootDir(), "home/" + ImageFs.USER).getAbsolutePath();
        String winePrefix = home + "/.wine/dosdevices/z:" + home + "/.wine";

        return "[Desktop Entry]\n"
                + "Name=" + WrapperConfig.CONTAINER_NAME + "\n"
                + "Exec=env WINEPREFIX=\"" + winePrefix + "\" wine " + escapedTarget + "\n"
                + "Type=Application\n"
                + "StartupNotify=true\n"
                + "Icon=\n"
                + "StartupWMClass=" + executable.getName() + "\n\n"
                + "[Extra Data]\n"
                + "container_id=" + container.id + "\n"
                + "controlsProfile=" + WrapperConfig.CONTROLS_PROFILE_ID + "\n"
                + "disableXinput=0\n"
                + "screenSize=" + effectiveScreenSize(selectedQuality()) + "\n"
                + "graphicsDriver=" + active.graphicsDriver() + "\n"
                + "graphicsDriverConfig=" + active.graphicsDriverConfig() + "\n"
                + "dxwrapper=" + WrapperConfig.DXWRAPPER + "\n"
                + "dxwrapperConfig=" + active.dxwrapperConfig() + "\n"
                + "emulator=" + WrapperConfig.EMULATOR + "\n"
                + "box64Preset=" + active.tier.box64Preset() + "\n"
                + "inputType=" + WinHandler.DEFAULT_INPUT_TYPE + "\n"
                + "audioDriver=" + WrapperConfig.AUDIO_DRIVER + "\n"
                + "cpuList=" + WrapperConfig.cpuList() + "\n"
                + "startupSelection=" + WrapperConfig.STARTUP_SELECTION + "\n"
                + "execArgs=\n";
    }

    private void checkGameFiles() {
        File root = savedRoot();
        if (root == null) {
            showError("Game check", "Select the game folder first.");
            return;
        }
        File executable = GamePaths.findExecutable(root);
        boolean steam = hasFileNamed(root, "steam_api64.dll") || hasFileNamed(root, "steam_api.dll");
        boolean gog = hasFileStartingWith(root, "goggame-") || hasFileNamed(root, "gameinfo");
        StringBuilder sb = new StringBuilder();
        if (executable != null) {
            sb.append("Game file: FOUND\n").append(GamePaths.displayPath(executable)).append("\n\n");
        } else {
            sb.append("Game file: MISSING\nYakuza0.exe must be in the folder or inside media/.\n\n");
        }
        sb.append("Copy: ");
        if (steam && !gog) sb.append("Steam");
        else if (gog && !steam) sb.append("GOG");
        else if (steam) sb.append("Steam and GOG files");
        else sb.append("not identified");
        sb.append("\n\n");
        sb.append("media folder: ").append(new File(root, "media").isDirectory() ? "found" : "missing").append("\n");
        sb.append("data folder: ").append(new File(root, "data").isDirectory() ? "found" : "missing").append("\n");
        if (steam) {
            sb.append("\nThis looks like a Steam copy. The Steam client is not installed in the wrapper. Use a GOG copy if the game asks for Steam.\n");
        } else if (gog) {
            sb.append("\nGOG copy. Game settings are written to the Yakuza0 and Yakuza0_GOG folders.\n");
        }
        showError("Game check", sb.toString());
    }

    private boolean hasFileNamed(File folder, String name) {
        File[] files = folder.listFiles();
        if (files == null) return false;
        for (File file : files) {
            if (file.getName().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private boolean hasFileStartingWith(File folder, String prefix) {
        File[] files = folder.listFiles();
        if (files == null) return false;
        for (File file : files) {
            if (file.getName().toLowerCase(Locale.ENGLISH).startsWith(prefix)) return true;
        }
        return false;
    }

    private void resetStabilityConfig() {
        File root = savedRoot();
        if (root == null) {
            showError("No game folder", "Select a game folder first.");
            return;
        }
        DeviceProfile active = effectiveProfile();
        if (active == null) {
            showError("Hardware detection", "Restart the app so the device can be identified.");
            return;
        }
        ContainerManager manager = new ContainerManager(this);
        Container container = null;
        int savedId = sharedPreferences.getInt(WrapperConfig.KEY_CONTAINER_ID, 0);
        if (savedId != 0) {
            container = manager.getContainerById(savedId);
        }
        if (container == null && !manager.getContainers().isEmpty()) {
            container = manager.getContainers().get(0);
        }
        if (container == null) {
            showError("No container", "Launch the game once to create a container.");
            return;
        }
        applyContainer(container, root, active);
        container.saveData();
        showError("Stability config", "Container environment variables and DLL overrides re-applied.");
    }

    private void applyGraphicsIni(Container container, QualityProfile quality) {
        boolean migrated = sharedPreferences.getBoolean(WrapperConfig.KEY_GRAPHICS_INI_MIGRATED, false);
        String resolution = effectiveScreenSize(quality);
        File winePrefix = new File(container.getRootDir(), ".wine");
        for (String dir : GRAPHICS_INI_DIRS) {
            File folder = new File(winePrefix, dir);
            if (!folder.isDirectory() && !folder.mkdirs()) continue;
            File ini = new File(folder, "graphics.ini");
            String content = ini.isFile() ? FileUtils.readString(ini) : "";
            if (content == null) continue;
            if (!migrated && content.contains(WrapperConfig.LEGACY_INI_MARKER)) {
                ini.delete();
                continue;
            }
            String updated = withSectionSettings(content, "GraphicSettings", quality.graphicsIni(resolution, GamePreset.frameRate(), WrapperConfig.showFps(this), WrapperConfig.fullCutscenes(this)));
            if (!ini.isFile() || !updated.equals(content)) FileUtils.writeString(ini, updated);
        }
        if (!migrated) sharedPreferences.edit().putBoolean(WrapperConfig.KEY_GRAPHICS_INI_MIGRATED, true).apply();
    }

    private String withSectionSettings(String content, String section, String[][] settings) {
        String separator = content.contains("\r\n") ? "\r\n" : "\n";
        String[] lines = content.split("\r?\n", -1);
        int start = -1;
        int end = lines.length;
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (!(trimmed.startsWith("[") && trimmed.endsWith("]"))) continue;
            if (start < 0) {
                if (trimmed.equalsIgnoreCase("[" + section + "]")) start = i + 1;
            } else {
                end = i;
                break;
            }
        }

        if (start < 0) {
            StringBuilder builder = new StringBuilder(content);
            if (builder.length() > 0 && !content.endsWith(separator)) builder.append(separator);
            builder.append("[").append(section).append("]").append(separator);
            for (String[] setting : settings) {
                builder.append(setting[0]).append("=").append(setting[1]).append(separator);
            }
            return builder.toString();
        }

        boolean[] applied = new boolean[settings.length];
        ArrayList<String> body = new ArrayList<>();
        for (int i = start; i < end; i++) {
            String line = lines[i];
            int equals = line.indexOf('=');
            String key = equals > 0 ? line.substring(0, equals).trim() : null;
            boolean replaced = false;
            if (key != null) {
                for (int s = 0; s < settings.length; s++) {
                    if (!settings[s][0].equalsIgnoreCase(key)) continue;
                    body.add(settings[s][0] + "=" + settings[s][1]);
                    applied[s] = true;
                    replaced = true;
                    break;
                }
            }
            if (!replaced) body.add(line);
        }
        for (int s = 0; s < settings.length; s++) {
            if (!applied[s]) body.add(settings[s][0] + "=" + settings[s][1]);
        }

        ArrayList<String> result = new ArrayList<>();
        for (int i = 0; i < start; i++) result.add(lines[i]);
        result.addAll(body);
        for (int i = end; i < lines.length; i++) result.add(lines[i]);
        return String.join(separator, result);
    }

    private boolean hasRuntimeAssets() {
        return missingRuntimeAsset() == null;
    }

    private String missingRuntimeAsset() {
        String wineAsset = WrapperConfig.DEFAULT_WINE + ".txz";
        for (String asset : new String[]{"imagefs.txz", wineAsset}) {
            try (InputStream ignored = getAssets().open(asset)) {
            } catch (IOException error) {
                return asset;
            }
        }
        return null;
    }

    private void updateRuntimeNote() {
        String missing = missingRuntimeAsset();
        if (missing == null) {
            runtimeNote.setVisibility(View.GONE);
        } else {
            runtimeNote.setVisibility(View.VISIBLE);
            runtimeNote.setText(getString(R.string.runtime_note) + " (" + missing + ")");
        }
    }

    private void showRuntimeAssetsDialog(String missingAsset) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.runtime_missing_title)
                .setMessage("This wrapper still needs the Winlator runtime archives.\n\n"
                        + "Missing: assets/" + missingAsset + "\n\n"
                        + "Put an official Winlator or Winlator CMOD APK on your PC and run:\n\n"
                        + "tools\\extract-winlator-assets.ps1 -Apk \"C:\\path\\to\\winlator.apk\"\n\n"
                        + "Then rebuild the app with gradlew assembleDebug.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void failLaunch(String message) {
        launching = false;
        preloaderDialog.close();
        showError(getString(R.string.launch_failed_title), message);
    }

    private void showError(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private boolean requestAppPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return false;

        boolean hasWrite = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        boolean hasRead = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        if (hasWrite && hasRead) return false;

        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE},
                PERMISSION_WRITE_EXTERNAL_STORAGE_REQUEST_CODE);
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_WRITE_EXTERNAL_STORAGE_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (hasRuntimeAssets()) ImageFsInstaller.installIfNeeded(this, () -> {
                });
            } else {
                showError("Storage permission required", "Grant storage access so the wrapper can read the game folder.");
            }
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == OPEN_DIRECTORY_REQUEST_CODE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                Uri uri = data.getData();
                int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                try {
                    getContentResolver().takePersistableUriPermission(uri, flags);
                } catch (Exception ignored) {
                }

                File root = GamePaths.resolveTreeUri(uri);
                if (root != null) {
                    applySelectedRoot(root, uri);
                } else if (!GamePaths.hasAllFilesAccess()) {
                    requestGameFolderAccess();
                } else if (GamePaths.hasAllFilesAccess()) {
                    browseStorage();
                } else {
                    GamePaths.requestAllFilesAccess(this);
                    showError("Folder access", "The selected folder could not be resolved. Grant all files access and try again.");
                }
            }
            return;
        }

        if (requestCode == OPEN_FILE_REQUEST_CODE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            if (openFileCallback != null) {
                Callback<Uri> callback = openFileCallback;
                openFileCallback = null;
                callback.call(data.getData());
            }
            return;
        }

        if (saveSettingsDialog != null && saveSettingsDialog.isShowing()) {
            saveSettingsDialog.onActivityResult(requestCode, resultCode, data);
        } else if (saveEditDialog != null && saveEditDialog.isShowing()) {
            saveEditDialog.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    public void setOpenFileCallback(Callback<Uri> callback) {
        this.openFileCallback = callback;
    }

    public void showSaveEditDialog(Save saveToEdit) {
        saveEditDialog = new SaveEditDialog(this, saveManager, containerManager, saveToEdit);
        saveEditDialog.getWindow().setBackgroundDrawableResource(R.drawable.content_dialog_background_dark);
        saveEditDialog.show();
    }

    public void onSaveAdded() {
    }
}
