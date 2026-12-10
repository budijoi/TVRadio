/* =========================================
   TVRadioID —Tick donatur & notifikasi admin (dipakai semua halaman)
   ========================================= */
(() => {
  'use strict';

  const NOTICE_KEY = 'tvradio_admin_notice';
  const SEEN_KEY = 'tvradio_notice_seen';

  // Data dummy donatur untuk teks berjalan.
  const DONORS = [
    ['Budi Santoso', 'Rp 10.000'],
    ['Siti Rahma', 'Rp 25.000'],
    ['Andi Wijaya', 'Rp 50.000'],
    ['Dewi Lestari', 'Rp 15.000'],
    ['Rizky Pratama', 'Rp 20.000'],
    ['Maya Sari', 'Rp 30.000'],
    ['Agus Setiawan', 'Rp 10.000'],
    ['Nur Aini', 'Rp 75.000'],
    ['Fajar Ramadhan', 'Rp 12.000'],
    ['Lina Marlina', 'Rp 40.000'],
    ['Hendra Gunawan', 'Rp 100.000'],
    ['Putri Amelia', 'Rp 18.000'],
  ];

  function escapeHtml(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }

  function ensureStyles() {
    if (document.getElementById('tvradio-extras-style')) return;
    const style = document.createElement('style');
    style.id = 'tvradio-extras-style';
    style.textContent = `
      .donor-ticker{width:100%;overflow:hidden;background:var(--bg,rgba(15,23,42,.55));
        border-top:1px solid var(--line-soft,rgba(255,255,255,.08));border-bottom:1px solid var(--line-soft,rgba(255,255,255,.08));
        padding:.35rem 0;font-size:.7rem;line-height:1.4;color:var(--text-dim,rgba(226,232,240,.75))}
      .donor-track{display:flex;width:max-content;animation:tvradio-donor-scroll 70s linear infinite}
      .donor-track:hover{animation-play-state:paused}
      .donor-group{display:inline-flex;flex:none;align-items:center;gap:1.8rem;padding-right:1.8rem}
      .donor-item{display:inline-flex;align-items:center;gap:.35rem;white-space:nowrap}
      .donor-item .heart{color:var(--accent,#ea580c)}
      .donor-item b{color:var(--accent,#ea580c);font-weight:700}
      @keyframes tvradio-donor-scroll{from{transform:translateX(0)}to{transform:translateX(-50%)}}
      .notice-popup{position:fixed;right:1rem;bottom:1rem;z-index:1300;
        width:min(360px,calc(100vw - 2rem));padding:1rem 1.1rem;border-radius:var(--radius,16px);
        background:var(--card,rgba(15,23,42,.96));color:var(--text,#f1f5f9);
        border:1px solid var(--line,rgba(255,255,255,.16));box-shadow:var(--shadow,0 18px 50px rgba(0,0,0,.45));
        font-size:.88rem;line-height:1.5}
      .notice-popup[hidden]{display:none}
      .notice-head{display:flex;align-items:center;justify-content:space-between;gap:.75rem;margin-bottom:.4rem}
      .notice-head strong{font-size:.9rem;color:var(--accent,#ea580c);font-family:var(--font-display,inherit)}
      .notice-close{background:none;border:1px solid var(--line-soft,rgba(255,255,255,.18));color:var(--text,#f1f5f9);
        min-width:44px;min-height:44px;border-radius:12px;cursor:pointer;font-size:.8rem;line-height:1}
      .notice-text{margin:0;white-space:pre-wrap;overflow-wrap:anywhere}
      .notice-time{display:block;margin-top:.5rem;font-size:.7rem;opacity:.6}
    `;
    document.head.appendChild(style);
  }

  function initTicker() {
    if (document.getElementById('donor-ticker')) return;
    const footer = document.querySelector('footer') || document.querySelector('.footer');
    if (!footer || !footer.parentNode) return;
    ensureStyles();

    const wrap = document.createElement('div');
    wrap.id = 'donor-ticker';
    wrap.className = 'donor-ticker';
    wrap.setAttribute('aria-label', 'Donatur TVRadioID');

    const track = document.createElement('div');
    track.className = 'donor-track';
    const group = document.createElement('span');
    group.className = 'donor-group';
    group.innerHTML = DONORS.map(([name, amount]) =>
      `<span class="donor-item"><span class="heart">❤️</span>${escapeHtml(name)} <b>${escapeHtml(amount)}</b></span>`
    ).join('');
    track.appendChild(group);
    track.appendChild(group.cloneNode(true));
    wrap.appendChild(track);
    footer.parentNode.insertBefore(wrap, footer);
  }

  function noticeId(n) {
    return String((n && (n.id || n.at)) || '');
  }

  function ensureNotice() {
    let el = document.getElementById('admin-notice');
    if (el) return el;
    ensureStyles();
    el = document.createElement('div');
    el.id = 'admin-notice';
    el.className = 'notice-popup';
    el.setAttribute('role', 'status');
    el.hidden = true;
    el.innerHTML = `
      <div class="notice-head">
        <strong>📢 Kabar dari Admin</strong>
        <button type="button" class="notice-close" aria-label="Tutup notifikasi">✕</button>
      </div>
      <p class="notice-text"></p>
      <span class="notice-time"></span>
    `;
    el.querySelector('.notice-close').addEventListener('click', () => {
      el.hidden = true;
      try { sessionStorage.setItem(SEEN_KEY, noticeId(window.TVRadioExtrasCurrentNotice)); } catch { /* ignore */ }
    });
    document.body.appendChild(el);
    return el;
  }

  let currentNotice = null;

  function showNotice(n) {
    if (!n || !n.text) return;
    currentNotice = n;
    window.TVRadioExtrasCurrentNotice = n;
    const el = ensureNotice();
    el.querySelector('.notice-text').textContent = String(n.text);
    const time = el.querySelector('.notice-time');
    if (n.at) {
      try { time.textContent = 'Diterbitkan: ' + new Date(n.at).toLocaleString('id-ID'); }
      catch { time.textContent = ''; }
    } else {
      time.textContent = '';
    }
    el.hidden = false;
    try { sessionStorage.setItem(SEEN_KEY, noticeId(n)); } catch { /* ignore */ }
  }

  function checkNotice() {
    let n = null;
    try { n = JSON.parse(localStorage.getItem(NOTICE_KEY) || 'null'); } catch { return; }
    if (!n || !n.text) return;
    const id = noticeId(n);
    let seen = '';
    try { seen = sessionStorage.getItem(SEEN_KEY) || ''; } catch { /* ignore */ }
    if (seen !== id) showNotice(n);
  }

  function publishNotice(text) {
    const clean = String(text || '').trim();
    if (!clean) return null;
    const n = { id: String(Date.now()), text: clean, at: Date.now() };
    try { localStorage.setItem(NOTICE_KEY, JSON.stringify(n)); } catch { /* ignore */ }
    showNotice(n);
    return n;
  }

  function clearNotice() {
    try { localStorage.removeItem(NOTICE_KEY); } catch { /* ignore */ }
    try { sessionStorage.removeItem(SEEN_KEY); } catch { /* ignore */ }
    const el = document.getElementById('admin-notice');
    if (el) el.hidden = true;
  }

  window.addEventListener('storage', (e) => {
    if (e && e.key === NOTICE_KEY) checkNotice();
  });

  function init() {
    initTicker();
    checkNotice();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();

  window.TVRadioExtras = { showNotice, checkNotice, publishNotice, clearNotice };
})();
