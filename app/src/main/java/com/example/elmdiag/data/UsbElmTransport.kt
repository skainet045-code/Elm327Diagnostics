package com.example.elmdiag.data
import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.Build
import com.example.elmdiag.domain.ElmTransport
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
/** USB serial transport for CH340, FTDI and CP210x adapters. */
class UsbElmTransport(private val context:Context, private val selectedDevice:UsbDevice?=null, private val baudRate:Int=38400):ElmTransport {
 companion object { private const val ACTION="com.example.elmdiag.USB_PERMISSION" }
 private val manager=context.getSystemService(Context.USB_SERVICE) as UsbManager
 @Volatile private var port:UsbSerialPort?=null
 private var connection:UsbDeviceConnection?=null
 override suspend fun connect()=withContext(Dispatchers.IO) {
  val driver=UsbSerialProber.getDefaultProber().findAllDrivers(manager).firstOrNull { selectedDevice==null || it.device.deviceId==selectedDevice.deviceId } ?: error("No supported USB serial adapter found")
  if(!manager.hasPermission(driver.device)) requestPermission(driver.device)
  val opened=manager.openDevice(driver.device) ?: error("Could not open USB adapter")
  try { val p=driver.ports.firstOrNull() ?: error("USB serial port unavailable"); p.open(opened); p.setParameters(baudRate,8,UsbSerialPort.STOPBITS_1,UsbSerialPort.PARITY_NONE); connection=opened; port=p }
  catch(t:Throwable) { opened.close(); throw t }
 }
 private suspend fun requestPermission(device:UsbDevice)=suspendCancellableCoroutine { cont ->
  val filter=IntentFilter(ACTION)
  val receiver=object:BroadcastReceiver() { override fun onReceive(ctx:Context,intent:Intent) {
   runCatching { context.unregisterReceiver(this) }
   if(intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false)) { if(cont.isActive) cont.resume(Unit) }
   else if(cont.isActive) cont.resumeWithException(SecurityException("USB permission denied"))
  } }
  if(Build.VERSION.SDK_INT>=33) { context.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED) } else { @Suppress("DEPRECATION") context.registerReceiver(receiver,filter) }
  val pi=PendingIntent.getBroadcast(context,0,Intent(ACTION).setPackage(context.packageName),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  manager.requestPermission(device,pi); cont.invokeOnCancellation { runCatching { context.unregisterReceiver(receiver) } }
 }
 override suspend fun disconnect()=withContext(Dispatchers.IO) { runCatching { port?.close() }; port=null; runCatching { connection?.close() }; connection=null }
 override fun isConnected()=port!=null && connection!=null
 override suspend fun sendCommand(cmd:String)=withContext(Dispatchers.IO) {
  require(cmd.isNotBlank()); val p=port ?: error("USB adapter not connected")
  p.write((cmd.trim()+"\r").toByteArray(Charsets.US_ASCII),2000)
  val buffer=ByteArray(256); val response=StringBuilder(); val started=System.currentTimeMillis()
  while(System.currentTimeMillis()-started<8000) { val n=p.read(buffer,250); if(n>0) { val chunk=String(buffer,0,n,Charsets.US_ASCII); val end=chunk.indexOf('>'); if(end>=0) { response.append(chunk.substring(0,end)); return@withContext response.toString() }; response.append(chunk) } }
  throw java.net.SocketTimeoutException("USB ELM327 response timed out")
 }
}
