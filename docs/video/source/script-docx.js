// Builds the voiceover script (Word) from final-timeline.json. Needs the "docx" package on NODE_PATH.
// Usage: node script-docx.js <final-timeline.json> <output.docx>
const fs = require('fs');
const {
  Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell, Header, Footer, PageNumber,
  HeadingLevel, WidthType, ShadingType, AlignmentType, LevelFormat,
} = require('docx');

const [input, output] = process.argv.slice(2);
const { total, chapters, scenes } = JSON.parse(fs.readFileSync(input, 'utf8'));
const clock = (s) => `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`;
const p = (text, opts = {}) => new Paragraph({ children: [new TextRun({ text, ...opts.run })], ...opts.para });
const bullet = (text) => new Paragraph({ text, numbering: { reference: 'dots', level: 0 } });

const WIDTHS = [1500, 5360, 2500];
const cell = (text, i, header) => new TableCell({
  width: { size: WIDTHS[i], type: WidthType.DXA },
  margins: { top: 60, bottom: 60, left: 100, right: 100 },
  shading: header ? { fill: 'DCE6F7', type: ShadingType.CLEAR, color: 'auto' } : undefined,
  children: [p(text, { run: { bold: header } })],
});
const row = (cells, header) => new TableRow({ tableHeader: header, children: cells.map((c, i) => cell(c, i, header)) });
const chapterRows = chapters.map((name, ch) => {
  const own = scenes.filter((s) => s.chapter === ch);
  const start = own[0].start;
  const length = own.reduce((a, s) => a + s.duration, 0);
  return row([clock(start), `${ch}. ${name}`, clock(length)]);
});

const body = [
  new Paragraph({ heading: HeadingLevel.TITLE, text: 'Orgwise: Video Voiceover Script' }),
  p(`For orgwise-codebase-walkthrough.mp4. Total length ${clock(total)}, ${scenes.length} scenes.`),
  new Paragraph({ heading: HeadingLevel.HEADING_1, text: 'How to record' }),
  bullet('The video has no sound. Play it and read each block when its timestamp comes up.'),
  bullet('The scene number is in the bottom right corner of each slide. Live demo parts show a caption at the bottom instead.'),
  bullet('The timing allows about 150 words per minute. If you finish early, pause until the next scene.'),
  bullet('It is easiest to record one chapter at a time, then line each recording up with its start time.'),
  new Paragraph({ heading: HeadingLevel.HEADING_1, text: 'Chapters' }),
  new Table({
    width: { size: WIDTHS.reduce((a, b) => a + b), type: WidthType.DXA },
    columnWidths: WIDTHS,
    rows: [row(['Starts at', 'Chapter', 'Length'], true), ...chapterRows],
  }),
];

let current = -1;
for (const s of scenes) {
  if (s.chapter !== current) {
    current = s.chapter;
    body.push(new Paragraph({ heading: HeadingLevel.HEADING_1, text: `${current}. ${chapters[current]}`, pageBreakBefore: current === 0 }));
  }
  const live = s.kind === 'demo';
  body.push(new Paragraph({ heading: HeadingLevel.HEADING_2, text: `${clock(s.start)} – ${clock(s.start + s.duration)}   ${s.title}` }));
  const shown = live ? 'Live recording of the running app'
    : (s.source || []).filter((x) => x !== 'diagram').join(', ')
      || { diagram: 'Diagram', bullets: 'Summary slide', table: 'Table', stats: 'Test results', title: 'Title card' }[s.kind];
  body.push(p(`${live ? 'Live demo' : `Scene ${s.id}`}  ·  On screen: ${shown}`, { run: { size: 17, color: '6B7280', italics: true }, para: { keepNext: true } }));
  body.push(p(s.narration));
}

const heading = (size, before, after) => ({
  run: { font: 'Calibri', size, bold: true, color: '1F3864' },
  paragraph: { spacing: { before, after }, keepNext: true },
});
const doc = new Document({
  styles: {
    default: {
      document: { run: { font: 'Calibri', size: 23 }, paragraph: { spacing: { after: 120, line: 276, lineRule: 'auto' } } },
      title: heading(40, 0, 160),
      heading1: heading(30, 320, 160),
      heading2: heading(23, 220, 40),
    },
  },
  numbering: { config: [{ reference: 'dots', levels: [{ level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT,
    style: { paragraph: { indent: { left: 720, hanging: 360 } } } }] }] },
  sections: [{
    properties: { page: { size: { width: 12240, height: 15840 }, margin: { top: 1440, bottom: 1440, left: 1440, right: 1440 } } },
    headers: { default: new Header({ children: [p('Orgwise voiceover script', { run: { size: 16, color: '808080' } })] }) },
    footers: { default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.RIGHT,
      children: [new TextRun({ children: [PageNumber.CURRENT], size: 18 })] })] }) },
    children: body,
  }],
});
Packer.toBuffer(doc).then((buf) => { fs.writeFileSync(output, buf); console.log('wrote', output); });
