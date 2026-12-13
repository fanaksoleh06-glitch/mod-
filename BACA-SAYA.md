# iCraft 1.0.0 - Minecraft Java 26.2 (Fabric)

Ini kode sumber mod. File .jar perlu dibuat (build) sekali dulu.

## Cara 1: lewat GitHub (gratis, tanpa memasang apa pun)
1. Ekstrak zip ini.
2. Buat akun di github.com, lalu buat repository baru.
3. Pilih "uploading an existing file", seret SEMUA isi folder icraft, lalu Commit.
4. Folder .github sering tersembunyi dan tidak ikut. Kalau tidak ada di repository:
   Add file > Create new file, beri nama  .github/workflows/build.yml
   lalu tempel isi file salinan-build.yml.txt, dan Commit.
5. Buka tab Actions, tunggu sampai centang hijau (beberapa menit).
6. Klik hasilnya, unduh "icraft-jar" di bagian Artifacts, lalu ekstrak.
   Pakai file icraft-1.0.0.jar (bukan yang berakhiran -sources).

Kalau tanda silang merah: buka langkah yang gagal, salin pesan error-nya,
kirim ke saya supaya diperbaiki.

## Cara 2: di PC sendiri
Pasang JDK 25 dan Gradle 9.5.1, buka terminal di folder ini, ketik: gradle build
Hasilnya ada di build/libs/

## Memasang
Taruh icraft-1.0.0.jar dan Fabric API (untuk 26.2) di folder .minecraft/mods

## Menambah lagu
Taruh di folder .minecraft/icraft (dibuat otomatis saat game pertama dibuka):

    Judul Lagu.mp3
    Judul Lagu.lrc    <- lirik, nama harus sama persis

Format MP3 dan WAV didukung. File .lrc bisa dibuat di Notepad (simpan UTF-8):

    [00:12.50]Baris pertama
    [00:17.00]Baris kedua

Kalau lirik terlambat, tambahkan baris [offset:500] (milidetik; angka positif
membuat lirik muncul lebih cepat). Untuk mencoba, salin isi folder contoh-lagu.

## Tombol (bisa diubah di Options > Controls)
    K   buka menu iCraft
    \   putar / jeda
    ]   lagu berikutnya
    [   lagu sebelumnya

Volume diatur dari menu iCraft. Musik bawaan Minecraft berhenti selama lagu diputar.
