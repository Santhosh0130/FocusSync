package com.example.myapplication

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat

@Composable
fun BluetoothDevices() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(hasBluetoothPermission(context)) }
    val connected = remember { mutableStateMapOf<String, Boolean>() }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed = it }

    if (!allowed) {
        Button(onClick = { launcher.launch(Manifest.permission.BLUETOOTH_CONNECT) }) {
            Text("Allow Bluetooth")
        }
        return
    }

    WatchConnections { address, isConnected -> connected[address] = isConnected }

    Text("Paired devices", style = MaterialTheme.typography.titleMedium)
    pairedDevices(context).forEach { DeviceRow(it, connected[it.address] == true) }
}

@SuppressLint("MissingPermission")
@Composable
private fun DeviceRow(device: BluetoothDevice, isConnected: Boolean) {
    val status = if (isConnected) "Connected" else "Not seen connected"
    Text("${device.name}: $status")
}

private fun hasBluetoothPermission(context: Context) =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun pairedDevices(context: Context): List<BluetoothDevice> =
    context.getSystemService(BluetoothManager::class.java)
        .adapter?.bondedDevices?.toList().orEmpty()

@Composable
private fun WatchConnections(onChange: (String, Boolean) -> Unit) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                val device = IntentCompat.getParcelableExtra(
                    intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java
                ) ?: return
                onChange(device.address, intent.action == BluetoothDevice.ACTION_ACL_CONNECTED)
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
}