# KALKULATOR ANDROID

## 1. IDENTITAS PROYEK

Nama proyek: Kalkulator Android

Jenis proyek: Android Application

Bahasa dan teknologi: Kotlin, Android SDK, Gradle.

Repository ini merupakan proyek aplikasi Kalkulator yang sebelumnya memiliki fitur Catatan.

**PENTING:** Jangan menganggap aplikasi ini sebagai proyek Catatan biasa. Nama aplikasi, identitas, dan hasil build harus menggunakan nama Kalkulator.

## 2. ATURAN WAJIB VERSI DAN PENAMAAN

Aturan ini WAJIB diikuti oleh setiap AI atau developer yang mengerjakan proyek ini.

Setiap versi harus menggunakan format:

- Nama aplikasi Android: `Kalkulator [VERSI]`
- Nama file APK: `kalkulator-[VERSI].apk`
- Nama GitHub Artifact: `kalkulator-[VERSI]`
- Nama ZIP proyek: `kalkulator-[VERSI].zip`

Contoh:

| Versi | Nama aplikasi | APK | ZIP |
|---|---|---|---|
| 4.3 | Kalkulator 4.3 | kalkulator-4.3.apk | kalkulator-4.3.zip |
| 4.4 | Kalkulator 4.4 | kalkulator-4.4.apk | kalkulator-4.4.zip |
| 4.5 | Kalkulator 4.5 | kalkulator-4.5.apk | kalkulator-4.5.zip |
| 4.6 | Kalkulator 4.6 | kalkulator-4.6.apk | kalkulator-4.6.zip |
| 4.7 | Kalkulator 4.7 | kalkulator-4.7.apk | kalkulator-4.7.zip |
| 4.8 | Kalkulator 4.8 | kalkulator-4.8.apk | kalkulator-4.8.zip |
| 4.9 | Kalkulator 4.9 | kalkulator-4.9.apk | kalkulator-4.9.zip |
| 5.0 | Kalkulator 5.0 | kalkulator-5.0.apk | kalkulator-5.0.zip |

Setiap revisi yang menghasilkan versi baru WAJIB memperbarui:

1. `versionName`
2. `versionCode`
3. `app_name` di strings.xml
4. Nama APK di GitHub Actions
5. Nama GitHub Artifact
6. Dokumentasi README.md
7. CHANGELOG.md

Jangan meninggalkan nomor versi lama pada konfigurasi atau nama file hasil build.

Nama APK dan Artifact harus dibuat otomatis berdasarkan `versionName`, bukan ditulis manual setiap kali revisi.

## 3. FITUR APLIKASI YANG SUDAH ADA

Fitur berikut merupakan bagian dari aplikasi dan harus dipertahankan.

### Kalkulator
- Mesin kalkulator yang sudah ada.
- Keypad dengan susunan 5 kolom × 4 baris (baris 4: 0 | % | . | Left | Right).
- Angka 0–9 dan titik desimal (tombol 00 diganti tombol % pada versi 4.6).
- Operator dan tombol fungsi, termasuk persen (%).
- Backspace, Enter (simbol ✔), Left Arrow, dan Right Arrow.

### Catatan
- Editor catatan yang sudah ada.
- Penyimpanan konten catatan.
- Widget dan layout yang sudah ada.

### Kalkulator melayang (Float, sejak 5.0)
- Tombol kecil "Float" di kanan atas widget (`float_btn`, bisa disembunyikan dari Pengaturan lewat `showFloatBtn`) dan tombol "Nyalakan kalkulator melayang" di Pengaturan menyalakan kalkulator yang melayang di atas semua aplikasi. Widget homescreen tidak pernah dipindah atau diubah ukurannya; yang melayang adalah jendela overlay terpisah.
- Komponen: `FloatLauncherActivity` (tanpa tampilan, dipakai tombol widget), `FloatService` (foreground service dengan notifikasi tetap berisi tombol Tutup, tipe `specialUse` untuk Android 14+, memasang overlay `TYPE_APPLICATION_OVERLAY`), `FloatView` (tampilan catatan, Total, dan keypad yang dibuat dengan view biasa, bukan RemoteViews).
- Jendela hanya seukuran kalkulator (`FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCH_MODAL`), sehingga sentuhan di luarnya diteruskan ke aplikasi di bawah (mis. kamera). Bagian yang tertutup kalkulator tidak bisa disentuh.
- Memakai `Editor`, `Calc`, `LineCache`, `SepStyle`, dan `Store` yang sama dengan widget; catatan dan seluruh pengaturan tampilan (warna, ukuran, pemisah ribuan, koma desimal) otomatis sama. `CatatanWidget.quickUpdate` dan `updateAll` memanggil `FloatService.refreshIfRunning()` supaya keduanya selalu sinkron.
- Ukuran awal diambil dari ukuran widget (`AppWidgetManager.getAppWidgetOptions`), disimpan sebagai `floatBaseW`/`floatBaseH` (dp), lalu diskalakan dengan `floatScale` (40%–300%). Posisi disimpan di `floatX`/`floatY`. Semuanya terpisah dari widget. Tombol "Samakan ukuran dengan widget dan atur ulang posisi Float" di Pengaturan menghapus nilai itu.
- Pegangan di tepi atas: geser untuk memindahkan, tombol ✕ untuk menutup. Tekan lama pegangan masuk mode atur: bingkai tipis dan pegangan sudut kanan bawah untuk mengubah ukuran secara proporsional (seluruh kalkulator diskalakan), tombol ✓ atau ketuk di luar bingkai untuk selesai.
- Butuh izin "Tampil di atas aplikasi lain" (`SYSTEM_ALERT_WINDOW`); kalau belum ada, tombol Float membuka layar izinnya. Tidak memakai kamera dan tidak butuh izin kamera.
- Tile Quick Settings belum dibuat.

### Pengaturan Tampilan
- Slider ukuran angka 12sp–200sp.
- Slider ukuran operator/fungsi 12sp–200sp.
- HSV Color Wheel.
- Pengaturan brightness.
- Input kode HEX dengan validasi.
- Warna tombol per kelompok (bukan per tombol): satu warna untuk semua angka (`numKeyColor`) dan satu warna untuk semua operator/fungsi (`funcKeyColor`).
- Warna teks catatan dan warna operator pada catatan tetap terpisah dari warna tombol.
- Sakelar "Tampilkan Total" (default mati, `showTotal`).
- Bagian warna tombol numpad (color wheel dan kelompoknya) berupa dropdown yang bisa dibuka/ditutup (awal tertutup).
- Slider transparansi latar tombol angka dan fungsi (`leftBgTransp`, `rightBgTransp`) serta transparansi teks tombol angka dan fungsi (`numKeyTransp`, `funcKeyTransp`); 0% = pekat, 100% = tembus penuh.
- Sakelar pemisah ribuan (`thousandSep`, default mati): spasi tak-putus (U+00A0) per tiga digit pada bagian bilangan bulat 4 digit ke atas, dan titik desimal ditampilkan sebagai koma, di tiga tempat: angka yang diketik di catatan (10 000,5), hasil di kanan, dan Total. Bagian setelah koma tidak diberi pemisah. Hanya tampilan: teks catatan yang tersimpan (titik desimal tetap `.`) dan yang dihitung tidak berubah. Saat sakelar menyala, label tombol desimal di keypad juga tampil `,` (tombol tetap memasukkan `.`).
- Slider jarak spasi ribuan (`sepSpacing`, 25%–500%, bawaan 100% = lebar spasi normal, memakai `ScaleXSpan`) dan slider ukuran koma desimal (`dotScale`, 100%–300%, bawaan 100%, memakai `RelativeSizeSpan`), serta warna koma desimal (`dotColor`, bawaan biru muda), berada di dropdown "Jarak ribuan, ukuran dan warna koma desimal" (awal tertutup). Semuanya berlaku hanya saat sakelar pemisah ribuan menyala. Pratinjau di Pengaturan ikut menampilkan contoh angka 1 234 567,5 saat sakelar menyala. Warna pemisah ribuan lama (`sepColor`) dihapus karena spasi tidak terlihat.
- Baris yang berakhir operator (mis. "100+100+") tetap menampilkan hasil sebelum operator (200), dan ikut dihitung di Total.
- Empat slot warna yang dapat digunakan kembali.
- Slider ukuran huruf catatan, slider tinggi kotak tombol, dan sakelar tampilkan/sembunyikan keypad (di Pengaturan; baris kontrol di widget sudah dihapus).
- Pengaturan tampilan tersimpan secara permanen.

## 4. ATURAN PENYIMPANAN DATA

SharedPreferences:

- `CalcPrefs`: penyimpanan pengaturan tampilan.
- `catatan_prefs`: penyimpanan konten catatan.

Pengaturan tampilan lama dimigrasikan dari `catatan_prefs` ke `CalcPrefs` pada peluncuran pertama sesuai implementasi versi 4.3.

JANGAN:
- Menghapus penyimpanan catatan.
- Mengganti nama SharedPreferences tanpa alasan teknis dan persetujuan.
- Menghapus mekanisme migrasi data.
- Mengubah format penyimpanan yang dapat menyebabkan data pengguna hilang.

## 5. ATURAN WAJIB SAAT MELAKUKAN REVISI

Prinsip utama: MODIFY, DON'T REBUILD.

Artinya, lakukan perubahan sekecil mungkin sesuai permintaan pengguna.

1. Periksa source code sebelum melakukan perubahan.
2. Pahami struktur dan fungsi yang sudah ada.
3. Jangan menulis ulang seluruh aplikasi hanya untuk menambahkan satu fitur.
4. Jangan menghapus fitur yang sudah berjalan.
5. Jangan mengubah desain atau layout yang tidak diminta.
6. Jangan mengganti teknologi atau arsitektur tanpa persetujuan.
7. Pertahankan kompatibilitas dengan fitur sebelumnya.
8. Jika terdapat bug, jelaskan penyebab dan dampaknya.
9. Jangan mengarang hasil pengujian atau menyatakan build berhasil jika belum diuji.

Jika perubahan berpotensi merusak fitur lama, jelaskan terlebih dahulu sebelum melanjutkan.

## 6. ATURAN KOMPATIBILITAS

Setiap versi baru harus mempertahankan fitur versi sebelumnya kecuali pengguna secara eksplisit meminta penghapusan atau penggantian.

Prioritas:
- Kalkulator tetap berfungsi.
- Catatan tetap tersimpan.
- Widget tetap berfungsi.
- Pengaturan tampilan tetap tersimpan.
- Pengaturan warna dan ukuran tidak kembali ke default setelah aplikasi ditutup.
- Data versi sebelumnya tidak hilang saat pembaruan.

## 7. ATURAN BUILD GITHUB

Build dilakukan menggunakan GitHub Actions.

Workflow utama berada di:

`.github/workflows/build.yml`

Proses build harus:
1. Mengambil source code terbaru.
2. Menggunakan Java 17.
3. Menggunakan Gradle 8.10.2 sesuai workflow saat ini.
4. Menjalankan `gradle assembleDebug`.
5. Mengambil `versionName` dari `app/build.gradle.kts`.
6. Menghasilkan APK dengan nama `kalkulator-[VERSI].apk`.
7. Mengunggah APK sebagai GitHub Artifact dengan nama `kalkulator-[VERSI]`.

Jangan mengubah workflow yang sudah berfungsi tanpa alasan.

## 8. ATURAN PENYERAHAN HASIL KEPADA PENGGUNA

Setiap kali pengguna meminta revisi dan meminta hasil siap upload ke GitHub:

WAJIB menyerahkan satu ZIP proyek lengkap.

Nama ZIP harus mengikuti versi aplikasi.

Isi ZIP harus:
- Source code lengkap.
- Folder app.
- Folder konfigurasi Gradle.
- Folder `.github/workflows`.
- README.md.
- CHANGELOG.md.
- Semua resource dan konfigurasi yang diperlukan untuk build.

Jangan hanya menyerahkan potongan kode jika pengguna meminta proyek lengkap.

Sebelum menyerahkan ZIP:
- Periksa integritas ZIP.
- Periksa konsistensi nomor versi.
- Periksa nama aplikasi.
- Periksa nama APK dan workflow.
- Pastikan tidak ada file penting yang tertinggal.

APK tidak boleh diklaim sudah berhasil dikompilasi jika belum benar-benar diuji.

## 9. PROSEDUR UNTUK AI BERIKUTNYA

Ketika menerima proyek ini:

1. Baca README.md terlebih dahulu.
2. Baca CHANGELOG.md untuk memahami riwayat revisi.
3. Periksa source code aktual, jangan hanya mengandalkan dokumentasi.
4. Identifikasi versi terakhir.
5. Pahami permintaan pengguna.
6. Lakukan perubahan sekecil mungkin.
7. Perbarui versi dan dokumentasi jika memang membuat rilis baru.
8. Periksa seluruh fungsi yang terdampak.
9. Serahkan ZIP lengkap jika diminta.

**Instruksi terpenting:**

Pengguna menginginkan revisi yang praktis, bukan pembangunan ulang aplikasi setiap kali ada perubahan kecil.

Jangan meminta pengguna mengulangi aturan yang sudah tertulis di README.md.

Jika ada informasi yang belum diketahui, periksa source code terlebih dahulu. Jangan menebak atau mengarang.

---

## DOKUMEN VERSI

Versi terakhir yang tercatat dalam CHANGELOG.md: 5.0.

Selalu periksa versi aktual pada `app/build.gradle.kts` sebelum memulai pekerjaan baru.