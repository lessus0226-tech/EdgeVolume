package io.github.edgevolume.data

import android.content.Context
import android.content.SharedPreferences

enum class EdgeSide {
    LEFT, RIGHT
}

enum class DoubleTapMode {
    OFF, LANDSCAPE, ALWAYS
}

enum class HapticMode {
    OFF, ON, CUSTOM
}

enum class HapticTrigger {
    VOLUME_TAP,
    DRAG_UNLOCK,
    EDGE_SWITCH,
    TAP_TO_DOCK,
    LOCATE
}

enum class HandleShape {
    STRAIGHT, CURVED, BALL
}

enum class HandleColor {
    LIGHT, DARK, CYAN, AMBER
}

class PrefsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var hasSavedPosition: Boolean
        get() = prefs.getBoolean(KEY_HAS_SAVED_POSITION, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_SAVED_POSITION, value).apply()

    var hasCustomLandscapePosition: Boolean
        get() = prefs.getBoolean(KEY_HAS_CUSTOM_LANDSCAPE, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_CUSTOM_LANDSCAPE, value).apply()

    var portraitEdge: EdgeSide
        get() = parseEdge(prefs.getString(KEY_PORTRAIT_EDGE, EdgeSide.RIGHT.name))
        set(value) = prefs.edit().putString(KEY_PORTRAIT_EDGE, value.name).apply()

    var portraitYRatio: Float
        get() = prefs.getFloat(KEY_PORTRAIT_Y, DEFAULT_Y_RATIO)
        set(value) = prefs.edit().putFloat(KEY_PORTRAIT_Y, clampPortraitYRatio(value)).apply()

    var landscapeEdge: EdgeSide
        get() = parseEdge(prefs.getString(KEY_LANDSCAPE_EDGE, EdgeSide.RIGHT.name))
        set(value) = prefs.edit().putString(KEY_LANDSCAPE_EDGE, value.name).apply()

    var landscapeYRatio: Float
        get() = prefs.getFloat(KEY_LANDSCAPE_Y, DEFAULT_Y_RATIO)
        set(value) = prefs.edit().putFloat(KEY_LANDSCAPE_Y, clampLandscapeYRatio(value)).apply()

    // Free-Floating Ball coordinates
    var hasCustomLandscapeFreePosition: Boolean
        get() = prefs.getBoolean(KEY_HAS_CUSTOM_LANDSCAPE_FREE, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_CUSTOM_LANDSCAPE_FREE, value).apply()

    var portraitFreeXRatio: Float
        get() = prefs.getFloat(KEY_PORTRAIT_FREE_X, DEFAULT_FREE_X_RATIO)
        set(value) = prefs.edit().putFloat(KEY_PORTRAIT_FREE_X, clampFreeXRatio(value)).apply()

    var portraitFreeYRatio: Float
        get() = prefs.getFloat(KEY_PORTRAIT_FREE_Y, DEFAULT_Y_RATIO)
        set(value) = prefs.edit().putFloat(KEY_PORTRAIT_FREE_Y, clampPortraitYRatio(value)).apply()

    var landscapeFreeXRatio: Float
        get() = prefs.getFloat(KEY_LANDSCAPE_FREE_X, DEFAULT_FREE_X_RATIO)
        set(value) = prefs.edit().putFloat(KEY_LANDSCAPE_FREE_X, clampFreeXRatio(value)).apply()

    var landscapeFreeYRatio: Float
        get() = prefs.getFloat(KEY_LANDSCAPE_FREE_Y, DEFAULT_Y_RATIO)
        set(value) = prefs.edit().putFloat(KEY_LANDSCAPE_FREE_Y, clampLandscapeYRatio(value)).apply()

    var doubleTapMode: DoubleTapMode
        get() {
            val raw = prefs.getString(KEY_DOUBLE_TAP_MODE, DoubleTapMode.LANDSCAPE.name)
            return DoubleTapMode.entries.firstOrNull { it.name == raw } ?: DoubleTapMode.LANDSCAPE
        }
        set(value) = prefs.edit().putString(KEY_DOUBLE_TAP_MODE, value.name).apply()

    var keepAboveKeyboard: Boolean
        get() = prefs.getBoolean(KEY_KEEP_ABOVE_KEYBOARD, true)
        set(value) = prefs.edit().putBoolean(KEY_KEEP_ABOVE_KEYBOARD, value).apply()

    var hapticMode: HapticMode
        get() {
            val raw = prefs.getString(KEY_HAPTIC_MODE, HapticMode.CUSTOM.name)
            return HapticMode.entries.firstOrNull { it.name == raw } ?: HapticMode.CUSTOM
        }
        set(value) = prefs.edit().putString(KEY_HAPTIC_MODE, value.name).apply()

    var hapticVolumeTap: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_VOLUME_TAP, false)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_VOLUME_TAP, value).apply()

    var hapticDragUnlock: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_DRAG_UNLOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_DRAG_UNLOCK, value).apply()

    var hapticEdgeSwitch: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_EDGE_SWITCH, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_EDGE_SWITCH, value).apply()

    var hapticTapToDock: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_TAP_TO_DOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_TAP_TO_DOCK, value).apply()

    var hapticLocate: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_LOCATE, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_LOCATE, value).apply()

    var handleShape: HandleShape
        get() {
            val raw = prefs.getString(KEY_HANDLE_SHAPE, HandleShape.CURVED.name)
            return HandleShape.entries.firstOrNull { it.name == raw } ?: HandleShape.CURVED
        }
        set(value) = prefs.edit().putString(KEY_HANDLE_SHAPE, value.name).apply()

    var ballFreeFloating: Boolean
        get() = prefs.getBoolean(KEY_BALL_FREE_FLOATING, false)
        set(value) = prefs.edit().putBoolean(KEY_BALL_FREE_FLOATING, value).apply()

    var ballSizeDp: Int
        get() = prefs.getInt(KEY_BALL_SIZE_DP, DEFAULT_BALL_SIZE_DP).coerceIn(36, 64)
        set(value) = prefs.edit().putInt(KEY_BALL_SIZE_DP, value.coerceIn(36, 64)).apply()

    var handleColor: HandleColor
        get() {
            val raw = prefs.getString(KEY_HANDLE_COLOR, HandleColor.LIGHT.name)
            return HandleColor.entries.firstOrNull { it.name == raw } ?: HandleColor.LIGHT
        }
        set(value) = prefs.edit().putString(KEY_HANDLE_COLOR, value.name).apply()

    var handleThicknessDp: Int
        get() = prefs.getInt(KEY_THICKNESS_DP, DEFAULT_THICKNESS_DP).coerceIn(3, 20)
        set(value) = prefs.edit().putInt(KEY_THICKNESS_DP, value.coerceIn(3, 20)).apply()

    var handleHeightDp: Int
        get() = prefs.getInt(KEY_HEIGHT_DP, DEFAULT_HEIGHT_DP).coerceIn(40, 84)
        set(value) = prefs.edit().putInt(KEY_HEIGHT_DP, value.coerceIn(40, 84)).apply()

    var handleOpacityPercent: Int
        get() = prefs.getInt(KEY_OPACITY_PERCENT, DEFAULT_OPACITY_PERCENT).coerceIn(0, 90)
        set(value) = prefs.edit().putInt(KEY_OPACITY_PERCENT, value.coerceIn(0, 90)).apply()

    var dragHoldMs: Int
        get() = prefs.getInt(KEY_DRAG_HOLD_MS, DEFAULT_DRAG_HOLD_MS).coerceIn(200, 550)
        set(value) = prefs.edit().putInt(KEY_DRAG_HOLD_MS, value.coerceIn(200, 550)).apply()

    var serviceShouldRun: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_SHOULD_RUN, false)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_SHOULD_RUN, value).apply()

    var servicePaused: Boolean
        get() = prefs.getBoolean(KEY_SERVICE_PAUSED, false)
        set(value) = prefs.edit().putBoolean(KEY_SERVICE_PAUSED, value).apply()

    fun isFreeFloatingActive(): Boolean =
        handleShape == HandleShape.BALL && ballFreeFloating

    fun isDoubleTapRequired(isLandscape: Boolean): Boolean = when (doubleTapMode) {
        DoubleTapMode.OFF -> false
        DoubleTapMode.LANDSCAPE -> isLandscape
        DoubleTapMode.ALWAYS -> true
    }

    fun shouldVibrate(trigger: HapticTrigger): Boolean = when (hapticMode) {
        HapticMode.OFF -> false
        HapticMode.ON -> true
        HapticMode.CUSTOM -> when (trigger) {
            HapticTrigger.VOLUME_TAP -> hapticVolumeTap
            HapticTrigger.DRAG_UNLOCK -> hapticDragUnlock
            HapticTrigger.EDGE_SWITCH -> hapticEdgeSwitch
            HapticTrigger.TAP_TO_DOCK -> hapticTapToDock
            HapticTrigger.LOCATE -> hapticLocate
        }
    }

    fun clampFreeXRatio(xRatio: Float): Float = xRatio.coerceIn(0.05f, 0.95f)

    fun clampPortraitYRatio(yRatio: Float): Float {
        val min = if (keepAboveKeyboard) PORTRAIT_MIN_Y else PORTRAIT_OPEN_MIN_Y
        val max = if (keepAboveKeyboard) PORTRAIT_SAFE_MAX_Y else PORTRAIT_OPEN_MAX_Y
        return yRatio.coerceIn(min, max)
    }

    fun clampLandscapeYRatio(yRatio: Float): Float =
        yRatio.coerceIn(LANDSCAPE_MIN_Y, LANDSCAPE_MAX_Y)

    fun clampYRatio(isLandscape: Boolean, yRatio: Float): Float =
        if (isLandscape) clampLandscapeYRatio(yRatio) else clampPortraitYRatio(yRatio)

    fun getEffectivePosition(isLandscape: Boolean): Pair<EdgeSide, Float> {
        return if (isLandscape) {
            if (hasCustomLandscapePosition) {
                landscapeEdge to clampLandscapeYRatio(landscapeYRatio)
            } else {
                portraitEdge to clampLandscapeYRatio(portraitYRatio)
            }
        } else {
            portraitEdge to clampPortraitYRatio(portraitYRatio)
        }
    }

    fun getEffectiveFreePosition(isLandscape: Boolean): Pair<Float, Float> {
        return if (isLandscape) {
            if (hasCustomLandscapeFreePosition) {
                clampFreeXRatio(landscapeFreeXRatio) to clampLandscapeYRatio(landscapeFreeYRatio)
            } else {
                clampFreeXRatio(portraitFreeXRatio) to clampLandscapeYRatio(portraitFreeYRatio)
            }
        } else {
            clampFreeXRatio(portraitFreeXRatio) to clampPortraitYRatio(portraitFreeYRatio)
        }
    }

    fun saveDockedPosition(
        isLandscape: Boolean,
        edge: EdgeSide,
        yRatio: Float,
        fromTapToDock: Boolean = false
    ) {
        if (isLandscape) {
            hasCustomLandscapePosition = true
            landscapeEdge = edge
            landscapeYRatio = clampLandscapeYRatio(yRatio)
        } else {
            portraitEdge = edge
            portraitYRatio = clampPortraitYRatio(yRatio)
            if (fromTapToDock) {
                hasCustomLandscapePosition = false
            }
        }
        hasSavedPosition = true
    }

    fun saveFreePosition(
        isLandscape: Boolean,
        xRatio: Float,
        yRatio: Float,
        fromTapToDock: Boolean = false
    ) {
        if (isLandscape) {
            hasCustomLandscapeFreePosition = true
            landscapeFreeXRatio = clampFreeXRatio(xRatio)
            landscapeFreeYRatio = clampLandscapeYRatio(yRatio)
        } else {
            portraitFreeXRatio = clampFreeXRatio(xRatio)
            portraitFreeYRatio = clampPortraitYRatio(yRatio)
            if (fromTapToDock) {
                hasCustomLandscapeFreePosition = false
            }
        }
        hasSavedPosition = true
    }

    fun enforcePortraitSafeZoneIfNeeded() {
        if (keepAboveKeyboard) {
            val clamped = clampPortraitYRatio(portraitYRatio)
            if (clamped != portraitYRatio) {
                portraitYRatio = clamped
            }
            val clampedFree = clampPortraitYRatio(portraitFreeYRatio)
            if (clampedFree != portraitFreeYRatio) {
                portraitFreeYRatio = clampedFree
            }
        }
    }

    fun applyEasyHighContrastPreset() {
        handleShape = HandleShape.BALL
        ballSizeDp = 52
        handleColor = HandleColor.CYAN
        handleOpacityPercent = 85
        doubleTapMode = DoubleTapMode.OFF
        keepAboveKeyboard = true
        enforcePortraitSafeZoneIfNeeded()
    }

    fun resetPositions() {
        prefs.edit()
            .putBoolean(KEY_HAS_SAVED_POSITION, false)
            .putBoolean(KEY_HAS_CUSTOM_LANDSCAPE, false)
            .putString(KEY_PORTRAIT_EDGE, EdgeSide.RIGHT.name)
            .putFloat(KEY_PORTRAIT_Y, DEFAULT_Y_RATIO)
            .putString(KEY_LANDSCAPE_EDGE, EdgeSide.RIGHT.name)
            .putFloat(KEY_LANDSCAPE_Y, DEFAULT_Y_RATIO)
            .putBoolean(KEY_HAS_CUSTOM_LANDSCAPE_FREE, false)
            .putFloat(KEY_PORTRAIT_FREE_X, DEFAULT_FREE_X_RATIO)
            .putFloat(KEY_PORTRAIT_FREE_Y, DEFAULT_Y_RATIO)
            .putFloat(KEY_LANDSCAPE_FREE_X, DEFAULT_FREE_X_RATIO)
            .putFloat(KEY_LANDSCAPE_FREE_Y, DEFAULT_Y_RATIO)
            .apply()
    }

    private fun parseEdge(raw: String?): EdgeSide =
        EdgeSide.entries.firstOrNull { it.name == raw } ?: EdgeSide.RIGHT

    companion object {
        private const val PREFS_NAME = "edge_volume_prefs"

        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_HAS_SAVED_POSITION = "has_saved_position"
        private const val KEY_HAS_CUSTOM_LANDSCAPE = "has_custom_landscape_position"
        private const val KEY_PORTRAIT_EDGE = "portrait_edge"
        private const val KEY_PORTRAIT_Y = "portrait_y_ratio"
        private const val KEY_LANDSCAPE_EDGE = "landscape_edge"
        private const val KEY_LANDSCAPE_Y = "landscape_y_ratio"

        private const val KEY_HAS_CUSTOM_LANDSCAPE_FREE = "has_custom_landscape_free_position"
        private const val KEY_PORTRAIT_FREE_X = "portrait_free_x_ratio"
        private const val KEY_PORTRAIT_FREE_Y = "portrait_free_y_ratio"
        private const val KEY_LANDSCAPE_FREE_X = "landscape_free_x_ratio"
        private const val KEY_LANDSCAPE_FREE_Y = "landscape_free_y_ratio"

        private const val KEY_DOUBLE_TAP_MODE = "double_tap_mode"
        private const val KEY_KEEP_ABOVE_KEYBOARD = "keep_above_keyboard"

        private const val KEY_HAPTIC_MODE = "haptic_mode"
        private const val KEY_HAPTIC_VOLUME_TAP = "haptic_volume_tap"
        private const val KEY_HAPTIC_DRAG_UNLOCK = "haptic_drag_unlock"
        private const val KEY_HAPTIC_EDGE_SWITCH = "haptic_edge_switch"
        private const val KEY_HAPTIC_TAP_TO_DOCK = "haptic_tap_to_dock"
        private const val KEY_HAPTIC_LOCATE = "haptic_locate"

        private const val KEY_HANDLE_SHAPE = "handle_shape"
        private const val KEY_BALL_FREE_FLOATING = "ball_free_floating"
        private const val KEY_BALL_SIZE_DP = "ball_size_dp"
        private const val KEY_HANDLE_COLOR = "handle_color"
        private const val KEY_THICKNESS_DP = "handle_thickness_dp"
        private const val KEY_HEIGHT_DP = "handle_height_dp"
        private const val KEY_OPACITY_PERCENT = "handle_opacity_percent"
        private const val KEY_DRAG_HOLD_MS = "drag_hold_ms"

        private const val KEY_SERVICE_SHOULD_RUN = "service_should_run"
        private const val KEY_SERVICE_PAUSED = "service_paused"

        const val DEFAULT_Y_RATIO = 0.35f
        const val DEFAULT_FREE_X_RATIO = 0.88f
        const val DEFAULT_THICKNESS_DP = 6
        const val DEFAULT_HEIGHT_DP = 56
        const val DEFAULT_BALL_SIZE_DP = 48
        const val DEFAULT_OPACITY_PERCENT = 25
        const val DEFAULT_DRAG_HOLD_MS = 300

        const val PORTRAIT_MIN_Y = 0.12f
        const val PORTRAIT_SAFE_MAX_Y = 0.60f
        const val PORTRAIT_OPEN_MIN_Y = 0.10f
        const val PORTRAIT_OPEN_MAX_Y = 0.88f

        const val LANDSCAPE_MIN_Y = 0.15f
        const val LANDSCAPE_MAX_Y = 0.85f
    }
}
