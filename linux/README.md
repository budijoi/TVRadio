# TVRadioID untuk Linux (.deb)

Paket `.deb` ini membungkus seluruh situs TVRadioID (HTML/CSS/JS + data stasiun)
dan menjalankannya lewat server `localhost` di browser bawaan. Tidak bergantung
pada Play Store / App Store.

## Bangun paket

```bash
cd /home/apahudi/Documents/Projects/tvradio
bash linux/build.sh          # default versi 1.9
bash linux/build.sh 1.9      # versi lain
```

Hasil: `linux/TVRadioID-<versi>.deb`. Skrip juga memperbarui `downloads.js`
supaya versi dan ukuran paket muncul di `index.html` dan `download.html`.

## Install

```bash
sudo apt install ./linux/TVRadioID-1.9.deb
```

Atau:

```bash
sudo dpkg -i linux/TVRadioID-1.9.deb
sudo apt -f install          # jika ada dependensi yang belum terpenuhi
```

## Menjalankan

- Cari **TVRadioID** di menu aplikasi, atau jalankan `tvradioid` di terminal.
- Aplikasi membuka browser default di `http://127.0.0.1:<port>/index.html`.
- Tekan `Ctrl+C` di terminal untuk menghentikan server lokal.

## Isi paket

| Lokasi | Isi |
| --- | --- |
| `/usr/share/tvradioid` | Aset web statis (index, radio, tv, download, data stasiun, pemantau sumber kanal) |
| `/usr/bin/tvradioid` | Launcher Python (server HTTP localhost + browser) |
| `/usr/share/applications/tvradioid.desktop` | Entry menu aplikasi |
| `/usr/share/pixmaps/tvradioid.png` | Ikon aplikasi |

Dependensi: `python3` (standar di sebagian besar distribusi Debian/Ubuntu).
Arsitektur: `all` (netral, karena isinya berkas web).

## Catatan rilis

- Format lain seperti `.AppImage` dapat ditambahkan kemudian; skrip pembaca
  unduhan sudah mengenali `*.appimage` bila file tersebut diunggah ke
  `https://github.com/budijoi/TVRadio/tree/main/Unduh`.
- Setelah mengunggah `.deb`/`.appimage` ke folder GitHub `Unduh`, jalankan
  `python3 update_downloads.py` agar tautan di situs mengarah ke repositori.
