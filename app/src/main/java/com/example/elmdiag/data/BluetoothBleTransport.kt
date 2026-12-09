package com.example.elmdiag.data
import android.bluetooth.*
import android.content.Context
import android.os.Build
import com.example.elmdiag.domain.ElmTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
/** BLE UART transport using the Nordic UART Service profile. */
class BluetoothBleTransport(private val context:Context, private val device:BluetoothDevice,
 private val serviceUuid:UUID=UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E"),
 private val writeUuid:UUID=UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E"),
 private val notifyUuid:UUID=UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")):ElmTransport {
 @Volatile private var gatt:BluetoothGatt?=null
 @Volatile private var writer:BluetoothGattCharacteristic?=null
 private val lock=Object(); private val response=StringBuilder(); @Volatile private var prompt=false
 override suspend fun connect()=withContext(Dispatchers.IO) {
  disconnect()
  suspendCancellableCoroutine { cont ->
   val callback=object:BluetoothGattCallback() {
    override fun onConnectionStateChange(g:BluetoothGatt,status:Int,state:Int) {
     if(status!=BluetoothGatt.GATT_SUCCESS) { if(cont.isActive) cont.resumeWithException(IllegalStateException("BLE GATT error: "+status)); return }
     if(state==BluetoothProfile.STATE_CONNECTED) g.discoverServices()
     else if(state==BluetoothProfile.STATE_DISCONNECTED && cont.isActive) cont.resumeWithException(IllegalStateException("BLE disconnected"))
    }
    override fun onServicesDiscovered(g:BluetoothGatt,status:Int) {
     val service=g.getService(serviceUuid); val w=service?.getCharacteristic(writeUuid); val n=service?.getCharacteristic(notifyUuid)
     if(status!=BluetoothGatt.GATT_SUCCESS || w==null || n==null) { if(cont.isActive) cont.resumeWithException(IllegalStateException("Nordic UART service not found")); return }
     writer=w; g.setCharacteristicNotification(n,true)
     val d=n.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
     if(d==null) { if(cont.isActive) cont.resumeWithException(IllegalStateException("BLE notification descriptor missing")); return }
     if(Build.VERSION.SDK_INT>=33) g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
     else { @Suppress("DEPRECATION") d.value=BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; @Suppress("DEPRECATION") g.writeDescriptor(d) }
     if(cont.isActive) cont.resume(Unit)
    }
    private fun append(bytes:ByteArray) { synchronized(lock) { bytes.toString(Charsets.US_ASCII).forEach { if(it=='>') prompt=true else response.append(it) }; lock.notifyAll() } }
    override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic) { @Suppress("DEPRECATION") append(c.value ?: byteArrayOf()) }
    override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic,value:ByteArray) { append(value) }
   }
   val created=if(Build.VERSION.SDK_INT>=23) device.connectGatt(context,false,callback,BluetoothDevice.TRANSPORT_LE) else device.connectGatt(context,false,callback)
   gatt=created; cont.invokeOnCancellation { runCatching { created.close() } }
  }
 }
 override suspend fun disconnect() { withContext(Dispatchers.IO) { val old=gatt; gatt=null; writer=null; runCatching { old?.disconnect() }; runCatching { old?.close() }; Unit } }
 override fun isConnected()=gatt!=null && writer!=null
 override suspend fun sendCommand(cmd:String)=withContext(Dispatchers.IO) {
  require(cmd.isNotBlank()); val g=gatt ?: error("BLE not connected"); val c=writer ?: error("BLE write characteristic unavailable")
  synchronized(lock) { response.setLength(0); prompt=false }
  val bytes=(cmd.trim()+"\r").toByteArray(Charsets.US_ASCII)
  val queued=if(Build.VERSION.SDK_INT>=33) g.writeCharacteristic(c,bytes,BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)==BluetoothGatt.GATT_SUCCESS
  else { @Suppress("DEPRECATION") c.value=bytes; @Suppress("DEPRECATION") c.writeType=BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT; @Suppress("DEPRECATION") g.writeCharacteristic(c) }
  check(queued) { "BLE write could not be queued" }
  val until=System.currentTimeMillis()+8000
  synchronized(lock) { while(!prompt && System.currentTimeMillis()<until) lock.wait(100); if(!prompt) throw java.net.SocketTimeoutException("BLE ELM327 response timed out"); response.toString() }
 }
}
