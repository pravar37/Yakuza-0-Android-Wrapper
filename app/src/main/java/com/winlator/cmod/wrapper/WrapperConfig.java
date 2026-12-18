package com.winlator.cmod.wrapper;

import com.winlator.cmod.container.Container;

public final class WrapperConfig {
    public static final String PREFS = "yakuza0_wrapper";
    public static final String KEY_GAME_PATH = "game_path";
    public static final String KEY_GAME_URI = "game_uri";
    public static final String KEY_PRESET = "preset";
    public static final String KEY_CONTAINER_ID = "container_id";
    public static final String KEY_ONSCREEN_CONTROLS = "onscreen_controls_enabled";
    public static final String KEY_GRAPHICS_INI_MIGRATED = "graphics_ini_migrated";
    public static final String KEY_QUALITY_PROFILE = "selected_quality_profile";
    public static final String KEY_FRAME_RATE = "selected_frame_rate";
    public static final String KEY_SHOW_FPS = "show_fps_counter";
    public static final String KEY_FULL_CUTSCENES = "full_framerate_cutscenes";

    public static final String CONTAINER_NAME = "Yakuza 0";
    public static final int CONTROLS_PROFILE_ID = 4;
    public static final String DEFAULT_WINE = com.winlator.cmod.core.WineInfo.MAIN_WINE_VERSION.identifier();
    public static final String DXWRAPPER = "dxvk";
    public static final String DLL_OVERRIDES = "d3d11=n,b;dxgi=n,b;xaudio2_7=n,b;xactengine3_7=n,b;msvcp140=n,b;vcruntime140=n,b;dinput=b;dinput8=b";
    public static final String LEGACY_INI_MARKER = "DisplayAdapterConfigCRC=0";
    public static final String EMULATOR = "Box64";
    public static final String BOX64_VERSION = com.winlator.cmod.core.DefaultVersion.BOX64;
    public static final String FEXCORE_VERSION = com.winlator.cmod.core.DefaultVersion.FEXCORE;
    public static final String AUDIO_DRIVER = "pulseaudio";
    public static final byte STARTUP_SELECTION = Container.STARTUP_SELECTION_AGGRESSIVE;

    private WrapperConfig() {
    }

    public static int frameRate(android.content.Context context) {
        int saved = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                .getInt(KEY_FRAME_RATE, 60);
        return saved == 30 ? 30 : 60;
    }

    public static boolean showFps(android.content.Context context) {
        return context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                .getBoolean(KEY_SHOW_FPS, false);
    }

    public static boolean fullCutscenes(android.content.Context context) {
        return context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                .getBoolean(KEY_FULL_CUTSCENES, false);
    }

    public static String envVars(GamePreset preset, boolean mali) {
        String envVars = preset.envVars() + " WINEDLLOVERRIDES=" + DLL_OVERRIDES;
        if (mali) envVars += " " + MaliProfile.envVars();
        return envVars;
    }

    public static String drives(String absoluteGamePath) {
        return "D:" + absoluteGamePath;
    }

    public static String winComponents() {
        return Container.DEFAULT_WINCOMPONENTS;
    }

    public static String cpuList() {
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < cores; i++) {
                if (sb.length() > 0) sb.append(",");
                sb.append(i);
            }
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cores; i++) {
            if (sb.length() > 0) sb.append(",");
            sb.append(i);
        }
        return sb.toString();
    }
}
