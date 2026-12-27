package com.example.myapplication// Keep your "package ..." line here
import android.Manifest
import android.R
import android.annotation.SuppressLint
import android.app.*
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.*
import androidx.compose.runtime.*

private const val COMPANY_ID = 0xFFFF
private const val CHECK_MS = 5_000L
private const val RESTART_MS = 9 * 60_000L

@SuppressLint("MissingPermission")
class FocusService : Service() {

    companion object {
        var status by mutableStateOf("Off")
    }

    private val store by lazy { FocusStore(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val adapter get() = getSystemService(BluetoothManager::class.java).adapter
    private var scanner: BluetoothLeScanner? = null
    private var lastSeen = 0L
    private var lastTick = 0L
    private var scanStarted = 0L

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            lastSeen = SystemClock.elapsedRealtime()
            if (store.isPaused) return
            setDnd(true)
            status = "Laptop nearby, focusing"
        }

        override fun onScanFailed(errorCode: Int) {
            scanner = null
            status = "Scan failed ($errorCode)"
        }
    }

    private val checker = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            if (store.dndOn) store.addFocusTime(minOf(now - lastTick, 60_000L))
            lastTick = now

            if (now - scanStarted > RESTART_MS) stopScan()
            if (adapter?.isEnabled != true) {
                stopScan()
            } else if (scanner == null) {
                startScan()
            }

            val gone = now - lastSeen > store.delaySeconds * 1000L
            if (store.isPaused || gone) setDnd(false)
            when {
                adapter?.isEnabled != true -> status = "Bluetooth is off"
                store.isPaused -> status = "Paused"
                gone -> status = "Looking for your laptop"
            }
            handler.postDelayed(this, CHECK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        lastSeen = SystemClock.elapsedRealtime()
        lastTick = lastSeen
        handler.removeCallbacks(checker)
        handler.post(checker)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(checker)
        stopScan()
        setDnd(false)
        status = "Off"
        super.onDestroy()
    }

    private fun startScan() {
        scanner = adapter?.bluetoothLeScanner
        val filter = ScanFilter.Builder()
            .setManufacturerData(COMPANY_ID, "FB${store.code}".toByteArray())
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()
        scanStarted = SystemClock.elapsedRealtime()
        scanner?.startScan(listOf(filter), settings, scanCallback)
    }

    private fun stopScan() {
        if (adapter?.isEnabled == true) scanner?.stopScan(scanCallback)
        scanner = null
    }

    // Never touches a DND mode that you switched on yourself
    private fun setDnd(on: Boolean) {
        if (on == store.dndOn) return
        val manager = getSystemService(NotificationManager::class.java)
        if (!manager.isNotificationPolicyAccessGranted) return
        if (on && manager.currentInterruptionFilter !=
            NotificationManager.INTERRUPTION_FILTER_ALL) return
        manager.setInterruptionFilter(
            if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY
            else NotificationManager.INTERRUPTION_FILTER_ALL
        )
        store.dndOn = on
    }

    private fun notification(): Notification {
        val channel = NotificationChannel("focus", "Focus Mode", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        return Notification.Builder(this, "focus")
            .setContentTitle("Focus Mode is on")
            .setSmallIcon(R.drawable.ic_lock_idle_alarm)
            .build()
    }
}

// Restarts focus after the phone reboots, if it was switched on
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val allowed = context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        if (allowed && FocusStore(context).enabled) {
            context.startForegroundService(Intent(context, FocusService::class.java))
        }
    }
}
