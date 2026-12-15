package com.winlator.cmod.wrapper;

import com.winlator.cmod.core.DefaultVersion;

public final class DeviceProfile {
    public static final String SYSTEM_DRIVER = "System";
    public static final String GRAPHICS_DRIVER = "wrapper";
    public static final boolean RUNTIME_SUPPORTS_TURNIP = false;

    public final String soc;
    public final String gpu;
    public final GamePreset tier;
    public final boolean turnip;
    public final String driverId;
    public final String driverLabel;
    public final String dxvkVersion;
    public final String resolution;
    public final boolean mali;

    private DeviceProfile(String soc, String gpu, GamePreset tier, boolean turnip, String driverId,
                          String driverLabel, String dxvkVersion, String resolution, boolean mali) {
        this.soc = soc;
        this.gpu = gpu;
        this.tier = tier;
        this.turnip = turnip;
        this.driverId = driverId;
        this.driverLabel = driverLabel;
        this.dxvkVersion = dxvkVersion;
        this.resolution = resolution;
        this.mali = mali;
    }

    public static DeviceProfile create(HardwareProfiler.Detection detection, String installedDriverId, GamePreset override) {
        if (detection.mali) {
            GamePreset maliTier = override == null || override == GamePreset.AUTO ? GamePreset.COMPATIBILITY : override;
            return new DeviceProfile(detection.soc, detection.gpu, maliTier, false, SYSTEM_DRIVER,
                    "System Vulkan (Mali)", MaliProfile.DXVK_VERSION, MaliProfile.RESOLUTION, true);
        }
        GamePreset tier = override == null || override == GamePreset.AUTO ? detection.autoPreset : override;
        boolean wantsTurnip = detection.adreno && tier != GamePreset.COMPATIBILITY && RUNTIME_SUPPORTS_TURNIP;
        boolean turnip = wantsTurnip && installedDriverId != null && !installedDriverId.isEmpty();

        String driverId = turnip ? installedDriverId : SYSTEM_DRIVER;
        String driverLabel;
        if (turnip) {
            driverLabel = "Turnip AIO";
        } else if (wantsTurnip) {
            driverLabel = "System Vulkan (fallback)";
        } else {
            driverLabel = "System Vulkan";
        }

        boolean lowTier = detection.isLowTierAdreno();
        String dxvkVersion;
        String resolution;
        if (tier == GamePreset.COMPATIBILITY) {
            dxvkVersion = "1.10.3";
            resolution = "960x540";
        } else if (tier == GamePreset.HIGH) {
            dxvkVersion = "1.10.3";
            resolution = "1280x720";
        } else {
            dxvkVersion = "1.10.3";
            resolution = lowTier ? "960x540" : "1280x720";
        }

        return new DeviceProfile(detection.soc, detection.gpu, tier, turnip, driverId, driverLabel, dxvkVersion, resolution, false);
    }

    public String graphicsDriver() {
        if (mali) return MaliProfile.graphicsDriver();
        return GRAPHICS_DRIVER;
    }

    public String graphicsDriverConfig() {
        if (mali) return MaliProfile.graphicsDriverConfig();
        return "version=" + driverId
                + ";blacklistedExtensions=;maxDeviceMemory=0"
                + ";adrenotoolsTurnip=" + (turnip ? "1" : "0")
                + ";frameSync=Normal";
    }

    public String dxwrapperConfig() {
        if (mali) return MaliProfile.dxwrapperConfig(tier);
        return "version=" + dxvkVersion
                + ",framerate=" + tier.dxvkFrameRate()
                + ",maxDeviceMemory=0,async=0,asyncCache=0"
                + ",vkd3dVersion=" + DefaultVersion.VKD3D + ",vkd3dLevel=12_1"
                + ",dxgi=1";
    }

    public String driverStatus() {
        return driverLabel + " \u00b7 DXVK " + dxvkVersion;
    }

    public String summary() {
        return "DXVK " + dxvkVersion + "  \u00b7  " + resolution + "  \u00b7  Box64 " + tier.box64Preset();
    }
}
