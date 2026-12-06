package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import java.util.Locale

enum class VehicleCategoryType(
    val title: String,
    val subtitle: String,
    val isComingSoon: Boolean = false
) {
    ALL("ALL", "All Vehicles, ECUs & Wheels", false),
    LCV("LCV", "Light Commercial & Pickups", false),
    CAR_SUV("CAR & SUV", "Passenger Cars, SUVs & MPVs", false),
    HCV_TRUCK("HCV & TRUCK", "Heavy Commercial Trucks", false),
    ECU_TRIGGER("ECU & TRIGGER", "Universal ECUs & Trigger Wheels", false),
    METER_EPS("METER & EPS", "Cluster Gauges & EPS Rig", false)
}

enum class VehicleVisualType {
    CAR_SEDAN,
    CAR_HATCH,
    MINI_TRUCK,
    PICKUP,
    VAN,
    COMMERCIAL_TRUCK,
    SUV,
    ECU_CHIP,
    TRIGGER_WHEEL,
    METER_CLUSTER
}

enum class StimulableSensor(
    val id: String,
    val title: String,
    val shortLabel: String,
    val unit: String,
    val minValue: Int,
    val maxValue: Int,
    val step: Int,
    val defaultValue: Int
) {
    RAIL_PRESSURE(
        id = "rail",
        title = "Rail Pressure (FRP)",
        shortLabel = "FRP",
        unit = "bar",
        minValue = 0,
        maxValue = 1800,
        step = 10,
        defaultValue = 350
    ),
    ACCELERATOR(
        id = "accel",
        title = "Accelerator Pedal",
        shortLabel = "APP",
        unit = "%",
        minValue = 0,
        maxValue = 100,
        step = 2,
        defaultValue = 0
    ),
    COOLANT_TEMP(
        id = "ect",
        title = "Coolant Temp",
        shortLabel = "ECT",
        unit = "°C",
        minValue = -10,
        maxValue = 120,
        step = 1,
        defaultValue = 85
    ),
    VEHICLE_SPEED(
        id = "speed",
        title = "Vehicle Speed",
        shortLabel = "VSS",
        unit = "km/h",
        minValue = 0,
        maxValue = 160,
        step = 2,
        defaultValue = 40
    );

    companion object {
        fun frpVoltage(railBar: Int): Float {
            val clamped = railBar.coerceIn(RAIL_PRESSURE.minValue, RAIL_PRESSURE.maxValue)
            return 0.5f + (clamped / 1800f) * 4.0f
        }

        fun frpVoltageString(railBar: Int): String {
            return String.format(Locale.US, "%.2fV", frpVoltage(railBar))
        }

        fun app1Voltage(percent: Int): Float {
            val clamped = percent.coerceIn(ACCELERATOR.minValue, ACCELERATOR.maxValue)
            return 0.75f + (clamped / 100f) * (4.20f - 0.75f)
        }

        fun app1VoltageString(percent: Int): String {
            return String.format(Locale.US, "%.2fV", app1Voltage(percent))
        }

        fun app2Voltage(percent: Int): Float {
            val clamped = percent.coerceIn(ACCELERATOR.minValue, ACCELERATOR.maxValue)
            return 0.38f + (clamped / 100f) * (2.10f - 0.38f)
        }

        fun app2VoltageString(percent: Int): String {
            return String.format(Locale.US, "%.2fV", app2Voltage(percent))
        }
    }
}

/**
 * Represents a Vehicle Profile in AK ECU STIMULATOR mapped directly to the
 * ATmega328P / Arduino Uno PROGMEM vehicle index [arduinoVehId] (VEH:<id>\n).
 * [crankPattern] is kept internal for non-generic vehicles so it is not displayed on vehicle cards,
 * while GENERIC trigger wheel profiles expose the pattern via their [modelName].
 */
data class VehicleModel(
    val id: String,
    val arduinoVehId: Int,
    val arduinoName: String,
    val brand: String,
    val modelName: String,
    val category: String,
    val ecuSystem: String,
    val displayCategoryLabel: String = category,
    val visualType: VehicleVisualType = VehicleVisualType.COMMERCIAL_TRUCK,
    internal val crankPattern: String = "60-2",
    val defaultRpm: Int = 700,
    val defaultRail: Int = 350,
    val defaultEct: Int = 85,
    val defaultSpeed: Int = 0,
    val defaultAccel: Int = 0,
    val defaultBoostMap: Int = 110,
    val defaultMaf: Int = 20,
    val defaultCamSync: Boolean = true,
    val defaultInjectorPulse: Boolean = true
)

object VehicleCatalog {

    val allVehicles: List<VehicleModel> = listOf(
        // ==================== 1. LCV ====================
        // TATA LCV
        VehicleModel(
            id = "tata_ace_gold",
            arduinoVehId = 1,
            arduinoName = "TATAACE-1CY",
            brand = "TATA",
            modelName = "Ace Gold (1-Cyl)",
            category = "LCV",
            ecuSystem = "Delphi DCM2.5 (60-2 Crank Only)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 Crank Only",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultBoostMap = 108,
            defaultMaf = 16,
            defaultCamSync = false
        ),
        VehicleModel(
            id = "tata_intra_v30_v50",
            arduinoVehId = 39,
            arduinoName = "DELPHI 7.1AP",
            brand = "TATA",
            modelName = "Intra V30 / V50",
            category = "LCV",
            ecuSystem = "Delphi DCM7.1AP BS6 (60-2 + 4-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 4-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 86,
            defaultBoostMap = 112,
            defaultMaf = 20
        ),
        VehicleModel(
            id = "tata_yodha",
            arduinoVehId = 39,
            arduinoName = "DELPHI 7.1AP",
            brand = "TATA",
            modelName = "Yodha Pickup (7.1AP)",
            category = "LCV",
            ecuSystem = "Delphi DCM7.1AP BS6 (60-2 + 4-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 4-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "tata_407_gold",
            arduinoVehId = 46,
            arduinoName = "MD1 TATA 1212",
            brand = "TATA",
            modelName = "407 Gold SFC",
            category = "LCV",
            ecuSystem = "Bosch MD1CS018 / 1212 (60-2 + 3-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 28
        ),

        // MAHINDRA LCV
        VehicleModel(
            id = "mahindra_bolero_pickup",
            arduinoVehId = 10,
            arduinoName = "BOLERO-PICKUP",
            brand = "MAHINDRA",
            modelName = "Bolero Pik-Up CRDe",
            category = "LCV",
            ecuSystem = "Bosch EDC17C55 (60-2 + 3-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 22
        ),
        VehicleModel(
            id = "mahindra_genio_17c55",
            arduinoVehId = 9,
            arduinoName = "GENIO-17C55",
            brand = "MAHINDRA",
            modelName = "Genio CRDe",
            category = "LCV",
            ecuSystem = "Bosch EDC17C55 (60-2 + 3-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "mahindra_supro",
            arduinoVehId = 45,
            arduinoName = "SUPRO 17C61",
            brand = "MAHINDRA",
            modelName = "Supro Profit Truck (BS4)",
            category = "LCV",
            ecuSystem = "Bosch EDC17C61 (60-2 + 1-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 1-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultBoostMap = 108,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "mahindra_supro_bs6",
            arduinoVehId = 49,
            arduinoName = "SUPRO MD1 2CY",
            brand = "MAHINDRA",
            modelName = "Supro Profit Truck (BS6 2-Cyl)",
            category = "LCV",
            ecuSystem = "Bosch MD1CS018 (60-2 + 2-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultBoostMap = 110,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "mahindra_jeeto_3cy",
            arduinoVehId = 25,
            arduinoName = "DCM2.5 3CY",
            brand = "MAHINDRA",
            modelName = "Jeeto / Maxitruck (3-Cyl)",
            category = "LCV",
            ecuSystem = "Delphi DCM2.5 (60-2 + 2-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultBoostMap = 106,
            defaultMaf = 14
        ),
        VehicleModel(
            id = "mahindra_jeeto",
            arduinoVehId = 48,
            arduinoName = "JEETO MD1 1CY",
            brand = "MAHINDRA",
            modelName = "Jeeto Plus (BS6 1-Cyl)",
            category = "LCV",
            ecuSystem = "Bosch MD1CS018 (60-2 + 2-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultBoostMap = 104,
            defaultMaf = 12
        ),
        VehicleModel(
            id = "mahindra_maxximo",
            arduinoVehId = 7,
            arduinoName = "MAXXIMO-2CY",
            brand = "MAHINDRA",
            modelName = "Maxximo Plus (2-Cyl)",
            category = "LCV",
            ecuSystem = "60-2 Crank Only",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 Crank Only",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 86,
            defaultBoostMap = 108,
            defaultMaf = 16,
            defaultCamSync = false
        ),

        // ASHOK LEYLAND LCV
        VehicleModel(
            id = "ashok_leyland_dost",
            arduinoVehId = 35,
            arduinoName = "ASHOK LEYLAND",
            brand = "ASHOK LEYLAND",
            modelName = "Dost / Bada Dost / Partner",
            category = "LCV",
            ecuSystem = "Delphi DCM2.5 / BS6 (60-2 + 1-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 1-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 114,
            defaultMaf = 22
        ),

        // FORCE LCV
        VehicleModel(
            id = "force_traveller",
            arduinoVehId = 37,
            arduinoName = "FORCE TRAVLER",
            brand = "FORCE",
            modelName = "Traveller / Urbania / Trax",
            category = "LCV",
            ecuSystem = "Bosch EDC16/17 (60-2 + 3-Cam)",
            displayCategoryLabel = "LCV",
            visualType = VehicleVisualType.VAN,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 28
        ),

        // ==================== 2. CAR & SUV ====================
        // MAHINDRA CAR & SUV
        VehicleModel(
            id = "mahindra_old_scorpio_thar",
            arduinoVehId = 52,
            arduinoName = "SRPO THR CRDE",
            brand = "MAHINDRA",
            modelName = "Old Scorpio / Old Thar CRDe (SRPO THR CRDE)",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC16/CRDe (60-2 + Half-Cycle Cam)",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + Half-Cycle Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "mahindra_scorpio_mhawk",
            arduinoVehId = 11,
            arduinoName = "SCORPIO-MAHAWK",
            brand = "MAHINDRA",
            modelName = "Scorpio mHawk",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC17C55 (60-2 + 3-Cam)",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 124,
            defaultMaf = 26
        ),
        VehicleModel(
            id = "mahindra_scorpio_edc16c39",
            arduinoVehId = 22,
            arduinoName = "SCORPIO EDC16C39",
            brand = "MAHINDRA",
            modelName = "Scorpio EDC16C39",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC16C39 (60-2 + 3-Cam)",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "mahindra_bolero_camper",
            arduinoVehId = 15,
            arduinoName = "EDC-17C63",
            brand = "MAHINDRA",
            modelName = "Bolero Power+ (EDC17C63)",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC17C63 (60-2 + 3-Cam)",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 116,
            defaultMaf = 22
        ),
        VehicleModel(
            id = "mahindra_xuv_bs6_md1",
            arduinoVehId = 23,
            arduinoName = "MD1-4CY",
            brand = "MAHINDRA",
            modelName = "Bolero / XUV BS6 (MD1 4-Cyl)",
            category = "CAR & SUV",
            ecuSystem = "Bosch MD1CS018 (60-2 + 3-Cam)",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 400,
            defaultEct = 88,
            defaultBoostMap = 125,
            defaultMaf = 26
        ),
        VehicleModel(
            id = "mahindra_kuv100_pc",
            arduinoVehId = 28,
            arduinoName = "KUV100 P&C",
            brand = "MAHINDRA",
            modelName = "KUV100 P&C",
            category = "CAR & SUV",
            ecuSystem = "60-2 + 1+2 Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + 1+2 Cam",
            defaultRpm = 800,
            defaultRail = 0,
            defaultEct = 86,
            defaultBoostMap = 104,
            defaultMaf = 14
        ),

        // MARUTI SUZUKI
        VehicleModel(
            id = "maruti_eeco",
            arduinoVehId = 0,
            arduinoName = "EECO B4 B5",
            brand = "MARUTI SUZUKI",
            modelName = "Eeco BS4 / BS6",
            category = "CAR & SUV",
            ecuSystem = "60-2 + 2-Cam",
            displayCategoryLabel = "Van",
            visualType = VehicleVisualType.VAN,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 800,
            defaultRail = 0,
            defaultEct = 85,
            defaultBoostMap = 100,
            defaultMaf = 12
        ),
        VehicleModel(
            id = "maruti_alto_3cy",
            arduinoVehId = 2,
            arduinoName = "ALTO-3CY",
            brand = "MARUTI SUZUKI",
            modelName = "Alto 3-Cyl",
            category = "CAR & SUV",
            ecuSystem = "36-2 + 1-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "36-2 + 1-Cam",
            defaultRpm = 850,
            defaultRail = 0,
            defaultEct = 85,
            defaultBoostMap = 100,
            defaultMaf = 10
        ),
        VehicleModel(
            id = "maruti_wagonr_4cy",
            arduinoVehId = 3,
            arduinoName = "WAGONR-4CY",
            brand = "MARUTI SUZUKI",
            modelName = "WagonR 4-Cyl",
            category = "CAR & SUV",
            ecuSystem = "60-2 + 2-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 800,
            defaultRail = 0,
            defaultEct = 85,
            defaultBoostMap = 100,
            defaultMaf = 12
        ),
        VehicleModel(
            id = "maruti_wagonr_pc",
            arduinoVehId = 27,
            arduinoName = "WAGONR P&C",
            brand = "MARUTI SUZUKI",
            modelName = "WagonR P&C",
            category = "CAR & SUV",
            ecuSystem = "60-2 + 2-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 800,
            defaultRail = 0,
            defaultEct = 85,
            defaultBoostMap = 100,
            defaultMaf = 12
        ),
        VehicleModel(
            id = "maruti_swift_4cy",
            arduinoVehId = 4,
            arduinoName = "SWIFT-4CY",
            brand = "MARUTI SUZUKI",
            modelName = "Swift 4-Cyl",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC16/17 (60-2 + 3-Cam)",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 800,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 110,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "maruti_omni_5",
            arduinoVehId = 8,
            arduinoName = "OMNI VAN 5",
            brand = "MARUTI SUZUKI",
            modelName = "Omni Van 5",
            category = "CAR & SUV",
            ecuSystem = "36-2 + 1-Cam",
            displayCategoryLabel = "Van",
            visualType = VehicleVisualType.VAN,
            crankPattern = "36-2 + 1-Cam",
            defaultRpm = 850,
            defaultRail = 0,
            defaultEct = 85,
            defaultBoostMap = 100,
            defaultMaf = 10
        ),

        // TATA SUV
        VehicleModel(
            id = "tata_aria_safari_dicor",
            arduinoVehId = 6,
            arduinoName = "TATAARIS",
            brand = "TATA",
            modelName = "Aria / Safari Dicor",
            category = "CAR & SUV",
            ecuSystem = "Bosch 60-2 + 3-Cam",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 120,
            defaultMaf = 24
        ),

        // HYUNDAI
        VehicleModel(
            id = "hyundai_i20_petrol",
            arduinoVehId = 5,
            arduinoName = "I20-PETROL",
            brand = "HYUNDAI",
            modelName = "i20 Petrol",
            category = "CAR & SUV",
            ecuSystem = "60-2 + Half-Cycle Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + Half-Cycle Cam",
            defaultRpm = 750,
            defaultRail = 0,
            defaultEct = 88,
            defaultBoostMap = 100,
            defaultMaf = 14
        ),
        VehicleModel(
            id = "hyundai_i20_delphi_3_7",
            arduinoVehId = 33,
            arduinoName = "I20-DELPHI-3.7",
            brand = "HYUNDAI",
            modelName = "i20 CRDi (Delphi DCM3.7)",
            category = "CAR & SUV",
            ecuSystem = "Delphi DCM3.7 (60-2 + 2-Cam)",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 112,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "hyundai_i20_p3_crank",
            arduinoVehId = 43,
            arduinoName = "I20 P 3 CRANK",
            brand = "HYUNDAI",
            modelName = "i20 P 3 Crank",
            category = "CAR & SUV",
            ecuSystem = "60-2 + Multi-Tooth Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + Multi-Tooth Cam",
            defaultRpm = 750,
            defaultRail = 0,
            defaultEct = 88,
            defaultBoostMap = 102,
            defaultMaf = 14
        ),
        VehicleModel(
            id = "hyundai_verna_fluidic",
            arduinoVehId = 13,
            arduinoName = "VERNA-FLUIDIC",
            brand = "HYUNDAI",
            modelName = "Verna Fluidic",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC17 (60-2 + 3-Cam)",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 18
        ),
        VehicleModel(
            id = "hyundai_verna_840",
            arduinoVehId = 26,
            arduinoName = "VERNA 840",
            brand = "HYUNDAI",
            modelName = "Verna 840",
            category = "CAR & SUV",
            ecuSystem = "Bosch 60-2 + 3-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 18
        ),
        VehicleModel(
            id = "hyundai_verna_410",
            arduinoVehId = 51,
            arduinoName = "VERNA 410",
            brand = "HYUNDAI",
            modelName = "Verna 410",
            category = "CAR & SUV",
            ecuSystem = "36-2 + 3-Pulse Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "36-2 + 3-Pulse Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 18
        ),
        VehicleModel(
            id = "hyundai_santro_kefico",
            arduinoVehId = 36,
            arduinoName = "SANTRO KEFICO",
            brand = "HYUNDAI",
            modelName = "Santro Kefico",
            category = "CAR & SUV",
            ecuSystem = "Kefico 60-2 + 2-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "60-2 + 2-Cam",
            defaultRpm = 800,
            defaultRail = 0,
            defaultEct = 86,
            defaultBoostMap = 100,
            defaultMaf = 12
        ),

        // RENAULT & NISSAN
        VehicleModel(
            id = "renault_kwid",
            arduinoVehId = 32,
            arduinoName = "KWID",
            brand = "RENAULT",
            modelName = "Renault Kwid",
            category = "CAR & SUV",
            ecuSystem = "36-1 + 2-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "36-1 + 2-Cam",
            defaultRpm = 800,
            defaultRail = 0,
            defaultEct = 85,
            defaultBoostMap = 100,
            defaultMaf = 10
        ),
        VehicleModel(
            id = "renault_duster_110",
            arduinoVehId = 47,
            arduinoName = "DUSTER-110",
            brand = "RENAULT",
            modelName = "Duster 110PS",
            category = "CAR & SUV",
            ecuSystem = "Continental SID305/306 (60-2 + 1-Cam)",
            displayCategoryLabel = "SUV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 1-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 20
        ),
        VehicleModel(
            id = "nissan_sunny_petrol",
            arduinoVehId = 31,
            arduinoName = "NISSAN SUNNY",
            brand = "NISSAN",
            modelName = "Nissan Sunny Petrol",
            category = "CAR & SUV",
            ecuSystem = "36-2 + 2-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "36-2 + 2-Cam",
            defaultRpm = 750,
            defaultRail = 0,
            defaultEct = 86,
            defaultBoostMap = 100,
            defaultMaf = 12
        ),
        VehicleModel(
            id = "nissan_diesel_k9k",
            arduinoVehId = 40,
            arduinoName = "NISSAN K9K",
            brand = "NISSAN",
            modelName = "Nissan Diesel (K9K)",
            category = "CAR & SUV",
            ecuSystem = "60-2 + 1-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "60-2 + 1-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 116,
            defaultMaf = 18
        ),

        // TOYOTA, FORD & SKODA
        VehicleModel(
            id = "toyota_innova",
            arduinoVehId = 42,
            arduinoName = "INNOVA",
            brand = "TOYOTA",
            modelName = "Toyota Innova",
            category = "CAR & SUV",
            ecuSystem = "D-4D (36-2 + 3-Tooth Cam)",
            displayCategoryLabel = "MPV",
            visualType = VehicleVisualType.VAN,
            crankPattern = "36-2 + 3-Tooth Cam",
            defaultRpm = 700,
            defaultRail = 400,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "toyota_etios",
            arduinoVehId = 50,
            arduinoName = "ETIOS",
            brand = "TOYOTA",
            modelName = "Toyota Etios",
            category = "CAR & SUV",
            ecuSystem = "D-4D (36-2 + 3-Tooth Cam)",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "36-2 + 3-Tooth Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 112,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "ford_figo",
            arduinoVehId = 41,
            arduinoName = "FORD-FIGO",
            brand = "FORD",
            modelName = "Ford Figo",
            category = "CAR & SUV",
            ecuSystem = "36-1 + 1-Tooth Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "36-1 + 1-Tooth Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 112,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "skoda_laura",
            arduinoVehId = 12,
            arduinoName = "SKODA LAURA",
            brand = "SKODA",
            modelName = "Skoda Laura",
            category = "CAR & SUV",
            ecuSystem = "Bosch 60-2 + 3-Cam",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 20
        ),
        VehicleModel(
            id = "skoda_edc16",
            arduinoVehId = 34,
            arduinoName = "SKODA EDC16",
            brand = "SKODA",
            modelName = "Skoda EDC16",
            category = "CAR & SUV",
            ecuSystem = "Bosch EDC16 (60-2 + 3-Cam)",
            displayCategoryLabel = "Car",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "60-2 + 3-Cam",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 20
        ),

        // ==================== 3. HCV & TRUCK ====================
        VehicleModel(
            id = "bharatbenz_bs6_truck",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ / TATA",
            modelName = "Truck BS6 (Tata 709g / Ultra / BharatBenz)",
            category = "HCV & TRUCK",
            ecuSystem = "60-2 High-Res + BS6 Cam",
            displayCategoryLabel = "HCV",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 High-Res + BS6 Cam",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 140,
            defaultMaf = 42
        ),
        VehicleModel(
            id = "cummins_isbe_bs6",
            arduinoVehId = 44,
            arduinoName = "CUMMINS",
            brand = "CUMMINS",
            modelName = "Cummins ISBe / BS4-BS6",
            category = "HCV & TRUCK",
            ecuSystem = "60-2 High-Res + Cummins Cam",
            displayCategoryLabel = "HCV",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 High-Res + Cummins Cam",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 145,
            defaultMaf = 46
        ),

        // ==================== 4. ECU & TRIGGER ====================
        VehicleModel(
            id = "delphi_universal_crde",
            arduinoVehId = 14,
            arduinoName = "DELPHI CRDE",
            brand = "DELPHI",
            modelName = "Delphi Universal CRDe",
            category = "ECU & TRIGGER",
            ecuSystem = "60-2 + 2-Window Cam",
            displayCategoryLabel = "ECU",
            visualType = VehicleVisualType.ECU_CHIP,
            crankPattern = "60-2 + 2-Window Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "bosch_edc17c63_universal",
            arduinoVehId = 15,
            arduinoName = "EDC-17C63",
            brand = "BOSCH",
            modelName = "Bosch EDC17C63 Universal",
            category = "ECU & TRIGGER",
            ecuSystem = "60-2 + 3-Window Cam",
            displayCategoryLabel = "ECU",
            visualType = VehicleVisualType.ECU_CHIP,
            crankPattern = "60-2 + 3-Window Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_60_2",
            arduinoVehId = 21,
            arduinoName = "60-2",
            brand = "GENERIC",
            modelName = "60-2 Trigger Wheel",
            category = "ECU & TRIGGER",
            ecuSystem = "60-2 + 1-Pulse Cam",
            displayCategoryLabel = "Generic",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "60-2 + 1-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_44_2",
            arduinoVehId = 20,
            arduinoName = "44-2",
            brand = "GENERIC",
            modelName = "44-2 Trigger Wheel",
            category = "ECU & TRIGGER",
            ecuSystem = "44-2 + 2-Pulse Cam",
            displayCategoryLabel = "Generic",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "44-2 + 2-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_36_2",
            arduinoVehId = 19,
            arduinoName = "36-2",
            brand = "GENERIC",
            modelName = "36-2 Trigger Wheel",
            category = "ECU & TRIGGER",
            ecuSystem = "36-2 + 1-Pulse Cam",
            displayCategoryLabel = "Generic",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "36-2 + 1-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_36_1",
            arduinoVehId = 18,
            arduinoName = "36-1",
            brand = "GENERIC",
            modelName = "36-1 Trigger Wheel",
            category = "ECU & TRIGGER",
            ecuSystem = "36-1 + 2-Pulse Cam",
            displayCategoryLabel = "Generic",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "36-1 + 2-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_24_2",
            arduinoVehId = 17,
            arduinoName = "24-2",
            brand = "GENERIC",
            modelName = "24-2 Trigger Wheel",
            category = "ECU & TRIGGER",
            ecuSystem = "24-2 Crank Only",
            displayCategoryLabel = "Generic",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "24-2 Crank Only",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultCamSync = false
        ),
        VehicleModel(
            id = "generic_12_1",
            arduinoVehId = 16,
            arduinoName = "12-1",
            brand = "GENERIC",
            modelName = "12-1 Trigger Wheel",
            category = "ECU & TRIGGER",
            ecuSystem = "12-1 Crank Only",
            displayCategoryLabel = "Generic",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "12-1 Crank Only",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85,
            defaultCamSync = false
        ),

        // ==================== 5. METER & EPS ====================
        VehicleModel(
            id = "test_eps_square",
            arduinoVehId = 24,
            arduinoName = "EPS",
            brand = "TEST",
            modelName = "EPS (Electric Power Steering)",
            category = "METER & EPS",
            ecuSystem = "Continuous Square Wave",
            displayCategoryLabel = "Test",
            visualType = VehicleVisualType.METER_CLUSTER,
            crankPattern = "Continuous Square Wave",
            defaultRpm = 1000,
            defaultRail = 0,
            defaultEct = 85,
            defaultSpeed = 40,
            defaultCamSync = false
        ),
        VehicleModel(
            id = "generic_meter_test",
            arduinoVehId = 29,
            arduinoName = "METER-TEST",
            brand = "TEST",
            modelName = "Meter Test (Speedo / Tacho)",
            category = "METER & EPS",
            ecuSystem = "Continuous Square Wave",
            displayCategoryLabel = "Cluster",
            visualType = VehicleVisualType.METER_CLUSTER,
            crankPattern = "Continuous Square Wave",
            defaultRpm = 1000,
            defaultRail = 0,
            defaultEct = 85,
            defaultSpeed = 60,
            defaultCamSync = false
        ),
        VehicleModel(
            id = "test_meter_alt",
            arduinoVehId = 30,
            arduinoName = "METER TEST 1",
            brand = "TEST",
            modelName = "Meter Test 1 (Alternate)",
            category = "METER & EPS",
            ecuSystem = "Continuous Square Wave",
            displayCategoryLabel = "Cluster",
            visualType = VehicleVisualType.METER_CLUSTER,
            crankPattern = "Continuous Square Wave",
            defaultRpm = 1200,
            defaultRail = 0,
            defaultEct = 85,
            defaultSpeed = 80,
            defaultCamSync = false
        )
    )

    fun vehiclesForCategory(category: VehicleCategoryType): List<VehicleModel> {
        if (category == VehicleCategoryType.ALL) {
            return allVehicles
        }
        return allVehicles.filter { it.category.equals(category.title, ignoreCase = true) }
    }

    fun countForCategory(category: VehicleCategoryType): Int {
        return vehiclesForCategory(category).size
    }

    fun brandsForCategory(category: VehicleCategoryType): List<String> {
        return vehiclesForCategory(category)
            .map { it.brand }
            .distinct()
    }

    fun vehiclesForCategoryAndBrand(category: VehicleCategoryType, brand: String?): List<VehicleModel> {
        val inCategory = vehiclesForCategory(category)
        if (brand.isNullOrBlank() || brand.equals("ALL", ignoreCase = true)) {
            return inCategory
        }
        return inCategory.filter { it.brand.equals(brand, ignoreCase = true) }
    }

    fun searchVehicles(
        category: VehicleCategoryType,
        brand: String?,
        query: String
    ): List<VehicleModel> {
        val base = vehiclesForCategoryAndBrand(category, brand)
        val q = query.trim()
        if (q.isEmpty()) return base
        val vehPrefixStripped = q.removePrefix("VEH:").removePrefix("veh:").trim()
        return base.filter { vehicle ->
            vehicle.modelName.contains(q, ignoreCase = true) ||
                vehicle.brand.contains(q, ignoreCase = true) ||
                vehicle.ecuSystem.contains(q, ignoreCase = true) ||
                vehicle.crankPattern.contains(q, ignoreCase = true) ||
                vehicle.displayCategoryLabel.contains(q, ignoreCase = true) ||
                vehicle.category.contains(q, ignoreCase = true) ||
                "VEH:${vehicle.arduinoVehId}".contains(q, ignoreCase = true) ||
                (vehPrefixStripped.isNotEmpty() &&
                    vehPrefixStripped.all { it.isDigit() } &&
                    vehicle.arduinoVehId.toString() == vehPrefixStripped)
        }
    }

    fun findById(id: String): VehicleModel {
        return allVehicles.find { it.id == id } ?: allVehicles.first()
    }

    fun findByArduinoId(arduinoVehId: Int): VehicleModel? {
        return allVehicles.firstOrNull { it.arduinoVehId == arduinoVehId }
    }
}

@Entity(tableName = "ecu_presets")
data class EcuPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val presetName: String,
    val vehicleId: String,
    val brand: String,
    val modelName: String,
    val rpm: Int,
    val railPressure: Int,
    val ectTemp: Int,
    val vehicleSpeed: Int,
    val accelerator: Int,
    val camSyncEnabled: Boolean = true,
    val camPolarityInverted: Boolean = false,
    val injectorPulseEnabled: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "stimulation_history")
data class StimulationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val modeType: String,
    val vehicleLabel: String,
    val summary: String,
    val rpm: Int,
    val railPressure: Int,
    val sensorCount: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface EcuPresetDao {
    @Query("SELECT * FROM ecu_presets ORDER BY timestamp DESC")
    fun getAllPresets(): Flow<List<EcuPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: EcuPresetEntity)

    @Query("DELETE FROM ecu_presets WHERE id = :id")
    suspend fun deletePresetById(id: Int)
}

@Dao
interface StimulationHistoryDao {
    @Query("SELECT * FROM stimulation_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<StimulationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: StimulationHistoryEntity)

    @Query("DELETE FROM stimulation_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Int)

    @Query("DELETE FROM stimulation_history")
    suspend fun clearAllHistory()
}

@Database(
    entities = [EcuPresetEntity::class, StimulationHistoryEntity::class],
    version = 4,
    exportSchema = false
)
abstract class EcuLabDatabase : RoomDatabase() {
    abstract fun ecuPresetDao(): EcuPresetDao
    abstract fun stimulationHistoryDao(): StimulationHistoryDao
}

class EcuPresetRepository(private val dao: EcuPresetDao) {
    val allPresets: Flow<List<EcuPresetEntity>> = dao.getAllPresets()

    suspend fun savePreset(preset: EcuPresetEntity) {
        dao.insertPreset(preset)
    }

    suspend fun deletePreset(id: Int) {
        dao.deletePresetById(id)
    }
}

class StimulationHistoryRepository(private val dao: StimulationHistoryDao) {
    val allHistory: Flow<List<StimulationHistoryEntity>> = dao.getAllHistory()

    suspend fun addEntry(entry: StimulationHistoryEntity) {
        dao.insertHistory(entry)
    }

    suspend fun deleteEntry(id: Int) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearAll() {
        dao.clearAllHistory()
    }
}

enum class ArduinoPinCategory(val label: String) {
    ALL("ALL PINS"),
    CRANK_CAM("CRANK / CAM"),
    ANALOG_PWM("PWM -> RC 0-5V"),
    SERIAL("BT SERIAL")
}

data class ArduinoPinAssignment(
    val pin: String,
    val portRegister: String,
    val signalName: String,
    val shortTag: String,
    val category: ArduinoPinCategory,
    val signalFormat: String,
    val serialCommand: String,
    val wiringNote: String,
    val requiresRcFilter: Boolean = false
)

object HardwarePinoutCatalog {
    val pins: List<ArduinoPinAssignment> = listOf(
        ArduinoPinAssignment(
            pin = "D2",
            portRegister = "PD2 (PORTD Bit 2)",
            signalName = "Crankshaft Signal (CKP)",
            shortTag = "CRANK",
            category = ArduinoPinCategory.CRANK_CAM,
            signalFormat = "Digital PORTD Tooth Pulse",
            serialCommand = "VEH:<id>, RPM:0–4500, START / STOP",
            wiringNote = "Primary crankshaft trigger wheel output (60-2, 36-2, 36-1, 44-2, 24-2, 12-1). Connect to ECU CKP input via series protection resistor or NPN buffer."
        ),
        ArduinoPinAssignment(
            pin = "D3",
            portRegister = "PD3 (PORTD Bit 3)",
            signalName = "Camshaft Sync Signal (CMP)",
            shortTag = "CAM",
            category = ArduinoPinCategory.CRANK_CAM,
            signalFormat = "Digital PORTD Phase Pulse",
            serialCommand = "CAM:1 / CAM:0 • CAMINV:0 / CAMINV:1",
            wiringNote = "Phase-locked camshaft window output synchronized to D2 crank teeth. Supports Normal (CAMINV:0) and Inverted (CAMINV:1) polarity."
        ),
        ArduinoPinAssignment(
            pin = "D11",
            portRegister = "PB3 (Timer2 OC2A)",
            signalName = "Accelerator Pedal 1 (APP1)",
            shortTag = "APP1",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "PWM -> RC 0.75V - 4.20V",
            serialCommand = "APP:0-100",
            wiringNote = "Primary accelerator pedal signal smoothed via 1kΩ + 10µF RC filter.",
            requiresRcFilter = true
        ),
        ArduinoPinAssignment(
            pin = "D10",
            portRegister = "PB2 (Timer2 Soft-PWM)",
            signalName = "Accelerator Pedal 2 (APP2)",
            shortTag = "APP2",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "PWM -> RC 0.38V - 2.10V",
            serialCommand = "APP:0-100 (50% Track)",
            wiringNote = "Secondary accelerator pedal signal smoothed via 1kΩ + 10µF RC filter.",
            requiresRcFilter = true
        ),
        ArduinoPinAssignment(
            pin = "D5",
            portRegister = "PD5 (Timer0 OC0B)",
            signalName = "Rail Pressure Sensor (FRP)",
            shortTag = "FRP",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "PWM 0–255 -> RC 0.50V–4.50V Filter",
            serialCommand = "FRP:0–1800",
            wiringNote = "Common rail pressure (0–1800 bar) mapped linearly to 0.50V–4.50V after the RC low-pass filter for Bosch EDC17 / MD1 / Delphi ECUs.",
            requiresRcFilter = true
        ),
        ArduinoPinAssignment(
            pin = "D6",
            portRegister = "PD6 (Timer0 OC0A)",
            signalName = "Coolant Temperature (ECT)",
            shortTag = "ECT",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "PWM 0–255 -> RC 0–5V Analog Filter",
            serialCommand = "ECT:-10–120",
            wiringNote = "Simulates -10°C to 120°C coolant temperature signal through an RC smoothing filter into the ECU ECT analog channel.",
            requiresRcFilter = true
        ),
        ArduinoPinAssignment(
            pin = "D9",
            portRegister = "PB1 (Timer1 OC1A)",
            signalName = "Vehicle Speed Sensor (VSS)",
            shortTag = "VSS",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "Digital / PWM Speed Pulse (0–160 km/h)",
            serialCommand = "VSS:0–160",
            wiringNote = "Outputs vehicle speed signal (0–160 km/h) for ECU road-speed input and instrument cluster testing."
        ),
        ArduinoPinAssignment(
            pin = "D0 / D1",
            portRegister = "PD0 RX / PD1 TX (UART)",
            signalName = "HC-05 Bluetooth Serial Link",
            shortTag = "UART",
            category = ArduinoPinCategory.SERIAL,
            signalFormat = "9600 baud 8N1 TTL Serial",
            serialCommand = "Newline ASCII (\\n) • OK:* Replies",
            wiringNote = "Wire HC-05 TXD -> Arduino D0 (RX) and Arduino D1 (TX) -> 1k/2k resistor divider -> HC-05 RXD (3.3V logic). Share common GND."
        )
    )

    fun accelPwmByte(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        return ((clamped / 100f) * 255f + 0.5f).toInt().coerceIn(0, 255)
    }

    fun accelRcVoltage(percent: Int): Float = StimulableSensor.app1Voltage(percent)

    fun accelRcVoltageString(percent: Int): String = StimulableSensor.app1VoltageString(percent)

    fun app1VoltageString(percent: Int): String = StimulableSensor.app1VoltageString(percent)

    fun app2VoltageString(percent: Int): String = StimulableSensor.app2VoltageString(percent)

    fun filterPins(category: ArduinoPinCategory, query: String): List<ArduinoPinAssignment> {
        val byCategory = if (category == ArduinoPinCategory.ALL) {
            pins
        } else {
            pins.filter { it.category == category }
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return byCategory
        return byCategory.filter { item ->
            item.pin.contains(trimmed, ignoreCase = true) ||
                item.portRegister.contains(trimmed, ignoreCase = true) ||
                item.signalName.contains(trimmed, ignoreCase = true) ||
                item.shortTag.contains(trimmed, ignoreCase = true) ||
                item.serialCommand.contains(trimmed, ignoreCase = true)
        }
    }
}

