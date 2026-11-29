import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import {
  createExpense, describeExpenseError, updateExpense, type Expense, type ExpenseInput, type ExpenseType,
} from '../../api/expenseApi';

const FIELD = 'mt-1 block w-full rounded border border-gray-300 px-3 py-2';

/** Returns the first problem with the form values, or null. */
export function validateDraft(type: ExpenseType, description: string, amount: string, eventId: string): string | null {
  if (!description.trim()) return 'Description is required.';
  if (!/^\d+(\.\d{1,2})?$/.test(amount.trim()) || Number(amount) < 0.01)
    return 'Amount must be at least 0.01, with at most 2 decimal places.';
  if (type === 'EVENT_EXPENSE' && !eventId.trim()) return 'Event ID is required for event expenses.';
  if (eventId.trim() && !/^[1-9]\d*$/.test(eventId.trim())) return 'Event ID must be a positive whole number.';
  return null;
}

/** Create form, or edit form when `expense` is given. */
export default function ExpenseFormPage({ expense, onDone, onCancel }: {
  expense?: Expense;
  onDone: () => void;
  onCancel: () => void;
}) {
  const queryClient = useQueryClient();
  const [type, setType] = useState<ExpenseType>(expense?.type ?? 'REIMBURSEMENT');
  const [description, setDescription] = useState(expense?.description ?? '');
  const [amount, setAmount] = useState(expense ? String(expense.amount) : '');
  const [eventId, setEventId] = useState(expense?.eventId ? String(expense.eventId) : '');
  const [problem, setProblem] = useState<string | null>(null);

  const save = useMutation({
    mutationFn: (input: ExpenseInput) => (expense ? updateExpense(expense.id, input) : createExpense(input)),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['expenses'] });
      onDone();
    },
  });

  function submit(event: FormEvent) {
    event.preventDefault();
    const found = validateDraft(type, description, amount, eventId);
    setProblem(found);
    if (found) return;
    save.mutate({
      type,
      description: description.trim(),
      amount: Number(amount),
      eventId: eventId.trim() ? Number(eventId) : null,
    });
  }

  const message = problem ?? (save.isError ? describeExpenseError(save.error) : null);

  return (
    <form onSubmit={submit} noValidate className="space-y-3 rounded-lg border border-gray-200 bg-white p-5 shadow-sm">
      <h2 className="text-lg font-semibold">{expense ? 'Edit draft' : 'New expense'}</h2>
      <label className="block text-sm">
        Type
        <select className={FIELD} value={type} onChange={(e) => setType(e.target.value as ExpenseType)}>
          <option value="REIMBURSEMENT">Reimbursement</option>
          <option value="EVENT_EXPENSE">Event expense</option>
        </select>
      </label>
      <label className="block text-sm">
        Description
        <textarea className={FIELD} maxLength={500} value={description} onChange={(e) => setDescription(e.target.value)} />
      </label>
      <label className="block text-sm">
        Amount (PHP)
        <input className={FIELD} inputMode="decimal" value={amount} onChange={(e) => setAmount(e.target.value)} />
      </label>
      <label className="block text-sm">
        Event ID{type === 'REIMBURSEMENT' && ' (optional)'}
        <input className={FIELD} inputMode="numeric" value={eventId} onChange={(e) => setEventId(e.target.value)} />
      </label>
      {type === 'EVENT_EXPENSE' && (
        <p className="text-sm text-gray-600">Saving a draft reserves this amount from the event budget.</p>
      )}
      {message && <p role="alert" className="text-sm text-red-700">{message}</p>}
      <div className="flex gap-2">
        <button type="submit" disabled={save.isPending} className="rounded bg-blue-600 px-4 py-2 text-white disabled:opacity-50">
          {save.isPending ? 'Saving…' : 'Save draft'}
        </button>
        <button type="button" onClick={onCancel} className="rounded border px-4 py-2">Cancel</button>
      </div>
    </form>
  );
}
