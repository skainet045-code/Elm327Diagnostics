package com.example.elmdiag.domain
/** Parser for standard OBD-II Mode 01 sensor replies and Mode 03 DTC replies. */
class ObdParser(private val definitions:List<PidDefinition>) {
 fun parseMode01(response:String):List<ObdReading> {
  val bytes=normalize(response); val marker=bytes.indexOf("41"); if(marker<0 || bytes.length<marker+6) return emptyList()
  val pid=bytes.substring(marker+2,marker+4); val def=definitions.firstOrNull { it.pid.equals(pid,true) } ?: return emptyList()
  val data=bytes.substring(marker+4); val a=data.byteAt(0) ?: return emptyList(); val b=data.byteAt(2) ?: 0
  val value=when(def.formula) { "rpm" -> (a*256+b)/4.0; "temperature" -> a-40.0; "speed" -> a.toDouble(); "maf" -> (a*256+b)/100.0; "load" -> a*100.0/255.0; "voltage" -> (a*256+b)/1000.0; else -> return emptyList() }
  return listOf(ObdReading(pid,def.name,value,def.unit))
 }
 fun parseMode03(response:String):List<TroubleCode> {
  val bytes=normalize(response); val marker=bytes.indexOf("43"); if(marker<0) return emptyList()
  val payload=bytes.substring(marker+2); val result=mutableListOf<TroubleCode>(); var i=0
  while(i+4<=payload.length) { val a=payload.byteAt(i) ?: break; val b=payload.byteAt(i+2) ?: break
   if(a!=0 || b!=0) { val prefix=when((a shr 6) and 3) { 0->'P'; 1->'C'; 2->'B'; else->'U' }; result+=TroubleCode(prefix.toString()+( (a shr 4) and 3).toString()+(a and 15).toString(16).uppercase()+(b shr 4).toString(16).uppercase()+(b and 15).toString(16).uppercase()) }
   i+=4
  }; return result
 }
 private fun normalize(s:String)=s.uppercase().replace(Regex("[^0-9A-F]"),"")
 private fun String.byteAt(i:Int)=if(i+2<=length) substring(i,i+2).toIntOrNull(16) else null
}
