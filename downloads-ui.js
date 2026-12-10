/* =========================================
   TVRadioID — Data unduhan (dipakai index.html & download.html)
   Sumber: https://github.com/budijoi/TVRadio/tree/main/Unduh
   ========================================= */
(() => {
  'use strict';

  const API_URL = 'https://api.github.com/repos/budijoi/TVRadio/contents/Unduh';
  const REPO_URL = 'https://github.com/budijoi/TVRadio/tree/main/Unduh';
  const RAW_BASE = 'https://raw.githubusercontent.com/budijoi/TVRadio/main/Unduh/';
  const FILE_RE = /^TVRadioID[-_]?v?(\d+(?:\.\d+)*)\.(apk|dmg|appimage|deb)$/i;
  const PLATFORM = { apk: 'android', dmg: 'macos', appimage: 'linux', deb: 'linux' };
  const LABELS = { android: 'Android', linux: 'Linux', macos: 'macOS' };

  function versionKey(value) {
    return String(value).split('.').map(Number);
  }

  function compareVersion(a, b) {
    const x = versionKey(a), y = versionKey(b);
    for (let i = 0; i < Math.max(x.length, y.length); i++) {
      const d = (x[i] || 0) - (y[i] || 0);
      if (d) return d;
    }
    return 0;
  }

  function sizeLabel(bytes) {
    let n = Number(bytes) || 0;
    if (n < 1024) return `${n} B`;
    n /= 1024;
    if (n < 1024) return `${n.toFixed(0)} KB`;
    n /= 1024;
    return `${n.toFixed(2)} MB`;
  }

  function recompute(data) {
    const files = Array.isArray(data.files) ? data.files : [];
    const latest = {};
    ['android', 'linux', 'macos'].forEach((platform) => {
      const found = files.filter((f) => f.platform === platform);
      if (found.length) latest[platform] = found.reduce((a, b) => (compareVersion(b.version, a.version) > 0 ? b : a));
    });
    data.latest = latest;
    return data;
  }

  function get() {
    const base = window.TVRADIO_DOWNLOADS || { files: [], latest: {}, source: REPO_URL };
    if (!base.files) base.files = [];
    return base;
  }

  function parseGithub(items) {
    const files = [];
    (items || []).forEach((item) => {
      const m = FILE_RE.exec(item.name || '');
      if (!m || item.type !== 'file') return;
      const ext = m[2].toLowerCase();
      const platform = PLATFORM[ext];
      files.push({
        name: item.name,
        version: m[1],
        platform,
        platformLabel: LABELS[platform],
        ext,
        size: Number(item.size) || 0,
        sizeLabel: sizeLabel(item.size),
        url: item.download_url || RAW_BASE + item.name,
        pageUrl: REPO_URL,
        sha256: '',
        channel: 'github',
      });
    });
    return files;
  }

  // Data statis (downloads.js) langsung dipakai; GitHub API hanya menyegarkan.
  async function refresh() {
    const current = get();
    try {
      const res = await fetch(API_URL, {
        headers: { Accept: 'application/vnd.github+json' },
        cache: 'no-store',
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const fresh = parseGithub(await res.json());
      if (fresh.length) {
        const local = current.files.filter((f) => f.channel === 'local' && !fresh.some((g) => g.name === f.name));
        current.files = [...fresh, ...local];
        current.source = REPO_URL;
        current.generatedAt = new Date().toISOString();
        recompute(current);
        window.dispatchEvent(new CustomEvent('tvradio:downloads', { detail: current }));
      }
    } catch (err) {
      console.info('TVRadioID: data unduhan statis dipakai:', err.message);
    }
    return current;
  }

  function byPlatform(platform) {
    return get().files
      .filter((f) => f.platform === platform)
      .sort((a, b) => compareVersion(b.version, a.version) || a.ext.localeCompare(b.ext));
  }

  function latest(platform, ext) {
    const list = byPlatform(platform).filter((f) => !ext || f.ext === ext);
    return list[0] || null;
  }

  window.TVRadioDownloads = {
    API_URL, REPO_URL, get, refresh, recompute,
    byPlatform, latest, sizeLabel, compareVersion,
  };

  // Segarkan sekali saat halaman dibuka (tanpa menghalangi tampilan awal).
  window.addEventListener('DOMContentLoaded', () => { refresh(); });
})();
