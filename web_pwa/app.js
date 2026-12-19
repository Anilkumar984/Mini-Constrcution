// Mini Construction Zone — Companion Web PWA (shares the exact same Supabase DB as Android APK)

const LS_CFG = 'mcz_supabase_cfg';
const LS_AUTH = 'mcz_auth_session';
const LS_THEME = 'mcz_theme_prefs';
const LS_GROUP = 'mcz_active_group';

const PALETTES = [
  { id: 'AMBER', label: 'Amber', color: '#FFB703' },
  { id: 'OCEAN', label: 'Ocean', color: '#1E88E5' },
  { id: 'EMERALD', label: 'Emerald', color: '#159E6E' },
  { id: 'SUNSET', label: 'Sunset', color: '#EA580C' }
];

const VEHICLE_SVG = {
  excavator: `<svg viewBox="0 0 24 24" fill="none"><path d="M2 18c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2s-.9 2-2 2H4c-1.1 0-2-.9-2-2z" fill="#FFD54F"/><path d="M4 11h6l2 5H3z" fill="#FFA000"/><path d="M5 12h3.5l1 3h-5z" fill="#37474F"/><path d="M10 12l5-7 4 4" stroke="#FFA000" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/><path d="M18 9l3 2c.5.5.5 1.5 0 2l-2 1-2-3z" fill="#37474F"/></svg>`,
  dumper: `<svg viewBox="0 0 24 24" fill="none"><circle cx="6" cy="16.5" r="2.5" fill="#263238"/><circle cx="18" cy="16.5" r="2.5" fill="#263238"/><path d="M15 9h4l2 3v4h-6z" fill="#FFA000"/><path d="M16 10h2.5l1.3 2H16z" fill="#ECEFF1"/><path d="M2 8h11l1 7H3z" fill="#FFD54F"/><path d="M5 8v7M9 8v7" stroke="#FFA000" stroke-width="1"/></svg>`,
  crane: `<svg viewBox="0 0 24 24" fill="none"><path d="M3 18h18l-2-2H5z" fill="#FFA000"/><path d="M8 16V4M4 4h16" stroke="#FFA000" stroke-width="2"/><path d="M18 5v7" stroke="#37474F" stroke-width="1.5"/><path d="M17 12h2v2c0 1-1 1-1.5 0" fill="#37474F"/></svg>`,
  bulldozer: `<svg viewBox="0 0 24 24" fill="none"><path d="M2 11h2l1 8H1.5c-.3-2-.3-6 .5-8z" fill="#37474F"/><path d="M6 16h13c1.1 0 2 .9 2 2s-.9 2-2 2H6c-1.1 0-2-.9-2-2s.9-2 2-2z" fill="#263238"/><path d="M11 9h7l1 6H7v-2h3z" fill="#FFA000"/><path d="M12 10h5l.5 3h-6z" fill="#ECEFF1"/></svg>`
};

function vehicleSvg(category = '') {
  const c = category.toLowerCase();
  if (c.includes('dump') || c.includes('tipper') || c.includes('truck')) return VEHICLE_SVG.dumper;
  if (c.includes('crane')) return VEHICLE_SVG.crane;
  if (c.includes('bull') || c.includes('dozer')) return VEHICLE_SVG.bulldozer;
  return VEHICLE_SVG.excavator;
}

const state = {
  cfg: loadJson(LS_CFG, null),
  auth: loadJson(LS_AUTH, null),
  theme: loadJson(LS_THEME, { palette: 'AMBER', mode: 'LIGHT' }),
  tab: 'home',
  groups: [],
  groupId: localStorage.getItem(LS_GROUP) || '',
  toys: [],
  sessions: [],
  payments: [],
  expenses: [],
  alertedKeys: new Set(),
  modal: null
};

function loadJson(key, fallback) {
  try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; }
}
function saveJson(key, val) { localStorage.setItem(key, JSON.stringify(val)); }

function applyTheme() {
  document.documentElement.dataset.palette = state.theme.palette || 'AMBER';
  document.documentElement.dataset.mode = state.theme.mode || 'LIGHT';
}

function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (k === 'class') node.className = v;
    else if (k === 'text') node.textContent = v;
    else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2).toLowerCase(), v);
    else if (v !== false && v != null) node.setAttribute(k, v === true ? '' : v);
  }
  for (const ch of [].concat(children)) {
    if (ch == null) continue;
    node.appendChild(typeof ch === 'string' ? document.createTextNode(ch) : ch);
  }
  return node;
}

function svgBadge(category) {
  const wrap = document.createElement('div');
  wrap.className = 'veh-badge';
  wrap.innerHTML = vehicleSvg(category);
  return wrap;
}

let toastTimer;
function toast(msg) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.classList.remove('hidden');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.add('hidden'), 3200);
}

function playBeep() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    [880, 1175].forEach((freq, i) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.value = freq;
      osc.connect(gain);
      gain.connect(ctx.destination);
      const t0 = ctx.currentTime + i * 0.22;
      gain.gain.setValueAtTime(0.25, t0);
      gain.gain.exponentialRampToValueAtTime(0.001, t0 + 0.18);
      osc.start(t0);
      osc.stop(t0 + 0.2);
    });
  } catch { /* audio blocked until user gesture */ }
}

function fmtInr(n) {
  const v = Number(n || 0);
  return '₹' + (Math.abs(v % 1) < 0.005 ? Math.round(v).toString() : v.toFixed(2));
}

function elapsedSec(s) {
  if (!s || !s.started_at) return 0;
  const start = Date.parse(s.started_at);
  const end = s.status === 'PAUSED' && s.paused_at ? Date.parse(s.paused_at)
    : (s.ended_at ? Date.parse(s.ended_at) : Date.now());
  return Math.max(0, Math.floor((end - start) / 1000) - Number(s.total_paused_seconds || 0));
}

function fmtClock(sec) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  const h = Math.floor(m / 60);
  if (h > 0) return `${h}:${String(m % 60).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

function calcBill(s) {
  const sec = elapsedSec(s);
  const rate = Number(s.snap_rental_rate || 0);
  const minCharge = Number(s.snap_minimum_charge || 0);
  const inc = Number(s.snap_increment_minutes || 10);
  const grace = Number(s.snap_grace_minutes || 0);
  const method = s.snap_pricing_method || 'PER_10_MIN';
  let billMins = Math.ceil(sec / 60);
  let subtotal = 0;

  if (method === 'FIXED_PACKAGE') {
    subtotal = rate;
  } else if (s.snap_rounding_mode === 'EXACT') {
    subtotal = (sec / 60 / inc) * rate;
  } else {
    const effSec = Math.max(0, sec - grace * 60);
    const units = Math.max(1, Math.ceil(effSec / (inc * 60)));
    billMins = units * inc;
    subtotal = units * rate;
  }
  subtotal = Math.max(subtotal, minCharge);
  const disc = Number(s.discount_amount || 0);
  const adj = Number(s.adjustment_amount || 0);
  const total = Math.max(0, Math.round((subtotal - disc + adj) * 100) / 100);
  const netPaid = Math.max(0, Number(s.paid_amount || 0) - Number(s.refunded_amount || 0));
  return { sec, billMins, subtotal, total, netPaid, balance: Math.max(0, total - netPaid) };
}

function estimateToy(toy, mins) {
  const rate = Number(toy.rental_rate || 0);
  const minC = Number(toy.minimum_charge || 0);
  const inc = Number(toy.billing_increment_minutes || 10);
  if (toy.pricing_method === 'FIXED_PACKAGE') return Math.max(rate, minC);
  const units = Math.max(1, Math.ceil(mins / inc));
  return Math.max(units * rate, minC);
}

async function sbFetch(path, { method = 'GET', body, token } = {}) {
  const headers = {
    apikey: state.cfg.anonKey,
    'Content-Type': 'application/json'
  };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${state.cfg.url.replace(/\/$/, '')}${path}`, {
    method, headers, body: body ? JSON.stringify(body) : undefined
  });
  const text = await res.text();
  let json = null;
  try { json = text ? JSON.parse(text) : null; } catch { json = null; }
  if (!res.ok) throw new Error(json?.msg || json?.message || json?.error_description || text || `HTTP ${res.status}`);
  return json;
}

async function rpc(name, payload) {
  return sbFetch(`/rest/v1/rpc/${name}`, { method: 'POST', body: payload, token: state.auth.access_token });
}

async function loadData() {
  if (!state.auth || !state.cfg) return;
  try {
    const members = await sbFetch(`/rest/v1/group_members?select=group_id,role,groups(id,name)&is_active=eq.true`, { token: state.auth.access_token });
    state.groups = (members || []).map((m) => ({ id: m.group_id, role: m.role, name: m.groups?.name || 'Mini Construction Zone' }));
    if (!state.groups.some((g) => g.id === state.groupId)) {
      state.groupId = state.groups[0]?.id || '';
      localStorage.setItem(LS_GROUP, state.groupId);
    }
    if (!state.groupId) { render(); return; }
    const [toys, sessions, payments, expenses] = await Promise.all([
      sbFetch(`/rest/v1/toys?group_id=eq.${state.groupId}&is_archived=eq.false&order=toy_code.asc`, { token: state.auth.access_token }),
      sbFetch(`/rest/v1/sessions?group_id=eq.${state.groupId}&order=started_at.desc&limit=150`, { token: state.auth.access_token }),
      sbFetch(`/rest/v1/payments?group_id=eq.${state.groupId}&order=paid_at.desc&limit=200`, { token: state.auth.access_token }),
      sbFetch(`/rest/v1/expenses?group_id=eq.${state.groupId}&order=created_at.desc&limit=100`, { token: state.auth.access_token })
    ]);
    state.toys = toys || [];
    state.sessions = sessions || [];
    state.payments = payments || [];
    state.expenses = expenses || [];
    render();
  } catch (err) {
    toast(err.message);
  }
}

function renderSetup() {
  const app = document.getElementById('app');
  app.innerHTML = '';
  document.getElementById('bottom-nav').classList.add('hidden');
  const urlIn = el('input', { placeholder: 'https://your-project.supabase.co', value: state.cfg?.url || '' });
  const keyIn = el('input', { placeholder: 'sb_publishable_... or anon key', value: state.cfg?.anonKey || '' });
  app.appendChild(el('div', { class: 'card hero' }, [
    el('div', { class: 'hero-label', text: 'COMPANION WEB PWA' }),
    el('div', { class: 'hero-value', text: 'Mini Construction Zone' }),
    el('p', { text: 'Connect to the same Supabase database as your Android app so iPhones, iPads, and laptops stay synced live.' })
  ]));
  app.appendChild(el('div', { class: 'card' }, [
    el('label', { text: 'Supabase Project URL' }), urlIn,
    el('label', { text: 'Supabase Publishable / Anon Key' }), keyIn,
    el('div', { class: 'notice', text: 'Stored only on this device browser. Never hardcoded in source code.' }),
    el('button', {
      class: 'btn block', text: 'Save & Continue',
      onClick: () => {
        if (!urlIn.value.trim() || !keyIn.value.trim()) return toast('Enter both URL and Key.');
        state.cfg = { url: urlIn.value.trim(), anonKey: keyIn.value.trim() };
        saveJson(LS_CFG, state.cfg);
        render();
      }
    })
  ]));
}

function renderAuth() {
  const app = document.getElementById('app');
  app.innerHTML = '';
  document.getElementById('bottom-nav').classList.add('hidden');
  const emailIn = el('input', { type: 'email', placeholder: 'you@example.com' });
  const passIn = el('input', { type: 'password', placeholder: 'Password' });
  app.appendChild(el('div', { class: 'card hero' }, [
    el('div', { class: 'hero-label', text: 'SHARED SUPABASE CLOUD' }),
    el('div', { class: 'hero-value', text: 'Sign In' }),
    el('p', { text: 'Use the exact same account you use in the Android APK.' })
  ]));
  app.appendChild(el('div', { class: 'card' }, [
    el('label', { text: 'Email' }), emailIn,
    el('label', { text: 'Password' }), passIn,
    el('button', {
      class: 'btn block', style: 'margin-top:14px', text: 'Sign In',
      onClick: async () => {
        try {
          const auth = await sbFetch('/auth/v1/token?grant_type=password', {
            method: 'POST', body: { email: emailIn.value.trim(), password: passIn.value }
          });
          state.auth = auth;
          saveJson(LS_AUTH, auth);
          toast('Signed in!');
          await loadData();
        } catch (e) { toast(e.message); }
      }
    }),
    el('button', {
      class: 'btn outline block', style: 'margin-top:8px', text: 'Change Supabase URL / Key',
      onClick: () => { state.cfg = null; localStorage.removeItem(LS_CFG); render(); }
    })
  ]));
}

function openStartModal(toy) {
  let mins = 15;
  let openPlay = false;
  let advChoice = 0; // 0=full, 1=none, 2=custom
  let method = 'CASH';
  const customIn = el('input', { type: 'number', placeholder: 'Enter advance ₹' });
  const custIn = el('input', { placeholder: 'Walk-in Customer (optional)' });

  function draw() {
    const est = estimateToy(toy, openPlay ? 15 : mins);
    const root = document.getElementById('modal-root');
    root.innerHTML = '';
    const durRow = el('div', { class: 'chip-row' }, [
      ...[15, 30, 45, 60].map((m) => el('button', {
        class: `chip ${!openPlay && mins === m ? 'selected' : ''}`,
        text: m === 15 ? '15m (Min)' : `${m}m`,
        onClick: () => { openPlay = false; mins = m; draw(); }
      })),
      el('button', { class: `chip ${openPlay ? 'selected' : ''}`, text: 'Open Play', onClick: () => { openPlay = true; draw(); } })
    ]);
    const advRow = el('div', { class: 'chip-row' }, [
      el('button', { class: `chip ${advChoice === 0 ? 'selected' : ''}`, text: `Full Advance (${fmtInr(est)})`, onClick: () => { advChoice = 0; draw(); } }),
      el('button', { class: `chip ${advChoice === 1 ? 'selected' : ''}`, text: 'No Advance (₹0)', onClick: () => { advChoice = 1; draw(); } }),
      el('button', { class: `chip ${advChoice === 2 ? 'selected' : ''}`, text: 'Custom', onClick: () => { advChoice = 2; draw(); } })
    ]);
    const modeRow = advChoice !== 1 ? el('div', { class: 'chip-row' }, ['CASH', 'UPI', 'OTHER'].map((pm) =>
      el('button', { class: `chip ${method === pm ? 'selected' : ''}`, text: pm, onClick: () => { method = pm; draw(); } })
    )) : null;

    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('div', { class: 'tile-head' }, [svgBadge(toy.category), el('div', {}, [
          el('div', { class: 'tile-code', text: `Start ${toy.name}` }),
          el('div', { class: 'tile-cat', text: `${toy.toy_code} • ${fmtInr(toy.rental_rate)} / ${toy.pricing_method}` })
        ])]),
        el('label', { text: 'Play Time (15 min minimum default)' }), durRow,
        el('div', { class: 'notice', text: `Estimated Charge: ${fmtInr(est)} (${openPlay ? 'Open time' : mins + ' min'})` }),
        el('label', { text: 'Advance Payment' }), advRow,
        advChoice === 2 ? customIn : null,
        modeRow,
        el('label', { text: 'Customer Name (optional)' }), custIn,
        el('div', { class: 'chip-row', style: 'margin-top:14px' }, [
          el('button', {
            class: 'btn block', text: `START • ${fmtInr(est)}`,
            onClick: async () => {
              const adv = advChoice === 0 ? est : (advChoice === 1 ? 0 : Math.max(0, Number(customIn.value || 0)));
              try {
                await rpc('start_rental_session', {
                  p_group_id: state.groupId,
                  p_toy_id: toy.id,
                  p_customer_name: custIn.value.trim() || 'Walk-in Customer',
                  p_planned_minutes: openPlay ? null : mins,
                  p_advance_amount: adv,
                  p_advance_method: method,
                  p_idempotency_key: crypto.randomUUID()
                });
                root.innerHTML = '';
                toast(`Started ${toy.toy_code}!`);
                await loadData();
              } catch (e) { toast(e.message); }
            }
          }),
          el('button', { class: 'btn outline block', text: 'Cancel', onClick: () => { root.innerHTML = ''; } })
        ])
      ])
    ]));
  }
  draw();
}

function openSessionModal(session) {
  const toy = state.toys.find((t) => t.id === session.toy_id) || { category: session.snap_toy_name };
  let collectVal = '';
  let payMethod = 'CASH';

  function draw() {
    const bill = calcBill(session);
    const hasZero = bill.balance <= 0.009;
    const entered = Number(collectVal || 0);
    const root = document.getElementById('modal-root');
    root.innerHTML = '';
    const amountIn = el('input', {
      type: 'number', placeholder: 'Enter received amount ₹', value: collectVal,
      onInput: (e) => { collectVal = e.target.value; updateFooter(); }
    });
    const statusBox = el('div', { class: `notice ${hasZero ? 'ok' : 'err'}` }, [
      hasZero
        ? 'Advance already covers the bill! After play finishes you can complete this session with ₹0 additional payment.'
        : (bill.netPaid > 0
          ? `Extra balance due: ${fmtInr(bill.balance)}. Enter received amount before completing.`
          : `No advance taken — full payment due: ${fmtInr(bill.balance)}. You must enter received amount to complete.`)
    ]);
    const footerBtn = el('button', { class: `btn block ${hasZero ? 'success' : ''}` });
    function updateFooter() {
      const amt = Number(collectVal || 0);
      if (hasZero) {
        footerBtn.disabled = false;
        footerBtn.textContent = 'Complete Session with ₹0 (Advance Paid)';
      } else {
        footerBtn.disabled = !(amt > 0);
        footerBtn.textContent = amt > 0 ? `Collect ${fmtInr(amt)} & Complete` : 'Enter Received Amount First';
      }
    }
    updateFooter();
    footerBtn.addEventListener('click', async () => {
      try {
        if (!hasZero) {
          const amt = Number(collectVal || 0);
          if (!(amt > 0)) return toast('Enter received amount first.');
          await rpc('record_session_payment', {
            p_session_id: session.id,
            p_amount: amt,
            p_payment_method: payMethod,
            p_reference_note: 'Final settlement payment',
            p_idempotency_key: crypto.randomUUID()
          });
        }
        await rpc('stop_rental_session', { p_session_id: session.id, p_discount_amount: 0, p_adjustment_amount: 0, p_adjustment_reason: '' });
        root.innerHTML = '';
        toast(hasZero ? 'Completed with ₹0 due!' : 'Payment recorded & session completed!');
        await loadData();
      } catch (e) { toast(e.message); }
    });

    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('div', { class: 'tile-head' }, [svgBadge(toy.category), el('div', {}, [
          el('div', { class: 'tile-code', text: session.snap_toy_name }),
          el('div', { class: 'tile-cat', text: `${session.customer_name} • ${fmtClock(bill.sec)} elapsed` })
        ])]),
        el('div', { class: 'notice', text: `Total: ${fmtInr(bill.total)} • Paid/Advance: ${fmtInr(bill.netPaid)} • Due: ${fmtInr(bill.balance)}` }),
        el('label', { text: 'Extend Time (Customer wants more play)' }),
        el('div', { class: 'chip-row' }, [5, 10, 15, 30].map((m) => el('button', {
          class: 'chip', text: `+${m}m`,
          onClick: async () => {
            await rpc('extend_rental_session', { p_session_id: session.id, p_extra_minutes: m });
            toast(`Extended +${m}m!`);
            await loadData();
            const refreshed = state.sessions.find((x) => x.id === session.id);
            if (refreshed) { session = refreshed; draw(); }
          }
        }))),
        statusBox,
        !hasZero ? el('div', {}, [
          el('div', { class: 'chip-row' }, [el('button', {
            class: 'chip', text: `Fill Exact Due (${fmtInr(bill.balance)})`,
            onClick: () => { collectVal = String(bill.balance); draw(); }
          })]),
          el('label', { text: 'Received Amount (₹) *' }), amountIn,
          el('div', { class: 'chip-row' }, ['CASH', 'UPI', 'OTHER'].map((pm) =>
            el('button', { class: `chip ${payMethod === pm ? 'selected' : ''}`, text: pm, onClick: () => { payMethod = pm; draw(); } })
          ))
        ]) : null,
        el('div', { class: 'chip-row', style: 'margin-top:12px' }, [
          footerBtn,
          el('button', { class: 'btn outline block', text: 'Close', onClick: () => { root.innerHTML = ''; } })
        ])
      ])
    ]));
  }
  draw();
}

function render() {
  applyTheme();
  if (!state.cfg) return renderSetup();
  if (!state.auth) return renderAuth();

  const app = document.getElementById('app');
  const nav = document.getElementById('bottom-nav');
  app.innerHTML = '';
  nav.classList.remove('hidden');

  const group = state.groups.find((g) => g.id === state.groupId);
  app.appendChild(el('div', { class: 'topbar' }, [
    el('div', {}, [
      el('h1', { text: group?.name || 'Mini Construction Zone' }),
      el('div', { class: 'sub', text: `${group?.role || 'MEMBER'} • Shared Live DB` })
    ]),
    el('button', { class: 'btn outline', text: 'Sync', onClick: loadData })
  ]));

  const liveByToy = {};
  state.sessions.filter((s) => s.status === 'ACTIVE' || s.status === 'PAUSED').forEach((s) => { liveByToy[s.toy_id] = s; });

  if (state.tab === 'home') {
    const todayStr = new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' });
    const collected = state.payments.filter((p) => (p.paid_at || '').startsWith(todayStr)).reduce((a, b) => a + Number(b.amount || 0), 0);
    const expenses = state.expenses.filter((e) => e.expense_date === todayStr).reduce((a, b) => a + Number(b.amount || 0), 0);
    const pending = state.sessions.reduce((a, s) => a + (s.status === 'COMPLETED' ? Math.max(0, Number(s.balance_amount || 0)) : 0), 0);

    app.appendChild(el('div', { class: 'card hero' }, [
      el('div', { class: 'hero-label', text: "TODAY'S NET COLLECTION" }),
      el('div', { class: 'hero-value', text: fmtInr(collected - expenses) }),
      el('div', { class: 'hero-row' }, [
        el('div', { class: 'hero-mini' }, [el('div', { class: 'k', text: 'Collected' }), el('div', { class: 'v', text: fmtInr(collected) })]),
        el('div', { class: 'hero-mini' }, [el('div', { class: 'k', text: 'Expenses' }), el('div', { class: 'v', text: fmtInr(expenses) })]),
        el('div', { class: 'hero-mini' }, [el('div', { class: 'k', text: 'Live' }), el('div', { class: 'v', text: String(Object.keys(liveByToy).length) })])
      ])
    ]));

    const grid = el('div', { class: 'timer-grid' });
    state.toys.forEach((toy) => {
      const live = liveByToy[toy.id];
      const bill = live ? calcBill(live) : null;
      const isTimeUp = live && live.status === 'ACTIVE' && live.planned_minutes > 0 && bill.sec >= live.planned_minutes * 60;
      const cls = isTimeUp ? 'timeup' : (live?.status === 'PAUSED' ? 'paused' : (live ? 'active' : ''));
      const tile = el('div', {
        class: `timer-tile ${cls}`,
        onClick: () => live ? openSessionModal(live) : (toy.status === 'AVAILABLE' ? openStartModal(toy) : toast('Toy in service'))
      }, [
        el('div', { class: 'tile-head' }, [svgBadge(toy.category), el('div', {}, [
          el('div', { class: 'tile-code', text: toy.toy_code }),
          el('div', { class: 'tile-cat', text: toy.category })
        ])]),
        el('div', { class: 'tile-clock', text: bill ? fmtClock(bill.sec) : (toy.status === 'MAINTENANCE' ? 'SERV' : 'READY') }),
        el('div', {
          class: 'tile-sub',
          text: isTimeUp ? `TIME UP (${live.planned_minutes}m)!`
            : (bill ? `${fmtInr(bill.total)} • ${live.planned_minutes ? Math.floor(bill.sec / 60) + '/' + live.planned_minutes + 'm' : 'Open'}`
            : `Tap • ${fmtInr(toy.rental_rate)}`)
        }),
        live && live.status === 'ACTIVE' ? el('div', { class: 'chip-row' }, [5, 10, 15].map((m) => el('button', {
          class: 'chip mini', text: `+${m}m`,
          onClick: async (e) => {
            e.stopPropagation();
            await rpc('extend_rental_session', { p_session_id: live.id, p_extra_minutes: m });
            toast(`${toy.toy_code} +${m}m`);
            await loadData();
          }
        }))) : null
      ]);
      grid.appendChild(tile);
    });
    app.appendChild(el('div', { class: 'card' }, [
      el('div', { class: 'tile-code', style: 'margin-bottom:10px', text: 'Live Timer Board (All Toys)' }),
      state.toys.length ? grid : el('div', { class: 'notice', text: 'No toys yet — add toys in the Android app or Supabase.' })
    ]));
  } else if (state.tab === 'sessions') {
    state.sessions.slice(0, 30).forEach((s) => {
      const b = calcBill(s);
      app.appendChild(el('div', { class: 'card', onClick: () => (s.status === 'ACTIVE' || s.status === 'PAUSED') ? openSessionModal(s) : null }, [
        el('div', { class: 'tile-head' }, [svgBadge(s.snap_toy_name), el('div', { style: 'flex:1' }, [
          el('div', { class: 'tile-code', text: `${s.snap_toy_name} • ${s.status}` }),
          el('div', { class: 'tile-cat', text: `${s.customer_name} • Bill ${fmtInr(b.total)} • Paid ${fmtInr(b.netPaid)} • Due ${fmtInr(b.balance)}` })
        ])])
      ]));
    });
  } else if (state.tab === 'settings') {
    app.appendChild(el('div', { class: 'card' }, [
      el('div', { class: 'tile-code', text: 'Appearance & Themes' }),
      el('div', { class: 'chip-row' }, ['LIGHT', 'DARK'].map((m) => el('button', {
        class: `chip ${state.theme.mode === m ? 'selected' : ''}`, text: m === 'LIGHT' ? 'Light' : 'Dark',
        onClick: () => { state.theme.mode = m; saveJson(LS_THEME, state.theme); render(); }
      }))),
      el('div', { class: 'swatches' }, PALETTES.map((p) => el('button', {
        class: `swatch-btn ${state.theme.palette === p.id ? 'selected' : ''}`,
        onClick: () => { state.theme.palette = p.id; saveJson(LS_THEME, state.theme); render(); }
      }, [el('span', { class: 'dot', style: `background:${p.color}` }), p.label])))
    ]));
    app.appendChild(el('div', { class: 'card' }, [
      el('div', { class: 'tile-code', text: 'Install on iPhone / Android' }),
      el('div', { class: 'notice', text: 'iPhone Safari: tap Share → Add to Home Screen. Chrome: tap Install App.' }),
      el('button', {
        class: 'btn outline block', text: 'Sign Out',
        onClick: () => { state.auth = null; localStorage.removeItem(LS_AUTH); render(); }
      })
    ]));
  }

  nav.innerHTML = '';
  [
    { id: 'home', label: 'Timers' },
    { id: 'sessions', label: 'Sessions' },
    { id: 'settings', label: 'Themes' }
  ].forEach((t) => nav.appendChild(el('button', {
    class: `nav-item ${state.tab === t.id ? 'active' : ''}`,
    text: t.label,
    onClick: () => { state.tab = t.id; render(); }
  })));
}

// 1-second live timer tick & completion beep
setInterval(() => {
  if (!state.auth || state.tab !== 'home') return;
  let beeped = false;
  state.sessions.filter((s) => s.status === 'ACTIVE' && s.planned_minutes > 0).forEach((s) => {
    const sec = elapsedSec(s);
    const key = `${s.id}:${s.planned_minutes}`;
    if (sec >= s.planned_minutes * 60 && !state.alertedKeys.has(key)) {
      state.alertedKeys.add(key);
      beeped = true;
      toast(`Time's up for ${s.snap_toy_name}!`);
    }
  });
  if (beeped) playBeep();
  if (document.getElementById('modal-root').innerHTML === '') render();
}, 1000);

if ('serviceWorker' in navigator) {
  navigator.serviceWorker.register('./sw.js').catch(() => {});
}

applyTheme();
render();
if (state.cfg && state.auth) loadData();
