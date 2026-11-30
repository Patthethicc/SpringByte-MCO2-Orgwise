import { useState } from 'react';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  decideExpense, describeExpenseError, formatPeso, label, searchExpenses,
  type Expense, type ExpenseFilters,
} from '../../api/expenseApi';
import ExpenseDetailPage from './ExpenseDetailPage';

const FIELD = 'mt-1 block rounded border border-gray-300 px-2 py-1';
const NO_FILTERS: ExpenseFilters = { type: '', level: '', eventId: '', requester: '', fromDate: '', toDate: '' };

function QueueItem({ expense }: { expense: Expense }) {
  const queryClient = useQueryClient();
  const [comment, setComment] = useState('');
  const decision = useMutation({
    mutationFn: (approve: boolean) => decideExpense(expense.id, approve, comment),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['expenses'] }),
  });

  return (
    <li className="space-y-3 rounded-lg border border-gray-200 bg-white p-4 shadow-sm">
      <p className="text-sm text-gray-600">
        #{expense.id} · {expense.requesterName} · {formatPeso(expense.amount)} · {label(expense.status)}
      </p>
      <ExpenseDetailPage expense={expense} />
      <label className="block text-sm">
        Comment for #{expense.id}
        <input className={`${FIELD} w-full`} maxLength={500} value={comment} onChange={(e) => setComment(e.target.value)} />
      </label>
      {decision.isError && <p role="alert" className="text-sm text-red-700">{describeExpenseError(decision.error)}</p>}
      <div className="flex gap-2">
        <button type="button" disabled={decision.isPending} onClick={() => decision.mutate(true)}
          className="rounded bg-green-700 px-4 py-2 text-white disabled:opacity-50">Approve</button>
        <button type="button" disabled={decision.isPending} onClick={() => decision.mutate(false)}
          className="rounded bg-red-700 px-4 py-2 text-white disabled:opacity-50">Reject</button>
      </div>
    </li>
  );
}

/** Reviewer "Approval Queue". The server returns only requests waiting for the caller's stage. */
export default function ApprovalQueuePage() {
  const [filters, setFilters] = useState<ExpenseFilters>(NO_FILTERS);
  const [page, setPage] = useState(0);
  const queue = useQuery({
    queryKey: ['expenses', 'queue', filters, page],
    queryFn: () => searchExpenses({ ...filters, page }),
    placeholderData: keepPreviousData,
  });

  function change(name: keyof ExpenseFilters, value: string) {
    setFilters((current) => ({ ...current, [name]: value }));
    setPage(0);
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold text-gray-900">Approval queue</h1>
        <p className="text-sm text-gray-600">Requests waiting for your decision.</p>
      </header>

      <fieldset className="flex flex-wrap items-end gap-3 text-sm">
        <legend className="sr-only">Filters</legend>
        <label>Type
          <select className={FIELD} value={filters.type} onChange={(e) => change('type', e.target.value)}>
            <option value="">All</option><option value="REIMBURSEMENT">Reimbursement</option><option value="EVENT_EXPENSE">Event expense</option>
          </select>
        </label>
        <label>Level
          <select className={FIELD} value={filters.level} onChange={(e) => change('level', e.target.value)}>
            <option value="">All</option><option value="MINOR">Minor</option><option value="MAJOR">Major</option>
          </select>
        </label>
        <label>Event ID
          <input type="number" min={1} className={FIELD} value={filters.eventId} onChange={(e) => change('eventId', e.target.value)} />
        </label>
        <label>Requester username
          <input className={FIELD} value={filters.requester} onChange={(e) => change('requester', e.target.value)} />
        </label>
        <label>From
          <input type="date" className={FIELD} value={filters.fromDate} onChange={(e) => change('fromDate', e.target.value)} />
        </label>
        <label>To
          <input type="date" className={FIELD} value={filters.toDate} onChange={(e) => change('toDate', e.target.value)} />
        </label>
        <button type="button" onClick={() => { setFilters(NO_FILTERS); setPage(0); }} className="rounded border px-3 py-1">Clear</button>
      </fieldset>

      {queue.isPending && <p className="text-gray-500">Loading the queue…</p>}
      {queue.isError && <p role="alert" className="text-red-700">{describeExpenseError(queue.error)}</p>}
      {queue.data?.content.length === 0 && <p className="text-gray-500">Nothing is waiting for your decision.</p>}
      <ul className="space-y-4">
        {queue.data?.content.map((e) => <QueueItem key={e.id} expense={e} />)}
      </ul>

      {queue.data && (queue.data.totalPages > 1 || page > 0) && (
        <nav className="flex items-center gap-3 text-sm" aria-label="Pages">
          <button type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span>Page {page + 1} of {Math.max(queue.data.totalPages, 1)}</span>
          <button type="button" disabled={page + 1 >= queue.data.totalPages} onClick={() => setPage(page + 1)}>Next</button>
        </nav>
      )}
    </div>
  );
}
