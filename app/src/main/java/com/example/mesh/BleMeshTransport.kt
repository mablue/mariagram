package com.example.mesh

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.example.data.MeshCapsuleEntity
import com.example.nostr.NostrEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Routerless Bluetooth Low Energy (BLE) GATT Blind Capsule Relay.
 * Allows phones in physical proximity with zero Wi-Fi/Hotspot/cellular infrastructure
 * to exchange encrypted NIP-59 & signed Mariagram capsules opportunistically.
 * All Bluetooth APIs are permission-checked and guarded against hardware/emulator absence.
 */
class BleMeshTransport(context: Context) {

    private val appContext = context.applicationContext
    private var scope: CoroutineScope? = null
    private var scanJob: Job? = null
    private var gattServer: BluetoothGattServer? = null
    private var advertiseCallback: AdvertiseCallback? = null
    private var scanCallback: ScanCallback? = null
    private val lastSyncedDevices = ConcurrentHashMap<String, Long>()
    private val writeBuffers = ConcurrentHashMap<String, ByteArrayOutputStream>()

    private val _bleStatus = MutableStateFlow("Off")
    val bleStatus: StateFlow<String> = _bleStatus.asStateFlow()

    private val _bleSyncCount = MutableStateFlow(0)
    val bleSyncCount: StateFlow<Int> = _bleSyncCount.asStateFlow()

    fun hasBlePermissions(): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun start(
        loadSyncCapsules: suspend (Int) -> List<MeshCapsuleEntity>,
        onBlindEventReceived: suspend (NostrEvent, Int) -> Boolean
    ) {
        stop()
        if (!hasBlePermissions()) {
            _bleStatus.value = "Permission needed"
            return
        }
        val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _bleStatus.value = "Bluetooth disabled"
            return
        }

        val bleScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = bleScope

        runCatching {
            setupGattServer(manager, bleScope, loadSyncCapsules, onBlindEventReceived)
            startAdvertising(adapter)
            startScanningLoop(adapter, bleScope, loadSyncCapsules, onBlindEventReceived)
            _bleStatus.value = "Active • proximity courier"
        }.onFailure {
            _bleStatus.value = "Unavailable on device"
        }
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        scanJob?.cancel()
        scanJob = null
        val manager = runCatching {
            appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        }.getOrNull()
        val adapter = manager?.adapter
        if (hasBlePermissions() && adapter != null) {
            advertiseCallback?.let { cb ->
                runCatching { adapter.bluetoothLeAdvertiser?.stopAdvertising(cb) }
            }
            scanCallback?.let { cb ->
                runCatching { adapter.bluetoothLeScanner?.stopScan(cb) }
            }
        }
        advertiseCallback = null
        scanCallback = null
        runCatching { gattServer?.close() }
        gattServer = null
        writeBuffers.clear()
        scope?.cancel()
        scope = null
        _bleStatus.value = "Off"
    }

    @SuppressLint("MissingPermission")
    private fun setupGattServer(
        manager: BluetoothManager,
        bleScope: CoroutineScope,
        loadSyncCapsules: suspend (Int) -> List<MeshCapsuleEntity>,
        onBlindEventReceived: suspend (NostrEvent, Int) -> Boolean
    ) {
        val serverCallback = object : BluetoothGattServerCallback() {
            override fun onCharacteristicReadRequest(
                device: BluetoothDevice,
                requestId: Int,
                offset: Int,
                characteristic: BluetoothGattCharacteristic
            ) {
                if (characteristic.uuid != CAPSULE_CHAR_UUID) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                    return
                }
                bleScope.launch {
                    val payload = buildBatchPayload(loadSyncCapsules(6)) + FRAME_END.toByteArray(Charsets.UTF_8)
                    val slice = if (offset >= payload.size) {
                        ByteArray(0)
                    } else {
                        payload.copyOfRange(offset, minOf(payload.size, offset + 480))
                    }
                    runCatching {
                        gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
                    }
                }
            }

            override fun onCharacteristicWriteRequest(
                device: BluetoothDevice,
                requestId: Int,
                characteristic: BluetoothGattCharacteristic,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?
            ) {
                if (characteristic.uuid != CAPSULE_CHAR_UUID || value == null) {
                    if (responseNeeded) {
                        gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                    }
                    return
                }
                val buf = writeBuffers.getOrPut(device.address) { ByteArrayOutputStream() }
                if (buf.size() + value.size <= MAX_BLE_BATCH_BYTES) {
                    buf.write(value)
                }
                val currentText = buf.toString(Charsets.UTF_8.name())
                if (currentText.contains(FRAME_END)) {
                    val fullJson = currentText.substringBefore(FRAME_END).toByteArray(Charsets.UTF_8)
                    writeBuffers.remove(device.address)
                    bleScope.launch {
                        val imported = ingestBatchPayload(fullJson, onBlindEventReceived)
                        if (imported > 0) _bleSyncCount.value += imported
                    }
                }
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                }
            }
        }

        val server = manager.openGattServer(appContext, serverCallback) ?: return
        val service = BluetoothGattService(MESH_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        val char = BluetoothGattCharacteristic(
            CAPSULE_CHAR_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ or BluetoothGattCharacteristic.PROPERTY_WRITE,
            BluetoothGattCharacteristic.PERMISSION_READ or BluetoothGattCharacteristic.PERMISSION_WRITE
        )
        service.addCharacteristic(char)
        server.addService(service)
        gattServer = server
    }

    @SuppressLint("MissingPermission")
    private fun startAdvertising(adapter: BluetoothAdapter) {
        val advertiser = adapter.bluetoothLeAdvertiser ?: return
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
            .setConnectable(true)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .build()
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(MESH_SERVICE_UUID))
            .build()
        val cb = object : AdvertiseCallback() {}
        advertiseCallback = cb
        advertiser.startAdvertising(settings, data, cb)
    }

    @SuppressLint("MissingPermission")
    private fun startScanningLoop(
        adapter: BluetoothAdapter,
        bleScope: CoroutineScope,
        loadSyncCapsules: suspend (Int) -> List<MeshCapsuleEntity>,
        onBlindEventReceived: suspend (NostrEvent, Int) -> Boolean
    ) {
        val scanner = adapter.bluetoothLeScanner ?: return
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(MESH_SERVICE_UUID)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build()

        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val now = System.currentTimeMillis()
                val last = lastSyncedDevices[device.address] ?: 0L
                if (now - last < 30_000L) return
                lastSyncedDevices[device.address] = now
                bleScope.launch {
                    exchangeWithGattPeer(device, bleScope, loadSyncCapsules, onBlindEventReceived)
                }
            }
        }
        scanCallback = cb
        scanJob = bleScope.launch {
            while (isActive) {
                runCatching { scanner.startScan(listOf(filter), settings, cb) }
                delay(12_000L)
                runCatching { scanner.stopScan(cb) }
                delay(28_000L)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun exchangeWithGattPeer(
        device: BluetoothDevice,
        bleScope: CoroutineScope,
        loadSyncCapsules: suspend (Int) -> List<MeshCapsuleEntity>,
        onBlindEventReceived: suspend (NostrEvent, Int) -> Boolean
    ) {
        val readBuf = ByteArrayOutputStream()
        var outboundBytes: ByteArray = ByteArray(0)
        var writeOffset = 0
        val chunkSize = 480

        fun sendNextChunk(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (writeOffset >= outboundBytes.size) {
                gatt.disconnect()
                return
            }
            val end = minOf(outboundBytes.size, writeOffset + chunkSize)
            val slice = outboundBytes.copyOfRange(writeOffset, end)
            writeOffset = end
            @Suppress("DEPRECATION")
            characteristic.value = slice
            @Suppress("DEPRECATION")
            if (!gatt.writeCharacteristic(characteristic)) {
                gatt.disconnect()
            }
        }

        device.connectGatt(appContext, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    gatt.requestMtu(512)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    runCatching { gatt.close() }
                }
            }

            override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
                gatt.discoverServices()
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                val char = gatt.getService(MESH_SERVICE_UUID)?.getCharacteristic(CAPSULE_CHAR_UUID)
                if (char == null) {
                    gatt.disconnect()
                    return
                }
                gatt.readCharacteristic(char)
            }

            @Deprecated("Deprecated in Java")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                @Suppress("DEPRECATION")
                val data = characteristic.value
                if (status == BluetoothGatt.GATT_SUCCESS && data != null && data.isNotEmpty()) {
                    if (readBuf.size() + data.size <= MAX_BLE_BATCH_BYTES) {
                        readBuf.write(data)
                    }
                    val text = readBuf.toString(Charsets.UTF_8.name())
                    if (text.contains(FRAME_END) || data.size < chunkSize) {
                        val jsonBytes = text.substringBefore(FRAME_END).toByteArray(Charsets.UTF_8)
                        bleScope.launch {
                            val count = ingestBatchPayload(jsonBytes, onBlindEventReceived)
                            if (count > 0) _bleSyncCount.value += count
                            outboundBytes = buildBatchPayload(loadSyncCapsules(4)) + FRAME_END.toByteArray(Charsets.UTF_8)
                            writeOffset = 0
                            sendNextChunk(gatt, characteristic)
                        }
                    } else {
                        gatt.readCharacteristic(characteristic)
                    }
                } else {
                    gatt.disconnect()
                }
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    sendNextChunk(gatt, characteristic)
                } else {
                    gatt.disconnect()
                }
            }
        })
    }

    companion object {
        val MESH_SERVICE_UUID: UUID = UUID.fromString("9a7f3100-5b2e-4f88-9c12-4d7a91c00001")
        val CAPSULE_CHAR_UUID: UUID = UUID.fromString("9a7f3100-5b2e-4f88-9c12-4d7a91c00002")
        private const val FRAME_END = "\n__MEND__"
        private const val MAX_BLE_BATCH_BYTES = 24 * 1024

        fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }

        fun buildBatchPayload(capsules: List<MeshCapsuleEntity>): ByteArray {
            val arr = JSONArray()
            capsules.forEach { cap ->
                arr.put(
                    JSONObject()
                        .put("hop", cap.hopCount)
                        .put("ev", JSONObject(cap.eventJson))
                )
            }
            return arr.toString().toByteArray(Charsets.UTF_8)
        }

        suspend fun ingestBatchPayload(
            bytes: ByteArray,
            onBlindEventReceived: suspend (NostrEvent, Int) -> Boolean
        ): Int {
            return runCatching {
                val arr = JSONArray(String(bytes, Charsets.UTF_8))
                var accepted = 0
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val evObj = item.optJSONObject("ev") ?: continue
                    val event = NostrEvent.fromJson(evObj) ?: continue
                    val hop = item.optInt("hop", 0)
                    if (event.verify() && onBlindEventReceived(event, hop)) {
                        accepted++
                    }
                }
                accepted
            }.getOrDefault(0)
        }
    }
}
