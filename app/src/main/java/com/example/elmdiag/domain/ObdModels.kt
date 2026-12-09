package com.example.elmdiag.domain

data class PidDefinition(val pid:String,val name:String,val unit:String,val description:String="",val formula:String)
data class ObdReading(val pid:String,val name:String,val value:Double,val unit:String)
data class TroubleCode(val code:String,val description:String="",val mode:Int=3)

data class ReadinessStatus(val milOn: Boolean, val storedDtcCount: Int, val statusBytes: String)

data class FreezeFrameSnapshot(val triggerCode: TroubleCode?, val readings: List<ObdReading>)

/** One standardized Mode 06 on-board monitor test result; values remain raw ECU units. */
data class Mode06TestResult(
    val monitorId: Int,
    val testId: Int,
    val measuredValue: Int,
    val minimumLimit: Int,
    val maximumLimit: Int
) {
    val passed: Boolean get() = measuredValue in minimumLimit..maximumLimit
}
