# Auto Klik Deteksi Gambar (Android)

Aplikasi Android untuk memilih satu gambar referensi, memindai layar perangkat, dan mengetuk titik tengah saat gambar cocok ditemukan.

## Fitur
- Pilih gambar target dari galeri.
- Pemindaian layar melalui izin MediaProjection Android.
- Ambang kemiripan yang dapat diatur.
- Jeda pemindaian 300 sampai 10.000 ms.
- Ketuk otomatis melalui layanan Aksesibilitas Android.
- Tombol mulai dan hentikan.

## Cara menggunakan
1. Buka proyek ini di Android Studio dengan JDK 17.
2. Jalankan aplikasi pada perangkat Android.
3. Pilih gambar target yang ingin dicari.
4. Aktifkan layanan Aksesibilitas bernama Auto Klik Deteksi Gambar.
5. Kembali ke aplikasi dan tekan MULAI PEMINDAIAN.
6. Setujui dialog izin berbagi/rekam layar Android.
7. Tekan HENTIKAN PEMINDAIAN untuk berhenti.

## Mengunduh APK
GitHub Actions membangun APK setiap ada push ke branch main. Buka tab Actions, pilih workflow Build Android APK, lalu unduh artifact AutoKlikDeteksiGambar-debug setelah proses selesai.

## Catatan
- Android meminta persetujuan tangkapan layar setiap sesi.
- Izin Aksesibilitas diperlukan untuk mengirim gesture ketuk.
- Mesin pencocokan awal menggunakan sampling warna RGB pada ukuran target asli. Perubahan skala, rotasi, animasi, atau tampilan yang berubah dapat menurunkan akurasi.
- Uji pada layar non-kritis terlebih dahulu. Kecocokan visual yang keliru dapat menyebabkan ketukan pada tombol yang salah.
- Pemrosesan gambar berlangsung lokal pada perangkat; aplikasi tidak mengunggah tangkapan layar.

Gunakan hanya pada aplikasi dan perangkat yang Anda berhak otomasi.
