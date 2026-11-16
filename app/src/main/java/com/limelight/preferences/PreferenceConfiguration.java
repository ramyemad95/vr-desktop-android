package com.limelight.preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.pm.PackageManager;
import android.os.Build;
import android.preference.PreferenceManager;
import android.view.Display;

import com.limelight.R;
import com.limelight.nvstream.jni.MoonBridge;
import com.limelight.vr.FramePacer;
import com.limelight.vr.PcDisplayMode;
import com.limelight.vr.StereoMode;

public class PreferenceConfiguration {
    public enum FormatOption {
        AUTO,
        FORCE_AV1,
        FORCE_HEVC,
        FORCE_H264,
    };

    public enum AnalogStickForScrolling {
        NONE,
        RIGHT,
        LEFT
    }

    private static final String LEGACY_RES_FPS_PREF_STRING = "list_resolution_fps";
    private static final String LEGACY_ENABLE_51_SURROUND_PREF_STRING = "checkbox_51_surround";

    static final String RESOLUTION_PREF_STRING = "list_resolution";
    static final String FPS_PREF_STRING = "list_fps";
    static final String BITRATE_PREF_STRING = "seekbar_bitrate_kbps";
    private static final String BITRATE_PREF_OLD_STRING = "seekbar_bitrate";
    private static final String STRETCH_PREF_STRING = "checkbox_stretch_video";
    private static final String SOPS_PREF_STRING = "checkbox_enable_sops";
    private static final String DISABLE_TOASTS_PREF_STRING = "checkbox_disable_warnings";
    private static final String HOST_AUDIO_PREF_STRING = "checkbox_host_audio";
    private static final String DEADZONE_PREF_STRING = "seekbar_deadzone";
    private static final String OSC_OPACITY_PREF_STRING = "seekbar_osc_opacity";
    private static final String LANGUAGE_PREF_STRING = "list_languages";
    private static final String SMALL_ICONS_PREF_STRING = "checkbox_small_icon_mode";
    private static final String MULTI_CONTROLLER_PREF_STRING = "checkbox_multi_controller";
    static final String AUDIO_CONFIG_PREF_STRING = "list_audio_config";
    private static final String USB_DRIVER_PREF_SRING = "checkbox_usb_driver";
    private static final String VIDEO_FORMAT_PREF_STRING = "video_format";
    private static final String ONSCREEN_CONTROLLER_PREF_STRING = "checkbox_show_onscreen_controls";
    private static final String ONLY_L3_R3_PREF_STRING = "checkbox_only_show_L3R3";
    private static final String SHOW_GUIDE_BUTTON_PREF_STRING = "checkbox_show_guide_button";
    private static final String LEGACY_DISABLE_FRAME_DROP_PREF_STRING = "checkbox_disable_frame_drop";
    private static final String ENABLE_HDR_PREF_STRING = "checkbox_enable_hdr";
    private static final String ENABLE_PIP_PREF_STRING = "checkbox_enable_pip";
    private static final String ENABLE_PERF_OVERLAY_STRING = "checkbox_enable_perf_overlay";
    private static final String BIND_ALL_USB_STRING = "checkbox_usb_bind_all";
    private static final String MOUSE_EMULATION_STRING = "checkbox_mouse_emulation";
    private static final String ANALOG_SCROLLING_PREF_STRING = "analog_scrolling";
    private static final String MOUSE_NAV_BUTTONS_STRING = "checkbox_mouse_nav_buttons";
    static final String UNLOCK_FPS_STRING = "checkbox_unlock_fps";
    private static final String VIBRATE_OSC_PREF_STRING = "checkbox_vibrate_osc";
    private static final String VIBRATE_FALLBACK_PREF_STRING = "checkbox_vibrate_fallback";
    private static final String VIBRATE_FALLBACK_STRENGTH_PREF_STRING = "seekbar_vibrate_fallback_strength";
    private static final String FLIP_FACE_BUTTONS_PREF_STRING = "checkbox_flip_face_buttons";
    private static final String TOUCHSCREEN_TRACKPAD_PREF_STRING = "checkbox_touchscreen_trackpad";
    private static final String LATENCY_TOAST_PREF_STRING = "checkbox_enable_post_stream_toast";
    private static final String FRAME_PACING_PREF_STRING = "frame_pacing";
    private static final String ABSOLUTE_MOUSE_MODE_PREF_STRING = "checkbox_absolute_mouse_mode";
    private static final String ENABLE_AUDIO_FX_PREF_STRING = "checkbox_enable_audiofx";
    private static final String REDUCE_REFRESH_RATE_PREF_STRING = "checkbox_reduce_refresh_rate";
    private static final String VR_MODE_PREF_STRING = "checkbox_vr_mode";
    private static final String VR_VIEWER_PREF_STRING = "list_vr_viewer";
    private static final String VR_SCREEN_SIZE_PREF_STRING = "seekbar_vr_screen_size";
    private static final String VR_HEAD_TRACKING_PREF_STRING = "checkbox_vr_head_tracking";
    private static final String VR_REFRESH_RATE_PREF_STRING = "list_vr_refresh_rate";
    private static final String VR_STATS_PANEL_PREF_STRING = "checkbox_vr_stats_panel";
    private static final String FRAME_LOG_PREF_STRING = "checkbox_frame_log";
    private static final String VR_SHARPNESS_PREF_STRING = "seekbar_vr_sharpness";
    private static final String VR_RECENTER_VERTICAL_PREF_STRING = "checkbox_vr_recenter_vertical";
    private static final String VR_LENS_DISTANCE_PREF_STRING = "list_vr_lens_distance";
    private static final String VR_SCREEN_DISTANCE_PREF_STRING = "list_vr_screen_distance";
    private static final String VR_MATCH_PC_RESOLUTION_PREF_STRING = "checkbox_vr_match_pc_resolution";
    private static final String VR_FC27_MODE_PREF_STRING = "checkbox_vr_fc27_mode";
    private static final String VR_COLOR_SPACE_PREF_STRING = "list_vr_color_space";
    private static final String VR_SMOOTH_VIDEO_PREF_STRING = "list_vr_smooth_video";
    private static final String VR_BRIGHTNESS_PREF_STRING = "list_vr_brightness";
    private static final String VR_HDR_SCREEN_PREF_STRING = "checkbox_vr_hdr_screen";
    private static final String VR_HDR_HIGHLIGHTS_PREF_STRING = "list_vr_hdr_highlights";
    private static final String VR_ANTI_SCREEN_DOOR_PREF_STRING = "checkbox_vr_anti_screen_door";
    private static final String VR_HQ_SCALING_PREF_STRING = "checkbox_vr_hq_scaling";
    private static final String VR_SMOOTH_GRADIENTS_PREF_STRING = "checkbox_vr_smooth_gradients";
    private static final String VR_LOW_PERSISTENCE_PREF_STRING = "checkbox_vr_low_persistence";
    private static final String VR_LINEAR_LIGHT_PREF_STRING = "checkbox_vr_linear_light";
    private static final String VR_BLACK_SURROUNDINGS_PREF_STRING = "checkbox_vr_black_surroundings";
    private static final String VR_AI_3D_PREF_STRING = "checkbox_vr_ai_3d";
    private static final String VR_AI_3D_DEPTH_PREF_STRING = "seekbar_vr_ai_3d_depth";
    private static final String VR_SOFTNESS_PREF_STRING = "seekbar_vr_softness";
    private static final String VR_HALVE_FRAME_PREF_STRING = "checkbox_vr_halve_frame";
    private static final String VR_ULTIMATE_QUALITY_PREF_STRING = "checkbox_vr_ultimate_quality";
    private static final String VR_3D_MODE_PREF_STRING = "list_vr_3d_mode";
    private static final String VR_HDR_WHITE_PREF_STRING = "list_vr_hdr_white";
    private static final String VR_HDR_COMPRESSION_PREF_STRING = "list_vr_hdr_compression";
    private static final String VR_COLOR_PREF_STRING = "seekbar_vr_color";
    private static final String VR_CONTRAST_PREF_STRING = "list_vr_contrast";
    private static final String VR_SHADOWS_PREF_STRING = "seekbar_vr_shadows";
    private static final String FULL_RANGE_PREF_STRING = "checkbox_full_range";
    private static final String GAMEPAD_TOUCHPAD_AS_MOUSE_PREF_STRING = "checkbox_gamepad_touchpad_as_mouse";
    private static final String GAMEPAD_MOTION_SENSORS_PREF_STRING = "checkbox_gamepad_motion_sensors";
    private static final String GAMEPAD_MOTION_FALLBACK_PREF_STRING = "checkbox_gamepad_motion_fallback";

    static final String DEFAULT_RESOLUTION = "3840x2160"; // VR Desktop: the PC's 4K desktop
    static final String DEFAULT_FPS = "60";
    private static final boolean DEFAULT_STRETCH = false;
    private static final boolean DEFAULT_SOPS = true;
    private static final boolean DEFAULT_DISABLE_TOASTS = false;
    private static final boolean DEFAULT_HOST_AUDIO = false;
    private static final int DEFAULT_DEADZONE = 7;
    private static final int DEFAULT_OPACITY = 90;
    public static final String DEFAULT_LANGUAGE = "default";
    private static final boolean DEFAULT_MULTI_CONTROLLER = true;
    private static final boolean DEFAULT_USB_DRIVER = true;
    private static final String DEFAULT_VIDEO_FORMAT = "forceh265"; // VR Desktop: HEVC, needed for HDR

    private static final boolean ONSCREEN_CONTROLLER_DEFAULT = false;
    private static final boolean ONLY_L3_R3_DEFAULT = false;
    private static final boolean SHOW_GUIDE_BUTTON_DEFAULT = true;
    private static final boolean DEFAULT_ENABLE_HDR = true; // VR Desktop: tone-mapped in the VR view
    private static final boolean DEFAULT_ENABLE_PIP = false;
    private static final boolean DEFAULT_ENABLE_PERF_OVERLAY = false;
    private static final boolean DEFAULT_BIND_ALL_USB = false;
    private static final boolean DEFAULT_MOUSE_EMULATION = true;
    private static final String DEFAULT_ANALOG_STICK_FOR_SCROLLING = "right";
    private static final boolean DEFAULT_MOUSE_NAV_BUTTONS = false;
    private static final boolean DEFAULT_UNLOCK_FPS = false;
    private static final boolean DEFAULT_VIBRATE_OSC = true;
    private static final boolean DEFAULT_VIBRATE_FALLBACK = false;
    private static final int DEFAULT_VIBRATE_FALLBACK_STRENGTH = 100;
    private static final boolean DEFAULT_FLIP_FACE_BUTTONS = false;
    private static final boolean DEFAULT_TOUCHSCREEN_TRACKPAD = true;
    private static final String DEFAULT_AUDIO_CONFIG = "2"; // Stereo
    private static final boolean DEFAULT_LATENCY_TOAST = false;
    private static final String DEFAULT_FRAME_PACING = "latency";
    private static final boolean DEFAULT_ABSOLUTE_MOUSE_MODE = false;
    private static final boolean DEFAULT_ENABLE_AUDIO_FX = false;
    private static final boolean DEFAULT_REDUCE_REFRESH_RATE = false;
    private static final boolean DEFAULT_FULL_RANGE = false;
    private static final boolean DEFAULT_GAMEPAD_TOUCHPAD_AS_MOUSE = false;
    private static final boolean DEFAULT_GAMEPAD_MOTION_SENSORS = true;
    private static final boolean DEFAULT_GAMEPAD_MOTION_FALLBACK = false;

    public static final int FRAME_PACING_MIN_LATENCY = 0;
    public static final int FRAME_PACING_BALANCED = 1;
    public static final int FRAME_PACING_CAP_FPS = 2;
    public static final int FRAME_PACING_MAX_SMOOTHNESS = 3;

    public static final String RES_360P = "640x360";
    public static final String RES_480P = "854x480";
    public static final String RES_720P = "1280x720";
    public static final String RES_1080P = "1920x1080";
    public static final String RES_1440P = "2560x1440";
    public static final String RES_4K = "3840x2160";
    public static final String RES_NATIVE = "Native";

    public int width, height, fps;
    public int bitrate;
    public FormatOption videoFormat;
    public int deadzonePercentage;
    public int oscOpacity;
    public boolean stretchVideo, enableSops, playHostAudio, disableWarnings;
    public String language;
    public boolean smallIconMode, multiController, usbDriver, flipFaceButtons;
    public boolean onscreenController;
    public boolean onlyL3R3;
    public boolean showGuideButton;
    public boolean enableHdr;
    public boolean enablePip;
    public boolean vrMode;
    public String vrViewer;
    public int vrScreenSizeDegrees;
    public boolean vrHeadTracking;
    public int vrRefreshRate; // Hz, or 0 for the highest the display offers
    public boolean vrStatsPanel;
    public boolean frameLog; // Record every frame's timing (and why it stuttered) to a file on the phone
    public int vrSharpness; // Percent
    public boolean vrRecenterVertically;
    public int vrLensDistanceMm; // 0 for the viewer's own
    public float vrScreenDistanceMm; // 0 for the viewer's own; half-millimeter steps
    public boolean vrMatchPcResolution;
    public boolean vrFc27Mode; // A fixed 1080p HDR stream for EA SPORTS FC 27
    public boolean vrNativeColors; // HDR in the panel's own color range (Display P3) instead of sRGB
    public int vrSmoothVideoFrames; // Frames of buffer for even frame pacing in VR; 0 shows each frame at once, FramePacer.AUTO adapts
    public int vrBrightnessPercent; // Screen brightness while streaming in VR; 0 leaves it to the system
    public boolean vrHdrScreen; // Draw HDR to the phone's HDR screen instead of converting it to SDR
    public float vrHdrPeakNits; // HDR screen: the brightness whites are limited to, or 0 for as the game sends them
    public boolean vrAntiScreenDoor; // Soften color detail to the panel's red/blue resolution, keep brightness sharp
    public int vrSoftness; // Percent; how coarse a version of the frame each screen pixel reads
    public boolean vrUltimateQuality; // Picture quality before speed and battery; forces the settings below
    public boolean vrHalveFrame; // Halve a stream much larger than an eye's screen before drawing it
    public boolean vrHqScaling; // Four samples per pixel and built-in sharpening when scaling the picture
    public boolean vrSmoothGradients; // Dither shades between the screen's steps instead of rounding them
    public boolean vrLowPersistence; // Light the picture every other refresh on a 120 Hz screen, black in between
    public boolean vrLinearLight; // Shrink the picture by averaging its pixels' light instead of their coded values
    public boolean vrBlackSurroundings; // Nothing lit around the virtual screen
    public boolean vrAi3d; // Depth for any picture, from the PC host app's depth maps
    public int vrAi3dDepthPercent; // How strong that depth is
    public StereoMode vrStereoMode; // 3D Mode: how a 3D frame is split between the eyes
    public float vrHdrWhiteNits; // HDR brightness that becomes the phone's white
    public float vrHdrKnee; // Where highlight compression starts, relative to white
    public int vrColorPercent; // Saturation; 100 is accurate
    public float vrContrastGamma; // Display gamma to imitate; 2.2 is the phone's own
    public int vrShadowsPercent; // Shadow detail: how much the dark tones are lifted; 0 is the picture as sent
    public boolean enablePerfOverlay;
    public boolean enableLatencyToast;
    public boolean bindAllUsb;
    public boolean mouseEmulation;
    public AnalogStickForScrolling analogStickForScrolling;
    public boolean mouseNavButtons;
    public boolean unlockFps;
    public boolean vibrateOsc;
    public boolean vibrateFallbackToDevice;
    public int vibrateFallbackToDeviceStrength;
    public boolean touchscreenTrackpad;
    public MoonBridge.AudioConfiguration audioConfiguration;
    public int framePacing;
    public boolean absoluteMouseMode;
    public boolean enableAudioFx;
    public boolean reduceRefreshRate;
    public boolean fullRange;
    public boolean gamepadMotionSensors;
    public boolean gamepadTouchpadAsMouse;
    public boolean gamepadMotionSensorsFallbackToDevice;

    public static boolean isNativeResolution(int width, int height) {
        // It's not a native resolution if it matches an existing resolution option
        if (width == 640 && height == 360) {
            return false;
        }
        else if (width == 854 && height == 480) {
            return false;
        }
        else if (width == 1280 && height == 720) {
            return false;
        }
        else if (width == 1920 && height == 1080) {
            return false;
        }
        else if (width == 2560 && height == 1440) {
            return false;
        }
        else if (width == 3840 && height == 2160) {
            return false;
        }

        return true;
    }

    // If we have a screen that has semi-square dimensions, we may want to change our behavior
    // to allow any orientation and vertical+horizontal resolutions.
    public static boolean isSquarishScreen(int width, int height) {
        float longDim = Math.max(width, height);
        float shortDim = Math.min(width, height);

        // We just put the arbitrary cutoff for a square-ish screen at 1.3
        return longDim / shortDim < 1.3f;
    }

    public static boolean isSquarishScreen(Display display) {
        int width, height;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            width = display.getMode().getPhysicalWidth();
            height = display.getMode().getPhysicalHeight();
        }
        else {
            width = display.getWidth();
            height = display.getHeight();
        }

        return isSquarishScreen(width, height);
    }

    private static String convertFromLegacyResolutionString(String resString) {
        if (resString.equalsIgnoreCase("360p")) {
            return RES_360P;
        }
        else if (resString.equalsIgnoreCase("480p")) {
            return RES_480P;
        }
        else if (resString.equalsIgnoreCase("720p")) {
            return RES_720P;
        }
        else if (resString.equalsIgnoreCase("1080p")) {
            return RES_1080P;
        }
        else if (resString.equalsIgnoreCase("1440p")) {
            return RES_1440P;
        }
        else if (resString.equalsIgnoreCase("4K")) {
            return RES_4K;
        }
        else {
            // Should be unreachable
            return RES_720P;
        }
    }

    private static int getWidthFromResolutionString(String resString) {
        return Integer.parseInt(resString.split("x")[0]);
    }

    private static int getHeightFromResolutionString(String resString) {
        return Integer.parseInt(resString.split("x")[1]);
    }

    private static String getResolutionString(int width, int height) {
        switch (height) {
            case 360:
                return RES_360P;
            case 480:
                return RES_480P;
            default:
            case 720:
                return RES_720P;
            case 1080:
                return RES_1080P;
            case 1440:
                return RES_1440P;
            case 2160:
                return RES_4K;
        }
    }

    public static int getDefaultBitrate(String resString, String fpsString) {
        int width = getWidthFromResolutionString(resString);
        int height = getHeightFromResolutionString(resString);
        int fps = Integer.parseInt(fpsString);

        // This logic is shamelessly stolen from Moonlight Qt:
        // https://github.com/moonlight-stream/moonlight-qt/blob/master/app/settings/streamingpreferences.cpp

        // Don't scale bitrate linearly beyond 60 FPS. It's definitely not a linear
        // bitrate increase for frame rate once we get to values that high.
        double frameRateFactor = (fps <= 60 ? fps : (Math.sqrt(fps / 60.f) * 60.f)) / 30.f;

        // TODO: Collect some empirical data to see if these defaults make sense.
        // We're just using the values that the Shield used, as we have for years.
        int[] pixelVals = {
            640 * 360,
            854 * 480,
            1280 * 720,
            1920 * 1080,
            2560 * 1440,
            3840 * 2160,
            -1,
        };
        int[] factorVals = {
            1,
            2,
            5,
            10,
            20,
            40,
            -1
        };

        // Calculate the resolution factor by linear interpolation of the resolution table
        float resolutionFactor;
        int pixels = width * height;
        for (int i = 0; ; i++) {
            if (pixels == pixelVals[i]) {
                // We can bail immediately for exact matches
                resolutionFactor = factorVals[i];
                break;
            }
            else if (pixels < pixelVals[i]) {
                if (i == 0) {
                    // Never go below the lowest resolution entry
                    resolutionFactor = factorVals[i];
                }
                else {
                    // Interpolate between the entry greater than the chosen resolution (i) and the entry less than the chosen resolution (i-1)
                    resolutionFactor = ((float)(pixels - pixelVals[i-1]) / (pixelVals[i] - pixelVals[i-1])) * (factorVals[i] - factorVals[i-1]) + factorVals[i-1];
                }
                break;
            }
            else if (pixelVals[i] == -1) {
                // Never go above the highest resolution entry
                resolutionFactor = factorVals[i-1];
                break;
            }
        }

        return (int)Math.round(resolutionFactor * frameRateFactor) * 1000;
    }

    public static boolean getDefaultSmallMode(Context context) {
        PackageManager manager = context.getPackageManager();
        if (manager != null) {
            // TVs shouldn't use small mode by default
            if (manager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)) {
                return false;
            }

            // API 21 uses LEANBACK instead of TELEVISION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                if (manager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
                    return false;
                }
            }
        }

        // Use small mode on anything smaller than a 7" tablet
        return context.getResources().getConfiguration().smallestScreenWidthDp < 500;
    }

    public static int getDefaultBitrate(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return getDefaultBitrate(
                prefs.getString(RESOLUTION_PREF_STRING, DEFAULT_RESOLUTION),
                prefs.getString(FPS_PREF_STRING, DEFAULT_FPS));
    }

    private static FormatOption getVideoFormatValue(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        String str = prefs.getString(VIDEO_FORMAT_PREF_STRING, DEFAULT_VIDEO_FORMAT);
        if (str.equals("auto")) {
            return FormatOption.AUTO;
        }
        else if (str.equals("forceav1")) {
            return FormatOption.FORCE_AV1;
        }
        else if (str.equals("forceh265")) {
            return FormatOption.FORCE_HEVC;
        }
        else if (str.equals("neverh265")) {
            return FormatOption.FORCE_H264;
        }
        else {
            // Should never get here
            return FormatOption.AUTO;
        }
    }

    private static int getFramePacingValue(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        // Migrate legacy never drop frames option to the new location
        if (prefs.contains(LEGACY_DISABLE_FRAME_DROP_PREF_STRING)) {
            boolean legacyNeverDropFrames = prefs.getBoolean(LEGACY_DISABLE_FRAME_DROP_PREF_STRING, false);
            prefs.edit()
                    .remove(LEGACY_DISABLE_FRAME_DROP_PREF_STRING)
                    .putString(FRAME_PACING_PREF_STRING, legacyNeverDropFrames ? "balanced" : "latency")
                    .apply();
        }

        String str = prefs.getString(FRAME_PACING_PREF_STRING, DEFAULT_FRAME_PACING);
        if (str.equals("latency")) {
            return FRAME_PACING_MIN_LATENCY;
        }
        else if (str.equals("balanced")) {
            return FRAME_PACING_BALANCED;
        }
        else if (str.equals("cap-fps")) {
            return FRAME_PACING_CAP_FPS;
        }
        else if (str.equals("smoothness")) {
            return FRAME_PACING_MAX_SMOOTHNESS;
        }
        else {
            // Should never get here
            return FRAME_PACING_MIN_LATENCY;
        }
    }

    private static AnalogStickForScrolling getAnalogStickForScrollingValue(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        String str = prefs.getString(ANALOG_SCROLLING_PREF_STRING, DEFAULT_ANALOG_STICK_FOR_SCROLLING);
        if (str.equals("right")) {
            return AnalogStickForScrolling.RIGHT;
        }
        else if (str.equals("left")) {
            return AnalogStickForScrolling.LEFT;
        }
        else {
            return AnalogStickForScrolling.NONE;
        }
    }

    public static void resetStreamingSettings(Context context) {
        // We consider resolution, FPS, bitrate, HDR, and video format as "streaming settings" here
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit()
                .remove(BITRATE_PREF_STRING)
                .remove(BITRATE_PREF_OLD_STRING)
                .remove(LEGACY_RES_FPS_PREF_STRING)
                .remove(RESOLUTION_PREF_STRING)
                .remove(FPS_PREF_STRING)
                .remove(VIDEO_FORMAT_PREF_STRING)
                .remove(ENABLE_HDR_PREF_STRING)
                .remove(UNLOCK_FPS_STRING)
                .remove(FULL_RANGE_PREF_STRING)
                .apply();
    }

    public static void completeLanguagePreferenceMigration(Context context) {
        // Put our language option back to default which tells us that we've already migrated it
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        prefs.edit().putString(LANGUAGE_PREF_STRING, DEFAULT_LANGUAGE).apply();
    }

    /** A list preference holding a number, or its default if it doesn't parse. */
    private static float parseFloatPref(SharedPreferences prefs, String key, String defaultValue) {
        try {
            return Float.parseFloat(prefs.getString(key, defaultValue));
        } catch (NumberFormatException | ClassCastException e) {
            return Float.parseFloat(defaultValue);
        }
    }

    public static boolean isShieldAtvFirmwareWithBrokenHdr() {
        // This particular Shield TV firmware crashes when using HDR
        // https://www.nvidia.com/en-us/geforce/forums/notifications/comment/155192/
        return Build.MANUFACTURER.equalsIgnoreCase("NVIDIA") &&
                Build.FINGERPRINT.contains("PPR1.180610.011/4079208_2235.1395");
    }

    public static PreferenceConfiguration readPreferences(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        // The VR settings' defaults are in res/values/vr_defaults.xml, which the settings screen reads too
        Resources res = context.getResources();
        PreferenceConfiguration config = new PreferenceConfiguration();

        // Migrate legacy preferences to the new locations
        if (prefs.contains(LEGACY_ENABLE_51_SURROUND_PREF_STRING)) {
            if (prefs.getBoolean(LEGACY_ENABLE_51_SURROUND_PREF_STRING, false)) {
                prefs.edit()
                        .remove(LEGACY_ENABLE_51_SURROUND_PREF_STRING)
                        .putString(AUDIO_CONFIG_PREF_STRING, "51")
                        .apply();
            }
        }

        String str = prefs.getString(LEGACY_RES_FPS_PREF_STRING, null);
        if (str != null) {
            if (str.equals("360p30")) {
                config.width = 640;
                config.height = 360;
                config.fps = 30;
            }
            else if (str.equals("360p60")) {
                config.width = 640;
                config.height = 360;
                config.fps = 60;
            }
            else if (str.equals("720p30")) {
                config.width = 1280;
                config.height = 720;
                config.fps = 30;
            }
            else if (str.equals("720p60")) {
                config.width = 1280;
                config.height = 720;
                config.fps = 60;
            }
            else if (str.equals("1080p30")) {
                config.width = 1920;
                config.height = 1080;
                config.fps = 30;
            }
            else if (str.equals("1080p60")) {
                config.width = 1920;
                config.height = 1080;
                config.fps = 60;
            }
            else if (str.equals("4K30")) {
                config.width = 3840;
                config.height = 2160;
                config.fps = 30;
            }
            else if (str.equals("4K60")) {
                config.width = 3840;
                config.height = 2160;
                config.fps = 60;
            }
            else {
                // Should never get here
                config.width = 1280;
                config.height = 720;
                config.fps = 60;
            }

            prefs.edit()
                    .remove(LEGACY_RES_FPS_PREF_STRING)
                    .putString(RESOLUTION_PREF_STRING, getResolutionString(config.width, config.height))
                    .putString(FPS_PREF_STRING, ""+config.fps)
                    .apply();
        }
        else {
            // Use the new preference location
            String resStr = prefs.getString(RESOLUTION_PREF_STRING, PreferenceConfiguration.DEFAULT_RESOLUTION);

            // Convert legacy resolution strings to the new style
            if (!resStr.contains("x")) {
                resStr = PreferenceConfiguration.convertFromLegacyResolutionString(resStr);
                prefs.edit().putString(RESOLUTION_PREF_STRING, resStr).apply();
            }

            config.width = PreferenceConfiguration.getWidthFromResolutionString(resStr);
            config.height = PreferenceConfiguration.getHeightFromResolutionString(resStr);
            config.fps = Integer.parseInt(prefs.getString(FPS_PREF_STRING, PreferenceConfiguration.DEFAULT_FPS));
        }

        if (!prefs.contains(SMALL_ICONS_PREF_STRING)) {
            // We need to write small icon mode's default to disk for the settings page to display
            // the current state of the option properly
            prefs.edit().putBoolean(SMALL_ICONS_PREF_STRING, getDefaultSmallMode(context)).apply();
        }

        if (!prefs.contains(GAMEPAD_MOTION_SENSORS_PREF_STRING) && Build.VERSION.SDK_INT == Build.VERSION_CODES.S) {
            // Android 12 has a nasty bug that causes crashes when the app touches the InputDevice's
            // associated InputDeviceSensorManager (just calling getSensorManager() is enough).
            // As a workaround, we will override the default value for the gamepad motion sensor
            // option to disabled on Android 12 to reduce the impact of this bug.
            // https://cs.android.com/android/_/android/platform/frameworks/base/+/8970010a5e9f3dc5c069f56b4147552accfcbbeb
            prefs.edit().putBoolean(GAMEPAD_MOTION_SENSORS_PREF_STRING, false).apply();
        }

        // This must happen after the preferences migration to ensure the preferences are populated
        config.bitrate = prefs.getInt(BITRATE_PREF_STRING, prefs.getInt(BITRATE_PREF_OLD_STRING, 0) * 1000);
        if (config.bitrate == 0) {
            config.bitrate = getDefaultBitrate(context);
        }

        String audioConfig = prefs.getString(AUDIO_CONFIG_PREF_STRING, DEFAULT_AUDIO_CONFIG);
        if (audioConfig.equals("71")) {
            config.audioConfiguration = MoonBridge.AUDIO_CONFIGURATION_71_SURROUND;
        }
        else if (audioConfig.equals("51")) {
            config.audioConfiguration = MoonBridge.AUDIO_CONFIGURATION_51_SURROUND;
        }
        else /* if (audioConfig.equals("2")) */ {
            config.audioConfiguration = MoonBridge.AUDIO_CONFIGURATION_STEREO;
        }

        config.videoFormat = getVideoFormatValue(context);
        config.framePacing = getFramePacingValue(context);

        config.analogStickForScrolling = getAnalogStickForScrollingValue(context);

        config.deadzonePercentage = prefs.getInt(DEADZONE_PREF_STRING, DEFAULT_DEADZONE);

        config.oscOpacity = prefs.getInt(OSC_OPACITY_PREF_STRING, DEFAULT_OPACITY);

        config.language = prefs.getString(LANGUAGE_PREF_STRING, DEFAULT_LANGUAGE);

        // Checkbox preferences
        config.disableWarnings = prefs.getBoolean(DISABLE_TOASTS_PREF_STRING, DEFAULT_DISABLE_TOASTS);
        config.enableSops = prefs.getBoolean(SOPS_PREF_STRING, DEFAULT_SOPS);
        config.stretchVideo = prefs.getBoolean(STRETCH_PREF_STRING, DEFAULT_STRETCH);
        config.playHostAudio = prefs.getBoolean(HOST_AUDIO_PREF_STRING, DEFAULT_HOST_AUDIO);
        config.smallIconMode = prefs.getBoolean(SMALL_ICONS_PREF_STRING, getDefaultSmallMode(context));
        config.multiController = prefs.getBoolean(MULTI_CONTROLLER_PREF_STRING, DEFAULT_MULTI_CONTROLLER);
        config.usbDriver = prefs.getBoolean(USB_DRIVER_PREF_SRING, DEFAULT_USB_DRIVER);
        config.onscreenController = prefs.getBoolean(ONSCREEN_CONTROLLER_PREF_STRING, ONSCREEN_CONTROLLER_DEFAULT);
        config.onlyL3R3 = prefs.getBoolean(ONLY_L3_R3_PREF_STRING, ONLY_L3_R3_DEFAULT);
        config.showGuideButton = prefs.getBoolean(SHOW_GUIDE_BUTTON_PREF_STRING, SHOW_GUIDE_BUTTON_DEFAULT);
        config.enableHdr = prefs.getBoolean(ENABLE_HDR_PREF_STRING, DEFAULT_ENABLE_HDR) && !isShieldAtvFirmwareWithBrokenHdr();
        config.enablePip = prefs.getBoolean(ENABLE_PIP_PREF_STRING, DEFAULT_ENABLE_PIP);
        config.enablePerfOverlay = prefs.getBoolean(ENABLE_PERF_OVERLAY_STRING, DEFAULT_ENABLE_PERF_OVERLAY);
        config.bindAllUsb = prefs.getBoolean(BIND_ALL_USB_STRING, DEFAULT_BIND_ALL_USB);
        config.mouseEmulation = prefs.getBoolean(MOUSE_EMULATION_STRING, DEFAULT_MOUSE_EMULATION);
        config.mouseNavButtons = prefs.getBoolean(MOUSE_NAV_BUTTONS_STRING, DEFAULT_MOUSE_NAV_BUTTONS);
        config.unlockFps = prefs.getBoolean(UNLOCK_FPS_STRING, DEFAULT_UNLOCK_FPS);
        config.vibrateOsc = prefs.getBoolean(VIBRATE_OSC_PREF_STRING, DEFAULT_VIBRATE_OSC);
        config.vibrateFallbackToDevice = prefs.getBoolean(VIBRATE_FALLBACK_PREF_STRING, DEFAULT_VIBRATE_FALLBACK);
        config.vibrateFallbackToDeviceStrength = prefs.getInt(VIBRATE_FALLBACK_STRENGTH_PREF_STRING, DEFAULT_VIBRATE_FALLBACK_STRENGTH);
        config.flipFaceButtons = prefs.getBoolean(FLIP_FACE_BUTTONS_PREF_STRING, DEFAULT_FLIP_FACE_BUTTONS);
        config.touchscreenTrackpad = prefs.getBoolean(TOUCHSCREEN_TRACKPAD_PREF_STRING, DEFAULT_TOUCHSCREEN_TRACKPAD);
        config.enableLatencyToast = prefs.getBoolean(LATENCY_TOAST_PREF_STRING, DEFAULT_LATENCY_TOAST);
        config.absoluteMouseMode = prefs.getBoolean(ABSOLUTE_MOUSE_MODE_PREF_STRING, DEFAULT_ABSOLUTE_MOUSE_MODE);
        config.enableAudioFx = prefs.getBoolean(ENABLE_AUDIO_FX_PREF_STRING, DEFAULT_ENABLE_AUDIO_FX);
        config.reduceRefreshRate = prefs.getBoolean(REDUCE_REFRESH_RATE_PREF_STRING, DEFAULT_REDUCE_REFRESH_RATE);
        config.fullRange = prefs.getBoolean(FULL_RANGE_PREF_STRING, DEFAULT_FULL_RANGE);
        config.gamepadTouchpadAsMouse = prefs.getBoolean(GAMEPAD_TOUCHPAD_AS_MOUSE_PREF_STRING, DEFAULT_GAMEPAD_TOUCHPAD_AS_MOUSE);
        config.gamepadMotionSensors = prefs.getBoolean(GAMEPAD_MOTION_SENSORS_PREF_STRING, DEFAULT_GAMEPAD_MOTION_SENSORS);
        config.gamepadMotionSensorsFallbackToDevice = prefs.getBoolean(GAMEPAD_MOTION_FALLBACK_PREF_STRING, DEFAULT_GAMEPAD_MOTION_FALLBACK);

        config.vrMode = prefs.getBoolean(VR_MODE_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_mode));
        config.vrViewer = prefs.getString(VR_VIEWER_PREF_STRING, res.getString(R.string.default_list_vr_viewer));
        config.vrScreenSizeDegrees = prefs.getInt(VR_SCREEN_SIZE_PREF_STRING, res.getInteger(R.integer.default_seekbar_vr_screen_size));
        config.vrHeadTracking = prefs.getBoolean(VR_HEAD_TRACKING_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_head_tracking));
        config.vrStatsPanel = prefs.getBoolean(VR_STATS_PANEL_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_stats_panel));
        config.frameLog = prefs.getBoolean(FRAME_LOG_PREF_STRING, res.getBoolean(R.bool.default_checkbox_frame_log));
        config.vrSharpness = prefs.getInt(VR_SHARPNESS_PREF_STRING, res.getInteger(R.integer.default_seekbar_vr_sharpness));
        config.vrRecenterVertically = prefs.getBoolean(VR_RECENTER_VERTICAL_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_recenter_vertical));
        config.vrMatchPcResolution = prefs.getBoolean(VR_MATCH_PC_RESOLUTION_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_match_pc_resolution));
        config.vrNativeColors = !"auto".equals(prefs.getString(VR_COLOR_SPACE_PREF_STRING, res.getString(R.string.default_list_vr_color_space)));
        config.vrBrightnessPercent = (int) parseFloatPref(prefs, VR_BRIGHTNESS_PREF_STRING, res.getString(R.string.default_list_vr_brightness));
        config.vrHdrScreen = prefs.getBoolean(VR_HDR_SCREEN_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_hdr_screen));
        config.vrHdrPeakNits = parseFloatPref(prefs, VR_HDR_HIGHLIGHTS_PREF_STRING, res.getString(R.string.default_list_vr_hdr_highlights));
        config.vrAntiScreenDoor = prefs.getBoolean(VR_ANTI_SCREEN_DOOR_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_anti_screen_door));
        config.vrHqScaling = prefs.getBoolean(VR_HQ_SCALING_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_hq_scaling));
        config.vrSmoothGradients = prefs.getBoolean(VR_SMOOTH_GRADIENTS_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_smooth_gradients));
        config.vrLowPersistence = prefs.getBoolean(VR_LOW_PERSISTENCE_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_low_persistence));
        config.vrLinearLight = prefs.getBoolean(VR_LINEAR_LIGHT_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_linear_light));
        config.vrBlackSurroundings = prefs.getBoolean(VR_BLACK_SURROUNDINGS_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_black_surroundings));
        config.vrAi3d = prefs.getBoolean(VR_AI_3D_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_ai_3d));
        config.vrAi3dDepthPercent = prefs.getInt(VR_AI_3D_DEPTH_PREF_STRING, res.getInteger(R.integer.default_seekbar_vr_ai_3d_depth));
        config.vrSoftness = prefs.getInt(VR_SOFTNESS_PREF_STRING, res.getInteger(R.integer.default_seekbar_vr_softness));
        config.vrHalveFrame = prefs.getBoolean(VR_HALVE_FRAME_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_halve_frame));
        config.vrUltimateQuality = prefs.getBoolean(VR_ULTIMATE_QUALITY_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_ultimate_quality));
        if (config.vrUltimateQuality) {
            // Ultimate High Quality: every picture option that costs graphics work is on, whatever its own switch
            // says. Picture softness and Sharpness are taste, so they stay as set.
            config.vrHqScaling = true;
            config.vrAntiScreenDoor = true;
            config.vrHalveFrame = false;
        }
        config.vrStereoMode = StereoMode.fromPreference(prefs.getString(VR_3D_MODE_PREF_STRING, res.getString(R.string.default_list_vr_3d_mode)));
        config.vrHdrWhiteNits = parseFloatPref(prefs, VR_HDR_WHITE_PREF_STRING, res.getString(R.string.default_list_vr_hdr_white));
        config.vrHdrKnee = parseFloatPref(prefs, VR_HDR_COMPRESSION_PREF_STRING, res.getString(R.string.default_list_vr_hdr_compression));
        config.vrColorPercent = prefs.getInt(VR_COLOR_PREF_STRING, res.getInteger(R.integer.default_seekbar_vr_color));
        config.vrContrastGamma = parseFloatPref(prefs, VR_CONTRAST_PREF_STRING, res.getString(R.string.default_list_vr_contrast));
        config.vrShadowsPercent = prefs.getInt(VR_SHADOWS_PREF_STRING, res.getInteger(R.integer.default_seekbar_vr_shadows));
        int smoothVideo = (int) parseFloatPref(prefs, VR_SMOOTH_VIDEO_PREF_STRING, res.getString(R.string.default_list_vr_smooth_video));
        config.vrSmoothVideoFrames = smoothVideo == FramePacer.AUTO ? FramePacer.AUTO :
                Math.max(0, Math.min(FramePacer.MAX_BUFFER_FRAMES, smoothVideo));
        try {
            config.vrLensDistanceMm = Integer.parseInt(prefs.getString(VR_LENS_DISTANCE_PREF_STRING, res.getString(R.string.default_list_vr_lens_distance)));
        } catch (NumberFormatException e) {
            config.vrLensDistanceMm = 0;
        }
        try {
            config.vrScreenDistanceMm = Float.parseFloat(prefs.getString(VR_SCREEN_DISTANCE_PREF_STRING, res.getString(R.string.default_list_vr_screen_distance)));
        } catch (NumberFormatException e) {
            config.vrScreenDistanceMm = 0;
        }
        try {
            config.vrRefreshRate = Integer.parseInt(prefs.getString(VR_REFRESH_RATE_PREF_STRING, res.getString(R.string.default_list_vr_refresh_rate)));
        } catch (NumberFormatException e) {
            config.vrRefreshRate = 0;
        }
        if (config.vrMode) {
            // These don't work inside a VR viewer: a picture-in-picture window can't be viewed through the
            // lenses, and the on-screen controls can't be touched. HDR does: the VR renderer tone-maps HDR10
            // to its SDR surface (HdrToneMap), or draws it to the phone's HDR screen.
            config.enablePip = false;
            config.onscreenController = false;

            // FC 27 mode: the game runs fullscreen at 1080p in HDR, so stream exactly that from the start, and
            // don't follow the PC's display mode, so starting or leaving the game doesn't reconnect the stream
            config.vrFc27Mode = prefs.getBoolean(VR_FC27_MODE_PREF_STRING, res.getBoolean(R.bool.default_checkbox_vr_fc27_mode));
            if (config.vrFc27Mode) {
                config.width = 1920;
                config.height = 1080;
                config.bitrate = PcDisplayMode.bitrateKbps(config.width, config.height, config.fps);
                config.enableHdr = !isShieldAtvFirmwareWithBrokenHdr();
                config.vrMatchPcResolution = false;
            }
        }

        return config;
    }
}
