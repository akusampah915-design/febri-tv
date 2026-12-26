# YANA TV — Aplikasi Android Native

Aplikasi pemutar siaran televisi langsung berbasis **Kotlin**, **Jetpack Compose**, dan **AndroidX Media3 ExoPlayer**.

- **Nama Aplikasi**: YANA TV
- **Application ID**: `com.yanatv.app` (namespace internal: `com.febri.tv`)
- **Bahasa**: Indonesia
- **Target SDK**: Android 14 (API 34), minimum Android 7.0 (API 24)
- **Tema**: Hitam, Merah, dan Putih

## Fitur Utama

1. **Beranda**: Header logo YANA TV dengan jam real-time WIB, kolom pencarian channel, filter kategori, kartu channel berlogo, section Favorit, dan Riwayat terakhir ditonton.
2. **Sistem Playlist M3U/M3U8**: Import dari URL, import dari file lokal Android (Storage Access Framework), simpan salinan offline, refresh playlist, hapus playlist, dan jumlah channel yang berhasil dimuat. Mendukung `#EXTM3U`, `#EXTINF`, `tvg-id`, `tvg-name`, `tvg-logo`, `group-title`, serta `url-tvg` / `x-tvg-url`. URL playlist disimpan terpisah dari URL streaming channel.
3. **Pemutar Live TV (Media3 ExoPlayer)**: Mendukung HLS (`.m3u8`), DASH, dan format stream umum lainnya. Dilengkapi fullscreen immersive, mode landscape, ukuran layar (Fit/Fill/Zoom), pengaturan kualitas video, Subtitle Otomatis (ID), watermark putih YANA TV (kiri atas & kiri bawah) lengkap dengan jam real-time WIB di kiri bawah, play/pause, kontrol volume & mute, ganti channel (sebelumnya/berikutnya + daftar channel di player), indikator loading, pesan error yang jelas, dan tombol Coba Lagi. Tidak memutar otomatis tanpa pilihan pengguna.
4. **Kategori Dinamis**: Semua, Nasional, Berita, Hiburan, Olahraga, Anak-anak, serta kategori lain otomatis dari `group-title` playlist. Tanpa channel palsu.
5. **Favorit & Riwayat Lokal**: Semua favorit, riwayat tontonan, dan channel terakhir disimpan lokal di perangkat.
6. **EPG (XMLTV)**: Mendukung jadwal acara berbasis `XmlPullParser` streaming yang dicocokkan lewat `tvg-id`. Tidak pernah mengarang jadwal jika data EPG tidak tersedia.
7. **Pengaturan**: Pilihan tema (Hitam & Merah, AMOLED, Ikuti Sistem), manajemen & refresh playlist, input URL/file EPG, pengaturan pemutar, tentang aplikasi, dan versi aplikasi.

## Privasi & Keamanan

- Tidak ada token rahasia atau API key di dalam source code.
- Playlist privat disimpan hanya di penyimpanan internal perangkat (`filesDir`) dan dikecualikan dari cloud backup.
- Aplikasi tidak mengirim playlist pengguna ke server pihak ketiga.
- `android:usesCleartextTraffic="true"` diaktifkan agar stream IPTV yang menggunakan protokol `http://` dapat diputar.

## Cara Membangun APK

### Opsi 1: Android Studio (Direkomendasikan)

1. Ekstrak folder `android/` (atau file `yana-tv-android.zip`).
2. Buka **Android Studio** → **Open** → pilih folder `android/`.
3. Tunggu proses **Gradle Sync** selesai (Android Studio akan mengunduh Gradle 8.7 dan dependency secara otomatis).
4. Pilih menu **Build** → **Build Bundle(s) / APK(s)** → **Build APK(s)**.
5. File APK akan tersedia di:
   `app/build/outputs/apk/debug/app-debug.apk`

### Opsi 2: Gradle CLI

Jika Anda memiliki JDK 17 dan Android SDK 34 terpasang:

```bash
cd android
gradle assembleDebug
```

### Opsi 3: GitHub Actions

Push isi folder `android/` ke repositori GitHub Anda. Workflow `.github/workflows/build-apk.yml` akan otomatis membangun APK Debug dan menyediakannya di tab **Actions** sebagai artifact `yana-tv-debug-apk`.
