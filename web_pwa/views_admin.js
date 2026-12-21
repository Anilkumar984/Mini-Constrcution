// Setup, Auth, Group Onboarding, Reports, Settings, Expenses, Team, Backup, Business Rules & Audit Logs
import {
  ALARM_REPEATS, ALARM_TONES, BACKUP_SCHEDULES, DEFAULT_ALARM_PREFS, DEFAULT_FONT_SCALE, DEFAULT_ICON_SCALE,
  EMOJI_STYLES, EXPENSE_CATEGORIES, FONT_FAMILIES, ICON_STYLES, MAX_FONT_SCALE, MAX_ICON_SCALE,
  MIN_FONT_SCALE, MIN_ICON_SCALE, PALETTES, PAYMENT_METHODS, PRICING_METHODS, ROLE_META, ROUNDING_MODES,
  compressImageToQrDataUrl, computeDashboard, computeReport, el, emojiBadge, fmtDateTime,
  fmtInr, iconSvg, memberName, pricingIncrement, roleCaps, roleDescription, roleLabel,
  sessionOperatorName, todayKolkata, vehicleBadge
} from './utils.js';

function subTopBar(title, onBack, trailing = null) {
  return el('div', { class: 'sub-topbar' }, [
    el('button', { class: 'icon-btn', 'aria-label': 'Back', onClick: onBack }, [iconSvg('back', 22)]),
    el('h1', { text: title }),
    trailing
  ]);
}

function kvRow(k, v, cls = '') {
  return el('div', { class: 'kv-row' }, [
    el('span', { class: 'k', text: k }),
    el('span', { class: `v ${cls}`.trim(), text: v })
  ]);
}

export function renderSetup(ctx) {
  const { state, actions } = ctx;
  const urlIn = el('input', { placeholder: 'https://your-project.supabase.co', value: state.cfg?.url || '' });
  const keyIn = el('input', { placeholder: 'sb_publishable_... or anon key', value: state.cfg?.anonKey || '' });
  return [
    el('div', { class: 'auth-hero' }, [
      el('div', { class: 'auth-hero-art' }, [vehicleBadge('Excavator', 'lg')]),
      el('span', { class: 'pill amber', style: 'width:fit-content', text: 'LIVE TEAM SYNC' }),
      el('h1', { text: 'Mini Construction Zone' }),
      el('p', { text: 'Connect to the same Supabase database as your Android APK.' })
    ]),
    el('div', { class: 'auth-body' }, [
      el('div', { class: 'card' }, [
        el('label', { text: 'Supabase Project URL' }), urlIn,
        el('label', { text: 'Supabase Publishable / Anon Key' }), keyIn,
        el('div', { class: 'notice', text: 'Stored only in this device browser. Never hardcoded in source code.' }),
        el('button', {
          class: 'btn lg block mt-12', text: 'Save & Continue',
          onClick: () => actions.saveSupabaseConfig(urlIn.value.trim(), keyIn.value.trim())
        })
      ])
    ])
  ];
}

export function renderAuth(ctx) {
  const { state, actions } = ctx;
  const mode = state.authMode || 'signin'; // signin | register | reset
  const nameIn = el('input', { placeholder: 'Full Name', value: state.authDraft?.name || '', onInput: (e) => { state.authDraft.name = e.target.value; } });
  const emailIn = el('input', { type: 'email', placeholder: 'Email Address', value: state.authDraft?.email || '', onInput: (e) => { state.authDraft.email = e.target.value; } });
  const passIn = el('input', { type: state.showPass ? 'text' : 'password', placeholder: 'Password', value: state.authDraft?.pass || '', onInput: (e) => { state.authDraft.pass = e.target.value; } });

  return [
    el('div', { class: 'auth-hero' }, [
      el('span', { class: 'pill amber', style: 'width:fit-content', text: 'LIVE TEAM SYNC' }),
      el('h1', { text: 'Mini Construction Zone' }),
      el('p', { text: 'RC Toy Rental Timer & Billing — Web PWA + Android APK' })
    ]),
    el('div', { class: 'auth-body' }, [
      el('div', { class: 'segmented' }, [
        el('button', { class: `seg-btn ${mode === 'signin' ? 'active' : ''}`, text: 'Sign In', onClick: () => { state.authMode = 'signin'; ctx.rerender(); } }),
        el('button', { class: `seg-btn ${mode === 'register' ? 'active' : ''}`, text: 'Register', onClick: () => { state.authMode = 'register'; ctx.rerender(); } })
      ]),
      el('div', { class: 'card' }, [
        mode === 'reset' ? el('div', {}, [
          el('div', { style: 'font-weight:800;font-size:18px', text: 'Reset Password' }),
          el('p', { class: 'muted', style: 'font-size:13px', text: 'Enter your account email and we will send a Supabase password reset link.' })
        ]) : null,
        mode === 'register' ? el('div', {}, [el('label', { text: 'Full Name' }), nameIn]) : null,
        el('label', { text: 'Email Address' }), emailIn,
        mode !== 'reset' ? el('div', {}, [
          el('label', { text: 'Password' }),
          el('div', { style: 'display:flex;gap:6px;align-items:center' }, [
            passIn,
            el('button', { class: 'btn outline sm', type: 'button', text: state.showPass ? 'Hide' : 'Show', onClick: () => { state.showPass = !state.showPass; ctx.rerender(); } })
          ])
        ]) : null,
        el('button', {
          class: 'btn lg block mt-12', disabled: state.busy,
          text: mode === 'signin' ? 'Sign In' : (mode === 'register' ? 'Create Account' : 'Send Reset Link'),
          onClick: () => {
            if (mode === 'signin') actions.signIn(emailIn.value.trim(), passIn.value);
            else if (mode === 'register') actions.signUp(nameIn.value.trim(), emailIn.value.trim(), passIn.value);
            else actions.resetPassword(emailIn.value.trim());
          }
        }),
        el('div', { style: 'text-align:center;margin-top:6px' }, [
          mode === 'signin'
            ? el('button', { class: 'btn text-btn', text: 'Forgot password?', onClick: () => { state.authMode = 'reset'; ctx.rerender(); } })
            : (mode === 'reset' ? el('button', { class: 'btn text-btn', text: 'Back to Sign In', onClick: () => { state.authMode = 'signin'; ctx.rerender(); } }) : null)
        ])
      ]),
      el('button', { class: 'btn outline block mt-8', text: 'Change Supabase URL / Key', onClick: actions.clearSupabaseConfig })
    ])
  ];
}

export function renderGroupOnboarding(ctx) {
  const { state, actions } = ctx;
  const gIn = el('input', { placeholder: 'e.g. Mini Construction Zone - Mall Bay' });
  const cIn = el('input', { placeholder: '8-character invitation code', onInput: (e) => { e.target.value = e.target.value.toUpperCase().slice(0, 12); } });
  return [
    el('div', { class: 'topbar' }, [
      el('div', {}, [
        el('h1', { text: 'Set Up Your Zone' }),
        el('div', { class: 'sub-row', text: `Signed in as ${state.auth?.user?.email || ''}` })
      ]),
      el('button', { class: 'btn text-btn', text: 'Sign Out', onClick: actions.signOut })
    ]),
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:18px', text: 'Create New Business Group' }),
      el('p', { class: 'muted', style: 'font-size:13px', text: 'You will become OWNER with full control over toys, pricing, team roles, payments, and backups.' }),
      el('label', { text: 'Business / Stall Name' }), gIn,
      el('button', { class: 'btn block mt-12', text: 'Create Business Group', onClick: () => actions.createGroup(gIn.value.trim()) })
    ]),
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:18px', text: 'Join Existing Team' }),
      el('p', { class: 'muted', style: 'font-size:13px', text: 'Enter the 8-character invitation code shared by your Owner or Admin.' }),
      el('label', { text: 'Invitation Code' }), cIn,
      el('button', { class: 'btn outline block mt-12', text: 'Join Team', onClick: () => actions.joinGroup(cIn.value.trim()) })
    ])
  ];
}

function breakdownCard(title, rows) {
  const max = rows.length ? Math.max(...rows.map((r) => r.amount), 1) : 1;
  return el('div', { class: 'card' }, [
    el('div', { style: 'font-weight:800;margin-bottom:10px', text: title }),
    !rows.length ? el('div', { class: 'muted', style: 'font-size:13px', text: 'No collections in this period.' })
      : el('div', {}, rows.map((r) => el('div', { style: 'margin-bottom:10px' }, [
        el('div', { style: 'display:flex;justify-content:space-between;font-size:13px' }, [
          el('span', { text: `${r.label} (${r.count})` }),
          el('span', { class: 'mono', style: 'font-weight:700', text: fmtInr(r.amount) })
        ]),
        el('div', { class: 'prog-track' }, [
          el('div', { class: 'prog-fill', style: `width:${Math.min(100, Math.max(2, (r.amount / max) * 100))}%` })
        ])
      ])))
  ]);
}

export function renderReports(ctx) {
  const { state, actions } = ctx;
  const period = state.reportPeriod || 'DAILY';
  const rStart = state.reportStartDate || todayKolkata();
  const rEnd = state.reportEndDate || rStart;
  const rep = computeReport(state, period, rStart, rEnd);
  const tab = state.reportTab || 'SUMMARY';
  const rangeLabel = rep.startDate === rep.endDate ? rep.startDate : `${rep.startDate} to ${rep.endDate}`;
  const sessionMap = Object.fromEntries(state.sessions.map((s) => [s.id, s]));

  const fromIn = el('input', {
    type: 'date',
    value: rep.startDate,
    onChange: (e) => {
      const val = e.target.value;
      if (!val) return;
      state.reportPeriod = 'CUSTOM';
      state.reportStartDate = val;
      if (!state.reportEndDate || state.reportEndDate < val) state.reportEndDate = val;
      ctx.rerender();
    }
  });
  const toIn = el('input', {
    type: 'date',
    value: rep.endDate,
    onChange: (e) => {
      const val = e.target.value;
      if (!val) return;
      state.reportPeriod = 'CUSTOM';
      state.reportEndDate = val;
      if (!state.reportStartDate || state.reportStartDate > val) state.reportStartDate = val;
      ctx.rerender();
    }
  });

  const out = [
    el('div', { class: 'section-head' }, [
      el('div', {}, [
        el('h2', { text: 'Reports & History' }),
        el('div', { class: 'sub', text: `${rangeLabel} (IST)` })
      ])
    ]),
    el('div', { class: 'chip-row mb-8' }, [
      ['DAILY', 'Today'], ['YESTERDAY', 'Yesterday'], ['WEEKLY', '7 Days'], ['MONTHLY', '30 Days'], ['CUSTOM', 'Custom']
    ].map(([id, label]) => el('button', {
      class: `chip ${period === id ? 'selected' : ''}`, text: label,
      onClick: () => {
        state.reportPeriod = id;
        if (id === 'CUSTOM') {
          state.reportStartDate = rep.startDate;
          state.reportEndDate = rep.endDate;
        }
        ctx.rerender();
      }
    }))),
    el('div', { class: 'card', style: 'padding:12px' }, [
      el('div', { class: 'grid-2' }, [
        el('div', {}, [el('label', { style: 'margin-top:0', text: 'From Date' }), fromIn]),
        el('div', {}, [el('label', { style: 'margin-top:0', text: 'To Date' }), toIn])
      ]),
      el('div', { class: 'chip-row mt-8' }, [
        el('button', {
          class: 'chip', text: 'Same Single Date (To = From)',
          onClick: () => {
            state.reportPeriod = 'CUSTOM';
            state.reportStartDate = rep.startDate;
            state.reportEndDate = rep.startDate;
            ctx.rerender();
          }
        })
      ])
    ]),
    el('div', { class: 'chip-row mb-8' }, [
      el('button', { class: `chip ${tab === 'SUMMARY' ? 'selected' : ''}`, text: 'Summary', onClick: () => { state.reportTab = 'SUMMARY'; ctx.rerender(); } }),
      el('button', { class: `chip ${tab === 'SESSIONS' ? 'selected' : ''}`, text: `Sessions (${rep.sessions.length})`, onClick: () => { state.reportTab = 'SESSIONS'; ctx.rerender(); } }),
      el('button', { class: `chip ${tab === 'PAYMENTS' ? 'selected' : ''}`, text: `Payments (${rep.payments.length})`, onClick: () => { state.reportTab = 'PAYMENTS'; ctx.rerender(); } })
    ])
  ];

  if (tab === 'SUMMARY') {
    out.push(
      el('div', { class: 'card' }, [
        el('div', { style: 'display:flex;justify-content:space-between;align-items:flex-start;margin-bottom:10px' }, [
          el('div', {}, [
            el('div', { class: 'muted', style: 'font-size:12px', text: 'Net Collection' }),
            el('div', { class: 'mono', style: 'font-size:30px;font-weight:800;color:var(--tertiary)', text: fmtInr(rep.netCollection) })
          ]),
          el('div', { style: 'text-align:right' }, [
            el('div', { class: 'muted', style: 'font-size:12px', text: 'Sessions' }),
            el('div', { class: 'mono', style: 'font-size:24px;font-weight:800', text: String(rep.sessionCount) })
          ])
        ]),
        kvRow('Total Billed', fmtInr(rep.totalBilled), 'mono'),
        kvRow('Collected (Advances + Payments)', fmtInr(rep.totalCollected), 'mono'),
        kvRow('Pending Payments', fmtInr(rep.pendingPayments), `mono ${rep.pendingPayments > 0 ? 'err' : ''}`),
        kvRow('Discounts / Waived', fmtInr(rep.totalDiscounts), 'mono'),
        kvRow('Refunds Issued', fmtInr(rep.totalRefunds), `mono ${rep.totalRefunds > 0 ? 'err' : ''}`),
        kvRow('Expenses', fmtInr(rep.totalExpenses), 'mono')
      ]),
      el('div', { class: 'btn-row mb-8' }, [
        el('button', { class: 'btn outline', text: 'Export CSV', onClick: actions.exportCsv }),
        el('button', { class: 'btn', text: 'Excel (.xlsx)', onClick: actions.exportExcel })
      ]),
      breakdownCard('Payment Method Breakdown', rep.paymentMethodBreakdown),
      breakdownCard('Toy-wise Collection', rep.toyBreakdown),
      breakdownCard('Operator-wise Collection', rep.operatorBreakdown)
    );
  } else if (tab === 'SESSIONS') {
    if (!rep.sessions.length) {
      out.push(el('div', { class: 'card', style: 'text-align:center;padding:24px' }, [
        el('div', { class: 'muted', text: `No sessions found for ${rangeLabel}.` })
      ]));
    } else {
      rep.sessions.forEach((s) => {
        const due = Math.max(0, Number(s.balance_amount || 0));
        out.push(el('div', { class: 'card clickable', onClick: () => actions.openSession(s.id) }, [
          el('div', { style: 'display:flex;justify-content:space-between;align-items:flex-start;gap:8px' }, [
            el('div', { style: 'min-width:0' }, [
              el('div', { style: 'font-weight:800;font-size:15px', text: s.snap_toy_name }),
              el('div', { class: 'muted', style: 'font-size:12px', text: `${s.customer_name} • ${fmtDateTime(s.started_at)}` }),
              el('div', { style: 'font-size:11px;font-weight:700;color:var(--primary)', text: `Started by ${sessionOperatorName(s, state.members)}` })
            ]),
            el('span', { class: `pill ${s.status === 'ACTIVE' ? 'ok' : (s.status === 'CANCELLED' ? 'err' : 'neutral')}`, text: s.status })
          ]),
          el('div', { class: 'divider' }),
          el('div', { style: 'display:flex;justify-content:space-between' }, [
            el('div', {}, [el('div', { class: 'muted', style: 'font-size:11px', text: 'Total' }), el('div', { class: 'mono', style: 'font-weight:800', text: fmtInr(s.total_amount) })]),
            el('div', { style: 'text-align:center' }, [el('div', { class: 'muted', style: 'font-size:11px', text: 'Paid' }), el('div', { class: 'mono ok', style: 'font-weight:800', text: fmtInr(s.paid_amount) })]),
            el('div', { style: 'text-align:right' }, [el('div', { class: 'muted', style: 'font-size:11px', text: 'Due' }), el('div', { class: `mono ${due > 0.009 ? 'err' : 'ok'}`, style: 'font-weight:800', text: fmtInr(due) })])
          ])
        ]));
      });
    }
  } else {
    const cashTotal = rep.payments.filter((p) => p.payment_method === 'CASH').reduce((a, p) => a + Number(p.amount || 0), 0);
    const upiTotal = rep.payments.filter((p) => p.payment_method === 'UPI').reduce((a, p) => a + Number(p.amount || 0), 0);
    const otherTotal = rep.payments.filter((p) => p.payment_method === 'OTHER').reduce((a, p) => a + Number(p.amount || 0), 0);
    out.push(el('div', { class: 'card primary-tint', style: 'padding:12px' }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:center;margin-bottom:6px' }, [
        el('div', { style: 'font-weight:800', text: 'Payments Collected' }),
        el('div', { class: 'mono ok', style: 'font-weight:800;font-size:17px', text: fmtInr(rep.totalCollected) })
      ]),
      el('div', { style: 'display:flex;justify-content:space-between;font-size:12px' }, [
        el('div', {}, [el('div', { class: 'muted', text: 'Cash' }), el('div', { class: 'mono', style: 'font-weight:700', text: fmtInr(cashTotal) })]),
        el('div', { style: 'text-align:center' }, [el('div', { class: 'muted', text: 'UPI' }), el('div', { class: 'mono', style: 'font-weight:700', text: fmtInr(upiTotal) })]),
        el('div', { style: 'text-align:right' }, [el('div', { class: 'muted', text: 'Other' }), el('div', { class: 'mono', style: 'font-weight:700', text: fmtInr(otherTotal) })])
      ])
    ]));

    if (!rep.payments.length) {
      out.push(el('div', { class: 'card', style: 'text-align:center;padding:24px' }, [
        el('div', { class: 'muted', text: `No payments recorded for ${rangeLabel}.` })
      ]));
    } else {
      rep.payments.forEach((p) => {
        const linked = sessionMap[p.session_id];
        out.push(el('div', { class: 'card clickable', onClick: () => actions.openSession(p.session_id) }, [
          el('div', { style: 'display:flex;justify-content:space-between;align-items:center;gap:10px' }, [
            el('div', { style: 'min-width:0;flex:1' }, [
              el('div', { style: 'font-weight:800;font-size:14px', text: `${linked?.snap_toy_name || 'Session'} • ${linked?.customer_name || 'Customer'}` }),
              el('div', { class: 'muted', style: 'font-size:12px', text: `${p.payment_type} • ${p.payment_method} • ${p.operator_name}` }),
              el('div', { class: 'muted', style: 'font-size:11px', text: fmtDateTime(p.paid_at) }),
              p.reference_note ? el('div', { style: 'font-size:11px;color:var(--primary);margin-top:2px', text: p.reference_note }) : null
            ]),
            el('div', { class: 'mono ok', style: 'font-weight:800;font-size:16px', text: fmtInr(p.amount) })
          ])
        ]));
      });
    }

    if (rep.refunds.length) {
      out.push(el('div', { style: 'font-weight:800;margin:8px 0 6px', text: `Refunds (${rep.refunds.length})` }));
      rep.refunds.forEach((r) => {
        const linked = sessionMap[r.session_id];
        out.push(el('div', { class: 'card clickable', onClick: () => actions.openSession(r.session_id) }, [
          el('div', { style: 'display:flex;justify-content:space-between;align-items:center;gap:10px' }, [
            el('div', { style: 'min-width:0;flex:1' }, [
              el('div', { style: 'font-weight:800;font-size:14px', text: `${linked?.snap_toy_name || 'Session'} • ${r.payment_method}` }),
              el('div', { class: 'muted', style: 'font-size:12px', text: `${r.reason || 'Refund'} • ${fmtDateTime(r.refunded_at)}` })
            ]),
            el('div', { class: 'mono err', style: 'font-weight:800;font-size:16px', text: `-${fmtInr(r.amount)}` })
          ])
        ]));
      });
    }
  }

  return out;
}

function settingsTile(title, subtitle, iconName, onClick) {
  return el('button', { class: 'settings-tile', onClick }, [
    el('span', { class: 'st-icon-box' }, [iconSvg(iconName, 20)]),
    el('div', { class: 'st-body' }, [
      el('div', { class: 'st-title', text: title }),
      el('div', { class: 'st-sub', text: subtitle })
    ]),
    iconSvg('chevron', 20)
  ]);
}

export function renderSettings(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const out = [
    el('div', { style: 'margin:6px 0 12px' }, [
      el('h1', { style: 'margin:0;font-size:calc(25px * var(--font-scale));font-weight:800', text: 'Settings' }),
      el('div', { class: 'muted', style: 'font-size:calc(13px * var(--font-scale))', text: `${state.auth?.user?.email || ''} • ${caps.role}` })
    ])
  ];

  if (state.groups.length > 1) {
    out.push(el('div', { class: 'mb-8' }, [
      el('label', { text: 'Switch Business Group' }),
      el('div', { class: 'chip-row' }, state.groups.map((g) => el('button', {
        class: `chip ${g.id === state.groupId ? 'selected' : ''}`, text: `${g.name} (${g.role})`,
        onClick: () => actions.selectGroup(g.id)
      })))
    ]));
  }

  out.push(settingsTile('Expenses Ledger', 'Track batteries, repairs, stall costs & receipts', 'expenses', () => actions.openSub('expenses')));
  out.push(settingsTile('Team & Invitations', 'Roles: OWNER, ADMIN, OPERATOR, VIEWER', 'team', () => actions.openSub('team')));
  out.push(settingsTile('Backup & Export', 'CSV, 7-sheet Excel (.xlsx), backup schedule', 'backup', () => actions.openSub('backup')));
  if (caps.canEditSettings) {
    out.push(settingsTile('Business & Billing Rules', 'Timezone (Asia/Kolkata), default increments', 'tune', () => actions.openSub('business')));
  }
  out.push(settingsTile('Audit History', 'Immutable financial & operational trail', 'audit', () => actions.openSub('audit')));

  const hasQr = Boolean(state.settings?.payment_qr_url);
  out.push(settingsTile(
    'Payment QR & Time-Up Alarm',
    hasQr ? `QR active • ${state.settings?.payment_upi_id || 'Tap to view or change'}` : 'Upload UPI QR code & test 2.8s alarm',
    'qr',
    () => actions.openSub('payment_qr')
  ));

  const palObj = PALETTES.find((p) => p.id === state.theme.palette) || PALETTES[0];
  const iconObj = ICON_STYLES.find((s) => s.id === (state.theme.iconStyle || 'APPLE')) || ICON_STYLES[0];
  const fontObj = FONT_FAMILIES.find((f) => f.id === (state.theme.fontFamily || 'PLUS_JAKARTA')) || FONT_FAMILIES[0];
  out.push(settingsTile(
    'Appearance & Themes',
    `${palObj.label} • ${iconObj.label} • ${fontObj.label}`,
    'palette',
    () => actions.openSub('appearance')
  ));

  // PWA + Same DB Card
  out.push(el('div', { class: 'card primary-tint' }, [
    el('div', { style: 'font-weight:800;font-size:15px', text: 'Same App • Same Live Database' }),
    el('p', { style: 'font-size:12px;margin:6px 0 0', text: 'This Web PWA shares the exact same features, themes, and Supabase database as the Android APK. On iPhone Safari tap Share → Add to Home Screen; on Chrome tap Install App.' })
  ]));

  out.push(el('button', { class: 'btn outline block mt-8', text: 'Change Supabase URL / Key', onClick: actions.clearSupabaseConfig }));
  out.push(el('button', { class: 'btn danger block mt-8', text: 'Sign Out', onClick: actions.signOut }));
  return out;
}

export function renderAppearance(ctx) {
  const { state, actions } = ctx;
  const palObj = PALETTES.find((p) => p.id === state.theme.palette) || PALETTES[0];
  const fontFam = state.theme.fontFamily || 'PLUS_JAKARTA';
  const fontScale = Number(state.theme.fontScale) || DEFAULT_FONT_SCALE;
  const iconScale = Number(state.theme.iconScale) || DEFAULT_ICON_SCALE;
  const iconStyle = state.theme.iconStyle || 'APPLE';
  const emojiStyle = state.theme.emojiStyle || 'APPLE';
  const fontObj = FONT_FAMILIES.find((f) => f.id === fontFam) || FONT_FAMILIES[0];
  const iconObj = ICON_STYLES.find((s) => s.id === iconStyle) || ICON_STYLES[0];
  const fontPct = Math.round(fontScale * 100);
  const iconPct = Math.round(iconScale * 100);

  const fontPctEl = el('span', { class: 'appearance-pct', text: `${fontPct}%` });
  const iconPctEl = el('span', { class: 'appearance-pct', text: `${iconPct}%` });
  const previewMetaEl = el('div', {
    class: 'muted',
    style: 'font-size:calc(11px * var(--font-scale));flex:1;min-width:0',
    text: `${fontObj.label} • ${iconObj.label} • ${fontPct}% / ${iconPct}%`
  });

  const refreshPreviewLabels = () => {
    const fp = Math.round((Number(state.theme.fontScale) || DEFAULT_FONT_SCALE) * 100);
    const ip = Math.round((Number(state.theme.iconScale) || DEFAULT_ICON_SCALE) * 100);
    fontPctEl.textContent = `${fp}%`;
    iconPctEl.textContent = `${ip}%`;
    previewMetaEl.textContent = `${fontObj.label} • ${iconObj.label} • ${fp}% / ${ip}%`;
  };

  const iconSlider = el('input', {
    class: 'appearance-range',
    type: 'range',
    min: String(MIN_ICON_SCALE),
    max: String(MAX_ICON_SCALE),
    step: '0.01',
    value: String(iconScale),
    'aria-label': 'Icon size',
    onInput: (e) => {
      actions.setIconScale(Number(e.target.value), true);
      refreshPreviewLabels();
    },
    onChange: () => ctx.rerender()
  });

  const fontSlider = el('input', {
    class: 'appearance-range',
    type: 'range',
    min: String(MIN_FONT_SCALE),
    max: String(MAX_FONT_SCALE),
    step: '0.01',
    value: String(fontScale),
    'aria-label': 'Font size',
    onInput: (e) => {
      actions.setFontScale(Number(e.target.value), true);
      refreshPreviewLabels();
    },
    onChange: () => ctx.rerender()
  });

  const fontPresets = [
    ['XS', 0.80], ['Small', 0.86], ['Default', 0.92], ['Normal', 1.00], ['Large', 1.12], ['XL', 1.24]
  ];
  const iconPresets = [
    ['Compact', 0.82], ['Normal', 1.00], ['Large', 1.16], ['XL', 1.30]
  ];

  return [
    subTopBar(
      'Appearance & Themes',
      actions.goBack,
      el('button', { class: 'btn text-btn', onClick: actions.resetAppearance }, [iconSvg('reset', 15), 'Reset'])
    ),

    // Live Preview Card at top so every tweak is immediately visible
    el('div', { class: 'card' }, [
      el('div', {
        class: 'muted',
        style: 'font-size:calc(10px * var(--font-scale));font-weight:800;letter-spacing:0.06em',
        text: 'LIVE PREVIEW'
      }),
      el('div', { class: 'live-preview-top' }, [
        vehicleBadge('Excavator', 'sm'),
        vehicleBadge('Dumper', 'sm'),
        el('div', { style: 'flex:1;min-width:0' }, [
          el('div', { style: 'font-weight:800;font-size:calc(14px * var(--font-scale))', text: 'EXC-01 • Active Ride' }),
          el('div', { class: 'muted', style: 'font-size:calc(11px * var(--font-scale))', text: 'Sample timer & fleet card' })
        ]),
        el('div', { style: 'text-align:right;flex-shrink:0' }, [
          el('div', { class: 'mono', style: 'font-size:calc(18px * var(--font-scale));font-weight:800;color:var(--primary)', text: '08:42' }),
          el('div', { class: 'mono', style: 'font-size:calc(11px * var(--font-scale));font-weight:700;color:var(--tertiary)', text: '₹150' })
        ])
      ]),
      el('div', { class: 'live-preview-emojis' }, ['🚜', '🚚', '🏗️', '🚧', '⏱️', '💰'].map((em) => emojiBadge(em))),
      el('div', { class: 'live-preview-bottom' }, [
        previewMetaEl,
        el('span', { class: 'live-preview-btn', style: `background:${palObj.grad}`, text: '+ Start' })
      ])
    ]),

    // Theme & Mode Card
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:calc(16px * var(--font-scale));margin-bottom:8px', text: 'Theme & Mode' }),
      el('label', { style: 'margin-top:0', text: 'Display Mode' }),
      el('div', { class: 'chip-row mb-8' }, [
        ['SYSTEM', 'System'], ['LIGHT', 'Light'], ['DARK', 'Dark']
      ].map(([m, label]) => el('button', {
        class: `chip ${state.theme.mode === m ? 'selected' : ''}`, text: label,
        onClick: () => actions.setThemeMode(m)
      }))),
      el('label', { text: 'Color Theme (✦ Dual Gradient)' }),
      el('div', { class: 'swatches' }, PALETTES.map((p) => el('button', {
        class: `swatch-btn ${state.theme.palette === p.id ? 'selected' : ''}`,
        onClick: () => actions.setThemePalette(p.id)
      }, [
        el('span', { class: 'dot', style: `background:${p.grad}` }),
        p.dual ? `${p.label} ✦` : p.label
      ]))),
      el('label', { text: 'Desktop Layout View' }),
      el('div', { class: 'chip-row' }, [
        el('button', {
          class: `chip ${!state.apkFrame ? 'selected' : ''}`, text: 'Adaptive Wide View',
          onClick: () => { if (state.apkFrame) actions.toggleApkFrame(); }
        }),
        el('button', {
          class: `chip ${state.apkFrame ? 'selected' : ''}`, text: 'Mobile APK View',
          onClick: () => { if (!state.apkFrame) actions.toggleApkFrame(); }
        })
      ])
    ]),

    // Icons & Emojis Card
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:calc(16px * var(--font-scale));margin-bottom:8px', text: 'Icons & Emojis' }),
      el('label', { style: 'margin-top:0', text: 'App Icon Style' }),
      el('div', { class: 'chip-row wrap' }, ICON_STYLES.map((s) => el('button', {
        class: `chip ${iconStyle === s.id ? 'selected' : ''}`, text: s.label,
        onClick: () => actions.setIconStyle(s.id)
      }))),
      el('label', { text: 'Emoji Style' }),
      el('div', { class: 'chip-row wrap' }, EMOJI_STYLES.map((e) => el('button', {
        class: `chip ${emojiStyle === e.id ? 'selected' : ''}`, text: e.label,
        onClick: () => actions.setEmojiStyle(e.id)
      }))),
      el('div', { class: 'appearance-slider-head' }, [
        el('label', { text: 'Icon Size' }),
        iconPctEl
      ]),
      iconSlider,
      el('div', { class: 'chip-row wrap' }, iconPresets.map(([label, scale]) => el('button', {
        class: `chip mini ${Math.abs(iconScale - scale) < 0.03 ? 'selected' : ''}`, text: label,
        onClick: () => actions.setIconScale(scale)
      })))
    ]),

    // Typography & Font Size Card
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:calc(16px * var(--font-scale));margin-bottom:8px', text: 'Typography & Font Size' }),
      el('label', { style: 'margin-top:0', text: 'Font Style' }),
      el('div', { class: 'chip-row wrap' }, FONT_FAMILIES.map((f) => el('button', {
        class: `chip ${fontFam === f.id ? 'selected' : ''}`,
        style: `font-family:${f.css}`,
        text: f.label,
        onClick: () => actions.setFontFamily(f.id)
      }))),
      el('div', { class: 'appearance-slider-head' }, [
        el('label', { text: 'Font Size' }),
        fontPctEl
      ]),
      fontSlider,
      el('div', { class: 'chip-row wrap' }, fontPresets.map(([label, scale]) => el('button', {
        class: `chip mini ${Math.abs(fontScale - scale) < 0.025 ? 'selected' : ''}`, text: label,
        onClick: () => actions.setFontScale(scale)
      })))
    ])
  ];
}

export function renderPaymentQr(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const canManage = caps.canManageTeam; // OWNER or ADMIN
  if (!state.qrDraft || state.qrDraft.groupId !== state.activeGroup?.id) {
    state.qrDraft = {
      groupId: state.activeGroup?.id || '',
      qrUrl: state.settings?.payment_qr_url || '',
      upiId: state.settings?.payment_upi_id || '',
      label: state.settings?.payment_qr_label || state.activeGroup?.name || ''
    };
  }
  const d = state.qrDraft;

  const fileIn = el('input', {
    class: 'file-pick-hidden',
    type: 'file',
    accept: 'image/*',
    onChange: async (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      try {
        d.qrUrl = await compressImageToQrDataUrl(file);
        ctx.rerender();
      } catch (err) {
        alert(err.message || 'Could not load QR image.');
      }
    }
  });

  const qrBox = el('div', { class: 'qr-white-box' }, [
    d.qrUrl
      ? el('img', { src: d.qrUrl, alt: 'Payment QR Code' })
      : el('div', { class: 'qr-empty' }, [
        iconSvg('qr', 54),
        el('div', { style: 'font-weight:700;color:#475569', text: 'No Payment QR uploaded yet' }),
        el('div', { text: canManage ? 'Tap Upload QR Code Image below to add your UPI QR.' : 'Ask your Admin or Owner to upload the UPI QR in Settings.' })
      ])
  ]);

  const out = [
    subTopBar('Payment QR & Alarm', () => { state.qrDraft = null; actions.goBack(); }),
    el('div', { class: 'card', style: 'text-align:center' }, [
      el('div', { style: 'display:flex;align-items:center;justify-content:center;gap:8px;margin-bottom:6px' }, [
        iconSvg('qr', 20),
        el('span', { style: 'font-weight:800;font-size:calc(16px * var(--font-scale))', text: canManage ? 'Shared Team Payment QR' : 'Scan & Pay QR' })
      ]),
      el('p', {
        class: 'muted',
        style: 'font-size:calc(12px * var(--font-scale));margin:0 0 12px',
        text: 'Shown in Settings and whenever UPI is selected in Advance Payment, Close & Settle, Record Payment, or Pending Pay bills.'
      }),
      qrBox,
      d.label ? el('div', { style: 'font-weight:800;font-size:calc(15px * var(--font-scale));margin-top:12px', text: d.label }) : null,
      d.upiId.trim() ? el('button', {
        class: 'btn outline sm mt-8',
        onClick: () => actions.copyText(d.upiId.trim(), 'Copied UPI ID')
      }, [iconSvg('copy', 15), ` ${d.upiId.trim()}`]) : null,
      el('button', {
        class: 'btn block mt-12',
        disabled: !d.qrUrl,
        onClick: () => actions.previewQr({
          payment_qr_url: d.qrUrl,
          payment_upi_id: d.upiId.trim(),
          payment_qr_label: d.label.trim()
        })
      }, [iconSvg('fullscreen', 17), ' View Full-Screen QR'])
    ])
  ];

  if (canManage) {
    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:calc(16px * var(--font-scale));margin-bottom:8px', text: 'Admin Setup' }),
      fileIn,
      el('button', {
        class: 'btn outline block',
        onClick: () => fileIn.click()
      }, [iconSvg('upload', 17), d.qrUrl ? 'Replace QR Code Image' : 'Upload QR Code Image']),
      el('label', { text: 'Payee / Shop Name (shown under QR)' }),
      el('input', { value: d.label, placeholder: 'e.g. Mini Construction Zone', onInput: (e) => { d.label = e.target.value; } }),
      el('label', { text: 'UPI ID (optional, for 1-tap copy)' }),
      el('input', { value: d.upiId, placeholder: 'e.g. yourshop@ybl', onInput: (e) => { d.upiId = e.target.value; } }),
      el('button', {
        class: 'btn lg block mt-12',
        disabled: state.busy,
        text: 'Save & Share QR Everywhere',
        onClick: async () => {
          await actions.savePaymentQr(d.qrUrl, d.upiId, d.label);
          state.qrDraft = null;
          ctx.rerender();
        }
      }),
      d.qrUrl ? el('button', {
        class: 'btn danger block mt-8',
        disabled: state.busy,
        text: 'Remove QR Code',
        onClick: async () => {
          d.qrUrl = '';
          await actions.savePaymentQr(null, d.upiId, d.label);
          state.qrDraft = null;
          ctx.rerender();
        }
      }) : null
    ]));
  }

  const ap = { ...DEFAULT_ALARM_PREFS, ...(state.alarmPrefs || {}) };
  const volBadgeEl = el('span', {
    class: `alarm-vol-pill ${(ap.volumePercent >= 95 || ap.maxVolumeBoost) ? 'max' : ''}`.trim(),
    text: ap.volumePercent >= 100 ? '100% MAX' : `${ap.volumePercent}%`
  });
  const volSlider = el('input', {
    type: 'range',
    class: 'appearance-range',
    min: '10',
    max: '100',
    step: '5',
    value: String(ap.volumePercent),
    onInput: (e) => {
      const v = Number(e.target.value || 100);
      volBadgeEl.textContent = v >= 100 ? '100% MAX' : `${v}%`;
      volBadgeEl.classList.toggle('max', v >= 95 || ap.maxVolumeBoost);
      actions.updateAlarmPrefs({ volumePercent: v }, true);
    },
    onChange: (e) => {
      actions.updateAlarmPrefs({ volumePercent: Number(e.target.value || 100) });
    }
  });

  const makeToggleRow = (title, sub, checked, onToggle) => el('label', { class: 'alarm-toggle-row' }, [
    el('div', { style: 'min-width:0;flex:1' }, [
      el('div', { style: 'font-weight:700;font-size:calc(13px * var(--font-scale))', text: title }),
      el('div', { class: 'muted', style: 'font-size:calc(11px * var(--font-scale))', text: sub })
    ]),
    el('input', {
      type: 'checkbox',
      class: 'alarm-switch',
      checked: checked ? 'checked' : false,
      onChange: (e) => onToggle(e.target.checked)
    })
  ]);

  out.push(el('div', { class: 'card' }, [
    el('div', { style: 'display:flex;align-items:center;gap:8px;margin-bottom:4px' }, [
      el('span', { style: 'color:#d93025;display:inline-flex' }, [iconSvg('bell', 20)]),
      el('span', { style: 'font-weight:800;font-size:calc(16px * var(--font-scale))', text: 'Time-Up Red Alert & Sound' })
    ]),
    el('p', {
      class: 'muted',
      style: 'font-size:calc(12px * var(--font-scale));margin:0 0 12px',
      text: 'Customize alarm tone, max volume boost, vibration, repeat count, and pulsing red alert banner.'
    }),
    el('div', { style: 'font-weight:700;font-size:calc(13px * var(--font-scale));margin-bottom:8px', text: 'Alarm Sound / Tone (tap to preview)' }),
    el('div', { class: 'alarm-tone-list' }, ALARM_TONES.map((tone) => {
      const sel = ap.tone === tone.id;
      return el('button', {
        class: `alarm-tone-card ${sel ? 'selected' : ''}`.trim(),
        onClick: () => actions.previewAlarmTone(tone.id)
      }, [
        el('div', { style: 'min-width:0;flex:1;text-align:left' }, [
          el('div', { class: 't-name', text: tone.label }),
          el('div', { class: 't-sub', text: tone.subtitle })
        ]),
        el('div', { style: 'display:flex;align-items:center;gap:6px;flex-shrink:0' }, [
          sel ? el('span', { class: 'alarm-active-chip', text: 'ACTIVE' }) : null,
          el('span', { class: 't-play' }, [iconSvg('play', 14)])
        ])
      ]);
    })),
    el('div', { class: 'divider' }),
    el('div', { class: 'appearance-slider-head' }, [
      el('label', { text: 'Alarm Volume' }),
      volBadgeEl
    ]),
    volSlider,
    el('div', { class: 'chip-row wrap mt-8' }, [
      [50, '50%'], [75, '75%'], [100, 'MAX 100%']
    ].map(([pct, lbl]) => el('button', {
      class: `chip ${ap.volumePercent === pct ? 'selected' : ''}`,
      text: lbl,
      onClick: () => actions.updateAlarmPrefs({ volumePercent: pct })
    }))),
    el('div', { class: 'mt-8' }, [
      makeToggleRow(
        'Max Volume Boost',
        'Uses audio limiter boost so alerts cut clearly through noisy play zones.',
        ap.maxVolumeBoost,
        (on) => actions.updateAlarmPrefs({ maxVolumeBoost: on, volumePercent: on ? 100 : ap.volumePercent })
      ),
      makeToggleRow(
        'Increasing Volume Ramp',
        'OFF = full loudness from the very first beep.',
        ap.escalatingVolume,
        (on) => actions.updateAlarmPrefs({ escalatingVolume: on })
      ),
      makeToggleRow(
        'Red Flashing Alert',
        'Pulses bright red alert banner & timer tile when any toy hits time-up.',
        ap.redAlertFlash,
        (on) => actions.updateAlarmPrefs({ redAlertFlash: on })
      ),
      makeToggleRow(
        'Vibration Alert',
        'Matches the selected tone with vibration pulses on supported devices.',
        ap.vibrate,
        (on) => actions.updateAlarmPrefs({ vibrate: on })
      )
    ]),
    el('label', { text: 'Repeat Duration' }),
    el('div', { class: 'chip-row wrap' }, ALARM_REPEATS.map((r) => el('button', {
      class: `chip ${ap.repeatCycles === r.cycles ? 'selected' : ''}`,
      text: r.label,
      onClick: () => actions.updateAlarmPrefs({ repeatCycles: r.cycles })
    }))),
    state.alarmPlaying
      ? el('button', {
        class: 'btn danger lg block mt-12',
        onClick: () => actions.stopAlarm(null)
      }, [iconSvg('bellOff', 18), ' Stop Alarm'])
      : el('button', {
        class: 'btn outline lg block mt-12',
        style: 'border-color:#d93025;color:#b3261e',
        onClick: actions.testAlarm
      }, [iconSvg('bell', 18), ' Test Red Alert & Sound'])
  ]));

  return out;
}

export function renderExpenses(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const dash = computeDashboard(state);
  const out = [
    subTopBar('Expenses', actions.goBack, caps.canOperateSessions ? el('button', { class: 'btn sm', text: '+ Add', onClick: () => openAddExpenseModal(ctx) }) : null),
    el('div', { class: 'card', style: 'display:flex;justify-content:space-between;align-items:center' }, [
      el('div', {}, [
        el('div', { class: 'muted', style: 'font-size:12px', text: "Today's Expenses" }),
        el('div', { class: 'mono', style: 'font-size:28px;font-weight:800;color:var(--danger)', text: fmtInr(dash.todayExpenses) })
      ]),
      caps.canOperateSessions ? el('button', { class: 'btn sm', text: '+ Log Expense', onClick: () => openAddExpenseModal(ctx) }) : null
    ])
  ];

  if (state.drafts.length > 0) {
    out.push(el('div', { style: 'font-weight:800;margin:8px 0 6px', text: 'Offline Drafts (Not Yet Synced)' }));
    state.drafts.forEach((d) => {
      out.push(el('div', { class: 'card primary-tint compact', style: 'display:flex;justify-content:space-between;align-items:center;gap:8px' }, [
        el('span', { style: 'font-weight:700;font-size:13px', text: `${d.category} (${fmtInr(d.amount)})` }),
        el('div', { style: 'display:flex;gap:6px' }, [
          state.online ? el('button', { class: 'btn sm', text: 'Sync', onClick: () => actions.retryDraft(d.id) }) : null,
          el('button', { class: 'btn outline sm', text: 'Del', onClick: () => actions.deleteDraft(d.id) })
        ])
      ]));
    });
  }

  if (!state.expenses.length) {
    out.push(el('div', { class: 'card muted', text: 'No expenses recorded yet.' }));
  } else {
    state.expenses.forEach((e) => {
      out.push(el('div', { class: 'card compact' }, [
        el('div', { style: 'display:flex;justify-content:space-between;align-items:center;gap:10px' }, [
          el('div', { style: 'min-width:0;flex:1' }, [
            el('div', { style: 'font-weight:800;font-size:15px', text: e.category }),
            e.description ? el('div', { class: 'muted', style: 'font-size:13px', text: e.description }) : null,
            el('div', { class: 'muted', style: 'font-size:11px', text: `${e.expense_date} • ${e.payment_method} • ${e.recorded_by_name}` })
          ]),
          el('span', { class: 'mono', style: 'font-weight:800;font-size:17px;color:var(--danger)', text: fmtInr(e.amount) })
        ]),
        e.receipt_image_url && e.receipt_image_url.startsWith('data:image/')
          ? el('img', { class: 'receipt-thumb', src: e.receipt_image_url, alt: 'Expense receipt' }) : null
      ]));
    });
  }
  return out;
}

export function openAddExpenseModal(ctx) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  let cat = EXPENSE_CATEGORIES[0];
  let amount = '';
  let desc = '';
  let method = 'CASH';
  let receiptData = '';

  function draw() {
    root.innerHTML = '';
    const saveBtn = el('button', { class: 'btn', text: 'Save Expense', disabled: !(Number(amount || 0) > 0) });
    const amtIn = el('input', {
      type: 'number', placeholder: 'Amount (₹)', value: amount,
      onInput: (e) => { amount = e.target.value; saveBtn.disabled = !(Number(amount || 0) > 0); }
    });
    const fileIn = el('input', {
      type: 'file', accept: 'image/*',
      onChange: (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => { receiptData = String(reader.result || '').slice(0, 350000); draw(); };
        reader.readAsDataURL(file);
      }
    });
    saveBtn.addEventListener('click', async () => {
      if (!(Number(amount || 0) > 0)) return;
      root.innerHTML = '';
      await actions.addExpense({ category: cat, description: desc, amount: Number(amount), expense_date: todayKolkata(), payment_method: method, receipt_image_url: receiptData || null });
    });
    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('h2', { text: 'Record Expense' }),
        el('div', { class: 'chip-row wrap' }, EXPENSE_CATEGORIES.map((c) => el('button', {
          class: `chip ${cat === c ? 'selected' : ''}`, text: c, onClick: () => { cat = c; draw(); }
        }))),
        el('label', { text: 'Amount (₹) *' }), amtIn,
        el('label', { text: 'Description' }),
        el('input', { value: desc, placeholder: 'Optional description', onInput: (e) => { desc = e.target.value; } }),
        el('label', { text: 'Payment Mode' }),
        el('div', { class: 'chip-row' }, PAYMENT_METHODS.map((pm) => el('button', {
          class: `chip ${method === pm.id ? 'selected' : ''}`, text: pm.label, onClick: () => { method = pm.id; draw(); }
        }))),
        el('label', { text: 'Attach Receipt Photo (optional)' }), fileIn,
        receiptData ? el('img', { class: 'receipt-thumb', src: receiptData, alt: 'Receipt preview' }) : null,
        el('div', { class: 'btn-row mt-12' }, [
          el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
          saveBtn
        ])
      ])
    ]));
  }
  draw();
}

export function renderTeam(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const myUid = state.auth?.user?.id;
  const sorted = [...(state.members || [])].sort((a, b) => {
    const oa = ROLE_META[a.role]?.order ?? 9;
    const ob = ROLE_META[b.role]?.order ?? 9;
    return oa !== ob ? oa - ob : memberName(a).localeCompare(memberName(b));
  });
  const activeInvite = state.invitations?.[0] || null;
  const invRole = state.inviteRolePref || activeInvite?.role || 'OPERATOR';

  const out = [
    subTopBar('Team & Roles', actions.goBack, el('button', { class: 'icon-btn', 'aria-label': 'Refresh', onClick: actions.refreshTeam }, [iconSvg('refresh', 20)]))
  ];

  // Single Group Invite Code Card
  out.push(el('div', { class: 'card primary-tint' }, [
    el('div', { style: 'font-weight:800;font-size:16px;margin-bottom:4px', text: 'Group Invite Code' }),
    caps.canManageTeam ? el('div', {}, [
      el('p', { class: 'muted', style: 'font-size:12px;margin:0 0 10px', text: `Share this single code so teammates can join ${state.activeGroup?.name || 'your group'}. Any Owner, Admin, or Operator can update details or complete sessions.` }),
      activeInvite ? el('div', { class: 'card compact', style: 'background:var(--surface);display:flex;justify-content:space-between;align-items:center;gap:8px;margin:0 0 10px' }, [
        el('div', {}, [
          el('div', { class: 'mono', style: 'font-size:22px;font-weight:800;color:var(--primary)', text: activeInvite.invite_code }),
          el('div', { class: 'muted', style: 'font-size:11px', text: `Default role: ${roleLabel(activeInvite.role)}` })
        ]),
        el('div', { style: 'display:flex;gap:6px' }, [
          el('button', { class: 'btn outline sm', text: 'Copy', onClick: () => actions.copyInvite(activeInvite) }),
          el('button', { class: 'btn sm', text: 'Share', onClick: () => actions.shareInvite(activeInvite) })
        ])
      ]) : el('div', { class: 'muted', style: 'font-size:13px;margin-bottom:10px', text: 'No active invite code yet. Tap below to create one.' }),
      el('label', { text: 'Role for new members' }),
      el('div', { class: 'chip-row mb-8' }, ['OPERATOR', 'ADMIN', 'VIEWER'].map((r) => el('button', {
        class: `chip ${invRole === r ? 'selected' : ''}`, text: roleLabel(r),
        onClick: () => { state.inviteRolePref = r; actions.ensureGroupInvite(r, false); }
      }))),
      activeInvite
        ? el('button', { class: 'btn outline block sm', text: 'Generate New Code (Replaces Current)', onClick: () => { if (confirm('Replace the current invite code? The old code will stop working immediately.')) actions.ensureGroupInvite(invRole, true); } })
        : el('button', { class: 'btn block sm', text: 'Create Group Invite Code', onClick: () => actions.ensureGroupInvite(invRole, false) })
    ]) : el('p', { class: 'muted', style: 'font-size:13px;margin:4px 0 0', text: 'Ask your group Owner or Admin for the group invite code to add new teammates.' })
  ]));

  out.push(el('div', { style: 'font-weight:800;font-size:17px;margin:8px 0' }, `All Group Members (${sorted.length})`));

  if (!sorted.length) {
    out.push(el('div', { class: 'card muted', text: 'Loading team members… Tap refresh at the top right if needed.' }));
  } else {
    sorted.forEach((m) => {
      const name = memberName(m);
      const isMe = m.user_id === myUid;
      const canRename = isMe || caps.canManageTeam;
      const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('') || 'M';
      out.push(el('div', { class: `card compact ${isMe ? 'live-border' : ''}` }, [
        el('div', { style: 'display:flex;justify-content:space-between;align-items:center;gap:10px' }, [
          el('div', { style: 'display:flex;align-items:center;gap:10px;min-width:0;flex:1' }, [
            el('div', {
              style: 'width:38px;height:38px;border-radius:999px;background:var(--secondary-container);color:var(--on-secondary-container);display:flex;align-items:center;justify-content:center;font-weight:800;font-size:13px;flex-shrink:0',
              text: initials
            }),
            el('div', { style: 'min-width:0;flex:1' }, [
              el('div', { style: 'display:flex;align-items:center;gap:6px;flex-wrap:wrap' }, [
                el('span', { style: 'font-weight:800;font-size:15px', text: name }),
                isMe ? el('span', { class: 'pill primary', style: 'padding:1px 6px;font-size:10px', text: 'You' }) : null
              ]),
              m.email ? el('div', { class: 'muted', style: 'font-size:12px', text: m.email }) : null,
              el('div', { class: 'muted', style: 'font-size:11px;margin-top:2px', text: roleDescription(m.role) })
            ])
          ]),
          el('div', { style: 'display:flex;align-items:center;gap:4px;flex-shrink:0' }, [
            el('span', { class: `pill ${m.role === 'OWNER' ? 'primary' : 'neutral'}`, text: roleLabel(m.role) }),
            canRename ? el('button', { class: 'btn text-btn sm', text: 'Edit', onClick: () => openRenameMemberModal(ctx, m) }) : null
          ])
        ]),
        caps.role === 'OWNER' && m.role !== 'OWNER' ? el('div', { class: 'chip-row mt-8' },
          ['ADMIN', 'OPERATOR', 'VIEWER'].map((r) => el('button', {
            class: `chip mini ${m.role === r ? 'selected' : ''}`, text: roleLabel(r),
            onClick: () => actions.updateMemberRole(m.id, r)
          }))
        ) : null
      ]));
    });
  }
  return out;
}

export function openRenameMemberModal(ctx, member) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  const inp = el('input', { value: memberName(member), placeholder: 'e.g. Anil Kumar' });
  const saveBtn = el('button', { class: 'btn', text: 'Save Name', disabled: inp.value.trim().length < 2 });
  inp.addEventListener('input', () => { saveBtn.disabled = inp.value.trim().length < 2; });
  saveBtn.addEventListener('click', async () => {
    const val = inp.value.trim();
    if (val.length < 2) return;
    root.innerHTML = '';
    await actions.updateMemberDisplayName(member.id, val);
  });

  root.innerHTML = '';
  root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
    el('div', { class: 'modal' }, [
      el('h2', { text: 'Edit Member Name' }),
      el('label', { text: 'Proper Display Name' }),
      inp,
      el('div', { class: 'btn-row mt-12' }, [
        el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
        saveBtn
      ])
    ])
  ]));
}

export function renderBackup(ctx) {
  const { state, actions } = ctx;
  const sched = state.settings?.auto_backup_schedule || 'DAILY';
  const out = [
    subTopBar('Backup & Export', actions.goBack),
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:17px', text: 'Manual Exports' }),
      el('p', { class: 'muted', style: 'font-size:13px', text: 'Excel workbooks contain all 7 sheets: Dashboard Summary, Toy Inventory, Sessions, Payments, Expenses, Operators, and Audit History.' }),
      el('button', { class: 'btn block mt-8', text: 'Export Complete Excel (.xlsx)', onClick: actions.exportExcel }),
      el('button', { class: 'btn outline block mt-8', text: 'Export Complete CSV', onClick: actions.exportCsv })
    ]),
    el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;font-size:17px;margin-bottom:8px', text: 'Backup Schedule Preference' }),
      el('div', { class: 'chip-row wrap' }, BACKUP_SCHEDULES.map((b) => el('button', {
        class: `chip ${sched === b.id ? 'selected' : ''}`, text: b.label,
        onClick: () => actions.setBackupSchedule(b.id)
      })))
    ]),
    el('div', { style: 'font-weight:800;font-size:17px;margin:10px 0 8px', text: `Backup History (${state.backupLogs.length})` })
  ];
  if (!state.backupLogs.length) {
    out.push(el('div', { class: 'card muted', text: 'No backups recorded yet.' }));
  } else {
    state.backupLogs.forEach((b) => out.push(el('div', { class: 'card compact' }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:center;gap:8px' }, [
        el('div', { style: 'font-weight:700;font-size:13px', text: `${b.backup_type} • ${b.file_name}` }),
        el('span', { class: `pill ${b.status === 'SUCCESS' ? 'ok' : 'err'}`, text: b.status })
      ]),
      el('div', { class: 'muted', style: 'font-size:11px;margin-top:3px', text: `${fmtDateTime(b.created_at)} • ${b.destination}` })
    ])));
  }
  return out;
}

export function renderBusinessSettings(ctx) {
  const { state, actions } = ctx;
  const base = state.settings || {
    group_id: state.groupId,
    business_name: state.activeGroup?.name || 'Mini Construction Zone',
    timezone: 'Asia/Kolkata',
    default_pricing_method: 'PER_10_MIN',
    default_rounding_mode: 'ROUND_UP',
    default_grace_minutes: 0,
    default_minimum_charge: 0,
    auto_backup_schedule: 'DAILY'
  };
  if (!state.bizDraft || state.bizDraft.group_id !== base.group_id) {
    state.bizDraft = { ...base };
  }
  const d = state.bizDraft;
  return [
    subTopBar('Business Settings', actions.goBack),
    el('div', { class: 'card' }, [
      el('label', { text: 'Business Name' }),
      el('input', { value: d.business_name, onInput: (e) => { d.business_name = e.target.value; } }),
      el('div', { class: 'notice neutral', text: `Timezone: ${d.timezone || 'Asia/Kolkata'} (INR ₹)` }),
      el('label', { text: 'Default Billing Method' }),
      el('div', { class: 'chip-row wrap' }, PRICING_METHODS.map((pm) => el('button', {
        class: `chip ${d.default_pricing_method === pm.id ? 'selected' : ''}`, text: pm.label,
        onClick: () => { d.default_pricing_method = pm.id; d.default_increment_minutes = pricingIncrement(pm.id); ctx.rerender(); }
      }))),
      el('label', { text: 'Default Rounding Mode' }),
      el('div', { class: 'chip-row' }, ROUNDING_MODES.map((rm) => el('button', {
        class: `chip ${d.default_rounding_mode === rm.id ? 'selected' : ''}`, text: rm.label,
        onClick: () => { d.default_rounding_mode = rm.id; ctx.rerender(); }
      }))),
      el('div', { class: 'grid-2 mt-8' }, [
        el('div', {}, [el('label', { text: 'Default Grace (min)' }), el('input', { type: 'number', value: d.default_grace_minutes, onInput: (e) => { d.default_grace_minutes = Number(e.target.value || 0); } })]),
        el('div', {}, [el('label', { text: 'Default Min Charge (₹)' }), el('input', { type: 'number', value: d.default_minimum_charge, onInput: (e) => { d.default_minimum_charge = Number(e.target.value || 0); } })])
      ]),
      el('button', { class: 'btn block mt-12', text: 'Save Settings', onClick: () => actions.saveBusinessSettings({ ...d }) })
    ])
  ];
}

export function renderAuditLogs(ctx) {
  const { state, actions } = ctx;
  const out = [subTopBar('Audit History', actions.goBack)];
  if (!state.auditLogs.length) {
    out.push(el('div', { class: 'card muted', text: 'No audit records yet.' }));
  } else {
    state.auditLogs.forEach((a) => out.push(el('div', { class: 'card compact' }, [
      el('div', { style: 'display:flex;justify-content:space-between;gap:8px;align-items:center' }, [
        el('span', { style: 'font-weight:800;font-size:13px;color:var(--primary)', text: a.action }),
        el('span', { class: 'muted', style: 'font-size:11px', text: fmtDateTime(a.created_at) })
      ]),
      el('div', { style: 'font-size:13px;margin-top:4px', text: `${a.actor_name || 'System'} • ${a.entity_type}` })
    ])));
  }
  return out;
}
