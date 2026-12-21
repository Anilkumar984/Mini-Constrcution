// Shared constants, BillingEngine math, IST formatters, Role helpers, Icons & safe DOM builder

export const PALETTES = [
  { id: 'GOOGLE', label: 'Google Blue', color: '#1A73E8', grad: 'linear-gradient(135deg, #174EA6, #1A73E8)', dual: false },
  { id: 'INDIGO_VIOLET', label: 'Indigo Violet', color: '#6366F1', grad: 'linear-gradient(135deg, #6366F1, #8B5CF6)', dual: true },
  { id: 'OCEAN_CYAN', label: 'Ocean Cyan', color: '#0EA5E9', grad: 'linear-gradient(135deg, #0EA5E9, #2563EB)', dual: true },
  { id: 'EMERALD_MINT', label: 'Emerald Mint', color: '#10B981', grad: 'linear-gradient(135deg, #10B981, #0D9488)', dual: true },
  { id: 'SUNSET_ROSE', label: 'Sunset Rose', color: '#EC4899', grad: 'linear-gradient(135deg, #F97316, #EC4899)', dual: true },
  { id: 'OCEAN', label: 'Royal Blue', color: '#0B57D0', grad: 'linear-gradient(135deg, #0842A0, #0B57D0)', dual: false },
  { id: 'EMERALD', label: 'Green', color: '#188038', grad: 'linear-gradient(135deg, #0F5C2A, #188038)', dual: false },
  { id: 'SUNSET', label: 'Coral', color: '#D94A1F', grad: 'linear-gradient(135deg, #9A2F10, #D94A1F)', dual: false }
];

export const ICON_STYLES = [
  { id: 'APPLE', label: 'Apple Style', tag: 'Glossy squircle' },
  { id: 'GOOGLE', label: 'Google Style', tag: 'Material tonal' },
  { id: 'GLOW', label: 'Midnight Glow', tag: 'Neon ring' },
  { id: 'CLASSIC', label: 'Classic', tag: 'Full color' }
];

export const EMOJI_STYLES = [
  { id: 'APPLE', label: 'Apple Glossy', tag: 'Soft shine' },
  { id: 'GOOGLE', label: 'Google Noto', tag: 'Noto Color' },
  { id: 'MINIMAL', label: 'Minimal', tag: 'Clean outline' }
];

export const DEFAULT_FONT_SCALE = 0.92;
export const MIN_FONT_SCALE = 0.78;
export const MAX_FONT_SCALE = 1.28;
export const DEFAULT_ICON_SCALE = 1.0;
export const MIN_ICON_SCALE = 0.75;
export const MAX_ICON_SCALE = 1.35;

export const FONT_FAMILIES = [
  { id: 'PLUS_JAKARTA', label: 'Plus Jakarta Sans', css: '"Plus Jakarta Sans", system-ui, -apple-system, sans-serif' },
  { id: 'INTER', label: 'Inter', css: '"Inter", system-ui, -apple-system, sans-serif' },
  { id: 'OUTFIT', label: 'Outfit', css: '"Outfit", system-ui, -apple-system, sans-serif' },
  { id: 'SYSTEM', label: 'System Default', css: 'system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif' }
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
  excavator: `<svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M6 41.5C6 40.4 12 39.5 22 39.5C32 39.5 39 40.4 39 41.5C39 42.6 32 43.5 22 43.5C12 43.5 6 42.6 6 41.5Z" fill="#0F172A" fill-opacity="0.1"/>
    <path d="M19 26L27.5 14.5" stroke="#64748B" stroke-width="2.4" stroke-linecap="round"/>
    <path d="M21 23.3L25.5 17.2" stroke="#CBD5E1" stroke-width="1.2" stroke-linecap="round"/>
    <path d="M19 27L29.5 11L37.5 21.5" stroke="#D97706" stroke-width="4.4" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M19 27L29.5 11L37.5 21.5" stroke="#FBBF24" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="29.5" cy="11" r="2" fill="#334155"/>
    <circle cx="29.5" cy="11" r="0.9" fill="#E2E8F0"/>
    <path d="M34.5 17L39.5 20" stroke="#475569" stroke-width="1.8" stroke-linecap="round"/>
    <path d="M35.5 21L41.5 20.5C43.2 23 43.2 27.2 40.5 29.5L35.8 29L33.5 25.5Z" fill="#334155"/>
    <path d="M36 22L40.8 21.8C41.9 23.6 41.8 26.2 40 28L36.6 27.8Z" fill="#475569"/>
    <path d="M35.5 29L34.2 30.8M38 29.2L37.2 31.2M40.2 29.1L39.9 31" stroke="#1E293B" stroke-width="1.5" stroke-linecap="round"/>
    <path d="M6.5 24C6.5 22.9 7.4 22 8.5 22H12V31H8.5C7.4 31 6.5 30.1 6.5 29V24Z" fill="#D97706"/>
    <path d="M6.5 27.5H12V31H8.5C7.4 31 6.5 30.1 6.5 29V27.5Z" fill="#334155"/>
    <path d="M10.5 24H23C24.1 24 25 24.9 25 26V31H10.5V24Z" fill="#F59E0B"/>
    <rect x="11" y="25" width="12.5" height="1.5" fill="#FDE68A"/>
    <path d="M12 16.5C12 15.4 12.9 14.5 14 14.5H20.2C21.1 14.5 21.9 15.1 22.1 16L24 24H12V16.5Z" fill="#FBBF24"/>
    <path d="M13.8 16.4H19.6C20 16.4 20.3 16.7 20.4 17L21.7 22.5H13.8V16.4Z" fill="#0EA5E9"/>
    <path d="M14.6 16.4H16.8L14.6 21.5V16.4Z" fill="#7DD3FC"/>
    <path d="M16 13.5C16 12.7 16.7 12 17.5 12C18.3 12 19 12.7 19 13.5V14.6H16V13.5Z" fill="#EF4444"/>
    <rect x="11" y="31" width="13" height="2" fill="#475569"/>
    <rect x="5.5" y="31.5" width="25" height="10" rx="5" fill="#1E293B"/>
    <rect x="7.8" y="33.8" width="20.4" height="5.4" rx="2.7" fill="#334155"/>
    <circle cx="10.5" cy="36.5" r="1.8" fill="#94A3B8"/>
    <circle cx="15.5" cy="36.5" r="1.6" fill="#CBD5E1"/>
    <circle cx="20.5" cy="36.5" r="1.6" fill="#CBD5E1"/>
    <circle cx="25.5" cy="36.5" r="1.8" fill="#94A3B8"/>
  </svg>`,
  dumper: `<svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M5 41.5C5 40.4 13 39.5 24 39.5C35 39.5 43 40.4 43 41.5C43 42.6 35 43.5 24 43.5C13 43.5 5 42.6 5 41.5Z" fill="#0F172A" fill-opacity="0.1"/>
    <path d="M6.5 31H41.5C42.3 31 43 31.7 43 32.5V35H6.5V31Z" fill="#334155"/>
    <path d="M8 16C11 12.5 16 12 19 14.5C21.5 12.8 25.5 13.5 27.5 16H8Z" fill="#94A3B8"/>
    <path d="M11.5 15C13.5 13.2 16 13.5 17.5 15H11.5Z" fill="#CBD5E1"/>
    <path d="M5.5 15.5H28L29.5 29.5H8L5 17C4.9 16.2 5 15.5 5.5 15.5Z" fill="#FBBF24"/>
    <path d="M5 14.5H29.5C30.6 14.5 31.5 15.4 31.5 16.5H5V14.5Z" fill="#D97706"/>
    <path d="M11 17H13L14 29H12L11 17Z" fill="#F59E0B"/>
    <path d="M17.5 17H19.5L20.2 29H18.2L17.5 17Z" fill="#F59E0B"/>
    <path d="M24 17H26L26.5 29H24.5L24 17Z" fill="#F59E0B"/>
    <rect x="8" y="28" width="21.5" height="1.5" fill="#FDE68A"/>
    <path d="M30.5 18.5C30.5 17.4 31.4 16.5 32.5 16.5H37.6C38.5 16.5 39.3 17 39.7 17.8L42.5 23.5V31H30.5V18.5Z" fill="#F59E0B"/>
    <path d="M32.5 18.4H37.2C37.7 18.4 38.1 18.7 38.3 19.1L40.5 23.5H32.5V18.4Z" fill="#0EA5E9"/>
    <path d="M33.3 18.4H35.6L33.5 23.5H32.5V18.4Z" fill="#7DD3FC"/>
    <rect x="40.5" y="26" width="2" height="2.5" fill="#FEF08A"/>
    <rect x="40" y="30.5" width="3.2" height="2.5" fill="#1E293B"/>
    <path d="M30 15V24" stroke="#475569" stroke-width="1.8" stroke-linecap="round"/>
    <circle cx="13.5" cy="35.5" r="5.8" fill="#1E293B"/>
    <circle cx="13.5" cy="35.5" r="3.2" fill="#475569"/>
    <circle cx="13.5" cy="35.5" r="1.5" fill="#E2E8F0"/>
    <circle cx="35.5" cy="35.5" r="5.8" fill="#1E293B"/>
    <circle cx="35.5" cy="35.5" r="3.2" fill="#475569"/>
    <circle cx="35.5" cy="35.5" r="1.5" fill="#E2E8F0"/>
  </svg>`,
  crane: `<svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M6 42C6 40.9 12 40 19 40C26 40 31 40.9 31 42C31 43 26 43.8 19 43.8C12 43.8 6 43 6 42Z" fill="#0F172A" fill-opacity="0.1"/>
    <path d="M7 38.5C7 37.4 7.9 36.5 9 36.5H26C27.1 36.5 28 37.4 28 38.5V41.5H7V38.5Z" fill="#334155"/>
    <rect x="9.5" y="36.5" width="16" height="1.5" fill="#F59E0B"/>
    <path d="M14.5 36.5V10M20.5 36.5V10" stroke="#D97706" stroke-width="2.2" stroke-linecap="round"/>
    <path d="M14.5 34L20.5 28L14.5 22L20.5 16L14.5 11" stroke="#FBBF24" stroke-width="1.5" stroke-linecap="round"/>
    <path d="M20.5 34L14.5 28L20.5 22L14.5 16L20.5 11" stroke="#FBBF24" stroke-width="1.5" stroke-linecap="round"/>
    <rect x="11.5" y="12.5" width="12" height="6" fill="#F59E0B"/>
    <rect x="17.5" y="13.8" width="4.7" height="3.4" fill="#0EA5E9"/>
    <path d="M14.5 10L17.5 4.5L20.5 10" stroke="#D97706" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M17.5 5L8 10M17.5 5L36 10" stroke="#64748B" stroke-width="1.2"/>
    <path d="M5.5 10.5H42.5" stroke="#F59E0B" stroke-width="3.2" stroke-linecap="round"/>
    <path d="M6 9.5H42" stroke="#FDE68A" stroke-width="1.2" stroke-linecap="round"/>
    <rect x="3.5" y="8" width="8" height="6.5" rx="1" fill="#334155"/>
    <rect x="5" y="9.5" width="5" height="1.5" fill="#94A3B8"/>
    <rect x="34.5" y="9" width="5" height="4.5" fill="#1E293B"/>
    <path d="M37 13.5V27" stroke="#475569" stroke-width="1.5" stroke-linecap="round"/>
    <rect x="34.5" y="26.5" width="5" height="3.5" fill="#FBBF24"/>
    <rect x="35.5" y="27.5" width="3" height="1.5" fill="#1E293B"/>
    <path d="M37 30V32.5C39 33.5 38.5 36.5 36.2 36.5C34.5 36.5 33.8 35.2 34.4 34" stroke="#334155" stroke-width="2.1" stroke-linecap="round"/>
    <circle cx="17.5" cy="4.2" r="1.5" fill="#EF4444"/>
  </svg>`,
  bulldozer: `<svg viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M5 41.5C5 40.4 13 39.5 24 39.5C35 39.5 43 40.4 43 41.5C43 42.6 35 43.5 24 43.5C13 43.5 5 42.6 5 41.5Z" fill="#0F172A" fill-opacity="0.1"/>
    <path d="M18 32L8 33.5" stroke="#475569" stroke-width="2.8" stroke-linecap="round"/>
    <path d="M16 26.5L9 28" stroke="#64748B" stroke-width="1.8" stroke-linecap="round"/>
    <path d="M7.5 21H10.5C8.5 27 8.5 33 11 38.5H5.5C4.2 32.8 4.8 26.5 7.5 21Z" fill="#334155"/>
    <path d="M6.5 23H8.2C6.9 27.5 6.8 32.2 8.2 36.8H6.2C5.3 32.2 5.4 27.4 6.5 23Z" fill="#64748B"/>
    <path d="M18.5 16.5V22" stroke="#334155" stroke-width="2.2" stroke-linecap="round"/>
    <path d="M13 22C13 20.9 13.9 20 15 20H25.5V31H13V22Z" fill="#FBBF24"/>
    <path d="M15.8 23.5V28M18.5 23.5V28M21.2 23.5V28" stroke="#D97706" stroke-width="1.5" stroke-linecap="round"/>
    <rect x="13.5" y="20.8" width="11.5" height="1.4" fill="#FDE68A"/>
    <path d="M24.5 13.5C24.5 12.4 25.4 11.5 26.5 11.5H35.5C36.6 11.5 37.5 12.4 37.5 13.5L39 24V31H24.5V13.5Z" fill="#F59E0B"/>
    <path d="M26.8 13.8H35.2C35.7 13.8 36.1 14.2 36.2 14.7L37.2 21.5H26.8V13.8Z" fill="#0EA5E9"/>
    <path d="M27.6 13.8H30.2L27.6 20.2V13.8Z" fill="#7DD3FC"/>
    <path d="M29.8 10.2C29.8 9.4 30.5 8.8 31.3 8.8C32.1 8.8 32.8 9.4 32.8 10.2V11.6H29.8V10.2Z" fill="#EF4444"/>
    <rect x="12.5" y="23.5" width="1.5" height="2.5" fill="#FEF08A"/>
    <rect x="12.5" y="30" width="29" height="11.5" rx="5.75" fill="#1E293B"/>
    <rect x="15.2" y="32.7" width="23.6" height="6.3" rx="3.15" fill="#334155"/>
    <circle cx="18.5" cy="35.8" r="2" fill="#94A3B8"/>
    <circle cx="24.2" cy="35.8" r="1.7" fill="#CBD5E1"/>
    <circle cx="29.8" cy="35.8" r="1.7" fill="#CBD5E1"/>
    <circle cx="35.5" cy="35.8" r="2" fill="#94A3B8"/>
    <circle cx="18.5" cy="35.8" r="0.8" fill="#FBBF24"/>
    <circle cx="35.5" cy="35.8" r="0.8" fill="#FBBF24"/>
  </svg>`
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

export function emojiBadge(emoji) {
  const span = document.createElement('span');
  span.className = 'emoji-badge';
  span.textContent = emoji;
  return span;
}

const UI_ICONS = {
  home: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="9" rx="1.8"/><rect x="14" y="3" width="7" height="5" rx="1.8"/><rect x="14" y="12" width="7" height="9" rx="1.8"/><rect x="3" y="16" width="7" height="5" rx="1.8"/></svg>`,
  sessions: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2.5M9 2h6"/></svg>`,
  toys: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 17h14M6 17l2-7h8l2 7"/><circle cx="8" cy="17" r="2"/><circle cx="16" cy="17" r="2"/></svg>`,
  reports: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.09a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.09a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
  back: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 12H5M12 19l-7-7 7-7"/></svg>`,
  refresh: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-3-6.7L21 8"/><path d="M21 3v5h-5"/></svg>`,
  phone: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="6" y="2" width="12" height="20" rx="2.5"/><path d="M11 18h2"/></svg>`,
  chevron: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18l6-6-6-6"/></svg>`,
  expenses: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1Z"/><path d="M8 7h8M8 11h8M8 15h5"/></svg>`,
  team: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>`,
  backup: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14.9A7 7 0 1 1 15.7 8h1.8a4.5 4.5 0 0 1 2.5 8.2"/><path d="M12 12v9"/><path d="m16 16-4-4-4 4"/></svg>`,
  tune: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6"/></svg>`,
  audit: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l4 2"/></svg>`,
  palette: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="13.5" cy="6.5" r=".5" fill="currentColor"/><circle cx="17.5" cy="10.5" r=".5" fill="currentColor"/><circle cx="8.5" cy="7.5" r=".5" fill="currentColor"/><circle cx="6.5" cy="12.5" r=".5" fill="currentColor"/><path d="M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10c.926 0 1.648-.746 1.648-1.688 0-.437-.18-.835-.437-1.125-.29-.289-.438-.652-.438-1.125a1.64 1.64 0 0 1 1.668-1.668h1.996c3.051 0 5.555-2.503 5.555-5.554C21.965 6.012 17.461 2 12 2z"/></svg>`,
  reset: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/></svg>`
};

export function iconSvg(name, size = 20) {
  const wrap = document.createElement('span');
  wrap.className = 'icon-svg';
  wrap.style.display = 'inline-flex';
  wrap.style.alignItems = 'center';
  wrap.style.justifyContent = 'center';
  wrap.style.flexShrink = '0';
  wrap.style.width = `calc(${size}px * var(--icon-scale, 1))`;
  wrap.style.height = `calc(${size}px * var(--icon-scale, 1))`;
  wrap.innerHTML = UI_ICONS[name] || '';
  return wrap;
}
