# Gnav Band

Jembatan navigasi *turn-by-turn* **Google Maps → Huawei Band 10** untuk Android.

Karena **Huawei Band 10** menjalankan RTOS ringan yang tidak mendukung instalasi aplikasi pihak ketiga dari AppGallery maupun Wear Engine P2P, **Gnav Band** membaca notifikasi navigasi aktif dari Google Maps lalu memformat ulang menjadi notifikasi ringkas, visual, dan hemat getaran yang diteruskan lewat **Huawei Health**.

---

## Fitur Utama

- **Mirroring Google Maps Otomatis** — menangkap notifikasi navigasi aktif (`com.google.android.apps.maps`) lewat `NotificationListenerService` dan otomatis reset saat navigasi selesai.
- **Smart Throttling (Anti Getar Terus-Menerus)** — hanya mengirim alert ke Band 10 saat:
  - Manuver / nama jalan berubah, atau
  - Melewati ambang jarak penting (`500 m`, `200 m`, `50 m`) dengan cooldown minimal 4 detik.
- **3 Gaya Tampilan Khusus Layar Band 10**:
  - **Panah + Bar Jarak (`●○`)** — panah & jarak besar di judul, plus 7-dot progress bar 1 baris penuh yang terisi saat makin dekat ke belokan.
  - **Banner Panah Besar (`→→→ 200 m`)** — 3 panah di judul agar arah belok terbaca dalam sekejap.
  - **Minimalis** — panah, jarak, nama jalan, dan ETA.
- **Simbol Terverifikasi di Font Band 10** — memakai glif yang tampil tajam di Band 10 (`↑`, `→`, `←`, `↗`, `↖`, `↙`, `↘`, `↓`, `◎` untuk bundaran, `★` untuk tujuan).
- **Bahasa Indonesia & English (EN ↔ ID)** — pengaturan bahasa langsung di aplikasi beserta penerjemah otomatis frasa standar Google Maps (`Head east` → `Arah timur`, `Turn right onto` → `Belok kanan ke`, `Arrive` → `Tiba`, dll.) agar tampilan tetap konsisten meski bahasa Google Maps berbeda.
- **Pratinjau Layar Band 10 & Status Live** — simulasi bingkai OLED Band 10 secara *real-time* di dalam aplikasi lengkap dengan indikator status `● Navigasi Aktif` / `○ Menunggu Maps`.
- **Shortcut Baterai Tanpa Batasan** — status optimasi baterai dan tombol sekali klik untuk memastikan listener tidak dimatikan Android di latar belakang.
- **Release APK Ringan (~1,62 MB)** — sudah dikonfigurasi dengan R8 minification dan resource shrinking.

---

## Persyaratan

- HP **Android 8.0 (API 26)+** yang terhubung ke **Huawei Band 10** via **Huawei Health**.
- **Google Maps** terpasang di HP yang sama.

### Pengaturan Awal (1x Setup)
1. Install APK (`app-release.apk`) di HP Android.
2. Buka **Gnav Band**:
   - Tap **Buka Pengaturan Akses Notifikasi** → aktifkan **Gnav Band**.
   - Tap **Izinkan Notifikasi** (Android 13+).
   - Tap **Atur Baterai Tanpa Batasan** → pilih **Izinkan**.
3. Buka **Huawei Health → Perangkat → Huawei Band 10 → Notifikasi**:
   - **Aktifkan** notifikasi untuk **Gnav Band**.
   - **Nonaktifkan** notifikasi untuk **Google Maps** agar tidak terjadi getar ganda.
4. Uji tampilan dengan tombol **Kirim Tes Belok** dan **Tes Simbol** sebelum digunakan di jalan.

---

## Build & Install dari Source

### Prasyarat Build
- JDK 17 atau JDK 21
- Android SDK (API 35)
- `adb` (opsional, untuk install langsung via USB / Wireless Debugging)

### Jalankan Unit Test
```powershell
.\gradlew.bat testDebugUnitTest
```

### Build Debug APK
```powershell
.\gradlew.bat assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Build Signed Release APK
Buat file `keystore/keystore.properties` (tanpa UTF-8 BOM) yang menunjuk ke keystore lokal kamu:
```properties
storeFile=keystore/gnav-release.jks
storePassword=YOUR_PASSWORD
keyAlias=YOUR_ALIAS
keyPassword=YOUR_PASSWORD
```
*(Folder `keystore/` sudah diabaikan oleh `.gitignore`.)*

Lalu build:
```powershell
.\gradlew.bat assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

### Install ke HP via ADB
```powershell
adb install -r "app\build\outputs\apk\release\app-release.apk"
```

---

## Struktur Proyek

```text
app/src/main/java/com/gnav/band/
├── MainActivity.kt              # UI pengaturan, pratinjau Band 10, & tombol tes
├── MapsNotificationListener.kt  # Listener notifikasi Google Maps
├── TurnParser.kt                # Parser arah, jarak, ETA, & formatter tampilan Band 10
├── NavigationTranslator.kt      # Penerjemah offline EN <-> ID frasa Google Maps
├── NavigationThrottler.kt       # Filter anti-spam berdasarkan perubahan belok & jarak
├── BandNotifier.kt              # Pengirim notifikasi non-ongoing agar diteruskan Huawei Health
└── BridgeState.kt               # State aktif, preferensi bahasa/gaya, & log aktivitas
```

---

## Keterbatasan

- **Tanpa peta gambar langsung di Band 10:** Huawei Health hanya meneruskan teks notifikasi ke Band 10 dan tidak mendukung aplikasi pihak ketiga di perangkat ini.
- **Notifikasi menghilang sesuai timeout Band 10:** Setiap instruksi tampil sebagai notifikasi baru (bukan layar penuh permanen seperti di Huawei Watch GT / Fit series).
