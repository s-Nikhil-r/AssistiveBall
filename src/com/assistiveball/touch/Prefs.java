package com.assistiveball.touch;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

public final class Prefs {
    public static final String PREFS_NAME = "assistive_ball_prefs";

    public static final String KEY_SIZE_DP = "size_dp";
    public static final String KEY_OPACITY = "opacity_percent";
    public static final String KEY_SNAP_EDGE = "snap_to_edge";
    public static final String KEY_HAPTIC = "haptic_enabled";
    public static final String KEY_POS_X = "pos_x";
    public static final String KEY_POS_Y = "pos_y";
    public static final String KEY_STYLE = "ball_style";
    public static final String KEY_EMOJI = "ball_emoji";

    public static final int STYLE_CLASSIC = 0;   // Realme / ColorOS style
    public static final int STYLE_IPHONE = 1;    // iOS AssistiveTouch squircle
    public static final int STYLE_ANDROID = 2;   // Material / Pixel style
    public static final int STYLE_NEON = 3;      // Neon cyan-blue ring
    public static final int STYLE_MINIMAL = 4;   // Subtle minimal dot
    public static final int STYLE_EMOJI = 5;     // Custom emoji inside frosted circle

    public static final String DEFAULT_EMOJI = "⚡";
    public static final String[] EMOJI_OPTIONS = new String[] {
            "⚡", "🔥", "😎", "🤖", "✨",
            "🎯", "🐱", "🚀", "❤️", "💎"
    };

    public static final int MIN_SIZE_DP = 32;
    public static final int MAX_SIZE_DP = 96;
    public static final int DEFAULT_SIZE_DP = 52;

    public static final int MIN_OPACITY = 15;
    public static final int MAX_OPACITY = 100;
    public static final int DEFAULT_OPACITY = 65;

    private Prefs() {}

    public static SharedPreferences get(Context context) {
        Context storageContext = context;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            storageContext = context.createDeviceProtectedStorageContext();
        }
        return storageContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getSizeDp(Context context) {
        return clamp(get(context).getInt(KEY_SIZE_DP, DEFAULT_SIZE_DP), MIN_SIZE_DP, MAX_SIZE_DP);
    }

    public static void setSizeDp(Context context, int sizeDp) {
        get(context).edit().putInt(KEY_SIZE_DP, clamp(sizeDp, MIN_SIZE_DP, MAX_SIZE_DP)).apply();
    }

    public static int getOpacity(Context context) {
        return clamp(get(context).getInt(KEY_OPACITY, DEFAULT_OPACITY), MIN_OPACITY, MAX_OPACITY);
    }

    public static void setOpacity(Context context, int opacityPercent) {
        get(context).edit().putInt(KEY_OPACITY, clamp(opacityPercent, MIN_OPACITY, MAX_OPACITY)).apply();
    }

    public static int getStyle(Context context) {
        return clamp(get(context).getInt(KEY_STYLE, STYLE_CLASSIC), STYLE_CLASSIC, STYLE_EMOJI);
    }

    public static void setStyle(Context context, int style) {
        get(context).edit().putInt(KEY_STYLE, clamp(style, STYLE_CLASSIC, STYLE_EMOJI)).apply();
    }

    public static String getEmoji(Context context) {
        String emoji = get(context).getString(KEY_EMOJI, DEFAULT_EMOJI);
        return (emoji == null || emoji.isEmpty()) ? DEFAULT_EMOJI : emoji;
    }

    public static void setEmoji(Context context, String emoji) {
        get(context).edit()
                .putString(KEY_EMOJI, (emoji == null || emoji.isEmpty()) ? DEFAULT_EMOJI : emoji)
                .putInt(KEY_STYLE, STYLE_EMOJI)
                .apply();
    }

    public static boolean isSnapToEdge(Context context) {
        return get(context).getBoolean(KEY_SNAP_EDGE, true);
    }

    public static void setSnapToEdge(Context context, boolean snap) {
        get(context).edit().putBoolean(KEY_SNAP_EDGE, snap).apply();
    }

    public static boolean isHapticEnabled(Context context) {
        return get(context).getBoolean(KEY_HAPTIC, true);
    }

    public static void setHapticEnabled(Context context, boolean enabled) {
        get(context).edit().putBoolean(KEY_HAPTIC, enabled).apply();
    }

    public static int getPosX(Context context, int fallback) {
        return get(context).getInt(KEY_POS_X, fallback);
    }

    public static int getPosY(Context context, int fallback) {
        return get(context).getInt(KEY_POS_Y, fallback);
    }

    public static void savePosition(Context context, int x, int y) {
        get(context).edit()
                .putInt(KEY_POS_X, x)
                .putInt(KEY_POS_Y, y)
                .apply();
    }

    public static void resetPosition(Context context) {
        get(context).edit()
                .remove(KEY_POS_X)
                .remove(KEY_POS_Y)
                .apply();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
