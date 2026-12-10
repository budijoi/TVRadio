# TVRadioID untuk macOS

Paket `.dmg` berisi `TVRadioID.app` (Web View sederhana yang membuka aset web statis dari dalam bundel). Tidak ada rilis Windows: paket yang tersedia hanya **Android**, **Linux**, dan **macOS**.

## Build

```bash
bash macos/build.sh 1.9          # hasil: macos/TVRadioID-1.9.dmg
```

Versi dan build number bisa diubah lewat argumen:

```bash
bash macos/build.sh 1.9 10
```

Skrip membutuhkan:

- `mkfs.hfsplus` dari paket `hfsprogs`
- `dmg` dan `hdutil` dari [`libdmg-hfsplus`](https://github.com/planetbeing/libdmg-hfsplus)

Letakkan `dmg` dan `hdutil` di `~/.local/bin`, atau tentukan eksplisit:

```bash
DMG_TOOL=/path/ke/dmg HDUTIL_TOOL=/path/ke/hdutil bash macos/build.sh 1.9
```

Skrip otomatis menyalin `index.html`, `tv.html`, `radio.html`, `download.html`, `style.css`, `compact.css`, `script.js`, data stasiun, dan aset pendukung ke `Contents/Resources/www/`, lalu memperbarui `downloads.js`.

## Memasang

1. Buka `TVRadioID-1.9.dmg`.
2. Pindahkan `TVRadioID.app` ke folder `Applications`.
3. Jika macOS memblokir aplikasi: **System Settings → Privacy & Security → Open Anyway**.

Aplikasi belum ditandatangani dengan sertifikat Developer ID Apple, jadi Gatekeeper perlu diizinkan secara manual pada beberapa sistem.

## Tampilan

Semua halaman memakai design system responsif yang sama dengan web (`style.css`): mobile-first, container maks 1120px, bottom navbar di mobile, dan mode terang/gelap.
