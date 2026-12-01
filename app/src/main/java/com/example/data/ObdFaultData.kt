package com.example.data

enum class ObdFaultSeverity(val label: String) {
    WARNING("WARNING"),
    CRITICAL("CRITICAL")
}

enum class ObdFaultCategory(val label: String) {
    ALL("ALL"),
    RAIL("RAIL"),
    APP("APP"),
    ECT("ECT"),
    VSS("VSS"),
    CRANK_CAM("CRANK/CAM")
}

/**
 * Simulated OBD-II Diagnostic Trouble Codes (DTCs) for testing ECU responses
 * to common diesel/CRDI sensor and synchronization faults in ECU Stimulation mode.
 */
enum class ObdFaultCode(
    val code: String,
    val title: String,
    val category: ObdFaultCategory,
    val targetSensor: StimulableSensor?,
    val severity: ObdFaultSeverity,
    val triggersLimpMode: Boolean,
    val simulatedSensorValue: Int?,
    val disablesCamSync: Boolean = false,
    val simulatedRpmOverride: Int? = null,
    val faultConditionSummary: String,
    val expectedEcuResponse: String
) {
    P0087_RAIL_TOO_LOW(
        code = "P0087",
        title = "Fuel Rail / System Pressure - Too Low",
        category = ObdFaultCategory.RAIL,
        targetSensor = StimulableSensor.RAIL_PRESSURE,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = 80,
        faultConditionSummary = "Drops simulated Rail Pressure to 80 bar",
        expectedEcuResponse = "MIL ON • Derates torque, caps RPM ~1500, increases SCV duty cycle"
    ),
    P0088_RAIL_TOO_HIGH(
        code = "P0088",
        title = "Fuel Rail / System Pressure - Too High",
        category = ObdFaultCategory.RAIL,
        targetSensor = StimulableSensor.RAIL_PRESSURE,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = 1650,
        faultConditionSummary = "Spikes Rail Pressure to 1650 bar",
        expectedEcuResponse = "MIL ON • Opens rail pressure relief, cuts injector duration / engine shutdown risk"
    ),
    P0193_RAIL_CIRCUIT_HIGH(
        code = "P0193",
        title = "Fuel Rail Pressure Sensor A Circuit High",
        category = ObdFaultCategory.RAIL,
        targetSensor = StimulableSensor.RAIL_PRESSURE,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = 1800,
        faultConditionSummary = "Forces Rail Sensor to 1800 bar (4.50V open/short)",
        expectedEcuResponse = "MIL ON • Switches to open-loop rail fallback pressure & limp mode"
    ),
    P0118_ECT_CIRCUIT_HIGH(
        code = "P0118",
        title = "Engine Coolant Temp Sensor Circuit High",
        category = ObdFaultCategory.ECT,
        targetSensor = StimulableSensor.COOLANT_TEMP,
        severity = ObdFaultSeverity.WARNING,
        triggersLimpMode = false,
        simulatedSensorValue = -10,
        faultConditionSummary = "Forces ECT reading to -10 °C (open circuit)",
        expectedEcuResponse = "MIL ON • Activates cold-start glow strategy & forces cooling fan ON"
    ),
    P0117_ECT_CIRCUIT_LOW(
        code = "P0117",
        title = "Engine Coolant Temp Sensor Circuit Low",
        category = ObdFaultCategory.ECT,
        targetSensor = StimulableSensor.COOLANT_TEMP,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = 120,
        faultConditionSummary = "Drives ECT to 120 °C (overheat / short to ground)",
        expectedEcuResponse = "MIL ON • Overheat protection derate, cooling fan 100%, A/C compressor cut"
    ),
    P0122_APP_LOW(
        code = "P0122",
        title = "Throttle / Pedal Position Sensor A Circuit Low",
        category = ObdFaultCategory.APP,
        targetSensor = StimulableSensor.ACCELERATOR,
        severity = ObdFaultSeverity.WARNING,
        triggersLimpMode = true,
        simulatedSensorValue = 0,
        faultConditionSummary = "Clamps Accelerator Pedal to 0% (APP1 0.75V / APP2 0.38V)",
        expectedEcuResponse = "MIL ON • Locks throttle response to idle-limp fallback RPM"
    ),
    P0123_APP_HIGH(
        code = "P0123",
        title = "Throttle / Pedal Position Sensor A Circuit High",
        category = ObdFaultCategory.APP,
        targetSensor = StimulableSensor.ACCELERATOR,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = 100,
        faultConditionSummary = "Forces Accelerator Pedal to 100% (APP1 4.20V / APP2 2.10V)",
        expectedEcuResponse = "MIL ON • Triggers APP plausibility cut & high-idle limp safety mode"
    ),
    P0500_VSS_MALFUNCTION(
        code = "P0500",
        title = "Vehicle Speed Sensor A Malfunction",
        category = ObdFaultCategory.VSS,
        targetSensor = StimulableSensor.VEHICLE_SPEED,
        severity = ObdFaultSeverity.WARNING,
        triggersLimpMode = false,
        simulatedSensorValue = 0,
        faultConditionSummary = "Forces Vehicle Speed signal to 0 km/h",
        expectedEcuResponse = "MIL ON • Cruise/PTO inhibited, idle-up speed compensation disabled"
    ),
    P0340_CAM_SYNC_FAULT(
        code = "P0340",
        title = "Camshaft Position Sensor A Circuit",
        category = ObdFaultCategory.CRANK_CAM,
        targetSensor = null,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = null,
        disablesCamSync = true,
        faultConditionSummary = "Drops Camshaft Sync signal (Crank Only)",
        expectedEcuResponse = "MIL ON • Extended cranking or no-start / single-bank sequential fallback"
    ),
    P0335_CRANK_SIGNAL_LOSS(
        code = "P0335",
        title = "Crankshaft Position Sensor A Circuit",
        category = ObdFaultCategory.CRANK_CAM,
        targetSensor = null,
        severity = ObdFaultSeverity.CRITICAL,
        triggersLimpMode = true,
        simulatedSensorValue = null,
        simulatedRpmOverride = 200,
        faultConditionSummary = "Drops Engine RPM to 200 RPM crank stall threshold",
        expectedEcuResponse = "MIL ON • Loss of crank sync, ECU shuts off high-pressure injector firing"
    )
}

data class ObdSimulatedResponseSummary(
    val milLampOn: Boolean,
    val limpModeActive: Boolean,
    val coolingFanForced: Boolean,
    val fuelCutRisk: Boolean,
    val egrInhibited: Boolean,
    val activeCodesLabel: String,
    val diagnosticAdvisory: String
)

object ObdFaultCatalog {

    fun byCategory(category: ObdFaultCategory): List<ObdFaultCode> {
        return if (category == ObdFaultCategory.ALL) {
            ObdFaultCode.entries
        } else {
            ObdFaultCode.entries.filter { it.category == category }
        }
    }

    fun pickRandomCandidate(currentlyActive: Set<ObdFaultCode>): ObdFaultCode {
        val remaining = ObdFaultCode.entries.filterNot { it in currentlyActive }
        val pool = if (remaining.isNotEmpty()) remaining else ObdFaultCode.entries
        return pool.random()
    }

    fun evaluateEcuResponse(activeFaults: Set<ObdFaultCode>): ObdSimulatedResponseSummary {
        if (activeFaults.isEmpty()) {
            return ObdSimulatedResponseSummary(
                milLampOn = false,
                limpModeActive = false,
                coolingFanForced = false,
                fuelCutRisk = false,
                egrInhibited = false,
                activeCodesLabel = "NO ACTIVE DTC",
                diagnosticAdvisory = "Normal closed-loop ECU operation. Inject a DTC below to test sensor fault reaction."
            )
        }

        val limpMode = activeFaults.any { it.triggersLimpMode }
        val coolingFan = activeFaults.any {
            it == ObdFaultCode.P0117_ECT_CIRCUIT_LOW || it == ObdFaultCode.P0118_ECT_CIRCUIT_HIGH
        }
        val fuelCut = activeFaults.any {
            it == ObdFaultCode.P0088_RAIL_TOO_HIGH ||
                it == ObdFaultCode.P0123_APP_HIGH ||
                it == ObdFaultCode.P0335_CRANK_SIGNAL_LOSS
        }
        val egrOff = activeFaults.any {
            it == ObdFaultCode.P0117_ECT_CIRCUIT_LOW ||
                it == ObdFaultCode.P0118_ECT_CIRCUIT_HIGH ||
                it == ObdFaultCode.P0122_APP_LOW
        }

        val codes = activeFaults.joinToString(", ") { it.code }
        val advisory = activeFaults.last().expectedEcuResponse

        return ObdSimulatedResponseSummary(
            milLampOn = true,
            limpModeActive = limpMode,
            coolingFanForced = coolingFan,
            fuelCutRisk = fuelCut,
            egrInhibited = egrOff,
            activeCodesLabel = codes,
            diagnosticAdvisory = advisory
        )
    }
}
