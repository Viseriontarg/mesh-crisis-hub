package com.example.meshcrisishub.network

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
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
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class BleDevice(val address: String, val name: String, val rssi: Int)

class MeshNetworkManager(private val context: Context) {
    // The unique Genesis Systems Identifier
    private val GENESIS_SERVICE_UUID_STR = "0000aaaa-0000-1000-8000-00805f9b34fb"
    private val GENESIS_CHARACTERISTIC_UUID_STR = "0000bbbb-0000-1000-8000-00805f9b34fb"
    
    private val GENESIS_SERVICE_UUID = ParcelUuid(UUID.fromString(GENESIS_SERVICE_UUID_STR))

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? by lazy { bluetoothManager.adapter }
    
    private val bleScanner by lazy { bluetoothAdapter?.bluetoothLeScanner }
    private val bleAdvertiser by lazy { bluetoothAdapter?.bluetoothLeAdvertiser }
    private var gattServer: BluetoothGattServer? = null
    private val connectedDevices = mutableSetOf<BluetoothDevice>()

    private val _discoveredPeers = MutableStateFlow<Map<String, BleDevice>>(emptyMap())
    val discoveredPeers: StateFlow<Map<String, BleDevice>> = _discoveredPeers.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _receivedMessages = MutableStateFlow<List<String>>(emptyList())
    val receivedMessages: StateFlow<List<String>> = _receivedMessages.asStateFlow()

    private val expectedGridKey = "Sector7"

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            // Genesis nodes will eventually broadcast a specific service UUID, 
            // but for testing, we capture all visible BLE devices.
            val deviceName = device.name ?: "Unknown BLE Node"
            val bleDevice = BleDevice(device.address, deviceName, result.rssi)
            
            val currentMap = _discoveredPeers.value.toMutableMap()
            currentMap[device.address] = bleDevice
            _discoveredPeers.value = currentMap
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            super.onConnectionStateChange(device, status, newState)
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.i("GenesisMesh", "Node connected: ${device.address}")
                connectedDevices.add(device)
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.i("GenesisMesh", "Node disconnected: ${device.address}")
                connectedDevices.remove(device)
                if (connectedDevices.isEmpty()) {
                    _isConnected.value = false
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray
        ) {
            super.onCharacteristicWriteRequest(device, requestId, characteristic, preparedWrite, responseNeeded, offset, value)
            
            val message = String(value, Charsets.UTF_8)
            Log.i("GenesisMesh", "Received transmission: $message")
            
            var status = BluetoothGatt.GATT_SUCCESS
            if (message.startsWith("AUTH:")) {
                val key = message.split(":")[1]
                if (key == expectedGridKey) {
                    _isConnected.value = true
                } else {
                    status = BluetoothGatt.GATT_FAILURE
                }
            } else if (_isConnected.value) {
                val currentMessages = _receivedMessages.value.toMutableList()
                currentMessages.add(message)
                _receivedMessages.value = currentMessages
            } else {
                status = BluetoothGatt.GATT_FAILURE // Not authenticated
            }
            
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, status, offset, value)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onDescriptorWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            descriptor: android.bluetooth.BluetoothGattDescriptor,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray
        ) {
            super.onDescriptorWriteRequest(device, requestId, descriptor, preparedWrite, responseNeeded, offset, value)
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startGattServer() {
        if (bluetoothAdapter?.isEnabled != true) return
        
        gattServer = bluetoothManager.openGattServer(context, gattServerCallback)
        
        val service = BluetoothGattService(
            UUID.fromString(GENESIS_SERVICE_UUID_STR),
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )
        
        val characteristic = BluetoothGattCharacteristic(
            UUID.fromString(GENESIS_CHARACTERISTIC_UUID_STR),
            BluetoothGattCharacteristic.PROPERTY_READ or 
            BluetoothGattCharacteristic.PROPERTY_WRITE or 
            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ or 
            BluetoothGattCharacteristic.PERMISSION_WRITE
        )
        
        val cccd = android.bluetooth.BluetoothGattDescriptor(
            UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"),
            android.bluetooth.BluetoothGattDescriptor.PERMISSION_READ or 
            android.bluetooth.BluetoothGattDescriptor.PERMISSION_WRITE
        )
        characteristic.addDescriptor(cccd)
        
        service.addCharacteristic(characteristic)
        gattServer?.addService(service)
    }

    @SuppressLint("MissingPermission")
    fun stopGattServer() {
        gattServer?.close()
        gattServer = null
        connectedDevices.clear()
        _isConnected.value = false
    }

    @SuppressLint("MissingPermission")
    fun sendTransmission(message: String) {
        val service = gattServer?.getService(GENESIS_SERVICE_UUID.uuid)
        val characteristic = service?.getCharacteristic(UUID.fromString(GENESIS_CHARACTERISTIC_UUID_STR))
        
        if (characteristic != null) {
            characteristic.value = message.toByteArray(Charsets.UTF_8)
            for (device in connectedDevices) {
                gattServer?.notifyCharacteristicChanged(device, characteristic, false)
            }
            val currentMessages = _receivedMessages.value.toMutableList()
            currentMessages.add("Me: $message")
            _receivedMessages.value = currentMessages
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            super.onStartSuccess(settingsInEffect)
        }

        override fun onStartFailure(errorCode: Int) {
            super.onStartFailure(errorCode)
        }
    }

    @SuppressLint("MissingPermission")
    fun startAdvertising() {
        if (bluetoothAdapter?.isEnabled != true || bleAdvertiser == null) return

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(GENESIS_SERVICE_UUID)
            .build()

        bleAdvertiser?.startAdvertising(settings, data, advertiseCallback)
    }

    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        if (bluetoothAdapter?.isEnabled != true || bleAdvertiser == null) return
        bleAdvertiser?.stopAdvertising(advertiseCallback)
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (bluetoothAdapter?.isEnabled != true || bleScanner == null) return
        
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
            
        val filter = android.bluetooth.le.ScanFilter.Builder()
            .setServiceUuid(GENESIS_SERVICE_UUID)
            .build()
        
        bleScanner?.startScan(listOf(filter), scanSettings, scanCallback)
        _isDiscovering.value = true
        _discoveredPeers.value = emptyMap()
    }
    
    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        if (bluetoothAdapter?.isEnabled != true || bleScanner == null) return
        bleScanner?.stopScan(scanCallback)
        _isDiscovering.value = false
    }

    fun registerReceiver() {
        // Reserved for future broadcast receiver integration
    }

    fun unregisterReceiver() {
        stopDiscovery()
    }
}