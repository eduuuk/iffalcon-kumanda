
package com.iffalcon.remote

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val adapter: BluetoothAdapter?
        get() = BluetoothAdapter.getDefaultAdapter()

    private var hid: BluetoothHidDevice? = null
    private var connectedDevice: BluetoothDevice? = null
    private lateinit var status: TextView
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    private val hidCallback = object : BluetoothHidDevice.Callback() {

        override fun onAppStatusChanged(
            pluggedDevice: BluetoothDevice?,
            registered: Boolean
        ) {
            runOnUiThread {
                updateStatus(
                    if (registered)
                        "Kumanda hazır. TV'den telefonu eşleştirin."
                    else
                        "Kumanda kaydı kapandı."
                )
            }
        }

        override fun onConnectionStateChanged(
            device: BluetoothDevice?,
            state: Int
        ) {
            runOnUiThread {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connectedDevice = device
                        updateStatus("TV bağlantısı kuruldu!")
                    }

                    BluetoothProfile.STATE_DISCONNECTED -> {
                        connectedDevice = null
                        updateStatus("TV bağlantısı kesildi.")
                    }

                    BluetoothProfile.STATE_CONNECTING ->
                        updateStatus("TV'ye bağlanıyor...")

                    BluetoothProfile.STATE_DISCONNECTING ->
                        updateStatus("Bağlantı kesiliyor...")
                }
            }
        }
    }

    private val profileListener =
        object : BluetoothProfile.ServiceListener {

            override fun onServiceConnected(
                profile: Int,
                proxy: BluetoothProfile
            ) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hid = proxy as BluetoothHidDevice
                    registerRemote()
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                hid = null
                connectedDevice = null
                updateStatus("Bluetooth hizmeti kapandı.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createInterface()

        if (checkSelfPermission(
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                100
            )
        } else {
            startRemote()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startRemote()
        } else {
            updateStatus("Bluetooth izni verilmedi.")
        }
    }

    private fun createInterface() {
        val scroll = ScrollView(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 20, 16, 20)
        }

        status = TextView(this).apply {
            text = "Bluetooth hazırlanıyor..."
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
        }

        root.addView(
            status,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                75
            )
        )

        addButton(root, "Bluetooth Kumandayı Başlat") {
            startRemote()
        }

        addButton(root, "TV ile Bağlantı Durumu") {
            checkConnection()
        }

        addSpace(root)

        addButton(root, "▲") { sendKey(0x52) }

        val directions = newRow()
        addButton(directions, "◀") { sendKey(0x50) }
        addButton(directions, "OK") { sendKey(0x28) }
        addButton(directions, "▶") { sendKey(0x4F) }
        root.addView(directions)

        addButton(root, "▼") { sendKey(0x51) }

        addSpace(root)

        val navigation = newRow()
        addButton(navigation, "GERİ") { sendKey(0x29) }
        addButton(navigation, "ANA SAYFA") { sendKey(0x4A) }
        root.addView(navigation)

        addSpace(root)

        val volume = newRow()
        addButton(volume, "SES +") { sendConsumer(0x00E9) }
        addButton(volume, "SESSİZ") { sendConsumer(0x00E2) }
        addButton(volume, "SES -") { sendConsumer(0x00EA) }
        root.addView(volume)

        addSpace(root)

        addButton(root, "Bağlantıyı Kontrol Et") {
            checkConnection()
        }

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun newRow(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
    }

    private fun addButton(
    parent: LinearLayout,
    title: String,
    action: () -> Unit
) {
    val button = TextView(this).apply {
        text = title
        textSize = 18f
        gravity = Gravity.CENTER
        setTextColor(android.graphics.Color.BLACK)
        setBackgroundColor(android.graphics.Color.LTGRAY)
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    val params = if (parent.orientation == LinearLayout.HORIZONTAL) {
        LinearLayout.LayoutParams(0, 58, 1f)
    } else {
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            58
        )
    }

    params.setMargins(4, 4, 4, 4)
    parent.addView(button, params)
}
    private fun addSpace(parent: LinearLayout) {
        val space = TextView(this)
        parent.addView(
            space,
            LinearLayout.LayoutParams(
                1,
                12
            )
        )
    }

    private fun startRemote() {
        val bluetooth = adapter

        if (bluetooth == null) {
            updateStatus("Bu telefonda Bluetooth bulunamadı.")
            return
        }

        if (!bluetooth.isEnabled) {
            updateStatus("Telefonun Bluetooth'unu açın.")
            return
        }

        if (checkSelfPermission(
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                100
            )
            return
        }

        try {
            updateStatus("Bluetooth kumanda açılıyor...")
            bluetooth.getProfileProxy(
                this,
                profileListener,
                BluetoothProfile.HID_DEVICE
            )
        } catch (e: Exception) {
            updateStatus("Bluetooth başlatılamadı: ${e.message}")
        }
    }

    private fun registerRemote() {
        try {
            val settings = BluetoothHidDeviceAppSdpSettings(
                "iFFalcon Kumanda",
                "Bluetooth TV Kumandası",
                "iFFalcon",
                BluetoothHidDevice.SUBCLASS1_COMBO,
                REPORT_DESCRIPTOR
            )

            hid?.registerApp(
                settings,
                null,
                null,
                executor,
                hidCallback
            )
        } catch (e: Exception) {
            updateStatus("Kumanda kaydı başarısız: ${e.message}")
        }
    }

    private fun checkConnection() {
        val device = connectedDevice

        updateStatus(
            if (device != null)
                "TV bağlantısı aktif."
            else
                "Henüz TV bağlantısı yok."
        )
    }

    private fun sendKey(key: Int) {
        val device = connectedDevice
        val service = hid

        if (device == null || service == null) {
            toast("Önce TV ile eşleştirin.")
            return
        }

        try {
            val down = byteArrayOf(
                0, 0, key.toByte(), 0, 0, 0, 0, 0
            )

            val up = byteArrayOf(
                0, 0, 0, 0, 0, 0, 0, 0
            )

            service.sendReport(device, 1, down)

            handler.postDelayed({
                try {
                    service.sendReport(device, 1, up)
                } catch (_: Exception) {
                }
            }, 100)

        } catch (e: Exception) {
            toast("Tuş gönderilemedi.")
        }
    }

    private fun sendConsumer(key: Int) {
        val device = connectedDevice
        val service = hid

        if (device == null || service == null) {
            toast("Önce TV ile eşleştirin.")
            return
        }

        try {
            service.sendReport(
                device,
                2,
                byteArrayOf(
                    (key and 0xFF).toByte(),
                    ((key shr 8) and 0xFF).toByte()
                )
            )

            handler.postDelayed({
                try {
                    service.sendReport(
                        device,
                        2,
                        byteArrayOf(0, 0)
                    )
                } catch (_: Exception) {
                }
            }, 100)

        } catch (e: Exception) {
            toast("Ses komutu gönderilemedi.")
        }
    }

    private fun updateStatus(message: String) {
        if (::status.isInitialized) {
            runOnUiThread {
                status.text = message
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDestroy() {
        try {
            hid?.unregisterApp()
        } catch (_: Exception) {
        }

        try {
            hid?.let {
                adapter?.closeProfileProxy(
                    BluetoothProfile.HID_DEVICE,
                    it
                )
            }
        } catch (_: Exception) {
        }

        executor.shutdown()
        super.onDestroy()
    }

    companion object {

        private val REPORT_DESCRIPTOR = byteArrayOf(
            0x05.toByte(), 0x01.toByte(),
            0x09.toByte(), 0x06.toByte(),
            0xA1.toByte(), 0x01.toByte(),
            0x85.toByte(), 0x01.toByte(),

            0x05.toByte(), 0x07.toByte(),
            0x19.toByte(), 0xE0.toByte(),
            0x29.toByte(), 0xE7.toByte(),
            0x15.toByte(), 0x00.toByte(),
            0x25.toByte(), 0x01.toByte(),
            0x75.toByte(), 0x01.toByte(),
            0x95.toByte(), 0x08.toByte(),
            0x81.toByte(), 0x02.toByte(),

            0x95.toByte(), 0x01.toByte(),
            0x75.toByte(), 0x08.toByte(),
            0x81.toByte(), 0x01.toByte(),

            0x05.toByte(), 0x07.toByte(),
            0x19.toByte(), 0x00.toByte(),
            0x29.toByte(), 0xFF.toByte(),
            0x15.toByte(), 0x00.toByte(),
            0x26.toByte(), 0xFF.toByte(),
            0x00.toByte(),
            0x75.toByte(), 0x08.toByte(),
            0x95.toByte(), 0x06.toByte(),
            0x81.toByte(), 0x00.toByte(),
            0xC0.toByte(),

            0x05.toByte(), 0x0C.toByte(),
            0x09.toByte(), 0x01.toByte(),
            0xA1.toByte(), 0x01.toByte(),
            0x85.toByte(), 0x02.toByte(),

            0x15.toByte(), 0x00.toByte(),
            0x26.toByte(), 0xFF.toByte(),
            0x03.toByte(),
            0x19.toByte(), 0x00.toByte(),
            0x2A.toByte(), 0xFF.toByte(),
            0x03.toByte(),

            0x75.toByte(), 0x10.toByte(),
            0x95.toByte(), 0x01.toByte(),
            0x81.toByte(), 0x00.toByte(),
            0xC0.toByte()
        )
    }
}
