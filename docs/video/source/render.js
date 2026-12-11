// Renders every scene in scenes.js to a 1920x1080 PNG and writes timeline.json.
// Usage: node render.js <outDir> [sceneIndexFilter]
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { CHAPTERS, SCENES } = require('./scenes');
const DIAGRAMS = require('./diagrams');

const ROOT = path.resolve(__dirname, '..', '..', '..');
const OUT = path.resolve(process.argv[2] || path.join(__dirname, 'out'));
const ONLY = process.argv[3] ? process.argv[3].split(',').map(Number) : null;
const EDGE = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe';
const WORDS_PER_SECOND = 2.5; // about 150 words per minute, a relaxed reading pace
fs.mkdirSync(OUT, { recursive: true });

// ── timing ───────────────────────────────────────────────────────────
const wordCount = (s) => s.trim().split(/\s+/).length;
const durationOf = (scene) => Math.max(7, Math.ceil(wordCount(scene.narration) / WORDS_PER_SECOND + 1.5));

// ── code extraction ──────────────────────────────────────────────────
const isCommentOnly = (l) => /^\s*(\*|\/\*\*|\*\/|\/\/)/.test(l);
function extract(spec) {
  const lines = fs.readFileSync(path.join(ROOT, spec.file), 'utf8').replace(/\r/g, '').split('\n');
  const fromRe = new RegExp(spec.from);
  const toRe = new RegExp(spec.to);
  const start = lines.findIndex((l) => fromRe.test(l));
  if (start < 0) throw new Error(`from not found: ${spec.from} in ${spec.file}`);
  let end = -1;
  let hits = 0;
  for (let i = start; i < lines.length; i++) {
    if (toRe.test(lines[i]) && ++hits === (spec.toNth || 1)) { end = i; break; }
  }
  if (end < 0) throw new Error(`to not found: ${spec.to} in ${spec.file}`);
  let picked = [];
  for (let i = start; i <= end; i++) {
    if (isCommentOnly(lines[i]) || lines[i].trim() === '') continue;
    picked.push({ n: i + 1, text: lines[i] });
  }
  const indent = Math.min(...picked.map((p) => p.text.match(/^ */)[0].length));
  picked = picked.map((p) => ({ ...p, text: p.text.slice(indent) }));
  return { file: spec.file, lines: picked, highlight: spec.highlight || [] };
}

// ── syntax highlighting ──────────────────────────────────────────────
const KW = new Set(('public private protected static final class interface enum record return if else for while new ' +
  'throw throws try catch switch case default boolean void int long var import export from const let function ' +
  'async await extends implements this null true false instanceof typeof as satisfies type readonly super').split(' '));
const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
function highlightLine(text, lang) {
  if (lang === 'sql') {
    if (/^\s*--/.test(text)) return `<span class="c">${esc(text)}</span>`;
    return esc(text).replace(/\b(CREATE|DATABASE|IF|NOT|EXISTS|CHARACTER|SET|COLLATE)\b/g, '<span class="k">$1</span>')
      .replace(/\b(orgwise_\w+)\b/g, '<span class="t">$1</span>');
  }
  if (lang === 'yaml') {
    const m = text.match(/^(\s*-?\s*)([\w.$-]+)(:)(.*)$/);
    if (/^\s*#/.test(text)) return `<span class="c">${esc(text)}</span>`;
    if (m) return `${esc(m[1])}<span class="f">${esc(m[2])}</span>${m[3]}<span class="s">${esc(m[4])}</span>`;
    return esc(text);
  }
  const re = /(\/\/.*$)|("(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|`(?:[^`\\]|\\.)*`)|(@[A-Za-z]+)|(\b\d[\d_.]*\b)|([A-Za-z_$][\w$]*)|(\s+)|(.)/g;
  let out = '';
  let m;
  while ((m = re.exec(text))) {
    const [tok, com, str, ann, num, id] = m;
    if (com) out += `<span class="c">${esc(com)}</span>`;
    else if (str) out += `<span class="s">${esc(str)}</span>`;
    else if (ann) out += `<span class="a">${esc(ann)}</span>`;
    else if (num) out += `<span class="n">${esc(num)}</span>`;
    else if (id) {
      const next = text.slice(re.lastIndex).match(/^\s*\(/);
      if (KW.has(id)) out += `<span class="k">${id}</span>`;
      else if (next) out += `<span class="f">${id}</span>`;
      else if (/^[A-Z][A-Za-z0-9]*$/.test(id) && /[a-z]/.test(id)) out += `<span class="t">${id}</span>`;
      else if (/^[A-Z][A-Z0-9_]+$/.test(id)) out += `<span class="n">${id}</span>`;
      else out += id;
    } else out += esc(tok);
  }
  return out;
}

function codeBlock(block, lang, maxHeight) {
  const n = block.lines.length;
  const lh = Math.min(31, Math.floor(maxHeight / n));
  const fs_ = Math.max(14, Math.round(lh / 1.42));
  const rows = block.lines.map((l) => {
    const hot = block.highlight.some((h) => l.text.includes(h));
    let text = l.text;
    const maxChars = Math.floor(1060 / (fs_ * 0.6));
    if (text.length > maxChars) text = text.slice(0, maxChars - 1) + '…';
    return `<div class="row${hot ? ' hot' : ''}"><span class="ln">${l.n}</span><span class="tx">${highlightLine(text, lang)}</span></div>`;
  }).join('');
  return `<div class="code" style="font-size:${fs_}px;line-height:${lh}px">${rows}</div>`;
}

// ── page shell ───────────────────────────────────────────────────────
const CSS = fs.readFileSync(path.join(__dirname, 'slide.css'), 'utf8');
function shell(scene, idx, body) {
  const ch = scene.chapter;
  const segs = CHAPTERS.map((c, i) =>
    `<div class="seg ${i < ch ? 'done' : i === ch ? 'now' : ''}"></div>`).join('');
  return `<!DOCTYPE html><html><head><meta charset="utf-8"><style>${CSS}</style></head><body>
<div class="frame">
  ${scene.kind === 'title' ? '' : `<header>
    <div class="pill">${String(ch).padStart(2, '0')} · ${esc(CHAPTERS[ch])}</div>
    <h1>${esc(scene.title)}</h1>
  </header>`}
  <main class="k-${scene.kind}">${body}</main>
  <footer>
    <div class="brand">Orgwise · codebase walkthrough</div>
    <div class="segs">${segs}</div>
    <div class="sid">Scene ${scene.id}</div>
  </footer>
</div></body></html>`;
}

function renderBody(scene) {
  switch (scene.kind) {
    case 'title':
      return `<div class="hero"><div class="logo">◆</div><h1>${esc(scene.title)}</h1><p>${esc(scene.subtitle)}</p></div>`;
    case 'bullets':
      return `<ul class="bul">${scene.bullets.map((b) =>
        b.startsWith('  ') ? `<li class="sub">${esc(b.trim())}</li>` : `<li>${esc(b)}</li>`).join('')}</ul>`;
    case 'table':
      return `<table class="tbl"><thead><tr>${scene.columns.map((c) => `<th>${esc(c)}</th>`).join('')}</tr></thead>
        <tbody>${scene.rows.map((r) => `<tr>${r.map((c, i) => `<td${i === 0 ? ' class="b"' : ''}>${esc(c)}</td>`).join('')}</tr>`).join('')}</tbody></table>`;
    case 'stats':
      return `<div class="stats">${scene.stats.map(([v, l]) => `<div class="stat"><div class="v">${v}</div><div class="l">${esc(l)}</div></div>`).join('')}</div>`;
    case 'diagram':
      return `<div class="dg">${DIAGRAMS[scene.diagram]()}</div>`;
    case 'code': {
      const main = extract(scene);
      const extra = scene.extra ? extract(scene.extra) : null;
      const total = main.lines.length + (extra ? extra.lines.length : 0);
      const avail = extra ? 690 : 755;
      const mainH = extra ? Math.round(avail * main.lines.length / total) : avail;
      let left = `<div class="panel"><div class="ph">${esc(main.file)}</div>${codeBlock(main, scene.lang, mainH)}</div>`;
      if (extra) {
        left += `<div class="panel"><div class="ph">${esc(extra.file)}</div>${codeBlock(extra, scene.lang, avail - mainH)}</div>`;
      }
      scene._source = [main, extra].filter(Boolean).map((b) => `${b.file}:${b.lines[0].n}-${b.lines[b.lines.length - 1].n}`);
      return `<div class="left">${left}</div><aside class="notes"><h2>Key points</h2><ul>${scene.notes.map((n) => `<li>${esc(n)}</li>`).join('')}</ul></aside>`;
    }
    default:
      throw new Error('unknown kind ' + scene.kind);
  }
}

// ── main ─────────────────────────────────────────────────────────────
const perChapter = {};
SCENES.forEach((s) => {
  perChapter[s.chapter] = (perChapter[s.chapter] || 0) + 1;
  s.id = `${s.chapter}.${perChapter[s.chapter]}`;
});

let t = 0;
const timeline = [];
SCENES.forEach((scene, i) => {
  const html = shell(scene, i, renderBody(scene));
  const dur = durationOf(scene);
  const png = path.join(OUT, `scene-${String(i).padStart(3, '0')}.png`);
  timeline.push({
    index: i, id: scene.id, chapter: scene.chapter, chapterName: CHAPTERS[scene.chapter], title: scene.title,
    kind: scene.kind, start: t, duration: dur, png, narration: scene.narration, words: wordCount(scene.narration),
    source: scene._source || (scene.kind === 'diagram' ? ['diagram'] : []), notes: scene.notes || scene.bullets || [],
  });
  t += dur;
  if (ONLY && !ONLY.includes(i)) return;
  const htmlPath = path.join(OUT, `scene-${String(i).padStart(3, '0')}.html`);
  fs.writeFileSync(htmlPath, html);
  execFileSync(EDGE, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=1',
    '--window-size=1920,1080', '--virtual-time-budget=1500', `--screenshot=${png}`,
    'file:///' + htmlPath.replace(/\\/g, '/')], { stdio: 'ignore' });
  process.stdout.write(`${scene.id} `);
});
fs.writeFileSync(path.join(OUT, 'timeline.json'), JSON.stringify({ total: t, chapters: CHAPTERS, scenes: timeline }, null, 2));
console.log(`\n${SCENES.length} scenes, total ${Math.floor(t / 60)}m${t % 60}s`);
