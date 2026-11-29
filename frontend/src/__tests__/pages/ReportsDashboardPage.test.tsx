import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { getFinancialSummary, type FinancialSummary } from '../../api/reportApi';
import ReportsDashboardPage from '../../pages/reports/ReportsDashboardPage';

vi.mock('../../api/reportApi', () => ({ getFinancialSummary: vi.fn() }));

const getSummary = vi.mocked(getFinancialSummary);
const summary: FinancialSummary = {
  treasuryBalance: 97500,
  currency: 'PHP',
  totalPlannedBudget: 10000,
  totalDisbursed: 2500,
  totalReserved: 1000,
  events: [
    { eventId: 7, eventName: 'Org Fair', plannedBudget: 10000, disbursedAmount: 2500, reservedAmount: 1000 },
    { eventId: 8, eventName: 'Workshop', plannedBudget: 0, disbursedAmount: 0, reservedAmount: 0 },
  ],
  generatedAt: '2026-11-29T01:14:00Z',
  stale: false,
};

function renderPage() {
  const client = new QueryClient();
  return render(
    <QueryClientProvider client={client}>
      <ReportsDashboardPage />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  getSummary.mockReset().mockResolvedValue(summary);
});

afterEach(cleanup);

describe('ReportsDashboardPage', () => {
  it('FE-REP-01 announces loading and disables refresh during the first request', () => {
    getSummary.mockReturnValue(new Promise(() => {}));

    renderPage();

    expect(screen.getByRole('status')).toHaveTextContent('Loading finance report');
    expect(screen.getByRole('button', { name: 'Refreshing…' })).toBeDisabled();
    expect(screen.queryByText('No events to report yet.')).not.toBeInTheDocument();
  });

  it('FE-REP-02 shows fresh organization totals and the event payment share', async () => {
    renderPage();

    const totals = await screen.findByRole('region', { name: 'Organization overview' });
    expect(within(totals).getByText('₱97,500.00')).toBeVisible();
    expect(within(totals).getByText('₱10,000.00')).toBeVisible();
    expect(within(totals).getByText('₱2,500.00')).toBeVisible();
    expect(within(totals).getByText('₱1,000.00')).toBeVisible();
    const fair = screen.getByRole('row', { name: /Org Fair/ });
    expect(within(fair).getByText('₱2,500.00 disbursed')).toBeVisible();
    expect(within(fair).getByText('₱10,000.00 budgeted')).toBeVisible();
    expect(within(fair).getByText('25% of budget disbursed')).toBeVisible();
    expect(within(fair).getByText('₱1,000.00 reserved')).toBeVisible();
    expect(screen.queryByText('Showing the last saved report')).not.toBeInTheDocument();
  });

  it('FE-REP-03 labels a zero budget without rendering a percentage', async () => {
    renderPage();

    const workshop = await screen.findByRole('row', { name: /Workshop/ });
    expect(within(workshop).getByText('₱0.00 budgeted')).toBeVisible();
    expect(within(workshop).getByText('No budget allocated')).toBeVisible();
    expect(workshop).not.toHaveTextContent(/%|NaN|Infinity/);
  });

  it('FE-REP-04 labels an over-budget event with its uncapped percentage', async () => {
    getSummary.mockResolvedValue({
      ...summary,
      events: [{ ...summary.events[0], plannedBudget: 2000 }],
    });

    renderPage();

    const fair = await screen.findByRole('row', { name: /Org Fair/ });
    expect(within(fair).getByText('125% of budget disbursed · over budget')).toBeVisible();
    expect(fair.querySelector('[style]')).toHaveStyle({ width: '100%' });
  });

  it('FE-REP-05 shows the completed report with its empty event list', async () => {
    getSummary.mockResolvedValue({ ...summary, events: [], totalPlannedBudget: 0, totalDisbursed: 0, totalReserved: 0 });

    renderPage();

    expect(await screen.findByText('No events to report yet.')).toBeVisible();
    expect(screen.getByText('₱97,500.00')).toBeVisible();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('FE-REP-06 shows saved figures with the original timestamp and removes the banner after recovery', async () => {
    const user = userEvent.setup();
    getSummary.mockResolvedValueOnce({ ...summary, stale: true });

    renderPage();

    const banner = await screen.findByText('Showing the last saved report');
    expect(banner.closest('aside')?.querySelector('time')).toHaveAttribute('datetime', summary.generatedAt);
    expect(screen.getByText('₱97,500.00')).toBeVisible();

    getSummary.mockResolvedValue({ ...summary, treasuryBalance: 95000 });
    await user.click(screen.getByRole('button', { name: 'Refresh report' }));

    expect(await screen.findByText('₱95,000.00')).toBeVisible();
    expect(screen.queryByText('Showing the last saved report')).not.toBeInTheDocument();
  });

  it('FE-REP-07 explains a 503 without figures and allows retry', async () => {
    const user = userEvent.setup();
    getSummary.mockRejectedValueOnce({ response: { status: 503 } });

    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('No saved report could be loaded.');
    expect(screen.queryByRole('region', { name: 'Organization overview' })).not.toBeInTheDocument();
    expect(screen.queryByText('No events to report yet.')).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Refresh report' }));

    expect(await screen.findByText('₱97,500.00')).toBeVisible();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('FE-REP-08 explains non-outage API errors with the server message', async () => {
    getSummary.mockRejectedValue({ response: { status: 403, data: { message: 'Report access denied.' } } });

    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Report access denied.');
    expect(screen.queryByText('No saved report could be loaded.')).not.toBeInTheDocument();
  });
});
