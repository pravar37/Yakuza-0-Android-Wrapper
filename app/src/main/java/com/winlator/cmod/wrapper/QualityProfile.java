package com.winlator.cmod.wrapper;

public enum QualityProfile {
    P720_PERFORMANCE("720p Performance", "960x540", 0, 0, 0, 1, 0),
    P720_BALANCED("720p Balanced", "1280x720", 1, 1, 1, 2, 1),
    P720_ULTRA("720p Ultra", "1600x900", 2, 2, 2, 4, 2),
    P1080_PERFORMANCE("1080p Performance", "1440x810", 0, 0, 1, 2, 1),
    P1080_BALANCED("1080p Balanced", "1920x1080", 1, 1, 1, 3, 1),
    P1080_ULTRA("1080p Ultra", "1920x1080", 2, 2, 2, 4, 2);

    public final String label;
    public final String screenSize;
    public final int shadows;
    public final int ssao;
    public final int aa;
    public final int textureFiltering;
    public final int geometryDetail;

    QualityProfile(String label, String screenSize, int shadows, int ssao, int aa,
                   int textureFiltering, int geometryDetail) {
        this.label = label;
        this.screenSize = screenSize;
        this.shadows = shadows;
        this.ssao = ssao;
        this.aa = aa;
        this.textureFiltering = textureFiltering;
        this.geometryDetail = geometryDetail;
    }

    public static QualityProfile fromKey(String key) {
        if (key != null) {
            for (QualityProfile profile : values()) {
                if (profile.name().equals(key)) return profile;
            }
        }
        return null;
    }

    public static QualityProfile defaultFor(HardwareProfiler.Detection detection, GamePreset tier) {
        if (detection == null) return P720_PERFORMANCE;
        if (detection.mali || tier == GamePreset.COMPATIBILITY || detection.isLowTierAdreno()) return P720_PERFORMANCE;
        if (detection.adrenoModel >= 800) return P1080_BALANCED;
        return P720_BALANCED;
    }

    public String[][] graphicsIni(String resolution, int frameRate, boolean showFps, boolean fullCutscenes) {
        String width = resolution;
        String height = resolution;
        int split = resolution.indexOf('x');
        if (split > 0) {
            width = resolution.substring(0, split);
            height = resolution.substring(split + 1);
        }
        return new String[][]{
                {"Resolution", resolution},
                {"ResolutionX", width},
                {"ResolutionY", height},
                {"WindowSizeX", width},
                {"WindowSizeY", height},
                {"Windowed", "1"},
                {"VSync", "1"},
                {"VSyncEnabled", "1"},
                {"MaxFPS", String.valueOf(frameRate)},
                {"ShowFPS", showFps ? "1" : "0"},
                {"FullFramerateCutscenes", fullCutscenes ? "1" : "0"},
                {"RenderScale", "1.000"},
                {"Shadows", String.valueOf(shadows)},
                {"ShadowQuality", String.valueOf(shadows)},
                {"SSAO", String.valueOf(ssao)},
                {"AA", String.valueOf(aa)},
                {"FXAAQuality", String.valueOf(aa)},
                {"TextureFiltering", String.valueOf(textureFiltering)},
                {"GeometryDetail", String.valueOf(geometryDetail)},
                {"GeometryQuality", String.valueOf(geometryDetail)}
        };
    }

    public String summary(String resolution, int frameRate) {
        return resolution + "  \u00b7  " + frameRate + " FPS  \u00b7  Shadows " + shadows
                + "  \u00b7  SSAO " + ssao + "  \u00b7  AA " + aa;
    }
}
