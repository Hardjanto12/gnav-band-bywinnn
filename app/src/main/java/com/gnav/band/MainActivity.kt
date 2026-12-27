package com.gnav.band

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.gnav.band.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var sampleIndex = 0

    private val requestPostNotif = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshStatus()
    }

    private fun sampleTurnsFor(lang: AppLanguage): List<TurnInfo> = when (lang) {
        AppLanguage.INDONESIAN -> listOf(
            TurnInfo("→", "RIGHT", "200 m", 200, "Belok kanan ke Jl. Sudirman", "Tiba 14:25 · 6 mnt"),
            TurnInfo("←", "LEFT", "50 m", 50, "Belok kiri ke Jl. Thamrin", "Tiba 14:25 · 5 mnt"),
            TurnInfo("◎", "ROUNDABOUT", "100 m", 100, "Di bundaran, ambil keluar ke-2", "Tiba 14:26 · 4 mnt"),
            TurnInfo("↓", "U-TURN", "30 m", 30, "Putar balik di depan", "Tiba 14:27 · 3 mnt")
        )
        AppLanguage.ENGLISH -> listOf(
            TurnInfo("→", "RIGHT", "200 m", 200, "Turn right onto Jl. Sudirman", "ETA 14:25 · 6 min"),
            TurnInfo("←", "LEFT", "50 m", 50, "Turn left onto Jl. Thamrin", "ETA 14:25 · 5 min"),
            TurnInfo("◎", "ROUNDABOUT", "100 m", 100, "At the roundabout, take 2nd exit", "ETA 14:26 · 4 min"),
            TurnInfo("↓", "U-TURN", "30 m", 30, "Make a U-turn ahead", "ETA 14:27 · 3 min")
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        BandNotifier.ensureChannel(this)

        when (BridgeState.getLanguage(this)) {
            AppLanguage.INDONESIAN -> binding.rbLangId.isChecked = true
            AppLanguage.ENGLISH -> binding.rbLangEn.isChecked = true
        }
        binding.rgLanguage.setOnCheckedChangeListener { _, checkedId ->
            val lang = if (checkedId == R.id.rbLangId) AppLanguage.INDONESIAN else AppLanguage.ENGLISH
            BridgeState.setLanguage(this, lang)
            applyLanguage(lang)
            refreshStatus()
            renderBandPreview()
        }

        binding.switchEnabled.isChecked = BridgeState.isEnabled(this)
        binding.switchEnabled.setOnCheckedChangeListener { _, isChecked ->
            BridgeState.setEnabled(this, isChecked)
        }

        binding.btnGrantListener.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        binding.btnGrantPost.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPostNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        binding.btnGrantBattery.setOnClickListener {
            openBatterySettings()
        }

        when (BridgeState.getVisualStyle(this)) {
            BandVisualStyle.PROGRESS_BAR -> binding.rbStyleProgress.isChecked = true
            BandVisualStyle.TRIPLE_ARROW -> binding.rbStyleTriple.isChecked = true
            BandVisualStyle.MINIMAL -> binding.rbStyleMinimal.isChecked = true
        }
        binding.rgVisualStyle.setOnCheckedChangeListener { _, checkedId ->
            val style = when (checkedId) {
                R.id.rbStyleTriple -> BandVisualStyle.TRIPLE_ARROW
                R.id.rbStyleMinimal -> BandVisualStyle.MINIMAL
                else -> BandVisualStyle.PROGRESS_BAR
            }
            BridgeState.setVisualStyle(this, style)
            renderBandPreview()
        }

        binding.btnTestTurn.setOnClickListener {
            val lang = BridgeState.getLanguage(this)
            val samples = sampleTurnsFor(lang)
            val sample = samples[sampleIndex % samples.size]
            sampleIndex++
            val style = BridgeState.getVisualStyle(this)
            BridgeState.updateLiveTurn(sample, isLiveMaps = false)
            val sent = BandNotifier.postTurn(
                this,
                sample.formatTitle(style, lang),
                sample.formatBody(style, lang)
            )
            if (sent) {
                BridgeState.log("TEST SENT [${style.label}]: ${sample.formatTitle(style, lang)}")
            }
        }

        binding.btnTestArrows.setOnClickListener {
            val title = "↓ ↙ ↘ ● ○"
            val body = "Dots: ●●●●●○○\nBoxes: ■■■■■□□\nRoundabout: ◎\nArrive: ★"
            val sent = BandNotifier.postTurn(this, title, body)
            if (sent) {
                BridgeState.log("TEST SENT: Visual glyph check")
            }
        }

        binding.btnClearLog.setOnClickListener {
            BridgeState.clearLogs()
        }

        BridgeState.onLogUpdated = {
            runOnUiThread {
                binding.tvLog.text = BridgeState.getLogsText()
            }
        }
        BridgeState.onStateUpdated = {
            runOnUiThread {
                renderBandPreview()
            }
        }

        applyLanguage(BridgeState.getLanguage(this))
        renderBandPreview()
    }

    override fun onResume() {
        super.onResume()
        applyLanguage(BridgeState.getLanguage(this))
        refreshStatus()
        renderBandPreview()
        binding.tvLog.text = BridgeState.getLogsText()
    }

    override fun onDestroy() {
        BridgeState.onLogUpdated = null
        BridgeState.onStateUpdated = null
        super.onDestroy()
    }

    private fun renderBandPreview() {
        val lang = BridgeState.getLanguage(this)
        val isId = lang == AppLanguage.INDONESIAN
        val style = BridgeState.getVisualStyle(this)
        val snapshot = BridgeState.getLiveSnapshot()

        if (snapshot.isNavigating) {
            binding.tvLiveBadge.text = if (isId) "● Navigasi Aktif" else "● Navigating"
            binding.tvLiveBadge.setTextColor(ContextCompat.getColor(this, R.color.status_ok))
        } else {
            binding.tvLiveBadge.text = if (isId) "○ Menunggu Maps" else "○ Standby"
            binding.tvLiveBadge.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }

        val turn = snapshot.lastTurn ?: sampleTurnsFor(lang).first()
        binding.tvBandTitle.text = turn.formatTitle(style, lang)
        binding.tvBandBody.text = turn.formatBody(style, lang)
        binding.tvBandTime.text = when {
            snapshot.lastUpdatedAt != null -> snapshot.lastUpdatedAt
            isId -> "Contoh tampilan"
            else -> "Preview"
        }
    }

    private fun applyLanguage(lang: AppLanguage) {
        if (lang == AppLanguage.INDONESIAN) {
            binding.tvSubtitle.text = "Jembatan navigasi Google Maps untuk Huawei Band 10"
            binding.tvPreviewCardTitle.text = "Pratinjau Band 10"
            binding.tvLanguageTitle.text = "Bahasa / Language"
            binding.tvBridgeActiveLabel.text = "Aktifkan Bridge"
            binding.btnGrantListener.text = "Buka Pengaturan Akses Notifikasi"
            binding.btnGrantPost.text = "Izinkan Notifikasi"
            binding.btnGrantBattery.text = "Atur Baterai Tanpa Batasan"
            binding.tvHealthTitle.text = "Pengaturan Huawei Health"
            binding.tvHealthSteps.text =
                "1. Buka Huawei Health → Perangkat → Band 10 → Notifikasi.\n" +
                "2. Aktifkan notifikasi untuk Gnav Band.\n" +
                "3. Nonaktifkan notifikasi Google Maps agar tidak dobel.\n" +
                "4. Atur baterai ke Tanpa Batasan untuk Gnav Band & Huawei Health."
            binding.tvStyleTitle.text = "Tampilan di Band 10"
            binding.rbStyleProgress.text = "Panah + Bar Jarak (●○)"
            binding.rbStyleTriple.text = "Banner Panah Besar (→→→ 200 m)"
            binding.rbStyleMinimal.text = "Minimalis"
            binding.btnTestTurn.text = "Kirim Tes Belok"
            binding.btnTestArrows.text = "Tes Simbol"
            binding.tvLogTitle.text = "Log Aktivitas"
            binding.btnClearLog.text = "Hapus"
        } else {
            binding.tvSubtitle.text = "Google Maps turn-by-turn bridge for Huawei Band 10"
            binding.tvPreviewCardTitle.text = "Band 10 Live Preview"
            binding.tvLanguageTitle.text = "Language / Bahasa"
            binding.tvBridgeActiveLabel.text = "Bridge Active"
            binding.btnGrantListener.text = "Open Notification Access Settings"
            binding.btnGrantPost.text = "Allow Notifications"
            binding.btnGrantBattery.text = "Allow Unrestricted Battery"
            binding.tvHealthTitle.text = "Huawei Health Setup"
            binding.tvHealthSteps.text =
                "1. Open Huawei Health → Devices → Band 10 → Notifications.\n" +
                "2. Turn ON notifications for Gnav Band.\n" +
                "3. Turn OFF notifications for Google Maps to avoid duplicate buzzes.\n" +
                "4. Set battery to Unrestricted for Gnav Band & Huawei Health."
            binding.tvStyleTitle.text = "Visual Style on Band 10"
            binding.rbStyleProgress.text = "Arrow + Distance Bar (●○)"
            binding.rbStyleTriple.text = "Big Arrow Banner (→→→ 200 m)"
            binding.rbStyleMinimal.text = "Clean Minimal"
            binding.btnTestTurn.text = "Send Test Turn"
            binding.btnTestArrows.text = "Test Glyphs"
            binding.tvLogTitle.text = "Live Event Log"
            binding.btnClearLog.text = "Clear"
        }
    }

    private fun refreshStatus() {
        val isId = BridgeState.getLanguage(this) == AppLanguage.INDONESIAN

        val listenerGranted = NotificationManagerCompat
            .getEnabledListenerPackages(this)
            .contains(packageName)

        binding.tvListenerStatus.text = if (isId) {
            if (listenerGranted) "Akses Notifikasi: Aktif" else "Akses Notifikasi: Belum diizinkan (wajib)"
        } else {
            if (listenerGranted) "Notification Access: Granted" else "Notification Access: Not granted (required)"
        }
        binding.tvListenerStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (listenerGranted) R.color.status_ok else R.color.status_warn
            )
        )

        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        binding.tvPostStatus.text = if (isId) {
            if (postGranted) "Izin Notifikasi: Aktif" else "Izin Notifikasi: Belum diizinkan (wajib)"
        } else {
            if (postGranted) "Post Notifications: Granted" else "Post Notifications: Not granted (required)"
        }
        binding.tvPostStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (postGranted) R.color.status_ok else R.color.status_warn
            )
        )
        binding.btnGrantPost.isEnabled = !postGranted

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryUnrestricted = pm.isIgnoringBatteryOptimizations(packageName)

        binding.tvBatteryStatus.text = if (isId) {
            if (batteryUnrestricted) "Baterai: Tanpa Batasan (aman)" else "Baterai: Dioptimalkan (bisa terhenti di latar belakang)"
        } else {
            if (batteryUnrestricted) "Battery: Unrestricted (safe)" else "Battery: Optimized (may pause in background)"
        }
        binding.tvBatteryStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (batteryUnrestricted) R.color.status_ok else R.color.status_warn
            )
        )
        binding.btnGrantBattery.isEnabled = !batteryUnrestricted
    }

    @SuppressLint("BatteryLife")
    private fun openBatterySettings() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}
