// Joins the rendered slides and the recorded demo clips into one MP4 and writes final-timeline.json.
// Usage: node assemble.js <slidesDir> <demoDir> <output.mp4>
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');

const [slidesDir, demoDir, output] = process.argv.slice(2).map((p) => path.resolve(p));
const timeline = JSON.parse(fs.readFileSync(path.join(slidesDir, 'timeline.json'), 'utf8'));
const clips = JSON.parse(fs.readFileSync(path.join(demoDir, 'clips.json'), 'utf8'));
const DEMO_CHAPTER = timeline.chapters.indexOf('Live demo');

const demoScenes = clips.map((c, i) => ({
  id: `${DEMO_CHAPTER}.${i + 1}`, chapter: DEMO_CHAPTER, chapterName: 'Live demo', title: c.title.replace('Live demo: ', ''),
  kind: 'demo', duration: c.duration, dir: c.dir, narration: c.narration, source: ['screen recording of the running app'],
}));
const scenes = [
  ...timeline.scenes.filter((s) => s.chapter < DEMO_CHAPTER),
  ...demoScenes,
  ...timeline.scenes.filter((s) => s.chapter > DEMO_CHAPTER),
];

const parts = path.join(slidesDir, 'parts');
fs.rmSync(parts, { recursive: true, force: true });
fs.mkdirSync(parts);
const ffmpeg = (args, cwd) => execFileSync('ffmpeg', ['-v', 'error', '-y', ...args], { stdio: 'inherit', cwd });
const ENCODE = ['-c:v', 'libx264', '-preset', 'medium', '-crf', '21', '-r', '30', '-pix_fmt', 'yuv420p', '-video_track_timescale', '15360'];
const SCALE = 'scale=1920:1080:flags=lanczos,setsar=1';

let t = 0;
const list = [];
scenes.forEach((s, i) => {
  const part = path.join(parts, `p${String(i).padStart(3, '0')}.mp4`);
  if (s.kind === 'demo') {
    ffmpeg(['-f', 'concat', '-safe', '0', '-i', 'frames.txt', '-vf', `${SCALE},fps=30`, '-t', String(s.duration), ...ENCODE, part], s.dir);
  } else {
    ffmpeg(['-loop', '1', '-framerate', '30', '-i', s.png, '-vf', SCALE, '-t', String(s.duration), ...ENCODE, part]);
  }
  s.start = t;
  t += s.duration;
  list.push(`file '${path.basename(part)}'`);
  process.stdout.write('.');
});
fs.writeFileSync(path.join(parts, 'list.txt'), list.join('\n'));

// Chapter markers, so players can jump between chapters.
const meta = [';FFMETADATA1', 'title=Orgwise codebase walkthrough'];
timeline.chapters.forEach((name, ch) => {
  const own = scenes.filter((s) => s.chapter === ch);
  if (!own.length) return;
  const end = own[own.length - 1].start + own[own.length - 1].duration;
  meta.push('[CHAPTER]', 'TIMEBASE=1/1', `START=${own[0].start}`, `END=${end}`, `title=${name}`);
});
fs.writeFileSync(path.join(parts, 'meta.txt'), meta.join('\n'));

fs.mkdirSync(path.dirname(output), { recursive: true });
ffmpeg(['-f', 'concat', '-safe', '0', '-i', 'list.txt', '-i', 'meta.txt', '-map_metadata', '1', '-map_chapters', '1',
  '-c', 'copy', '-movflags', '+faststart', output], parts);
fs.writeFileSync(path.join(slidesDir, 'final-timeline.json'), JSON.stringify({ total: t, chapters: timeline.chapters, scenes }, null, 2));
console.log(`\n${scenes.length} scenes, ${Math.floor(t / 60)}m${t % 60}s -> ${output}`);
