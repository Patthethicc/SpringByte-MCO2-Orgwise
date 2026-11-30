interface StaleBannerProps {
  stale: boolean;
  generatedAt: string;
}

/**
 * Announces when the server returned a saved report and shows its original generation time.
 *
 * @param props.stale whether the report came from a saved snapshot
 * @param props.generatedAt the ISO timestamp returned with that report
 * @returns A status banner with the snapshot time when stale, or no element when fresh.
 */
export default function StaleBanner({ stale, generatedAt }: StaleBannerProps) {
  if (!stale) {
    return null;
  }
  return (
    <aside role="status" className="rounded-lg border border-amber-300 bg-amber-50 px-5 py-4 text-sm text-amber-950">
      <p className="font-semibold">Showing the last saved report</p>
      <p className="mt-1">
        A source is unavailable. These figures are from{' '}
        <time dateTime={generatedAt}>
          {new Date(generatedAt).toLocaleString('en-PH', { dateStyle: 'medium', timeStyle: 'short' })}
        </time>.
      </p>
    </aside>
  );
}
