# Smart Inventory

Demo Android lokal untuk gudang rantai dingin. Buka folder yang berisi `settings.gradle.kts` di Android Studio. Gunakan JDK 21 untuk Gradle, Android SDK 36.1 dan varian debug. Kode aplikasi menggunakan Java 11, minSdk 24 dan targetSdk 36. Build release dinonaktifkan selama data simulasi masih digunakan.

## Demo pertama

1. Ketuk **Akun demo** dan pilih **Staf Gudang**, lalu **Masuk**. Email yang tersedia adalah `staf@contoh.com` dan `admin@contoh.com`. Keduanya memakai kata sandi simulasi `demo1234`.
2. Pada instalasi baru, Pantau menampilkan Waspada. Ketuk **Kejadian aktif**, lalu **Saya sudah memeriksa**. Waktu dan petugas tercatat. Kejadian tetap aktif.
3. Ketuk **Catat barang keluar**. Pilih **Sosis Sapi**, isi 3 pak dan periksa ID kejadian pada bagian **Rusak karena suhu**. Simpan setelah jumlah, alasan dan kejadian sudah sesuai. Pilihan ini mensimulasikan keputusan petugas setelah pemeriksaan.
4. Kembali ke Pantau, buka **Stok**. Saldo awal Sosis Sapi 8 pak menjadi 5 pak. Buka **Riwayat > Stok** lalu ketuk transaksi terbaru untuk meninjau kejadian yang sama. Contoh riwayat bawaan juga berisi pengeluaran 3 pak untuk KS-006, jadi perhatikan waktu dan ID terbaru.
5. Buka **Pantau > Simulasi sensor dan koneksi**. Naikkan ke Bahaya lalu Berpotensi rusak. Pilih Normal untuk menutup kejadian. Pilih Waspada lagi untuk membuat ID baru. Data basi, sensor tidak valid, menunggu data dan putus koneksi juga tersedia.
6. Gunakan ikon keluar di halaman Pantau untuk berganti akun. Sebagai Admin, ketuk nama barang di Stok untuk mengubah atau mengarsipkan barang. Kosongkan saldo dahulu sebelum mengarsipkan atau mengubah satuannya. Staf boleh menambah barang. Pengaturan hanya tersedia untuk Admin.

## Perilaku demo

- Stok dan riwayat transaksi disimpan di Room (SQLite) privat aplikasi. Data demo di-seed satu kali saat database masih kosong. Kedua akun demo berbagi data pada satu instalasi. Hapus data aplikasi hanya jika ingin menghapus seluruh hasil demo dan kembali ke data awal.
- Suhu, kejadian, pengaturan dan mode bongkar muat masih berupa simulasi di memori. Pengaturan dan mode bongkar muat dipersistenkan dengan `SharedPreferences`.
- Selama MainActivity aktif, sampel simulasi diperbarui sekitar 30 detik sekali dan umur data dicek setiap detik. Grafik menampilkan satu jam terakhir. Riwayat suhu menyimpan hingga 1.440 pembacaan. Buka ulang tab riwayat untuk melihat sampel berikutnya.
- Durasi tahap dan angka awal mengikuti contoh Figma. Tahap dipilih lewat menu simulasi. Perubahan parameter tidak mengendalikan firmware. Bongkar muat menggunakan waktu berakhir lokal. Notifikasi dipicu selama aplikasi aktif jika diizinkan. Belum ada pengiriman latar belakang melalui FCM.
- Saat simulasi offline, penyimpanan ditolak. Sambungkan kembali dari Pantau sebelum mengisi ulang transaksi. Belum ada antrean sinkronisasi ke server.
- Layar memakai XML, View Binding, Activity, Fragment, FragmentManager/NavHostFragment, dua ViewModel, LiveData, RecyclerView, TabLayout dan ViewPager2. Tidak ada kelas Screen, Use Case, layer domain tambahan atau dependency injection framework.

## Arsitektur dan Struktur Package

Aplikasi memakai MVVM sederhana dengan dua kelompok fitur dan struktur package ringkas di bawah `com.extend.smart_inventory_cold_chain`:

- `model/`: `Product` dan `StockTransaction` (sekaligus Room `@Entity`, `StockTransaction` memakai `ForeignKey` ke `Product` dengan `onDelete = RESTRICT`), `SensorReading`, `TemperatureEvent`, `WarehouseSettings`, `LoadingMode`, `User`, serta aturan validasi `ColdChainRules`.
- `database/`: `AppDatabase` (singleton Room tanpa `allowMainThreadQueries()`), `ProductDao`, `StockTransactionDao` (query LiveData, `@Insert`, `@Update`), `DemoAccounts` dan `DemoDataSeeder` (seed satu kali saat database kosong).
- `repository/`: `StockRepository` (validasi saldo, transaksi atomik `db.runInTransaction`, idempotensi, arsip), `TemperatureRepository` (simulasi sensor/kejadian, pengaturan, bongkar muat, persistensi `SharedPreferences`), dan `AuthRepository` (autentikasi/sesi demo kecil).
- `viewmodel/`: dua ViewModel inti, `StockViewModel` dan `TemperatureViewModel`, ditambah `ActionResult` dan `AppViewModelFactory`. `AppContainer` menjadi manual DI sederhana untuk database, repository dan `ExecutorService`.
- `ui/`: `LoginActivity` (explicit Intent ke `MainActivity`), `MainActivity` (NavHostFragment + bottom bar berbasis peran), 8 Fragment (`Dashboard`, `Stok`, `Edit`, `Transaction`, `Alert`, `History`, `Load`, `Settings`), `ProductAdapter` & `HistoryAdapter` (`ListAdapter` + `DiffUtil`), serta komponen grafik `Trend`.
- `notification/` & `util/`: `AlertNotificationHelper` (notifikasi lokal satu kali per ID kejadian & tahap) dan helper UI `Ui`.

### Alur Data MVVM dan Sumber Kebenaran
- **Alur**: `Activity/Fragment (View Binding)` → `ViewModel (validasi input, ActionResult)` → `Repository (aturan bisnis, transaksi atomik)` → `Room (SQLite)`.
- **Transaksi Stok Atomik**: `StockRepository.submitTransaction(...)` menjalankan cek peran, status offline, kunci idempotensi, keberadaan & status arsip barang, validasi satuan/jumlah, kecukupan saldo, dan kaitan kejadian suhu dalam satu `db.runInTransaction(...)`.
- **Mode Demo vs Firebase**: Pada mode demo lokal, Room adalah satu-satunya sumber kebenaran stok yang dapat ditulis. Saat konfigurasi Firebase (`google-services.json` + schema RTDB tim IoT) tersedia nanti, RTDB menjadi sumber kebenaran suhu/stok bersama dan Room berfungsi sebagai cache baca lokal.

## Tabel Pemetaan Materi Kuliah

| Konsep | Implementasi (Class / File) | Status Aktual | Bukti Verifikasi |
|---|---|---|---|
| Activity & Intent | `LoginActivity`, `MainActivity`, `AlertNotificationHelper` | Digunakan | `assembleDebug` |
| Fragment & Navigation | 8 Fragment + `nav_graph.xml` + NavHostFragment | Digunakan | `assembleDebug` |
| View Binding & RecyclerView | Semua layout XML + `ProductAdapter`, `HistoryAdapter` (`ListAdapter`/`DiffUtil`) | Digunakan | `assembleDebug` |
| OOP | `model/*`, `repository/*`, `AppContainer` | Digunakan | `WarehouseTest` |
| MVVM & LiveData | `StockViewModel`, `TemperatureViewModel`, `ActionResult`, `AppViewModelFactory` | Digunakan | `WarehouseTest`, `assembleDebug` |
| Room, Entity, DAO, CRUD | `AppDatabase`, `Product`/`StockTransaction` (`@Entity`), `ProductDao`, `StockTransactionDao`, `StockRepository` | Digunakan | `compileDebugAndroidTestJavaWithJavac` |
| Asynchronous Programming | `ExecutorService` (`AppContainer`) + LiveData Room tanpa `allowMainThreadQueries()` | Digunakan | `RoomPersistenceTest` (belum dijalankan di perangkat) |
| Local Notification | `AlertNotificationHelper` | Digunakan | `assembleDebug` |
| Firebase Auth & RTDB | Belum dibuat (`google-services.json` & schema RTDB belum tersedia) | Belum digunakan | — |
| REST API / Retrofit / Implicit Intent | — | Tidak relevan dengan kebutuhan fitur saat ini | — |

## Kesesuaian dengan `documentations/update.md`

- Build yang sebelumnya gagal sudah diperbaiki: `HistoryFragment`, `LoadFragment` dan `SettingsFragment` tidak lagi merujuk ke `HistoryViewModel`, `LoadingViewModel`, `SettingsViewModel` atau `DashboardViewModel` yang tidak ada. Riwayat memakai `TemperatureViewModel` (suhu/kejadian) dan `StockViewModel` (stok), sedangkan pengaturan dan bongkar muat memakai `TemperatureViewModel`.
- Dua kelompok fitur memakai dua ViewModel utama dan dua repository fitur (`StockRepository`, `TemperatureRepository`); `AuthRepository` hanya helper autentikasi/sesi demo sesuai izin di `update.md`.
- CRUD stok, pencarian, arsip, transaksi atomik, riwayat, simulasi suhu, konfirmasi kejadian, pengaturan admin, mode bongkar muat dan notifikasi lokal tetap tersedia.
- Room menjadi sumber saldo tunggal pada demo. Data suhu tetap simulasi in-memory karena kontrak Firebase/ESP32 belum tersedia.
- Form transaksi menyimpan pilihan barang, jenis, alasan dan ID kejadian di ViewModel agar tidak hilang saat rotasi. Idempoten key diperbarui saat formulir baru dibuka, sehingga klik ganda tidak menggandakan transaksi.
- Firebase Auth/RTDB, schema produksi, Rules, notifikasi latar belakang (FCM) dan pengujian perangkat belum dikerjakan karena konfigurasi belum tersedia.

## Verifikasi

Jalankan di PowerShell dari root proyek.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
.\gradlew.bat connectedDebugAndroidTest
```

Hasil pada 16 Desember 2026:

- `testDebugUnitTest assembleDebug`: **BUILD SUCCESSFUL**. 5 tes JVM lulus tanpa kegagalan (`ExampleUnitTest` 1, `WarehouseTest` 4).
- `compileDebugAndroidTestJavaWithJavac` dan `assembleDebugAndroidTest`: berhasil (tes instrumented dapat dikompilasi dan dipaketkan).
- `lintDebug`: **BUILD SUCCESSFUL**, 0 error dan 246 peringatan (sebagian besar teks hardcoded, autofill dan ukuran teks kecil).
- `connectedDebugAndroidTest`: **belum dijalankan** karena tidak ada emulator/perangkat yang terhubung (`adb devices` kosong). `RoomPersistenceTest` dan `DemoNavigationTest` belum dieksekusi.

Perintah kedua memerlukan emulator atau perangkat yang terhubung. Lihat [matriks layar](documentations/QA.md) dan [rencana](documentations/plan.md).

## Yang diperlukan untuk integrasi

Konfirmasi layanan database dan contoh payload ESP32 aktual, termasuk path pembacaan, validitas, waktu, ID perangkat, status dan ID kejadian. Cocokkan aplikasi Firebase dengan `com.extend.smart_inventory_cold_chain`. Berkas google-services.json saja belum mengaktifkan Firebase. Auth, adapter RTDB, Rules, transaksi atomik lintas perangkat dan pengujian perangkat masih perlu dikerjakan setelah kontrak data disepakati. Jangan menaruh kunci service account atau sandi perangkat di aplikasi.
