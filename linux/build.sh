#!/usr/bin/env bash
# Bangun paket .deb TVRadioID (arsip web statis + launcher browser lokal).
# Penggunaan: bash linux/build.sh [versi]
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="${1:-1.9}"
NAME="TVRadioID-${VERSION}.deb"
OUT="${ROOT}/linux/${NAME}"
STAGE="$(mktemp -d)"
trap 'rm -rf "${STAGE}"' EXIT

APP_DIR="${STAGE}/usr/share/tvradioid"
install -d "${APP_DIR}" "${STAGE}/usr/bin" "${STAGE}/DEBIAN" \
  "${STAGE}/usr/share/applications" "${STAGE}/usr/share/pixmaps"

# Aset web yang dibutuhkan aplikasi (tanpa folder android/linux/build).
for file in index.html radio.html tv.html download.html style.css compact.css script.js \
            stations-data.js stations.json hls.min.js QRIS.png \
            downloads.js downloads-ui.js channel-source.js extras.js README.md; do
  if [ -f "${ROOT}/${file}" ]; then
    cp "${ROOT}/${file}" "${APP_DIR}/"
  fi
done
cp "${ROOT}/android/res/mipmap-xxxhdpi/ic_launcher.png" "${STAGE}/usr/share/pixmaps/tvradioid.png"

# Launcher: menyajikan aset lokal lewat HTTP localhost lalu membuka browser default.
cat > "${STAGE}/usr/bin/tvradioid" <<'PY'
#!/usr/bin/env python3
"""Jalankan TVRadioID dari berkas terpasang di /usr/share/tvradioid."""
import functools
import http.server
import threading
import webbrowser

ROOT_DIR = "/usr/share/tvradioid"


class QuietHandler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *_args):
        pass


def main():
    handler = functools.partial(QuietHandler, directory=ROOT_DIR)
    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler)
    port = server.server_address[1]
    url = f"http://127.0.0.1:{port}/index.html"
    print(f"TVRadioID siap: {url}")
    print("Tekan Ctrl+C untuk menghentikan aplikasi.")
    threading.Thread(target=webbrowser.open, args=(url,), daemon=True).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
PY
chmod 755 "${STAGE}/usr/bin/tvradioid"

cat > "${STAGE}/usr/share/applications/tvradioid.desktop" <<'DESKTOP'
[Desktop Entry]
Version=1.0
Type=Application
Name=TVRadioID
GenericName=TV and Radio Streaming
Comment=Streaming TV & Radio dari apahudi untuk negeri
Exec=tvradioid
Icon=tvradioid
Terminal=false
Categories=AudioVideo;Video;Radio;
Keywords=tv;radio;streaming;indonesia;
StartupNotify=true
DESKTOP

INSTALLED_KB="$(du -sk "${STAGE}" | cut -f1)"
cat > "${STAGE}/DEBIAN/control" <<CONTROL
Package: tvradioid
Version: ${VERSION}
Section: multimedia
Priority: optional
Architecture: all
Depends: python3
Installed-Size: ${INSTALLED_KB}
Maintainer: ApahUdi <apahudi@users.noreply.github.com>
Homepage: https://github.com/budijoi/TVRadio
Description: TVRadioID - aplikasi streaming TV & Radio
 Aplikasi TV & radio live dari apahudi untuk negeri. Berjalan lokal di
 browser bawaan melalui server localhost, tanpa perlu koneksi ke toko aplikasi.
CONTROL

cat > "${STAGE}/DEBIAN/postinst" <<'POST'
#!/bin/sh
set -e
if command -v update-desktop-database >/dev/null 2>&1; then
  update-desktop-database -q /usr/share/applications || true
fi
if command -v gtk-update-icon-cache >/dev/null 2>&1; then
  gtk-update-icon-cache -q -t -f /usr/share/icons/hicolor 2>/dev/null || true
fi
exit 0
POST
chmod 755 "${STAGE}/DEBIAN/postinst"

dpkg-deb --build --root-owner-group "${STAGE}" "${OUT}"
echo "Selesai: ${OUT}"

# Perbarui downloads.js agar versi/ukuran .deb tampil di beranda & halaman unduh.
python3 "${ROOT}/update_downloads.py"
