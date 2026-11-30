import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import StaleBanner from '../../components/StaleBanner';

const savedAt = '2026-11-29T01:14:00Z';

afterEach(cleanup);

describe('StaleBanner', () => {
  it('FE-STALE-01 leaves fresh reports without a saved-data banner', () => {
    render(<StaleBanner stale={false} generatedAt={savedAt} />);

    expect(screen.queryByRole('status')).not.toBeInTheDocument();
  });

  it('FE-STALE-02 announces the saved figures and keeps their original timestamp', () => {
    render(<StaleBanner stale generatedAt={savedAt} />);

    const banner = screen.getByRole('status');
    expect(banner).toHaveTextContent('Showing the last saved report');
    expect(banner).toHaveTextContent('A source is unavailable.');
    expect(banner.querySelector('time')).toHaveAttribute('datetime', savedAt);
    expect(banner.querySelector('time')).toHaveTextContent(
      new Date(savedAt).toLocaleString('en-PH', { dateStyle: 'medium', timeStyle: 'short' }),
    );
  });

  it('FE-STALE-03 removes the banner when a refresh returns fresh data', () => {
    const { rerender } = render(<StaleBanner stale generatedAt={savedAt} />);

    rerender(<StaleBanner stale={false} generatedAt="2026-11-29T01:24:00Z" />);

    expect(screen.queryByRole('status')).not.toBeInTheDocument();
  });
});
