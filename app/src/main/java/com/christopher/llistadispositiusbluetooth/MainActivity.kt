package com.christopher.llistadispositiusbluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var deviceAdapter: DeviceAdapter
    private val dataset = mutableListOf<BluetoothDevice>()

    private val requestCodeBluetooth = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        deviceAdapter = DeviceAdapter(
            devices = dataset,
            onItemClick = { device ->
                showDeviceDetailsDialog(device)
            }
        )
        recyclerView.adapter = deviceAdapter

        requestBluetoothPermissionAndUpdate()
    }

    private fun requestBluetoothPermissionAndUpdate() {
        val permissionsNeeded = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.BLUETOOTH) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.BLUETOOTH)
            }
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }

        if (permissionsNeeded.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsNeeded.toTypedArray(),
                requestCodeBluetooth
            )
        } else {
            updatePairedDevices()
        }
    }

    private fun updatePairedDevices() {
        dataset.clear()

        // Verificar permisos ANTES de obtener el adaptador
        if (!hasBluetoothPermissions()) {
            Toast.makeText(this, "Se requieren permisos de Bluetooth", Toast.LENGTH_SHORT).show()
            return
        }

        val bluetoothAdapter = try {
            BluetoothAdapter.getDefaultAdapter()
        } catch (e: Exception) {
            null
        }

        if (bluetoothAdapter == null) {
            Toast.makeText(this, "El dispositivo no soporta Bluetooth", Toast.LENGTH_SHORT).show()
            return
        }

        if (!bluetoothAdapter.isEnabled) {
            Toast.makeText(this, "Por favor, activa el Bluetooth", Toast.LENGTH_SHORT).show()
            return
        }

        // Acceder a bondedDevices solo si tenemos permisos
        val bondedDevices = bluetoothAdapter.bondedDevices

        if (bondedDevices.isEmpty()) {
            Toast.makeText(this, "No hay dispositivos emparejados", Toast.LENGTH_SHORT).show()
        } else {
            dataset.addAll(bondedDevices)
            deviceAdapter.notifyDataSetChanged()
        }
    }

    private fun showDeviceDetailsDialog(device: BluetoothDevice) {
        // Verificar permisos antes de acceder a las propiedades del dispositivo
        if (!hasBluetoothPermissions()) {
            Toast.makeText(this, "Permisos de Bluetooth requeridos", Toast.LENGTH_SHORT).show()
            return
        }

        val deviceType = getDeviceTypeString(device.type)
        val bondState = getBondStateString(device.bondState)
        val deviceName = device.name ?: "Sin nombre"

        val message = """
            Nombre: $deviceName
            
            Dirección: ${device.address}
            
            Tipo: $deviceType
            
            Estado: $bondState
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("Detalles del Dispositivo")
            .setMessage(message)
            .setPositiveButton("Cerrar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun getDeviceTypeString(type: Int): String {
        return when (type) {
            BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic"
            BluetoothDevice.DEVICE_TYPE_LE -> "BLE (Low Energy)"
            BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual (Classic + BLE)"
            BluetoothDevice.DEVICE_TYPE_UNKNOWN -> "Desconocido"
            else -> "Otro"
        }
    }

    private fun getBondStateString(bondState: Int): String {
        return when (bondState) {
            BluetoothDevice.BOND_BONDED -> "Emparejado"
            BluetoothDevice.BOND_BONDING -> "Emparejando..."
            BluetoothDevice.BOND_NONE -> "No emparejado"
            else -> "Desconocido"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == requestCodeBluetooth) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }

            if (allGranted) {
                updatePairedDevices()
            } else {
                Toast.makeText(
                    this,
                    "Se necesitan permisos para acceder a Bluetooth",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun hasBluetoothPermissions(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH
                ) == PackageManager.PERMISSION_GRANTED &&
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
            }
        } catch (e: SecurityException) {
            false
        }
    }

    // Función alternativa para Android 12+ que usa el nuevo método
    @Suppress("DEPRECATION")
    private fun getBluetoothAdapterSafely(): BluetoothAdapter? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val bluetoothManager = getSystemService(BluetoothAdapter::class.java)
                bluetoothManager
            } catch (e: Exception) {
                null
            }
        } else {
            try {
                BluetoothAdapter.getDefaultAdapter()
            } catch (e: Exception) {
                null
            }
        }
    }
}