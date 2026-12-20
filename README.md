# KaloriKu

Aplikasi Android pencatat kalori dari foto. Foto piring makananmu, AI mengenali tiap makanan di dalamnya, lalu aplikasi
menampilkan perkiraan kalori, protein, karbo dan lemak. Porsi bisa dikoreksi, hasilnya disimpan di HP dan dibandingkan
dengan target harian, lengkap dengan riwayat 7 hari.

Proyek UTS Pemrograman Bergerak (IF703), Universitas Siber Asia, Ganjil 2026/2027.
Rina Mardiana (250401020151) · Sutan Gading Fadhillah Nasution (250401020159).

<p>
  <img src="docs/screenshots/01-hari-ini.png" width="200" alt="Layar Hari ini">
  <img src="docs/screenshots/04-hasil-deteksi.png" width="200" alt="Hasil deteksi makanan">
  <img src="docs/screenshots/07-riwayat.png" width="200" alt="Riwayat 7 hari">
</p>

Pengenalan makanan dan perkiraan gizi dikerjakan oleh model bahasa-visual (Claude Haiku 5.5) lewat gateway yang
kompatibel dengan API OpenAI. Aplikasinya sendiri tidak mengenali apa pun: ia mengecilkan foto, mengirimnya dengan
prompt yang meminta jawaban JSON, membaca jawabannya, lalu menghitung porsi dan menyimpan catatan. Angka kalori adalah
perkiraan AI, bukan hasil penimbangan.

## Yang dibutuhkan

- **Android Studio** versi terbaru (proyek memakai Android Gradle Plugin 8.13 dan Kotlin 2.3), dengan **JDK 17**.
  JDK bawaan Android Studio sudah cukup.
- **Android SDK Platform 36** (dipasang lewat SDK Manager di Android Studio).
- **HP Android 8.0 atau lebih baru** (minSdk 26) dengan USB debugging aktif, atau emulator dari Android Studio.
- **Endpoint AI yang kompatibel dengan OpenAI** dan melayani model yang bisa membaca gambar, beserta API key-nya.
  Tanpa ini aplikasi tetap bisa di-build dan dibuka, tetapi analisis foto akan gagal dengan pesan error yang jelas.

## Cara setup

### 1. Buka proyek

Ekstrak zip (atau `git clone https://github.com/gadingnst/kaloriku.git`), lalu di Android Studio pilih
**File → Open** dan pilih folder `kaloriku`. Tunggu Gradle sync selesai. Pertama kali bisa beberapa menit karena
Gradle 8.14 dan semua library diunduh.

### 2. Isi `local.properties`

Salin `local.properties.example` menjadi `local.properties` di folder yang sama, lalu isi:

```properties
# Lokasi Android SDK. Android Studio biasanya mengisi baris ini sendiri saat sync.
sdk.dir=/path/to/Android/sdk
# Endpoint OpenAI-compatible yang melayani model vision, sampai sebelum /chat/completions.
nougate.url=https://llm.example.com/v1
nougate.key=your-api-key
```

`local.properties` tidak ikut ke Git (ada di `.gitignore`), jadi API key tidak pernah masuk repositori. Nilainya
dibaca saat build, jadi setelah mengubahnya, build ulang aplikasinya.

Nama model ada di `app/build.gradle.kts` (`NOUGATE_MODEL`, saat ini `claudecode:claude-haiku-5-5`, nama model di
gateway Nougate). Kalau memakai gateway lain, ganti dengan nama model vision yang tersedia di sana.

### 3. Jalankan di HP

1. Di HP, aktifkan **Opsi pengembang** dan **USB debugging**, lalu sambungkan ke laptop dan izinkan sidik jari
   komputernya.
2. Di Android Studio, pilih HP di daftar perangkat, lalu klik **Run** (konfigurasi `app`).

Atau dari terminal, di folder proyek:

```sh
./gradlew installDebug
```

Build debug terpasang sebagai **KaloriKu Debug**, bisa berdampingan dengan build release.

### 4. Pakai aplikasinya

| | | |
|---|---|---|
| <img src="docs/screenshots/08-pengaturan.png" width="220" alt="Pengaturan"> | <img src="docs/screenshots/02-foto-makanan.png" width="220" alt="Foto makanan"> | <img src="docs/screenshots/03-menganalisis.png" width="220" alt="Menganalisis"> |
| **a. Pengaturan.** Ketuk ikon roda gigi di Hari ini. Isi nama panggilan (untuk sapaan), target kalori harian (1.000–5.000 kkal) atau pilih tujuan Turun BB, Jaga BB, Naik BB, lalu **Simpan**. | **b. Foto makanan.** Ketuk **Foto makananmu** atau tombol kamera di bawah. Izinkan kamera dengan **Aktifkan kamera**, atau pilih foto dari **Galeri**. | **c. Menganalisis.** Foto dikirim ke model AI. Biasanya sekitar 8 detik. |
| <img src="docs/screenshots/04-hasil-deteksi.png" width="220" alt="Hasil deteksi"> | <img src="docs/screenshots/05-hasil-porsi-dan-simpan.png" width="220" alt="Atur porsi dan simpan"> | <img src="docs/screenshots/01-hari-ini.png" width="220" alt="Hari ini"> |
| **d. Hasil.** Tiap makanan di piring muncul dengan deskripsi, label, kalori dan makronya, plus tingkat keyakinan AI. | **e. Koreksi porsi lalu simpan.** Tombol − / + mengubah porsi tiap makanan per setengah. Porsi 0× tidak ikut disimpan. Ketuk **Simpan**. | **f. Hari ini.** Total kalori hari ini dibandingkan dengan target, beserta protein, karbo, lemak dan daftar makan. |
| <img src="docs/screenshots/06-detail-makan.png" width="220" alt="Detail makan"> | <img src="docs/screenshots/07-riwayat.png" width="220" alt="Riwayat"> | <img src="docs/screenshots/10-tidak-ada-makanan.png" width="220" alt="Tidak ada makanan"> |
| **g. Detail makan.** Ketuk salah satu makanan untuk melihat isi piringnya, membagikannya, atau menghapusnya. | **h. Riwayat.** Grafik 7 hari terakhir (oranye berarti lewat target). Ketuk satu hari untuk membuka daftar makannya. | **i. Kalau gagal.** Foto tanpa makanan, internet mati atau key ditolak memberi pesan yang jelas, dengan tombol untuk mencoba lagi atau foto ulang. |

Di build debug, layar Riwayat yang masih kosong menawarkan **Isi minggu contoh (debug)**: satu minggu catatan dari
foto makanan sungguhan dan jawaban model sungguhan, untuk mencoba aplikasi tanpa memotret apa pun. Kredit fotonya ada
di [docs/CREDITS.md](docs/CREDITS.md).

## Pengujian

Dijalankan dari folder proyek:

| Perintah | Yang dijalankan |
|---|---|
| `./gradlew testDebugUnitTest` | unit test dan UI test Espresso di JVM (Robolectric), tanpa HP |
| `./gradlew connectedDebugAndroidTest` | UI test Espresso yang sama di HP yang tersambung |
| `./gradlew assembleDebug` | APK debug di `app/build/outputs/apk/debug/app-debug.apk` |

Tidak ada test yang memanggil jaringan atau memakai data asli aplikasi: test memakai database Room di memori, jam yang
tetap dan analyzer palsu. Sebelum `connectedDebugAndroidTest`, matikan tiga skala animasi di Opsi pengembang (window,
transition, animator), karena spinner yang terus berputar membuat Espresso menunggu. Perintah itu juga menghapus
aplikasi setelah selesai, jadi pasang ulang dengan `./gradlew installDebug`.

Laporan: `app/build/reports/tests/testDebugUnitTest/index.html` dan
`app/build/reports/androidTests/connected/debug/index.html`.

## Dokumen lain

- [docs/RUBRIC.md](docs/RUBRIC.md): peta rubrik UTS ke file dan kelas di kode (Activity, intent, library, debugging,
  pengujian).
- [docs/mockup/](docs/mockup/): desain layar yang diikuti aplikasi.
- [docs/references/UTS-PB-IF703.pdf](docs/references/UTS-PB-IF703.pdf): lembar soal UTS.
