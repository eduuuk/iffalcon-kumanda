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
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val adapter: BluetoothAdapter? get() = BluetoothAdapter.getDefaultAdapter()
    private var hid: BluetoothHidDevice? = null
    private var connected: BluetoothDevice? = null
    private lateinit var status: TextView
    private val executor = Executors.newSingleThreadExecutor()

    private val callback = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hid = proxy as BluetoothHidDevice
            registerHid()
        }
        override fun onServiceDisconnected(profile: Int) {
            hid = null
            connected = null
            updateStatus("Bluetooth kumanda hizmeti kesildi")
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(device: BluetoothDevice?, registered: Boolean) {
            runOnUiThread {
                updateStatus(if (registered) "Kumanda hazır. TV'den telefonla eşleştirin." else "Kumanda kaydı kapandı")
            }
        }
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            runOnUiThread {
                if (state == BluetoothProfile.STATE_CONNECTED) {
                    connected = device
                    updateStatus("Bağlandı: ${device?.name ?: "TV"}")
                } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    connected = null
                    updateStatus("TV bağlı değil")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10)
        } else startHid()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 10 && results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) startHid()
        else updateStatus("Bluetooth izni verilmedi")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(20, 24, 20, 20)
        }
        status = TextView(this).apply { text = "Başlatılıyor…"; textSize = 16f; gravity = Gravity.CENTER }
        root.addView(status, ViewGroup.LayoutParams.MATCH_PARENT, 60)
        addButton(root, "TV ile eşleştirme için hazırla") { startHid() }

        val row1 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addButton(row1, "▲") { sendKey(0x52) }
        root.addView(row1)
        val row2 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addButton(row2, "◀") { sendKey(0x50) }
        addButton(row2, "OK") { sendKey(0x28) }
        addButton(row2, "▶") { sendKey(0x4F) }
        root.addView(row2)
        val row3 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addButton(row3, "▼") { sendKey(0x51) }
        root.addView(row3)

        val row4 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addButton(row4, "Geri") { sendKey(0x29) }
        addButton(row4, "Ana Sayfa") { sendKey(0x4A) }
        root.addView(row4)

        val row5 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addButton(row5, "Ses +") { sendConsumer(0xE9) }
        addButton(row5, "Sessiz") { sendConsumer(0xE2) }
        addButton(row5, "Ses −") { sendConsumer(0xEA) }
        root.addView(row5)

        val row6 = LinearLayout(this).apply { gravity = Gravity.CENTER }
        addButton(row6, "Netflix*") { sendKey(0x1E) }
        addButton(row6, "Prime*") { sendKey(0x1F) }
        addButton(row6, "TV+*") { sendKey(0x20) }
        root.addView(row6)
        val note = TextView(this).apply {
            text = "* Uygulama kısayolları şimdilik deneme tuşlarıdır; TV'nin bu tuşları nasıl yorumladığına bağlı olarak çalışmayabilir."
            textSize = 12f
        }
        root.addView(note)
        setContentView(root)
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        val b = Button(this).apply { text = label; setOnClickListener { action() } }
        parent.addView(b, LinearLayout.LayoutParams(0, 58, 1f).apply { setMargins(3, 3, 3, 3) })
    }

    private fun startHid() {
        val a = adapter
        if (a == null) { updateStatus("Bu telefonda Bluetooth bulunamadı"); return }
        if (!a.isEnabled) {
            updateStatus("Önce telefonun Bluetooth'unu açın")
            return
        }
        try {
            a.getProfileProxy(this, callback, BluetoothProfile.HID_DEVICE)
            updateStatus("Bluetooth kumanda hizmeti açılıyor…")
        } catch (e: SecurityException) {
            updateStatus("Bluetooth izni gerekli")
        }
    }

    private fun registerHid() {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "iFFalcon Kumanda", "Telefonu Bluetooth kumandaya dönüştürür", "ChatGPT",
            BluetoothHidDevice.SUBCLASS1_COMBO, REPORT_DESCRIPTOR
        )
        try {
            hid?.registerApp(sdp, null, null, executor, hidCallback)
        } catch (e: Exception) {
            updateStatus("Bu Android sürümünde HID kumanda açılamadı: ${e.message}")
        }
    }

    private fun sendKey(usage: Int) {
        val device = connected ?: run { toast("Önce TV ile Bluetooth üzerinden eşleştirin"); return }
        val service = hid ?: return
        try {
            val down = byteArrayOf(0, 0, usage.toByte(), 0, 0, 0, 0, 0)
            val up = byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
            service.sendReport(device, 1, down)
            Handler(Looper.getMainLooper()).postDelayed({ service.sendReport(device, 1, up) }, 80)
        } catch (e: Exception) { toast("Tuş gönderilemedi") }
    }

    private fun sendConsumer(usage: Int) {
        val device = connected ?: run { toast("Önce TV ile Bluetooth üzerinden eşleştirin"); return }
        val service = hid ?: return
        try {
            service.sendReport(device, 2, byteArrayOf(usage.toByte(), 0))
            Handler(Looper.getMainLooper()).postDelayed({ service.sendReport(device, 2, byteArrayOf(0, 0)) }, 80)
        } catch (e: Exception) { toast("Ses tuşu gönderilemedi") }
    }

    private fun updateStatus(message: String) {
        if (::status.isInitialized) runOnUiThread { status.text = message }
    }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        try { hid?.unregisterApp() } catch (_: Exception) {}
        try { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid) } catch (_: Exception) {}
        executor.shutdown()
        super.onDestroy()
    }

    companion object {
        private val REPORT_DESCRIPTOR = byteArrayOf(
            0x05,0x01,0x09,0x06,0xA1.toByte(),0x01,0x85.toByte(),0x01,
            0x05,0x07,0x19,0xE0.toByte(),0x29,0xE7.toByte(),0x15,0x00,0x25,0x01,
            0x75,0x01,0x95,0x08,0x81.toByte(),0x02,0x95,0x01,0x75,0x08,0x81.toByte(),0x01,
            0x05,0x07,0x19,0x00,0x29,0xFF.toByte(),0x15,0x00,0x26,0xFF.toByte(),0x00,
            0x75,0x08,0x95,0x06,0x81.toByte(),0x00,0xC0.toByte(),
            0x05,0x0C,0x09,0x01,0xA1.toByte(),0x01,0x85.toByte(),0x02,
            0x15,0x00,0x26,0xFF.toByte(),0x03,0x19,0x00,0x2A,0xFF.toByte(),0x03,
            0x75,0x10,0x95,0x01,0x81.toByte(),0x00,0xC0.toByte()
        )
    }
}
