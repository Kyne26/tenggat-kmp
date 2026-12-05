# Jalan cepat (Windows, tanpa Android Studio untuk ngoding)
1. Pasang Android Studio sekali (untuk SDK + emulator), buat emulator, nyalakan.
2. Ekstrak zip ini, buka foldernya di VS Code.
3. Tekan Ctrl+Shift+B (task "Run di emulator" sudah ada di `.vscode/tasks.json`). Build pertama 5-15 menit.
Folder ini sudah lengkap dengan Gradle wrapper; tidak perlu wizard. Bagian "Cara paling aman" di bawah hanya untuk iOS/Mac.

# Tenggat — versi Kotlin Multiplatform (Android + iPhone)

Satu basis kode Kotlin + Compose Multiplatform. Semua layar (Beranda, Kalender, Tambah, Pengaturan),
parser pesan, dan penyimpanan ada di `composeApp/src/commonMain`. Hanya notifikasi/berbagi file
yang ditulis terpisah per platform (`androidMain`, `iosMain`).

## Cara paling aman (disarankan)

1. Buka https://kmp.jetbrains.com → pilih **Android + iOS**, centang **Share UI (Compose Multiplatform)**.
   Project name `Tenggat`, package `id.tenggat.app`. Unduh dan buka di Android Studio.
   (Wizard selalu memakai versi Kotlin/Compose/AGP terbaru yang saling cocok, plus Gradle wrapper
   dan proyek Xcode `iosApp`.)
2. Hapus file contoh bawaan wizard di `composeApp/src` (App.kt, Greeting.kt, Platform*.kt,
   MainActivity.kt, MainViewController.kt, dan `composeResources` bila ada).
3. Salin isi folder `composeApp/src` dari zip ini ke project wizard (gabungkan, timpa).
   Pastikan `AndroidManifest.xml` di `androidMain` memakai versi dari zip ini
   (ada izin notifikasi, receiver, ikon, dan `android:name=".TenggatApp"`). Salin juga `androidMain/res` dan
   `composeApp/proguard-rules.pro`; set `minSdk = 26` dan blok `signingConfigs`/`buildTypes` dari `build.gradle.kts` zip ini.
4. Di `composeApp/build.gradle.kts` pastikan ada dependensi berikut (lihat file di zip):
   - `commonMain`: `compose.material3`, `kotlinx-serialization-json`, `com.russhwolf:multiplatform-settings-no-arg`
   - `androidMain`: `androidx.activity:activity-compose`, `androidx.core:core-ktx`
   - plugin `org.jetbrains.kotlin.plugin.serialization`
5. Di Xcode (`iosApp/iosApp.xcodeproj`) pakai `iOSApp.swift` dan `ContentView.swift` dari folder `iosApp` zip ini
   bila beda dengan bawaan wizard.

## Menjalankan
- Android: pilih konfigurasi `composeApp`, tekan Run (emulator atau HP dengan USB debugging).
- iPhone: butuh Mac + Xcode. Jalankan dari Android Studio (konfigurasi `iosApp`) atau buka proyek Xcode.
  Tes di iPhone sendiri cukup dengan Apple ID gratis (berlaku 7 hari). TestFlight/App Store butuh Apple Developer Program.

## Yang tidak lagi dipakai
`sw.js`, `manifest.webmanifest`, `offline.html`, Tailwind, `package.json`, folder `worker/` (Cloudflare),
`config.js`, `push.js`. Pengingat sekarang dijadwalkan lokal oleh sistem (AlarmManager / notifikasi lokal iOS),
jadi tidak perlu server push.

## Catatan perilaku
- Data tetap di perangkat. Format JSON sama dengan versi web: cadangan lama bisa diimpor (Pengaturan → Impor → tempel isinya).
- Android memakai alarm tidak-eksak (`setAndAllowWhileIdle`): bisa meleset beberapa menit saat hemat daya.
- iOS menampilkan notifikasi hanya saat aplikasi di latar belakang (tes: kirim lalu tutup aplikasi 3 detik).
- iOS membatasi 64 notifikasi terjadwal; aplikasi menjadwalkan 60 pengingat terdekat.
- Ikon Android sudah ada (vektor adaptif dari logo Tenggat). Ikon iOS: isi `Assets.xcassets` dengan `icon-512.png`.
- Tombol Back Android: dari tab mana pun kembali ke Beranda dulu, baru keluar.
- Rilis, penandatanganan, dan verifikasi developer: lihat `RELEASE.md`.
