#!/usr/bin/env python3
"""Generate downloads.js dari folder GitHub TVRadio/Unduh + build Linux lokal.

Sumber data: https://github.com/budijoi/TVRadio/tree/main/Unduh
File yang dikenali: TVRadioID-<versi>.apk | .dmg | .appimage | .deb

Penggunaan:
    python3 update_downloads.py            # ambil data terbaru dari GitHub
    python3 update_downloads.py --offline  # pakai data lama + file .deb lokal saja
"""

import argparse
import hashlib
import json
import re
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent
API_URL = "https://api.github.com/repos/budijoi/TVRadio/contents/Unduh"
RAW_BASE = "https://raw.githubusercontent.com/budijoi/TVRadio/main/Unduh/"
REPO_URL = "https://github.com/budijoi/TVRadio/tree/main/Unduh"

FILE_RE = re.compile(r"^TVRadioID[-_]?v?(\d+(?:\.\d+)*)\.(apk|dmg|appimage|deb)$", re.I)
PLATFORM = {"apk": "android", "dmg": "macos", "appimage": "linux", "deb": "linux"}
LABELS = {"android": "Android", "linux": "Linux", "macos": "macOS"}


def version_key(value):
    return tuple(int(part) for part in str(value).split("."))


def human_size(num):
    size = float(num)
    for unit in ("B", "KB", "MB", "GB"):
        if size < 1024 or unit == "GB":
            return f"{size:.0f} B" if unit == "B" else f"{size:.2f} {unit}"
        size /= 1024


def sha256_file(path):
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def fetch_github():
    req = urllib.request.Request(
        API_URL,
        headers={
            "Accept": "application/vnd.github+json",
            "User-Agent": "TVRadioID-download-index",
        },
    )
    with urllib.request.urlopen(req, timeout=25) as response:
        return json.load(response)


def parse_github(payload):
    entries, checksums = [], {}
    for item in payload or []:
        name = item.get("name", "")
        if name.lower() == "sha256sums":
            try:
                with urllib.request.urlopen(item["download_url"], timeout=25) as response:
                    text = response.read().decode("utf-8", "replace")
                for line in text.splitlines():
                    parts = line.split()
                    if len(parts) >= 2:
                        checksums[parts[1]] = parts[0]
            except Exception as exc:  # checksum opsional
                print(f"peringatan: gagal memuat SHA256SUMS: {exc}")
            continue

        match = FILE_RE.match(name)
        if not match or item.get("type") != "file":
            continue
        ext = match.group(2).lower()
        entries.append(
            {
                "name": name,
                "version": match.group(1),
                "platform": PLATFORM[ext],
                "platformLabel": LABELS[PLATFORM[ext]],
                "ext": ext,
                "size": int(item.get("size") or 0),
                "sizeLabel": human_size(item.get("size") or 0),
                "url": RAW_BASE + name,
                "pageUrl": REPO_URL,
                "sha256": checksums.get(name, ""),
                "channel": "github",
            }
        )
    return entries


def parse_local_files():
    """Baca artefak hasil build lokal (APK/DEB/DMG) sebagai sumber unduhan."""
    entries = []
    patterns = [
        (ROOT.glob("android/*.apk"), "apk"),
        (ROOT.glob("linux/*.deb"), "deb"),
        (ROOT.glob("macos/*.dmg"), "dmg"),
        (ROOT.glob("*.apk"), "apk"),
        (ROOT.glob("*.deb"), "deb"),
        (ROOT.glob("*.dmg"), "dmg"),
    ]
    page_url = {
        "apk": "README.md#android-apk-tvradioid",
        "deb": "linux/README.md",
        "dmg": "macos/README.md",
    }
    seen = set()
    for candidates, ext in patterns:
        for path in sorted(candidates):
            if path in seen:
                continue
            seen.add(path)
            match = FILE_RE.match(path.name)
            if not match or match.group(2).lower() != ext:
                continue
            size = path.stat().st_size
            platform = PLATFORM[ext]
            entries.append(
                {
                    "name": path.name,
                    "version": match.group(1),
                    "platform": platform,
                    "platformLabel": LABELS[platform],
                    "ext": ext,
                    "size": size,
                    "sizeLabel": human_size(size),
                    "url": path.relative_to(ROOT).as_posix(),
                    "pageUrl": page_url[ext],
                    "sha256": sha256_file(path),
                    "channel": "local",
                }
            )
    return entries


def read_previous():
    path = ROOT / "downloads.js"
    if not path.exists():
        return []
    text = path.read_text(encoding="utf-8")
    match = re.search(r"window\.TVRADIO_DOWNLOADS\s*=\s*(\{.*\})\s*;", text, re.S)
    if not match:
        return []
    try:
        return json.loads(match.group(1)).get("files", [])
    except Exception:
        return []


def build_dataset(offline=False):
    files = []
    if not offline:
        try:
            files = parse_github(fetch_github())
            print(f"github: {len(files)} file ditemukan")
        except Exception as exc:
            print(f"peringatan: gagal menghubungi GitHub ({exc}); memakai data sebelumnya")

    if not files:
        files = [f for f in read_previous() if f.get("channel") == "github"]

    # Artefak hasil build lokal melengkapi (bukan menimpa) rilis GitHub.
    names = {f["name"] for f in files}
    local = [f for f in parse_local_files() if f["name"] not in names]
    files = [f for f in files if f.get("channel") != "local"] + local
    files.sort(key=lambda f: (f["platform"], version_key(f["version"]), f["ext"]), reverse=True)

    latest = {}
    for platform in ("android", "linux", "macos"):
        candidates = [f for f in files if f["platform"] == platform]
        if candidates:
            latest[platform] = max(candidates, key=lambda f: version_key(f["version"]))

    return {
        "generatedAt": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "source": REPO_URL,
        "latest": latest,
        "files": files,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--offline", action="store_true", help="jangan hubungi GitHub")
    args = parser.parse_args()

    dataset = build_dataset(args.offline)
    output = ROOT / "downloads.js"
    payload = json.dumps(dataset, ensure_ascii=False, indent=2)
    output.write_text(
        "/* Data unduhan — dihasilkan oleh update_downloads.py, jangan edit manual. */\n"
        f"window.TVRADIO_DOWNLOADS = {payload};\n",
        encoding="utf-8",
    )
    print(f"ditulis {output.name}: {len(dataset['files'])} file")
    for platform, item in dataset["latest"].items():
        print(f"  {platform:8} {item['name']} — {item['sizeLabel']}")


if __name__ == "__main__":
    main()
