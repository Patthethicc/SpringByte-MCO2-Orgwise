// Records the live application demo.
// Needs the backend (gateway on 8080) and the Vite dev server (5173) running against an EMPTY database,
// and playwright-core resolvable through NODE_PATH.
// Usage: node demo.js <outDir> <expense-service log file> [--seed-only]
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright-core');

const OUT = path.resolve(process.argv[2] || path.join(__dirname, 'out', 'demo'));
const EXPENSE_LOG = process.argv[3];
const APP = 'http://localhost:5173';
const API = 'http://localhost:8080/api/v1';

// Local demo accounts only. The admin is the bootstrap default from config-repo/identity-service.yml.
const ADMIN = { username: 'admin', password: process.env.IDENTITY_ADMIN_PASSWORD || 'Admin@12345' };
const PASS = 'DemoPass#2026';
const OFFICERS = [
  { username: 'president', fullName: 'Demo President', role: 'PRESIDENT' },
  { username: 'finance', fullName: 'Demo Finance Head', role: 'FINANCE_HEAD' },
  { username: 'operations', fullName: 'Demo Operations Head', role: 'OPERATIONS_HEAD' },
];
const MEMBER = { username: 'associate', fullName: 'Demo Associate', email: 'associate@demo.test' };

const SEGMENTS = [
  {
    title: 'Live demo: a new member registers',
    narration:
      "Now let's see the app actually running. These are all the services running locally with a fresh database. " +
      "First, a new member creates an account. As we saw in the register method, anyone who signs up this way becomes " +
      "an Associate. They're logged in right away.",
    async run(h) {
      await h.go('/register');
      await h.type('#username', MEMBER.username);
      await h.type('#fullName', MEMBER.fullName);
      await h.type('#email', MEMBER.email);
      await h.type('#password', PASS);
      await h.type('#confirmPassword', PASS);
      await h.click('button[type=submit]');
      await h.wait(3500);
      await h.signOut();
    },
  },
  {
    title: 'Live demo: the Admin manages officers',
    narration:
      "Next, the Admin signs in. On the officer management page, the Admin can see every account, search and filter " +
      "them, change roles and deactivate accounts. The other officers for this demo, the President, Finance Head and " +
      "Operations Head, were set up beforehand through the Admin API.",
    async run(h) {
      await h.signIn(ADMIN.username, ADMIN.password);
      await h.go('/admin/officers');
      await h.wait(3000);
      await h.type('#officer-search', 'demo');
      await h.wait(2500);
      await h.signOut();
    },
  },
  {
    title: 'Live demo: the President creates an event',
    narration:
      "The President signs in and creates an event with a planned budget of twenty thousand pesos. This is the " +
      "spending cap that every expense for this event is checked against.",
    async run(h) {
      await h.signIn('president', PASS);
      await h.go('/events/new');
      await h.type('label:has-text("Event name") input', 'General Assembly 2027');
      await h.type('label:has-text("Description") textarea', 'First general assembly of the year');
      await h.type('label:has-text("Location") input', 'University Auditorium');
      await h.fill('label:has-text("Event date") input', '2027-02-15');
      await h.type('label:has-text("Planned budget") input', '20000');
      await h.click('button:has-text("Create event")');
      await h.wait(3000);
      await h.signOut();
    },
  },
  {
    title: 'Live demo: the Associate files expenses',
    narration:
      "The Associate signs in and files an expense against that event: seven thousand five hundred pesos for catering. " +
      "That is five thousand or more, so it is a major expense and will need all three approvals. After saving the " +
      "draft, the Associate submits it. A second, smaller expense is also filed, which we'll use later.",
    async run(h) {
      await h.signIn(MEMBER.username, PASS);
      await h.go('/expenses');
      for (const [text, amount] of [['Catering for General Assembly', '7500'], ['Printed programs', '1200']]) {
        await h.click('button:has-text("New expense")');
        await h.select('form label:has-text("Type") select', 'EVENT_EXPENSE');
        await h.type('label:has-text("Description") textarea', text);
        await h.type('label:has-text("Amount") input', amount);
        await h.type('label:has-text("Event ID") input', '1');
        await h.click('button:has-text("Save draft")');
        await h.wait(1500);
        await h.click(`tr:has-text("${text}") button:has-text("Submit")`);
        await h.wait(2000);
      }
      await h.signOut();
    },
  },
  {
    title: 'Live demo: stage 1, Finance Head approval',
    narration:
      "The Finance Head opens the approval queue and sees both requests waiting. They approve each one. This is the " +
      "first stage in the decide method, and both now move on to the Operations Head.",
    async run(h) {
      await h.signIn('finance', PASS);
      await h.go('/approvals');
      await h.wait(2500);
      await h.approveAll('Checked against the budget');
      await h.signOut();
    },
  },
  {
    title: 'Live demo: stage 2, Operations Head approval',
    narration:
      "The Operations Head approves next. The small printing expense is minor, so it becomes fully approved here. The " +
      "catering expense is major, so it goes on to the President.",
    async run(h) {
      await h.signIn('operations', PASS);
      await h.go('/approvals');
      await h.wait(2000);
      await h.approveAll('Needed for the event');
      await h.signOut();
    },
  },
  {
    title: 'Live demo: stage 3, President approval',
    narration:
      "The President's queue only has the major catering expense. After this approval, it is fully approved and ready " +
      "to be paid.",
    async run(h) {
      await h.signIn('president', PASS);
      await h.go('/approvals');
      await h.wait(2500);
      await h.approveAll('Approved');
      await h.signOut();
    },
  },
  {
    title: 'Live demo: the Finance Head pays from treasury',
    narration:
      "The Finance Head opens the Treasury page. The balance starts at one hundred thousand pesos, and both approved " +
      "expenses are in the queue. Paying the catering expense runs the disbursement saga. The balance drops by seven " +
      "thousand five hundred, and the transfer appears in the ledger as completed.",
    async run(h) {
      await h.signIn('finance', PASS);
      await h.go('/treasury');
      await h.wait(3500);
      await h.click('tr:has-text("Catering") button:has-text("Disburse")');
      await h.wait(2000);
      await h.click('[role=dialog] button:has-text("Confirm")');
      await h.wait(4000);
      await h.scroll(600);
      await h.wait(2500);
      await h.scroll(-600);
    },
  },
  {
    title: 'Live demo: the finance report',
    narration:
      "On the Reports dashboard, the same payment shows up. The report combines data from three services: the event " +
      "budget, the catering amount as disbursed, and the unpaid printing expense as reserved. A snapshot of this " +
      "report has now been saved.",
    async run(h) {
      await h.go('/reports');
      await h.wait(4500);
      await h.scroll(500);
      await h.wait(3500);
      await h.scroll(-500);
    },
  },
  {
    title: 'Live demo: Expense service goes down',
    narration:
      "Now for resilience. We've just stopped the Expense service. When the Finance Head refreshes the report, the " +
      "dashboard still works. It shows the last saved snapshot, with a banner that says when those figures were " +
      "generated. On the Treasury page, the approved queue can't be loaded, so no payment can be made, and the " +
      "balance stays the same.",
    async run(h) {
      await h.caption('Live demo: Expense service goes down (process stopped)');
      h.stopExpense();
      await h.wait(3000);
      await h.click('button:has-text("Refresh report")');
      await h.wait(8000);
      await h.go('/treasury');
      await h.wait(8000);
    },
  },
  {
    title: "Live demo: the member's transfer history",
    narration:
      "Finally, the Associate signs in and checks their own transfer history. They see the payment made to them, and " +
      "only transfers paid to them. That completes the full journey, from registration to payment and reporting.",
    async run(h) {
      await h.signOut();
      await h.signIn(MEMBER.username, PASS);
      await h.go('/transfers/me');
      await h.wait(5000);
    },
  },
];

async function api(method, url, body, token) {
  const res = await fetch(API + url, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  const json = await res.json().catch(() => ({}));
  return { status: res.status, json };
}

async function seed() {
  const login = await api('POST', '/auth/login', ADMIN);
  if (login.status !== 200) throw new Error('admin login failed: ' + login.status);
  const token = login.json.data.token;
  for (const o of OFFICERS) {
    const r = await api('POST', '/admin/officers', { ...o, password: PASS, email: `${o.username}@demo.test` }, token);
    if (r.status >= 300 && r.status !== 409) throw new Error(`seed ${o.username}: ${r.status} ${JSON.stringify(r.json)}`);
  }
}

// Visible cursor and a caption bar, injected into every page.
const OVERLAY = () => {
  const mount = () => {
    if (document.getElementById('demo-caption')) return;
    const cap = document.createElement('div');
    cap.id = 'demo-caption';
    cap.style.cssText = 'position:fixed;left:50%;bottom:14px;transform:translateX(-50%);z-index:99999;background:rgba(13,18,32,.92);' +
      'color:#fff;font:600 17px Segoe UI,sans-serif;padding:9px 22px;border-radius:999px;pointer-events:none;white-space:nowrap';
    cap.textContent = localStorage.getItem('demo.caption') || '';
    const cur = document.createElement('div');
    cur.id = 'demo-cursor';
    cur.style.cssText = 'position:fixed;width:22px;height:22px;margin:-11px 0 0 -11px;border-radius:50%;z-index:100000;' +
      'background:rgba(255,170,40,.55);border:2px solid #d97706;pointer-events:none;left:-50px;top:-50px;transition:transform .12s';
    document.body.append(cap, cur);
    addEventListener('mousemove', (e) => { cur.style.left = e.clientX + 'px'; cur.style.top = e.clientY + 'px'; }, true);
    addEventListener('mousedown', () => { cur.style.transform = 'scale(1.8)'; }, true);
    addEventListener('mouseup', () => { cur.style.transform = 'scale(1)'; }, true);
  };
  if (document.body) mount(); else addEventListener('DOMContentLoaded', mount);
};

async function main() {
  await seed();
  if (process.argv.includes('--seed-only')) return;
  fs.mkdirSync(OUT, { recursive: true });

  const browser = await chromium.launch({ channel: 'msedge', headless: true });
  const context = await browser.newContext({ viewport: { width: 1280, height: 720 }, deviceScaleFactor: 1.5 });
  await context.addInitScript(OVERLAY);
  const page = await context.newPage();
  page.setDefaultTimeout(25000);
  await page.goto(APP + '/login');

  const wait = (ms) => page.waitForTimeout(ms);
  const point = async (selector) => {
    const el = page.locator(selector).first();
    await el.waitFor();
    await el.scrollIntoViewIfNeeded();
    const box = await el.boundingBox();
    await page.mouse.move(box.x + Math.min(box.width / 2, 120), box.y + box.height / 2, { steps: 18 });
    await wait(200);
    return el;
  };
  const h = {
    wait,
    go: async (url) => { await page.goto(APP + url); await wait(900); },
    click: async (s) => { const el = await point(s); await el.click(); await wait(500); },
    type: async (s, text) => { const el = await point(s); await el.click(); await el.pressSequentially(text, { delay: 45 }); await wait(200); },
    fill: async (s, v) => { const el = await point(s); await el.fill(v); await wait(500); },
    select: async (s, v) => { const el = await point(s); await el.selectOption(v); await wait(600); },
    scroll: async (dy) => { for (let i = 0; i < 20; i++) { await page.mouse.wheel(0, dy / 20); await wait(40); } },
    caption: (text) => page.evaluate((t) => {
      localStorage.setItem('demo.caption', t);
      const c = document.getElementById('demo-caption');
      if (c) c.textContent = t;
    }, text),
    signIn: async (user, pass) => {
      await h.go('/login');
      await h.type('#username', user);
      await h.type('#password', pass);
      await h.click('button[type=submit]');
      await wait(1500);
    },
    signOut: async () => { await h.click('button:has-text("Sign out")'); await wait(700); },
    approveAll: async (comment) => {
      const approve = page.locator('button:text-is("Approve")');
      await approve.first().waitFor();
      let left = await approve.count();
      while (left > 0) {
        const input = page.locator('label:has-text("omment") input').first();
        if (await input.count()) await h.type('label:has-text("omment") input', comment);
        await h.click('button:text-is("Approve")');
        await wait(2200);
        const now = await approve.count();
        if (now >= left) throw new Error('approval did not go through');
        left = now;
      }
      await wait(1200);
    },
    stopExpense: () => {
      const log = fs.readFileSync(EXPENSE_LOG, 'utf8');
      const pid = Number(log.match(/INFO (\d+) --- \[expense-service\]/)[1]);
      process.kill(pid);
    },
  };

  const clips = [];
  for (let i = 0; i < SEGMENTS.length; i++) {
    const seg = SEGMENTS[i];
    const dir = path.join(OUT, `clip-${String(i).padStart(2, '0')}`);
    fs.rmSync(dir, { recursive: true, force: true });
    fs.mkdirSync(dir, { recursive: true });
    await h.caption(seg.title);

    // Capture frames with timestamps while the actions run.
    const frames = [];
    let recording = true;
    const started = Date.now();
    const recorder = (async () => {
      while (recording) {
        try {
          const t = (Date.now() - started) / 1000;
          const file = path.join(dir, `f${String(frames.length).padStart(5, '0')}.jpg`);
          await page.screenshot({ path: file, type: 'jpeg', quality: 90 });
          frames.push({ t, file });
        } catch { /* page is navigating */ }
        await new Promise((r) => setTimeout(r, 60));
      }
    })();

    try {
      await seg.run(h);
    } catch (e) {
      await page.screenshot({ path: path.join(OUT, 'failure.png') });
      throw new Error(`segment ${i} "${seg.title}": ${e.message}`);
    }
    // Hold the final screen long enough for the narration to be read.
    const words = seg.narration.split(/\s+/).length;
    const need = Math.ceil(words / 2.5 + 1.5);
    const elapsed = (Date.now() - started) / 1000;
    if (elapsed < need) await wait((need - elapsed) * 1000);
    recording = false;
    await recorder;
    const duration = Math.ceil((Date.now() - started) / 1000);

    const list = frames.map((f, n) => {
      const next = n + 1 < frames.length ? frames[n + 1].t : duration;
      return `file '${path.basename(f.file)}'\nduration ${(next - (n ? f.t : 0)).toFixed(3)}`;
    });
    list.push(`file '${path.basename(frames[frames.length - 1].file)}'`);
    fs.writeFileSync(path.join(dir, 'frames.txt'), list.join('\n'));
    clips.push({ title: seg.title, narration: seg.narration, duration, dir, frames: frames.length });
    fs.writeFileSync(path.join(OUT, 'clips.json'), JSON.stringify(clips, null, 2));
    console.log(`clip ${i}: ${duration}s, ${frames.length} frames — ${seg.title}`);
  }
  await browser.close();
}

main().catch((e) => { console.error(e.message); process.exit(1); });
