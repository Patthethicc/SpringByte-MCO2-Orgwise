// Builds the voiceover script (Markdown) from final-timeline.json.
// Usage: node script-md.js <final-timeline.json> <output.md>
const fs = require('fs');

const [input, output] = process.argv.slice(2);
const { total, chapters, scenes } = JSON.parse(fs.readFileSync(input, 'utf8'));
const clock = (s) => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
const KINDS = { diagram: 'Diagram', bullets: 'Summary slide', table: 'Table', stats: 'Test results', title: 'Title card' };

const out = [
  '# Orgwise: video voiceover script',
  '',
  `For \`orgwise-codebase-walkthrough.mp4\`. Total length ${clock(total)}, ${scenes.length} scenes.`,
  '',
  '## How to record',
  '',
  '- The video has no sound. Play it and read each block when its timestamp comes up.',
  '- The scene number is in the bottom right corner of each slide. Live demo parts show a caption at the bottom instead.',
  '- The timing allows about 150 words per minute. If you finish early, pause until the next scene.',
  '- It is easiest to record one chapter at a time, then line each recording up with its start time.',
  '',
  '## Chapters',
  '',
  '| Starts at | Chapter | Length |',
  '|---|---|---|',
  ...chapters.map((name, ch) => {
    const own = scenes.filter((s) => s.chapter === ch);
    return `| ${clock(own[0].start)} | ${ch}. ${name} | ${clock(own.reduce((a, s) => a + s.duration, 0))} |`;
  }),
];

let current = -1;
for (const s of scenes) {
  if (s.chapter !== current) {
    current = s.chapter;
    out.push('', `## ${current}. ${chapters[current]}`);
  }
  const live = s.kind === 'demo';
  const files = (s.source || []).filter((x) => x !== 'diagram').map((x) => `\`${x}\``).join(', ');
  const shown = live ? 'live recording of the running app' : files || KINDS[s.kind];
  out.push('', `### ${clock(s.start)}–${clock(s.start + s.duration)} · ${s.title}`, '',
    `*${live ? 'Live demo' : `Scene ${s.id}`} · On screen: ${shown}*`, '', s.narration);
}
fs.writeFileSync(output, out.join('\n') + '\n');
console.log('wrote', output);
