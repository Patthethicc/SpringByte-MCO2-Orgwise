import type { ReactNode } from 'react';

const POINTS = [
  { color: 'bg-brand-green', text: 'Finances managed securely, every peso accounted for' },
  { color: 'bg-brand-yellow', text: 'Messy approval chains, simplified into one app' },
  { color: 'bg-brand-orange', text: 'Transparent records your whole org can trust' },
];

/** The Circle of Members mark, drawn large and faint as a background motif. */
function RingMotif({ className }: { className: string }) {
  const dots = [0, 60, 120, 180, 240, 300].map((deg, i) => {
    const rad = (deg * Math.PI) / 180;
    return { cx: 60 + 36 * Math.cos(rad), cy: 60 + 36 * Math.sin(rad), fill: ['#ABC270', '#FEC868', '#FDA769'][i % 3] };
  });
  return (
    <svg viewBox="0 0 120 120" aria-hidden="true" className={className}>
      <circle cx="60" cy="60" r="36" fill="none" stroke="#FBF8EC" strokeOpacity="0.5" strokeWidth="2" />
      {dots.map((d) => (
        <circle key={`${d.cx}-${d.cy}`} cx={d.cx} cy={d.cy} r="12" fill={d.fill} fillOpacity="0.55" />
      ))}
      <circle cx="60" cy="60" r="15" fill="none" stroke="#FBF8EC" strokeOpacity="0.6" strokeWidth="2" />
    </svg>
  );
}

/**
 * Branded frame for the signed-out pages: a brand panel beside the form on wide screens,
 * and a compact logo header above it on phones.
 *
 * @param props.children the page's form card
 * @returns The full-screen sign-in and registration layout.
 */
export default function AuthShell({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-screen bg-brand-cream lg:grid lg:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
      <aside className="relative overflow-hidden bg-brand-brown px-6 py-6 text-brand-cream sm:px-10 lg:flex lg:flex-col lg:justify-between lg:px-14 lg:py-12">
        <div className="relative z-10 flex items-center gap-3">
          <img src="/favicon.svg" alt="" width="48" height="48" className="h-12 w-12" />
          <span className="text-3xl font-bold tracking-tight text-brand-yellow">Orgwise</span>
        </div>

        <div className="relative z-10 hidden max-w-md lg:block">
          <p className="text-4xl font-bold leading-tight tracking-tight xl:text-5xl">
            Financial security for student leaders.
          </p>
          <p className="mt-5 text-lg text-brand-cream/80">
            Lead with responsibility and transparency, from the first budget to the last peso.
          </p>
          <ul className="mt-10 space-y-4">
            {POINTS.map((point) => (
              <li key={point.text} className="flex items-center gap-4 text-base font-medium">
                <span aria-hidden="true" className={`h-4 w-4 shrink-0 rounded-full ${point.color}`} />
                {point.text}
              </li>
            ))}
          </ul>
        </div>

        <p className="relative z-10 hidden text-sm text-brand-cream/60 lg:block">
          Built for student organizations.
        </p>

        <RingMotif className="pointer-events-none absolute -bottom-24 -right-24 hidden h-[26rem] w-[26rem] opacity-25 lg:block" />
      </aside>

      <div className="flex items-start justify-center px-4 py-10 sm:px-6 lg:items-center lg:py-12">
        <div className="w-full max-w-md">{children}</div>
      </div>
    </div>
  );
}
