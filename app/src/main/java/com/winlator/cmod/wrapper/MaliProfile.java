package com.winlator.cmod.wrapper;

import com.winlator.cmod.core.DefaultVersion;

public final class MaliProfile {
    public static final String GRAPHICS_DRIVER = "wrapper-mali";
    public static final String DRIVER_VERSION = "System";
    public static final String DXVK_VERSION = "1.11.1-sarek";
    public static final String RESOLUTION = "1280x720";
    public static final String BLOCKED_EXTENSIONS = "VK_EXT_extended_dynamic_state";
    public static final String BCN_EMULATION = "FORCE_BCN_EMULATION=1";

    public static final String[][] GRAPHICS_INI_DEFAULTS = {
            {"Windowed", "1"},
            {"RenderScale", "1.000"},
            {"Shadows", "0"},
            {"SSAO", "0"},
            {"AA", "0"}
    };

    private MaliProfile() {
    }

    public static String graphicsDriver() {
        return GRAPHICS_DRIVER;
    }

    public static String envVars() {
        return BCN_EMULATION;
    }

    public static String graphicsDriverConfig() {
        return "version=" + DRIVER_VERSION
                + ";blacklistedExtensions=" + BLOCKED_EXTENSIONS
                + ";maxDeviceMemory=0"
                + ";adrenotoolsTurnip=0"
                + ";frameSync=Normal";
    }

    public static String dxwrapperConfig(GamePreset tier) {
        return "version=" + DXVK_VERSION
                + ",framerate=" + tier.dxvkFrameRate()
                + ",maxDeviceMemory=0,async=0,asyncCache=0"
                + ",vkd3dVersion=" + DefaultVersion.VKD3D + ",vkd3dLevel=12_1"
                + ",dxgi=1";
    }
}
