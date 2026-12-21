// Home Dashboard, Central Timer Board, Sessions, Start Session, Session Detail, Toys & Settlement Modals
import {
  PAYMENT_METHODS, PRICING_METHODS, ROUNDING_MODES, TOY_CATEGORIES,
  calculateBill, computeDashboard, el, estimateToyPrice, fmtClock, fmtDateTime, fmtInr, fmtNumInput,
  fmtTimeOnly, iconSvg, isLiveStatus, isoToKolkataDate, plannedChargeForSession, pricingIncrement, pricingLabel, roleCaps, roundingLabel, sessionOperatorName, shiftDateStr, todayKolkata, vehicleBadge
} from './utils.js';

function statusPillClass(st) {
  if (st === 'ACTIVE' || st === 'AVAILABLE') return 'ok';
  if (st === 'MAINTENANCE' || st === 'CANCELLED') return 'err';
  if (st === 'IN_USE') return 'primary';
  return 'neutral';
}

function kvRow(k, v, cls = '', valAttrs = {}) {
  return el('div', { class: 'kv-row' }, [
    el('span', { class: 'k', text: k }),
    el('span', { class: `v ${cls}`.trim(), text: v, ...valAttrs })
  ]);
}

function subTopBar(title, onBack, leadingBadge = null, trailing = null) {
  return el('div', { class: 'sub-topbar' }, [
    el('button', { class: 'icon-btn', 'aria-label': 'Back', onClick: onBack }, [iconSvg('back', 22)]),
    leadingBadge,
    el('h1', { text: title }),
    trailing
  ]);
}

export function renderDashboard(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const dash = computeDashboard(state);
  const liveByToy = {};
  state.sessions.filter((s) => isLiveStatus(s.status)).forEach((s) => { liveByToy[s.toy_id] = s; });

  const out = [];
  // Header
  out.push(el('div', { class: 'topbar' }, [
    el('div', { style: 'min-width:0;flex:1' }, [
      el('h1', { text: state.activeGroup?.name || 'Mini Construction Zone' }),
      el('div', { class: 'sub-row' }, [
        el('span', { text: `${caps.role} • IST` }),
        el('span', { class: `pill ${state.online ? (state.busy ? 'primary' : 'ok') : 'err'}`, text: state.online ? (state.busy ? 'SYNCING' : 'ONLINE') : 'OFFLINE' })
      ])
    ]),
    el('div', { style: 'display:flex;gap:4px;align-items:center' }, [
      !state.pwaInstalled && state.pwaInstallable ? el('button', {
        class: 'btn sm', text: 'Install', onClick: actions.installPwa
      }) : (!state.pwaInstalled && state.pwaIsIOS ? el('button', {
        class: 'btn outline sm', text: 'Install', onClick: actions.openIOSInstallGuide
      }) : null),
      window.innerWidth >= 700 ? el('button', {
        class: 'icon-btn', title: state.apkFrame ? 'Switch to Wide View' : 'Switch to Phone APK View',
        onClick: actions.toggleApkFrame
      }, [iconSvg('phone', 20)]) : null,
      el('button', {
        class: 'icon-btn qr-tint',
        'aria-label': 'Show Payment QR',
        title: 'Show Payment QR',
        onClick: () => openPaymentQrModal(ctx, { title: 'Scan & Pay (UPI QR)' })
      }, [iconSvg('qr', 20)]),
      el('button', { class: 'icon-btn', 'aria-label': 'Refresh', onClick: actions.syncNow }, [iconSvg('refresh', 21)])
    ])
  ]));

  // Offline Drafts banner
  if (state.drafts.length > 0) {
    out.push(el('div', { class: 'card primary-tint', style: 'display:flex;align-items:center;justify-content:space-between;gap:10px;padding:12px 14px' }, [
      el('span', { style: 'font-weight:700;font-size:13px', text: `${state.drafts.length} unsent draft(s) waiting to sync` }),
      state.online ? el('button', { class: 'btn sm', text: 'Sync', onClick: actions.syncDrafts }) : null
    ]));
  }

  // Hero Collection Card
  out.push(el('div', { class: 'hero' }, [
    el('div', { class: 'hero-top' }, [
      el('div', {}, [
        el('div', { class: 'hero-label', text: "TODAY'S NET COLLECTION" }),
        el('div', { class: 'hero-value', text: fmtInr(dash.netCollection) })
      ]),
      el('div', { class: 'hero-live-badge' }, [
        el('div', { class: 'n', text: String(dash.activeSessions) }),
        el('div', { class: 'l', text: 'LIVE' })
      ])
    ]),
    el('div', { class: 'hero-row' }, [
      el('div', { class: 'hero-mini' }, [el('div', { class: 'k', text: 'Collected' }), el('div', { class: 'v', text: fmtInr(dash.todayCollected) })]),
      el('div', { class: 'hero-mini' }, [el('div', { class: 'k', text: 'Expenses' }), el('div', { class: 'v', text: fmtInr(dash.todayExpenses) })]),
      el('div', { class: 'hero-mini' }, [el('div', { class: 'k', text: 'Pending' }), el('div', { class: 'v', text: fmtInr(dash.pendingPayments) })])
    ]),
    caps.canOperateSessions ? el('div', { class: 'hero-action-row' }, [
      el('button', {
        class: 'btn hero-btn block', text: '▶  Start Session',
        onClick: () => actions.openStartSession(null)
      })
    ]) : null
  ]));

  // Central Live Timer Board
  if (state.toys.length > 0) {
    const timeUpCount = Object.values(liveByToy).filter((s) => {
      const pm = Number(s.planned_minutes || 0);
      return s.status === 'ACTIVE' && pm > 0 && calculateBill(s, state.nowMs).sec >= pm * 60;
    }).length;

    const grid = el('div', { class: 'timer-grid' });
    state.toys.forEach((toy) => {
      const live = liveByToy[toy.id];
      const bill = live ? calculateBill(live, state.nowMs) : null;
      const planned = Number(live?.planned_minutes || 0);
      const isTimeUp = live && live.status === 'ACTIVE' && planned > 0 && bill.sec >= planned * 60;
      const cls = isTimeUp ? 'timeup' : (live?.status === 'PAUSED' ? 'paused' : (live ? 'active' : (toy.status === 'MAINTENANCE' ? 'maintenance' : '')));

      grid.appendChild(el('div', {
        class: `timer-tile ${cls}`,
        onClick: () => live ? actions.openSession(live.id) : (toy.status === 'AVAILABLE' && caps.canOperateSessions ? actions.openStartSession(toy.id) : actions.goTab('toys'))
      }, [
        el('div', { class: 'tile-head' }, [
          vehicleBadge(toy.category, 'sm'),
          el('div', { style: 'min-width:0' }, [
            el('div', { class: 'tile-code', text: toy.toy_code }),
            el('div', { class: 'tile-cat', text: toy.category })
          ])
        ]),
        el('div', {
          class: 'tile-clock',
          'data-live-clock': live ? live.id : null,
          text: bill ? fmtClock(bill.sec) : (toy.status === 'MAINTENANCE' ? 'SERV' : 'READY')
        }),
        el('div', {
          class: 'tile-sub',
          'data-live-tile-sub': live ? live.id : null,
          text: isTimeUp ? `⏰ TIME UP (${planned}m)!`
            : (bill ? `${fmtInr(bill.total)} • ${planned ? `${Math.floor(bill.sec / 60)}/${planned}m` : 'Open'}` : `Tap • ${fmtInr(toy.rental_rate)}`)
        }),
        live ? el('div', { class: 'tile-sub', style: 'opacity:0.85', text: `By ${sessionOperatorName(live, state.members)}` }) : null,
        live && live.status === 'ACTIVE' && caps.canOperateSessions ? el('div', { class: 'chip-row wrap', style: 'margin-top:7px' },
          [5, 10, 15].map((m) => el('button', {
            class: 'chip mini', text: `+${m}m`,
            onClick: (e) => { e.stopPropagation(); actions.extendSession(live.id, m); }
          }))
        ) : null
      ]));
    });

    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;gap:8px;flex-wrap:wrap' }, [
        el('div', { style: 'font-weight:800;font-size:15px', text: 'Live Timer Board' }),
        el('div', { style: 'display:flex;gap:6px' }, [
          timeUpCount > 0 ? el('span', { class: 'pill err', text: `⏰ ${timeUpCount} TIME UP` }) : null,
          el('span', { class: 'pill primary', text: `${Object.keys(liveByToy).length} / ${state.toys.length} Live` })
        ])
      ]),
      grid
    ]));
  }

  // KPI Grid
  out.push(el('div', { class: 'kpi-grid-3' }, [
    el('div', { class: 'kpi-tile' }, [el('div', { class: 'kl', text: 'Available' }), el('div', { class: 'kv ok', text: String(dash.availableToys) })]),
    el('div', { class: 'kpi-tile' }, [el('div', { class: 'kl', text: 'Occupied' }), el('div', { class: 'kv primary', text: String(dash.occupiedToys) })]),
    el('div', { class: 'kpi-tile' }, [el('div', { class: 'kl', text: 'Service' }), el('div', { class: 'kv err', text: String(dash.maintenanceToys) })])
  ]));
  out.push(el('div', { class: 'kpi-grid-2' }, [
    el('div', { class: 'kpi-tile' }, [el('div', { class: 'kl', text: 'Done Today' }), el('div', { class: 'kv', text: String(dash.completedToday) })]),
    el('div', { class: 'kpi-tile' }, [el('div', { class: 'kl', text: 'Refunds' }), el('div', { class: 'kv err', text: fmtInr(dash.todayRefunds) })])
  ]));

  // Live Fleet Status
  out.push(el('div', { class: 'section-head' }, [
    el('div', {}, [
      el('h2', { text: 'Live Fleet Status' }),
      el('div', { class: 'sub', text: `${state.toys.length} toys in this group` })
    ]),
    el('button', { class: 'btn text-btn', text: 'Manage', onClick: () => actions.goTab('toys') })
  ]));

  if (!state.toys.length) {
    out.push(el('div', { class: 'card', style: 'text-align:center;padding:24px' }, [
      el('div', { style: 'font-weight:800;font-size:16px', text: 'No toys added yet' }),
      el('p', { class: 'muted', text: 'Add your RC excavators, dumpers, and cranes in the Toys tab to start renting.' }),
      caps.canManageToys ? el('button', { class: 'btn', text: 'Go to Toys', onClick: () => actions.goTab('toys') }) : null
    ]));
  } else {
    state.toys.forEach((toy) => {
      const live = liveByToy[toy.id];
      const bill = live ? calculateBill(live, state.nowMs) : null;
      out.push(el('div', {
        class: `card clickable ${live ? 'live-border' : ''}`,
        onClick: () => live ? actions.openSession(live.id) : (toy.status === 'AVAILABLE' && caps.canOperateSessions ? actions.openStartSession(toy.id) : actions.goTab('toys'))
      }, [
        el('div', { style: 'display:flex;align-items:center;gap:12px;justify-content:space-between' }, [
          el('div', { style: 'display:flex;align-items:center;gap:12px;min-width:0;flex:1' }, [
            vehicleBadge(toy.category, 'lg'),
            el('div', { style: 'min-width:0' }, [
              el('div', { style: 'font-weight:800;font-size:15px', text: `${toy.name} (${toy.toy_code})` }),
              el('div', { class: 'muted', style: 'font-size:12px', text: `${toy.category} • ${fmtInr(toy.rental_rate)} / ${pricingLabel(toy.pricing_method)}` })
            ])
          ]),
          el('span', { class: `pill ${statusPillClass(toy.status)}`, text: toy.status.replace('_', ' ') })
        ]),
        live && bill ? el('div', { class: 'card primary-tint compact', style: 'margin:10px 0 0;border:none;display:flex;justify-content:space-between;align-items:center;gap:10px' }, [
          el('div', {}, [
            el('div', { style: 'font-weight:700;font-size:13px', text: live.customer_name }),
            el('div', { style: 'font-size:11px;opacity:0.85', text: `Started by ${sessionOperatorName(live, state.members)}` })
          ]),
          el('div', { style: 'display:flex;gap:14px;text-align:right' }, [
            el('div', {}, [
              el('div', { class: 'mono', 'data-live-clock': live.id, style: 'font-weight:800;font-size:15px', text: fmtClock(bill.sec) }),
              el('div', { style: 'font-size:10px;opacity:0.7', text: live.status === 'PAUSED' ? 'PAUSED' : 'ELAPSED' })
            ]),
            el('div', {}, [
              el('div', { class: 'mono', 'data-live-total': live.id, style: 'font-weight:800;font-size:15px', text: fmtInr(bill.total) }),
              el('div', { style: 'font-size:10px;opacity:0.7', text: 'EST. BILL' })
            ])
          ])
        ]) : null
      ]));
    });
  }

  return out;
}

export function renderSessions(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const tab = state.sessionsFilter || 'LIVE';
  const liveCount = state.sessions.filter((s) => isLiveStatus(s.status)).length;
  const pendingCount = state.sessions.filter((s) => s.status === 'COMPLETED' && Number(s.balance_amount || 0) > 0.009).length;

  const today = todayKolkata();
  const datePreset = state.sessionsDatePreset || 'ALL';
  let activeStart = null;
  let activeEnd = null;
  if (tab !== 'LIVE') {
    if (datePreset === 'TODAY') { activeStart = today; activeEnd = today; }
    else if (datePreset === 'YESTERDAY') { const y = shiftDateStr(today, -1); activeStart = y; activeEnd = y; }
    else if (datePreset === 'WEEK') { activeStart = shiftDateStr(today, -6); activeEnd = today; }
    else if (datePreset === 'CUSTOM') {
      const s = state.sessionsStartDate || today;
      const e = state.sessionsEndDate || s;
      activeStart = e < s ? e : s;
      activeEnd = e < s ? s : e;
    }
  }

  const filtered = state.sessions.filter((s) => {
    const byTab = tab === 'LIVE' ? isLiveStatus(s.status)
      : (tab === 'PENDING' ? (s.status === 'COMPLETED' && Number(s.balance_amount || 0) > 0.009)
        : (s.status === 'COMPLETED' || s.status === 'CANCELLED'));
    if (!byTab) return false;
    if (activeStart && activeEnd) {
      const d = isoToKolkataDate(s.started_at);
      return d && d >= activeStart && d <= activeEnd;
    }
    return true;
  });

  const out = [
    el('div', { class: 'section-head' }, [
      el('div', {}, [
        el('h2', { text: 'Sessions' }),
        el('div', { class: 'sub', text: 'Server-synced timers & billing' })
      ]),
      el('div', { style: 'display:flex;align-items:center;gap:6px' }, [
        caps.canOperateSessions ? el('button', { class: 'btn sm', text: '+ Start', onClick: () => actions.openStartSession(null) }) : null
      ])
    ]),
    el('div', { class: 'chip-row mb-8' }, [
      el('button', { class: `chip ${tab === 'LIVE' ? 'selected' : ''}`, text: `Live (${liveCount})`, onClick: () => actions.setSessionsFilter('LIVE') }),
      el('button', { class: `chip ${tab === 'PENDING' ? 'selected' : ''}`, text: `Pending Pay (${pendingCount})`, onClick: () => actions.setSessionsFilter('PENDING') }),
      el('button', { class: `chip ${tab === 'DONE' ? 'selected' : ''}`, text: 'All Completed', onClick: () => actions.setSessionsFilter('DONE') })
    ])
  ];

  if (tab !== 'LIVE') {
    out.push(el('div', { class: 'chip-row mb-8' }, [
      ['ALL', 'All Dates'], ['TODAY', 'Today'], ['YESTERDAY', 'Yesterday'], ['WEEK', '7 Days'], ['CUSTOM', 'Custom']
    ].map(([id, label]) => el('button', {
      class: `chip ${datePreset === id ? 'selected' : ''}`, text: label,
      onClick: () => {
        state.sessionsDatePreset = id;
        if (id === 'CUSTOM') {
          state.sessionsStartDate = state.sessionsStartDate || today;
          state.sessionsEndDate = state.sessionsEndDate || state.sessionsStartDate;
        }
        ctx.rerender();
      }
    }))));

    if (datePreset === 'CUSTOM') {
      out.push(el('div', { class: 'card', style: 'padding:10px;margin-bottom:8px' }, [
        el('div', { class: 'grid-2' }, [
          el('div', {}, [
            el('label', { style: 'margin-top:0', text: 'From Date' }),
            el('input', {
              type: 'date', value: activeStart || today,
              onChange: (e) => {
                const v = e.target.value;
                if (!v) return;
                state.sessionsStartDate = v;
                if (!state.sessionsEndDate || state.sessionsEndDate < v) state.sessionsEndDate = v;
                ctx.rerender();
              }
            })
          ]),
          el('div', {}, [
            el('label', { style: 'margin-top:0', text: 'To Date' }),
            el('input', {
              type: 'date', value: activeEnd || today,
              onChange: (e) => {
                const v = e.target.value;
                if (!v) return;
                state.sessionsEndDate = v;
                if (!state.sessionsStartDate || state.sessionsStartDate > v) state.sessionsStartDate = v;
                ctx.rerender();
              }
            })
          ])
        ])
      ]));
    }

    if (activeStart && activeEnd) {
      const billedSum = filtered.reduce((a, s) => a + Number(s.total_amount || 0), 0);
      const paidSum = filtered.reduce((a, s) => a + Number(s.paid_amount || 0), 0);
      const dueSum = filtered.reduce((a, s) => a + Math.max(0, Number(s.balance_amount || 0)), 0);
      const label = activeStart === activeEnd ? activeStart : `${activeStart} → ${activeEnd}`;
      out.push(el('div', { class: 'notice', style: 'display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px' }, [
        el('div', {}, [
          el('div', { style: 'font-weight:700;font-size:12px', text: `${label} • ${filtered.length} sessions` }),
          el('div', { class: 'mono', style: 'font-size:11px', text: `Total ${fmtInr(billedSum)} • Paid ${fmtInr(paidSum)} • Due ${fmtInr(dueSum)}` })
        ]),
        el('button', { class: 'btn text-btn', text: 'Clear', onClick: () => { state.sessionsDatePreset = 'ALL'; ctx.rerender(); } })
      ]));
    }
  }

  if (!filtered.length) {
    out.push(el('div', { class: 'card', style: 'text-align:center;padding:28px' }, [
      el('div', {
        style: 'font-weight:700',
        text: tab === 'LIVE' ? 'No live sessions running' : (activeStart ? 'No sessions found for selected date' : (tab === 'PENDING' ? 'All bills are settled!' : 'No completed sessions yet'))
      })
    ]));
    return out;
  }

  filtered.forEach((s) => {
    const toy = state.toys.find((t) => t.id === s.toy_id);
    const calc = calculateBill(s, state.nowMs);
    const live = isLiveStatus(s.status);
    const due = live ? calc.balance : Number(s.balance_amount || 0);
    out.push(el('div', { class: `card clickable ${live ? 'live-border' : ''}`, onClick: () => actions.openSession(s.id) }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:flex-start;gap:10px' }, [
        el('div', { style: 'display:flex;align-items:center;gap:10px;min-width:0' }, [
          vehicleBadge(toy?.category || s.snap_toy_name, 'sm'),
          el('div', { style: 'min-width:0' }, [
            el('div', { style: 'font-weight:800;font-size:16px', text: s.snap_toy_name }),
            el('div', { class: 'muted', style: 'font-size:12px', text: `${s.customer_name} • ${live ? fmtTimeOnly(s.started_at) : fmtDateTime(s.started_at)}` }),
            el('div', { style: 'font-size:11px;font-weight:700;color:var(--primary);margin-top:2px', text: `Started by ${sessionOperatorName(s, state.members)}` })
          ])
        ]),
        el('span', { class: `pill ${statusPillClass(s.status)}`, text: s.status })
      ]),
      el('div', { class: 'hero-row', style: 'margin:12px 0 0' }, [
        el('div', {}, [
          el('div', { class: 'muted', style: 'font-size:11px', text: 'Elapsed' }),
          el('div', { class: 'mono', 'data-live-clock': live ? s.id : null, style: 'font-weight:800;font-size:16px', text: fmtClock(calc.sec) })
        ]),
        el('div', { style: 'text-align:center' }, [
          el('div', { class: 'muted', style: 'font-size:11px', text: live ? 'Est. Bill' : 'Total' }),
          el('div', { class: 'mono', 'data-live-total': live ? s.id : null, style: 'font-weight:800;font-size:16px;color:var(--primary)', text: fmtInr(live ? calc.total : s.total_amount) })
        ]),
        el('div', { style: 'text-align:right' }, [
          el('div', { class: 'muted', style: 'font-size:11px', text: 'Due' }),
          el('div', { class: 'mono', 'data-live-due': live ? s.id : null, style: `font-weight:800;font-size:15px;color:${due > 0.009 ? 'var(--danger)' : 'var(--tertiary)'}`, text: fmtInr(Math.max(0, due)) })
        ])
      ]),
      live && caps.canOperateSessions ? el('div', { class: 'btn-row mt-12' }, [
        s.status === 'ACTIVE'
          ? el('button', { class: 'btn outline sm', text: 'Pause', onClick: (e) => { e.stopPropagation(); actions.pauseSession(s.id); } })
          : el('button', { class: 'btn sm', text: 'Resume', onClick: (e) => { e.stopPropagation(); actions.resumeSession(s.id); } }),
        el('button', { class: 'btn sm', text: 'Manage / Stop', onClick: (e) => { e.stopPropagation(); actions.openSession(s.id); } })
      ]) : (!live && due > 0.009 && caps.canOperateSessions ? el('div', { class: 'btn-row mt-12', style: 'align-items:center' }, [
        el('button', { class: 'btn outline sm', text: 'Complete (₹0)', onClick: (e) => { e.stopPropagation(); openWaiveBalanceModal(ctx, s); } }),
        el('button', {
          class: 'icon-btn qr-tint', 'aria-label': 'Show Payment QR',
          onClick: (e) => { e.stopPropagation(); openPaymentQrModal(ctx, { amountDue: due, title: 'Pay Remaining via UPI' }); }
        }, [iconSvg('qr', 21)]),
        el('button', { class: 'btn sm', text: 'Collect', onClick: (e) => { e.stopPropagation(); actions.openSession(s.id); } })
      ]) : null)
    ]));
  });
  return out;
}

export function renderStartSession(ctx) {
  const { state, actions } = ctx;
  const available = state.toys.filter((t) => t.status === 'AVAILABLE');
  const f = state.startForm;
  if (!f.toyId || !available.some((t) => t.id === f.toyId)) f.toyId = available[0]?.id || '';
  const selectedToy = available.find((t) => t.id === f.toyId) || null;
  const est = selectedToy ? estimateToyPrice(selectedToy, f.openPlay ? 15 : f.duration) : 0;

  const out = [subTopBar('Start Session', actions.goBack)];
  if (!available.length) {
    out.push(el('div', { class: 'card' }, [
      el('div', { text: 'No toys are available right now. Mark one ready in Toys tab or stop a live session.' })
    ]));
    return out;
  }

  out.push(el('div', { style: 'font-weight:800;margin:6px 0 8px', text: '1. Select Toy' }));
  out.push(el('div', { class: 'chip-row mb-8' }, available.map((toy) =>
    el('button', {
      class: `pick-card ${f.toyId === toy.id ? 'selected' : ''}`,
      onClick: () => { f.toyId = toy.id; ctx.rerender(); }
    }, [
      vehicleBadge(toy.category, 'sm'),
      el('div', { style: 'text-align:left' }, [
        el('div', { style: 'font-weight:800;font-size:14px', text: toy.toy_code || toy.name }),
        el('div', { class: 'muted', style: 'font-size:11px', text: `${fmtInr(toy.rental_rate)} / ${pricingLabel(toy.pricing_method)}` })
      ])
    ])
  )));

  if (selectedToy) {
    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:center;margin-bottom:8px' }, [
        el('div', { style: 'font-weight:800', text: '2. Play Time Selection' }),
        el('span', { class: 'muted', style: 'font-size:11px', text: `Rate: ${fmtInr(selectedToy.rental_rate)} / ${pricingLabel(selectedToy.pricing_method)}` })
      ]),
      el('div', { class: 'chip-row' }, [
        ...[15, 30, 45, 60].map((m) => el('button', {
          class: `chip ${!f.openPlay && f.duration === m ? 'selected' : ''}`,
          text: m === 15 ? '15 min (Minimum)' : `${m} min`,
          onClick: () => { f.openPlay = false; f.duration = m; ctx.rerender(); }
        })),
        el('button', { class: `chip ${f.openPlay ? 'selected' : ''}`, text: 'Open Play', onClick: () => { f.openPlay = true; ctx.rerender(); } })
      ]),
      el('div', { class: 'notice', style: 'display:flex;justify-content:space-between;align-items:center' }, [
        el('div', {}, [
          el('div', { style: 'font-size:11px', text: f.openPlay ? 'Minimum charge (15m baseline)' : 'Estimated Play Charge' }),
          (() => {
            const targetMins = f.openPlay ? 15 : f.duration;
            const unitMins = pricingIncrement(selectedToy.pricing_method);
            const units = selectedToy.pricing_method === 'FIXED_PACKAGE' ? 1 : Math.max(1, Math.ceil(targetMins / unitMins));
            const hint = selectedToy.rounding_mode !== 'EXACT' && selectedToy.pricing_method !== 'FIXED_PACKAGE' && units > 1
              ? ` (${units} × ${unitMins}m blocks @ ${fmtInr(selectedToy.rental_rate)})` : '';
            return el('div', { style: 'font-weight:800;font-size:13px', text: (f.openPlay ? 'Open time (beeps on request)' : `${f.duration} min session`) + hint });
          })()
        ]),
        el('div', { class: 'mono', style: 'font-size:24px;font-weight:800;color:var(--primary)', text: fmtInr(est) })
      ])
    ]));

    const advIn = el('input', {
      type: 'number', placeholder: 'Enter advance amount (₹)', value: f.customAdv,
      onInput: (e) => { f.customAdv = e.target.value; }
    });
    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;margin-bottom:8px', text: '3. Advance Payment' }),
      el('div', { class: 'chip-row wrap' }, [
        el('button', { class: `chip ${f.advChoice === 0 ? 'selected' : ''}`, text: `Full Advance (${fmtInr(est)})`, onClick: () => { f.advChoice = 0; ctx.rerender(); } }),
        el('button', { class: `chip ${f.advChoice === 1 ? 'selected' : ''}`, text: 'No Advance (₹0)', onClick: () => { f.advChoice = 1; ctx.rerender(); } }),
        el('button', { class: `chip ${f.advChoice === 2 ? 'selected' : ''}`, text: 'Custom Amount', onClick: () => { f.advChoice = 2; ctx.rerender(); } })
      ]),
      f.advChoice === 2 ? el('div', { class: 'mt-8' }, [el('label', { text: 'Enter Advance Amount (₹)' }), advIn]) : null,
      f.advChoice !== 1 ? el('div', { class: 'chip-row mt-8', style: 'align-items:center' }, [
        el('span', { class: 'muted', style: 'font-size:12px;font-weight:700;margin-right:4px', text: 'Mode:' }),
        ...PAYMENT_METHODS.map((pm) => el('button', {
          class: `chip ${f.advMethod === pm.id ? 'selected' : ''}`, text: pm.label,
          onClick: () => { f.advMethod = pm.id; ctx.rerender(); }
        }))
      ]) : null,
      f.advChoice !== 1 && f.advMethod === 'UPI' ? el('div', { class: 'mt-8' }, [
        el('button', {
          class: 'btn block',
          onClick: () => {
            const adv = f.advChoice === 0 ? est : Math.max(0, Number(f.customAdv || 0));
            openPaymentQrModal(ctx, { amountDue: adv > 0.009 ? adv : null, title: 'Scan & Pay Advance (UPI)' });
          }
        }, [
          iconSvg('qr', 18),
          (() => {
            const adv = f.advChoice === 0 ? est : Math.max(0, Number(f.customAdv || 0));
            return adv > 0.009 ? ` Show Full-Screen QR (${fmtInr(adv)})` : ' Show Full-Screen QR';
          })()
        ]),
        !state.settings?.payment_qr_url ? el('div', {
          class: 'muted',
          style: 'font-size:11px;margin-top:5px',
          text: 'No UPI QR uploaded yet. Admin/Owner can upload it in Settings → Payment QR & Alarm.'
        }) : null
      ]) : null
    ]));

    const nameIn = el('input', { placeholder: 'e.g. Aarav / Parent Name', value: f.custName, onInput: (e) => { f.custName = e.target.value; } });
    const phoneIn = el('input', { type: 'tel', placeholder: 'Phone Number (optional)', value: f.custPhone, onInput: (e) => { f.custPhone = e.target.value; } });
    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:center' }, [
        el('div', {}, [
          el('div', { style: 'font-weight:800', text: 'Customer' }),
          el('div', { class: 'muted', style: 'font-size:13px', text: f.custName.trim() || 'Default: Walk-in Customer' })
        ]),
        el('button', { class: 'btn text-btn', text: f.showCust ? 'Hide' : '+ Add Name / Phone', onClick: () => { f.showCust = !f.showCust; ctx.rerender(); } })
      ]),
      f.showCust ? el('div', {}, [el('label', { text: 'Customer Name (optional)' }), nameIn, el('label', { text: 'Phone Number (optional)' }), phoneIn]) : null
    ]));

    const advAmt = f.advChoice === 0 ? est : (f.advChoice === 1 ? 0 : Math.max(0, Number(f.customAdv || 0)));
    out.push(el('button', {
      class: 'btn lg block',
      disabled: state.busy || !state.online,
      text: `▶  START SESSION • ${f.openPlay ? 'OPEN TIME' : `${f.duration} MINS`} (${fmtInr(est)})`,
      onClick: () => actions.startSession({
        toyId: selectedToy.id,
        customerName: f.custName.trim() || 'Walk-in Customer',
        customerPhone: f.custPhone.trim(),
        plannedMinutes: f.openPlay ? null : f.duration,
        advanceAmount: advAmt,
        advanceMethod: f.advMethod
      })
    }));
  }
  return out;
}

export function renderSessionDetail(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const s = state.sessions.find((x) => x.id === state.detailSessionId);
  if (!s) return [subTopBar('Session Details', actions.goBack), el('div', { class: 'card', text: 'Session not found.' })];

  const toy = state.toys.find((t) => t.id === s.toy_id);
  const calc = calculateBill(s, state.nowMs);
  const live = isLiveStatus(s.status);
  const planned = Number(s.planned_minutes || 0);
  const isTimeUp = s.status === 'ACTIVE' && planned > 0 && calc.sec >= planned * 60;
  const payments = state.payments.filter((p) => p.session_id === s.id);
  const refunds = state.refunds.filter((r) => r.session_id === s.id);

  const isAdmin = caps.canManageTeam; // OWNER or ADMIN
  const bal = live ? calc.balance : Number(s.balance_amount || 0);

  const out = [subTopBar(
    s.snap_toy_name,
    actions.goBack,
    vehicleBadge(toy?.category || s.snap_toy_name, 'sm'),
    (!live && isAdmin)
      ? el('button', { class: 'btn outline sm', text: 'Admin Edit', onClick: () => openAdminEditClosedSessionModal(ctx, s) })
      : (live && caps.canOperateSessions ? el('button', { class: 'btn outline sm', text: 'Edit', onClick: () => openEditSessionModal(ctx, s) }) : null)
  )];

  if (isTimeUp) {
    const isRinging = state.ringingSessionIds?.has(s.id);
    out.push(el('div', { class: 'card danger-border' }, [
      el('div', { style: 'font-weight:800;font-size:16px', text: `⏰ Time's Up (${planned} min completed)!` }),
      el('p', { style: 'margin:6px 0 10px;font-size:13px', text: 'Silence the alarm, pause, close & settle, or add more play time:' }),
      el('div', { class: 'btn-row mb-8', style: 'flex-wrap:wrap' }, [
        isRinging ? el('button', {
          class: 'btn outline sm',
          onClick: () => actions.stopAlarm(s.id)
        }, [iconSvg('bellOff', 15), ' Stop Alarm']) : null,
        caps.canOperateSessions ? el('button', {
          class: 'btn outline sm',
          text: 'Pause',
          onClick: () => actions.pauseSession(s.id)
        }) : null,
        caps.canOperateSessions ? el('button', {
          class: 'btn danger sm',
          text: 'Stop & Settle',
          onClick: () => { actions.stopAlarm(s.id); openStopSettleModal(ctx, s); }
        }) : null
      ]),
      el('div', { class: 'chip-row wrap' }, [5, 10, 15, 30].map((m) =>
        el('button', { class: 'btn danger sm', text: `+${m} min`, onClick: () => actions.extendSession(s.id, m) })
      ))
    ]));
  }

  out.push(el('div', { class: `big-timer-card ${isTimeUp ? 'timeup' : ''}` }, [
    el('div', { style: 'display:flex;gap:8px;justify-content:center;align-items:center' }, [
      el('span', { class: `pill ${statusPillClass(s.status)}`, text: s.status }),
      isTimeUp ? el('span', { class: 'pill err', text: 'TIME UP' }) : null
    ]),
    el('div', { class: 'clock', 'data-live-clock': live ? s.id : null, text: fmtClock(calc.sec) }),
    el('div', { class: 'meta', 'data-live-meta': live ? s.id : null, text: `${planned > 0 ? `Planned: ${planned}m • ` : ''}Billable: ${live ? calc.billMins : s.billable_minutes} min • Started ${fmtTimeOnly(s.started_at)}` }),
    el('div', { class: 'bill', 'data-live-total': live ? s.id : null, text: fmtInr(live ? calc.total : s.total_amount) }),
    el('div', {
      class: 'mono',
      'data-live-bal-banner': live ? s.id : null,
      style: `font-size:13px;font-weight:700;margin-top:3px;color:${bal > 0.009 ? '#fad2cf' : '#81c995'}`,
      text: bal > 0.009 ? `Remaining: ${fmtInr(bal)}` : 'Remaining: ₹0 (Settled)'
    }),
    el('div', { class: 'meta', style: 'margin-top:4px', text: `Rate: ${fmtInr(s.snap_rental_rate)} / ${pricingLabel(s.snap_pricing_method)} (${roundingLabel(s.snap_rounding_mode)})` })
  ]));

  if (live && caps.canOperateSessions) {
    out.push(el('div', { class: 'btn-row mb-8' }, [
      s.status === 'ACTIVE'
        ? el('button', { class: 'btn outline', text: '⏸ Pause', onClick: () => actions.pauseSession(s.id) })
        : el('button', { class: 'btn', text: '▶ Resume', onClick: () => actions.resumeSession(s.id) }),
      el('button', { class: 'btn danger', text: '⏹ Close & Settle', onClick: () => openStopSettleModal(ctx, s) })
    ]));
    out.push(el('div', { class: 'chip-row mb-8', style: 'align-items:center' }, [
      el('span', { class: 'muted', style: 'font-size:12px;font-weight:700', text: 'Add Time:' }),
      ...[5, 10, 15, 30].map((m) => el('button', { class: 'chip', text: `+${m}m`, onClick: () => actions.extendSession(s.id, m) }))
    ]));
  }

  out.push(el('div', { class: 'card' }, [
    el('div', { style: 'display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;gap:8px' }, [
      el('div', { style: 'font-weight:800;font-size:17px', text: 'Bill Summary' }),
      (!live && isAdmin)
        ? el('button', { class: 'btn text-btn', text: 'Admin Edit', onClick: () => openAdminEditClosedSessionModal(ctx, s) })
        : (live && caps.canOperateSessions ? el('button', { class: 'btn text-btn', text: 'Edit Details', onClick: () => openEditSessionModal(ctx, s) }) : null)
    ]),
    kvRow('Customer', `${s.customer_name}${s.customer_phone ? ` (${s.customer_phone})` : ''}`),
    kvRow('Started By', sessionOperatorName(s, state.members)),
    s.adjustment_reason ? kvRow('Notes', s.adjustment_reason) : null,
    caps.canOperateSessions && s.operator_id !== state.auth?.user?.id
      ? el('div', { class: 'notice', style: 'margin:6px 0 4px;font-size:12px', text: 'Team handoff enabled: any Owner, Admin, or Operator can update details or close this session.' })
      : null,
    el('div', { class: 'divider' }),
    kvRow('Subtotal', fmtInr(live ? calc.subtotal : s.subtotal_amount), 'mono', live ? { 'data-live-subtotal': s.id } : {}),
    Number(s.discount_amount || 0) > 0 ? kvRow('Discount', `-${fmtInr(s.discount_amount)}`, 'mono') : null,
    Number(s.adjustment_amount || 0) !== 0 ? kvRow('Adjustment', fmtInr(s.adjustment_amount), 'mono') : null,
    kvRow('Total Bill', fmtInr(live ? calc.total : s.total_amount), 'mono', live ? { 'data-live-total': s.id } : {}),
    kvRow('Total Paid', fmtInr(s.paid_amount), 'mono'),
    Number(s.refunded_amount || 0) > 0 ? kvRow('Refunded', fmtInr(s.refunded_amount), 'mono') : null,
    el('div', { class: 'divider' }),
    kvRow(bal < -0.009 ? 'Overpaid / Credit' : 'Remaining Amount', fmtInr(Math.abs(bal)), `mono ${bal > 0.009 ? 'err' : 'ok'}`, live ? { 'data-live-bal-kv': s.id } : {})
  ]));

  out.push(el('div', { class: 'btn-row mb-8' }, [
    caps.canRecordPayments ? el('button', {
      class: 'btn',
      text: !live && bal > 0.009 ? 'Collect Remaining' : 'Record Payment',
      onClick: () => openPaymentModal(ctx, s)
    }) : null,
    caps.canIssueRefunds && Number(s.paid_amount || 0) > Number(s.refunded_amount || 0)
      ? el('button', { class: 'btn outline', text: 'Refund', onClick: () => openRefundModal(ctx, s) }) : null
  ]));

  if (bal > 0.009) {
    out.push(el('button', {
      class: 'btn outline block mb-8',
      onClick: () => openPaymentQrModal(ctx, { amountDue: bal, title: 'Pay Remaining via UPI' })
    }, [iconSvg('qr', 18), ` Pay Remaining via UPI QR (${fmtInr(bal)})`]));
  }

  if (!live && bal > 0.009 && caps.canOperateSessions) {
    out.push(el('button', {
      class: 'btn outline block mb-8',
      text: `✓ Complete Without Remaining (Waive ${fmtInr(bal)})`,
      onClick: () => openWaiveBalanceModal(ctx, s)
    }));
  }

  out.push(el('div', { class: 'card' }, [
    el('div', { style: 'display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;gap:8px' }, [
      el('div', { style: 'font-weight:800', text: `Payment Ledger (${payments.length})` }),
      isAdmin && payments.length ? el('span', { style: 'font-size:11px;font-weight:700;color:var(--primary)', text: 'Admin can edit/remove' }) : null
    ]),
    !payments.length ? el('div', { class: 'muted', text: 'No payments recorded yet.' })
      : el('div', {}, payments.map((p) => el('div', { class: 'kv-row', style: 'padding:7px 0;align-items:center' }, [
        el('div', { style: 'min-width:0;flex:1' }, [
          el('div', { style: 'font-weight:700;font-size:13px', text: `${p.payment_type} • ${p.payment_method}` }),
          el('div', { class: 'muted', style: 'font-size:11px', text: `${p.operator_name} • ${fmtDateTime(p.paid_at)}` }),
          p.reference_note ? el('div', { class: 'muted', style: 'font-size:11px', text: p.reference_note }) : null
        ]),
        el('div', { style: 'display:flex;align-items:center;gap:6px' }, [
          el('span', { class: 'mono', style: 'font-weight:800;color:var(--tertiary)', text: fmtInr(p.amount) }),
          isAdmin ? el('button', {
            class: 'btn outline sm', style: 'min-height:32px;padding:0 9px;font-size:11px', text: 'Edit',
            onClick: () => openAdminEditPaymentModal(ctx, s, p)
          }) : null
        ])
      ]))),
    refunds.length ? el('div', {}, [
      el('div', { class: 'divider' }),
      el('div', { style: 'font-weight:800;margin-bottom:6px', text: `Refunds (${refunds.length})` }),
      ...refunds.map((r) => el('div', { class: 'kv-row' }, [
        el('div', {}, [
          el('div', { style: 'font-weight:700;font-size:13px', text: `${r.payment_method} • ${r.reason || 'Refund'}` }),
          el('div', { class: 'muted', style: 'font-size:11px', text: fmtDateTime(r.refunded_at) })
        ]),
        el('span', { class: 'mono', style: 'font-weight:800;color:var(--danger)', text: `-${fmtInr(r.amount)}` })
      ]))
    ]) : null
  ]));

  if (state.sessionEvents.length > 0) {
    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'font-weight:800;margin-bottom:8px', text: 'Activity Log' }),
      ...state.sessionEvents.map((ev) => el('div', { class: 'kv-row' }, [
        el('span', { style: 'font-size:13px', text: `${ev.event_type}: ${ev.note}` }),
        el('span', { class: 'muted', style: 'font-size:11px;white-space:nowrap', text: fmtTimeOnly(ev.event_at) })
      ]))
    ]));
  }
  return out;
}

export function openEditSessionModal(ctx, session) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  const live = isLiveStatus(session.status);
  const nameIn = el('input', { value: session.customer_name || 'Walk-in Customer', placeholder: 'Customer Name' });
  const phoneIn = el('input', { type: 'tel', value: session.customer_phone || '', placeholder: 'Phone Number (optional)' });
  const plannedIn = el('input', { type: 'number', value: session.planned_minutes || '', placeholder: 'Blank = Open Play' });
  const notesIn = el('input', { value: session.adjustment_reason || '', placeholder: 'Notes (optional)' });

  root.innerHTML = '';
  root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
    el('div', { class: 'modal' }, [
      el('h2', { text: 'Update Session Details' }),
      el('label', { text: 'Customer Name' }), nameIn,
      el('label', { text: 'Phone Number (optional)' }), phoneIn,
      live ? el('div', {}, [el('label', { text: 'Planned Minutes (blank = Open Play)' }), plannedIn]) : null,
      el('label', { text: 'Notes (optional)' }), notesIn,
      el('div', { class: 'btn-row mt-12' }, [
        el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
        el('button', {
          class: 'btn', text: 'Save Changes',
          onClick: async () => {
            root.innerHTML = '';
            const pm = live && Number(plannedIn.value) > 0 ? Math.floor(Number(plannedIn.value)) : null;
            await actions.updateSessionDetails(session.id, {
              customer_name: nameIn.value.trim() || 'Walk-in Customer',
              customer_phone: phoneIn.value.trim(),
              planned_minutes: pm,
              notes: notesIn.value.trim()
            });
          }
        })
      ])
    ])
  ]));
}

export function openAdminEditClosedSessionModal(ctx, session) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  let custName = session.customer_name || 'Walk-in Customer';
  let custPhone = session.customer_phone || '';
  let mins = Number(session.billable_minutes || 0);
  let subtotal = Number(session.subtotal_amount || 0);
  let discount = Number(session.discount_amount || 0);
  let adj = Number(session.adjustment_amount || 0);
  let reason = session.adjustment_reason || '';
  const netPaid = Math.max(0, Number(session.paid_amount || 0) - Number(session.refunded_amount || 0));

  function updatePreview(box) {
    const newTotal = Math.max(0, Math.round((Math.max(0, subtotal) - Math.max(0, discount) + adj) * 100) / 100);
    const rem = Math.round((newTotal - netPaid) * 100) / 100;
    box.innerHTML = '';
    box.appendChild(kvRow('Updated Total Bill', fmtInr(newTotal), 'mono'));
    box.appendChild(kvRow('Net Paid So Far', fmtInr(netPaid), 'mono'));
    box.appendChild(el('div', { class: 'divider' }));
    box.appendChild(kvRow(
      rem > 0.009 ? 'Remaining Due' : (rem < -0.009 ? 'Overpaid / Credit' : 'Remaining'),
      fmtInr(Math.abs(rem)),
      `mono ${rem > 0.009 ? 'err' : 'ok'}`
    ));
  }

  const previewBox = el('div', { class: 'card compact', style: 'background:var(--primary-container);color:var(--on-primary-container);border:none' });
  updatePreview(previewBox);

  root.innerHTML = '';
  root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
    el('div', { class: 'modal' }, [
      el('h2', { text: 'Edit Closed Session (Admin)' }),
      previewBox,
      el('label', { text: 'Customer Name' }),
      el('input', { value: custName, onInput: (e) => { custName = e.target.value; } }),
      el('label', { text: 'Phone Number (optional)' }),
      el('input', { type: 'tel', value: custPhone, onInput: (e) => { custPhone = e.target.value; } }),
      el('label', { text: 'Billable Minutes' }),
      el('input', { type: 'number', value: mins, onInput: (e) => { mins = Math.max(0, Math.floor(Number(e.target.value || 0))); } }),
      el('label', { text: 'Session Amount / Subtotal (₹)' }),
      el('input', { type: 'number', value: fmtNumInput(subtotal), onInput: (e) => { subtotal = Number(e.target.value || 0); updatePreview(previewBox); } }),
      el('div', { class: 'grid-2' }, [
        el('div', {}, [el('label', { text: 'Discount (₹)' }), el('input', { type: 'number', value: fmtNumInput(discount), onInput: (e) => { discount = Math.max(0, Number(e.target.value || 0)); updatePreview(previewBox); } })]),
        el('div', {}, [el('label', { text: 'Adjustment (+/- ₹)' }), el('input', { type: 'number', value: fmtNumInput(adj), onInput: (e) => { adj = Number(e.target.value || 0); updatePreview(previewBox); } })])
      ]),
      el('label', { text: 'Reason / Fix Note' }),
      el('input', { value: reason, placeholder: 'e.g. Fixed extra session charge', onInput: (e) => { reason = e.target.value; } }),
      el('div', { class: 'btn-row mt-12' }, [
        el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
        el('button', {
          class: 'btn', text: 'Save Correction',
          onClick: async () => {
            root.innerHTML = '';
            await actions.adminUpdateClosedSession(session.id, {
              customer_name: custName, customer_phone: custPhone, billable_minutes: mins,
              subtotal_amount: subtotal, discount_amount: discount, adjustment_amount: adj, reason
            });
          }
        })
      ])
    ])
  ]));
}

export function openAdminEditPaymentModal(ctx, session, payment) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  let amountVal = fmtNumInput(payment.amount);
  let method = payment.payment_method || 'CASH';
  let type = payment.payment_type || 'PARTIAL';
  let note = payment.reference_note || '';
  let confirmDelete = false;

  function draw() {
    root.innerHTML = '';
    const saveBtn = el('button', {
      class: 'btn', text: 'Save Payment', disabled: !(Number(amountVal || 0) > 0),
      onClick: async () => {
        const a = Number(amountVal || 0);
        if (!(a > 0)) return;
        root.innerHTML = '';
        await actions.adminUpdatePayment(session.id, payment.id, {
          amount: a, payment_method: method, payment_type: type, reference_note: note
        });
      }
    });

    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('h2', { text: confirmDelete ? 'Remove Payment Entry?' : 'Edit Payment (Admin)' }),
        confirmDelete
          ? el('div', {}, [
            el('div', { class: 'notice err', text: `This will delete ${fmtInr(payment.amount)} (${payment.payment_method}) and recalculate the session's paid & remaining amounts.` }),
            el('label', { text: 'Reason for removing (optional)' }),
            el('input', { value: note, placeholder: 'e.g. Duplicate entry', onInput: (e) => { note = e.target.value; } }),
            el('div', { class: 'btn-row mt-12' }, [
              el('button', { class: 'btn outline', text: 'Back', onClick: () => { confirmDelete = false; draw(); } }),
              el('button', {
                class: 'btn danger', text: 'Delete Payment',
                onClick: async () => { root.innerHTML = ''; await actions.adminDeletePayment(session.id, payment.id, note); }
              })
            ])
          ])
          : el('div', {}, [
            el('label', { text: 'Amount (₹) *' }),
            el('input', { type: 'number', value: amountVal, onInput: (e) => { amountVal = e.target.value; saveBtn.disabled = !(Number(amountVal || 0) > 0); } }),
            el('label', { text: 'Payment Mode' }),
            el('div', { class: 'chip-row' }, PAYMENT_METHODS.map((pm) => el('button', {
              class: `chip ${method === pm.id ? 'selected' : ''}`, text: pm.label,
              onClick: () => { method = pm.id; draw(); }
            }))),
            el('label', { text: 'Payment Type' }),
            el('div', { class: 'chip-row' }, ['ADVANCE', 'PARTIAL', 'FULL'].map((pt) => el('button', {
              class: `chip ${type === pt ? 'selected' : ''}`, text: pt,
              onClick: () => { type = pt; draw(); }
            }))),
            el('label', { text: 'Reference / Fix Note' }),
            el('input', { value: note, placeholder: 'Optional note', onInput: (e) => { note = e.target.value; } }),
            el('button', {
              class: 'btn outline block mt-12', style: 'color:var(--danger);border-color:var(--danger)',
              text: 'Remove Duplicate / Wrong Payment',
              onClick: () => { confirmDelete = true; draw(); }
            }),
            el('div', { class: 'btn-row mt-12' }, [
              el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
              saveBtn
            ])
          ])
      ])
    ]));
  }
  draw();
}

export function openStopSettleModal(ctx, session) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  const calc = calculateBill(session, Date.now());
  const plannedCharge = plannedChargeForSession(session);
  let discount = 0;
  let adjustment = 0;
  let reason = '';
  let showAdj = false;
  let collectVal = '';
  let payMethod = 'CASH';

  function draw() {
    root.innerHTML = '';
    const netPaid = Math.max(0, Number(session.paid_amount || 0) - Number(session.refunded_amount || 0));
    const effectiveTotal = Math.max(0, Math.round((calc.subtotal - Math.max(0, discount) + adjustment) * 100) / 100);
    const balanceDue = Math.max(0, Math.round((effectiveTotal - netPaid) * 100) / 100);
    const hasZero = balanceDue <= 0.009;
    const overranPlanned = plannedCharge !== null && calc.subtotal > plannedCharge + 0.009 && adjustment === 0;
    const footerBtn = el('button', { class: `btn ${hasZero ? 'success' : ''}` });
    const remBox = el('div', { class: 'card compact', style: 'background:var(--surface-variant);border:none;margin-top:8px' });
    const methodWrap = el('div');

    function updateLiveCalc() {
      const amt = Math.max(0, Number(collectVal || 0));
      const remAfter = Math.max(0, Math.round((balanceDue - amt) * 100) / 100);
      const extra = Math.max(0, Math.round((amt - balanceDue) * 100) / 100);
      if (hasZero) {
        footerBtn.textContent = 'Complete Session';
        return;
      }
      footerBtn.textContent = amt > 0 ? `Collect ${fmtInr(amt)} & Close` : `Close Pending (${fmtInr(balanceDue)})`;
      remBox.style.background = (remAfter <= 0.009 && amt > 0) ? 'var(--tertiary-container)' : 'var(--secondary-container)';
      remBox.innerHTML = '';
      remBox.appendChild(kvRow('Received Now', fmtInr(amt), 'mono'));
      remBox.appendChild(kvRow(
        extra > 0.009 ? 'Change / Extra' : 'Remaining After Payment',
        fmtInr(extra > 0.009 ? extra : remAfter),
        `mono ${remAfter <= 0.009 ? 'ok' : 'err'}`
      ));
      const hint = extra > 0.009
        ? `Overpaid by ${fmtInr(extra)} (change / credit).`
        : (remAfter <= 0.009 && amt > 0
          ? 'Fully settled — session closes with ₹0 remaining.'
          : (amt > 0
            ? `Partial payment accepted. ${fmtInr(remAfter)} stays in Pending Pay.`
            : `Enter amount received, or close now to keep ${fmtInr(balanceDue)} pending.`));
      remBox.appendChild(el('div', { class: 'muted', style: 'font-size:12px;margin-top:4px', text: hint }));
    }

    const amtIn = el('input', {
      type: 'number', placeholder: 'Enter amount (exact, partial, or 0)', value: collectVal,
      onInput: (e) => { collectVal = e.target.value; updateLiveCalc(); }
    });
    methodWrap.appendChild(el('label', { text: 'Received Via' }));
    methodWrap.appendChild(el('div', { class: 'chip-row' }, PAYMENT_METHODS.map((pm) => el('button', {
      class: `chip ${payMethod === pm.id ? 'selected' : ''}`, text: pm.label,
      onClick: () => { payMethod = pm.id; draw(); }
    }))));
    updateLiveCalc();

    footerBtn.addEventListener('click', async () => {
      const amt = Math.max(0, Number(collectVal || 0));
      root.innerHTML = '';
      if (hasZero || amt <= 0) {
        await actions.stopSession(session.id, discount, adjustment, reason);
      } else {
        await actions.stopSessionWithPayment(session.id, amt, payMethod, discount, adjustment, reason);
      }
    });

    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('h2', { text: hasZero ? 'Complete Session (₹0 Due)' : 'Close & Settle Session' }),
        el('div', { class: 'card compact', style: 'background:var(--surface-variant);border:none' }, [
          kvRow('Billable Time', `${calc.billMins} min`, 'mono'),
          kvRow('Session Amount', fmtInr(effectiveTotal), 'mono'),
          kvRow('Already Paid (Advance)', fmtInr(netPaid), 'mono'),
          el('div', { class: 'divider' }),
          kvRow('Remaining Amount', fmtInr(balanceDue), `mono ${hasZero ? 'ok' : 'err'}`)
        ]),
        overranPlanned ? el('div', { class: 'notice' }, [
          el('div', { style: 'font-weight:700;margin-bottom:6px', text: `Timer went past ${session.planned_minutes} min. Only charging for 1 session?` }),
          el('button', {
            class: 'chip', text: `Charge 1 Session (${fmtInr(plannedCharge)})`,
            onClick: () => {
              adjustment = Math.round((plannedCharge - calc.subtotal) * 100) / 100;
              reason = `Adjusted to ${session.planned_minutes}m single session`;
              showAdj = true;
              draw();
            }
          })
        ]) : null,
        hasZero
          ? el('div', { class: 'notice ok', text: 'Paid in full! Remaining amount is ₹0. Tap below to complete this session.' })
          : el('div', {}, [
            el('div', { class: 'chip-row' }, [
              el('button', { class: 'chip', text: `Full (${fmtInr(balanceDue)})`, onClick: () => { collectVal = fmtNumInput(balanceDue); draw(); } }),
              el('button', { class: 'chip', text: '₹0 (Keep Pending)', onClick: () => { collectVal = '0'; draw(); } })
            ]),
            el('label', { text: 'Amount Received Now (₹)' }), amtIn,
            remBox,
            methodWrap,
            payMethod === 'UPI' ? el('div', { class: 'mt-8' }, [
              el('button', {
                class: 'btn block',
                onClick: () => {
                  const a = Math.max(0, Number(collectVal || 0));
                  const amt = a > 0 ? a : balanceDue;
                  openPaymentQrModal(ctx, { amountDue: amt, title: 'Scan & Pay via UPI' });
                }
              }, [iconSvg('qr', 18), ` Show Full-Screen QR (${fmtInr(Math.max(0, Number(collectVal || 0)) > 0 ? Number(collectVal) : balanceDue)})`]),
              !ctx.state.settings?.payment_qr_url ? el('div', {
                class: 'muted',
                style: 'font-size:11px;margin-top:5px',
                text: 'No UPI QR uploaded yet. Admin/Owner can upload it in Settings → Payment QR & Alarm.'
              }) : null
            ]) : null,
            el('button', {
              class: 'btn outline block mt-8',
              text: `Close Session Now (Keep ${fmtInr(balanceDue)} Pending)`,
              onClick: async () => { root.innerHTML = ''; await actions.stopSession(session.id, discount, adjustment, reason); }
            }),
            el('button', {
              class: 'btn text-btn block mt-8',
              text: `Complete Without Remaining (Waive ${fmtInr(balanceDue)})`,
              onClick: async () => {
                root.innerHTML = '';
                const waiveNote = `Waived ${fmtInr(balanceDue)}`;
                const mergedReason = reason.trim() ? `${reason.trim()} • ${waiveNote}` : waiveNote;
                await actions.stopSession(session.id, discount + balanceDue, adjustment, mergedReason);
              }
            })
          ]),
        el('button', {
          class: 'btn text-btn mt-8',
          text: showAdj ? 'Hide Discount / Adjustment' : 'Add Discount / Adjustment (optional)',
          onClick: () => { showAdj = !showAdj; draw(); }
        }),
        showAdj ? el('div', { class: 'grid-2' }, [
          el('div', {}, [el('label', { text: 'Discount (₹)' }), el('input', { type: 'number', value: discount, onInput: (e) => { discount = Math.max(0, Number(e.target.value || 0)); } })]),
          el('div', {}, [el('label', { text: 'Adjustment (+/- ₹)' }), el('input', { type: 'number', value: adjustment, onInput: (e) => { adjustment = Number(e.target.value || 0); } })])
        ]) : null,
        showAdj ? el('div', {}, [
          el('label', { text: 'Reason' }),
          el('input', { value: reason, placeholder: 'Optional reason', onInput: (e) => { reason = e.target.value; } }),
          el('button', { class: 'btn outline sm mt-8', text: 'Apply Discount / Adjustment', onClick: draw })
        ]) : null,
        el('div', { class: 'btn-row mt-12' }, [
          el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
          footerBtn
        ])
      ])
    ]));
  }
  draw();
}

export function openPaymentModal(ctx, session) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const root = document.getElementById('modal-root');
  const calc = calculateBill(session, Date.now());
  const live = isLiveStatus(session.status);
  const totalNow = live ? calc.total : Number(session.total_amount || 0);
  const netPaid = Math.max(0, Number(session.paid_amount || 0) - Number(session.refunded_amount || 0));
  const dueNow = Math.max(0, Math.round((totalNow - netPaid) * 100) / 100);
  const zeroDue = dueNow <= 0.009;
  let amountVal = '';
  let method = 'CASH';
  let note = '';

  function draw() {
    root.innerHTML = '';
    const confirmBtn = el('button', { class: 'btn', text: zeroDue ? 'Record Extra Payment' : 'Save Payment', disabled: !(Number(amountVal || 0) > 0) });
    const closeBtn = el('button', { class: 'btn outline block mt-8 hidden' });
    const remHint = el('div', { class: 'muted', style: 'font-size:12px;margin-top:4px' });

    function updateHint() {
      const a = Math.max(0, Number(amountVal || 0));
      confirmBtn.disabled = !(a > 0);
      if (live && caps.canOperateSessions && a > 0) {
        closeBtn.classList.remove('hidden');
        closeBtn.textContent = `Save ${fmtInr(a)} & Close Session`;
      } else {
        closeBtn.classList.add('hidden');
      }
      if (dueNow > 0 && a > 0) {
        const rem = Math.max(0, Math.round((dueNow - a) * 100) / 100);
        remHint.textContent = rem <= 0.009 ? 'Remaining after payment: ₹0 (Fully Paid)' : `Remaining after payment: ${fmtInr(rem)}`;
      } else {
        remHint.textContent = '';
      }
    }

    const amtIn = el('input', {
      type: 'number', placeholder: 'Enter amount received', value: amountVal,
      onInput: (e) => { amountVal = e.target.value; updateHint(); }
    });
    updateHint();

    confirmBtn.addEventListener('click', async () => {
      const a = Number(amountVal || 0);
      if (!(a > 0)) return;
      root.innerHTML = '';
      await actions.recordPayment(session.id, a, method, note);
    });
    closeBtn.addEventListener('click', async () => {
      const a = Number(amountVal || 0);
      if (!(a > 0)) return;
      root.innerHTML = '';
      await actions.stopSessionWithPayment(session.id, a, method, session.discount_amount || 0, session.adjustment_amount || 0, session.adjustment_reason || '');
    });

    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('h2', { text: 'Record Payment' }),
        el('div', {
          class: `notice ${zeroDue ? 'ok' : ''}`,
          text: zeroDue
            ? `Advance Paid — ₹0 Remaining. Total: ${fmtInr(totalNow)} • Paid: ${fmtInr(netPaid)}.`
            : `Remaining Amount: ${fmtInr(dueNow)}. Total: ${fmtInr(totalNow)} • Paid So Far: ${fmtInr(netPaid)}. Enter any amount received (partial or full).`
        }),
        live && zeroDue ? el('button', {
          class: 'btn success block mb-8', text: 'Complete Session with ₹0',
          onClick: async () => { root.innerHTML = ''; await actions.stopSession(session.id, session.discount_amount || 0, session.adjustment_amount || 0, session.adjustment_reason || ''); }
        }) : null,
        dueNow > 0 ? el('div', { class: 'chip-row' }, [el('button', {
          class: 'chip', text: `Fill Full Remaining (${fmtInr(dueNow)})`,
          onClick: () => { amountVal = fmtNumInput(dueNow); draw(); }
        })]) : null,
        el('label', { text: zeroDue ? 'Optional Extra Amount (₹)' : 'Amount Received (₹) *' }), amtIn, remHint,
        el('label', { text: 'Payment Mode' }),
        el('div', { class: 'chip-row' }, PAYMENT_METHODS.map((pm) => el('button', {
          class: `chip ${method === pm.id ? 'selected' : ''}`, text: pm.label,
          onClick: () => { method = pm.id; draw(); }
        }))),
        method === 'UPI' ? el('div', { class: 'mt-8' }, [
          el('button', {
            class: 'btn block',
            onClick: () => {
              const a = Math.max(0, Number(amountVal || 0));
              const qrAmt = a > 0 ? a : dueNow;
              openPaymentQrModal(ctx, { amountDue: qrAmt > 0.009 ? qrAmt : null, title: 'Scan & Pay via UPI' });
            }
          }, [iconSvg('qr', 18), dueNow > 0.009 ? ` Show Full-Screen QR (${fmtInr(dueNow)})` : ' Show Full-Screen QR']),
          !state.settings?.payment_qr_url ? el('div', {
            class: 'muted',
            style: 'font-size:11px;margin-top:5px',
            text: 'No UPI QR uploaded yet. Admin/Owner can upload it in Settings → Payment QR & Alarm.'
          }) : null
        ]) : null,
        el('label', { text: 'Reference / Note (optional)' }),
        el('input', { value: note, placeholder: 'UPI ref / note', onInput: (e) => { note = e.target.value; } }),
        closeBtn,
        !live && dueNow > 0.009 && caps.canOperateSessions ? el('button', {
          class: 'btn text-btn block mt-8',
          text: `Complete Without Remaining (Waive ${fmtInr(dueNow)})`,
          onClick: () => openWaiveBalanceModal(ctx, session)
        }) : null,
        el('div', { class: 'btn-row mt-12' }, [
          el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
          confirmBtn
        ])
      ])
    ]));
  }
  draw();
}

export function openPaymentQrModal(ctx, opts = {}) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const root = document.getElementById('modal-root');
  const src = opts.overrideSettings || state.settings || {};
  const amountDue = opts.amountDue != null && Number(opts.amountDue) > 0.009 ? Number(opts.amountDue) : null;
  const title = opts.title || 'Scan & Pay (UPI QR)';
  const qrUrl = src.payment_qr_url || '';
  const upiId = String(src.payment_upi_id || '').trim();
  const label = String(src.payment_qr_label || state.settings?.business_name || state.activeGroup?.name || 'Mini Construction Zone').trim();

  const onKeyDown = (e) => { if (e.key === 'Escape') closeOverlay(); };
  const closeOverlay = () => {
    window.removeEventListener('keydown', onKeyDown);
    overlay.remove();
  };

  // Full-screen dark high-contrast viewer stacked above any payment/settle modal so form state is preserved
  const overlay = el('div', {
    class: 'qr-fullscreen-backdrop',
    role: 'dialog',
    'aria-modal': 'true',
    'aria-label': title
  }, [
    el('div', { class: 'qr-fullscreen-topbar' }, [
      el('div', { class: 'qr-fullscreen-title' }, [
        iconSvg('qr', 22),
        el('span', { text: title })
      ]),
      el('button', {
        class: 'qr-fullscreen-close-icon',
        'aria-label': 'Close QR',
        onClick: closeOverlay
      }, [iconSvg('close', 20)])
    ]),
    el('div', { class: 'qr-fullscreen-body' }, [
      amountDue ? el('div', { class: 'qr-fullscreen-amount' }, [
        el('div', { class: 'k', text: 'AMOUNT TO PAY' }),
        el('div', { class: 'v mono', text: fmtInr(amountDue) })
      ]) : null,
      el('div', { class: 'qr-fullscreen-box' }, [
        qrUrl
          ? el('img', { src: qrUrl, alt: 'Payment QR Code' })
          : el('div', { class: 'qr-empty' }, [
            iconSvg('qr', 64),
            el('div', { style: 'font-weight:700;color:#1e293b', text: 'No Payment QR uploaded yet' }),
            el('div', { text: 'Ask your Admin or Owner to upload the UPI QR in Settings → Payment QR & Alarm.' })
          ])
      ]),
      el('div', { style: 'font-weight:800;font-size:calc(18px * var(--font-scale));margin-top:16px;color:#fff', text: label }),
      upiId ? el('button', {
        class: 'qr-fullscreen-upi-btn',
        onClick: () => actions.copyText(upiId, 'Copied UPI ID')
      }, [iconSvg('copy', 15), ` ${upiId}`]) : null,
      el('div', { class: 'qr-fullscreen-hint', text: 'Tip: Hold steady or raise screen brightness for quick scanning.' }),
      !opts.overrideSettings && caps.canManageTeam ? el('button', {
        class: 'btn text-btn mt-8',
        style: 'color:#93c5fd',
        text: qrUrl ? 'Change QR in Settings' : 'Upload Payment QR in Settings',
        onClick: () => { closeOverlay(); root.innerHTML = ''; actions.openSub('payment_qr'); }
      }) : null
    ]),
    el('div', { class: 'qr-fullscreen-footer' }, [
      el('button', {
        class: 'qr-fullscreen-close-btn',
        onClick: closeOverlay
      }, [iconSvg('close', 18), ' Close'])
    ])
  ]);
  window.addEventListener('keydown', onKeyDown);
  root.appendChild(overlay);
}

export function openWaiveBalanceModal(ctx, session) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  const netPaid = Math.max(0, Number(session.paid_amount || 0) - Number(session.refunded_amount || 0));
  const remaining = Math.max(0, Math.round((Number(session.total_amount || 0) - netPaid) * 100) / 100);
  const reasonIn = el('input', { placeholder: 'e.g. Discount agreed, regular customer' });

  root.innerHTML = '';
  root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
    el('div', { class: 'modal' }, [
      el('h2', { text: 'Complete Without Remaining?' }),
      el('div', { class: 'card', style: 'margin:0 0 10px;padding:12px;background:var(--surface-alt)' }, [
        kvRow('Session', `${session.snap_toy_name} • ${session.customer_name}`),
        kvRow('Total Bill', fmtInr(session.total_amount), 'mono'),
        kvRow('Already Paid', fmtInr(netPaid), 'mono'),
        kvRow('Waived / Skipped', fmtInr(remaining), 'mono err'),
        el('div', { class: 'divider' }),
        kvRow('Remaining After', '₹0 (Completed)', 'mono ok')
      ]),
      el('div', {
        class: 'notice',
        text: `No cash or UPI payment will be added. This removes ${fmtInr(remaining)} from Pending Pay and records the waiver in the Activity Log.`
      }),
      el('label', { text: 'Reason (optional)' }), reasonIn,
      el('div', { class: 'btn-row mt-12' }, [
        el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
        el('button', {
          class: 'btn',
          text: 'Complete with ₹0 Remaining',
          onClick: async () => {
            root.innerHTML = '';
            await actions.waiveSessionBalance(session.id, reasonIn.value.trim());
          }
        })
      ])
    ])
  ]));
}

export function openRefundModal(ctx, session) {
  const { actions } = ctx;
  const root = document.getElementById('modal-root');
  let amountVal = '';
  let method = 'CASH';
  let reason = '';
  const maxRefund = Math.max(0, Number(session.paid_amount || 0) - Number(session.refunded_amount || 0));

  function draw() {
    root.innerHTML = '';
    const confirmBtn = el('button', { class: 'btn danger', text: 'Confirm Refund', disabled: !(Number(amountVal || 0) > 0) });
    const amtIn = el('input', {
      type: 'number', placeholder: `Up to ${fmtInr(maxRefund)}`, value: amountVal,
      onInput: (e) => { amountVal = e.target.value; confirmBtn.disabled = !(Number(amountVal || 0) > 0); }
    });
    confirmBtn.addEventListener('click', async () => {
      const a = Number(amountVal || 0);
      if (!(a > 0)) return;
      root.innerHTML = '';
      await actions.recordRefund(session.id, a, method, reason);
    });
    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('h2', { text: 'Issue Refund' }),
        el('div', { class: 'notice err', text: `Maximum refundable for this session: ${fmtInr(maxRefund)}` }),
        el('label', { text: 'Refund Amount (₹) *' }), amtIn,
        el('label', { text: 'Refund Mode' }),
        el('div', { class: 'chip-row' }, PAYMENT_METHODS.map((pm) => el('button', {
          class: `chip ${method === pm.id ? 'selected' : ''}`, text: pm.label,
          onClick: () => { method = pm.id; draw(); }
        }))),
        el('label', { text: 'Refund Reason' }),
        el('input', { value: reason, placeholder: 'Reason', onInput: (e) => { reason = e.target.value; } }),
        el('div', { class: 'btn-row mt-12' }, [
          el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
          confirmBtn
        ])
      ])
    ]));
  }
  draw();
}

export function renderToys(ctx) {
  const { state, actions } = ctx;
  const caps = roleCaps(state.activeGroup?.role);
  const q = (state.toySearch || '').toLowerCase();
  const sf = state.toyStatusFilter || '';

  const filtered = state.toys.filter((t) => {
    const mq = !q || t.name.toLowerCase().includes(q) || t.toy_code.toLowerCase().includes(q) || t.category.toLowerCase().includes(q);
    const ms = !sf || t.status === sf;
    return mq && ms;
  });

  const searchIn = el('input', {
    placeholder: 'Search name, ID, or category…', value: state.toySearch || '',
    onInput: (e) => { state.toySearch = e.target.value; ctx.rerender(true); }
  });

  const out = [
    el('div', { class: 'section-head' }, [
      el('div', {}, [
        el('h2', { text: 'Toy Inventory' }),
        el('div', { class: 'sub', text: `${state.toys.length} unlimited configurable toys` })
      ]),
      caps.canManageToys ? el('button', { class: 'btn sm', text: '+ Add Toy', onClick: () => openToyEditorModal(ctx, null) }) : null
    ]),
    searchIn,
    el('div', { class: 'chip-row mt-8 mb-8' }, [
      el('button', { class: `chip ${!sf ? 'selected' : ''}`, text: `All (${state.toys.length})`, onClick: () => { state.toyStatusFilter = ''; ctx.rerender(); } }),
      ...['AVAILABLE', 'IN_USE', 'MAINTENANCE'].map((st) => el('button', {
        class: `chip ${sf === st ? 'selected' : ''}`,
        text: `${st.replace('_', ' ')} (${state.toys.filter((t) => t.status === st).length})`,
        onClick: () => { state.toyStatusFilter = sf === st ? '' : st; ctx.rerender(); }
      }))
    ])
  ];

  if (!filtered.length) {
    out.push(el('div', { class: 'card', style: 'text-align:center;padding:24px' }, [
      el('div', { style: 'font-weight:800;font-size:17px', text: 'Your bay is ready' }),
      el('p', { class: 'muted', text: 'Add excavators, dumpers, cranes, or bulldozers with independent rates and billing increments.' })
    ]));
    return out;
  }

  filtered.forEach((toy) => {
    out.push(el('div', { class: 'card' }, [
      el('div', { style: 'display:flex;justify-content:space-between;align-items:flex-start;gap:10px' }, [
        el('div', { style: 'display:flex;align-items:center;gap:12px;min-width:0' }, [
          vehicleBadge(toy.category, 'lg'),
          el('div', { style: 'min-width:0' }, [
            el('div', { style: 'font-weight:800;font-size:17px', text: toy.name }),
            el('div', { class: 'muted', style: 'font-size:12px', text: `${toy.toy_code} • ${toy.category}` })
          ])
        ]),
        el('span', { class: `pill ${statusPillClass(toy.status)}`, text: toy.status.replace('_', ' ') })
      ]),
      toy.description ? el('p', { class: 'muted', style: 'margin:8px 0 0;font-size:13px', text: toy.description }) : null,
      el('div', { class: 'metric-pair mt-8' }, [
        el('div', { class: 'metric-box' }, [
          el('div', { class: 'ml', text: 'Rate' }),
          el('div', { class: 'mv', text: `${fmtInr(toy.rental_rate)} / ${pricingLabel(toy.pricing_method)}` })
        ]),
        el('div', { class: 'metric-box' }, [
          el('div', { class: 'ml', text: 'Rules' }),
          el('div', { class: 'mv', style: 'font-family:inherit;font-size:12px', text: `${roundingLabel(toy.rounding_mode)} • Grace ${toy.grace_period_minutes}m` })
        ])
      ]),
      el('div', { class: 'btn-row mt-12' }, [
        toy.status === 'AVAILABLE' && caps.canOperateSessions
          ? el('button', { class: 'btn sm', text: '▶ Rent Now', onClick: () => actions.openStartSession(toy.id) }) : null,
        caps.canManageToys && toy.status === 'AVAILABLE'
          ? el('button', { class: 'btn outline sm', text: 'Service', onClick: () => actions.updateToyStatus(toy.id, 'MAINTENANCE', 'Routine check') }) : null,
        caps.canManageToys && toy.status === 'MAINTENANCE'
          ? el('button', { class: 'btn success sm', text: 'Mark Ready', onClick: () => actions.updateToyStatus(toy.id, 'AVAILABLE', '') }) : null,
        caps.canManageToys
          ? el('button', { class: 'btn outline sm', text: 'Edit', onClick: () => openToyEditorModal(ctx, toy) }) : null
      ])
    ]));
  });
  return out;
}

export function openToyEditorModal(ctx, existing) {
  const { state, actions } = ctx;
  const root = document.getElementById('modal-root');
  const form = {
    name: existing?.name || '',
    toy_code: existing?.toy_code || '',
    category: existing?.category || 'Excavator',
    description: existing?.description || '',
    pricing_method: existing?.pricing_method || state.settings?.default_pricing_method || 'PER_10_MIN',
    rental_rate: existing?.rental_rate ?? 50,
    minimum_charge: existing?.minimum_charge ?? 75,
    grace_period_minutes: existing?.grace_period_minutes ?? 1,
    rounding_mode: existing?.rounding_mode || 'ROUND_UP',
    fixed_package_minutes: existing?.fixed_package_minutes ?? 30,
    minMins: existing ? 0 : 15
  };

  function recalcMin() {
    const r = Number(form.rental_rate || 0);
    const inc = pricingIncrement(form.pricing_method);
    if (form.minMins <= 0 || r <= 0 || inc <= 0) { form.minimum_charge = 0; return; }
    form.minimum_charge = Math.ceil(form.minMins / inc) * r;
  }

  function draw() {
    root.innerHTML = '';
    const saveBtn = el('button', { class: 'btn', text: 'Save Toy', disabled: !form.name.trim() || !form.toy_code.trim() });
    const syncSave = () => { saveBtn.disabled = !form.name.trim() || !form.toy_code.trim(); };
    const previewEl = el('div', { class: 'notice neutral' });
    const minChargeIn = el('input', {
      type: 'number', value: form.minimum_charge,
      onInput: (e) => { form.minimum_charge = Number(e.target.value || 0); syncPreview(); }
    });
    const syncPreview = () => {
      previewEl.textContent = `Preview: ${fmtInr(form.rental_rate)} per ${pricingLabel(form.pricing_method)} • Min ${fmtInr(form.minimum_charge)} • ${roundingLabel(form.rounding_mode)} after ${form.grace_period_minutes}m grace`;
    };
    syncPreview();

    saveBtn.addEventListener('click', async () => {
      root.innerHTML = '';
      await actions.saveToy({
        ...form,
        id: existing?.id,
        group_id: state.activeGroup.id,
        status: existing?.status || 'AVAILABLE',
        maintenance_notes: existing?.maintenance_notes || '',
        billing_increment_minutes: pricingIncrement(form.pricing_method)
      }, !existing);
    });

    root.appendChild(el('div', { class: 'modal-backdrop', onClick: (e) => { if (e.target.classList.contains('modal-backdrop')) root.innerHTML = ''; } }, [
      el('div', { class: 'modal' }, [
        el('h2', { text: existing ? 'Edit Toy Details' : 'Add Toy to Fleet' }),
        el('label', { text: 'Toy Name *' }),
        el('input', { value: form.name, placeholder: 'e.g. CAT Excavator 01', onInput: (e) => { form.name = e.target.value; syncSave(); } }),
        el('label', { text: 'Unique Toy ID / Code *' }),
        el('input', { value: form.toy_code, placeholder: 'e.g. EXC-01', onInput: (e) => { form.toy_code = e.target.value.toUpperCase(); e.target.value = form.toy_code; syncSave(); } }),
        el('label', { text: 'Category' }),
        el('div', { class: 'chip-row wrap' }, TOY_CATEGORIES.map((c) => el('button', {
          class: `chip ${form.category.toLowerCase() === c.toLowerCase() ? 'selected' : ''}`, text: c,
          onClick: () => { form.category = c; draw(); }
        }))),
        el('div', { class: 'card compact mt-12', style: 'background:var(--surface-variant);border:none' }, [
          el('div', { style: 'font-weight:800;font-size:13px', text: '1. Price & Minutes Setup' }),
          el('label', { text: 'Price (₹)' }),
          el('input', {
            type: 'number', value: form.rental_rate,
            onInput: (e) => { form.rental_rate = Number(e.target.value || 0); recalcMin(); minChargeIn.value = form.minimum_charge; syncPreview(); }
          }),
          el('label', { text: 'For Every (Minutes)' }),
          el('div', { class: 'chip-row wrap' }, PRICING_METHODS.map((pm) => el('button', {
            class: `chip ${form.pricing_method === pm.id ? 'selected' : ''}`, text: pm.short,
            onClick: () => { form.pricing_method = pm.id; recalcMin(); draw(); }
          }))),
          form.pricing_method === 'FIXED_PACKAGE' ? el('div', {}, [
            el('label', { text: 'Package Duration (Minutes)' }),
            el('input', { type: 'number', value: form.fixed_package_minutes, onInput: (e) => { form.fixed_package_minutes = Number(e.target.value || 30); } })
          ]) : null
        ]),
        el('div', { class: 'card compact', style: 'background:var(--primary-container);border:none;color:var(--on-primary-container)' }, [
          el('div', { style: 'font-weight:800;font-size:13px', text: '2. Minimum Play Time per Session' }),
          el('div', { class: 'chip-row wrap mt-8' }, [
            [15, '15 min (Rec)'], [10, '10 min'], [30, '30 min'], [0, 'No Min']
          ].map(([m, label]) => el('button', {
            class: `chip ${form.minMins === m ? 'selected' : ''}`, text: label,
            onClick: () => { form.minMins = m; recalcMin(); draw(); }
          }))),
          el('div', { class: 'grid-2 mt-8' }, [
            el('div', {}, [el('label', { text: 'Minimum Charge (₹)' }), minChargeIn]),
            el('div', {}, [el('label', { text: 'Grace (min)' }), el('input', { type: 'number', value: form.grace_period_minutes, onInput: (e) => { form.grace_period_minutes = Number(e.target.value || 0); syncPreview(); } })])
          ])
        ]),
        previewEl,
        el('label', { text: 'Billing Rounding' }),
        el('div', { class: 'chip-row' }, ROUNDING_MODES.map((rm) => el('button', {
          class: `chip ${form.rounding_mode === rm.id ? 'selected' : ''}`, text: rm.label,
          onClick: () => { form.rounding_mode = rm.id; draw(); }
        }))),
        el('label', { text: 'Description / Notes (optional)' }),
        el('input', { value: form.description, placeholder: 'Notes', onInput: (e) => { form.description = e.target.value; } }),
        el('div', { class: 'btn-row mt-12' }, [
          el('button', { class: 'btn outline', text: 'Cancel', onClick: () => { root.innerHTML = ''; } }),
          saveBtn
        ])
      ])
    ]));
  }
  draw();
}
