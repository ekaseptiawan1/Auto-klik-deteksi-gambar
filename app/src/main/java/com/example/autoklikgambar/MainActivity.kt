package com.example.autoklikgambar

import androidx.activity.ComponentActivity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private var targetUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var intervalInput: EditText
    private var threshold = 88

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            targetUri = uri
            status.text = "Gambar target sudah dipilih."
        }
    }
    private val capturePermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null && targetUri != null) {
            val service = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_DATA, data)
                putExtra(ScreenCaptureService.EXTRA_TARGET_URI, targetUri.toString())
                putExtra(ScreenCaptureService.EXTRA_THRESHOLD, threshold / 100f)
                putExtra(ScreenCaptureService.EXTRA_INTERVAL, intervalInput.text.toString().toLongOrNull()?.coerceIn(300, 10000) ?: 1000L)
            }
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
            status.text = "Pemindaian berjalan. Tekan tombol melayang untuk mulai auto klik."
        } else status.text = "Izin rekam layar tidak diberikan."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 28, 24, 24) }
        fun addButton(label: String, action: () -> Unit) {
            root.addView(Button(this).apply { text = label; setOnClickListener { action() } }, params())
        }
        root.addView(TextView(this).apply { text = "AUTO KLIK DETEKSI GAMBAR"; textSize = 22f; gravity = Gravity.CENTER }, params())
        root.addView(TextView(this).apply {
            text = "Pilih gambar target dan mulai pemindaian. Gunakan tombol melayang MULAI AUTO KLIK untuk mengaktifkan atau menghentikan ketukan otomatis saat gambar terdeteksi."
            textSize = 15f
        }, params())
        addButton("BUKA PENCARIAN ELEMEN WEBSITE") { startActivity(Intent(this, WebSearchActivity::class.java)) }
        addButton("1. PILIH GAMBAR TARGET") { picker.launch(arrayOf("image/*")) }
        addButton("2. AKTIFKAN IZIN KETUK") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        val thresholdText = TextView(this).apply { text = "Kemiripan minimum: 88%" }
        root.addView(thresholdText, params())
        root.addView(SeekBar(this).apply {
            max = 49
            progress = 38
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    threshold = value + 50
                    thresholdText.text = "Kemiripan minimum: $threshold%"
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }, params())
        root.addView(TextView(this).apply { text = "Jeda pemindaian (300–10.000 ms)" }, params())
        intervalInput = EditText(this).apply { setText("1000"); inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        root.addView(intervalInput, params())
        addButton("MULAI PEMINDAIAN") {
            if (targetUri == null) Toast.makeText(this, "Pilih gambar target dahulu.", Toast.LENGTH_SHORT).show()
            else if (AutoTapAccessibilityService.instance == null) {
                Toast.makeText(this, "Aktifkan layanan aksesibilitas dahulu.", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } else {
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                capturePermission.launch(manager.createScreenCaptureIntent())
            }
        }
        addButton("HENTIKAN PEMINDAIAN") {
            stopService(Intent(this, ScreenCaptureService::class.java))
            status.text = "Pemindaian dihentikan."
        }
        status = TextView(this).apply { text = "Status: belum berjalan"; textSize = 15f; setPadding(0, 18, 0, 0) }
        root.addView(status, params())
        setContentView(root)
    }

    private fun params() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 8 }
}
