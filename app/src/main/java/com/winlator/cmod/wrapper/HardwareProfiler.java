package com.winlator.cmod.wrapper;

import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.os.Build;
import android.util.Log;

import com.winlator.cmod.core.GPUInformation;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HardwareProfiler {
    private static final String TAG = "YakuzaProfiler";
    private static final Pattern ADRENO_PATTERN = Pattern.compile("adreno[^0-9]*(\\d{3})");
    private static final Pattern SNAPDRAGON_PATTERN = Pattern.compile(
            "qualcomm|snapdragon|adreno|qcom|kalama|waipio|taro|pineapple|lahaina|crow|\\bsm\\d{4}|\\bmsm\\d{4}|\\bsdm\\d{3}|\\bapq\\d{4}|\\bsdx\\d{2}");
    private static final Pattern MALI_GPU_PATTERN = Pattern.compile("mali|immortalis|valhall|bifrost|midgard");
    private static final Pattern MALI_SOC_PATTERN = Pattern.compile("mediatek|dimensity|helio|\\bmt\\d{4}");

    public static final class Detection {
        public final String soc;
        public final String gpu;
        public final GamePreset autoPreset;
        public final int adrenoModel;
        public final boolean adreno;
        public final boolean mali;

        Detection(String soc, String gpu, GamePreset autoPreset, int adrenoModel, boolean adreno, boolean mali) {
            this.soc = soc;
            this.gpu = gpu;
            this.autoPreset = autoPreset;
            this.adrenoModel = adrenoModel;
            this.adreno = adreno;
            this.mali = mali;
        }

        public boolean isLowTierAdreno() {
            switch (adrenoModel) {
                case 610:
                case 612:
                case 616:
                case 618:
                case 619:
                case 620:
                case 642:
                    return true;
                default:
                    return false;
            }
        }
    }

    private HardwareProfiler() {
    }

    public static Detection detect() {
        String soc = readSoc();
        String gpu = queryVulkanRenderer();
        if (gpu.isEmpty()) gpu = queryGlRenderer();
        if (gpu.isEmpty()) gpu = Build.HARDWARE;
        String signature = signature(soc, gpu);
        int adrenoModel = parseAdrenoModel(signature);
        boolean adreno = adrenoModel > 0 || signature.contains("adreno") || signature.contains("qualcomm");
        boolean mali = detectMali(signature, adreno);
        return new Detection(pretty(soc), pretty(gpu), classify(signature, adrenoModel, adreno), adrenoModel, adreno, mali);
    }

    private static String readSoc() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            String soc = safe(Build.SOC_MODEL);
            if (!soc.isEmpty()) return soc;
        }
        String hardware = safe(Build.HARDWARE);
        if (!hardware.isEmpty()) return hardware;
        String board = safe(Build.BOARD);
        if (!board.isEmpty()) return board;
        return safe(Build.MANUFACTURER) + " " + safe(Build.MODEL);
    }

    private static String queryVulkanRenderer() {
        try {
            String renderer = GPUInformation.getRenderer();
            return renderer == null ? "" : renderer.trim();
        } catch (Throwable error) {
            Log.w(TAG, "Vulkan renderer query failed", error);
            return "";
        }
    }

    private static String queryGlRenderer() {
        EGLDisplay display = EGL14.EGL_NO_DISPLAY;
        EGLContext context = EGL14.EGL_NO_CONTEXT;
        EGLSurface surface = EGL14.EGL_NO_SURFACE;
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            if (display == EGL14.EGL_NO_DISPLAY) return "";

            int[] version = new int[2];
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) return "";

            int[] configAttributes = {
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_NONE
            };
            EGLConfig[] configs = new EGLConfig[1];
            int[] configCount = new int[1];
            if (!EGL14.eglChooseConfig(display, configAttributes, 0, configs, 0, 1, configCount, 0) || configCount[0] == 0) {
                return "";
            }

            int[] contextAttributes = {EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE};
            context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, contextAttributes, 0);
            if (context == EGL14.EGL_NO_CONTEXT) return "";

            int[] surfaceAttributes = {EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE};
            surface = EGL14.eglCreatePbufferSurface(display, configs[0], surfaceAttributes, 0);
            if (surface == EGL14.EGL_NO_SURFACE) return "";

            if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return "";

            String renderer = GLES20.glGetString(GLES20.GL_RENDERER);
            String vendor = GLES20.glGetString(GLES20.GL_VENDOR);
            StringBuilder result = new StringBuilder();
            if (renderer != null) result.append(renderer.trim());
            if (vendor != null && !vendor.trim().isEmpty()) {
                if (result.length() > 0) result.append(" / ");
                result.append(vendor.trim());
            }
            return result.toString();
        } catch (Throwable error) {
            Log.w(TAG, "OpenGL renderer query failed", error);
            return "";
        } finally {
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface);
                if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context);
                EGL14.eglTerminate(display);
            }
        }
    }

    private static String signature(String soc, String gpu) {
        return (soc + " " + gpu + " " + Build.MANUFACTURER + " " + Build.BRAND + " "
                + Build.HARDWARE + " " + Build.BOARD + " " + Build.DEVICE).toLowerCase(Locale.ENGLISH);
    }

    private static int parseAdrenoModel(String signature) {
        Matcher matcher = ADRENO_PATTERN.matcher(signature);
        if (!matcher.find()) return 0;
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    private static GamePreset classify(String signature, int adrenoModel, boolean adreno) {
        if (signature.contains("mali") || signature.contains("exynos") || signature.contains("tensor")
                || signature.contains("xclipse") || signature.contains("powervr")
                || signature.contains("immortalis") || signature.contains("dimensity")) {
            return GamePreset.COMPATIBILITY;
        }

        if (adrenoModel >= 800) return GamePreset.HIGH;
        if (adrenoModel >= 600) return GamePreset.BALANCED;
        if (adrenoModel > 0) return GamePreset.COMPATIBILITY;

        if (signature.contains("snapdragon 8") || signature.contains("sm8550")
                || signature.contains("sm8650") || signature.contains("sm8750")) {
            return GamePreset.HIGH;
        }
        if (adreno) return GamePreset.BALANCED;
        return GamePreset.COMPATIBILITY;
    }

    private static boolean detectMali(String signature, boolean adreno) {
        if (adreno) return false;
        if (SNAPDRAGON_PATTERN.matcher(signature).find()) return false;
        if (signature.contains("xclipse") || signature.contains("radeon") || signature.contains("powervr")) return false;
        if (MALI_GPU_PATTERN.matcher(signature).find()) return true;
        if (MALI_SOC_PATTERN.matcher(signature).find()) return true;
        return signature.contains("exynos") || signature.contains("tensor");
    }

    private static String pretty(String value) {
        String result = safe(value).replace('_', ' ').trim();
        return result.isEmpty() ? "Unknown" : result;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
