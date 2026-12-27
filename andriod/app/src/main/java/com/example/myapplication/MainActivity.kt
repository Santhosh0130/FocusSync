package com.example.myapplication// Keep your "package ..." line here
import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

data class UiState(
    val hasDnd: Boolean = false,
    val hasBluetooth: Boolean = false,
    val bluetoothOn: Boolean = false,
    val batteryOk: Boolean = false,
    val code: String = "",
    val delaySeconds: Int = 45,
    val enabled: Boolean = false,
    val history: List<Pair<String, Long>> = emptyList()
)

class MainActivity : ComponentActivity() {

    private val store by lazy { FocusStore(this) }
    private var ui by mutableStateOf(UiState())

    private val permissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refresh()
        if (store.enabled && ui.hasBluetooth) startFocus()
        setContent {
            MaterialTheme {
                LaunchedEffect(Unit) { while (true) { refresh(); delay(1000) } }
                Surface(Modifier.fillMaxSize()) { HomeScreen() }
            }
        }
    }

    private fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun refresh() {
        ui = UiState(
            hasDnd = getSystemService(NotificationManager::class.java)
                .isNotificationPolicyAccessGranted,
            hasBluetooth = granted(Manifest.permission.BLUETOOTH_SCAN) &&
                    granted(Manifest.permission.BLUETOOTH_CONNECT),
            bluetoothOn = getSystemService(BluetoothManager::class.java).adapter?.isEnabled == true,
            batteryOk = getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(packageName),
            code = store.code,
            delaySeconds = store.delaySeconds,
            enabled = store.enabled,
            history = store.history()
        )
    }

    private fun startFocus() {
        startForegroundService(Intent(this, FocusService::class.java))
    }

    private fun setEnabled(on: Boolean) {
        store.enabled = on
        store.pausedUntil = 0
        if (on) startFocus() else stopService(Intent(this, FocusService::class.java))
        refresh()
    }

    private fun pause(minutes: Int) {
        store.pausedUntil = System.currentTimeMillis() + minutes * 60_000L
        startFocus()
    }

    private fun open(action: String) = startActivity(Intent(action))

    @Composable
    private fun HomeScreen() {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Focus Mode", style = MaterialTheme.typography.headlineMedium)
            when {
                !ui.hasDnd -> Step("Allow this app to control Do Not Disturb.", "Grant access") {
                    open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                }
                !ui.hasBluetooth -> Step("Allow Bluetooth to find your laptop.", "Allow") {
                    permissions.launch(arrayOf(
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        "android.permission.POST_NOTIFICATIONS"
                    ))
                }
                else -> Controls()
            }
        }
    }

    @Composable
    private fun Controls() {
        if (!ui.bluetoothOn) Step("Bluetooth is off.", "Open Bluetooth settings") {
            open(Settings.ACTION_BLUETOOTH_SETTINGS)
        }
        if (!ui.batteryOk) Step("Battery saving may stop focus.", "Open battery settings") {
            open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }

        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Focus", style = MaterialTheme.typography.titleLarge)
                    Text(FocusService.status)
                }
                Switch(
                    checked = ui.enabled,
                    onCheckedChange = ::setEnabled,
                    enabled = ui.enabled || ui.code.length == 6
                )
            }
        }

        if (ui.enabled) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { pause(15) }) { Text("Pause 15 min") }
            OutlinedButton(onClick = { pause(30) }) { Text("Pause 30 min") }
        }

        OutlinedTextField(
            value = ui.code,
            onValueChange = { store.code = it.uppercase().trim().take(6); refresh() },
            label = { Text("Laptop code (6 characters)") },
            enabled = !ui.enabled,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Turn DND off after laptop is gone for")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 45, 60, 90).forEach { seconds ->
                FilterChip(
                    selected = ui.delaySeconds == seconds,
                    onClick = { store.delaySeconds = seconds; refresh() },
                    label = { Text("${seconds}s") }
                )
            }
        }

        Text("Last 7 days", style = MaterialTheme.typography.titleMedium)
        ui.history.forEach { (day, minutes) -> Text("$day:  $minutes min") }
    }

    @Composable
    private fun Step(message: String, button: String, onClick: () -> Unit) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
                Text(message)
                Button(onClick = onClick) { Text(button) }
            }
        }
    }
}