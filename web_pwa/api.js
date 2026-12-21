// Supabase REST & RPC wrapper for Mini Construction Zone PWA

export async function apiRequest(cfg, path, opts = {}) {
  const { method = 'GET', body, token, prefer } = opts;
  const headers = {
    apikey: cfg.anonKey,
    'Content-Type': 'application/json'
  };
  if (token) headers.Authorization = `Bearer ${token}`;
  if (prefer) headers.Prefer = prefer;

  const url = `${cfg.url.replace(/\/$/, '')}${path}`;
  const resp = await fetch(url, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body)
  });

  const raw = await resp.text();
  let parsed = null;
  if (raw) {
    try { parsed = JSON.parse(raw); } catch { parsed = null; }
  }
  if (!resp.ok) {
    const detail = parsed?.error_description || parsed?.message || parsed?.msg || parsed?.error || raw || `HTTP ${resp.status}`;
    const err = new Error(detail);
    err.status = resp.status;
    throw err;
  }
  return parsed;
}

export const callRpc = (cfg, token, fnName, args) =>
  apiRequest(cfg, `/rest/v1/rpc/${fnName}`, { method: 'POST', token, body: args });

export const signIn = (cfg, email, password) =>
  apiRequest(cfg, '/auth/v1/token?grant_type=password', {
    method: 'POST',
    body: { email: email.trim(), password }
  });

export const signUp = (cfg, fullName, email, password) =>
  apiRequest(cfg, '/auth/v1/signup', {
    method: 'POST',
    body: { email: email.trim(), password, data: { full_name: fullName.trim() } }
  });

export const refreshSession = (cfg, refreshToken) =>
  apiRequest(cfg, '/auth/v1/token?grant_type=refresh_token', {
    method: 'POST',
    body: { refresh_token: refreshToken }
  });

export const sendPasswordReset = (cfg, email) =>
  apiRequest(cfg, '/auth/v1/recover', {
    method: 'POST',
    body: { email: email.trim() }
  });

export async function signOut(cfg, token) {
  try { await apiRequest(cfg, '/auth/v1/logout', { method: 'POST', token }); } catch { /* noop */ }
}

export async function loadGroups(cfg, token, userId) {
  const q = encodeURIComponent(userId);
  const rows = await apiRequest(
    cfg,
    `/rest/v1/group_members?user_id=eq.${q}&is_active=eq.true&select=group_id,role,groups(id,name,created_by,created_at)`,
    { token }
  );
  return (rows || []).filter((r) => r.groups).map((r) => ({
    id: r.groups.id,
    name: r.groups.name || 'Mini Construction Zone',
    role: r.role || 'VIEWER',
    created_by: r.groups.created_by,
    created_at: r.groups.created_at
  }));
}

export async function loadGroupSnapshot(cfg, token, groupId) {
  const gid = encodeURIComponent(groupId);
  const get = (path) => apiRequest(cfg, path, { token });
  const [toys, sessions, payments, refunds, expenses, members, invitations, settingsRows, auditLogs, backupLogs] =
    await Promise.all([
      get(`/rest/v1/toys?group_id=eq.${gid}&is_archived=eq.false&order=toy_code.asc,name.asc`),
      get(`/rest/v1/sessions?group_id=eq.${gid}&order=started_at.desc&limit=500`),
      get(`/rest/v1/payments?group_id=eq.${gid}&order=paid_at.desc&limit=1000`),
      get(`/rest/v1/refunds?group_id=eq.${gid}&order=refunded_at.desc&limit=500`),
      get(`/rest/v1/expenses?group_id=eq.${gid}&order=expense_date.desc,created_at.desc&limit=500`),
      get(`/rest/v1/group_members?group_id=eq.${gid}&order=role.asc,display_name.asc`),
      get(`/rest/v1/invitations?group_id=eq.${gid}&accepted_at=is.null&order=created_at.desc`).catch(() => []),
      get(`/rest/v1/business_settings?group_id=eq.${gid}&limit=1`),
      get(`/rest/v1/audit_logs?group_id=eq.${gid}&order=created_at.desc&limit=200`),
      get(`/rest/v1/backup_logs?group_id=eq.${gid}&order=created_at.desc&limit=100`)
    ]);
  return {
    toys: toys || [],
    sessions: sessions || [],
    payments: payments || [],
    refunds: refunds || [],
    expenses: expenses || [],
    members: members || [],
    invitations: invitations || [],
    settings: settingsRows?.[0] || null,
    auditLogs: auditLogs || [],
    backupLogs: backupLogs || []
  };
}

export const loadSessionEvents = async (cfg, token, sessionId) =>
  (await apiRequest(cfg, `/rest/v1/session_events?session_id=eq.${encodeURIComponent(sessionId)}&order=event_at.asc`, { token })) || [];

export async function upsertToy(cfg, token, toy, isNew) {
  const row = {
    group_id: toy.group_id,
    toy_code: toy.toy_code.trim().toUpperCase(),
    name: toy.name.trim(),
    category: toy.category.trim() || 'Excavator',
    description: (toy.description || '').trim(),
    image_url: toy.image_url || null,
    pricing_method: toy.pricing_method,
    rental_rate: Number(toy.rental_rate || 0),
    minimum_charge: Number(toy.minimum_charge || 0),
    billing_increment_minutes: Number(toy.billing_increment_minutes || 10),
    grace_period_minutes: Number(toy.grace_period_minutes || 0),
    rounding_mode: toy.rounding_mode || 'ROUND_UP',
    fixed_package_minutes: toy.pricing_method === 'FIXED_PACKAGE' ? (Number(toy.fixed_package_minutes) || 30) : null,
    status: toy.status || 'AVAILABLE',
    maintenance_notes: (toy.maintenance_notes || '').trim()
  };
  return isNew
    ? apiRequest(cfg, '/rest/v1/toys', { method: 'POST', token, body: row, prefer: 'return=representation' })
    : apiRequest(cfg, `/rest/v1/toys?id=eq.${encodeURIComponent(toy.id)}`, { method: 'PATCH', token, body: row, prefer: 'return=representation' });
}

export const setToyStatus = (cfg, token, toyId, status, maintenanceNotes = '') =>
  apiRequest(cfg, `/rest/v1/toys?id=eq.${encodeURIComponent(toyId)}`, {
    method: 'PATCH',
    token,
    body: { status, maintenance_notes: maintenanceNotes.trim() }
  });

export const insertExpense = (cfg, token, exp) =>
  apiRequest(cfg, '/rest/v1/expenses', { method: 'POST', token, body: exp, prefer: 'return=representation' });

export const insertInvitation = (cfg, token, row) =>
  apiRequest(cfg, '/rest/v1/invitations', { method: 'POST', token, body: row, prefer: 'return=representation' });

export async function getOrCreateGroupInvite(cfg, token, groupId, userId, role, regenerate, fallbackCode) {
  try {
    return await callRpc(cfg, token, 'get_or_create_group_invite', {
      p_group_id: groupId,
      p_role: role || 'OPERATOR',
      p_regenerate: Boolean(regenerate)
    });
  } catch {
    if (!regenerate) {
      const existing = await apiRequest(
        cfg,
        `/rest/v1/invitations?group_id=eq.${encodeURIComponent(groupId)}&accepted_at=is.null&order=created_at.desc&limit=1`,
        { token }
      ).catch(() => []);
      if (existing?.[0]) return existing[0];
    }
    await apiRequest(
      cfg,
      `/rest/v1/invitations?group_id=eq.${encodeURIComponent(groupId)}&accepted_at=is.null`,
      { method: 'DELETE', token }
    ).catch(() => {});
    const created = await insertInvitation(cfg, token, {
      group_id: groupId,
      invited_by: userId,
      role: role || 'OPERATOR',
      invite_code: fallbackCode
    });
    return Array.isArray(created) ? created[0] : created;
  }
}

export const updateMemberDisplayName = (cfg, token, memberId, displayName) =>
  callRpc(cfg, token, 'update_member_display_name', {
    p_member_id: memberId,
    p_display_name: displayName.trim()
  });

export const updateSessionDetails = (cfg, token, sessionId, details) =>
  callRpc(cfg, token, 'update_rental_session_details', {
    p_session_id: sessionId,
    p_customer_name: (details.customer_name || '').trim() || 'Walk-in Customer',
    p_customer_phone: (details.customer_phone || '').trim() || null,
    p_planned_minutes: details.planned_minutes ? Number(details.planned_minutes) : null,
    p_notes: (details.notes || '').trim()
  });

export const adminUpdateClosedSession = (cfg, token, sessionId, details) =>
  callRpc(cfg, token, 'admin_update_closed_session', {
    p_session_id: sessionId,
    p_customer_name: (details.customer_name || '').trim() || 'Walk-in Customer',
    p_customer_phone: (details.customer_phone || '').trim() || null,
    p_billable_minutes: Math.max(0, Math.floor(Number(details.billable_minutes || 0))),
    p_subtotal_amount: Math.max(0, Number(details.subtotal_amount || 0)),
    p_discount_amount: Math.max(0, Number(details.discount_amount || 0)),
    p_adjustment_amount: Number(details.adjustment_amount || 0),
    p_reason: (details.reason || '').trim()
  });

export const adminUpdatePayment = (cfg, token, paymentId, details) =>
  callRpc(cfg, token, 'admin_update_payment', {
    p_payment_id: paymentId,
    p_amount: Number(details.amount || 0),
    p_payment_method: details.payment_method || 'CASH',
    p_payment_type: details.payment_type || 'PARTIAL',
    p_reference_note: (details.reference_note || '').trim()
  });

export const adminDeletePayment = (cfg, token, paymentId, reason = '') =>
  callRpc(cfg, token, 'admin_delete_payment', {
    p_payment_id: paymentId,
    p_reason: (reason || '').trim()
  });

export const waiveSessionBalance = (cfg, token, sessionId, reason = '') =>
  callRpc(cfg, token, 'waive_session_balance', {
    p_session_id: sessionId,
    p_reason: (reason || '').trim()
  });

export const patchMemberRole = (cfg, token, memberId, role) =>
  apiRequest(cfg, `/rest/v1/group_members?id=eq.${encodeURIComponent(memberId)}`, {
    method: 'PATCH', token, body: { role }
  });

export const patchBusinessSettings = (cfg, token, groupId, fields) =>
  apiRequest(cfg, `/rest/v1/business_settings?group_id=eq.${encodeURIComponent(groupId)}`, {
    method: 'PATCH', token, body: fields
  });

export const updateGroupPaymentQr = (cfg, token, groupId, qrUrl, upiId, label) =>
  callRpc(cfg, token, 'update_group_payment_qr', {
    p_group_id: groupId,
    p_qr_url: qrUrl && qrUrl.trim() ? qrUrl.trim() : null,
    p_upi_id: (upiId || '').trim(),
    p_qr_label: (label || '').trim()
  });

export const insertBackupLog = (cfg, token, entry) =>
  apiRequest(cfg, '/rest/v1/backup_logs', { method: 'POST', token, body: entry });
