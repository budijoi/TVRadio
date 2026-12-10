#!/usr/bin/env bash
# Bangun DMG TVRadioID untuk macOS dari bundel app + aset web statis.
# Penggunaan: bash macos/build.sh [versi] [build-number]
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="${1:-1.9}"
BUILD="${2:-10}"
NAME="TVRadioID-${VERSION}.dmg"
OUT="${ROOT}/macos/${NAME}"
STAGE="$(mktemp -d)"
HFS="$(mktemp /tmp/tvradioid-hfs-XXXXXX.img)"
trap 'rm -rf "${STAGE}"; rm -f "${HFS}"' EXIT

find_tool() {
  local supplied="$1" fallback="$2" candidate
  if [ -n "${supplied}" ] && [ -x "${supplied}" ]; then
    printf '%s\n' "${supplied}"
    return 0
  fi
  for candidate in "${fallback}" "$(command -v "$(basename "${fallback}")" 2>/dev/null || true)"; do
    if [ -n "${candidate}" ] && [ -x "${candidate}" ]; then
      printf '%s\n' "${candidate}"
      return 0
    fi
  done
  return 1
}

DMG_TOOL="$(find_tool "${DMG_TOOL:-}" "$HOME/.local/bin/dmg" || true)"
HDUTIL_TOOL="$(find_tool "${HDUTIL_TOOL:-}" "$HOME/.local/bin/hdutil" || true)"
MKFS_TOOL="$(command -v mkfs.hfsplus || true)"

if [ -z "${DMG_TOOL}" ] || [ -z "${HDUTIL_TOOL}" ] || [ -z "${MKFS_TOOL}" ]; then
  echo "Butuh dmg, hdutil (libdmg-hfsplus), dan mkfs.hfsplus (hfsprogs)." >&2
  echo "DMG_TOOL=/path/dmg HDUTIL_TOOL=/path/hdutil bash macos/build.sh ${VERSION}" >&2
  exit 1
fi

echo "==> Menyiapkan TVRadioID.app"
APP="${STAGE}/TVRadioID.app"
cp -a "${ROOT}/macos/template/TVRadioID.app" "${APP}"
WWW="${APP}/Contents/Resources/www"
for file in index.html radio.html tv.html download.html style.css compact.css script.js \
            stations-data.js stations.json hls.min.js QRIS.png extras.js \
            channel-source.js downloads.js downloads-ui.js; do
  cp "${ROOT}/${file}" "${WWW}/${file}"
done
chmod 755 "${APP}/Contents/MacOS/tvradioid"

python3 - "${APP}/Contents/Info.plist" "${VERSION}" "${BUILD}" <<'PY'
import re
import sys
path, version, build = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path, encoding="utf-8").read()
text = re.sub(
    r"(<key>CFBundleShortVersionString</key>\s*<string>).*?(</string>)",
    lambda m: m.group(1) + version + m.group(2),
    text,
)
text = re.sub(
    r"(<key>CFBundleVersion</key>\s*<string>).*?(</string>)",
    lambda m: m.group(1) + build + m.group(2),
    text,
)
open(path, "w", encoding="utf-8").write(text)
PY

echo "==> Membuat image HFS+"
SIZE_MB=$(( $(du -sm "${STAGE}" | cut -f1) + 16 ))
if [ "${SIZE_MB}" -lt 32 ]; then SIZE_MB=32; fi
truncate -s "${SIZE_MB}M" "${HFS}"
"${MKFS_TOOL}" -v "TVRadioID ${VERSION}" "${HFS}" >/dev/null
"${HDUTIL_TOOL}" "${HFS}" addall "${STAGE}" / >/dev/null

echo "==> Mengubah ke DMG"
"${DMG_TOOL}" build "${HFS}" "${OUT}" > "${STAGE}/dmg.log" 2>&1 || {
  tail -40 "${STAGE}/dmg.log" >&2
  exit 1
}

echo "==> Memperbarui indeks unduhan"
python3 "${ROOT}/update_downloads.py" --offline

ls -lh "${OUT}"
echo "Selesai: ${OUT}"
