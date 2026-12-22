package io.github.edgevolume

import android.content.Context
import android.content.SharedPreferences

class EdgePrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var doubleTapInLandscape: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_TAP_LANDSCAPE, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_TAP_LANDSCAPE, value).apply()

    var alwaysDoubleTap: Boolean
        get() = prefs.getBoolean(KEY_ALWAYS_DOUBLE_TAP, false)
        set(value) = prefs.edit().putBoolean(KEY_ALWAYS_DOUBLE_TAP, value).apply()

    var handleWidthDp: Float
        get() = prefs.getFloat(KEY_HANDLE_WIDTH_DP, 5f).coerceIn(3f, 10f)
        set(value) = prefs.edit().putFloat(KEY_HANDLE_WIDTH_DP, value.coerceIn(3f, 10f)).apply()

    var handleOpacityPercent: Int
        get() = prefs.getInt(KEY_HANDLE_OPACITY_PERCENT, 35).coerceIn(15, 90)
        set(value) = prefs.edit().putInt(KEY_HANDLE_OPACITY_PERCENT, value.coerceIn(15, 90)).apply()

    fun isRightEdge(isLandscape: Boolean): Boolean {
        val key = if (isLandscape) KEY_LAND_IS_RIGHT else KEY_PORT_IS_RIGHT
        return prefs.getBoolean(key, true)
    }

    fun getYFraction(isLandscape: Boolean): Float {
        val key = if (isLandscape) KEY_LAND_Y_FRACTION else KEY_PORT_Y_FRACTION
        return prefs.getFloat(key, 0.45f).coerceIn(0.12f, 0.88f)
    }

    fun savePosition(isLandscape: Boolean, isRight: Boolean, yFraction: Float) {
        val sideKey = if (isLandscape) KEY_LAND_IS_RIGHT else KEY_PORT_IS_RIGHT
        val yKey = if (isLandscape) KEY_LAND_Y_FRACTION else KEY_PORT_Y_FRACTION
        prefs.edit()
            .putBoolean(sideKey, isRight)
            .putFloat(yKey, yFraction.coerceIn(0.12f, 0.88f))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "edge_volume_prefs"
        private const val KEY_PORT_IS_RIGHT = "port_is_right"
        private const val KEY_PORT_Y_FRACTION = "port_y_fraction"
        private const val KEY_LAND_IS_RIGHT = "land_is_right"
        private const val KEY_LAND_Y_FRACTION = "land_y_fraction"
        private const val KEY_DOUBLE_TAP_LANDSCAPE = "double_tap_landscape"
        private const val KEY_ALWAYS_DOUBLE_TAP = "always_double_tap"
        private const val KEY_HANDLE_WIDTH_DP = "handle_width_dp"
        private const val KEY_HANDLE_OPACITY_PERCENT = "handle_opacity_percent"
    }
}
