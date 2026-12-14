package com.example.elmdiag.data

import com.example.elmdiag.domain.ElmTransport
import com.example.elmdiag.domain.IsoTpFrameCodec
import com.example.elmdiag.domain.HvBatterySnapshot
import java.io.IOException
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class VirtualEcuProfile(
    val title: String,
    val defaultProtocol: String,
    val description: String
) {
    LADA_KALINA_M74("Lada Kalina · М74 / KWP2000", "5",
        "K-Line, ISO 14230-4 Fast Init; OBD-II и демонстрационный запрос М74 2101."),
    MODERN_CAN_UDS("Иномарка · CAN / UDS", "6",
        "ISO 15765-4, 11 bit / 500 kbit/s; OBD-II, UDS DID и многокадровые ответы."),
    HYBRID_EV_DEMO("Электромобиль · HV DEMO", "6",
        "Симулятор BEV: демонстрационные SOC/SOH, напряжение, ток, температуры и скорость. Не данные реального автомобиля."),
    COMMERCIAL_J1939("Коммерческий транспорт · J1939", "A",
        "SAE J1939, 29 bit / 250 kbit/s; запросы PGN и DM1. ATSP0 имитирует автоопределение.")
}

enum class VirtualElmCloneVersion(val title: String, internal val banner: String) {
    V1_5("Клон ELM327 v1.5", "ELM327 v1.5"),
    V2_1("Клон ELM327 v2.1", "ELM327 v2.1")
}

enum class VirtualElmFaultMode(val title: String) {
    NONE("Без сбоев"),
    BAD_CONTACT("Плохой контакт"),
    NO_DATA("NO DATA"),
    DISCONNECT("Разрыв связи")
}

/**
 * Transport-level ELM327/ECU simulator. Commands and responses cross the same
 * ElmTransport boundary as physical Bluetooth, USB and Wi-Fi adapters.
 * This software fixture is not a vehicle emulator certified for conformance testing.
 */
class VirtualElmTransport(
    val profile: VirtualEcuProfile,
    val cloneVersion: VirtualElmCloneVersion = VirtualElmCloneVersion.V1_5,
    initialFaultMode: VirtualElmFaultMode = VirtualElmFaultMode.NONE
) : ElmTransport {
    @Volatile private var connected = false
    @Volatile private var faultMode = initialFaultMode
    private var selectedProtocol = profile.defaultProtocol
    private var headersEnabled = false
    private var requestHeader = ""
    private var ecuRequestCount = 0
    private val startedAtNanos = System.nanoTime()

    /** Synthetic high-voltage values are exposed only by the explicit EV simulator profile. */
    fun currentHvBatterySnapshot(): HvBatterySnapshot? {
        if (!isEvDemo()) return null
        val base = HvBatterySnapshot.simulatorFixture()
        return base.copy(
            socPercent = (72.0 + 1.8 * wave(0.08)).coerceIn(0.0, 100.0),
            packVoltageVolts = 358.4 + 2.2 * wave(0.17),
            packCurrentAmps = -8.5 + 6.0 * wave(0.31),
            moduleTemperaturesCelsius = listOf(24.0 + wave(0.11), 25.0 + wave(0.13), 26.0 + wave(0.15), 25.0 + wave(0.09)),
            isSimulatorData = true
        )
    }

    private fun isEvDemo(): Boolean = profile == VirtualEcuProfile.HYBRID_EV_DEMO
    fun setFaultMode(mode: VirtualElmFaultMode) { faultMode = mode }
    fun currentFaultMode(): VirtualElmFaultMode = faultMode

    override suspend fun connect() {
        connected = true
        selectedProtocol = profile.defaultProtocol
        headersEnabled = false
        requestHeader = ""
        ecuRequestCount = 0
    }

    override suspend fun disconnect() { connected = false }
    override fun isConnected(): Boolean = connected

    override suspend fun sendCommand(cmd: String): String {
        check(connected) { "Virtual ELM327 is disconnected" }
        val command = cmd.uppercase().filterNot(Char::isWhitespace).removeSuffix(">")
        require(command.isNotBlank()) { "ELM command must not be blank" }
        if (command.startsWith("AT")) return handleAtCommand(command)

        ecuRequestCount++
        when (faultMode) {
            VirtualElmFaultMode.NONE -> Unit
            VirtualElmFaultMode.BAD_CONTACT -> when (ecuRequestCount % 6) {
                1 -> return "?"
                2 -> return "STOPPED"
                3 -> return "NO DATA"
                4 -> return "BUS INIT: ... ERROR"
                5 -> return "UNABLE TO CONNECT"
                else -> Unit
            }
            VirtualElmFaultMode.NO_DATA -> return "NO DATA"
            VirtualElmFaultMode.DISCONNECT -> {
                // One-shot fault: a later automatic reconnect can establish a healthy session.
                faultMode = VirtualElmFaultMode.NONE
                connected = false
                throw IOException("Simulated ELM327 cable/contact disconnect during ECU request")
            }
        }

        delay(if (profile == VirtualEcuProfile.LADA_KALINA_M74) 55L else 8L)
        return handleEcuCommand(command)
    }

    private fun handleAtCommand(command: String): String = when {
        command == "ATZ" -> {
            headersEnabled = false
            requestHeader = ""
            selectedProtocol = profile.defaultProtocol
            cloneVersion.banner
        }
        command in setOf("ATE0", "ATE1", "ATL0", "ATL1", "ATS0", "ATS1",
            "ATAT0", "ATAT1", "ATCAF0", "ATCAF1", "ATCFC0", "ATCFC1") -> "OK"
        command.startsWith("ATST") -> "OK"
        command == "ATH1" -> { headersEnabled = true; "OK" }
        command == "ATH0" -> { headersEnabled = false; "OK" }
        command.startsWith("ATSP") -> {
            val requested = command.removePrefix("ATSP")
            selectedProtocol = if (requested == "0") profile.defaultProtocol else requested
            if (selectedProtocol in setOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "A")) "OK" else "?"
        }
        command.startsWith("ATSH") -> {
            requestHeader = command.removePrefix("ATSH")
            if (requestHeader.isNotEmpty() && requestHeader.all { it in "0123456789ABCDEF" }) "OK" else "?"
        }
        command == "ATDPN" -> selectedProtocol
        command == "ATDP" -> when (selectedProtocol) {
            "3" -> "ISO 9141-2"
            "4" -> "ISO 14230-4 (KWP 5 BAUD INIT)"
            "5" -> "ISO 14230-4 (KWP FAST INIT)"
            "6" -> "ISO 15765-4 (CAN 11/500)"
            "7" -> "ISO 15765-4 (CAN 29/500)"
            "A" -> "SAE J1939 (CAN 29/250)"
            else -> "AUTO, " + profile.description
        }
        command == "ATRV" -> adapterVoltage()
        command == "ATMA" -> if (profile == VirtualEcuProfile.COMMERCIAL_J1939) j1939Dm1Frame() else "NO DATA"
        command == "AT@1" -> "VIRTUAL ELM327 ADAPTER"
        command == "AT@2" -> if (profile == VirtualEcuProfile.HYBRID_EV_DEMO) "VIRTUAL HV BATTERY ECU • SIMULATED" else "OPENAI DEMO ECU"
        else -> "?"
    }

    private fun handleEcuCommand(command: String): String {
        if (supportsDemoEcu() && command.startsWith("22") && command.length == 6 && command.substring(2) != "F40D") return demoDid(command) ?: "7F2231"
        if (profile == VirtualEcuProfile.COMMERCIAL_J1939 &&
            (command.contains("00FECA") || command == "FECA" || command == "00FECB")
        ) return j1939Dm1Frame()

        return when (command) {
            "0100" -> obdPidBitmap(0x00)
            "0120" -> obdPidBitmap(0x20)
            "0140" -> obdPidBitmap(0x40)
            "0101" -> if (isEvDemo()) "7F0112" else "4101" + if (engineRunning()) "84000000" else "44000000"
            "0104" -> if (isEvDemo()) "7F0112" else "4104%02X".format(((22 + 4.0 * wave(0.7)).roundToInt().coerceIn(0, 100) * 255 / 100))
            "0105" -> if (isEvDemo()) "7F0112" else "4105%02X".format((coolantCelsius() + 40).coerceIn(0, 215))
            "010C" -> if (isEvDemo()) "7F0112" else "410C%04X".format((engineRpm() * 4).roundToInt().coerceIn(0, 65535))
            "010D" -> "410D%02X".format((42 + 8 * wave(0.25)).roundToInt().coerceIn(0, 255))
            "010E" -> "410E48"
            "0114" -> "41143C80"
            "0115" -> "41153B7E"
            "0116" -> "41163A7D"
            "0117" -> "4117397C"
            "011C" -> "411C06"
            "011F" -> "411F0384"
            "0121" -> "4121002A"
            "0123" -> "412303E8"
            "012F" -> "412F93"
            "0133" -> "41330065"
            "0143" -> "41430050"
            "0144" -> "41448000"
            "0145" -> "41454000"
            "0146" -> "414632"
            "0147" -> "41474000"
            "0148" -> "41484000"
            "0149" -> "41494A"
            "014C" -> "414C55"
            "015C" -> "415C0398"
            "015E" -> "415E0014"
            "010F" -> if (isEvDemo()) "7F0112" else "410F%02X".format((24 + 2 * wave(0.5) + 40).roundToInt().coerceIn(0, 255))
            "0110" -> if (isEvDemo()) "7F0112" else "4110%04X".format((45 + 5 * wave(0.6)).roundToInt().coerceIn(0, 65535))
            "0111" -> if (isEvDemo()) "7F0112" else "4111%02X".format((13 + 2 * wave(0.8)).roundToInt().coerceIn(0, 100) * 255 / 100)
            "0142" -> "7F0112"
            "03" -> "4301330000"
            "04" -> "44"
            "2101" -> if (profile == VirtualEcuProfile.LADA_KALINA_M74) kwpM74LiveData() else "7F2131"
            "22F40D" -> if (profile == VirtualEcuProfile.MODERN_CAN_UDS) "62F40D00%02X".format(coolantCelsius()) else "7F2231"
            "22F190" -> if (supportsDemoEcu()) udsMultiFrame("62F190" + asciiHex("DEMO1234567890123")) else "7F2231"
            "1902", "1902FF" -> if (supportsDemoEcu()) udsMultiFrame(demoDtcPayload()) else "7F1911"
            "3E00" -> "7E00"
            "1003" -> if (profile == VirtualEcuProfile.MODERN_CAN_UDS) "5003003201F4" else "7F1022"
            "2F", "2F0000", "2F000001" -> "7F2F22"
            "30" -> "7F3011"
            else -> when {
                command.startsWith("01") && command.length == 4 -> "7F0112"
                command.startsWith("22") && command.length == 6 -> "7F2231"
                command.startsWith("19") -> "7F1911"
                command.startsWith("2F") -> "7F2F22"
                command.startsWith("30") -> "7F3011"
                else -> "?"
            }
        }
    }

    private fun obdPidBitmap(base: Int): String {
        val supported = if (isEvDemo()) setOf(0x0D) else setOf(0x04,0x05,0x06,0x07,0x08,0x09,0x0A,0x0B,0x0C,0x0D,0x0E,0x0F,0x10,0x11,0x14,0x15,0x16,0x17,0x1C,0x1F,0x21,0x23,0x2F,0x33,0x42,0x43,0x44,0x46,0x49,0x4C,0x5C,0x5E)
        var mask = 0L
        supported.filter { it in (base + 1)..(base + 32) }.forEach { pid ->
            mask = mask or (1L shl (32 - (pid - base)))
        }
        return "41%02X%08X".format(base, mask)
    }

    private fun demoDid(command: String): String? {
        val did = command.substring(2)
        val role = when (requestHeader) { "", "7E0" -> "ENGINE"; "7E1" -> "TCM"; "7E2" -> "ABS"; "7E3" -> "CLIMATE"; else -> "SRS" }
        val payload = when (did) {
            "F187" -> asciiHex("DEMO-$role")
            "F189" -> asciiHex("SIM-1.0")
            "F190" -> asciiHex("DEMO1234567890123")
            "F191" -> asciiHex("VIRTUAL-$role")
            "D100" -> "48"; "D101" -> "3C"; "D102" -> "3D"; "D103" -> "3B"; "D104" -> "3C"; "D105" -> "0E"
            else -> if (isEvDemo()) when (did) {
                "D110" -> "48"; "D111" -> "5E"; "D112" -> "0E00"; "D113" -> "FFAA"
                "D114" -> "00C8"; "D115" -> "42"; "D116" -> "40"; "D117" -> "0E1C"
                "D118" -> "0E2C"; "D119" -> "2008"; "D11A" -> "3C"; "D11B" -> "44"
                "D11C" -> "7C"; "D11D" -> "48"; "D11E" -> "60"; "D11F" -> "3F"
                else -> return null
            } else return null
        }
        return udsMultiFrame("62$did$payload")
    }

    private fun supportsDemoEcu(): Boolean =
        (profile == VirtualEcuProfile.MODERN_CAN_UDS || isEvDemo()) &&
            (requestHeader.isEmpty() || requestHeader in setOf("7E0", "7E1", "7E2", "7E3", "7E4"))

    private fun demoDtcPayload(): String = "5902FF" + when (requestHeader) {
        "7E1" -> "010C21000001"; "7E2" -> "C00311000001"; "7E3" -> "B10021000001"
        "7E4" -> "B00231000001"; else -> "010133000001"
    }

    private fun kwpM74LiveData(): String {
        val rpm = engineRpm().roundToInt().coerceIn(0, 65535)
        val coolant = coolantCelsius().coerceIn(0, 255)
        return "6101%04X%02X%02X".format(rpm, coolant, (adapterVoltage().dropLast(1).toDouble() * 10).roundToInt())
    }

    private fun udsMultiFrame(payloadHex: String): String {
        val payload = payloadHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val frames = IsoTpFrameCodec.segment(payload)
        val responseId = when {
            requestHeader.matches(Regex("7E[0-7]")) -> (requestHeader.toInt(16) + 8).toString(16).uppercase().padStart(3, '0')
            requestHeader.startsWith("18") -> "18DAF110"
            else -> "7E8"
        }
        return frames.joinToString(separator = "\r\n") { frame ->
            val bytes = frame.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
            if (headersEnabled) "$responseId " + frame.size.toString(16).uppercase().padStart(2, '0') + " $bytes"
            else bytes
        }
    }

    private fun j1939Dm1Frame(): String = "18FECA00 08 000001000802FFFF"

    private fun adapterVoltage(): String = "%.1fV".format(
        (13.85 + 0.18 * wave(0.12)).coerceIn(12.0, 15.0)
    )

    private fun engineRunning(): Boolean = true
    private fun engineRpm(): Double {
        val center = if (profile == VirtualEcuProfile.LADA_KALINA_M74) 850.0 else 780.0
        return center + 48.0 * wave(0.55)
    }
    private fun coolantCelsius(): Int = (88.0 + 2.5 * wave(0.16)).roundToInt()
    private fun wave(rate: Double): Double {
        val elapsedSeconds = (System.nanoTime() - startedAtNanos) / 1_000_000_000.0
        return sin(elapsedSeconds * rate)
    }
    private fun asciiHex(value: String): String = value.toByteArray(Charsets.US_ASCII)
        .joinToString("") { "%02X".format(it.toInt() and 0xFF) }
}
