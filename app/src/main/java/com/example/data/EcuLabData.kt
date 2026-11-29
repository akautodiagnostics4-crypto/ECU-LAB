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
    CAR("CAR", "Passenger Cars & SUVs", false),
    LCV("LCV", "Light Commercial Vehicles", false),
    HCV("TRUCK", "Trucks & Heavy Commercial", false),
    BUS("BUS", "Passenger & Coach Buses", false),
    GENERIC("GENERIC", "Trigger Wheels & Bench Test", false)
}

enum class VehicleVisualType {
    CAR_SEDAN,
    CAR_HATCH,
    MINI_TRUCK,
    PICKUP,
    VAN,
    COMMERCIAL_TRUCK,
    SUV,
    BUS,
    TRIGGER_WHEEL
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
        title = "Acceleration Pedal",
        shortLabel = "ACC",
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
    ),
    BOOST_PRESSURE(
        id = "map",
        title = "Boost Pressure Sensor",
        shortLabel = "MAP",
        unit = "kPa",
        minValue = 100,
        maxValue = 300,
        step = 5,
        defaultValue = 130
    ),
    AIR_MASS(
        id = "maf",
        title = "Air Mass Sensor",
        shortLabel = "MAF",
        unit = "g/s",
        minValue = 0,
        maxValue = 500,
        step = 5,
        defaultValue = 35
    );

    companion object {
        fun frpVoltage(railBar: Int): Float {
            val clamped = railBar.coerceIn(RAIL_PRESSURE.minValue, RAIL_PRESSURE.maxValue)
            return 0.5f + (clamped / 1800f) * 4.0f
        }

        fun frpVoltageString(railBar: Int): String {
            return String.format(Locale.US, "%.2fV", frpVoltage(railBar))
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

    val lcvBrands = listOf(
        "TATA",
        "MAHINDRA",
        "ASHOK LEYLAND",
        "FORCE",
        "BHARATBENZ"
    )

    val allVehicles: List<VehicleModel> = listOf(
        // ==================== TATA LCV ====================
        VehicleModel(
            id = "tata_ace_gold",
            arduinoVehId = 1,
            arduinoName = "TATAACE-1CY",
            brand = "TATA",
            modelName = "Ace Gold (1-Cyl)",
            category = "LCV",
            ecuSystem = "Bosch / Delphi CRDI (TATAACE-1CY)",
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
            ecuSystem = "Delphi DCM 7.1AP BS6",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 4-Pulse Cam",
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
            ecuSystem = "Delphi 7.1AP / CRDI",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 4-Pulse Cam",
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
            modelName = "407 Gold SFC (MD1)",
            category = "LCV",
            ecuSystem = "Bosch MD1CS018 / 4SPCR",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window MD1",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 28
        ),
        VehicleModel(
            id = "tata_709_ultra",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "TATA",
            modelName = "709g / Ultra T.7 BS6",
            category = "LCV",
            ecuSystem = "Bosch MD1 / TRUCK BS6 Common Rail",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 130,
            defaultMaf = 32
        ),

        // ==================== MAHINDRA LCV ====================
        VehicleModel(
            id = "mahindra_bolero_pickup",
            arduinoVehId = 10,
            arduinoName = "BOLERO-PICKUP",
            brand = "MAHINDRA",
            modelName = "Bolero Pik-Up CRDe",
            category = "LCV",
            ecuSystem = "Bosch EDC17C53 / BOLERO-PICKUP",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 3-Window EDC17",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 22
        ),
        VehicleModel(
            id = "mahindra_bolero_camper",
            arduinoVehId = 15,
            arduinoName = "EDC-17C63",
            brand = "MAHINDRA",
            modelName = "Bolero Power+ (17C63)",
            category = "LCV",
            ecuSystem = "Bosch EDC17C63",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Window EDC17",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 22
        ),
        VehicleModel(
            id = "mahindra_bolero_bs6_md1",
            arduinoVehId = 23,
            arduinoName = "MD1-4CY",
            brand = "MAHINDRA",
            modelName = "Bolero / Pik-Up BS6 MD1",
            category = "LCV",
            ecuSystem = "Bosch MD1CS018 4-Cyl",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 3-Window MD1",
            defaultRpm = 700,
            defaultRail = 400,
            defaultEct = 88,
            defaultBoostMap = 120,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "mahindra_supro",
            arduinoVehId = 45,
            arduinoName = "SUPRO 17C61",
            brand = "MAHINDRA",
            modelName = "Supro Profit (17C61)",
            category = "LCV",
            ecuSystem = "Bosch EDC17C61 Direct Injection",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 1-Gate EDC17",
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
            modelName = "Supro BS6 (2-Cyl MD1)",
            category = "LCV",
            ecuSystem = "Bosch MD1 2-Cylinder BS6",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 2-Window MD1",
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
            modelName = "Jeeto / Maxitruck 3CY",
            category = "LCV",
            ecuSystem = "Delphi DCM2.5 3-Cyl",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 2-Window Delphi",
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
            modelName = "Jeeto Plus BS6 (1-Cyl)",
            category = "LCV",
            ecuSystem = "Bosch MD1 Single Cylinder BS6",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 2-Window MD1",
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
            ecuSystem = "Bosch EDC17 C2 2-Cyl CRDI",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 Crank Only",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 86,
            defaultBoostMap = 108,
            defaultMaf = 16,
            defaultCamSync = false
        ),
        VehicleModel(
            id = "mahindra_genio_17c55",
            arduinoVehId = 9,
            arduinoName = "GENIO-17C55",
            brand = "MAHINDRA",
            modelName = "Genio CRDe (17C55)",
            category = "LCV",
            ecuSystem = "Bosch EDC17C55 Common Rail",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 3-Window EDC17",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "mahindra_loadking_optimo",
            arduinoVehId = 46,
            arduinoName = "MD1 TATA 1212",
            brand = "MAHINDRA",
            modelName = "Loadking Optimo",
            category = "LCV",
            ecuSystem = "Bosch EDC17CV54 / MD1 CRDI",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window MD1",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 26
        ),
        VehicleModel(
            id = "mahindra_furio_7",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "MAHINDRA",
            modelName = "Furio 7 / JAYO",
            category = "LCV",
            ecuSystem = "Bosch MD1 mDi Tech BS6",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 126,
            defaultMaf = 30
        ),

        // ==================== ASHOK LEYLAND LCV ====================
        VehicleModel(
            id = "ashok_leyland_dost",
            arduinoVehId = 35,
            arduinoName = "ASHOK LEYLAND",
            brand = "ASHOK LEYLAND",
            modelName = "Dost+ / Dost Strong",
            category = "LCV",
            ecuSystem = "Bosch EDC17C53 1.5L TDCR",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 1-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 112,
            defaultMaf = 20
        ),
        VehicleModel(
            id = "ashok_leyland_bada_dost",
            arduinoVehId = 35,
            arduinoName = "ASHOK LEYLAND",
            brand = "ASHOK LEYLAND",
            modelName = "Bada Dost i3 / i4",
            category = "LCV",
            ecuSystem = "Bosch EDC17C63 BS6 P15",
            visualType = VehicleVisualType.PICKUP,
            crankPattern = "60-2 + 1-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "ashok_leyland_saathi",
            arduinoVehId = 35,
            arduinoName = "ASHOK LEYLAND",
            brand = "ASHOK LEYLAND",
            modelName = "Saathi",
            category = "LCV",
            ecuSystem = "Bosch CRDI LCV Profile",
            visualType = VehicleVisualType.MINI_TRUCK,
            crankPattern = "60-2 + 1-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 86,
            defaultBoostMap = 110,
            defaultMaf = 18
        ),
        VehicleModel(
            id = "ashok_leyland_partner",
            arduinoVehId = 35,
            arduinoName = "ASHOK LEYLAND",
            brand = "ASHOK LEYLAND",
            modelName = "Partner 4T / 6T",
            category = "LCV",
            ecuSystem = "Bosch EDC17CV54 ZD30 DDTi",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 1-Pulse Cam",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 128,
            defaultMaf = 32
        ),

        // ==================== FORCE LCV ====================
        VehicleModel(
            id = "force_traveller",
            arduinoVehId = 37,
            arduinoName = "FORCE TRAVLER",
            brand = "FORCE",
            modelName = "Traveller Delivery Van",
            category = "LCV",
            ecuSystem = "Bosch EDC17C53 FM 2.6 CR",
            visualType = VehicleVisualType.VAN,
            crankPattern = "60-2 + 3-Window Bosch",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 122,
            defaultMaf = 28
        ),
        VehicleModel(
            id = "force_urbania",
            arduinoVehId = 37,
            arduinoName = "FORCE TRAVLER",
            brand = "FORCE",
            modelName = "Urbania",
            category = "LCV",
            ecuSystem = "Bosch EDC17C63 FM 2.6 CRDI",
            visualType = VehicleVisualType.VAN,
            crankPattern = "60-2 + 3-Window Bosch",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 124,
            defaultMaf = 28
        ),
        VehicleModel(
            id = "force_trax_cargo",
            arduinoVehId = 37,
            arduinoName = "FORCE TRAVLER",
            brand = "FORCE",
            modelName = "Trax Cruiser / Cargo",
            category = "LCV",
            ecuSystem = "Bosch EDC17C53 OM616 CR",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Window Bosch",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 116,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "force_shaktiman",
            arduinoVehId = 37,
            arduinoName = "FORCE TRAVLER",
            brand = "FORCE",
            modelName = "Shaktiman 400",
            category = "LCV",
            ecuSystem = "Bosch EDC17CV54 Common Rail",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window Bosch",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 125,
            defaultMaf = 30
        ),

        // ==================== BHARATBENZ LCV ====================
        VehicleModel(
            id = "bharatbenz_1015r",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ",
            modelName = "1015R",
            category = "LCV",
            ecuSystem = "Bosch TRUCK BS6 / 4D34i",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 135,
            defaultMaf = 38
        ),
        VehicleModel(
            id = "bharatbenz_1117r",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ",
            modelName = "1117R",
            category = "LCV",
            ecuSystem = "Bosch TRUCK BS6 / Daimler LDT",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 138,
            defaultMaf = 40
        ),
        VehicleModel(
            id = "bharatbenz_1217c",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ",
            modelName = "1217C",
            category = "LCV",
            ecuSystem = "Bosch TRUCK BS6 / ACM2.1",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 140,
            defaultMaf = 42
        ),
        VehicleModel(
            id = "bharatbenz_1617r",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ",
            modelName = "1617R",
            category = "LCV",
            ecuSystem = "Bosch TRUCK BS6 / 4D34i",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 142,
            defaultMaf = 44
        ),

        // ==================== CAR (MARUTI, HYUNDAI, RENAULT, TOYOTA, FORD, TATA, MAHINDRA) ====================
        VehicleModel(
            id = "maruti_eeco",
            arduinoVehId = 0,
            arduinoName = "EECO B4 B5",
            brand = "MARUTI SUZUKI",
            modelName = "Eeco B4 B5",
            category = "CAR",
            ecuSystem = "Denso / Suzuki MPFI B4 B5",
            visualType = VehicleVisualType.VAN,
            crankPattern = "Eeco Crank+Cam",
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
            category = "CAR",
            ecuSystem = "Bosch / Denso 3-Cyl K10",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "Alto 3-Cyl",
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
            category = "CAR",
            ecuSystem = "Bosch / Denso 4-Cyl K10/K12",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "WagonR 4-Cyl",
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
            category = "CAR",
            ecuSystem = "Magneti Marelli MJD / K12M",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "Swift 4-Cyl",
            defaultRpm = 800,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 110,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "hyundai_i20_petrol",
            arduinoVehId = 5,
            arduinoName = "I20-PETROL",
            brand = "HYUNDAI",
            modelName = "i20 Petrol",
            category = "CAR",
            ecuSystem = "Kefico MEG17.9.12 Kappa",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "i20 Petrol 60-2",
            defaultRpm = 750,
            defaultRail = 0,
            defaultEct = 88,
            defaultBoostMap = 100,
            defaultMaf = 14
        ),
        VehicleModel(
            id = "hyundai_verna_fluidic",
            arduinoVehId = 13,
            arduinoName = "VERNA-FLUIDIC",
            brand = "HYUNDAI",
            modelName = "Verna Fluidic",
            category = "CAR",
            ecuSystem = "Bosch EDC17C08 1.6 CRDi",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "60-2 Verna CRDi",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 115,
            defaultMaf = 18
        ),
        VehicleModel(
            id = "hyundai_i20_delphi_3_7",
            arduinoVehId = 33,
            arduinoName = "I20-DELPHI-3.7",
            brand = "HYUNDAI",
            modelName = "i20 Delphi 3.7",
            category = "CAR",
            ecuSystem = "Delphi DCM3.7 CRDi",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "Delphi DCM3.7",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 112,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "renault_kwid",
            arduinoVehId = 32,
            arduinoName = "KWID",
            brand = "RENAULT",
            modelName = "Kwid",
            category = "CAR",
            ecuSystem = "Valeo V50 / EMS3125",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "Renault Kwid",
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
            modelName = "Duster 110",
            category = "CAR",
            ecuSystem = "Continental SID306 / SID310 1.5 dCi",
            visualType = VehicleVisualType.SUV,
            crankPattern = "Duster 110 dCi",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 118,
            defaultMaf = 20
        ),
        VehicleModel(
            id = "toyota_innova",
            arduinoVehId = 42,
            arduinoName = "INNOVA",
            brand = "TOYOTA",
            modelName = "Innova",
            category = "CAR",
            ecuSystem = "Denso 2KD-FTV / 1GD-FTV",
            visualType = VehicleVisualType.SUV,
            crankPattern = "Toyota Innova 36-2",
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
            modelName = "Etios",
            category = "CAR",
            ecuSystem = "Bosch EDC17C47 1ND-TV",
            visualType = VehicleVisualType.CAR_SEDAN,
            crankPattern = "Toyota Etios",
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
            category = "CAR",
            ecuSystem = "Bosch EDC17C10 / Delphi TDCi",
            visualType = VehicleVisualType.CAR_HATCH,
            crankPattern = "Ford Figo 60-2",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 112,
            defaultMaf = 16
        ),
        VehicleModel(
            id = "tata_aria_safari_dicor",
            arduinoVehId = 6,
            arduinoName = "TATAARIS",
            brand = "TATA",
            modelName = "Aria / Safari Dicor",
            category = "CAR",
            ecuSystem = "Delphi DCM3.2 / Bosch 2.2 DiCOR",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Window Bosch",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 120,
            defaultMaf = 24
        ),
        VehicleModel(
            id = "mahindra_scorpio_mhawk",
            arduinoVehId = 11,
            arduinoName = "SCORPIO-MAHAWK",
            brand = "MAHINDRA",
            modelName = "Scorpio mHawk",
            category = "CAR",
            ecuSystem = "Bosch EDC17C55 / SCORPIO-MAHAWK",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Window EDC17",
            defaultRpm = 750,
            defaultRail = 350,
            defaultEct = 88,
            defaultBoostMap = 124,
            defaultMaf = 26
        ),
        VehicleModel(
            id = "mahindra_xuv_bs6_md1",
            arduinoVehId = 23,
            arduinoName = "MD1-4CY",
            brand = "MAHINDRA",
            modelName = "Bolero / XUV BS6 MD1",
            category = "CAR",
            ecuSystem = "Bosch MD1CS018 4-Cyl",
            visualType = VehicleVisualType.SUV,
            crankPattern = "60-2 + 3-Window MD1",
            defaultRpm = 750,
            defaultRail = 400,
            defaultEct = 88,
            defaultBoostMap = 125,
            defaultMaf = 26
        ),

        // ==================== TRUCK / HCV ====================
        VehicleModel(
            id = "bharatbenz_bs6_truck",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ",
            modelName = "BharatBenz BS6 Heavy",
            category = "HCV",
            ecuSystem = "Bosch TRUCK BS6 / MD1 Heavy",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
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
            modelName = "Cummins ISBe / BS6",
            category = "HCV",
            ecuSystem = "Cummins CM2220 / CM2350",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window Cummins",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 145,
            defaultMaf = 46
        ),
        VehicleModel(
            id = "tata_1212_md1",
            arduinoVehId = 46,
            arduinoName = "MD1 TATA 1212",
            brand = "TATA",
            modelName = "Tata 1212 / Heavy MD1",
            category = "HCV",
            ecuSystem = "Bosch MD1 TATA 1212",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window MD1",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 138,
            defaultMaf = 40
        ),
        VehicleModel(
            id = "tata_prima_bs6",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "TATA",
            modelName = "Tata Ultra / Signa BS6",
            category = "HCV",
            ecuSystem = "Bosch TRUCK BS6",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 140,
            defaultMaf = 42
        ),
        VehicleModel(
            id = "ashok_leyland_ecomet_bs6",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "ASHOK LEYLAND",
            modelName = "Ecomet / Boss BS6",
            category = "HCV",
            ecuSystem = "Bosch TRUCK BS6 / H6 i-Gen6",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 140,
            defaultMaf = 42
        ),
        VehicleModel(
            id = "mahindra_blazo_bs6",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "MAHINDRA",
            modelName = "Blazo X / Furio Heavy BS6",
            category = "HCV",
            ecuSystem = "Bosch TRUCK BS6 / mPower",
            visualType = VehicleVisualType.COMMERCIAL_TRUCK,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 650,
            defaultRail = 450,
            defaultEct = 88,
            defaultBoostMap = 142,
            defaultMaf = 44
        ),

        // ==================== BUS ====================
        VehicleModel(
            id = "tata_starbus_bs6",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "TATA",
            modelName = "Starbus / MarcoPolo BS6",
            category = "BUS",
            ecuSystem = "Bosch TRUCK BS6 Transit",
            visualType = VehicleVisualType.BUS,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 650,
            defaultRail = 400,
            defaultEct = 86,
            defaultBoostMap = 134,
            defaultMaf = 38
        ),
        VehicleModel(
            id = "ashok_leyland_viking_bs6",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "ASHOK LEYLAND",
            modelName = "Viking / Lynx BS6 Coach",
            category = "BUS",
            ecuSystem = "Bosch TRUCK BS6 / i-Gen6",
            visualType = VehicleVisualType.BUS,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 650,
            defaultRail = 400,
            defaultEct = 86,
            defaultBoostMap = 134,
            defaultMaf = 38
        ),
        VehicleModel(
            id = "bharatbenz_coach_bs6",
            arduinoVehId = 38,
            arduinoName = "TRUCK BS6",
            brand = "BHARATBENZ",
            modelName = "Staff / Intercity Coach BS6",
            category = "BUS",
            ecuSystem = "Bosch TRUCK BS6 Coach",
            visualType = VehicleVisualType.BUS,
            crankPattern = "60-2 + 3-Window BS6",
            defaultRpm = 650,
            defaultRail = 400,
            defaultEct = 86,
            defaultBoostMap = 136,
            defaultMaf = 40
        ),
        VehicleModel(
            id = "force_traveller_bus",
            arduinoVehId = 37,
            arduinoName = "FORCE TRAVLER",
            brand = "FORCE",
            modelName = "Traveller / Urbania School Bus",
            category = "BUS",
            ecuSystem = "Bosch EDC17 FM 2.6 CR",
            visualType = VehicleVisualType.BUS,
            crankPattern = "60-2 + 3-Window Bosch",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 86,
            defaultBoostMap = 122,
            defaultMaf = 28
        ),
        VehicleModel(
            id = "cummins_transit_bus",
            arduinoVehId = 44,
            arduinoName = "CUMMINS",
            brand = "CUMMINS",
            modelName = "Cummins ISBe Coach Bus",
            category = "BUS",
            ecuSystem = "Cummins CM2220 / CM2350",
            visualType = VehicleVisualType.BUS,
            crankPattern = "60-2 + 3-Window Cummins",
            defaultRpm = 650,
            defaultRail = 420,
            defaultEct = 86,
            defaultBoostMap = 138,
            defaultMaf = 40
        ),

        // ==================== GENERIC TRIGGER WHEELS & TEST ====================
        VehicleModel(
            id = "generic_60_2",
            arduinoVehId = 21,
            arduinoName = "60-2",
            brand = "GENERIC",
            modelName = "60-2 Trigger Wheel",
            category = "GENERIC",
            ecuSystem = "Universal 60-2 Bosch / Inductive",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "60-2",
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
            category = "GENERIC",
            ecuSystem = "Universal 36-2 Toyota / Denso",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "36-2",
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
            category = "GENERIC",
            ecuSystem = "Universal 36-1 Ford / EDIS",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "36-1",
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
            category = "GENERIC",
            ecuSystem = "Universal 44-2 Pattern",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "44-2",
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
            category = "GENERIC",
            ecuSystem = "Universal 24-2 Pattern",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "24-2",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_12_1",
            arduinoVehId = 16,
            arduinoName = "12-1",
            brand = "GENERIC",
            modelName = "12-1 Trigger Wheel",
            category = "GENERIC",
            ecuSystem = "Universal 12-1 Hall Pattern",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "12-1",
            defaultRpm = 700,
            defaultRail = 350,
            defaultEct = 85
        ),
        VehicleModel(
            id = "generic_meter_test",
            arduinoVehId = 29,
            arduinoName = "METER-TEST",
            brand = "GENERIC",
            modelName = "Meter Test",
            category = "GENERIC",
            ecuSystem = "Bench Tachometer & Cluster Test",
            visualType = VehicleVisualType.TRIGGER_WHEEL,
            crankPattern = "METER-TEST",
            defaultRpm = 1000,
            defaultRail = 0,
            defaultEct = 85,
            defaultSpeed = 60
        )
    )

    fun vehiclesForCategory(category: VehicleCategoryType): List<VehicleModel> {
        return allVehicles.filter { it.category.equals(category.name, ignoreCase = true) }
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

    fun vehiclesForLcvBrand(brand: String): List<VehicleModel> {
        return allVehicles.filter {
            it.category.equals("LCV", ignoreCase = true) && it.brand.equals(brand, ignoreCase = true)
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
    val boostMapKpa: Int = 105,
    val mafGramsSec: Int = 18,
    val camSyncEnabled: Boolean = true,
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
    version = 3,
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
            serialCommand = "CAM:1 / CAM:0",
            wiringNote = "Phase-locked camshaft window output synchronized to D2 crank teeth. Disabled automatically when Cam Sync is switched off (Crank Only)."
        ),
        ArduinoPinAssignment(
            pin = "D11",
            portRegister = "PB3 (Timer2 OC2A)",
            signalName = "Acceleration Pedal (APP)",
            shortTag = "ACC",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "PWM 0–255 -> RC 0–5V Analog Filter",
            serialCommand = "ACC:0–100",
            wiringNote = "0–100% accelerator slider maps to 8-bit PWM duty (0–255). Feed through an RC low-pass filter (10 kOhm + 10 uF) to output smooth 0.00V–5.00V analog pedal voltage.",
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
            pin = "D10",
            portRegister = "PB2 (Timer1 OC1B)",
            signalName = "Boost Pressure / Air Mass (MAP / MAF)",
            shortTag = "MAP/MAF",
            category = ArduinoPinCategory.ANALOG_PWM,
            signalFormat = "PWM 0–255 -> RC 0–5V Analog Filter",
            serialCommand = "MAP:100–300, MAF:0–500",
            wiringNote = "Auxiliary analog sensor channel smoothed via RC low-pass filter for turbo boost MAP (100–300 kPa) or MAF (0–500 g/s) bench testing.",
            requiresRcFilter = true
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

    fun accelRcVoltage(percent: Int): Float {
        val clamped = percent.coerceIn(0, 100)
        return (clamped / 100f) * 5.0f
    }

    fun accelRcVoltageString(percent: Int): String {
        return String.format(Locale.US, "%.2fV", accelRcVoltage(percent))
    }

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

