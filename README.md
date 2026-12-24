# HardiskQuu (Android Kotlin · Android 10+)

Package: `com.zulhanpedia.hardiskquu`  
Repository: `https://github.com/ZulhanPedia/HardiskQuu`

## Fitur Utama
- **Multi-Sheet per Hardisk**: Setiap hardisk mempunyai tab halaman terpisah di aplikasi dan di Google Sheets.
- **Scan Screenshot dengan Gemini AI**: Kirim screenshot isi hardisk & foto fisik hardisk untuk membaca semua nama folder otomatis.
- **Baca Folder Langsung (SAF / OTG)**: Pilih folder dari penyimpanan / USB OTG di Android 10+ untuk mencatat daftar folder langsung.
- **Pencarian Cepat**: Cari folder lintas seluruh hardisk secara instan.
- **Ikon Adaptive Modern**: Semua ukuran mipmap (`mdpi` s/d `xxxhdpi`) + adaptive icon sudah terpasang.

## Cara Build di Termux & GitHub Actions
1. Letakkan `HardiskQuu-Android-Kotlin.zip` di folder `Downloads`.
2. Jalankan perintah di Termux:
```bash
cd ~/HardiskQuu && \git pull --rebase origin main && \unzip -o ~/storage/downloads/HardiskQuu-Android-Kotlin.zip -d ~/ && \git add . && \git commit -m "Update: proyek Android Kotlin HardiskQuu (UI modern, Gemini AI, Google Sheets & ikon adaptive)" && \git push origin main
```
3. Tambahkan secret `GEMINI_API_KEY` di **GitHub Repo > Settings > Secrets and variables > Actions**.
4. Buka tab **Actions > Build HardiskQuu APK**, lalu unduh artifact `HardiskQuu-debug-apk`.

## Menghubungkan Google Sheets
Salin isi file `apps-script/Code.gs` ke **Google Sheets > Ekstensi > Apps Script**, deploy sebagai **Web App** (Akses: *Anyone*), lalu tempel URL-nya di menu **Pengaturan**.
