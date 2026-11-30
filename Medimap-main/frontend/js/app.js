/* ============================================================
   MediMap – shared client helpers
   Exposes a single global: window.MM
   ============================================================ */
(function () {
  'use strict';

  // ---------- icons (24×24 stroke icons) ----------
  const P = {
    home: '<path d="M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
    pin: '<path d="M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21z"/><circle cx="12" cy="9.5" r="2.5"/>',
    bell: '<path d="M6 9a6 6 0 0 1 12 0c0 5 2 6.5 2 6.5H4S6 14 6 9z"/><path d="M10 19a2 2 0 0 0 4 0"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 3.6-6 8-6s8 2 8 6"/>',
    logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5M21 12H9"/>',
    pill: '<rect x="2.5" y="8.5" width="19" height="7" rx="3.5" transform="rotate(-45 12 12)"/><path d="m8.5 8.5 7 7"/>',
    shield: '<path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z"/><path d="M9 12h6M12 9v6"/>',
    box: '<path d="M21 8 12 3 3 8v8l9 5 9-5z"/><path d="m3 8 9 5 9-5M12 13v8"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    cart: '<circle cx="9" cy="20" r="1.4"/><circle cx="18" cy="20" r="1.4"/><path d="M2 3h3l2.5 12h11L21 7H6"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.5 3-5.5 6.5-5.5s6.5 2 6.5 5.5"/><circle cx="17" cy="9" r="2.5"/><path d="M17 14.5c2.6 0 4.5 1.6 4.5 4.5"/>',
    store: '<path d="M3 9l1.5-5h15L21 9"/><path d="M3 9a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0"/><path d="M5 12v8h14v-8"/><path d="M10 20v-5h4v5"/>',
    chart: '<path d="M4 20V4M4 20h16"/><path d="m8 15 4-4 3 3 5-6"/>',
    eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
    eyeOff: '<path d="M3 3l18 18"/><path d="M10.6 5.1A9.7 9.7 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3.2 4M6.5 6.6A17 17 0 0 0 2 12s3.5 7 10 7a9.6 9.6 0 0 0 4.2-1"/>',
    mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/>',
    lock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
    check: '<circle cx="12" cy="12" r="9"/><path d="m8 12.5 3 3 5-6"/>',
    tick: '<path d="m5 12.5 4.5 4.5L19 7"/>',
    x: '<path d="M6 6l12 12M18 6 6 18"/>',
    alert: '<path d="M12 3 2 20h20z"/><path d="M12 10v4M12 17v.5"/>',
    megaphone: '<path d="M3 11v3a1 1 0 0 0 1 1h2l5 4V6L6 10H4a1 1 0 0 0-1 1z"/><path d="M15 9a4 4 0 0 1 0 6M18 6.5a8 8 0 0 1 0 11"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    bookmark: '<path d="M6 3h12v18l-6-4-6 4z"/>',
    back: '<path d="M19 12H5M11 6l-6 6 6 6"/>',
    flask: '<path d="M9 3h6M10 3v6l-5.5 9.5A2 2 0 0 0 6.2 21h11.6a2 2 0 0 0 1.7-2.5L14 9V3"/><path d="M7.5 15h9"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8v.5"/>',
    drop: '<path d="M12 3s6 6.5 6 11a6 6 0 0 1-12 0c0-4.5 6-11 6-11z"/>',
    menu: '<path d="M4 6h16M4 12h16M4 18h16"/>',
    chev: '<path d="m9 6 6 6-6 6"/>',
    trash: '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/>',
    edit: '<path d="M4 20h4L19 9l-4-4L4 16z"/>',
    locate: '<circle cx="12" cy="12" r="3"/><circle cx="12" cy="12" r="8"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3"/>',
    list: '<path d="M8 6h13M8 12h13M8 18h13M3.5 6h.01M3.5 12h.01M3.5 18h.01"/>',
    clipboard: '<rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4h6v3H9zM9 12h6M9 16h4"/>',
    save: '<path d="M6 3h12v18l-6-4-6 4z"/><path d="m9.5 10 2 2 3.5-4"/>',
  };
  const icon = (n, cls = '') => `<svg class="${cls}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${P[n] || ''}</svg>`;

  // ---------- tiny utils ----------
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const money = (n) => (n == null ? '--' : '₹ ' + Number(n).toLocaleString('en-IN'));
  const timeAgo = (iso) => {
    const s = Math.max(1, Math.floor((Date.now() - new Date(iso)) / 1000));
    if (s < 60) return 'just now';
    const m = Math.floor(s / 60); if (m < 60) return m + (m === 1 ? ' minute ago' : ' minutes ago');
    const h = Math.floor(m / 60); if (h < 24) return h + (h === 1 ? ' hour ago' : ' hours ago');
    const d = Math.floor(h / 24); return d + (d === 1 ? ' day ago' : ' days ago');
  };

  // ---------- session ----------
  const Session = {
    get token() { return localStorage.getItem('mm_token'); },
    get user() { try { return JSON.parse(localStorage.getItem('mm_user')); } catch { return null; } },
    set(token, user) { localStorage.setItem('mm_token', token); localStorage.setItem('mm_user', JSON.stringify(user)); },
    setUser(user) { localStorage.setItem('mm_user', JSON.stringify(user)); },
    clear() { localStorage.removeItem('mm_token'); localStorage.removeItem('mm_user'); sessionStorage.removeItem('mm_loc'); },
  };
  const HOME = { user: 'dashboard.html', pharmacy: 'pharmacy-dashboard.html', admin: 'admin-dashboard.html' };
  const homeFor = (role) => HOME[role] || 'dashboard.html';

  // ---------- API ----------
  async function api(path, { method = 'GET', body } = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (Session.token) headers.Authorization = 'Bearer ' + Session.token;
    let res;
    try {
      res = await fetch('/api' + path, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined });
    } catch {
      throw new Error('Cannot reach the server. Is the API running?');
    }
    let data = null;
    try { data = await res.json(); } catch { /* empty */ }
    if (res.status === 401 && Session.token) { Session.clear(); location.href = 'login.html?expired=1'; throw new Error('Session expired'); }
    if (!res.ok) throw new Error((data && data.error) || 'Something went wrong (' + res.status + ')');
    return data;
  }

  // ---------- toast ----------
  function toast(msg, type = 'ok') {
    let box = $('.toasts');
    if (!box) { box = document.createElement('div'); box.className = 'toasts'; box.setAttribute('role', 'status'); document.body.appendChild(box); }
    const t = document.createElement('div');
    t.className = 'toast ' + (type === 'error' ? 'error' : '');
    t.innerHTML = `<span style="width:20px;height:20px;flex:none;color:${type === 'error' ? '#ff8a8e' : '#2de2c4'}">${icon(type === 'error' ? 'alert' : 'check')}</span><span>${esc(msg)}</span>`;
    box.appendChild(t);
    setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 320); }, 3200);
  }

  // ---------- modal ----------
  function modal(html) {
    const bg = document.createElement('div');
    bg.className = 'modal-bg';
    bg.innerHTML = `<div class="modal" role="dialog" aria-modal="true">${html}</div>`;
    const close = () => { bg.style.opacity = 0; setTimeout(() => bg.remove(), 180); document.removeEventListener('keydown', onKey); };
    const onKey = (e) => { if (e.key === 'Escape') close(); };
    bg.addEventListener('click', (e) => { if (e.target === bg) close(); });
    document.addEventListener('keydown', onKey);
    document.body.appendChild(bg);
    const first = $('input,select,button', bg); if (first) first.focus();
    return { el: bg.firstElementChild, close };
  }

  // ---------- animations ----------
  function countUp(el, to, { duration = 1100, prefix = '', suffix = '' } = {}) {
    const reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
    to = Number(to) || 0;
    if (reduce || to === 0) { el.textContent = prefix + to.toLocaleString('en-IN') + suffix; return; }
    const t0 = performance.now();
    const tick = (t) => {
      const p = Math.min(1, (t - t0) / duration), e = 1 - Math.pow(1 - p, 3);
      el.textContent = prefix + Math.round(to * e).toLocaleString('en-IN') + suffix;
      if (p < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }
  const animateCounts = (root = document) => $$('[data-count]', root).forEach((el) => countUp(el, el.dataset.count));

  let io;
  function reveal(root = document) {
    const els = $$('.reveal:not(.in)', root);
    if (!('IntersectionObserver' in window)) { els.forEach((e) => e.classList.add('in')); return; }
    io = io || new IntersectionObserver((entries) => entries.forEach((en) => { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); } }), { threshold: 0.12 });
    els.forEach((e) => io.observe(e));
  }

  // ripple on buttons + smooth page leave
  document.addEventListener('click', (e) => {
    const b = e.target.closest('.btn');
    if (b) {
      const r = b.getBoundingClientRect(), d = Math.max(r.width, r.height) / 4, s = document.createElement('span');
      s.className = 'ripple'; s.style.cssText = `width:${d}px;height:${d}px;left:${e.clientX - r.left - d / 2}px;top:${e.clientY - r.top - d / 2}px`;
      b.appendChild(s); setTimeout(() => s.remove(), 650);
    }
    const a = e.target.closest('a[href]');
    if (a && !a.target && !e.metaKey && !e.ctrlKey && !e.shiftKey && a.origin === location.origin && !a.getAttribute('href').startsWith('#') && a.pathname !== location.pathname) {
      e.preventDefault(); document.body.classList.add('leaving'); setTimeout(() => { location.href = a.href; }, 200);
    }
  });

  // ---------- password visibility toggles ----------
  function wirePasswordToggles(root = document) {
    $$('.toggle[data-for]', root).forEach((btn) => {
      btn.innerHTML = icon('eye');
      btn.addEventListener('click', () => {
        const inp = document.getElementById(btn.dataset.for), show = inp.type === 'password';
        inp.type = show ? 'text' : 'password'; btn.innerHTML = icon(show ? 'eyeOff' : 'eye');
        btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
      });
    });
  }

  // ---------- button loading state ----------
  async function withLoading(btn, fn) {
    const html = btn.innerHTML; btn.disabled = true; btn.innerHTML = '<span class="spinner"></span> Please wait…';
    try { return await fn(); } finally { btn.disabled = false; btn.innerHTML = html; }
  }

  // ---------- location (defaults to Bhopal demo location) ----------
  const DEFAULT_LOC = { lat: 23.2599, lng: 77.4126, label: 'Bhopal, MP' };
  const getLoc = () => { try { return JSON.parse(sessionStorage.getItem('mm_loc')) || DEFAULT_LOC; } catch { return DEFAULT_LOC; } };
  const locQS = () => { const l = getLoc(); return `lat=${l.lat}&lng=${l.lng}`; };
  function useMyLocation() {
    return new Promise((resolve, reject) => {
      if (!navigator.geolocation) return reject(new Error('Geolocation is not supported by your browser'));
      navigator.geolocation.getCurrentPosition(
        (p) => { const l = { lat: p.coords.latitude, lng: p.coords.longitude, label: 'Your location' }; sessionStorage.setItem('mm_loc', JSON.stringify(l)); resolve(l); },
        () => reject(new Error('Location permission denied – showing Bhopal demo data')),
        { timeout: 8000 });
    });
  }
  const resetLocation = () => { sessionStorage.removeItem('mm_loc'); return DEFAULT_LOC; };

  // ---------- app shell (sidebar) ----------
  const NAV = {
    user: [
      ['dashboard.html', 'Dashboard', 'home'], ['search.html', 'Search Medicine', 'search'], ['nearby.html', 'Nearby Pharmacies', 'pin'],
      ['notifications.html', 'Notifications', 'bell', 'notif'], ['profile.html', 'My Profile', 'user'],
    ],
    pharmacy: [
      ['pharmacy-dashboard.html#overview', 'Pharmacy Dashboard', 'home'], ['pharmacy-dashboard.html#inventory', 'Inventory', 'box'],
      ['pharmacy-dashboard.html#add', 'Add Medicine', 'plus'], ['pharmacy-dashboard.html#orders', 'Orders', 'cart'],
      ['notifications.html', 'Notifications', 'bell', 'notif'], ['profile.html', 'Profile', 'user'],
    ],
    admin: [
      ['admin-dashboard.html#overview', 'Admin Dashboard', 'home'], ['admin-dashboard.html#users', 'Users', 'users'],
      ['admin-dashboard.html#pharmacies', 'Pharmacies', 'store'], ['admin-dashboard.html#medicines', 'Medicines', 'pill'],
      ['notifications.html', 'Notifications', 'bell', 'notif'], ['admin-dashboard.html#reports', 'Reports', 'chart'],
    ],
  };

  function logout() {
    Session.clear(); document.body.classList.add('leaving'); setTimeout(() => { location.href = 'login.html'; }, 200);
  }

  function renderShell(user, activeHint) {
    const side = $('#sidebar'); if (!side) return;
    const items = NAV[user.role] || NAV.user;
    const file = location.pathname.split('/').pop() || 'index.html';
    const hash = location.hash || '';
    const defaultPanel = items[0][0].split('#')[1];
    const isActive = (href) => {
      const [f, h] = href.split('#');
      if (activeHint) return href === activeHint || f === activeHint;
      if (f !== file) return false;
      return !h || h === (hash.slice(1) || defaultPanel);
    };
    side.innerHTML = `
      <a class="brand" href="${homeFor(user.role)}"><img src="assets/logo.svg" alt="">medi<b>map</b></a>
      <nav class="nav" aria-label="Main">
        ${items.map(([href, label, ic, tag], i) => `<a href="${href}" style="--i:${i}" class="${isActive(href) ? 'active' : ''}">${icon(ic)}<span>${label}</span>${tag === 'notif' ? '<em class="dot" id="notifDot" hidden></em>' : ''}</a>`).join('')}
        <a href="#" id="logoutLink" style="--i:${items.length}">${icon('logout')}<span>Logout</span></a>
      </nav>
      <div class="grow"></div>
      <div class="side-user"><div class="av">${esc((user.name || '?')[0].toUpperCase())}</div><div><b>${esc(user.name)}</b><small>${esc(user.role)}</small></div></div>`;
    $('#logoutLink').addEventListener('click', (e) => { e.preventDefault(); logout(); });

    // keep highlight in sync for hash-routed panels
    addEventListener('hashchange', () => {
      $$('.nav a', side).forEach((a) => {
        const href = a.getAttribute('href'); if (!href || href === '#') return;
        a.classList.toggle('active', isActive(href));
      });
      side.classList.remove('open');
    });

    // mobile top bar
    if (!$('.mobile-bar')) {
      const bar = document.createElement('div'); bar.className = 'mobile-bar';
      bar.innerHTML = `<a class="brand" href="${homeFor(user.role)}"><img src="assets/logo.svg" alt="">medi<b>map</b></a><button aria-label="Open menu">${icon('menu')}</button>`;
      document.querySelector('.shell').before(bar);
      $('button', bar).addEventListener('click', () => side.classList.toggle('open'));
      document.addEventListener('click', (e) => { if (side.classList.contains('open') && !side.contains(e.target) && !bar.contains(e.target)) side.classList.remove('open'); });
    }

    // unread badge (non-blocking)
    api('/notifications').then(({ items }) => {
      const n = items.filter((x) => !x.read).length, dot = $('#notifDot');
      if (dot && n) { dot.textContent = n; dot.hidden = false; }
    }).catch(() => {});
  }

  /** Guard + shell. roles: allowed roles (omit = any logged-in role). */
  function init({ roles, active } = {}) {
    const user = Session.user;
    if (!Session.token || !user) { location.replace('login.html?next=' + encodeURIComponent(location.pathname.split('/').pop() + location.hash)); return null; }
    if (roles && !roles.includes(user.role)) { location.replace(homeFor(user.role)); return null; }
    renderShell(user, active);
    reveal();
    return user;
  }

  /** Hash-routed panels: <section class="panel" data-panel="name"> */
  function panels(defaultName, onShow) {
    const show = () => {
      const name = location.hash.slice(1) || defaultName;
      const target = $(`.panel[data-panel="${name}"]`) ? name : defaultName;
      $$('.panel').forEach((p) => p.classList.toggle('on', p.dataset.panel === target));
      if (onShow) onShow(target);
      scrollTo({ top: 0 });
    };
    addEventListener('hashchange', show); show();
  }

  window.MM = { icon, $, $$, esc, money, timeAgo, Session, api, toast, modal, countUp, animateCounts, reveal, wirePasswordToggles, withLoading, init, panels, homeFor, logout, getLoc, locQS, useMyLocation, resetLocation, DEFAULT_LOC };
  document.addEventListener('DOMContentLoaded', () => { reveal(); wirePasswordToggles(); });
})();
