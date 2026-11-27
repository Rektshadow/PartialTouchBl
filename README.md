# Partial Touch Blocker (Android)

Aplikasi Android untuk memblokir area sentuhan sebagian layar menggunakan `WindowManager` (`SYSTEM_ALERT_WINDOW`).

## Cara Build Menjadi File `.apk`

### Opsi 1: Otomatis via GitHub Actions (Tanpa PC / Android Studio)
1. Buat repositori baru di GitHub (bisa dari browser HP/tablet).
2. Ekstrak file ZIP ini, lalu unggah seluruh isi foldernya ke repositori GitHub tersebut.
3. Buka tab **Actions** di repositori GitHub -> pilih **Build Android Debug APK** -> klik **Run workflow**.
4. Tunggu sekitar 2-3 menit hingga selesai, lalu unduh file **`PartialTouchBlocker-debug-apk`** yang berisi `app-debug.apk` siap pasang.

### Opsi 2: Via Android Studio (PC)
1. Ekstrak ZIP ini dan buka foldernya di **Android Studio**.
2. Tunggu proses Gradle Sync selesai.
3. Pilih menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. File `app-debug.apk` akan muncul di `app/build/outputs/apk/debug/`.
