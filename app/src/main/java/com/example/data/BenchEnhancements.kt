package com.example.data

import android.content.Context

/**
 * Structured crankshaft + camshaft waveform specification derived from a VehicleModel's
 * trigger wheel pattern string (e.g. "60-2 + 3-Cam", "36-2", "44-2", "24-2", "12-1", "4-Pulse").
 */
data class CrankWheelSpec(
    val totalTeeth: Int,
    val missingTeeth: Int,
    val camPulsesPerCycle: Int,
    val isCrankOnly: Boolean,
    val displayPattern: String
) {
    val activeTeeth: Int get() = (totalTeeth - missingTeeth).coerceAtLeast(1)

    companion object {
        fun fromPattern(pattern: String, camSyncEnabled: Boolean): CrankWheelSpec {
            val upper = pattern.uppercase()
            val crankOnly = !camSyncEnabled || upper.contains("CRANK ONLY") || upper.contains("NO CAM")

            val toothMatch = Regex("(\\d+)\\s*-\\s*(\\d+)").find(upper)
            val totalTeeth: Int
            val missingTeeth: Int
            if (toothMatch != null) {
                totalTeeth = toothMatch.groupValues[1].toIntOrNull()?.coerceIn(4, 72) ?: 60
                missingTeeth = toothMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 6) ?: 2
            } else if (upper.contains("4-PULSE") || upper.contains("4 PULSE")) {
                totalTeeth = 8
                missingTeeth = 0
            } else if (upper.contains("2-PULSE") || upper.contains("2 PULSE")) {
                totalTeeth = 4
                missingTeeth = 0
            } else if (upper.contains("1-PULSE") || upper.contains("1 PULSE")) {
                totalTeeth = 2
                missingTeeth = 0
            } else {
                totalTeeth = 60
                missingTeeth = 2
            }

            val camMatch = Regex("(\\d+)\\s*-?\\s*CAM").find(upper)
            val camPulses = when {
                crankOnly -> 0
                camMatch != null -> camMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 6) ?: 1
                upper.contains("HALF-CYCLE") -> 1
                else -> 1
            }

            return CrankWheelSpec(
                totalTeeth = totalTeeth,
                missingTeeth = missingTeeth,
                camPulsesPerCycle = camPulses,
                isCrankOnly = crankOnly,
                displayPattern = pattern
            )
        }
    }
}

/**
 * Automated bench test sweep sequences compatible with existing Arduino Uno serial commands.
 */
enum class BenchSequenceType(
    val id: String,
    val title: String,
    val summary: String,
    val durationMs: Long
) {
    CRANK_TO_IDLE(
        id = "crank_idle",
        title = "Crank -> Idle",
        summary = "300 -> 850 RPM • FRP 250 -> 380 bar",
        durationMs = 8000L
    ),
    RPM_LOAD_SWEEP(
        id = "rpm_sweep",
        title = "RPM Load Sweep",
        summary = "700 -> 3500 -> 700 RPM • FRP Ramp",
        durationMs = 12000L
    ),
    PEDAL_RAIL_RAMP(
        id = "pedal_rail",
        title = "Pedal & Rail Test",
        summary = "APP 0 -> 90% -> 0% • FRP 350 -> 1400 bar",
        durationMs = 10000L
    )
}

/**
 * Lightweight local preference store for pinned favorite vehicles and recent bench vehicles.
 * Keeps Room database schema unchanged so saved presets and history are preserved.
 */
class BenchPreferencesStore(context: Context) {
    companion object {
        private const val PREFS_NAME = "ak_ecu_bench_prefs"
        private const val KEY_FAVORITE_IDS = "favorite_vehicle_ids"
        private const val KEY_RECENT_IDS = "recent_vehicle_ids"
        private const val KEY_DEMO_MODE_ENABLED = "demo_mode_enabled"
        private const val MAX_RECENT_ITEMS = 6
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDemoModeEnabled(): Boolean = prefs.getBoolean(KEY_DEMO_MODE_ENABLED, false)

    fun setDemoModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_MODE_ENABLED, enabled).apply()
    }

    fun loadFavoriteIds(): List<String> = readIdList(KEY_FAVORITE_IDS)

    fun loadRecentIds(): List<String> = readIdList(KEY_RECENT_IDS)

    fun toggleFavoriteId(vehicleId: String): List<String> {
        val current = loadFavoriteIds().toMutableList()
        if (vehicleId in current) {
            current.remove(vehicleId)
        } else {
            current.add(0, vehicleId)
        }
        writeIdList(KEY_FAVORITE_IDS, current)
        return current
    }

    fun recordRecentId(vehicleId: String): List<String> {
        val current = loadRecentIds().toMutableList()
        current.remove(vehicleId)
        current.add(0, vehicleId)
        val trimmed = current.take(MAX_RECENT_ITEMS)
        writeIdList(KEY_RECENT_IDS, trimmed)
        return trimmed
    }

    private fun readIdList(key: String): List<String> {
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun writeIdList(key: String, ids: List<String>) {
        prefs.edit().putString(key, ids.joinToString(",")).apply()
    }
}
