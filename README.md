# ExtBrowser (Android + GeckoView + GitHub Actions)

Browser Android berbasis **Mozilla GeckoView (128 ESR)** yang mendukung pemasangan ekstensi Firefox (`.xpi`) dan dibangun otomatis menjadi `.apk` menggunakan **GitHub Actions** — tanpa perlu memasang Android Studio.

## Cara Build APK di GitHub Actions

1. Ekstrak file ZIP ini di komputer/HP Anda.
2. Buat repository baru di GitHub (mis. `extbrowser-android`).
3. Upload seluruh isi folder `ExtBrowser/` (termasuk folder `.github/workflows/build.yml`!).
   - Jika upload lewat browser GitHub, pastikan file `.github/workflows/build.yml` ikut masuk (GitHub web upload kadang melewatkan folder diawali titik): klik **Add file → Create new file**, ketik `.github/workflows/build.yml`, lalu tempel isinya.
   - Jika pakai Git CLI:
     ```bash
     cd ExtBrowser
     git init
     git add .
     git commit -m "Initial ExtBrowser GeckoView project"
     git branch -M main
     git remote add origin https://github.com/USERNAME/extbrowser-android.git
     git push -u origin main
     ```
4. Buka tab **Actions** di repository GitHub Anda.
5. Workflow **Build Android APK** akan berjalan otomatis (atau klik **Run workflow** secara manual).
6. Setelah selesai (centang hijau), buka run tersebut → bagian **Artifacts** → unduh **`ExtBrowser-APKs`**.
7. Ekstrak file artifact tersebut:
   - Gunakan `app-arm64-v8a-debug.apk` untuk hampir semua HP Android modern (64-bit).
   - Gunakan `app-armeabi-v7a-debug.apk` untuk perangkat Android 32-bit lama.

## Fitur Saat Ini

- Engine rendering **Mozilla GeckoView 128 ESR** (versi patch terbaru diambil otomatis dari Maven Mozilla saat build).
- Pemasangan ekstensi Firefox **`.xpi`** dari **file lokal** maupun **URL langsung**.
- Dialog konfirmasi izin pemasangan, daftar ekstensi terpasang, aktifkan/nonaktifkan, buka halaman opsi ekstensi (`optionsPageUrl`), dan hapus ekstensi.
- Multi-tab dasar, address bar (URL & pencarian Google), progress bar, tombol Back/Forward/Reload/Stop/Home.
- Mode Desktop/Mobile toggle dan akses cepat ke `addons.mozilla.org` serta `about:config`.

## Catatan

- APK yang dihasilkan adalah **debug APK** yang otomatis ditandatangani dengan debug keystore bawaan Android sehingga bisa langsung dipasang (aktifkan izin *Install unknown apps*).
- Ekstensi `.xpi` yang membutuhkan UI popup *toolbar* penuh (`browserAction` popup) memerlukan implementasi `WebExtension.ActionDelegate` tambahan jika ingin ditampilkan langsung sebagai popup.
