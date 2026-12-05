# Membagikan Tenggat ke HP orang lain (tanpa peringatan)

Tidak ada trik kode untuk "menghindari deteksi antivirus", dan memang tidak boleh ada.
Peringatan muncul karena Android belum mengenal siapa pengembangnya. Cara yang benar adalah
membuat aplikasi terpercaya di mata Android:

## 1. Tanda tangani rilis dengan kunci milikmu sendiri
APK "debug" (bawaan tombol Run) paling sering diberi peringatan. Buat kunci sekali saja:

    keytool -genkeypair -v -keystore tenggat-release.jks -alias tenggat -keyalg RSA -keysize 2048 -validity 10000

Simpan file `.jks` dan passwordnya di tempat aman (password manager + cadangan). Kalau hilang, kamu tidak bisa
memperbarui aplikasi yang sudah terpasang. Salin `keystore.properties.example` jadi `keystore.properties`, isi, lalu:

    ./gradlew :composeApp:assembleRelease      # APK  -> composeApp/build/outputs/apk/release/
    ./gradlew :composeApp:bundleRelease        # AAB  -> untuk Google Play

## 2. Daftarkan dirimu sebagai developer terverifikasi (WAJIB di Indonesia)
Sejak 30 September 2026, di Indonesia aplikasi yang terpasang di Android bersertifikat harus terdaftar oleh developer
terverifikasi, termasuk yang dipasang manual (sideload). Aplikasi tak terdaftar hanya bisa dipasang lewat ADB atau
"advanced flow" (menyalakan opsi di Developer options lalu menunggu 24 jam), jadi itulah yang dialami temanmu.
- Daftar di Android Developer Console, lalu daftarkan package `id.tenggat.app` dengan kunci rilismu.
  Ada jalur khusus pelajar/hobi dan akun distribusi terbatas. Cek syarat terbarunya di
  https://developer.android.com/developer-verification
- Kalau lewat Google Play, daftarkan aplikasinya di Play Console (biaya pendaftaran sekali bayar).

## 3. Jalur distribusi yang paling mulus
1. **Google Play (Internal/Closed testing)**: pengguna install dari Play Store, tanpa "sumber tidak dikenal".
   Cocok untuk membagikan ke teman/kelas lewat tautan undangan.
2. **APK langsung** (GitHub Releases / Drive): pengguna harus mengizinkan "Install unknown apps". Sertakan
   `SHA256SUMS.txt` supaya penerima bisa memeriksa file tidak diubah. Workflow `.github/workflows/android-release.yml`
   membangun APK/AAB bertanda tangan + checksum otomatis (isi secrets: KEYSTORE_B64, KS_PASSWORD, KS_ALIAS, KS_KEY_PASSWORD).
3. Jika Play Protect tetap meminta pindai: ketuk "Pindai aplikasi". Itu normal untuk aplikasi baru dari pengembang baru.

## 4. Hal yang sudah dibuat aman di project ini
- Tidak meminta izin INTERNET; data tidak keluar dari HP.
- Izin hanya notifikasi dan pasang ulang alarm setelah restart.
- R8/ProGuard aktif, ikon sendiri, nama paket tetap, versi dinaikkan tiap rilis (`versionCode`).

## iPhone
IPA hanya bisa dibagikan lewat TestFlight/App Store (Apple Developer Program) atau di-install ke perangkat sendiri
lewat Xcode (7 hari dengan Apple ID gratis). Tidak ada instal APK-style di iPhone.
