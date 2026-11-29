import { useState } from 'react';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  deleteExpense, describeExpenseError, EXPENSE_STATUSES, formatPeso, label, searchExpenses, submitExpense,
  type Expense, type ExpenseStatus,
} from '../../api/expenseApi';
import ExpenseDetailPage from './ExpenseDetailPage';
import ExpenseFormPage from './ExpenseFormPage';

/** Associate "My Expenses": create, edit, delete and submit drafts, filtered by status. */
export default function MyExpensesPage() {
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<ExpenseStatus | ''>('');
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Expense | 'new' | null>(null);
  const [viewing, setViewing] = useState<number | null>(null);

  const list = useQuery({
    queryKey: ['expenses', 'mine', status, page],
    queryFn: () => searchExpenses({ status, page }),
    placeholderData: keepPreviousData,
  });

  const act = useMutation({
    mutationFn: async ({ id, action }: { id: number; action: 'submit' | 'delete' }) => {
      if (action === 'submit') await submitExpense(id);
      else await deleteExpense(id);
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['expenses'] }),
  });

  const selected = list.data?.content.find((e) => e.id === viewing);

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">My expenses</h1>
          <p className="text-sm text-gray-600">Draft requests and track their approval.</p>
        </div>
        <button type="button" onClick={() => setEditing('new')} className="rounded bg-blue-600 px-4 py-2 text-white">
          New expense
        </button>
      </header>

      {editing && (
        <ExpenseFormPage
          key={editing === 'new' ? 'new' : editing.id}
          expense={editing === 'new' ? undefined : editing}
          onDone={() => setEditing(null)}
          onCancel={() => setEditing(null)}
        />
      )}

      <label className="block text-sm">
        Status
        <select
          className="ml-2 rounded border border-gray-300 px-2 py-1"
          value={status}
          onChange={(e) => { setStatus(e.target.value as ExpenseStatus | ''); setPage(0); }}
        >
          <option value="">All</option>
          {EXPENSE_STATUSES.map((s) => <option key={s} value={s}>{label(s)}</option>)}
        </select>
      </label>

      {act.isError && <p role="alert" className="text-red-700">{describeExpenseError(act.error)}</p>}
      {list.isPending && <p className="text-gray-500">Loading your expenses…</p>}
      {list.isError && <p role="alert" className="text-red-700">{describeExpenseError(list.error)}</p>}
      {list.data?.content.length === 0 && <p className="text-gray-500">No expenses found.</p>}

      {list.data && list.data.content.length > 0 && (
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-gray-200 text-sm">
            <thead className="text-left text-xs uppercase text-gray-500">
              <tr><th className="px-3 py-2">Description</th><th className="px-3 py-2">Amount</th><th className="px-3 py-2">Status</th><th className="px-3 py-2">Actions</th></tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {list.data.content.map((e) => (
                <tr key={e.id}>
                  <td className="px-3 py-2">{e.description}</td>
                  <td className="px-3 py-2 tabular-nums">{formatPeso(e.amount)}</td>
                  <td className="px-3 py-2">{label(e.status)}</td>
                  <td className="space-x-3 px-3 py-2">
                    <button type="button" className="text-blue-700" onClick={() => setViewing(e.id)}>View</button>
                    {e.status === 'DRAFT' && (
                      <>
                        <button type="button" className="text-blue-700" onClick={() => setEditing(e)}>Edit</button>
                        <button type="button" className="text-blue-700" disabled={act.isPending} onClick={() => act.mutate({ id: e.id, action: 'submit' })}>Submit</button>
                        <button type="button" className="text-red-700" disabled={act.isPending}
                          onClick={() => { if (window.confirm(`Delete draft "${e.description}"?`)) act.mutate({ id: e.id, action: 'delete' }); }}>
                          Delete
                        </button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {list.data && list.data.totalPages > 1 && (
        <nav className="flex items-center gap-3 text-sm" aria-label="Pages">
          <button type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span>Page {page + 1} of {list.data.totalPages}</span>
          <button type="button" disabled={page + 1 >= list.data.totalPages} onClick={() => setPage(page + 1)}>Next</button>
        </nav>
      )}

      {selected && <ExpenseDetailPage expense={selected} onClose={() => setViewing(null)} />}
    </div>
  );
}
