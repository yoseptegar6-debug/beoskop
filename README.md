# BEOSKOP — Pemutar Video Lokal Android (v1.1.0)

**BEOSKOP** adalah aplikasi pemutar video lokal Android **100% offline** (tanpa internet, tanpa akun, tanpa iklan) dengan tampilan perpustakaan sinematik bergaya hitam-biru elektrik (`#000000`, `#0F1218`, `#1E6BFF`, `#5AA9FF`) dan tipografi **Plus Jakarta Sans**.

---

## Yang Baru di v1.1.0 — Perpustakaan & Koleksi

- **Film & Serial Terpisah Otomatis (F13)**: Deteksi otomatis pola nama file (`S01E02`, `1x02`, `Season 1 Episode 2`, `(2021)`, dll.) tanpa mengubah nama file asli. Episode serial digabung ke dalam satu poster dengan layar **Detail Serial** (tab Musim, daftar Episode & progres), **Auto-Next Episode** dengan hitung mundur 5 detik yang bisa dibatalkan, serta opsi ubah jenis/gabung/pisah manual.
- **Pencarian & Pengurutan (F12)**: Layar Pencarian penuh yang mencari berdasarkan judul, nama file, genre, dan nama koleksi — hasil dikelompokkan menjadi **Film**, **Serial**, dan **Koleksi** serta menyimpan 10 pencarian terakhir. Pengurutan: *Judul A–Z*, *Terbaru Ditambahkan*, *Terakhir Ditonton*, dan *Tahun*.
- **Favorit (F14) & Daftar Tonton (F15)**: Tombol hati di kartu & detail + tombol bookmark terpisah (item Daftar Tonton tetap tersimpan sampai dihapus manual).
- **Koleksi Buatan Sendiri (F16)**: Buat, ganti nama, hapus koleksi, tambah banyak video sekaligus, satu video bisa masuk banyak koleksi, sampul otomatis memakai poster video pertama.
- **Riwayat Tontonan (F17)**: Daftar video yang pernah diputar beserta progres (ditandai selesai pada `>= 90%`), bisa hapus satu item atau seluruh riwayat.
- **Genre, Tahun, & Negara Manual + Edit Massal (F18)**: 21 genre bawaan + tambah genre kustom, multi-genre per video/serial (episode mewarisi genre serialnya), filter Genre/Tahun/Negara, baris genre dinamis di Beranda (minimal 3 video), dan **Edit Genre Massal** untuk banyak video sekaligus.
- **Bahasa Indonesia & Inggris (F19)**: Mengikuti bahasa sistem secara default dan dapat diganti langsung di **Lainnya → Bahasa Aplikasi**.
- **Migrasi Database Aman (v1 → v2)**: Cadangan otomatis `beoskop_v1_backup.db` + `Migration(1, 2)` menjaga seluruh library, poster, dan posisi tonton pengguna v1.0 tetap utuh.

---

## Navigasi 5 Tab
1. **Beranda**: Full-bleed swipeable Hero Carousel, baris *Lanjut Menonton*, *Baru Ditambahkan*, *Favorit*, dan baris dinamis tiap genre (`>= 3` video).
2. **Film**: Grid poster film 2:3 dengan filter *Genre*, *Tahun*, *Negara*, menu *Urutkan*, dan mode *Edit Genre Massal*.
3. **Serial**: Grid poster serial terkelompok dengan filter, pengurutan, dan layar Detail Serial per musim/episode.
4. **Koleksi**: Grid sampul koleksi buatan sendiri + tombol *Koleksi Baru*.
5. **Lainnya**: Akses cepat *Daftar Tonton*, *Favorit*, *Riwayat Tontonan*, aksi impor/pindai, serta seluruh *Pengaturan* (Folder SAF, MediaStore, Pemutaran, Subtitle, Bahasa, Tentang BEOSKOP).

---

## Pemutar Video Lengkap (Media3 ExoPlayer)
- Mendukung MP4, MKV, WebM, AVI, MOV, M4V, 3GP, dan format lain yang didukung Media3.
- Layar penuh immersive landscape, layar tetap menyala selama diputar, kontrol hilang otomatis 3 detik.
- **Gesture**: geser kiri (kecerahan jendela aplikasi), geser kanan (volume media sistem), ketuk 2x kiri/kanan (mundur/maju), tahan lama (`2x` speed), ketuk sekali (kontrol).
- Kecepatan `0.5x`–`2x` dengan pitch audio tetap normal.
- **Subtitle**: auto-detect `.srt`/`.vtt` di folder SAF yang sama, pilih manual, trek tertanam MKV/MP4, ukuran, gaya, dan delay (ms).
- **Auto-Next Episode**: hitung mundur 5 detik (bisa dibatalkan) ke episode berikutnya; kembali ke Detail Serial setelah episode terakhir selesai.

---

## Panduan Pemasangan (Install APK di HP Android)

> Memerlukan **Android 8.0 (API 26)** atau lebih baru (ditargetkan untuk **Android 16 / API 36**). Pengguna v1.0 dapat langsung memperbarui tanpa menghapus aplikasi lama — seluruh data library, poster, dan progres akan bermigrasi otomatis.

### Cara 1: Unduh dari GitHub Releases (Paling Mudah)
1. Buka halaman **Releases**: https://github.com/yoseptegar6-debug/beoskop/releases
2. Unduh file `BEOSKOP-v1.1.0-debug.apk` ke HP Android kamu.
3. Buka file APK dari File Manager / browser lalu ketuk **Install / Update**.

### Cara 2: Pasang via Kabel USB (`adb`)
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Panduan Build dari Source Code (Developer)

### Prasyarat
- **JDK 17** (mis. Eclipse Temurin 17)
- **Android SDK** (`compileSdk 36`, `build-tools 35.0.0` / `36.0.0`, `platform-tools`)

### Langkah Build
1. Clone repositori:
   ```bash
   git clone https://github.com/yoseptegar6-debug/beoskop.git
   cd beoskop
   ```
2. Buat file `local.properties` di root proyek:
   ```properties
   sdk.dir=C\:\\Users\\<NamaUser>\\AppData\\Local\\Android\\Sdk
   ```
3. Build APK & jalankan unit test:
   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest
   ```
4. Hasil APK: `app/build/outputs/apk/debug/app-debug.apk`

---

## Stack Teknis
- **Kotlin**, **Jetpack Compose (Material 3)**, font lokal **Plus Jakarta Sans**
- **AndroidX Media3 ExoPlayer 1.6.1**
- **Room 2.7.1 (SQLite, schema v2 dengan `Migration(1, 2)`)** + **Jetpack DataStore 1.1.4**
- **Coil 2.7.0**, **Hilt 2.56.1**, **Coroutines & Flow**
- **Privasi**: **Tanpa izin `INTERNET`** (100% offline)
