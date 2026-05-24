# PRD — APK/APKS Extractor & Restore Manager

## 1. Ringkasan Produk

**Nama sementara:** APK Vault  
**Platform:** Android  
**Format dokumen:** Product Requirements Document  
**Versi PRD:** 1.0  
**Status:** Draft MVP

APK Vault adalah aplikasi Android untuk mengekstrak, menyimpan, membagikan, dan memasang ulang aplikasi dalam format **APK** maupun **APKS**. Produk ini dibuat untuk mengatasi masalah umum pada APK extractor biasa, yaitu hasil backup tidak utuh karena hanya mengambil `base.apk` dan mengabaikan file split APK seperti ABI, density, dan language split.

Produk ini tidak hanya berfungsi sebagai APK extractor, tetapi juga sebagai **APK/APKS Backup & Restore Manager**.

---

## 2. Latar Belakang Masalah

Banyak aplikasi Android modern tidak lagi hanya terdiri dari satu file APK. Aplikasi yang didistribusikan melalui Play Store atau app bundle sering memiliki beberapa file:

```text
base.apk
split_config.arm64_v8a.apk
split_config.xxhdpi.apk
split_config.id.apk
```

Extractor biasa sering hanya mengambil:

```kotlin
applicationInfo.sourceDir
```

Akibatnya file backup hanya berisi `base.apk` dan saat di-install ulang bisa gagal dengan error seperti:

```text
INSTALL_FAILED_MISSING_SPLIT
App not installed
```

Produk ini bertujuan menangani masalah tersebut dengan mengekstrak semua komponen aplikasi:

```kotlin
applicationInfo.sourceDir + applicationInfo.splitSourceDirs
```

---

## 3. Tujuan Produk

### 3.1 Tujuan Utama

Membuat aplikasi Android yang mampu:

1. Menampilkan daftar aplikasi terinstall.
2. Mengekstrak aplikasi single APK sebagai `.apk`.
3. Mengekstrak aplikasi split APK sebagai `.apks`.
4. Menyimpan backup secara rapi.
5. Memasang ulang file `.apk` dan `.apks`.
6. Memvalidasi kelengkapan backup sebelum restore.
7. Memberi informasi kompatibilitas perangkat.

### 3.2 Tujuan Bisnis

1. Membuat APK extractor yang lebih unggul dari extractor biasa.
2. Menawarkan fitur premium seperti batch extract, auto backup, dan version tracking.
3. Menjadi tool backup aplikasi Android yang mudah dipahami user awam.
4. Mendukung monetisasi melalui versi Pro atau iklan non-intrusif.

---

## 4. Target Pengguna

### 4.1 User Umum

Pengguna Android yang ingin backup aplikasi sebelum reset HP, pindah device, atau menyimpan versi lama aplikasi.

### 4.2 Power User

Pengguna yang sering mengelola APK, sideload aplikasi, mencoba berbagai versi aplikasi, atau membutuhkan backup offline.

### 4.3 Developer / Tester

Developer atau QA yang ingin menyimpan versi aplikasi tertentu untuk kebutuhan testing.

---

## 5. Scope Produk

## 5.1 MVP Scope

Fitur yang wajib ada pada versi awal:

1. Scan aplikasi terinstall.
2. Tampilkan detail aplikasi.
3. Deteksi single APK vs split APK.
4. Extract single APK ke `.apk`.
5. Extract split APK ke `.apks`.
6. Backup library.
7. Share file backup.
8. Install single APK.
9. Install APKS via internal installer.
10. Validasi file backup.
11. Search aplikasi.
12. Filter user app dan system app.

## 5.2 Out of Scope MVP

Fitur yang tidak masuk versi awal:

1. Backup data aplikasi.
2. Cloud backup.
3. Root-only backup.
4. Auto upload ke Google Drive.
5. App cloning.
6. Patch APK.
7. Modifikasi signature.
8. Bypass license check.
9. Bypass Play Integrity.
10. Extract aplikasi dari device lain secara remote.

---

## 6. Value Proposition

APK Vault memberikan backup aplikasi yang lebih lengkap dibanding extractor biasa.

### Pembeda Utama

| Fitur | APK Extractor Biasa | APK Vault |
|---|---:|---:|
| Extract single APK | Ya | Ya |
| Detect split APK | Kadang | Ya |
| Export `.apks` | Jarang | Ya |
| Restore APKS | Tidak | Ya |
| Backup history | Terbatas | Ya |
| Validasi backup | Tidak | Ya |
| Compatibility check | Tidak | Ya |
| Version tracking | Tidak | Ya |

---

## 7. User Flow

## 7.1 Flow Extract Single APK

```text
User buka aplikasi
↓
Aplikasi scan daftar app terinstall
↓
User pilih aplikasi single APK
↓
Tap tombol Extract
↓
APK disalin ke folder backup
↓
File tersimpan sebagai .apk
↓
User bisa share / install / hapus
```

## 7.2 Flow Extract Split APK

```text
User buka aplikasi
↓
Aplikasi scan daftar app terinstall
↓
Aplikasi mendeteksi app memiliki splitSourceDirs
↓
UI menampilkan label "Split APK"
↓
User tap Extract APKS
↓
Aplikasi mengumpulkan base.apk + semua split APK
↓
File dikompres menjadi .apks
↓
Backup masuk ke Backup Library
```

## 7.3 Flow Restore APKS

```text
User buka Backup Library
↓
User pilih file .apks
↓
Tap Install
↓
Aplikasi unzip file .apks ke cache sementara
↓
Aplikasi validasi isi file
↓
Aplikasi membuka PackageInstaller Session
↓
base.apk + split APK dimasukkan ke session
↓
Android menampilkan konfirmasi install
↓
User menyetujui install
↓
Aplikasi berhasil terpasang
```

---

## 8. Fitur Produk

# 8.1 Installed Apps List

## Deskripsi

Halaman utama menampilkan semua aplikasi yang terinstall di device.

## Data yang Ditampilkan

1. Icon aplikasi.
2. Nama aplikasi.
3. Package name.
4. Version name.
5. Version code.
6. Ukuran aplikasi.
7. Status aplikasi:
   - User app
   - System app
8. Jenis package:
   - APK
   - Split APK
9. Jumlah file APK.
10. Tanggal install.
11. Tanggal update terakhir.

## Acceptance Criteria

- User bisa melihat daftar aplikasi.
- User bisa membedakan APK biasa dan Split APK.
- List bisa discroll dengan lancar.
- Icon dan nama aplikasi tampil benar.
- App system bisa disembunyikan melalui filter.

---

# 8.2 Search & Filter

## Deskripsi

User bisa mencari dan memfilter aplikasi.

## Filter

1. Semua aplikasi.
2. User apps.
3. System apps.
4. Single APK.
5. Split APK.
6. Baru diupdate.
7. Sudah pernah di-backup.
8. Belum pernah di-backup.

## Acceptance Criteria

- Search bekerja berdasarkan nama aplikasi dan package name.
- Filter bisa digabungkan dengan search.
- State filter tetap tersimpan selama session.

---

# 8.3 Extract APK

## Deskripsi

Untuk aplikasi yang hanya memiliki satu APK, app akan mengekstrak file sebagai `.apk`.

## Output File

Format nama:

```text
{AppName}_v{VersionName}_{PackageName}.apk
```

Contoh:

```text
Telegram_v10.12.0_org.telegram.messenger.apk
```

## Acceptance Criteria

- File `.apk` tersimpan di folder backup.
- File bisa dibagikan.
- File bisa di-install ulang.
- Jika file sudah ada, user diberi opsi overwrite atau buat copy baru.

---

# 8.4 Extract APKS

## Deskripsi

Untuk aplikasi split APK, app akan mengekstrak `base.apk` dan semua split APK, lalu mengemasnya ke file `.apks`.

## Sumber File

```kotlin
applicationInfo.sourceDir
applicationInfo.splitSourceDirs
```

## Struktur APKS

```text
AppName_vVersion_PackageName.apks
├── base.apk
├── split_config.arm64_v8a.apk
├── split_config.xxhdpi.apk
├── split_config.id.apk
└── manifest.json
```

## Isi manifest.json

```json
{
  "appName": "Example App",
  "packageName": "com.example.app",
  "versionName": "1.0.0",
  "versionCode": 100,
  "backupType": "split_apk",
  "createdAt": "2026-05-24T00:00:00Z",
  "files": [
    "base.apk",
    "split_config.arm64_v8a.apk",
    "split_config.xxhdpi.apk"
  ],
  "device": {
    "sdk": 35,
    "abis": ["arm64-v8a"],
    "density": "xxhdpi",
    "locale": "id-ID"
  }
}
```

## Acceptance Criteria

- Semua split APK ikut masuk ke `.apks`.
- File `.apks` bisa dibuka ulang oleh app.
- Backup tidak dianggap sukses jika `base.apk` tidak ada.
- User diberi info bahwa `.apks` butuh installer khusus atau fitur Restore dari app ini.

---

# 8.5 Backup Library

## Deskripsi

Halaman untuk melihat semua hasil backup.

## Data yang Ditampilkan

1. Nama aplikasi.
2. Package name.
3. Versi.
4. Format file:
   - APK
   - APKS
5. Ukuran file.
6. Tanggal backup.
7. Lokasi file.
8. Status kompatibilitas.
9. Tombol aksi:
   - Install
   - Share
   - Details
   - Delete

## Acceptance Criteria

- Semua file backup tampil di library.
- User bisa menghapus file backup.
- User bisa share file backup.
- User bisa install langsung dari library.
- Backup yang corrupt ditandai dengan status warning.

---

# 8.6 Install APK

## Deskripsi

Untuk file `.apk`, app dapat menjalankan installer Android standar.

## Acceptance Criteria

- User bisa install file `.apk`.
- Jika permission install unknown apps belum aktif, app membuka halaman pengaturan permission.
- Jika install gagal, user mendapat pesan error yang mudah dipahami.

---

# 8.7 Install APKS

## Deskripsi

Untuk file `.apks`, app akan memasang semua APK split menggunakan `PackageInstaller.Session`.

## Flow Teknis

```text
Buka file .apks
↓
Extract ke temporary cache
↓
Validasi base.apk dan split APK
↓
Buat install session
↓
Write semua APK ke session
↓
Commit session
↓
Terima result callback
↓
Tampilkan status sukses/gagal
```

## Acceptance Criteria

- `.apks` bisa di-install tanpa aplikasi pihak ketiga.
- Semua split APK ditulis ke satu install session.
- App menampilkan hasil install berhasil atau gagal.
- Temporary cache dibersihkan setelah proses selesai.
- Jika device tidak kompatibel, app memberi warning sebelum install.

---

# 8.8 Backup Validation

## Deskripsi

Sistem memvalidasi backup untuk memastikan file dapat direstore.

## Validasi Minimal

1. File `.apks` bisa dibuka sebagai ZIP.
2. Ada `base.apk`.
3. Semua file `.apk` tidak kosong.
4. Semua APK memiliki package name yang sama.
5. Version code konsisten.
6. Signature konsisten.
7. Manifest backup tersedia.
8. Tidak ada file split yang corrupt.

## Status Validasi

```text
Valid
Warning
Invalid
```

## Acceptance Criteria

- File invalid tidak langsung di-install.
- User mendapat alasan kenapa file invalid.
- App bisa melakukan re-validate manual.

---

# 8.9 Compatibility Check

## Deskripsi

Fitur untuk mengecek apakah backup APKS cocok dengan device saat ini.

## Parameter yang Dicek

1. ABI.
2. Screen density.
3. Locale/language split.
4. Minimum SDK.
5. Target SDK.
6. CPU architecture.
7. Existing app signature jika app sudah terinstall.

## Contoh UI

```text
Compatibility Status: Warning

Backup dibuat untuk:
ABI: arm64-v8a
Density: xxhdpi
Locale: id-ID

Device ini:
ABI: armeabi-v7a
Density: xhdpi
Locale: id-ID

Risiko:
Split ABI tidak cocok dengan device ini.
```

## Acceptance Criteria

- App menampilkan status kompatibilitas sebelum install APKS.
- User tetap bisa melanjutkan install setelah warning.
- App tidak menjanjikan bahwa semua backup pasti bisa berjalan.

---

# 8.10 Version Tracking

## Deskripsi

App menyimpan riwayat versi aplikasi yang pernah di-backup.

## Contoh

```text
Instagram
Current installed: 320.0.0
Last backup: 318.0.0

Status: Update detected
Action: Backup new version
```

## Acceptance Criteria

- App bisa membandingkan versi installed dengan versi backup terakhir.
- App menandai aplikasi yang punya versi baru.
- User bisa extract versi baru dari halaman detail.

---

# 8.11 Batch Extract

## Deskripsi

User bisa memilih banyak aplikasi dan mengekstrak semuanya sekaligus.

## Acceptance Criteria

- User bisa multi-select aplikasi.
- App menampilkan progress.
- Jika satu aplikasi gagal, proses aplikasi lain tetap berjalan.
- Hasil akhir menampilkan jumlah sukses dan gagal.

---

# 8.12 Share Backup

## Deskripsi

User bisa membagikan file `.apk` atau `.apks`.

## Acceptance Criteria

- Share menggunakan Android share sheet.
- App menggunakan FileProvider.
- File bisa dikirim ke WhatsApp, Telegram, Drive, Bluetooth, atau file manager.
- App tidak membagikan path internal mentah.

---

## 9. UI Requirements

## 9.1 Prinsip Desain

1. Modern.
2. Clean.
3. Mobile friendly.
4. Menggunakan warna solid.
5. Tidak terlalu ramai.
6. Card-based layout.
7. Mudah dipahami user awam.

## 9.2 Navigasi Utama

```text
Bottom Navigation:
- Apps
- Backups
- Tools
- Settings
```

## 9.3 Halaman Apps

Komponen:

1. Search bar.
2. Filter chips.
3. App list card.
4. Quick action button.
5. Floating batch action saat multi-select aktif.

Contoh card:

```text
[Icon] Instagram
com.instagram.android
v320.0.0 • 96 MB
Split APK • 4 files

[Extract APKS]
```

## 9.4 Halaman Backups

Contoh card:

```text
[Icon] Telegram
org.telegram.messenger
v10.12.0 • 86 MB
APK • Backed up today

[Install] [Share] [Details]
```

## 9.5 Halaman Detail App

Isi:

1. Icon besar.
2. Nama aplikasi.
3. Package name.
4. Version name.
5. Version code.
6. Install date.
7. Last update.
8. APK type.
9. List file APK.
10. Backup history.
11. Action buttons.

---

## 10. Technical Requirements

## 10.1 Platform

- Android native.
- Bahasa disarankan: Kotlin.
- Minimum SDK: Android 8.0 / API 26.
- Target SDK: mengikuti versi Android terbaru yang stabil saat development.

## 10.2 Android API yang Digunakan

### Installed Apps

```kotlin
PackageManager.getInstalledApplications()
PackageManager.getPackageInfo()
```

### APK Source

```kotlin
ApplicationInfo.sourceDir
ApplicationInfo.splitSourceDirs
```

### Install APK/APKS

```kotlin
PackageInstaller
PackageInstaller.Session
PackageInstaller.SessionParams
```

### File Sharing

```kotlin
FileProvider
Intent.ACTION_SEND
```

### Storage

Gunakan pendekatan yang kompatibel dengan scoped storage:

1. App-specific external storage.
2. Storage Access Framework untuk lokasi custom.
3. MediaStore jika diperlukan.

---

## 11. Data Model

## 11.1 AppInfoModel

```kotlin
data class AppInfoModel(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val iconUri: String?,
    val isSystemApp: Boolean,
    val isSplitApk: Boolean,
    val sourceDir: String,
    val splitSourceDirs: List<String>,
    val apkSize: Long,
    val installTime: Long,
    val updateTime: Long
)
```

## 11.2 BackupModel

```kotlin
data class BackupModel(
    val id: String,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val filePath: String,
    val fileType: BackupFileType,
    val fileSize: Long,
    val createdAt: Long,
    val validationStatus: ValidationStatus,
    val compatibilityStatus: CompatibilityStatus
)
```

## 11.3 Enum

```kotlin
enum class BackupFileType {
    APK,
    APKS
}

enum class ValidationStatus {
    VALID,
    WARNING,
    INVALID,
    UNKNOWN
}

enum class CompatibilityStatus {
    COMPATIBLE,
    WARNING,
    INCOMPATIBLE,
    UNKNOWN
}
```

---

## 12. Permissions

## 12.1 Required

```xml
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
```

## 12.2 Optional / Tergantung Implementasi

```xml
<uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
```

Catatan:

Jika app ingin menampilkan semua aplikasi terinstall, permission visibility package perlu dirancang hati-hati agar sesuai kebijakan distribusi.

---

## 13. Error Handling

## 13.1 Error Extract

| Error | Pesan ke User |
|---|---|
| Source APK tidak ditemukan | File aplikasi tidak ditemukan. Coba restart device lalu ulangi. |
| Storage penuh | Penyimpanan tidak cukup untuk membuat backup. |
| Permission ditolak | App membutuhkan izin penyimpanan untuk menyimpan backup. |
| Split tidak lengkap | Aplikasi ini memiliki split APK yang tidak lengkap atau tidak bisa diakses. |
| File gagal dicopy | Backup gagal dibuat. Coba ulangi. |

## 13.2 Error Install

| Error | Pesan ke User |
|---|---|
| Unknown source belum aktif | Aktifkan izin install dari sumber ini. |
| Missing split | File APKS tidak lengkap. |
| Incompatible ABI | Backup ini kemungkinan tidak cocok dengan device ini. |
| Signature mismatch | Versi ini tidak bisa dipasang di atas aplikasi yang sudah ada karena signature berbeda. |
| Downgrade blocked | Android memblokir downgrade aplikasi. Hapus versi saat ini atau gunakan versi lebih baru. |
| Install cancelled | Instalasi dibatalkan. |

---

## 14. Security & Privacy

## 14.1 Prinsip

1. App tidak mengupload file backup tanpa izin user.
2. Backup disimpan lokal di device.
3. User harus mengonfirmasi sebelum share file.
4. App tidak membaca data pribadi aplikasi lain.
5. App tidak menjanjikan backup data user, hanya file APK/APKS.

## 14.2 Risiko

1. User bisa membagikan APK aplikasi berbayar.
2. Beberapa aplikasi mungkin memiliki lisensi atau proteksi.
3. Backup dari satu device belum tentu cocok di device lain.
4. Distribusi di Play Store perlu memperhatikan kebijakan permission.

## 14.3 Mitigasi

1. Tambahkan disclaimer penggunaan legal.
2. Tambahkan warning saat share aplikasi berbayar atau system app.
3. Jangan menampilkan klaim bypass proteksi.
4. Jangan menyertakan fitur modifikasi APK.

---

## 15. Monetisasi

## 15.1 Free

1. Extract single APK.
2. Extract APKS.
3. Install APK/APKS.
4. Backup library dasar.
5. Share backup.
6. Search app.

## 15.2 Pro

1. Batch extract.
2. Auto backup ketika app update.
3. Version tracking lanjutan.
4. Export app list ke JSON/CSV.
5. Clean old backups.
6. Custom backup folder.
7. No ads.
8. Advanced compatibility check.

---

## 16. Analytics Event

Jika analytics digunakan, event harus anonim dan tidak menyimpan daftar aplikasi personal tanpa izin eksplisit.

## Event MVP

```text
app_opened
app_scan_completed
apk_extract_started
apk_extract_success
apk_extract_failed
apks_extract_started
apks_extract_success
apks_extract_failed
backup_install_started
backup_install_success
backup_install_failed
backup_shared
backup_deleted
filter_used
search_used
```

---

## 17. Success Metrics

## 17.1 Product Metrics

1. Jumlah APK berhasil diextract.
2. Jumlah APKS berhasil diextract.
3. Persentase restore APKS berhasil.
4. Jumlah backup per user.
5. Retention hari ke-7.
6. Conversion free ke pro.

## 17.2 Quality Metrics

1. Extract success rate minimal 95%.
2. APKS validation false positive rendah.
3. Crash-free session minimal 99%.
4. Install APKS success rate tinggi untuk device kompatibel.
5. Waktu scan aplikasi di bawah 5 detik untuk 200 aplikasi.

---

## 18. MVP Milestone

## Phase 1 — Core Extractor

- Scan installed apps.
- Display app list.
- Detect APK vs Split APK.
- Extract APK.
- Extract APKS.
- Basic backup folder.

## Phase 2 — Backup Library

- List hasil backup.
- Share backup.
- Delete backup.
- Backup detail page.
- Validate backup.

## Phase 3 — Restore

- Install APK.
- Install APKS via PackageInstaller Session.
- Install result callback.
- Unknown source permission flow.
- Cleanup temporary files.

## Phase 4 — Polish

- Search and filter.
- Version tracking.
- Batch extract.
- Compatibility warning.
- UI refinement.

---

## 19. Open Questions

1. Apakah app akan didistribusikan di Play Store atau hanya sideload?
2. Apakah versi MVP butuh support `.xapk` dan `.apkm`, atau cukup `.apk` dan `.apks`?
3. Apakah backup folder default berada di Downloads atau app-specific folder?
4. Apakah batch extract masuk fitur free atau pro?
5. Apakah app perlu dark mode dari awal?
6. Apakah system app boleh diextract secara default atau perlu disembunyikan?
7. Apakah app perlu auto-backup saat aplikasi terupdate?
8. Apakah perlu import file `.apks` dari luar Backup Library?

---

## 20. Risiko Produk

| Risiko | Dampak | Mitigasi |
|---|---|---|
| APKS gagal install di device lain | User kecewa | Tambahkan compatibility check |
| Permission package visibility ditolak store | App tidak bisa list semua app | Siapkan justification dan fallback |
| User tidak paham APKS | Confusing UX | Edukasi singkat di UI |
| Storage penuh | Backup gagal | Cek storage sebelum extract |
| File backup corrupt | Restore gagal | Validasi setelah backup |
| Signature mismatch | Install gagal | Tampilkan error jelas |
| App berbayar/protected tidak berjalan | Komplain user | Tambahkan disclaimer |

---

## 21. Definisi MVP Selesai

MVP dianggap selesai jika:

1. User bisa melihat daftar aplikasi terinstall.
2. User bisa extract app single APK menjadi `.apk`.
3. User bisa extract app split APK menjadi `.apks`.
4. User bisa melihat backup di Backup Library.
5. User bisa share file backup.
6. User bisa install ulang `.apk`.
7. User bisa install ulang `.apks` menggunakan installer internal.
8. App bisa memvalidasi backup APKS.
9. App menampilkan error yang jelas saat install/extract gagal.
10. UI cukup rapi untuk digunakan user non-teknis.

---

## 22. Positioning

**Tagline Inggris:**

```text
Backup, extract, and restore Android apps completely.
```

**Tagline Indonesia:**

```text
Backup dan restore aplikasi Android secara lengkap, termasuk Split APK.
```

**Deskripsi Singkat:**

APK Vault adalah aplikasi Android untuk mengekstrak dan mengelola backup aplikasi dalam format APK dan APKS. Dirancang untuk menangani aplikasi modern yang menggunakan split APK, sehingga backup lebih lengkap dan bisa direstore langsung dari aplikasi.

---

## 23. Catatan Penting

Produk ini tidak ditujukan untuk membajak, memodifikasi, atau membypass proteksi aplikasi. Produk hanya membantu user membuat backup lokal dari aplikasi yang sudah terinstall di device mereka. Beberapa aplikasi mungkin tetap tidak bisa berjalan setelah restore karena proteksi lisensi, Play Integrity, dependency tambahan, atau faktor kompatibilitas device.
