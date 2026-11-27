# BEOSKOP — Pemutar Video Lokal Android

**BEOSKOP** adalah aplikasi pemutar video lokal Android **100% offline** (tanpa internet, tanpa akun, tanpa iklan) dengan tampilan katalog poster bergaya sinematik modern bertema **hitam-biru elektrik** (`#000000`, `#0F1218`, `#1E6BFF`, `#5AA9FF`).

---

## Fitur Utama

### Katalog & Manajemen Library
- **Full-Bleed Swipeable Hero Carousel**: Menampilkan video pilihan/terakhir ditonton lengkap dengan tombol gradient **Tonton Sekarang / Lanjutkan** dan *pagination dots*.
- **Navigasi 4 Tab Ringkas**:
  - **Beranda**: Hero carousel + baris horizontal *Lanjut Menonton*, *Baru Ditambahkan*, *Kualitas HD & 4K*, dan *Semua Video*.
  - **Semua Video**: Grid poster 2:3 dengan filter (*Semua*, *Sedang Ditonton*, *HD / 4K*) dan pengurutan (*Terbaru*, *Judul A–Z*, *Durasi*, *Terakhir Ditonton*).
  - **Cari**: Pencarian instan berdasarkan judul, nama file, format (`MP4`, `MKV`), atau resolusi (`1080p`, `4K`).
  - **Lainnya**: Ringkasan statistik library, aksi cepat tambah/pindai, serta pengaturan lengkap.
- **Dukungan Multi-Format**: Memutar MP4, MKV, WebM, AVI, MOV, M4V, 3GP, dan format lain yang didukung Media3 ExoPlayer.
- **Pemindaian Fleksibel**:
  - Tambah satu atau banyak file video lewat pemilih file sistem.
  - Tambah folder otomatis via *Storage Access Framework (SAF)* — dipindai ulang otomatis setiap aplikasi dibuka.
  - Pindai video perangkat via *MediaStore*.
- **Poster Kustom & Thumbnail Otomatis**: Pilih poster kustom dari galeri lewat Android Photo Picker (disalin permanen ke penyimpanan internal aplikasi). Jika belum dipilih, aplikasi otomatis mengambil frame video sebagai thumbnail.
- **Aman untuk File Asli**: Menghapus video dari library BEOSKOP **tidak menghapus** file video asli di penyimpanan HP.

### Pemutar Video Lengkap (Media3 ExoPlayer)
- **Layar Penuh & Rotasi**: Mode immersive landscape otomatis, tombol ganti orientasi, layar tetap menyala selama diputar, dan kontrol tersembunyi otomatis setelah 3 detik.
- **Gesture Pintar**:
  - **Geser vertikal sisi kiri**: Mengatur kecerahan khusus jendela aplikasi (tidak mengubah setelan sistem, otomatis kembali saat keluar).
  - **Geser vertikal sisi kanan**: Mengatur volume media sistem dengan indikator visual (tersedia juga slider volume).
  - **Ketuk dua kali kiri/kanan**: Mundur/maju sesuai durasi lompat (`5`, `10`, atau `30` detik).
  - **Tekan lama (long-press)**: Percepat sementara `2x` selama ditahan.
  - **Ketuk sekali**: Tampilkan atau sembunyikan kontrol pemutar.
- **Kecepatan Putar**: `0.5x`, `0.75x`, `1x`, `1.25x`, `1.5x`, `2x` dengan nada audio (*pitch*) tetap normal.
- **Subtitle Lengkap**:
  - Deteksi otomatis file `.srt` / `.vtt` di folder SAF yang sama.
  - Pilih file `.srt` / `.vtt` secara manual.
  - Membaca trek subtitle tertanam di file MKV/MP4.
  - Pengaturan on/off, ganti trek, ukuran teks, gaya tampilan (*Bayangan*, *Latar Semi-Transparan*, *Kontras Tinggi*), dan geser waktu/delay (ms).
- **Lanjut dari Posisi Terakhir**: Menyimpan progres tontonan otomatis di database Room (SQLite).

---

## Panduan Pemasangan (Install APK di HP Android)

> Memerlukan **Android 8.0 (API 26)** atau lebih baru (diuji dan ditargetkan untuk **Android 16 / API 36**).

### Cara 1: Unduh dari GitHub Releases (Paling Mudah)
1. Buka halaman **Releases** pada repositori ini.
2. Unduh file `BEOSKOP-v1.0.0-debug.apk` (atau `app-debug.apk`) ke HP Android kamu.
3. Buka file APK tersebut dari File Manager / browser.
4. Jika muncul peringatan izin *"Install unknown apps"*, aktifkan izin untuk aplikasi pembuka APK tersebut, lalu ketuk **Install**.
5. Buka **BEOSKOP**, lalu pilih **Pindai Video di HP** atau **Pilih Folder** untuk mulai menambahkan koleksimu.

### Cara 2: Pasang via Kabel USB (`adb`)
1. Aktifkan **Developer Options** dan **USB Debugging** di HP Android kamu.
2. Sambungkan HP ke PC melalui kabel USB, lalu jalankan:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Panduan Menggunakan BEOSKOP

1. **Menambahkan Video**:
   - Ketuk tombol **`+`** di pojok kanan atas Beranda (atau lewat tab **Lainnya**).
   - **Pilih Folder Otomatis** *(disarankan)*: Memungkinkan BEOSKOP memindai ulang folder secara otomatis dan mendeteksi file subtitle `.srt`/`.vtt` di folder yang sama.
   - **Pilih Video**: Pilih satu atau banyak file video secara manual.
   - **Pindai Video di HP**: Berikan izin akses media video untuk memindai seluruh video di `Movies`, `Download`, dan folder perangkat.
2. **Mengganti Poster / Judul**:
   - Ketuk kartu video untuk membuka layar **Detail**, lalu gunakan **Ganti Poster** atau **Ganti Nama**.
3. **Mengatur Subtitle & Pemutar**:
   - Saat memutar video, ketuk ikon **Subtitle** di bar atas untuk memilih file `.srt`/`.vtt`, ganti trek, ubah ukuran/gaya, atau atur delay sinkronisasi.
   - Buka tab **Lainnya** untuk mengatur durasi lompat (`5`/`10`/`30` detik), kecepatan default, dan daftar folder yang dipindai.

---

## Panduan Build dari Source Code (Developer)

### Prasyarat
- **JDK 17** (mis. Eclipse Temurin 17)
- **Android SDK** (`compileSdk 36`, `build-tools 35.0.0` / `36.0.0`, `platform-tools`)
- **Android Studio** *(opsional, bisa langsung build lewat terminal)*

### Langkah Build via Terminal
1. Clone repositori ini:
   ```bash
   git clone https://github.com/yoseptegar6-debug/beoskop.git
   cd beoskop
   ```
2. Buat file `local.properties` di root proyek dan arahkan ke lokasi Android SDK kamu:
   - **Windows**:
     ```properties
     sdk.dir=C\:\\Users\\<NamaUser>\\AppData\\Local\\Android\\Sdk
     ```
   - **macOS / Linux**:
     ```properties
     sdk.dir=/Users/<NamaUser>/Library/Android/sdk
     ```
3. Build Debug APK & jalankan unit test:
   - **Windows (PowerShell / CMD)**:
     ```powershell
     .\gradlew.bat assembleDebug testDebugUnitTest
     ```
   - **macOS / Linux**:
     ```bash
     ./gradlew assembleDebug testDebugUnitTest
     ```
4. Hasil APK berada di:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Stack Teknis & Struktur Proyek

| Area | Teknologi |
| --- | --- |
| Bahasa & UI | Kotlin, Jetpack Compose (Material 3), font **Plus Jakarta Sans** (lokal) |
| Pemutar | AndroidX Media3 ExoPlayer (`1.6.1`) |
| Database & Preferensi | Room (`2.7.1`) + Jetpack DataStore (`1.1.4`) |
| Gambar & Thumbnail | Coil Compose (`2.7.0`) + `MediaMetadataRetriever` |
| Arsitektur & DI | MVVM, Single Activity, Hilt (`2.56.1`), Coroutines & Flow |
| Privasi | **Tanpa izin `INTERNET`** (100% lokal di perangkat) |

```text
app/src/main/java/com/beoskop/player/
├── data/
│   ├── datastore/      # SettingsDataStore (preferensi & folder SAF)
│   ├── db/             # Room Database, VideoEntity, ProgressEntity, VideoDao
│   ├── model/          # SubtitleStyle
│   ├── repository/     # VideoRepository
│   └── scanner/        # VideoScanner (MediaStore, SAF, thumbnail, subtitle)
├── di/                 # Hilt AppModule
├── ui/
│   ├── components/     # PosterCard, BottomNavBar, Gradient/Glass Buttons, Shimmer
│   ├── detail/         # Layar Detail Video
│   ├── home/           # Beranda (Hero Carousel), Semua Video, Cari, Lainnya
│   ├── navigation/     # BeoskopNavGraph
│   ├── player/         # Media3 Player, Gesture HUD, Subtitle & Speed Controls
│   ├── settings/       # Pengaturan Folder, Pemutar & Live Subtitle Preview
│   └── theme/          # Palette Hitam-Biru & Tipografi Plus Jakarta Sans
└── util/               # Formatters & SubtitleTimeShifter (.srt/.vtt delay)
```
