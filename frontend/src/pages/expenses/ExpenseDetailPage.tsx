import { formatPeso, label, type Expense } from '../../api/expenseApi';

/** One expense with its decision history. */
export default function ExpenseDetailPage({ expense, onClose }: { expense: Expense; onClose?: () => void }) {
  const stages = [
    { name: 'Finance', status: expense.financeStatus, by: expense.financeApprover, at: expense.financeDecidedAt, comment: expense.financeComment },
    { name: 'Operations', status: expense.operationsStatus, by: expense.operationsApprover, at: expense.operationsDecidedAt, comment: expense.operationsComment },
    { name: 'President', status: expense.presidentStatus, by: expense.presidentApprover, at: expense.presidentDecidedAt, comment: expense.presidentComment },
  ].filter((s) => s.status !== 'NOT_REQUIRED');

  return (
    <section aria-label={`Expense ${expense.id} details`} className="rounded-lg border border-gray-200 bg-gray-50 p-4 text-sm">
      <p className="font-semibold">{expense.description}</p>
      <p className="text-gray-600">
        {formatPeso(expense.amount)} · {label(expense.type)}
        {expense.level && ` · ${label(expense.level)}`}
        {expense.eventId !== null && ` · Event #${expense.eventId}`}
      </p>
      <h3 className="mt-3 font-medium">Decision history</h3>
      <ul className="space-y-1">
        {stages.map((s) => (
          <li key={s.name}>
            {s.name}: {label(s.status)}
            {s.by && ` by ${s.by}`}
            {s.at && ` on ${new Date(s.at).toLocaleDateString()}`}
            {s.comment && ` (“${s.comment}”)`}
          </li>
        ))}
      </ul>
      {onClose && (
        <button type="button" onClick={onClose} className="mt-3 text-blue-700 underline">Close</button>
      )}
    </section>
  );
}
