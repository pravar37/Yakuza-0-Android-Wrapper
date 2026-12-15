package com.winlator.cmod.wrapper;

import com.winlator.cmod.box86_64.Box86_64Preset;

public enum GamePreset {
    AUTO("Auto (Recommended)"),
    HIGH("High - Adreno Flagship"),
    BALANCED("Balanced - Adreno Midrange"),
    COMPATIBILITY("Compatibility - Mali / Exynos / Tensor");

    public final String label;

    private static int frameRate = 60;

    GamePreset(String label) {
        this.label = label;
    }

    public static GamePreset fromKey(String key) {
        if (key != null) {
            for (GamePreset preset : values()) {
                if (preset.name().equals(key)) return preset;
            }
        }
        return AUTO;
    }

    public String box64Preset() {
        return Box86_64Preset.STABILITY;
    }

    public String box64BigBlock() {
        switch (this) {
            case COMPATIBILITY:
                return "1";
            case HIGH:
            case BALANCED:
            default:
                return "2";
        }
    }

    public String box64SafeFlags() {
        switch (this) {
            case COMPATIBILITY:
                return "2";
            default:
                return "1";
        }
    }

    public static void setFrameRate(int fps) {
        frameRate = fps == 30 ? 30 : 60;
    }

    public static int frameRate() {
        return frameRate;
    }

    public String dxvkFrameRate() {
        return String.valueOf(frameRate);
    }

    public String envVars() {
        String base = "WINEESYNC=1 WINEFSYNC=1 DXVK_HUD=0 DXVK_STATE_CACHE=1 MESA_GLTHREAD=true mesa_glthread=true "
                + "BOX64_DYNAREC_STRONGMEM=3 BOX64_AVX=0 BOX64_DYNAREC_FASTNAN=1 BOX64_DYNAREC_SAFEFLAGS=" + box64SafeFlags()
                + " BOX64_DYNAREC_CALLRET=1 BOX64_DYNAREC_WAIT=1 BOX64_DYNAREC_BIGBLOCK=" + box64BigBlock()
                + " PULSE_LATENCY_MSEC=120 DXVK_FRAME_RATE=0"
                + " MESA_VK_WSI_PRESENT_MODE=fifo";
        if (this == COMPATIBILITY) {
            return base + " MESA_SHADER_CACHE_DISABLE=false";
        }
        return base + " MESA_SHADER_CACHE_MAX_SIZE=512MB";
    }

    public String tierName() {
        switch (this) {
            case HIGH:
                return "Flagship";
            case BALANCED:
                return "Midrange";
            case COMPATIBILITY:
                return "Compatibility";
            default:
                return "Auto";
        }
    }
}
