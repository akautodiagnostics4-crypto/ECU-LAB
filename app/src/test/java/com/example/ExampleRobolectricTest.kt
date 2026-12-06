package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArduinoPinCategory
import com.example.data.BenchSequenceType
import com.example.data.CrankWheelSpec
import com.example.data.HardwarePinoutCatalog
import com.example.data.ObdFaultCatalog
import com.example.data.ObdFaultCode
import com.example.data.StimulableSensor
import com.example.data.VehicleCatalog
import com.example.data.VehicleCategoryType
import com.example.ui.isLightStudioVehicleDrawable
import com.example.ui.vehiclePreviewDrawableOrNull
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
    fun `all 6 vehicle library tabs and all 53 arduino VEH IDs match specification`() {
        assertEquals(
            listOf("ALL", "LCV", "CAR & SUV", "HCV & TRUCK", "ECU & TRIGGER", "METER & EPS"),
            VehicleCategoryType.entries.map { it.title }
        )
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

        // Complete 53 Arduino PROGMEM IDs (0..52) across 55 profile cards
        assertEquals(55, VehicleCatalog.allVehicles.size)
        assertEquals((0..52).toSet(), VehicleCatalog.allVehicles.map { it.arduinoVehId }.toSet())

        // Exact Arduino PROGMEM ID checks across all categories
        assertEquals(0, VehicleCatalog.findById("maruti_eeco").arduinoVehId)
        assertEquals(1, VehicleCatalog.findById("tata_ace_gold").arduinoVehId)
        assertEquals(39, VehicleCatalog.findById("tata_intra_v30_v50").arduinoVehId)
        assertEquals(39, VehicleCatalog.findById("tata_yodha").arduinoVehId)
        assertEquals(10, VehicleCatalog.findById("mahindra_bolero_pickup").arduinoVehId)
        assertEquals(35, VehicleCatalog.findById("ashok_leyland_dost").arduinoVehId)
        assertEquals(37, VehicleCatalog.findById("force_traveller").arduinoVehId)
        assertEquals(38, VehicleCatalog.findById("bharatbenz_bs6_truck").arduinoVehId)
        assertEquals(44, VehicleCatalog.findById("cummins_isbe_bs6").arduinoVehId)
        assertEquals(50, VehicleCatalog.findById("toyota_etios").arduinoVehId)
        assertEquals(52, VehicleCatalog.findById("mahindra_old_scorpio_thar").arduinoVehId)
        assertEquals(21, VehicleCatalog.findById("generic_60_2").arduinoVehId)
        assertEquals(24, VehicleCatalog.findById("test_eps_square").arduinoVehId)
        assertEquals(29, VehicleCatalog.findById("generic_meter_test").arduinoVehId)
        assertEquals(30, VehicleCatalog.findById("test_meter_alt").arduinoVehId)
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

        // Reset sets all telemetry values to 0 and resets Cam Polarity to Normal
        vm.setCamPolarityInverted(true)
        assertTrue(vm.uiState.value.camPolarityInverted)
        vm.resetAllValuesToZero()
        assertEquals(0, vm.uiState.value.rpm)
        assertEquals(0, vm.uiState.value.railPressure)
        assertEquals(0, vm.uiState.value.ectTemp)
        assertEquals(0, vm.uiState.value.vehicleSpeed)
        assertEquals(0, vm.uiState.value.accelerator)
        assertFalse(vm.uiState.value.camPolarityInverted)
    }

    @Test
    fun `sensor stimulation mode allows selecting multiple active sensors freely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        vm.openSensorStimulation()
        assertEquals(AppRoute.SensorStimulation, vm.uiState.value.currentRoute)
        assertEquals(2, vm.uiState.value.sensorStimulationTicked.size)
        assertEquals(4, StimulableSensor.entries.size)

        vm.toggleSensorStimulationTick(StimulableSensor.VEHICLE_SPEED)
        vm.toggleSensorStimulationTick(StimulableSensor.ACCELERATOR)
        assertEquals(4, vm.uiState.value.sensorStimulationTicked.size)
        assertTrue(StimulableSensor.VEHICLE_SPEED in vm.uiState.value.sensorStimulationTicked)
        assertTrue(StimulableSensor.ACCELERATOR in vm.uiState.value.sensorStimulationTicked)
        assertEquals(null, vm.uiState.value.statusBannerMessage)
    }

    @Test
    fun `ecu cranking mode allows selecting multiple picked sensors freely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        // Initially 2 picked sensors (RAIL_PRESSURE + COOLANT_TEMP)
        assertEquals(2, vm.uiState.value.ecuPickedSensors.size)

        vm.toggleEcuPickedSensor(StimulableSensor.VEHICLE_SPEED)
        vm.toggleEcuPickedSensor(StimulableSensor.ACCELERATOR)
        assertEquals(4, vm.uiState.value.ecuPickedSensors.size)
        assertTrue(StimulableSensor.ACCELERATOR in vm.uiState.value.ecuPickedSensors)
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
    fun `acceleration pedal 0 to 100 maps dual APP1 and APP2 tracks and works in both modes`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        assertEquals(0, StimulableSensor.ACCELERATOR.minValue)
        assertEquals(100, StimulableSensor.ACCELERATOR.maxValue)
        assertEquals("APP", StimulableSensor.ACCELERATOR.shortLabel)

        assertEquals("0.75V", StimulableSensor.app1VoltageString(0))
        assertEquals("4.20V", StimulableSensor.app1VoltageString(100))
        assertEquals("0.38V", StimulableSensor.app2VoltageString(0))
        assertEquals("2.10V", StimulableSensor.app2VoltageString(100))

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

        // Cam Polarity toggle stays controllable even when Cam Sync is OFF
        vm.toggleCamSync(false)
        assertFalse(vm.uiState.value.camSyncEnabled)
        vm.setCamPolarityInverted(true)
        assertTrue(vm.uiState.value.camPolarityInverted)
        vm.setCamPolarityInverted(false)
        assertFalse(vm.uiState.value.camPolarityInverted)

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
    fun `hardware pinout catalog maps D2 crank D3 cam D10 APP2 D11 APP1 and sensor pins accurately`() {
        val byPin = HardwarePinoutCatalog.pins.associateBy { it.pin }
        assertTrue(byPin.containsKey("D2"))
        assertTrue(byPin.containsKey("D3"))
        assertTrue(byPin.containsKey("D11"))
        assertTrue(byPin.containsKey("D10"))
        assertTrue(byPin.containsKey("D5"))
        assertTrue(byPin.containsKey("D6"))
        assertTrue(byPin.containsKey("D9"))
        assertTrue(byPin.containsKey("D0 / D1"))

        assertEquals("CRANK", byPin["D2"]?.shortTag)
        assertTrue(byPin["D2"]!!.portRegister.contains("PD2"))

        assertEquals("CAM", byPin["D3"]?.shortTag)
        assertTrue(byPin["D3"]!!.portRegister.contains("PD3"))
        assertTrue(byPin["D3"]!!.serialCommand.contains("CAMINV"))

        val d11 = byPin["D11"]!!
        assertEquals("APP1", d11.shortTag)
        assertEquals("Accelerator Pedal 1 (APP1)", d11.signalName)
        assertEquals("PB3 (Timer2 OC2A)", d11.portRegister)
        assertEquals("PWM -> RC 0.75V - 4.20V", d11.signalFormat)
        assertEquals("APP:0-100", d11.serialCommand)
        assertTrue(d11.wiringNote.contains("1kΩ + 10µF"))
        assertTrue(d11.requiresRcFilter)

        val d10 = byPin["D10"]!!
        assertEquals("APP2", d10.shortTag)
        assertEquals("Accelerator Pedal 2 (APP2)", d10.signalName)
        assertEquals("PB2 (Timer2 Soft-PWM)", d10.portRegister)
        assertEquals("PWM -> RC 0.38V - 2.10V", d10.signalFormat)
        assertEquals("APP:0-100 (50% Track)", d10.serialCommand)
        assertTrue(d10.wiringNote.contains("1kΩ + 10µF"))
        assertTrue(d10.requiresRcFilter)

        assertEquals("FRP", byPin["D5"]?.shortTag)
        assertEquals("ECT", byPin["D6"]?.shortTag)
        assertEquals("VSS", byPin["D9"]?.shortTag)

        // Pin 11 APP1 & Pin 10 APP2 RC voltage helpers
        assertEquals("0.75V", HardwarePinoutCatalog.app1VoltageString(0))
        assertEquals("4.20V", HardwarePinoutCatalog.app1VoltageString(100))
        assertEquals("0.38V", HardwarePinoutCatalog.app2VoltageString(0))
        assertEquals("2.10V", HardwarePinoutCatalog.app2VoltageString(100))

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
    fun `categorized 55-profile vehicle library tabs brand filters and unified navigation work as expected`() {
        assertEquals(55, VehicleCatalog.vehiclesForCategory(VehicleCategoryType.ALL).size)
        assertEquals(13, VehicleCatalog.vehiclesForCategory(VehicleCategoryType.LCV).size)
        assertEquals(29, VehicleCatalog.vehiclesForCategory(VehicleCategoryType.CAR_SUV).size)
        assertEquals(2, VehicleCatalog.vehiclesForCategory(VehicleCategoryType.HCV_TRUCK).size)
        assertEquals(8, VehicleCatalog.vehiclesForCategory(VehicleCategoryType.ECU_TRIGGER).size)
        assertEquals(3, VehicleCatalog.vehiclesForCategory(VehicleCategoryType.METER_EPS).size)

        assertEquals(
            listOf("TATA", "MAHINDRA", "ASHOK LEYLAND", "FORCE"),
            VehicleCatalog.brandsForCategory(VehicleCategoryType.LCV)
        )
        assertEquals(
            listOf("DELPHI", "BOSCH", "GENERIC"),
            VehicleCatalog.brandsForCategory(VehicleCategoryType.ECU_TRIGGER)
        )

        val lcvFirst = VehicleCatalog.vehiclesForCategory(VehicleCategoryType.LCV).first()
        assertEquals("Ace Gold (1-Cyl)", lcvFirst.modelName)
        assertEquals("LCV • Delphi DCM2.5 (60-2 Crank Only)", "${lcvFirst.displayCategoryLabel} • ${lcvFirst.ecuSystem}")
        assertEquals(1, lcvFirst.arduinoVehId)
        assertFalse(lcvFirst.defaultCamSync)

        val oldScorpio = VehicleCatalog.findByArduinoId(52)!!
        assertEquals("Old Scorpio / Old Thar CRDe (SRPO THR CRDE)", oldScorpio.modelName)
        assertEquals("SUV • Bosch EDC16/CRDe (60-2 + Half-Cycle Cam)", "${oldScorpio.displayCategoryLabel} • ${oldScorpio.ecuSystem}")

        val truckBs6 = VehicleCatalog.findByArduinoId(38)!!
        assertEquals("Truck BS6 (Tata 709g / Ultra / BharatBenz)", truckBs6.modelName)
        assertEquals("HCV • 60-2 High-Res + BS6 Cam", "${truckBs6.displayCategoryLabel} • ${truckBs6.ecuSystem}")

        val genericWheels = VehicleCatalog.vehiclesForCategoryAndBrand(VehicleCategoryType.ECU_TRIGGER, "GENERIC")
        assertEquals(
            listOf(
                "60-2 Trigger Wheel",
                "44-2 Trigger Wheel",
                "36-2 Trigger Wheel",
                "36-1 Trigger Wheel",
                "24-2 Trigger Wheel",
                "12-1 Trigger Wheel"
            ),
            genericWheels.map { it.modelName }
        )

        val meterProfiles = VehicleCatalog.vehiclesForCategory(VehicleCategoryType.METER_EPS)
        assertEquals(listOf(24, 29, 30), meterProfiles.map { it.arduinoVehId })
        assertTrue(meterProfiles.none { it.defaultCamSync })

        // Category counts, VEH ID search, and pattern search
        assertEquals(55, VehicleCatalog.countForCategory(VehicleCategoryType.ALL))
        assertEquals(13, VehicleCatalog.countForCategory(VehicleCategoryType.LCV))
        assertEquals(29, VehicleCatalog.countForCategory(VehicleCategoryType.CAR_SUV))

        val veh39Matches = VehicleCatalog.searchVehicles(VehicleCategoryType.ALL, "ALL", "VEH:39")
        assertEquals(listOf("tata_intra_v30_v50", "tata_yodha"), veh39Matches.map { it.id })

        val toothMatches = VehicleCatalog.searchVehicles(VehicleCategoryType.ECU_TRIGGER, "ALL", "36-2")
        assertEquals(listOf("generic_36_2"), toothMatches.map { it.id })

        // Navigation opens 2-column Category Grid first, then opens CategoryVehicles and steps back cleanly
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)
        vm.openEcuStimulation()
        assertEquals(AppRoute.EcuCategories, vm.uiState.value.currentRoute)
        assertEquals(VehicleCategoryType.ALL, vm.uiState.value.selectedCategory)

        vm.selectVehicleCategory(VehicleCategoryType.CAR_SUV)
        assertEquals(AppRoute.CategoryVehicles, vm.uiState.value.currentRoute)
        assertEquals(VehicleCategoryType.CAR_SUV, vm.uiState.value.selectedCategory)
        assertEquals("ALL", vm.uiState.value.selectedBrandFilter)

        vm.selectBrandFilter("MAHINDRA")
        assertEquals("MAHINDRA", vm.uiState.value.selectedBrandFilter)
        vm.selectVehicleCategory(VehicleCategoryType.LCV)
        assertEquals(VehicleCategoryType.LCV, vm.uiState.value.selectedCategory)
        assertEquals("ALL", vm.uiState.value.selectedBrandFilter)

        assertTrue(vm.navigateBack())
        assertEquals(AppRoute.EcuCategories, vm.uiState.value.currentRoute)
    }

    @Test
    fun `all 17 uploaded vehicle studio photos map accurately to matching profiles`() {
        assertEquals(R.drawable.vehicle_tata_ace_gold, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("tata_ace_gold")))
        assertEquals(R.drawable.vehicle_tata_yodha, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("tata_yodha")))
        assertEquals(R.drawable.vehicle_tata_407_709, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("tata_407_gold")))
        assertEquals(R.drawable.vehicle_tata_407_709, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("bharatbenz_bs6_truck")))
        assertEquals(R.drawable.vehicle_tata_aria, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("tata_aria_safari_dicor")))
        assertEquals(R.drawable.vehicle_mahindra_genio, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_genio_17c55")))
        assertEquals(R.drawable.vehicle_force_traveller, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("force_traveller")))
        assertEquals(R.drawable.vehicle_mahindra_thar, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_old_scorpio_thar")))
        assertEquals(R.drawable.vehicle_mahindra_scorpio, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_scorpio_mhawk")))
        assertEquals(R.drawable.vehicle_mahindra_scorpio, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_scorpio_edc16c39")))
        assertEquals(R.drawable.vehicle_mahindra_bolero_suv, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_bolero_camper")))
        assertEquals(R.drawable.vehicle_mahindra_bolero_suv, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_xuv_bs6_md1")))
        assertEquals(R.drawable.vehicle_mahindra_kuv100, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("mahindra_kuv100_pc")))
        assertEquals(R.drawable.vehicle_maruti_eeco, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("maruti_eeco")))
        assertEquals(R.drawable.vehicle_maruti_alto, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("maruti_alto_3cy")))
        assertEquals(R.drawable.vehicle_maruti_wagonr, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("maruti_wagonr_4cy")))
        assertEquals(R.drawable.vehicle_maruti_wagonr, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("maruti_wagonr_pc")))
        assertEquals(R.drawable.vehicle_maruti_swift, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("maruti_swift_4cy")))
        assertEquals(R.drawable.vehicle_maruti_omni, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("maruti_omni_5")))
        assertEquals(R.drawable.vehicle_hyundai_i20, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_i20_petrol")))
        assertEquals(R.drawable.vehicle_hyundai_i20, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_i20_delphi_3_7")))
        assertEquals(R.drawable.vehicle_hyundai_i20, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_i20_p3_crank")))
        assertEquals(R.drawable.vehicle_hyundai_verna_santro, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_verna_fluidic")))
        assertEquals(R.drawable.vehicle_hyundai_verna_santro, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_verna_840")))
        assertEquals(R.drawable.vehicle_hyundai_verna_santro, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_verna_410")))
        assertEquals(R.drawable.vehicle_hyundai_verna_santro, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("hyundai_santro_kefico")))

        assertTrue(isLightStudioVehicleDrawable(VehicleCatalog.findById("tata_ace_gold")))
        assertTrue(isLightStudioVehicleDrawable(VehicleCatalog.findById("hyundai_verna_fluidic")))
        assertTrue(isLightStudioVehicleDrawable(VehicleCatalog.findById("mahindra_xuv_bs6_md1")))
        assertEquals(null, vehiclePreviewDrawableOrNull(VehicleCatalog.findById("generic_60_2")))
    }

    @Test
    fun `workshop enhancements support crank cam waveform specs favorites recents and bench sweep safety gate`() {
        val spec602Cam3 = CrankWheelSpec.fromPattern("60-2 + 3-Cam", camSyncEnabled = true)
        assertEquals(60, spec602Cam3.totalTeeth)
        assertEquals(2, spec602Cam3.missingTeeth)
        assertEquals(3, spec602Cam3.camPulsesPerCycle)
        assertFalse(spec602Cam3.isCrankOnly)

        val specCrankOnly = CrankWheelSpec.fromPattern("60-2 Crank Only", camSyncEnabled = true)
        assertEquals(0, specCrankOnly.camPulsesPerCycle)
        assertTrue(specCrankOnly.isCrankOnly)

        val spec361CamOff = CrankWheelSpec.fromPattern("36-1 + 1-Cam", camSyncEnabled = false)
        assertEquals(36, spec361CamOff.totalTeeth)
        assertEquals(1, spec361CamOff.missingTeeth)
        assertEquals(0, spec361CamOff.camPulsesPerCycle)
        assertTrue(spec361CamOff.isCrankOnly)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = EcuLabViewModel(app)

        // Pin / unpin favorites and verify persistence across ViewModel re-creation
        vm.toggleFavoriteVehicle("mahindra_scorpio_mhawk")
        assertTrue("mahindra_scorpio_mhawk" in vm.uiState.value.favoriteVehicleIds)
        val vmReloaded = EcuLabViewModel(app)
        assertTrue("mahindra_scorpio_mhawk" in vmReloaded.uiState.value.favoriteVehicleIds)
        vmReloaded.toggleFavoriteVehicle("mahindra_scorpio_mhawk")
        assertFalse("mahindra_scorpio_mhawk" in vmReloaded.uiState.value.favoriteVehicleIds)

        // Selecting vehicles records recents at head of list
        vm.selectVehicle(VehicleCatalog.findById("tata_ace_gold"))
        vm.selectVehicle(VehicleCatalog.findById("maruti_swift_4cy"))
        assertEquals("maruti_swift_4cy", vm.uiState.value.recentVehicleIds.first())
        assertTrue("tata_ace_gold" in vm.uiState.value.recentVehicleIds)

        // Scope expand/collapse toggle works cleanly
        val initialScopeExpanded = vm.uiState.value.isScopeExpanded
        vm.toggleScopeExpanded()
        assertEquals(!initialScopeExpanded, vm.uiState.value.isScopeExpanded)

        // Auto bench sequence and quick PING enforce "Connect Bluetooth first" safety gate
        vm.startOrStopBenchSequence(BenchSequenceType.CRANK_TO_IDLE)
        assertEquals(null, vm.uiState.value.activeBenchSequence)
        assertTrue(vm.uiState.value.showBtConnectFirstDialog)
        assertEquals("Connect Bluetooth first", vm.uiState.value.statusBannerMessage)

        vm.dismissBtConnectFirstDialog()
        vm.sendTestPing()
        assertTrue(vm.uiState.value.showBtConnectFirstDialog)
        assertEquals("Connect Bluetooth first", vm.uiState.value.statusBannerMessage)
    }

    @Test
    fun `demo offline mode defaults off persists across restarts bypasses bluetooth prompt and logs simulated serial frames`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("ak_ecu_bench_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        val vm = EcuLabViewModel(app)
        // 1. Default state is OFF
        assertFalse(vm.uiState.value.isDemoMode)

        // 2. With Demo Mode OFF and BT disconnected, Start shows "Connect Bluetooth first"
        vm.toggleEcuStartStop()
        assertFalse(vm.uiState.value.isSignalRunning)
        assertTrue(vm.uiState.value.showBtConnectFirstDialog)
        assertEquals("Connect Bluetooth first", vm.uiState.value.statusBannerMessage)
        vm.dismissBtConnectFirstDialog()

        // 3. Turning Demo Mode ON persists across ViewModel re-creation
        vm.toggleDemoMode(true)
        assertTrue(vm.uiState.value.isDemoMode)
        val vmReloaded = EcuLabViewModel(app)
        assertTrue(vmReloaded.uiState.value.isDemoMode)

        // 4. Bypass Bluetooth prompt for Start, Sensors Only, Auto Bench Sweep, and PING while logging DEMO TX/RX
        vmReloaded.navigateTo(AppRoute.DemoMode)
        assertEquals(AppRoute.DemoMode, vmReloaded.uiState.value.currentRoute)

        vmReloaded.selectVehicle(VehicleCatalog.findById("tata_ace_gold"))
        vmReloaded.updateRpm(1850, immediate = true)
        vmReloaded.toggleEcuStartStop()
        assertTrue(vmReloaded.uiState.value.isSignalRunning)
        assertFalse(vmReloaded.uiState.value.showBtConnectFirstDialog)

        val txAfterStart = vmReloaded.txLog.value
        assertTrue(txAfterStart.any { it.contains("DEMO TX ->") && it.contains("START") })
        assertTrue(txAfterStart.any { it.contains("DEMO RX <-") })
        assertTrue(vmReloaded.packetsSentCount.value > 0)

        vmReloaded.toggleSensorStimulationStartStop()
        assertTrue(vmReloaded.uiState.value.isSensorStimulationRunning)
        assertFalse(vmReloaded.uiState.value.showBtConnectFirstDialog)

        vmReloaded.startOrStopBenchSequence(BenchSequenceType.CRANK_TO_IDLE)
        assertEquals(BenchSequenceType.CRANK_TO_IDLE, vmReloaded.uiState.value.activeBenchSequence)
        assertFalse(vmReloaded.uiState.value.showBtConnectFirstDialog)

        val sentBeforePing = vmReloaded.packetsSentCount.value
        vmReloaded.sendTestPing()
        assertFalse(vmReloaded.uiState.value.showBtConnectFirstDialog)
        assertTrue(vmReloaded.packetsSentCount.value > sentBeforePing)
        assertTrue(vmReloaded.txLog.value.any { it.contains("DEMO TX -> PING") })

        // 5. Turning Demo Mode OFF while disconnected cleanly stops active simulated outputs and persists OFF
        vmReloaded.toggleDemoMode(false)
        assertFalse(vmReloaded.uiState.value.isDemoMode)
        assertFalse(vmReloaded.uiState.value.isSignalRunning)
        assertFalse(vmReloaded.uiState.value.isSensorStimulationRunning)
        assertEquals(null, vmReloaded.uiState.value.activeBenchSequence)

        val vmAfterDisable = EcuLabViewModel(app)
        assertFalse(vmAfterDisable.uiState.value.isDemoMode)
    }
}


