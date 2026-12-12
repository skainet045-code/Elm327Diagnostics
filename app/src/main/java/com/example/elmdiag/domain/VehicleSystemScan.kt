package com.example.elmdiag.domain

/**
 * Conservative ISO 15765-4 11-bit physical-address candidates.
 * 7E0..7E7 are candidates only: their presence and system role are vehicle-specific.
 * No ABS/SRS/BCM/EPS/IPC address is assumed because there is no universal UDS address map.
 */
data class VehicleEcuScanCandidate(
    val requestCanId: String,
    val responseCanId: String,
    val displayName: String
)

data class VehicleEcuScanResult(
    val candidate: VehicleEcuScanCandidate,
    val dtcs: List<UdsDtcRecord>,
    val rawResponse: String
)

object VehicleSystemScan {
    val candidates: List<VehicleEcuScanCandidate> = (0x7E0..0x7E7).map { requestId ->
        val request = requestId.toString(16).uppercase().padStart(3, '0')
        val response = (requestId + 8).toString(16).uppercase().padStart(3, '0')
        VehicleEcuScanCandidate(
            requestCanId = request,
            responseCanId = response,
            displayName = if (requestId == 0x7E0) "Силовой агрегат (роль не подтверждена)" else "Дополнительный ECU $request"
        )
    }

    fun protocolSelectionFor11BitCan(protocolNumber: String): String? =
        when (protocolNumber.uppercase()) {
            "6" -> "6"
            "8" -> "8"
            else -> null
        }
}
