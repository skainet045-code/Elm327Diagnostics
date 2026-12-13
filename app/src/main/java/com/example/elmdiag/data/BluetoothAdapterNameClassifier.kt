package com.example.elmdiag.data

/**
 * Heuristic for prioritizing likely OBD adapters in a Bluetooth device list.
 * Device names are user-editable and are not proof of adapter type or protocol.
 */
object BluetoothAdapterNameClassifier {
    private val obdNameMarkers = listOf("OBD", "ELM", "V-LINK", "VLINK", "VEEPEAK", "KONNWEI")

    fun isLikelyObdAdapter(name: String): Boolean {
        val normalized = name.trim().uppercase()
        return normalized.isNotEmpty() && obdNameMarkers.any(normalized::contains)
    }
}
