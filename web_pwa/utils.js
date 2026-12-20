// Shared constants, BillingEngine math, IST formatters, Role helpers, Icons & safe DOM builder

export const PALETTES = [
  { id: 'GOOGLE', label: 'Google Blue', color: '#1A73E8' },
  { id: 'OCEAN', label: 'Royal Blue', color: '#0B57D0' },
  { id: 'EMERALD', label: 'Green', color: '#188038' },
  { id: 'SUNSET', label: 'Coral', color: '#D94A1F' }
];

export const PRICING_METHODS = [
  { id: 'PER_10_MIN', label: 'Per 10 Min', short: '10 Minutes', inc: 10 },
  { id: 'PER_15_MIN', label: 'Per 15 Min', short: '15 Minutes', inc: 15 },
  { id: 'PER_5_MIN', label: 'Per 5 Min', short: '5 Minutes', inc: 5 },
  { id: 'PER_HOUR', label: 'Per Hour', short: 'Per Hour', inc: 60 },
  { id: 'PER_MIN', label: 'Per Minute', short: '1 Minute', inc: 1 },
  { id: 'FIXED_PACKAGE', label: 'Fixed Package', short: 'Fixed Pkg', inc: 30 }
];

export const ROUNDING_MODES = [
  { id: 'ROUND_UP', label: 'Round Up' },
  { id: 'EXACT', label: 'Exact Time' }
];

export const BACKUP_SCHEDULES = [
  { id: 'MANUAL', label: 'Manual Only' },
  { id: 'DAILY', label: 'Daily' },
  { id: 'WEEKLY', label: 'Weekly' },
  { id: 'MONTHLY', label: 'Monthly' }
];

export const EXPENSE_CATEGORIES = ['Battery Replacement', 'Toy Maintenance', 'Transport', 'Stall Expenses', 'Other'];
export const TOY_CATEGORIES = ['Excavator', 'Dumper', 'Crane', 'Bulldozer', 'Loader', 'Truck'];
export const PAYMENT_METHODS = [
  { id: 'CASH', label: 'Cash' },
  { id: 'UPI', label: 'UPI' },
  { id: 'OTHER', label: 'Other' }
];

export const ROLE_META = {
  OWNER: { label: 'Owner', order: 0, desc: 'Full access: business settings, roles, refunds & exports' },
  ADMIN: { label: 'Admin', order: 1, desc: 'Manage toys, team invites, refunds, sessions & reports' },
  OPERATOR: { label: 'Operator', order: 2, desc: 'Start, update, pause, extend & complete any session' },
  VIEWER: { label: 'Viewer', order: 3, desc: 'View live timers, reports & team status (read-only)' }
};

export function roleLabel(role = 'VIEWER') {
  const r = String(role || 'VIEWER').toUpperCase();
  return ROLE_META[r]?.label || r;
}

export function roleDescription(role = 'VIEWER') {
  const r = String(role || 'VIEWER').toUpperCase();
  return ROLE_META[r]?.desc || '';
}

export function memberName(m) {
  const clean = String(m?.display_name || '').trim();
  if (clean && clean.toLowerCase() !== 'operator') return clean;
  const prefix = String(m?.email || '').split('@')[0].trim();
  return prefix ? prefix.charAt(0).toUpperCase() + prefix.slice(1) : 'Team Member';
}

export function sessionOperatorName(s, members = []) {
  const raw = String(s?.operator_name || '').trim();
  if (raw && raw.toLowerCase() !== 'operator') return raw;
  const found = (members || []).find((m) => m.user_id === s?.operator_id);
  return found ? memberName(found) : 'Team Member';
}

export function roleCaps(role = 'VIEWER') {
  const r = String(role || 'VIEWER').toUpperCase();
  return {
    role: r,
    label: roleLabel(r),
    canManageToys: r === 'OWNER' || r === 'ADMIN',
    canOperateSessions: r === 'OWNER' || r === 'ADMIN' || r === 'OPERATOR',
    canRecordPayments: r === 'OWNER' || r === 'ADMIN' || r === 'OPERATOR',
    canIssueRefunds: r === 'OWNER' || r === 'ADMIN',
    canManageTeam: r === 'OWNER' || r === 'ADMIN',
    canEditSettings: r === 'OWNER'
  };
}

export function pricingLabel(id) {
  return PRICING_METHODS.find((m) => m.id === id)?.label || id || 'Per 10 Min';
}

export function pricingIncrement(id) {
  return PRICING_METHODS.find((m) => m.id === id)?.inc || 10;
}

export function roundingLabel(id) {
  return id === 'EXACT' ? 'Exact Time' : 'Round Up';
}

export function fmtInr(n) {
  const v = Number(n || 0);
  if (Math.abs(v % 1) < 0.005) return `₹${Math.round(v)}`;
  return `₹${v.toFixed(2)}`;
}

export function fmtNumInput(n) {
  const v = Number(n || 0);
  return Math.abs(v % 1) < 0.005 ? String(Math.round(v)) : v.toFixed(2);
}

export function todayKolkata() {
  return new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' });
}

export function shiftDateStr(dateStr, days) {
  const d = new Date(`${dateStr}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
}

export function isoToKolkataDate(iso) {
  if (!iso) return '';
  const ms = Date.parse(iso);
  if (!Number.isFinite(ms)) return '';
  return new Date(ms).toLocaleDateString('en-CA', { timeZone: 'Asia/Kolkata' });
}

export function fmtTimeOnly(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleTimeString('en-IN', {
    timeZone: 'Asia/Kolkata', hour: '2-digit', minute: '2-digit', hour12: true
  });
}

export function fmtDateTime(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleString('en-IN', {
    timeZone: 'Asia/Kolkata', day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit', hour12: true
  });
}

export function fmtClock(sec) {
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  return h > 0
    ? `${h}:${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`
    : `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
}

export function elapsedSeconds(session, nowMs = Date.now()) {
  if (!session?.started_at) return 0;
  const start = Date.parse(session.started_at);
  const end = session.status === 'COMPLETED' && session.ended_at
    ? Date.parse(session.ended_at)
    : (session.status === 'PAUSED' && session.paused_at ? Date.parse(session.paused_at) : nowMs);
  return Math.max(0, Math.floor((end - start) / 1000) - Number(session.total_paused_seconds || 0));
}

// Mirrors BillingEngine.kt & PostgreSQL compute_rental_amount
export function calculateBill(session, nowMs = Date.now(), discOverride = null, adjOverride = null) {
  const sec = elapsedSeconds(session, nowMs);
  const grace = Math.max(0, Number(session.snap_grace_minutes || 0));
  const checkoutGraceSec = Math.max(grace, 3) * 60;
  const plannedSec = Math.max(0, Number(session.planned_minutes || 0)) * 60;
  const billableSec = (
    isLiveStatus(session.status) &&
    plannedSec > 0 &&
    sec > plannedSec &&
    sec <= plannedSec + checkoutGraceSec
  ) ? plannedSec : sec;

  const minCharge = Math.max(0, Number(session.snap_minimum_charge || 0));
  const rate = Math.max(0, Number(session.snap_rental_rate || 0));
  const method = session.snap_pricing_method || 'PER_10_MIN';
  const inc = method === 'FIXED_PACKAGE'
    ? (Number(session.snap_fixed_package_minutes || session.snap_increment_minutes || 30))
    : pricingIncrement(method);
  const effSec = Math.max(0, billableSec - grace * 60);

  let billMins = 0;
  let subtotal = minCharge;
  if (effSec === 0 && billableSec <= grace * 60) {
    billMins = 0;
    subtotal = minCharge;
  } else if (method === 'FIXED_PACKAGE') {
    billMins = inc;
    subtotal = Math.max(minCharge, rate);
  } else if (session.snap_rounding_mode === 'EXACT') {
    billMins = Math.ceil(effSec / 60);
    subtotal = Math.max(minCharge, (effSec / (inc * 60)) * rate);
  } else {
    const units = Math.ceil(effSec / (inc * 60));
    billMins = units * inc;
    subtotal = Math.max(minCharge, units * rate);
  }

  subtotal = Math.round(subtotal * 100) / 100;
  const discount = Math.max(0, discOverride !== null ? Number(discOverride) : Number(session.discount_amount || 0));
  const adjustment = adjOverride !== null ? Number(adjOverride) : Number(session.adjustment_amount || 0);
  const total = Math.max(0, Math.round((subtotal - discount + adjustment) * 100) / 100);
  const paid = Math.max(0, Number(session.paid_amount || 0));
  const refunded = Math.max(0, Number(session.refunded_amount || 0));
  const netPaid = Math.max(0, paid - refunded);
  const balance = Math.round((total - netPaid) * 100) / 100;

  return { sec, billMins, subtotal, discount, adjustment, total, paid, refunded, netPaid, balance };
}

export function plannedChargeForSession(session) {
  const mins = Number(session?.planned_minutes || 0);
  if (mins <= 0) return null;
  const fakeStart = 1000000;
  return calculateBill({
    ...session,
    status: 'COMPLETED',
    started_at: new Date(fakeStart).toISOString(),
    ended_at: new Date(fakeStart + mins * 60 * 1000).toISOString(),
    total_paused_seconds: 0
  }, fakeStart + mins * 60 * 1000, 0, 0).subtotal;
}

export function estimateToyPrice(toy, targetMins) {
  const sec = Math.max(1, targetMins) * 60;
  return calculateBill({
    started_at: new Date(Date.now() - sec * 1000).toISOString(),
    status: 'ACTIVE',
    total_paused_seconds: 0,
    snap_pricing_method: toy.pricing_method,
    snap_rental_rate: toy.rental_rate,
    snap_minimum_charge: toy.minimum_charge,
    snap_increment_minutes: toy.billing_increment_minutes,
    snap_grace_minutes: toy.grace_period_minutes,
    snap_rounding_mode: toy.rounding_mode,
    snap_fixed_package_minutes: toy.fixed_package_minutes,
    paid_amount: 0,
    refunded_amount: 0,
    discount_amount: 0,
    adjustment_amount: 0
  }).total;
}

export function computeDashboard(state) {
  const today = todayKolkata();
  const todayCollected = state.payments
    .filter((p) => isoToKolkataDate(p.paid_at) === today)
    .reduce((a, p) => a + Number(p.amount || 0), 0);
  const todayRefunds = state.refunds
    .filter((r) => isoToKolkataDate(r.refunded_at) === today)
    .reduce((a, r) => a + Number(r.amount || 0), 0);
  const todayExpenses = state.expenses
    .filter((e) => e.expense_date === today)
    .reduce((a, e) => a + Number(e.amount || 0), 0);
  const completedToday = state.sessions
    .filter((s) => s.status === 'COMPLETED' && isoToKolkataDate(s.ended_at || s.started_at) === today).length;
  const pendingPayments = state.sessions
    .filter((s) => s.status === 'COMPLETED')
    .reduce((a, s) => a + Math.max(0, Number(s.balance_amount || 0)), 0);
  return {
    todayCollected,
    todayRefunds,
    todayExpenses,
    netCollection: todayCollected - todayRefunds - todayExpenses,
    completedToday,
    activeSessions: state.sessions.filter((s) => s.status === 'ACTIVE' || s.status === 'PAUSED').length,
    availableToys: state.toys.filter((t) => t.status === 'AVAILABLE').length,
    occupiedToys: state.toys.filter((t) => t.status === 'IN_USE').length,
    maintenanceToys: state.toys.filter((t) => t.status === 'MAINTENANCE').length,
    pendingPayments
  };
}

export function computeReport(state, period, customStart = null, customEnd = null) {
  const today = todayKolkata();
  let startDate = today;
  let endDate = today;
  if (period === 'YESTERDAY') {
    const y = shiftDateStr(today, -1);
    startDate = y;
    endDate = y;
  } else if (period === 'WEEKLY') {
    startDate = shiftDateStr(today, -6);
    endDate = today;
  } else if (period === 'MONTHLY') {
    startDate = shiftDateStr(today, -29);
    endDate = today;
  } else if (period === 'CUSTOM' && customStart && customEnd) {
    if (customEnd < customStart) {
      startDate = customEnd;
      endDate = customStart;
    } else {
      startDate = customStart;
      endDate = customEnd;
    }
  }
  const inRange = (d) => d && d >= startDate && d <= endDate;

  const sessions = state.sessions
    .filter((s) => inRange(isoToKolkataDate(s.started_at)))
    .sort((a, b) => Date.parse(b.started_at || 0) - Date.parse(a.started_at || 0));
  const payments = state.payments
    .filter((p) => inRange(isoToKolkataDate(p.paid_at)))
    .sort((a, b) => Date.parse(b.paid_at || 0) - Date.parse(a.paid_at || 0));
  const refunds = state.refunds
    .filter((r) => inRange(isoToKolkataDate(r.refunded_at)))
    .sort((a, b) => Date.parse(b.refunded_at || 0) - Date.parse(a.refunded_at || 0));
  const expenses = state.expenses.filter((e) => inRange(e.expense_date));

  const sessionMap = Object.fromEntries(state.sessions.map((s) => [s.id, s]));
  const totalBilled = sessions.reduce((a, s) => a + Number(s.total_amount || 0), 0);
  const totalCollected = payments.reduce((a, p) => a + Number(p.amount || 0), 0);
  const totalRefunds = refunds.reduce((a, r) => a + Number(r.amount || 0), 0);
  const totalDiscounts = sessions.reduce((a, s) => a + Number(s.discount_amount || 0), 0);
  const totalExpenses = expenses.reduce((a, e) => a + Number(e.amount || 0), 0);
  const pendingPayments = sessions
    .filter((s) => s.status === 'COMPLETED')
    .reduce((a, s) => a + Math.max(0, Number(s.balance_amount || 0)), 0);

  function groupTotals(items, keyFn, amtFn) {
    const map = {};
    items.forEach((it) => {
      const k = keyFn(it) || 'Other';
      if (!map[k]) map[k] = { label: k, count: 0, amount: 0 };
      map[k].count += 1;
      map[k].amount += Number(amtFn(it) || 0);
    });
    return Object.values(map).sort((a, b) => b.amount - a.amount);
  }

  return {
    startDate,
    endDate,
    sessions,
    payments,
    refunds,
    sessionCount: sessions.length,
    totalBilled,
    totalCollected,
    pendingPayments,
    totalRefunds,
    totalDiscounts,
    totalExpenses,
    netCollection: totalCollected - totalRefunds - totalExpenses,
    paymentMethodBreakdown: groupTotals(payments, (p) => p.payment_method, (p) => p.amount),
    toyBreakdown: groupTotals(payments, (p) => sessionMap[p.session_id]?.snap_toy_name || 'Toy', (p) => p.amount),
    operatorBreakdown: groupTotals(payments, (p) => p.operator_name || 'Operator', (p) => p.amount)
  };
}

export function generateInviteCode() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  const buf = new Uint8Array(8);
  crypto.getRandomValues(buf);
  return Array.from(buf, (b) => chars[b % chars.length]).join('');
}

export function isLiveStatus(st) {
  return st === 'ACTIVE' || st === 'PAUSED';
}

export function playBeep() {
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
  } catch { /* audio blocked before gesture */ }
}

// Safe DOM builder — uses textContent for all dynamic strings
export function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (k === 'class') node.className = v;
    else if (k === 'text') node.textContent = v;
    else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2).toLowerCase(), v);
    else if (v !== false && v != null) node.setAttribute(k, v === true ? '' : v);
  }
  for (const ch of [].concat(children)) {
    if (ch == null || ch === false) continue;
    node.appendChild(typeof ch === 'string' || typeof ch === 'number' ? document.createTextNode(String(ch)) : ch);
  }
  return node;
}

const VEHICLE_SVG = {
  excavator: `<svg viewBox="0 0 24 24" fill="none"><path d="M2 18c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2s-.9 2-2 2H4c-1.1 0-2-.9-2-2z" fill="#FFD54F"/><path d="M4 11h6l2 5H3z" fill="#FFA000"/><path d="M5 12h3.5l1 3h-5z" fill="#37474F"/><path d="M10 12l5-7 4 4" stroke="#FFA000" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/><path d="M18 9l3 2c.5.5.5 1.5 0 2l-2 1-2-3z" fill="#37474F"/></svg>`,
  dumper: `<svg viewBox="0 0 24 24" fill="none"><circle cx="6" cy="16.5" r="2.5" fill="#263238"/><circle cx="18" cy="16.5" r="2.5" fill="#263238"/><path d="M15 9h4l2 3v4h-6z" fill="#FFA000"/><path d="M16 10h2.5l1.3 2H16z" fill="#ECEFF1"/><path d="M2 8h11l1 7H3z" fill="#FFD54F"/><path d="M5 8v7M9 8v7" stroke="#FFA000" stroke-width="1"/></svg>`,
  crane: `<svg viewBox="0 0 24 24" fill="none"><path d="M3 18h18l-2-2H5z" fill="#FFA000"/><path d="M8 16V4M4 4h16" stroke="#FFA000" stroke-width="2"/><path d="M18 5v7" stroke="#37474F" stroke-width="1.5"/><path d="M17 12h2v2c0 1-1 1-1.5 0" fill="#37474F"/></svg>`,
  bulldozer: `<svg viewBox="0 0 24 24" fill="none"><path d="M2 11h2l1 8H1.5c-.3-2-.3-6 .5-8z" fill="#37474F"/><path d="M6 16h13c1.1 0 2 .9 2 2s-.9 2-2 2H6c-1.1 0-2-.9-2-2s.9-2 2-2z" fill="#263238"/><path d="M11 9h7l1 6H7v-2h3z" fill="#FFA000"/><path d="M12 10h5l.5 3h-6z" fill="#ECEFF1"/></svg>`
};

export function vehicleBadge(category = '', size = '') {
  const c = String(category).toLowerCase();
  const key = (c.includes('dump') || c.includes('tipper') || c.includes('truck')) ? 'dumper'
    : (c.includes('crane') ? 'crane' : ((c.includes('bull') || c.includes('dozer')) ? 'bulldozer' : 'excavator'));
  const wrap = document.createElement('div');
  wrap.className = `veh-badge ${size}`.trim();
  wrap.innerHTML = VEHICLE_SVG[key];
  return wrap;
}

const UI_ICONS = {
  home: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/></svg>`,
  sessions: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2.5M9 2h6"/></svg>`,
  toys: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 17h14M6 17l2-7h8l2 7"/><circle cx="8" cy="17" r="2"/><circle cx="16" cy="17" r="2"/></svg>`,
  reports: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.09a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.09a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
  back: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M19 12H5M12 19l-7-7 7-7"/></svg>`,
  refresh: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 12a9 9 0 1 1-3-6.7L21 8"/><path d="M21 3v5h-5"/></svg>`,
  phone: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="6" y="2" width="12" height="20" rx="2.5"/><path d="M11 18h2"/></svg>`,
  chevron: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 18l6-6-6-6"/></svg>`
};

export function iconSvg(name, size = 20) {
  const wrap = document.createElement('span');
  wrap.style.display = 'inline-flex';
  wrap.style.width = `${size}px`;
  wrap.style.height = `${size}px`;
  wrap.innerHTML = UI_ICONS[name] || '';
  return wrap;
}
