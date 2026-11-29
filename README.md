# BEOSKOP — Pemutar Video Lokal, Google Drive & Metadata TMDB (v1.2.0)

**BEOSKOP** adalah aplikasi pemutar video Android bergaya sinematik modern bertema **hitam-biru elektrik** (`#000000`, `#0F1218`, `#1E6BFF`, `#5AA9FF`) dengan tipografi **Plus Jakarta Sans**. Tanpa login Google Drive dan tanpa kunci TMDB, BEOSKOP tetap bekerja **100% lokal** seperti v1.1.

---

## Yang Baru di v1.2.0 — Google Drive & Metadata TMDB

### Google Drive (Opsional — F20 s.d. F25)
- **Hubungkan / Keluar Google Drive (F20)**: Login hanya dari **Lainnya → Pengaturan** via Google Authorization API (`drive.readonly`). Sebelum terhubung, tidak ada elemen Drive yang tampil selain tombol *Hubungkan*. Tombol *Keluar* mencabut akses token secara penuh.
- **Jelajahi Folder Drive & Tambah Video (F21)**: Telusuri folder Drive dan pilih satu atau banyak video sekaligus. Video masuk library dengan lencana awan tanpa mengunduh file terlebih dahulu. File subtitle `.srt`/`.vtt` di folder Drive yang sama dengan nama file cocok ketat otomatis terbaca.
- **Streaming Drive dengan Seek & Auto-Refresh Token (F22)**: Streaming langsung lewat Media3 OkHttp dengan dukungan `Range` seek dan pembaruan token otomatis pada HTTP 401 (aman untuk film > 1 jam). Jika koneksi putus, posisi tonton tersimpan otomatis.
- **Unduh Offline Latar Belakang & Konfirmasi Kuota (F23)**: Menggunakan WorkManager Foreground Service dengan notifikasi progres, jeda & lanjutkan dari byte terakhir (`.part` + header `Range`), cek ruang kosong, verifikasi ukuran file, dan disimpan ke **`Movies/Beoskop`** (Android 10+). Dilengkapi **dialog konfirmasi kuota seluler** (*Tetap Unduh / Batal*) jika terdeteksi memakai data seluler!
- **Hapus Unduhan Lokal (F24)** & **Penanganan File Dibatasi (F25)**: Menghapus file lokal mengembalikan video ke mode streaming tanpa menyentuh file Drive. Pembatasan pemilik / kuota 403 menampilkan penjelasan akurat tanpa mencoba menembus pembatasan.

### Metadata Otomatis TMDB (Opsional — F26 s.d. F27)
- **Isi Otomatis Per Video & Massal (F26)**: Mengisi poster (diunduh & disimpan lokal), genre (dipetakan ke 21 genre bawaan atau dibuat otomatis), tahun, negara, rating, dan sinopsis dari TMDB API v3 (`id-ID` / `en-US`).
- **Kandidat & Perlindungan Data Manual**: Jika ada beberapa kandidat, tampil hingga 3 kandidat berposter untuk dipilih. Data yang pernah kamu edit manual (`diedit_manual`) **tidak pernah ditimpa**.
- **Kunci API Terenkripsi & Atribusi (F27)**: Kunci API TMDB disimpan terenkripsi dengan **Android Keystore AES-256-GCM** (atau dapat ditanam saat build lewat `TMDB_API_KEY=...` di `local.properties`). Halaman Tentang memuat atribusi resmi TMDB dan ringkasan privasi.

### Migrasi Database Aman (v1 → v2 → v3)
- Backup otomatis sebelum migrasi + `Migration(1, 2)` & `Migration(2, 3)` menjaga seluruh library, poster, koleksi, favorit, dan progres tonton dari versi sebelumnya tetap utuh.

---

## Panduan Konfigurasi Opsional (v1.2)

### 1. Mengaktifkan Metadata TMDB
1. Buat akun gratis di https://www.themoviedb.org/ lalu ambil **API Key (v3)** atau **API Read Access Token (v4)** di *Settings → API*.
2. Di aplikasi BEOSKOP, buka **Lainnya → Metadata TMDB**, tempel kunci API lalu ketuk **Simpan**.
   - *(Opsional untuk build APK keluarga/pribadi)*: Tambahkan `TMDB_API_KEY=kunci_kamu` di file `local.properties` sebelum build agar kunci otomatis terisi di APK tanpa pernah ter-commit ke GitHub.

### 2. Mengaktifkan Google Drive (Pemakaian Pribadi / Keluarga)
1. Buka **Google Cloud Console** → buat proyek → aktifkan **Google Drive API**.
2. Buka **OAuth consent screen** → pilih *External* (status *Testing*) → tambahkan email Google kamu, keluarga, dan pacar pada **Test users** → tambahkan scope `https://www.googleapis.com/auth/drive.readonly`.
3. Buka **Credentials → Create Credentials → OAuth client ID → Android**:
   - **Package name**: `com.beoskop.player.debug` *(atau `com.beoskop.player` untuk release)*
   - **SHA-1 certificate fingerprint** (keystore debug):
     ```text
     3A:70:76:1D:E8:9E:3C:36:C1:70:43:DF:BA:35:EF:D6:8E:4B:69:5D
     ```
4. Buka BEOSKOP → **Lainnya → Google Drive → Hubungkan Google Drive**.

---

## Panduan Pemasangan & Build

### Unduh APK dari GitHub Releases
Buka https://github.com/yoseptegar6-debug/beoskop/releases lalu unduh **`BEOSKOP-v1.2.0-debug.apk`** (versi `v1.1.0` juga tetap tersedia). Pengguna v1.1 dapat langsung **Update** tanpa menghapus aplikasi lama.

### Build dari Source Code
```bash
git clone https://github.com/yoseptegar6-debug/beoskop.git
cd beoskop
# Isi local.properties dengan sdk.dir (dan opsional TMDB_API_KEY=...)
.\gradlew.bat assembleDebug testDebugUnitTest
```

---

## Privasi & Atribusi
- Data library, poster lokal, dan riwayat tontonan tetap disimpan di HP kamu.
- Aplikasi hanya mengirim permintaan ke **Google Drive** (jika kamu login) dan judul/tahun ke **TMDB** (jika kamu menggunakan Isi Otomatis).
- *This product uses the TMDB API but is not endorsed or certified by TMDB.*
