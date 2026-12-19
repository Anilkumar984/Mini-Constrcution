// Pure-JS CSV & 7-sheet Excel (.xlsx) exporter (zero external dependencies)

function csvEscape(val) {
  const s = val == null ? '' : String(val);
  return /[",\n\r]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

function xmlEscape(val) {
  return String(val == null ? '' : val)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function colName(idx) {
  let s = '';
  let n = idx + 1;
  while (n > 0) {
    const r = (n - 1) % 26;
    s = String.fromCharCode(65 + r) + s;
    n = Math.floor((n - 1) / 26);
  }
  return s;
}

function buildSheetXml(rows) {
  const body = rows.map((row, rIdx) => {
    const cells = row.map((v, cIdx) => {
      const ref = `${colName(cIdx)}${rIdx + 1}`;
      if (typeof v === 'number' && Number.isFinite(v)) {
        return `<c r="${ref}"><v>${v}</v></c>`;
      }
      return `<c r="${ref}" t="inlineStr"><is><t>${xmlEscape(v)}</t></is></c>`;
    }).join('');
    return `<row r="${rIdx + 1}">${cells}</row>`;
  }).join('');
  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>${body}</sheetData></worksheet>`;
}

// CRC32 for uncompressed ZIP (store method 0)
const CRC_TABLE = new Uint32Array(256).map((_, i) => {
  let c = i;
  for (let j = 0; j < 8; j++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
  return c >>> 0;
});

function crc32(bytes) {
  let c = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) c = CRC_TABLE[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}

function u16(n) { return [n & 0xff, (n >>> 8) & 0xff]; }
function u32(n) { return [n & 0xff, (n >>> 8) & 0xff, (n >>> 16) & 0xff, (n >>> 24) & 0xff]; }

function buildZipStore(files) {
  const enc = new TextEncoder();
  const chunks = [];
  const central = [];
  let offset = 0;

  for (const f of files) {
    const nameBytes = enc.encode(f.name);
    const dataBytes = enc.encode(f.content);
    const crc = crc32(dataBytes);

    const local = new Uint8Array([
      0x50, 0x4b, 0x03, 0x04, ...u16(20), ...u16(0), ...u16(0), ...u16(0), ...u16(0),
      ...u32(crc), ...u32(dataBytes.length), ...u32(dataBytes.length),
      ...u16(nameBytes.length), ...u16(0)
    ]);
    chunks.push(local, nameBytes, dataBytes);

    const cd = new Uint8Array([
      0x50, 0x4b, 0x01, 0x02, ...u16(20), ...u16(20), ...u16(0), ...u16(0), ...u16(0), ...u16(0),
      ...u32(crc), ...u32(dataBytes.length), ...u32(dataBytes.length),
      ...u16(nameBytes.length), ...u16(0), ...u16(0), ...u16(0), ...u16(0), ...u32(0), ...u32(offset)
    ]);
    central.push(cd, nameBytes);
    offset += local.length + nameBytes.length + dataBytes.length;
  }

  const cdStart = offset;
  const cdLen = central.reduce((s, a) => s + a.length, 0);
  const eocd = new Uint8Array([
    0x50, 0x4b, 0x05, 0x06, ...u16(0), ...u16(0),
    ...u16(files.length), ...u16(files.length),
    ...u32(cdLen), ...u32(cdStart), ...u16(0)
  ]);

  return new Blob([...chunks, ...central, eocd], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  });
}

function triggerDownload(blob, fileName) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

function buildExportSheets(snap) {
  const totalCollected = snap.payments.reduce((s, p) => s + Number(p.amount || 0), 0);
  const totalRefunds = snap.refunds.reduce((s, r) => s + Number(r.amount || 0), 0);
  const totalExpenses = snap.expenses.reduce((s, e) => s + Number(e.amount || 0), 0);
  const totalPending = snap.sessions
    .filter((x) => x.status === 'COMPLETED')
    .reduce((s, x) => s + Math.max(0, Number(x.balance_amount || 0)), 0);

  return [
    {
      name: 'Dashboard Summary',
      rows: [
        ['Business Name', snap.businessName || 'Mini Construction Zone'],
        ['Exported At', new Date().toISOString()],
        ['Timezone', 'Asia/Kolkata'],
        [],
        ['Metric', 'Value'],
        ['Total Toys', snap.toys.length],
        ['Total Sessions', snap.sessions.length],
        ['Total Collected (INR)', Number(totalCollected.toFixed(2))],
        ['Total Refunded (INR)', Number(totalRefunds.toFixed(2))],
        ['Total Expenses (INR)', Number(totalExpenses.toFixed(2))],
        ['Pending Payments (INR)', Number(totalPending.toFixed(2))],
        ['Net Collection (INR)', Number((totalCollected - totalRefunds - totalExpenses).toFixed(2))]
      ]
    },
    {
      name: 'Toy Inventory',
      rows: [
        ['Code', 'Name', 'Category', 'Pricing Method', 'Rate', 'Min Charge', 'Grace (m)', 'Rounding', 'Status', 'Notes'],
        ...snap.toys.map((t) => [
          t.toy_code, t.name, t.category, t.pricing_method, Number(t.rental_rate || 0),
          Number(t.minimum_charge || 0), Number(t.grace_period_minutes || 0), t.rounding_mode, t.status, t.maintenance_notes || ''
        ])
      ]
    },
    {
      name: 'Sessions',
      rows: [
        ['Toy', 'Customer', 'Phone', 'Operator', 'Status', 'Started At', 'Ended At', 'Planned (m)', 'Billable (m)', 'Subtotal', 'Discount', 'Adjustment', 'Total', 'Paid', 'Refunded', 'Balance'],
        ...snap.sessions.map((s) => [
          s.snap_toy_name, s.customer_name, s.customer_phone || '', s.operator_name, s.status,
          s.started_at, s.ended_at || '', s.planned_minutes ?? '', Number(s.billable_minutes || 0),
          Number(s.subtotal_amount || 0), Number(s.discount_amount || 0), Number(s.adjustment_amount || 0),
          Number(s.total_amount || 0), Number(s.paid_amount || 0), Number(s.refunded_amount || 0), Number(s.balance_amount || 0)
        ])
      ]
    },
    {
      name: 'Payments',
      rows: [
        ['Paid At', 'Session ID', 'Type', 'Method', 'Amount', 'Operator', 'Note'],
        ...snap.payments.map((p) => [
          p.paid_at, p.session_id, p.payment_type, p.payment_method, Number(p.amount || 0), p.operator_name, p.reference_note || ''
        ])
      ]
    },
    {
      name: 'Expenses',
      rows: [
        ['Date', 'Category', 'Description', 'Method', 'Amount', 'Recorded By'],
        ...snap.expenses.map((e) => [
          e.expense_date, e.category, e.description || '', e.payment_method, Number(e.amount || 0), e.recorded_by_name
        ])
      ]
    },
    {
      name: 'Operators',
      rows: [
        ['Name', 'Email', 'Role', 'Active', 'Joined At'],
        ...snap.members.map((m) => [m.display_name, m.email, m.role, m.is_active ? 'YES' : 'NO', m.joined_at])
      ]
    },
    {
      name: 'Audit History',
      rows: [
        ['Created At', 'Actor', 'Action', 'Entity Type', 'Details'],
        ...snap.auditLogs.map((a) => [a.created_at, a.actor_name || 'System', a.action, a.entity_type, JSON.stringify(a.details || {})])
      ]
    }
  ];
}

export function downloadCsvExport(snap, stamp) {
  const sheets = buildExportSheets(snap);
  const lines = [];
  for (const sh of sheets) {
    lines.push(`=== ${sh.name} ===`);
    for (const row of sh.rows) lines.push(row.map(csvEscape).join(','));
    lines.push('');
  }
  const fileName = `MCZ_Export_${stamp}.csv`;
  triggerDownload(new Blob([lines.join('\r\n')], { type: 'text/csv;charset=utf-8' }), fileName);
  return fileName;
}

export function downloadExcelExport(snap, stamp) {
  const sheets = buildExportSheets(snap);
  const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">` +
    `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>` +
    `<Default Extension="xml" ContentType="application/xml"/>` +
    `<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>` +
    sheets.map((_, i) => `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`).join('') +
    `</Types>`;

  const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>` +
    `</Relationships>`;

  const wbXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>` +
    sheets.map((s, i) => `<sheet name="${xmlEscape(s.name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`).join('') +
    `</sheets></workbook>`;

  const wbRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
    `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
    sheets.map((_, i) => `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`).join('') +
    `</Relationships>`;

  const files = [
    { name: '[Content_Types].xml', content: contentTypes },
    { name: '_rels/.rels', content: rootRels },
    { name: 'xl/workbook.xml', content: wbXml },
    { name: 'xl/_rels/workbook.xml.rels', content: wbRels },
    ...sheets.map((s, i) => ({ name: `xl/worksheets/sheet${i + 1}.xml`, content: buildSheetXml(s.rows) }))
  ];

  const fileName = `MCZ_Backup_${stamp}.xlsx`;
  triggerDownload(buildZipStore(files), fileName);
  return fileName;
}
