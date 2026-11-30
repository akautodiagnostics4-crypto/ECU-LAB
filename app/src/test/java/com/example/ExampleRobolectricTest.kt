package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArduinoPinCategory
import com.example.data.HardwarePinoutCatalog
import com.example.data.ObdFaultCatalog
import com.example.data.ObdFaultCode
import com.example.data.StimulableSensor
import com.example.data.VehicleCatalog
import com.example.data.VehicleCategoryType
import com.example.viewmodel.AppRoute
import com.example.viewmodel.CrankingModePreset
import com.example.viewmodel.EcuLabViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AK ECU STIMULATOR", appName)
    }

    @Test
    fun `all vehicle categories are unlocked and arduino VEH IDs match specification`() {
        VehicleCategoryType.entries.forEach { category ->
            assertFalse("Expected ${category.title} to be unlocked", category.isComingSoon)
            assertTrue(
                "Expected vehicles for category ${category.title}",
                VehicleCatalog.vehiclesForCategory(category).isNotEmpty()
            )
            assertTrue(
                "Expected brands for category ${category.title}",
                VehicleCatalog.brandsForCategory(category).isNotEmpty()
            )
        }

        // Exact Arduino PROGMEM ID checks (0..50)
        assertEquals(0, VehicleCatalog.findById("maruti_eeco").arduinoVehId)
        assertEquals(1, VehicleCatalog.findById("tata_ace_gold").arduinoVehId)
        assertEquals(39, VehicleCatalog.findById("tata_intra_v30_v50").arduinoVehId)
        assertEquals(10, VehicleCatalog.findById("mahindra_bolero_pickup").arduinoVehId)
        assertEquals(35, VehicleCatalog.findById("ashok_leyland_dost").arduinoVehId)
        assertEquals(37, VehicleCatalog.findById("force_traveller").arduinoVehId)
        assertEquals(38, VehicleCatalog.findById("bharatbenz_bs6_truck").arduinoVehId)
        assertEquals(44, VehicleCatalog.findById("cummins_isbe_bs6").arduinoVehId)
        assertEquals(50, VehicleCatalog.findById("toyota_etios").arduinoVehId)
        assertEquals(21, VehicleCatalog.findById("generic_60_2").arduinoVehId)
        assertEquals(29, VehicleCatalog.findById("generic_meter_test").arduinoVehId)
    }

    @Test
    fun `frp voltage helper maps 0 to 1800 bar onto 0_50V to 4_50V`() {
        assertEquals("0.50V", StimulableSensor.frpVoltageString(0))
        assertEquals("2.50V", StimulableSensor.frpVoltageString(900))
        assertEquals("4.50V", StimulableSensor.frpVoltageString(1800))
    }

    @Test
    fun `selecting vehicle routes to single page EcuControlDeck and telemetry ranges clamp accurately`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        val intra = VehicleCatalog.findById("tata_intra_v30_v50")
        vm.selectVehicle(intra)
        assertEquals(AppRoute.EcuControlDeck, vm.uiState.value.currentRoute)
        assertEquals(39, vm.uiState.value.selectedVehicle.arduinoVehId)

        // Verify updated Arduino ranges: RPM 0..4500, FRP 0..1800, ECT -10..120, VSS 0..160
        vm.updateRpm(5000, immediate = true)
        assertEquals(4500, vm.uiState.value.rpm)
        vm.updateRpm(-50, immediate = true)
        assertEquals(0, vm.uiState.value.rpm)

        vm.updateRailPressure(2200, immediate = true)
        assertEquals(1800, vm.uiState.value.railPressure)

        vm.updateEctTemp(-25, immediate = true)
        assertEquals(-10, vm.uiState.value.ectTemp)
        vm.updateEctTemp(150, immediate = true)
        assertEquals(120, vm.uiState.value.ectTemp)

        vm.updateVehicleSpeed(210, immediate = true)
        assertEquals(160, vm.uiState.value.vehicleSpeed)
    }

    @Test
    fun `cranking modes and bluetooth connect first gate work as expected`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        vm.selectCrankingMode(CrankingModePreset.MODE_1)
        assertEquals(300, vm.uiState.value.rpm)
        assertEquals(250, vm.uiState.value.railPressure)

        vm.selectCrankingMode(CrankingModePreset.MODE_2)
        assertEquals(700, vm.uiState.value.rpm)
        assertEquals(350, vm.uiState.value.railPressure)

        vm.selectCrankingMode(CrankingModePreset.MODE_3)
        assertEquals(1200, vm.uiState.value.rpm)
        assertEquals(600, vm.uiState.value.railPressure)

        // Without Bluetooth connected, Start triggers "Connect Bluetooth first" and does not start
        vm.toggleEcuStartStop()
        assertFalse(vm.uiState.value.isSignalRunning)
        assertTrue(vm.uiState.value.showBtConnectFirstDialog)
        assertEquals("Connect Bluetooth first", vm.uiState.value.statusBannerMessage)

        // Reset sets all telemetry values to 0
        vm.resetAllValuesToZero()
        assertEquals(0, vm.uiState.value.rpm)
        assertEquals(0, vm.uiState.value.railPressure)
        assertEquals(0, vm.uiState.value.ectTemp)
        assertEquals(0, vm.uiState.value.vehicleSpeed)
        assertEquals(0, vm.uiState.value.boostMapKpa)
        assertEquals(0, vm.uiState.value.mafGramsSec)
    }

    @Test
    fun `sensor stimulation mode allows selecting multiple sensors freely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        vm.openSensorStimulation()
        assertEquals(AppRoute.SensorStimulation, vm.uiState.value.currentRoute)
        assertEquals(2, vm.uiState.value.sensorStimulationTicked.size)

        vm.toggleSensorStimulationTick(StimulableSensor.VEHICLE_SPEED)
        vm.toggleSensorStimulationTick(StimulableSensor.BOOST_PRESSURE)
        assertEquals(4, vm.uiState.value.sensorStimulationTicked.size)
        assertTrue(StimulableSensor.VEHICLE_SPEED in vm.uiState.value.sensorStimulationTicked)
        assertTrue(StimulableSensor.BOOST_PRESSURE in vm.uiState.value.sensorStimulationTicked)
        assertEquals(null, vm.uiState.value.statusBannerMessage)
    }

    @Test
    fun `ecu cranking mode allows selecting multiple picked sensors freely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        // Initially 2 picked sensors (RAIL_PRESSURE + COOLANT_TEMP)
        assertEquals(2, vm.uiState.value.ecuPickedSensors.size)

        vm.toggleEcuPickedSensor(StimulableSensor.VEHICLE_SPEED)
        vm.toggleEcuPickedSensor(StimulableSensor.AIR_MASS)
        assertEquals(4, vm.uiState.value.ecuPickedSensors.size)
        assertTrue(StimulableSensor.AIR_MASS in vm.uiState.value.ecuPickedSensors)
        assertEquals(null, vm.uiState.value.statusBannerMessage)
    }

    @Test
    fun `obd fault generator injects sensor faults evaluates ecu response and clears dtcs`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)
        vm.selectVehicle(VehicleCatalog.findById("mahindra_bolero_pickup"))
        assertTrue(vm.uiState.value.camSyncEnabled)

        // Inject Rail Pressure Too Low fault (P0087)
        vm.toggleObdFault(ObdFaultCode.P0087_RAIL_TOO_LOW)
        assertTrue(ObdFaultCode.P0087_RAIL_TOO_LOW in vm.uiState.value.activeObdFaults)
        assertEquals(80, vm.uiState.value.railPressure)
        assertTrue(StimulableSensor.RAIL_PRESSURE in vm.uiState.value.ecuPickedSensors)

        // Inject ECT Circuit Low overheat fault (P0117 -> 120°C) and verify ECU response summary
        vm.toggleObdFault(ObdFaultCode.P0117_ECT_CIRCUIT_LOW)
        assertEquals(120, vm.uiState.value.ectTemp)
        assertTrue(StimulableSensor.COOLANT_TEMP in vm.uiState.value.ecuPickedSensors)

        // Inject ECT Circuit High (-10°C)
        vm.toggleObdFault(ObdFaultCode.P0118_ECT_CIRCUIT_HIGH)
        assertEquals(-10, vm.uiState.value.ectTemp)

        val response = ObdFaultCatalog.evaluateEcuResponse(vm.uiState.value.activeObdFaults)
        assertTrue(response.milLampOn)
        assertTrue(response.limpModeActive)
        assertTrue(response.coolingFanForced)

        // Inject Cam Sync fault (P0340) disables cam sync
        vm.toggleObdFault(ObdFaultCode.P0340_CAM_SYNC_FAULT)
        assertFalse(vm.uiState.value.camSyncEnabled)

        // Generate random fault adds another active DTC
        val countBeforeRandom = vm.uiState.value.activeObdFaults.size
        vm.generateRandomObdFault()
        assertTrue(vm.uiState.value.activeObdFaults.size >= countBeforeRandom)

        // Clear all DTCs resets MIL and restores vehicle baseline values
        vm.clearAllObdFaults()
        assertTrue(vm.uiState.value.activeObdFaults.isEmpty())
        assertEquals(vm.uiState.value.selectedVehicle.defaultCamSync, vm.uiState.value.camSyncEnabled)
        assertFalse(ObdFaultCatalog.evaluateEcuResponse(vm.uiState.value.activeObdFaults).milLampOn)
    }

    @Test
    fun `acceleration pedal 0 to 100 works as standalone selectable sensor in both modes`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        assertEquals(0, StimulableSensor.ACCELERATOR.minValue)
        assertEquals(100, StimulableSensor.ACCELERATOR.maxValue)
        assertEquals("ACC", StimulableSensor.ACCELERATOR.shortLabel)

        val initialRpm = vm.uiState.value.rpm
        val initialRail = vm.uiState.value.railPressure

        // Select Acceleration in ECU Pick Sensors and update value
        vm.toggleEcuPickedSensor(StimulableSensor.ACCELERATOR)
        assertTrue(StimulableSensor.ACCELERATOR in vm.uiState.value.ecuPickedSensors)

        vm.updateSensorValue(StimulableSensor.ACCELERATOR, 64, immediate = true)
        assertEquals(64, vm.uiState.value.accelerator)
        assertEquals(64, vm.getSensorValue(StimulableSensor.ACCELERATOR))

        // Standalone pedal signal: RPM & Rail Pressure stay untouched
        assertEquals(initialRpm, vm.uiState.value.rpm)
        assertEquals(initialRail, vm.uiState.value.railPressure)

        // Clamp bounds 0..100
        vm.updateSensorValue(StimulableSensor.ACCELERATOR, 140, immediate = true)
        assertEquals(100, vm.uiState.value.accelerator)
        vm.updateSensorValue(StimulableSensor.ACCELERATOR, -15, immediate = true)
        assertEquals(0, vm.uiState.value.accelerator)

        // Select Acceleration in Sensor Stimulation mode too
        vm.openSensorStimulation()
        vm.toggleSensorStimulationTick(StimulableSensor.ACCELERATOR)
        assertTrue(StimulableSensor.ACCELERATOR in vm.uiState.value.sensorStimulationTicked)
        vm.updateSensorValue(StimulableSensor.ACCELERATOR, 48, immediate = true)
        assertEquals(48, vm.uiState.value.accelerator)

        // Reset sets Acceleration back to 0
        vm.resetAllValuesToZero()
        assertEquals(0, vm.uiState.value.accelerator)
    }

    @Test
    fun `hardware pinout catalog maps D2 crank D3 cam D11 accel PWM and sensor pins accurately`() {
        val byPin = HardwarePinoutCatalog.pins.associateBy { it.pin }
        assertTrue(byPin.containsKey("D2"))
        assertTrue(byPin.containsKey("D3"))
        assertTrue(byPin.containsKey("D11"))
        assertTrue(byPin.containsKey("D5"))
        assertTrue(byPin.containsKey("D6"))
        assertTrue(byPin.containsKey("D9"))
        assertTrue(byPin.containsKey("D10"))
        assertTrue(byPin.containsKey("D0 / D1"))

        assertEquals("CRANK", byPin["D2"]?.shortTag)
        assertTrue(byPin["D2"]!!.portRegister.contains("PD2"))

        assertEquals("CAM", byPin["D3"]?.shortTag)
        assertTrue(byPin["D3"]!!.portRegister.contains("PD3"))

        val d11 = byPin["D11"]!!
        assertEquals("ACC", d11.shortTag)
        assertTrue(d11.requiresRcFilter)
        assertTrue(d11.signalFormat.contains("PWM 0–255"))
        assertTrue(d11.signalFormat.contains("0–5V"))

        assertEquals("FRP", byPin["D5"]?.shortTag)
        assertEquals("ECT", byPin["D6"]?.shortTag)
        assertEquals("VSS", byPin["D9"]?.shortTag)
        assertEquals("MAP/MAF", byPin["D10"]?.shortTag)

        // Pin 11 PWM 0..255 and RC voltage helpers
        assertEquals(0, HardwarePinoutCatalog.accelPwmByte(0))
        assertEquals(128, HardwarePinoutCatalog.accelPwmByte(50))
        assertEquals(255, HardwarePinoutCatalog.accelPwmByte(100))
        assertEquals("0.00V", HardwarePinoutCatalog.accelRcVoltageString(0))
        assertEquals("2.50V", HardwarePinoutCatalog.accelRcVoltageString(50))
        assertEquals("5.00V", HardwarePinoutCatalog.accelRcVoltageString(100))

        // Filtering by category & search query
        assertEquals(2, HardwarePinoutCatalog.filterPins(ArduinoPinCategory.CRANK_CAM, "").size)
        assertEquals(listOf("D11"), HardwarePinoutCatalog.filterPins(ArduinoPinCategory.ALL, "D11").map { it.pin })

        // Navigation to HardwarePinout preserves active accelerator state
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)
        vm.openControlDeckDirect()
        vm.updateSensorValue(StimulableSensor.ACCELERATOR, 75, immediate = true)
        vm.openHardwarePinout()
        assertEquals(AppRoute.HardwarePinout, vm.uiState.value.currentRoute)
        assertEquals(75, vm.uiState.value.accelerator)
        assertTrue(vm.navigateBack())
        assertEquals(AppRoute.EcuControlDeck, vm.uiState.value.currentRoute)
    }

    @Test
    fun `rearranged lcv lineup and generic filter tab match exact order subtitles and arduino veh ids`() {
        val lcvBrands = VehicleCatalog.brandsForCategory(VehicleCategoryType.LCV)
        assertEquals(
            listOf("TATA", "MAHINDRA", "ASHOK LEYLAND", "FORCE", "BHARATBENZ", "GENERIC"),
            lcvBrands
        )

        val lcvLineup = VehicleCatalog.vehiclesForCategory(VehicleCategoryType.LCV)
        assertEquals(23, lcvLineup.size)

        val expected = listOf(
            // 1. MAHINDRA LCV & PICKUP
            Triple("Bolero Pik-Up CRDe", "LCV • Bosch EDC17C55 / BOLERO-PICKUP", 10),
            Triple("Bolero Power+ / Camper", "LCV • Bosch EDC17C63", 15),
            Triple("Genio CRDe", "LCV • Bosch EDC17C55", 9),
            Triple("Supro Profit Truck (BS4)", "LCV • Bosch EDC17C61", 45),
            Triple("Supro Profit Truck (BS6 2-Cyl)", "LCV • Bosch MD1CS018", 49),
            Triple("Jeeto / Maxitruck (BS4 3-Cyl)", "LCV • Delphi DCM2.5", 25),
            Triple("Jeeto Plus (BS6 1-Cyl)", "LCV • Bosch MD1CS018", 48),
            Triple("Maxximo Plus (2-Cyl)", "LCV • 60-2 Crank Only", 7),
            // 2. TATA LCV & LIGHT TRUCK
            Triple("Ace Gold (1-Cyl)", "LCV • Delphi DCM2.5 (Crank Only)", 1),
            Triple("Intra V30 / V50", "LCV • Delphi DCM7.1AP BS6", 39),
            Triple("Yodha Pickup", "LCV • Delphi DCM7.1AP BS6", 39),
            Triple("407 Gold SFC", "LCV • Bosch MD1CS018 / 1212", 46),
            Triple("709g / Ultra T.7", "LCV • Truck BS6 Profile", 38),
            // 3. ASHOK LEYLAND
            Triple("Dost / Dost+ / Bada Dost", "LCV • Delphi DCM2.5 / BS6", 35),
            Triple("Partner 4-Tyre / 6-Tyre", "LCV • Hino / Leyland 60-2", 35),
            // 4. FORCE MOTORS
            Triple("Traveller / Urbania / Trax", "LCV • Bosch EDC16 / EDC17", 37),
            // 5. BHARATBENZ
            Triple("BharatBenz LCV / MD6", "Commercial • Truck BS6", 38),
            // 6. GENERIC TRIGGER WHEELS
            Triple("60-2 Standard", "GENERIC • Universal 60-2 Trigger Wheel", 21),
            Triple("36-2 Wheel", "GENERIC • Universal 36-2 Trigger Wheel", 19),
            Triple("36-1 Wheel", "GENERIC • Universal 36-1 Trigger Wheel", 18),
            Triple("44-2 Wheel", "GENERIC • Universal 44-2 Trigger Wheel", 20),
            Triple("24-2 Wheel", "GENERIC • Universal 24-2 Trigger Wheel", 17),
            Triple("12-1 Wheel", "GENERIC • Universal 12-1 Trigger Wheel", 16)
        )

        expected.forEachIndexed { index, (name, subtitle, vehId) ->
            val v = lcvLineup[index]
            assertEquals("Mismatch model at $index", name, v.modelName)
            assertEquals("Mismatch subtitle at $index", subtitle, "${v.displayCategoryLabel} • ${v.ecuSystem}")
            assertEquals("Mismatch VEH ID at $index", vehId, v.arduinoVehId)
        }

        val genericTabVehicles = VehicleCatalog.vehiclesForCategoryAndBrand(VehicleCategoryType.LCV, "GENERIC")
        assertEquals(
            listOf("60-2 Standard", "36-2 Wheel", "36-1 Wheel", "44-2 Wheel", "24-2 Wheel", "12-1 Wheel"),
            genericTabVehicles.map { it.modelName }
        )
    }
}

