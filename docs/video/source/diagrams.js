// SVG diagrams for the walkthrough. Canvas: 1776 x 830.
const C = { ink: '#e8ecf6', mute: '#8f9bbb', line: '#3a4669', panel: '#141b2d', panel2: '#1a2238',
  blue: '#6ea8ff', green: '#8be3c4', amber: '#ffc76b', red: '#ff8f8f', violet: '#c792ea', cyan: '#7fdbca' };
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

const defs = () => `<defs>${Object.entries(C).map(([k, v]) =>
  `<marker id="ar-${k}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="9" markerHeight="9" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="${v}"/></marker>`).join('')}</defs>`;

function box(x, y, w, h, title, sub, color = C.blue, opts = {}) {
  const lines = Array.isArray(sub) ? sub : sub ? [sub] : [];
  const ts = opts.ts || 28;
  const total = ts + lines.length * 24;
  let ty = y + h / 2 - total / 2 + ts * 0.8;
  let out = `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="16" fill="${opts.fill || C.panel}" stroke="${color}" stroke-width="2.5"/>`;
  out += `<text x="${x + w / 2}" y="${ty}" text-anchor="middle" font-size="${ts}" font-weight="700" fill="${C.ink}">${esc(title)}</text>`;
  lines.forEach((l, i) => {
    out += `<text x="${x + w / 2}" y="${ty + 30 + i * 24}" text-anchor="middle" font-size="19" fill="${C.mute}">${esc(l)}</text>`;
  });
  return out;
}
const arrow = (d, color = C.mute, dashed = false, width = 2.5) =>
  `<path d="${d}" fill="none" stroke="${color}" stroke-width="${width}" ${dashed ? 'stroke-dasharray="9 7"' : ''} marker-end="url(#ar-${Object.keys(C).find((k) => C[k] === color)})"/>`;
const label = (x, y, text, color = C.mute, size = 19, anchor = 'middle', weight = 500) =>
  `<text x="${x}" y="${y}" text-anchor="${anchor}" font-size="${size}" font-weight="${weight}" fill="${color}">${esc(text)}</text>`;
const pill = (x, y, text, color) => {
  const w = text.length * 10.5 + 26;
  return `<rect x="${x - w / 2}" y="${y - 19}" width="${w}" height="28" rx="14" fill="#0d1220" stroke="${color}" stroke-width="1.5"/>` +
    label(x, y, text, color, 17);
};
const svg = (body) => `<svg viewBox="0 0 1776 830" xmlns="http://www.w3.org/2000/svg">${defs()}${body}</svg>`;

module.exports = {
  architecture() {
    const svcs = [
      ['Identity', 'orgwise_identity', C.violet],
      ['Event', 'orgwise_event', C.cyan],
      ['Expense', 'orgwise_expense', C.amber],
      ['Treasury', 'orgwise_treasury', C.green],
      ['Reporting', 'orgwise_reporting', C.blue],
    ];
    const sx = 690, sw = 360, sh = 104, ys = [20, 180, 340, 500, 660];
    let b = '';
    b += box(20, 300, 250, 140, 'React SPA', ['or Postman', 'port 3000'], C.mute);
    b += arrow('M 270 370 L 352 370', C.mute);
    b += box(355, 270, 250, 200, 'API Gateway', ['port 8080', 'JWT check', 'routing', '/internal → 404'], C.blue);
    svcs.forEach(([name, db, col], i) => {
      const y = ys[i];
      b += box(sx, y, sw, sh, name + ' service', 'DB: ' + db, col);
      b += arrow(`M 605 370 C 640 370, 650 ${y + sh / 2}, ${sx - 3} ${y + sh / 2}`, C.line, false, 2);
    });
    b += box(20, 560, 250, 110, 'Eureka', 'discovery · 8761', C.mute, { ts: 26 });
    b += box(20, 690, 250, 110, 'Config Server', 'config-repo · 8888', C.mute, { ts: 26 });
    b += label(290, 640, 'every service', C.mute, 18, 'start');
    b += label(290, 664, 'registers here', C.mute, 18, 'start');
    b += label(290, 744, 'and loads its', C.mute, 18, 'start');
    b += label(290, 768, 'settings here', C.mute, 18, 'start');
    // service-to-service calls (lanes on the right)
    const cy = (i, off = 0) => ys[i] + sh / 2 + off;
    const lane = (x, from, fo, to, to_, col) =>
      arrow(`M ${sx + sw} ${cy(from, fo)} L ${x} ${cy(from, fo)} L ${x} ${cy(to, to_)} L ${sx + sw + 6} ${cy(to, to_)}`, col, false, 2.5);
    const calls = [
      [1110, 2, -30, 0, 10, C.amber, 'Expense → Identity: is the officer still active?'],
      [1170, 2, -10, 1, 30, C.amber, 'Expense → Event: planned budget'],
      [1230, 1, 10, 2, -30 + 40, C.cyan, 'Event → Expense: reserved amount / has expenses'],
      [1290, 3, 0, 2, 30, C.green, 'Treasury → Expense: disburse / revert'],
      [1350, 4, -20, 3, 30, C.blue, 'Reporting → Treasury: balance, paid per event'],
      [1410, 4, 0, 2, 40, C.blue, 'Reporting → Expense: approved vs disbursed'],
      [1470, 4, 20, 1, -30, C.blue, 'Reporting → Event: events and budgets'],
    ];
    calls.forEach(([x, f, fo, t, to, col]) => { b += lane(x, f, fo, t, to, col); });
    b += `<rect x="1520" y="20" width="256" height="780" rx="16" fill="${C.panel}" stroke="${C.line}"/>`;
    b += label(1540, 60, 'SERVICE CALLS', C.green, 18, 'start', 700);
    let ly = 100;
    calls.forEach(([, , , , , col, text]) => {
      const [who, what] = text.split(': ');
      b += `<rect x="1540" y="${ly - 14}" width="16" height="16" rx="4" fill="${col}"/>`;
      b += label(1566, ly, who, C.ink, 18, 'start', 600);
      const words = what.split(' ');
      let line = '', yy = ly + 26;
      words.forEach((w) => {
        if ((line + ' ' + w).length > 21) { b += label(1566, yy, line.trim(), C.mute, 17, 'start'); yy += 22; line = ''; }
        line += ' ' + w;
      });
      b += label(1566, yy, line.trim(), C.mute, 17, 'start');
      ly = yy + 40;
    });
    return svg(b);
  },

  approval() {
    let b = '';
    const W = 300, H = 110;
    const st = {
      draft: [20, 40], fin: [430, 40], ops: [840, 40], pres: [1250, 40],
      appr: [1250, 380], disb: [1250, 640], rej: [640, 640],
    };
    b += box(...st.draft, W, H, 'DRAFT', 'Associate edits', C.mute);
    b += box(...st.fin, W, H, 'PENDING FINANCE', 'Finance Head decides', C.amber, { ts: 25 });
    b += box(...st.ops, W, H, 'PENDING OPERATIONS', 'Operations Head decides', C.amber, { ts: 23 });
    b += box(...st.pres, W, H, 'PENDING PRESIDENT', 'President decides', C.amber, { ts: 24 });
    b += box(...st.appr, W, H, 'APPROVED', 'ready to pay', C.green);
    b += box(...st.disb, W, H, 'DISBURSED', 'paid by Treasury', C.blue);
    b += box(...st.rej, W, H, 'REJECTED', 'final', C.red);
    b += arrow('M 320 95 L 427 95', C.ink); b += pill(374, 80, 'submit', C.ink);
    b += arrow('M 730 95 L 837 95', C.amber); b += pill(784, 135, 'event expense', C.amber);
    b += arrow('M 1140 95 L 1247 95', C.amber); b += pill(1194, 135, 'MAJOR ≥ 5000', C.amber);
    b += arrow('M 1400 150 L 1400 377', C.green); b += pill(1400, 270, 'approve', C.green);
    b += arrow('M 1060 150 C 1080 330, 1150 420, 1247 425', C.green); b += pill(1110, 330, 'MINOR < 5000', C.green);
    b += arrow('M 640 150 C 680 420, 1000 470, 1247 460', C.green); b += pill(830, 420, 'reimbursement', C.green);
    b += arrow('M 1400 490 L 1400 637', C.blue); b += pill(1400, 570, 'Treasury saga', C.blue);
    b += arrow('M 1440 640 L 1440 493', C.blue, true); b += pill(1530, 600, 'revert', C.blue);
    b += arrow('M 560 150 C 560 500, 640 600, 760 637', C.red, true);
    b += arrow('M 940 150 C 900 450, 840 560, 800 637', C.red, true);
    b += arrow('M 1290 150 C 1180 400, 980 560, 870 637', C.red, true);
    b += pill(560, 560, 'reject', C.red);
    // legend
    b += `<rect x="20" y="300" width="400" height="500" rx="16" fill="${C.panel}" stroke="${C.line}"/>`;
    b += label(44, 342, 'APPROVALS NEEDED', C.green, 18, 'start', 700);
    const rows = [
      ['Reimbursement', 'Finance Head'],
      ['Event expense, MINOR', 'Finance → Operations'],
      ['Event expense, MAJOR', 'Finance → Operations → President'],
    ];
    let y = 390;
    rows.forEach(([a, c]) => {
      b += label(44, y, a, C.ink, 22, 'start', 600);
      b += label(44, y + 30, c, C.mute, 19, 'start');
      y += 82;
    });
    b += label(44, y + 10, 'Rules in decide():', C.amber, 19, 'start', 600);
    b += label(44, y + 38, '• no self-approval', C.mute, 18, 'start');
    b += label(44, y + 62, '• role re-checked with Identity', C.mute, 18, 'start');
    return svg(b);
  },

  saga() {
    let b = '';
    const lanes = [
      ['Finance Head', 190, C.mute], ['API Gateway', 520, C.blue], ['Treasury · DisbursementSaga', 880, C.green],
      ['orgwise_treasury DB', 1240, C.green], ['Expense · internal API', 1600, C.amber],
    ];
    lanes.forEach(([n, x, col]) => {
      b += `<rect x="${x - 165}" y="0" width="330" height="62" rx="12" fill="${C.panel2}" stroke="${col}" stroke-width="2"/>`;
      b += label(x, 40, n, C.ink, 22, 'middle', 700);
      b += `<line x1="${x}" y1="62" x2="${x}" y2="790" stroke="${C.line}" stroke-width="2" stroke-dasharray="4 6"/>`;
    });
    const X = Object.fromEntries(lanes.map(([n, x]) => [n.split(' ')[0], x]));
    let y = 100;
    const msg = (from, to, text, col = C.ink, dashed = false) => {
      const x1 = X[from], x2 = X[to];
      const dir = x2 > x1 ? -4 : 4;
      b += arrow(`M ${x1} ${y} L ${x2 + dir} ${y}`, col, dashed);
      b += label((x1 + x2) / 2, y - 10, text, col === C.ink ? C.ink : col, 19);
      y += 50;
    };
    const tx = (text, col) => {
      b += `<rect x="${X.Treasury + 10}" y="${y - 30}" width="${X.orgwise_treasury - X.Treasury + 150}" height="38" rx="8" fill="${col}" fill-opacity=".1" stroke="${col}" stroke-opacity=".5"/>`;
      b += arrow(`M ${X.Treasury} ${y - 11} L ${X.orgwise_treasury - 4} ${y - 11}`, col);
      b += label(X.orgwise_treasury + 20, y - 4, text, col, 18, 'start', 600);
      y += 50;
    };
    msg('Finance', 'API', 'POST /transfers {expenseId}');
    msg('API', 'Treasury', 'forward (token checked)');
    msg('Treasury', 'Expense', 'GET /internal/expenses/{id}');
    msg('Expense', 'Treasury', 'approved snapshot', C.mute, true);
    b += label(X.Treasury - 170, y - 6, 'Step 1', C.green, 18, 'end', 700);
    tx('lock · debit · PENDING', C.green);
    b += label(X.Treasury - 170, y - 6, 'Step 2', C.amber, 18, 'end', 700);
    msg('Treasury', 'Expense', 'POST /{id}/disburse {reference}', C.amber);
    // alt frame: success
    const top1 = y - 30;
    b += label(X.Treasury - 170, y - 6, 'Step 3', C.green, 18, 'end', 700);
    msg('Expense', 'Treasury', 'DISBURSED', C.green, true);
    tx('transfer = COMPLETED', C.green);
    msg('Treasury', 'Finance', '201 Created + transfer', C.green, true);
    b += `<rect x="20" y="${top1}" width="1736" height="${y - top1 - 20}" rx="10" fill="none" stroke="${C.green}" stroke-opacity=".6" stroke-width="1.5"/>`;
    b += label(36, top1 + 26, 'success', C.green, 18, 'start', 700);
    // alt frame: failure
    y += 8;
    const top2 = y - 30;
    b += label(X.Treasury - 170, y - 6, 'Undo', C.red, 18, 'end', 700);
    msg('Treasury', 'Expense', 'POST /{id}/revert-disburse (best effort)', C.red, true);
    tx('refund · transfer = FAILED', C.red);
    msg('Treasury', 'Finance', '409 rejected  /  503 unreachable', C.red, true);
    b += `<rect x="20" y="${top2}" width="1736" height="${y - top2 - 20}" rx="10" fill="none" stroke="${C.red}" stroke-opacity=".6" stroke-width="1.5"/>`;
    b += label(36, top2 + 26, 'failure', C.red, 18, 'start', 700);
    b += label(888, Math.min(y + 14, 822), 'PendingTransferReconciler settles stale PENDING rows and retries unconfirmed reverts every minute', C.mute, 19);
    return svg(b);
  },

  reporting() {
    let b = '';
    b += box(20, 60, 380, 160, 'Event service', ['events + planned budgets'], C.cyan);
    b += box(20, 320, 380, 160, 'Expense service', ['approved − disbursed', '= reserved'], C.amber);
    b += box(20, 580, 380, 160, 'Treasury service', ['balance + paid per event'], C.green);
    b += box(600, 290, 400, 220, 'ReportService', ['getSummary()', 'getEventReport(id)', 'join rows by event ID'], C.blue);
    [140, 400, 660].forEach((y) => { b += arrow(`M 400 ${y} C 500 ${y}, 500 400, 597 400`, C.mute); });
    b += box(1220, 40, 520, 140, 'Fresh report', ['stale = false'], C.green);
    b += box(1220, 230, 520, 140, 'SnapshotService.save()', ['JSON → orgwise_reporting'], C.green, { ts: 26 });
    b += box(1220, 440, 520, 140, 'SnapshotService.latest()', ['.asStale() → stale = true'], C.amber, { ts: 26 });
    b += box(1220, 630, 520, 150, 'Dashboard: StaleBanner', ['"Showing the last saved report"', 'with its generation time'], C.amber, { ts: 26 });
    b += arrow('M 1000 360 C 1100 360, 1100 110, 1217 110', C.green); b += pill(1110, 230, 'all sources OK', C.green);
    b += arrow('M 1480 180 L 1480 227', C.green);
    b += arrow('M 1000 440 C 1100 440, 1100 510, 1217 510', C.amber); b += pill(1120, 600, 'source down / bad data', C.amber);
    b += arrow('M 1480 580 L 1480 627', C.amber);
    b += label(800, 600, 'no snapshot yet → 503', C.red, 22, 'middle', 600);
    b += label(800, 640, 'circuit breaker fails fast while a source is down', C.mute, 19);
    return svg(b);
  },

  e2e() {
    let b = '';
    b += `<rect x="20" y="10" width="1736" height="56" rx="12" fill="${C.blue}" fill-opacity=".12" stroke="${C.blue}"/>`;
    b += label(888, 46, 'Every step: Browser → API Gateway (JWT) → service (role check)', C.blue, 22, 'middle', 600);
    const steps = [
      ['1', 'President', 'Event', 'EventService.create', 'event + planned budget'],
      ['2', 'Associate', 'Expense', 'createDraft → submit', 'EventBudgetGuard reserves room'],
      ['3', 'Finance Head', 'Expense', 'decide(approve)', '→ PENDING OPERATIONS'],
      ['4', 'Ops Head (+ President if MAJOR)', 'Expense', 'decide(approve)', '→ APPROVED'],
      ['5', 'Finance Head', 'Treasury', 'DisbursementSaga.disburse', 'debit + Expense.disburse → DISBURSED'],
      ['6', 'President / Finance Head', 'Reporting', 'getSummary', 'disbursed ↑, reserved ↓ for the event'],
    ];
    const cols = { Event: C.cyan, Expense: C.amber, Treasury: C.green, Reporting: C.blue };
    steps.forEach(([n, who, svc, fn, res], i) => {
      const col = i % 3, row = Math.floor(i / 3);
      const x = 20 + col * 600, y = 110 + row * 360, w = 536, h = 300;
      const c = cols[svc];
      b += `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="18" fill="${C.panel}" stroke="${c}" stroke-width="2.5"/>`;
      b += `<circle cx="${x + 50}" cy="${y + 52}" r="28" fill="${c}"/>`;
      b += label(x + 50, y + 62, n, '#0d1220', 30, 'middle', 800);
      b += label(x + 96, y + 48, svc + ' service', c, 22, 'start', 700);
      b += label(x + 96, y + 76, who, C.mute, 19, 'start');
      b += `<text x="${x + 30}" y="${y + 160}" font-family="Cascadia Mono, Consolas, monospace" font-size="24" fill="${C.ink}">${esc(fn)}</text>`;
      b += label(x + 30, y + 220, res, C.mute, 21, 'start');
      if (col < 2) b += arrow(`M ${x + w + 4} ${y + h / 2} L ${x + 596} ${y + h / 2}`, C.mute);
    });
    b += arrow('M 1640 410 C 1640 440, 300 430, 288 466', C.mute, true);
    return svg(b);
  },
};
