import { beforeEach, describe, expect, it, vi, type Mock } from 'vitest';
import client from '../../api/client';
import {
  createExpense, decideExpense, deleteExpense, describeExpenseError, formatPeso, label, searchExpenses,
  submitExpense, updateExpense,
} from '../../api/expenseApi';

vi.mock('../../api/client', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../../api/client')>()),
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}));
const http = client as unknown as Record<'get' | 'post' | 'put' | 'delete', Mock>;
const reply = { data: { data: { id: 1 } } } as never;
const input = { type: 'REIMBURSEMENT', description: 'x', amount: 1, eventId: null } as const;

beforeEach(() => {
  vi.resetAllMocks();
  for (const method of [http.get, http.post, http.put, http.delete]) method.mockResolvedValue(reply);
});

describe('expenseApi', () => {
  it.each([
    [{}, { page: 0, size: 10 }],
    [{ status: '' as const, requester: '' }, { page: 0, size: 10 }],
    [{ page: 2, level: 'MAJOR' as const }, { page: 2, size: 10, level: 'MAJOR' }],
  ])('searchExpenses(%j) sends only filled filters', async (filters, params) => {
    await searchExpenses(filters);
    expect(http.get).toHaveBeenCalledWith('/expenses', { params });
  });

  it.each([1, 2, 3])('draft calls use the right paths for expense %i', async (id) => {
    expect(await createExpense(input)).toEqual({ id: 1 });
    expect(http.post).toHaveBeenCalledWith('/expenses', input);
    await updateExpense(id, input);
    expect(http.put).toHaveBeenCalledWith(`/expenses/${id}`, input);
    await deleteExpense(id);
    expect(http.delete).toHaveBeenCalledWith(`/expenses/${id}`);
    await submitExpense(id);
    expect(http.post).toHaveBeenCalledWith(`/expenses/${id}/submit`);
  });

  it.each([[true, ' ok ', 'ok'], [false, 'no', 'no'], [true, '  ', null]])(
    'decideExpense(%s, "%s") trims the comment', async (approve, comment, sent) => {
      await decideExpense(4, approve, comment);
      expect(http.post).toHaveBeenCalledWith('/expenses/4/decision', { approve, comment: sent });
    });

  it.each([
    [new Error('x'), 'Cannot reach the server'],
    [{ response: { status: 409, data: { message: 'Only drafts may be edited' } } }, 'Only drafts may be edited'],
    [{ response: { status: 503 } }, 'Nothing was changed'],
    [{ response: { status: 418, data: {} } }, 'HTTP 418'],
    [{ response: { status: 400, data: { message: 'Validation failed', details: { amount: 'amount must be at least 0.01' } } } }, 'at least 0.01'],
  ])('describeExpenseError gives a readable message %#', (error, message) => {
    expect(describeExpenseError(error)).toContain(message);
  });

  it.each([[0, '₱0.00'], [1234.5, '₱1,234.50'], [5000, '₱5,000.00']])('formatPeso(%d)', (value, text) => {
    expect(formatPeso(value)).toBe(text);
  });

  it.each([['DRAFT', 'Draft'], ['EVENT_EXPENSE', 'Event expense'], ['PENDING_FINANCE_APPROVAL', 'Pending finance approval']])(
    'label(%s)', (value, text) => expect(label(value)).toBe(text));
});
