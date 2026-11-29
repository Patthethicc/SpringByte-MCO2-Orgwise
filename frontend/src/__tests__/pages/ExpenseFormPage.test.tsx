import '@testing-library/jest-dom/vitest';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import ExpenseFormPage, { validateDraft } from '../../pages/expenses/ExpenseFormPage';
import * as api from '../../api/expenseApi';
import { expense, renderWithQuery } from './expenseTestUtils';

vi.mock('../../api/expenseApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../../api/expenseApi')>()),
  createExpense: vi.fn(), updateExpense: vi.fn(),
}));
const mocked = vi.mocked(api);
const save = () => userEvent.click(screen.getByRole('button', { name: 'Save draft' }));

afterEach(cleanup);
beforeEach(() => vi.resetAllMocks());

describe('validateDraft', () => {
  it.each([
    ['REIMBURSEMENT', ' ', '1', '', 'Description is required.'],
    ['REIMBURSEMENT', 'x', '0', '', 'Amount must be'],
    ['REIMBURSEMENT', 'x', '1.001', '', 'Amount must be'],
    ['EVENT_EXPENSE', 'x', '1', '', 'Event ID is required'],
    ['REIMBURSEMENT', 'x', '1', '-2', 'positive whole number'],
  ] as const)('rejects %s "%s" %s event "%s"', (type, description, amount, eventId, message) => {
    expect(validateDraft(type, description, amount, eventId)).toContain(message);
  });

  it.each([['REIMBURSEMENT', ''], ['REIMBURSEMENT', '3'], ['EVENT_EXPENSE', '3']] as const)(
    'accepts %s with event "%s"', (type, eventId) => {
      expect(validateDraft(type, 'x', '10.50', eventId)).toBeNull();
    });
});

describe('ExpenseFormPage', () => {
  it('creates an event expense draft', async () => {
    const onDone = vi.fn();
    renderWithQuery(<ExpenseFormPage onDone={onDone} onCancel={vi.fn()} />);
    await userEvent.selectOptions(screen.getByLabelText('Type'), 'EVENT_EXPENSE');
    await userEvent.type(screen.getByLabelText('Description'), ' Venue ');
    await userEvent.type(screen.getByLabelText('Amount (PHP)'), '6000');
    await userEvent.type(screen.getByLabelText('Event ID'), '3');
    await save();
    await waitFor(() => expect(onDone).toHaveBeenCalled());
    expect(mocked.createExpense).toHaveBeenCalledWith({ type: 'EVENT_EXPENSE', description: 'Venue', amount: 6000, eventId: 3 });
  });

  it('updates an existing draft', async () => {
    renderWithQuery(<ExpenseFormPage expense={expense({ id: 9 })} onDone={vi.fn()} onCancel={vi.fn()} />);
    await save();
    await waitFor(() => expect(mocked.updateExpense).toHaveBeenCalledWith(9, { type: 'REIMBURSEMENT', description: 'Taxi', amount: 150, eventId: null }));
  });

  it('blocks invalid input and shows server errors', async () => {
    mocked.createExpense.mockRejectedValue({ response: { status: 409, data: { message: 'Expense exceeds event remaining budget of PHP 5' } } });
    renderWithQuery(<ExpenseFormPage onDone={vi.fn()} onCancel={vi.fn()} />);
    await save();
    expect(screen.getByRole('alert')).toHaveTextContent('Description is required.');
    expect(mocked.createExpense).not.toHaveBeenCalled();
    await userEvent.type(screen.getByLabelText('Description'), 'x');
    await userEvent.type(screen.getByLabelText('Amount (PHP)'), '9');
    await save();
    expect(await screen.findByText(/remaining budget of PHP 5/)).toBeInTheDocument();
  });
});
