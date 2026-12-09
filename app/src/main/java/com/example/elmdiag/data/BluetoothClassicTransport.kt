package com.example.elmdiag.data
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.example.elmdiag.domain.ElmTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.util.UUID
/** RFCOMM/SPP transport for Bluetooth Classic ELM327 adapters. */
class BluetoothClassicTransport(private val device: BluetoothDevice, private val readTimeoutMs: Int = 8000) : ElmTransport {
 companion object { val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB") }
 @Volatile private var socket: BluetoothSocket? = null
 private var input: BufferedInputStream? = null
 private var output: BufferedOutputStream? = null
 override suspend fun connect() = withContext(Dispatchers.IO) {
  disconnectInternal()
  val candidate = device.createRfcommSocketToServiceRecord(SPP_UUID)
  try { candidate.connect(); socket=candidate; input=BufferedInputStream(candidate.inputStream); output=BufferedOutputStream(candidate.outputStream) }
  catch(t:Throwable) { runCatching { candidate.close() }; throw t }
 }
 override suspend fun disconnect() = withContext(Dispatchers.IO) { disconnectInternal() }
 override fun isConnected() = socket?.isConnected == true
 override suspend fun sendCommand(cmd:String):String = withContext(Dispatchers.IO) {
  require(cmd.isNotBlank()); check(isConnected()) { "Bluetooth Classic adapter is not connected" }
  val writer=output ?: error("Output stream unavailable"); val reader=input ?: error("Input stream unavailable")
  writer.write((cmd.trim()+"\r").toByteArray(Charsets.US_ASCII)); writer.flush()
  val response=StringBuilder(); val started=System.currentTimeMillis()
  while(System.currentTimeMillis()-started<readTimeoutMs) {
   if(reader.available()==0) { Thread.sleep(15); continue }
   val next=reader.read(); if(next<0) error("Bluetooth adapter disconnected")
   if(next.toChar()=='>') return@withContext response.toString()
   response.append(next.toChar())
  }
  disconnectInternal(); throw java.net.SocketTimeoutException("Timed out waiting for ELM327 prompt")
 }
 private fun disconnectInternal() { val old=socket; socket=null; input=null; output=null; runCatching { old?.close() } }
}
