import { useQuery } from '@tanstack/react-query';
import { describeApiError } from '../../api/client';
import { getFinancialSummary, type EventFinancialSummary } from '../../api/reportApi';
import { formatMoney } from '../../api/treasuryApi';
import DataTable from '../../components/DataTable';
import StaleBanner from '../../components/StaleBanner';

const refreshClass =
  'min-h-11 min-w-36 rounded-md border border-indigo-200 bg-white px-4 text-sm font-semibold text-indigo-900 ' +
  'hover:bg-indigo-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 ' +
  'focus-visible:outline-indigo-700 motion-safe:transition-colors disabled:cursor-wait disabled:text-gray-500';

/**
 * Shows completed payments against one event's planned budget.
 *
 * @param props.event the event totals in the selected report
 * @param props.currency the report currency as an ISO 4217 code
 * @returns A labeled budget bar, or an explicit zero-budget label.
 */
function EventBudgetBar({ event, currency }: { event: EventFinancialSummary; currency: string }) {
  const budget = event.plannedBudget;
  const paid = event.disbursedAmount;
  const share = budget > 0 ? Math.max(0, (paid / budget) * 100) : null;

  return (
    <div className="min-w-0 space-y-2">
      <div className="flex flex-wrap justify-between gap-x-6 gap-y-1 text-sm">
        <span className="font-semibold tabular-nums text-gray-950">{formatMoney(paid, currency)} disbursed</span>
        <span className="tabular-nums text-gray-600">{formatMoney(budget, currency)} budgeted</span>
      </div>
      {share === null ? (
        <p className="text-sm text-gray-600">No budget allocated</p>
      ) : (
        <>
          <div aria-hidden="true" className="h-2 rounded-full bg-gray-100">
            <div
              className={`h-full rounded-full ${share > 100 ? 'bg-brand-orange' : 'bg-brand-green'}`}
              style={{ width: `${Math.min(share, 100)}%` }}
            />
          </div>
          <p className={`text-xs font-medium tabular-nums ${share > 100 ? 'text-amber-800' : 'text-gray-600'}`}>
            {Math.round(share)}% of budget disbursed{share > 100 && ' · over budget'}
          </p>
        </>
      )}
      <p className="text-xs tabular-nums text-gray-600">{formatMoney(event.reservedAmount, currency)} reserved</p>
    </div>
  );
}

/**
 * Loads the protected finance dashboard and displays the organization and event totals.
 *
 * @returns A loading, unavailable, or populated report view with manual refresh.
 */
export default function ReportsDashboardPage() {
  const report = useQuery({
    queryKey: ['reports', 'summary'],
    queryFn: ({ signal }) => getFinancialSummary(signal),
    retry: false,
  });
  const error = report.isError ? describeApiError(report.error, 'Try refreshing the report.') : null;
  const summary = report.data;

  return (
    <div className="space-y-6 text-gray-950 sm:space-y-8">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">Finance reports</h1>
          <p className="mt-2 text-gray-600">Review the treasury balance and spending against event budgets.</p>
        </div>
        <button
          type="button"
          className={refreshClass}
          disabled={report.isFetching}
          onClick={() => void report.refetch()}
        >
          {report.isFetching ? 'Refreshing…' : 'Refresh report'}
        </button>
      </header>

      {report.isPending && (
        <div role="status" className="space-y-4 rounded-xl border border-gray-200 bg-white p-5 sm:p-6">
          <p className="font-medium text-gray-700">Loading finance report…</p>
          <div aria-hidden="true" className="grid grid-cols-2 gap-3 md:grid-cols-4">
            <div className="h-20 rounded bg-indigo-50 motion-safe:animate-pulse" />
            <div className="h-20 rounded bg-gray-100 motion-safe:animate-pulse" />
            <div className="h-20 rounded bg-gray-100 motion-safe:animate-pulse" />
            <div className="h-20 rounded bg-gray-100 motion-safe:animate-pulse" />
          </div>
        </div>
      )}

      {error && (
        <div role="alert" className="rounded-xl border border-amber-300 bg-amber-50 p-5 text-amber-950 sm:p-6">
          <p className="font-semibold">Finance report unavailable</p>
          <p className="mt-1">
            {error.status === 503 ? 'No saved report could be loaded. Try refreshing the report in a moment.' : error.message}
          </p>
        </div>
      )}

      {summary && !error && (
        <>
          <StaleBanner stale={summary.stale} generatedAt={summary.generatedAt} />
          <section aria-labelledby="summary-heading" className="overflow-hidden rounded-xl border border-gray-200 bg-white">
            <h2 id="summary-heading" className="border-b border-gray-200 px-5 py-4 text-lg font-semibold sm:px-6">
              Organization overview
            </h2>
            <dl className="grid grid-cols-2 gap-px bg-gray-200 md:grid-cols-[1.35fr_1fr_1fr_1fr]">
              <div className="min-w-0 bg-brand-brown px-5 py-5 text-brand-yellow sm:px-6">
                <dt className="text-sm font-medium text-brand-cream">Treasury balance</dt>
                <dd className="mt-2 break-words text-2xl font-bold tracking-tight tabular-nums sm:text-3xl">
                  {formatMoney(summary.treasuryBalance, summary.currency)}
                </dd>
              </div>
              <div className="min-w-0 bg-white px-5 py-5 sm:px-6">
                <dt className="text-sm font-medium text-gray-600">Total event budgets</dt>
                <dd className="mt-2 break-words text-2xl font-semibold tabular-nums">
                  {formatMoney(summary.totalPlannedBudget, summary.currency)}
                </dd>
              </div>
              <div className="min-w-0 bg-white px-5 py-5 sm:px-6">
                <dt className="text-sm font-medium text-gray-600">Total disbursed</dt>
                <dd className="mt-2 break-words text-2xl font-semibold tabular-nums">
                  {formatMoney(summary.totalDisbursed, summary.currency)}
                </dd>
              </div>
              <div className="min-w-0 bg-white px-5 py-5 sm:px-6">
                <dt className="text-sm font-medium text-gray-600">Total reserved</dt>
                <dd className="mt-2 break-words text-2xl font-semibold tabular-nums">
                  {formatMoney(summary.totalReserved, summary.currency)}
                </dd>
              </div>
            </dl>
          </section>

          <section aria-labelledby="events-heading" className="overflow-hidden rounded-xl border border-gray-200 bg-white">
            <div className="px-5 py-4 sm:px-6">
              <h2 id="events-heading" className="text-lg font-semibold">Event budgets</h2>
              <p className="mt-1 text-sm text-gray-600">Bars show completed transfers as a share of the planned budget.</p>
            </div>
            <DataTable
              caption="Event budgets"
              rows={summary.events}
              rowKey={(event) => event.eventId}
              emptyMessage="No events to report yet."
              columns={[
                {
                  header: 'Event',
                  render: (event) => <span className="font-semibold [overflow-wrap:anywhere]">{event.eventName}</span>,
                },
                {
                  header: 'Disbursements and budget',
                  render: (event) => <EventBudgetBar event={event} currency={summary.currency} />,
                },
              ]}
            />
          </section>
        </>
      )}
    </div>
  );
}
