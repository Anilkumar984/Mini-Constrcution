// Mini Construction Zone — Full-Parity Companion Web PWA
import {
  adminDeletePayment, adminUpdateClosedSession, adminUpdatePayment,
  callRpc, getOrCreateGroupInvite, insertBackupLog, insertExpense, loadGroupSnapshot, loadGroups,
  loadSessionEvents, patchBusinessSettings, patchMemberRole,
  refreshSession, sendPasswordReset, setToyStatus, signIn, signOut, signUp, updateGroupPaymentQr,
  updateMemberDisplayName, updateSessionDetails, upsertToy, waiveSessionBalance
} from './api.js';
import { downloadCsvExport, downloadExcelExport } from './export.js';
import {
  DEFAULT_ALARM_PREFS, DEFAULT_FONT_SCALE, DEFAULT_ICON_SCALE, MAX_FONT_SCALE, MAX_ICON_SCALE, MIN_FONT_SCALE, MIN_ICON_SCALE,
  calculateBill, el, fmtClock, fmtInr, generateInviteCode, getAlarmToneMeta, iconSvg, isLiveStatus, previewAlarmTone, roleCaps, roleLabel,
  startAlarmLoop, stopAlarmLoop, todayKolkata, vehicleBadge
} from './utils.js';
import {
  renderAppearance, renderAuditLogs, renderAuth, renderBackup, renderBusinessSettings, renderExpenses,
  renderGroupOnboarding, renderPaymentQr, renderReports, renderSettings, renderSetup, renderTeam
} from './views_admin.js';
import {
  openPaymentQrModal, renderDashboard, renderSessionDetail, renderSessions, renderStartSession, renderToys
} from './views_ops.js';

const LS_CFG = 'mcz_supabase_cfg';
const LS_AUTH = 'mcz_auth_session';
const LS_THEME = 'mcz_theme_prefs';
const LS_GROUP = 'mcz_active_group';
const LS_DRAFTS = 'mcz_offline_drafts';
const LS_FRAME = 'mcz_apk_frame';
const LS_QR_CACHE = 'mcz_payment_qr_cache';
const LS_ALARM_PREFS = 'mcz_alarm_prefs';

const TOP_TABS = [
  { id: 'home', label: 'Home' },
  { id: 'sessions', label: 'Sessions' },
  { id: 'toys', label: 'Toys' },
  { id: 'reports', label: 'Reports' },
  { id: 'settings', label: 'Settings' }
];

const loadJson = (k, fb) => { try { return JSON.parse(localStorage.getItem(k)) ?? fb; } catch { return fb; } };
const saveJson = (k, v) => localStorage.setItem(k, JSON.stringify(v));

const state = {
  cfg: loadJson(LS_CFG, null),
  auth: loadJson(LS_AUTH, null),
  theme: {
    palette: 'GOOGLE',
    mode: 'SYSTEM',
    fontFamily: 'PLUS_JAKARTA',
    fontScale: DEFAULT_FONT_SCALE,
    iconScale: DEFAULT_ICON_SCALE,
    iconStyle: 'APPLE',
    emojiStyle: 'APPLE',
    ...(loadJson(LS_THEME, {}) || {})
  },
  apkFrame: loadJson(LS_FRAME, false),
  groupId: localStorage.getItem(LS_GROUP) || '',
  groups: [],
  activeGroup: null,
  settings: null,
  toys: [],
  sessions: [],
  payments: [],
  refunds: [],
  expenses: [],
  members: [],
  invitations: [],
  auditLogs: [],
  backupLogs: [],
  drafts: loadJson(LS_DRAFTS, []),
  sessionEvents: [],
  route: 'home',
  history: [],
  detailSessionId: '',
  sessionsFilter: 'LIVE',
  sessionsDatePreset: 'ALL',
  sessionsStartDate: todayKolkata(),
  sessionsEndDate: todayKolkata(),
  reportPeriod: 'DAILY',
  reportStartDate: todayKolkata(),
  reportEndDate: todayKolkata(),
  reportTab: 'SUMMARY',
  toySearch: '',
  toyStatusFilter: '',
  authMode: 'signin',
  authDraft: { name: '', email: '', pass: '' },
  showPass: false,
  bizDraft: null,
  startForm: { toyId: '', duration: 15, openPlay: false, advChoice: 0, customAdv: '', advMethod: 'CASH', showCust: false, custName: '', custPhone: '' },
  online: navigator.onLine,
  busy: false,
  nowMs: Date.now(),
  alertedKeys: new Set(),
  ringingSessionIds: new Set(),
  isTestAlarm: false,
  alarmPlaying: false,
  alarmPrefs: { ...DEFAULT_ALARM_PREFS, ...(loadJson(LS_ALARM_PREFS, {}) || {}) }
};

let toastTimer;
function toast(msg) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.classList.remove('hidden');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.add('hidden'), 3400);
}

function applyTheme() {
  const pref = state.theme.mode || 'SYSTEM';
  const sysDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  const effective = pref === 'SYSTEM' ? (sysDark ? 'DARK' : 'LIGHT') : pref;
  const palette = (!state.theme.palette || state.theme.palette === 'AMBER') ? 'GOOGLE' : state.theme.palette;
  const fontFamily = state.theme.fontFamily || 'PLUS_JAKARTA';
  const fontScale = Math.min(MAX_FONT_SCALE, Math.max(MIN_FONT_SCALE, Number(state.theme.fontScale) || DEFAULT_FONT_SCALE));
  const iconScale = Math.min(MAX_ICON_SCALE, Math.max(MIN_ICON_SCALE, Number(state.theme.iconScale) || DEFAULT_ICON_SCALE));
  const iconStyle = state.theme.iconStyle || 'APPLE';
  const emojiStyle = state.theme.emojiStyle || 'APPLE';
  state.theme.palette = palette;
  state.theme.fontFamily = fontFamily;
  state.theme.fontScale = fontScale;
  state.theme.iconScale = iconScale;
  state.theme.iconStyle = iconStyle;
  state.theme.emojiStyle = emojiStyle;
  document.documentElement.dataset.palette = palette;
  document.documentElement.dataset.mode = effective;
  document.documentElement.dataset.font = fontFamily;
  document.documentElement.dataset.iconStyle = iconStyle;
  document.documentElement.dataset.emojiStyle = emojiStyle;
  document.documentElement.style.setProperty('--font-scale', String(fontScale));
  document.documentElement.style.setProperty('--icon-scale', String(iconScale));
  document.body.classList.toggle('apk-frame', Boolean(state.apkFrame));
  const themeColors = {
    GOOGLE: '#1A73E8', INDIGO_VIOLET: '#6366F1', OCEAN_CYAN: '#0EA5E9',
    EMERALD_MINT: '#10B981', SUNSET_ROSE: '#EC4899',
    OCEAN: '#0B57D0', EMERALD: '#188038', SUNSET: '#D94A1F'
  };
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute('content', themeColors[palette] || '#1A73E8');
}

function setBusy(v) {
  state.busy = v;
  rerender();
}

async function getValidToken() {
  if (!state.auth) throw new Error('Please sign in first.');
  const exp = Number(state.auth.expires_at || 0);
  if (exp > 0 && Date.now() / 1000 >= exp - 60 && state.auth.refresh_token) {
    try {
      const next = await refreshSession(state.cfg, state.auth.refresh_token);
      state.auth = next;
      saveJson(LS_AUTH, next);
    } catch {
      state.auth = null;
      localStorage.removeItem(LS_AUTH);
      throw new Error('Session expired. Please sign in again.');
    }
  }
  return state.auth.access_token;
}

async function withToken(fn) {
  let token = await getValidToken();
  try {
    return await fn(token);
  } catch (err) {
    if (err.status === 401 && state.auth?.refresh_token) {
      const next = await refreshSession(state.cfg, state.auth.refresh_token);
      state.auth = next;
      saveJson(LS_AUTH, next);
      return await fn(next.access_token);
    }
    throw err;
  }
}

function exportStamp() {
  return new Date().toISOString().replace(/[:.]/g, '-').slice(0, 19);
}

function buildSnapshot() {
  return {
    businessName: state.settings?.business_name || state.activeGroup?.name || 'Mini Construction Zone',
    toys: state.toys,
    sessions: state.sessions,
    payments: state.payments,
    refunds: state.refunds,
    expenses: state.expenses,
    members: state.members,
    auditLogs: state.auditLogs
  };
}

async function syncGroupsAndData() {
  if (!state.cfg || !state.auth || !navigator.onLine) return;
  try {
    setBusy(true);
    const groups = await withToken((t) => loadGroups(state.cfg, t, state.auth.user.id));
    state.groups = groups;
    if (!groups.some((g) => g.id === state.groupId)) {
      state.groupId = groups[0]?.id || '';
      localStorage.setItem(LS_GROUP, state.groupId);
    }
    state.activeGroup = groups.find((g) => g.id === state.groupId) || null;
    if (state.activeGroup) {
      const snap = await withToken((t) => loadGroupSnapshot(state.cfg, t, state.activeGroup.id));
      snap.invitations = (snap.invitations || []).slice(0, 1);
      const qrMap = loadJson(LS_QR_CACHE, {});
      if (snap.settings) {
        if (snap.settings.payment_qr_url || snap.settings.payment_upi_id || snap.settings.payment_qr_label) {
          qrMap[state.activeGroup.id] = {
            payment_qr_url: snap.settings.payment_qr_url || null,
            payment_upi_id: snap.settings.payment_upi_id || '',
            payment_qr_label: snap.settings.payment_qr_label || ''
          };
          saveJson(LS_QR_CACHE, qrMap);
        } else if (qrMap[state.activeGroup.id]) {
          snap.settings = { ...snap.settings, ...qrMap[state.activeGroup.id] };
        }
      }
      Object.assign(state, snap);
      pruneRingingSessions();
    }
  } catch (err) {
    toast(err.message);
  } finally {
    setBusy(false);
  }
}

const actions = {
  toggleApkFrame: () => {
    state.apkFrame = !state.apkFrame;
    saveJson(LS_FRAME, state.apkFrame);
    applyTheme();
    rerender();
  },
  setThemeMode: (mode) => {
    state.theme.mode = mode;
    saveJson(LS_THEME, state.theme);
    applyTheme();
    rerender();
  },
  setThemePalette: (palette) => {
    state.theme.palette = palette;
    saveJson(LS_THEME, state.theme);
    applyTheme();
    rerender();
  },
  setFontFamily: (fontFamily) => {
    state.theme.fontFamily = fontFamily;
    saveJson(LS_THEME, state.theme);
    applyTheme();
    rerender();
  },
  setFontScale: (scale, skipRerender = false) => {
    state.theme.fontScale = Math.min(MAX_FONT_SCALE, Math.max(MIN_FONT_SCALE, Number(scale) || DEFAULT_FONT_SCALE));
    saveJson(LS_THEME, state.theme);
    applyTheme();
    if (!skipRerender) rerender();
  },
  setIconScale: (scale, skipRerender = false) => {
    state.theme.iconScale = Math.min(MAX_ICON_SCALE, Math.max(MIN_ICON_SCALE, Number(scale) || DEFAULT_ICON_SCALE));
    saveJson(LS_THEME, state.theme);
    applyTheme();
    if (!skipRerender) rerender();
  },
  setIconStyle: (iconStyle) => {
    state.theme.iconStyle = iconStyle;
    saveJson(LS_THEME, state.theme);
    applyTheme();
    rerender();
  },
  setEmojiStyle: (emojiStyle) => {
    state.theme.emojiStyle = emojiStyle;
    saveJson(LS_THEME, state.theme);
    applyTheme();
    rerender();
  },
  resetAppearance: () => {
    state.theme.fontFamily = 'PLUS_JAKARTA';
    state.theme.fontScale = DEFAULT_FONT_SCALE;
    state.theme.iconScale = DEFAULT_ICON_SCALE;
    state.theme.iconStyle = 'APPLE';
    state.theme.emojiStyle = 'APPLE';
    saveJson(LS_THEME, state.theme);
    applyTheme();
    toast('Appearance reset to default.');
    rerender();
  },
  saveSupabaseConfig: (url, anonKey) => {
    if (!url || !anonKey) return toast('Enter both Supabase URL and Key.');
    if (!/^https?:\/\//i.test(url)) return toast('URL must start with https://');
    state.cfg = { url: url.replace(/\/$/, ''), anonKey };
    saveJson(LS_CFG, state.cfg);
    toast('Connected! Sign in with your account.');
    rerender();
  },
  clearSupabaseConfig: () => {
    state.cfg = null;
    state.auth = null;
    localStorage.removeItem(LS_CFG);
    localStorage.removeItem(LS_AUTH);
    rerender();
  },
  signIn: async (email, password) => {
    if (!email || !password) return toast('Enter email and password.');
    try {
      setBusy(true);
      const auth = await signIn(state.cfg, email, password);
      state.auth = auth;
      saveJson(LS_AUTH, auth);
      toast('Signed in!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  signUp: async (fullName, email, password) => {
    if (!fullName || !email || password.length < 6) return toast('Enter name, email, and 6+ char password.');
    try {
      setBusy(true);
      const auth = await signUp(state.cfg, fullName, email, password);
      if (auth?.access_token) {
        state.auth = auth;
        saveJson(LS_AUTH, auth);
        await syncGroupsAndData();
      } else {
        state.authMode = 'signin';
        toast('Account created! Confirm your email and sign in.');
      }
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  resetPassword: async (email) => {
    if (!email) return toast('Enter your account email.');
    try {
      setBusy(true);
      await sendPasswordReset(state.cfg, email);
      toast('Password reset link sent to your email.');
      state.authMode = 'signin';
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  signOut: async () => {
    try { if (state.auth?.access_token) await signOut(state.cfg, state.auth.access_token); } catch { /* noop */ }
    state.auth = null;
    state.groups = [];
    state.activeGroup = null;
    state.groupId = '';
    state.route = 'home';
    state.history = [];
    state.alertedKeys.clear();
    state.ringingSessionIds.clear();
    state.isTestAlarm = false;
    state.alarmPlaying = false;
    stopAlarmLoop();
    localStorage.removeItem(LS_AUTH);
    localStorage.removeItem(LS_GROUP);
    rerender();
  },
  createGroup: async (name) => {
    if (name.length < 2) return toast('Enter a stall / business name (2+ chars).');
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'create_business_group', { p_name: name, p_timezone: 'Asia/Kolkata' }));
      toast('Business group created!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  joinGroup: async (code) => {
    if (code.length < 6) return toast('Enter a valid invitation code.');
    try {
      setBusy(true);
      const res = await withToken((t) => callRpc(state.cfg, t, 'accept_invitation', { p_invite_code: code.toUpperCase() }));
      if (res?.group_id) { state.groupId = res.group_id; localStorage.setItem(LS_GROUP, res.group_id); }
      toast('Joined team!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  selectGroup: async (gid) => {
    state.groupId = gid;
    localStorage.setItem(LS_GROUP, gid);
    state.bizDraft = null;
    await syncGroupsAndData();
  },
  syncNow: syncGroupsAndData,
  goTab: (tabId) => {
    state.history = [];
    state.route = tabId;
    rerender();
  },
  openSub: (route) => {
    state.history.push(state.route);
    state.route = route;
    history.pushState({ route }, '', `#${route}`);
    rerender();
    if (route === 'team') actions.refreshTeam();
  },
  goBack: () => {
    state.route = state.history.pop() || 'home';
    rerender();
  },
  setSessionsFilter: (f) => { state.sessionsFilter = f; rerender(); },
  openStartSession: (toyId) => {
    state.startForm = {
      toyId: toyId || '', duration: 15, openPlay: false,
      advChoice: 0, customAdv: '', advMethod: 'CASH', showCust: false, custName: '', custPhone: ''
    };
    actions.openSub('start_session');
  },
  openSession: async (sessionId) => {
    state.detailSessionId = sessionId;
    state.sessionEvents = [];
    actions.openSub('session_detail');
    try {
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sessionId));
      if (state.route === 'session_detail' && state.detailSessionId === sessionId) rerender();
    } catch { /* ignore */ }
  },
  startSession: async ({ toyId, customerName, customerPhone, plannedMinutes, advanceAmount, advanceMethod }) => {
    try {
      setBusy(true);
      const created = await withToken((t) => callRpc(state.cfg, t, 'start_rental_session', {
        p_group_id: state.activeGroup.id,
        p_toy_id: toyId,
        p_customer_name: customerName || null,
        p_customer_phone: customerPhone || null,
        p_planned_minutes: plannedMinutes,
        p_advance_amount: advanceAmount,
        p_advance_method: advanceMethod,
        p_idempotency_key: crypto.randomUUID()
      }));
      toast('Session started!');
      await syncGroupsAndData();
      if (created?.id) {
        state.history = ['home'];
        state.detailSessionId = created.id;
        state.route = 'session_detail';
        state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, created.id)).catch(() => []);
      }
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  pauseSession: async (sid) => {
    actions.stopAlarm(sid);
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'pause_rental_session', { p_session_id: sid }));
      toast('Session paused');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  resumeSession: async (sid) => {
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'resume_rental_session', { p_session_id: sid }));
      toast('Session resumed');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  extendSession: async (sid, extraMins) => {
    actions.stopAlarm(sid);
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'extend_rental_session', { p_session_id: sid, p_extra_minutes: extraMins }));
      toast(`Extended by +${extraMins} min`);
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  stopSession: async (sid, discount, adj, reason) => {
    actions.stopAlarm(sid);
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'stop_rental_session', {
        p_session_id: sid, p_discount_amount: discount || 0, p_adjustment_amount: adj || 0, p_adjustment_reason: reason || ''
      }));
      toast('Session closed!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  stopSessionWithPayment: async (sid, amount, method, discount, adj, reason) => {
    actions.stopAlarm(sid);
    try {
      setBusy(true);
      if (Number(amount || 0) > 0) {
        await withToken((t) => callRpc(state.cfg, t, 'record_session_payment', {
          p_session_id: sid, p_amount: amount, p_payment_method: method,
          p_reference_note: 'Final settlement payment', p_idempotency_key: crypto.randomUUID()
        }));
      }
      await withToken((t) => callRpc(state.cfg, t, 'stop_rental_session', {
        p_session_id: sid, p_discount_amount: discount || 0, p_adjustment_amount: adj || 0, p_adjustment_reason: reason || ''
      }));
      toast(Number(amount || 0) > 0 ? 'Payment recorded & session closed!' : 'Session closed!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  updateSessionDetails: async (sid, details) => {
    try {
      setBusy(true);
      await withToken((t) => updateSessionDetails(state.cfg, t, sid, details));
      toast('Session details updated!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  adminUpdateClosedSession: async (sid, details) => {
    try {
      setBusy(true);
      await withToken((t) => adminUpdateClosedSession(state.cfg, t, sid, details));
      toast('Closed session updated!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  adminUpdatePayment: async (sid, paymentId, details) => {
    try {
      setBusy(true);
      await withToken((t) => adminUpdatePayment(state.cfg, t, paymentId, details));
      toast('Payment updated & balance recalculated!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  adminDeletePayment: async (sid, paymentId, reason) => {
    try {
      setBusy(true);
      await withToken((t) => adminDeletePayment(state.cfg, t, paymentId, reason));
      toast('Payment removed & balance recalculated!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  waiveSessionBalance: async (sid, reason) => {
    try {
      setBusy(true);
      const s = state.sessions.find((x) => x.id === sid);
      const cleanReason = (reason || '').trim() || 'Completed without collecting remaining amount';
      try {
        await withToken((t) => waiveSessionBalance(state.cfg, t, sid, cleanReason));
      } catch (err) {
        const msg = String(err?.message || '');
        const missingRpc = msg.includes('waive_session_balance') && (msg.toLowerCase().includes('could not find') || msg.includes('PGRST202'));
        if (!missingRpc || !s) throw err;
        const netPaid = Math.max(0, Number(s.paid_amount || 0) - Number(s.refunded_amount || 0));
        const remaining = Math.max(0, Math.round((Number(s.total_amount || 0) - netPaid) * 100) / 100);
        const remStr = remaining % 1 === 0 ? String(remaining) : remaining.toFixed(2);
        const mergedNote = (s.adjustment_reason || '').trim()
          ? `${s.adjustment_reason.trim()} • Waived ₹${remStr}: ${cleanReason}`
          : `Waived ₹${remStr}: ${cleanReason}`;
        try {
          await withToken((t) => adminUpdateClosedSession(state.cfg, t, sid, {
            customer_name: s.customer_name,
            customer_phone: s.customer_phone,
            billable_minutes: s.billable_minutes,
            subtotal_amount: s.subtotal_amount,
            discount_amount: Number(s.discount_amount || 0) + remaining,
            adjustment_amount: s.adjustment_amount,
            reason: mergedNote
          }));
        } catch {
          throw new Error('Please run 005_waive_pending_balance.sql in Supabase SQL Editor to enable completing pending sessions without payment.');
        }
      }
      toast('Session marked completed with ₹0 remaining!');
      await syncGroupsAndData();
      state.sessionEvents = await withToken((t) => loadSessionEvents(state.cfg, t, sid)).catch(() => state.sessionEvents);
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  recordPayment: async (sid, amount, method, note) => {
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'record_session_payment', {
        p_session_id: sid, p_amount: amount, p_payment_method: method, p_reference_note: note || '', p_idempotency_key: crypto.randomUUID()
      }));
      toast('Payment recorded!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  recordRefund: async (sid, amount, method, reason) => {
    try {
      setBusy(true);
      await withToken((t) => callRpc(state.cfg, t, 'record_session_refund', {
        p_session_id: sid, p_amount: amount, p_payment_method: method, p_reason: reason || '', p_idempotency_key: crypto.randomUUID()
      }));
      toast('Refund issued!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  saveToy: async (toy, isNew) => {
    try {
      setBusy(true);
      await withToken((t) => upsertToy(state.cfg, t, toy, isNew));
      toast(isNew ? 'Toy added!' : 'Toy updated!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  updateToyStatus: async (toyId, status, notes) => {
    try {
      setBusy(true);
      await withToken((t) => setToyStatus(state.cfg, t, toyId, status, notes));
      toast(`Toy marked ${status.replace('_', ' ')}`);
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  addExpense: async (exp) => {
    const payload = {
      group_id: state.activeGroup.id,
      category: exp.category,
      description: exp.description || '',
      amount: exp.amount,
      expense_date: exp.expense_date || todayKolkata(),
      payment_method: exp.payment_method || 'CASH',
      recorded_by: state.auth.user.id,
      recorded_by_name: state.auth.user.user_metadata?.full_name || state.auth.user.email.split('@')[0],
      receipt_image_url: exp.receipt_image_url || null
    };
    if (!navigator.onLine) {
      state.drafts.push({ ...payload, id: crypto.randomUUID() });
      saveJson(LS_DRAFTS, state.drafts);
      toast('Offline: saved to Drafts (not yet synced).');
      return rerender();
    }
    try {
      setBusy(true);
      await withToken((t) => insertExpense(state.cfg, t, payload));
      toast('Expense logged!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  retryDraft: async (draftId) => {
    const d = state.drafts.find((x) => x.id === draftId);
    if (!d) return;
    try {
      const { id, ...payload } = d;
      await withToken((t) => insertExpense(state.cfg, t, payload));
      state.drafts = state.drafts.filter((x) => x.id !== draftId);
      saveJson(LS_DRAFTS, state.drafts);
      toast('Draft synced!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); }
  },
  syncDrafts: async () => {
    for (const d of [...state.drafts]) await actions.retryDraft(d.id);
  },
  deleteDraft: (draftId) => {
    state.drafts = state.drafts.filter((x) => x.id !== draftId);
    saveJson(LS_DRAFTS, state.drafts);
    rerender();
  },
  refreshTeam: async () => {
    if (!state.cfg || !state.auth || !state.activeGroup || !navigator.onLine) return;
    try {
      await syncGroupsAndData();
      const caps = roleCaps(state.activeGroup.role);
      if (caps.canManageTeam && !state.invitations.length) {
        const inv = await withToken((t) => getOrCreateGroupInvite(state.cfg, t, state.activeGroup.id, state.auth.user.id, 'OPERATOR', false, generateInviteCode()));
        if (inv) { state.invitations = [inv]; rerender(); }
      }
    } catch { /* ignore */ }
  },
  ensureGroupInvite: async (role = 'OPERATOR', regenerate = false) => {
    try {
      setBusy(true);
      const code = generateInviteCode();
      const inv = await withToken((t) => getOrCreateGroupInvite(state.cfg, t, state.activeGroup.id, state.auth.user.id, role, regenerate, code));
      state.invitations = inv ? [inv] : [];
      state.inviteRolePref = role;
      toast(regenerate ? `New group invite code: ${inv.invite_code}` : 'Group invite code updated!');
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  copyInvite: async (inv) => {
    try { await navigator.clipboard.writeText(inv.invite_code); toast(`Copied ${inv.invite_code}`); } catch { toast(inv.invite_code); }
  },
  shareInvite: async (inv) => {
    const text = `Join ${state.activeGroup?.name || 'Mini Construction Zone'} as ${roleLabel(inv.role)}. Group invite code: ${inv.invite_code}`;
    if (navigator.share) {
      try { await navigator.share({ title: 'Team Invite', text }); return; } catch { /* fallback */ }
    }
    try { await navigator.clipboard.writeText(text); toast('Invite code copied!'); } catch { toast(inv.invite_code); }
  },
  updateMemberRole: async (memberId, role) => {
    try {
      setBusy(true);
      await withToken((t) => patchMemberRole(state.cfg, t, memberId, role));
      toast(`Role updated to ${roleLabel(role)}`);
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  updateMemberDisplayName: async (memberId, displayName) => {
    try {
      setBusy(true);
      await withToken((t) => updateMemberDisplayName(state.cfg, t, memberId, displayName));
      toast('Name updated!');
      await syncGroupsAndData();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  saveBusinessSettings: async (fields) => {
    try {
      setBusy(true);
      await withToken((t) => patchBusinessSettings(state.cfg, t, state.activeGroup.id, {
        business_name: fields.business_name,
        timezone: fields.timezone || 'Asia/Kolkata',
        default_pricing_method: fields.default_pricing_method,
        default_rounding_mode: fields.default_rounding_mode,
        default_increment_minutes: Number(fields.default_increment_minutes || 10),
        default_grace_minutes: Number(fields.default_grace_minutes || 0),
        default_minimum_charge: Number(fields.default_minimum_charge || 0),
        auto_backup_schedule: fields.auto_backup_schedule || 'DAILY'
      }));
      toast('Business settings saved!');
      await syncGroupsAndData();
      actions.goBack();
    } catch (e) { toast(e.message); } finally { setBusy(false); }
  },
  savePaymentQr: async (qrUrl, upiId, label) => {
    if (!state.activeGroup) return;
    const cleanUrl = qrUrl && String(qrUrl).trim() ? String(qrUrl).trim() : null;
    const cleanUpi = String(upiId || '').trim();
    const cleanLabel = String(label || '').trim();
    const qrMap = loadJson(LS_QR_CACHE, {});
    if (!cleanUrl && !cleanUpi && !cleanLabel) {
      delete qrMap[state.activeGroup.id];
    } else {
      qrMap[state.activeGroup.id] = {
        payment_qr_url: cleanUrl,
        payment_upi_id: cleanUpi,
        payment_qr_label: cleanLabel
      };
    }
    saveJson(LS_QR_CACHE, qrMap);
    state.settings = {
      ...(state.settings || { group_id: state.activeGroup.id, business_name: state.activeGroup.name }),
      payment_qr_url: cleanUrl,
      payment_upi_id: cleanUpi,
      payment_qr_label: cleanLabel
    };
    if (!navigator.onLine) {
      toast('Saved on this device (offline). Sync when online.');
      return rerender();
    }
    try {
      setBusy(true);
      await withToken((t) => updateGroupPaymentQr(state.cfg, t, state.activeGroup.id, cleanUrl, cleanUpi, cleanLabel));
      toast(cleanUrl ? 'Payment QR saved & synced to every team device!' : 'Payment QR removed for the entire team.');
      await syncGroupsAndData();
    } catch (e) {
      const msg = String(e?.message || '').toLowerCase();
      if (msg.includes('update_group_payment_qr') || msg.includes('pgrst202') || msg.includes('payment_qr_url')) {
        toast('Saved on this device. Run 006_payment_qr.sql in Supabase SQL Editor to show it everywhere.');
      } else {
        toast(e.message);
      }
    } finally {
      setBusy(false);
    }
  },
  copyText: async (text, label = 'Copied') => {
    try { await navigator.clipboard.writeText(text); toast(`${label}: ${text}`); } catch { toast(text); }
  },
  previewQr: (overrideSettings) => {
    openPaymentQrModal({ state, actions, rerender }, { title: 'Payment QR Preview', overrideSettings });
  },
  stopAlarm: (sid = null) => {
    if (sid) {
      state.ringingSessionIds.delete(sid);
    } else {
      state.ringingSessionIds.clear();
      state.isTestAlarm = false;
    }
    if (state.ringingSessionIds.size === 0 && !state.isTestAlarm) {
      state.alarmPlaying = false;
      stopAlarmLoop();
    }
    renderAlarmBanner();
    const modalOpen = document.getElementById('modal-root')?.innerHTML !== '';
    if (!modalOpen && (state.route === 'payment_qr' || state.route === 'session_detail')) {
      rerender();
    }
  },
  updateAlarmPrefs: (patch, skipRerender = false) => {
    state.alarmPrefs = {
      ...DEFAULT_ALARM_PREFS,
      ...state.alarmPrefs,
      ...patch
    };
    state.alarmPrefs.volumePercent = Math.min(100, Math.max(10, Number(state.alarmPrefs.volumePercent) || 100));
    saveJson(LS_ALARM_PREFS, state.alarmPrefs);
    renderAlarmBanner();
    if (!skipRerender) rerender();
  },
  previewAlarmTone: (toneId) => {
    actions.updateAlarmPrefs({ tone: toneId }, true);
    state.isTestAlarm = true;
    previewAlarmTone(toneId, state.alarmPrefs, (playing) => {
      state.alarmPlaying = playing;
      if (!playing) state.isTestAlarm = false;
      renderAlarmBanner();
      const modalOpen = document.getElementById('modal-root')?.innerHTML !== '';
      if (!modalOpen && state.route === 'payment_qr') rerender();
    });
    renderAlarmBanner();
    if (state.route === 'payment_qr') rerender();
  },
  testAlarm: () => {
    if (state.alarmPlaying) {
      actions.stopAlarm(null);
      toast('Alarm stopped.');
      return;
    }
    state.isTestAlarm = true;
    const toneMeta = getAlarmToneMeta(state.alarmPrefs.tone);
    const volLbl = state.alarmPrefs.maxVolumeBoost ? 'MAX BOOST' : `${state.alarmPrefs.volumePercent}%`;
    startAlarmLoop(4, (playing) => {
      state.alarmPlaying = playing;
      if (!playing) state.isTestAlarm = false;
      renderAlarmBanner();
      const modalOpen = document.getElementById('modal-root')?.innerHTML !== '';
      if (!modalOpen && state.route === 'payment_qr') rerender();
    }, () => state.alarmPrefs);
    toast(`Playing ${toneMeta.label} (${volLbl})… Tap Stop Alarm to silence.`);
    renderAlarmBanner();
    if (state.route === 'payment_qr') rerender();
  },
  setBackupSchedule: async (sched) => {
    if (!state.activeGroup) return;
    try {
      await withToken((t) => patchBusinessSettings(state.cfg, t, state.activeGroup.id, { auto_backup_schedule: sched }));
      if (state.settings) state.settings.auto_backup_schedule = sched;
      toast(`Backup schedule set to ${sched}`);
      rerender();
    } catch (e) { toast(e.message); }
  },
  exportCsv: async () => {
    try {
      const fileName = downloadCsvExport(buildSnapshot(), exportStamp());
      await withToken((t) => insertBackupLog(state.cfg, t, {
        group_id: state.activeGroup.id, backup_type: 'MANUAL_CSV', status: 'SUCCESS',
        file_name: fileName, destination: 'WEB_DOWNLOAD', created_by: state.auth.user.id
      })).catch(() => {});
      toast(`Downloaded ${fileName}`);
      await syncGroupsAndData();
    } catch (e) { toast(e.message); }
  },
  exportExcel: async () => {
    try {
      const fileName = downloadExcelExport(buildSnapshot(), exportStamp());
      await withToken((t) => insertBackupLog(state.cfg, t, {
        group_id: state.activeGroup.id, backup_type: 'MANUAL_XLSX', status: 'SUCCESS',
        file_name: fileName, destination: 'WEB_DOWNLOAD', created_by: state.auth.user.id
      })).catch(() => {});
      toast(`Downloaded ${fileName} (7 sheets)`);
      await syncGroupsAndData();
    } catch (e) { toast(e.message); }
  }
};

function renderChrome(show) {
  const rail = document.getElementById('nav-rail');
  const bottom = document.getElementById('bottom-nav');
  if (!show) {
    rail.classList.add('hidden');
    bottom.classList.add('hidden');
    return;
  }
  rail.classList.remove('hidden');
  bottom.classList.remove('hidden');

  rail.innerHTML = '';
  rail.appendChild(el('div', { class: 'rail-brand' }, [vehicleBadge('Excavator', 'sm')]));
  bottom.innerHTML = '';

  TOP_TABS.forEach((tab) => {
    const active = state.route === tab.id;
    const makeItem = () => el('button', {
      class: `nav-item ${active ? 'active' : ''}`,
      onClick: () => actions.goTab(tab.id)
    }, [
      el('div', { class: 'nav-pill' }, [iconSvg(tab.id, 21)]),
      el('span', { text: tab.label })
    ]);
    rail.appendChild(makeItem());
    bottom.appendChild(makeItem());
  });
}

function rerender(preserveFocus = false) {
  applyTheme();
  const app = document.getElementById('app');
  const activeEl = preserveFocus ? document.activeElement : null;
  const cursor = preserveFocus && activeEl?.selectionStart != null ? activeEl.selectionStart : null;
  const ctx = { state, actions, rerender };

  app.innerHTML = '';
  app.classList.remove('auth-shell');

  if (!state.cfg) {
    app.classList.add('auth-shell');
    renderChrome(false);
    renderAlarmBanner();
    renderSetup(ctx).forEach((n) => n && app.appendChild(n));
    return;
  }
  if (!state.auth) {
    app.classList.add('auth-shell');
    renderChrome(false);
    renderAlarmBanner();
    renderAuth(ctx).forEach((n) => n && app.appendChild(n));
    return;
  }
  if (!state.activeGroup) {
    renderChrome(false);
    renderAlarmBanner();
    renderGroupOnboarding(ctx).forEach((n) => n && app.appendChild(n));
    return;
  }

  const showChrome = TOP_TABS.some((t) => t.id === state.route);
  renderChrome(showChrome);
  renderAlarmBanner();

  const views = {
    home: renderDashboard,
    sessions: renderSessions,
    toys: renderToys,
    reports: renderReports,
    settings: renderSettings,
    start_session: renderStartSession,
    session_detail: renderSessionDetail,
    expenses: renderExpenses,
    team: renderTeam,
    backup: renderBackup,
    business: renderBusinessSettings,
    audit: renderAuditLogs,
    appearance: renderAppearance,
    payment_qr: renderPaymentQr
  };
  const nodes = (views[state.route] || renderDashboard)(ctx) || [];
  nodes.forEach((n) => n && app.appendChild(n));

  if (preserveFocus && state.route === 'toys') {
    const inp = app.querySelector('input');
    if (inp) { inp.focus(); if (cursor != null) inp.setSelectionRange(cursor, cursor); }
  }
}

// Browser / mobile back button support
window.addEventListener('popstate', () => {
  if (state.history.length > 0) { state.route = state.history.pop(); rerender(); }
});
window.addEventListener('online', () => { state.online = true; rerender(); syncGroupsAndData(); });
window.addEventListener('offline', () => { state.online = false; rerender(); });
window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);

function pruneRingingSessions() {
  if (!state.ringingSessionIds.size) return;
  for (const id of [...state.ringingSessionIds]) {
    const s = state.sessions.find((x) => x.id === id);
    const pm = Number(s?.planned_minutes || 0);
    if (!s || s.status !== 'ACTIVE' || pm <= 0 || calculateBill(s, state.nowMs).sec < pm * 60) {
      state.ringingSessionIds.delete(id);
    }
  }
  if (state.ringingSessionIds.size === 0 && !state.isTestAlarm && state.alarmPlaying) {
    state.alarmPlaying = false;
    stopAlarmLoop();
  }
}

function renderAlarmBanner() {
  const banner = document.getElementById('alarm-banner');
  if (!banner) return;
  if (!state.auth || !state.activeGroup || (!state.isTestAlarm && state.ringingSessionIds.size === 0)) {
    banner.classList.add('hidden');
    banner.innerHTML = '';
    return;
  }

  banner.classList.remove('hidden');
  banner.innerHTML = '';

  const flashCls = state.alarmPrefs.redAlertFlash ? 'red-alert-flash' : '';

  if (state.isTestAlarm && state.ringingSessionIds.size === 0) {
    const toneMeta = getAlarmToneMeta(state.alarmPrefs.tone);
    const volLbl = state.alarmPrefs.maxVolumeBoost ? 'MAX BOOST' : `${state.alarmPrefs.volumePercent}%`;
    banner.appendChild(el('div', { class: `alarm-banner-card ${flashCls}`.trim() }, [
      el('div', { class: 'alarm-banner-head' }, [
        el('div', { class: 'alarm-banner-title' }, [
          el('span', { class: 'alarm-bell-wrap' }, [iconSvg('bell', 22)]),
          el('div', { style: 'min-width:0' }, [
            el('div', { class: 'alarm-banner-kicker', text: 'RED ALERT • SOUND TEST' }),
            el('div', { class: 'alarm-banner-name', text: `${toneMeta.label} • ${volLbl}` })
          ])
        ]),
        el('button', {
          class: 'btn alarm-stop-btn sm',
          onClick: () => actions.stopAlarm(null)
        }, [iconSvg('bellOff', 16), 'Stop Alarm'])
      ])
    ]));
    return;
  }

  const ringing = [...state.ringingSessionIds]
    .map((id) => state.sessions.find((s) => s.id === id))
    .filter(Boolean);
  if (!ringing.length) {
    banner.classList.add('hidden');
    return;
  }

  const primary = ringing.find((s) => s.id === state.detailSessionId) || ringing[0];
  const moreCount = Math.max(0, ringing.length - 1);
  const calc = calculateBill(primary, state.nowMs);
  const planned = Number(primary.planned_minutes || 0);
  const overtimeSec = Math.max(0, calc.sec - planned * 60);
  const caps = roleCaps(state.activeGroup?.role);

  banner.appendChild(el('div', { class: `alarm-banner-card ${flashCls}`.trim() }, [
    el('div', { class: 'alarm-banner-head' }, [
      el('div', { class: 'alarm-banner-title' }, [
        el('span', { class: 'alarm-bell-wrap' }, [iconSvg('bell', 22)]),
        el('div', { style: 'min-width:0;flex:1' }, [
          el('span', { class: 'alarm-badge-pill', text: moreCount > 0 ? `TOY TIME UP! (+${moreCount} more)` : 'TOY TIME UP!' }),
          el('div', { class: 'alarm-banner-name', style: 'margin-top:3px', text: `${primary.snap_toy_name} • ${primary.customer_name || 'Walk-in'} • ${fmtInr(calc.total)}` })
        ])
      ]),
      el('span', { class: 'alarm-banner-overtime', text: `+${fmtClock(overtimeSec)}` })
    ]),
    el('div', { class: 'alarm-banner-actions' }, [
      el('button', {
        class: 'btn alarm-stop-btn',
        onClick: () => actions.stopAlarm(moreCount > 0 ? null : primary.id)
      }, [iconSvg('bellOff', 16), moreCount > 0 ? 'Stop All' : 'Stop Alarm']),
      caps.canOperateSessions ? el('button', {
        class: 'btn alarm-pause-btn',
        text: 'Pause',
        onClick: () => actions.pauseSession(primary.id)
      }) : null,
      caps.canOperateSessions ? el('button', {
        class: 'btn alarm-end-btn',
        text: 'Stop',
        onClick: () => { actions.stopAlarm(primary.id); actions.openSession(primary.id); }
      }) : null
    ]),
    caps.canOperateSessions ? el('div', { class: 'alarm-extend-row' }, [
      el('span', { class: 'lbl', text: 'Extend:' }),
      ...[5, 10, 15, 30].map((m) => el('button', {
        class: 'alarm-ext-chip',
        text: `+${m}m`,
        onClick: () => actions.extendSession(primary.id, m)
      }))
    ]) : null
  ]));
}

// 1-second live timer tick & looping escalating completion alarm
setInterval(() => {
  if (!state.auth || !state.activeGroup) return;
  state.nowMs = Date.now();
  pruneRingingSessions();
  let newlyExpired = false;
  state.sessions.filter((s) => isLiveStatus(s.status) && s.status === 'ACTIVE' && Number(s.planned_minutes || 0) > 0).forEach((s) => {
    const sec = calculateBill(s, state.nowMs).sec;
    const key = `${s.id}:${s.planned_minutes}`;
    if (sec >= Number(s.planned_minutes) * 60 && !state.alertedKeys.has(key)) {
      state.alertedKeys.add(key);
      state.ringingSessionIds.add(s.id);
      newlyExpired = true;
      toast(`🔴 Time's up for ${s.snap_toy_name}!`);
    }
  });
  if (newlyExpired && !state.alarmPlaying) {
    startAlarmLoop(state.alarmPrefs.repeatCycles || 12, (playing) => {
      state.alarmPlaying = playing;
      if (!playing) state.isTestAlarm = false;
      renderAlarmBanner();
      const modalOpen = document.getElementById('modal-root')?.innerHTML !== '';
      if (!modalOpen && state.route === 'payment_qr') rerender();
    }, () => state.alarmPrefs);
  }
  renderAlarmBanner();
  const modalOpen = document.getElementById('modal-root').innerHTML !== '';
  if (!modalOpen && (state.route === 'home' || state.route === 'sessions' || state.route === 'session_detail')) {
    rerender();
  }
}, 1000);

if ('serviceWorker' in navigator) {
  navigator.serviceWorker.register('./sw.js').catch(() => {});
}

rerender();
if (state.cfg && state.auth) syncGroupsAndData();
