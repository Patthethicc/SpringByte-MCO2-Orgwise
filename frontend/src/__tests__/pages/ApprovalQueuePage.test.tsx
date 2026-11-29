import '@testing-library/jest-dom/vitest';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import ApprovalQueuePage from '../../pages/expenses/ApprovalQueuePage';
import * as api from '../../api/expenseApi';
import { expense, pageOf, renderWithQuery } from './expenseTestUtils';

vi.mock('../../api/expenseApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../../api/expenseApi')>()),
  searchExpenses: vi.fn(), decideExpense: vi.fn(),
}));
const mocked = vi.mocked(api);
const pending = expense({
  status: 'PENDING_OPERATIONS_APPROVAL', financeStatus: 'APPROVED', financeApprover: 'fin',
  financeComment: 'looks fine', financeDecidedAt: '2026-11-21T08:00:00', operationsStatus: 'PENDING',
});

afterEach(cleanup);
beforeEach(() => vi.resetAllMocks());

describe('ApprovalQueuePage', () => {
  it('shows queued requests with their decision history', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([pending]));
    renderWithQuery(<ApprovalQueuePage />);
    expect(await screen.findByText(/Ana Reyes/)).toBeInTheDocument();
    expect(screen.getByText(/Finance: Approved by fin/)).toHaveTextContent('looks fine');
    expect(screen.queryByText(/President:/)).not.toBeInTheDocument();
  });

  it.each([['Approve', true], ['Reject', false]] as const)('%s sends the decision and comment', async (name, approve) => {
    mocked.searchExpenses.mockResolvedValue(pageOf([pending]));
    renderWithQuery(<ApprovalQueuePage />);
    await userEvent.type(await screen.findByLabelText('Comment for #1'), 'noted');
    await userEvent.click(screen.getByRole('button', { name }));
    await waitFor(() => expect(mocked.decideExpense).toHaveBeenCalledWith(1, approve, 'noted'));
  });

  it('shows why a decision failed', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([pending]));
    mocked.decideExpense.mockRejectedValue({ response: { status: 403, data: { message: 'Self-approval is not allowed' } } });
    renderWithQuery(<ApprovalQueuePage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Approve' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Self-approval is not allowed');
  });

  it.each([['Event ID', '3', 'eventId'], ['From', '2026-11-01', 'fromDate'], ['To', '2026-11-30', 'toDate']] as const)(
    'changing the %s filter searches with it', async (field, value, key) => {
      mocked.searchExpenses.mockResolvedValue(pageOf([]));
      renderWithQuery(<ApprovalQueuePage />);
      await screen.findByText('Nothing is waiting for your decision.');
      fireEvent.change(screen.getByLabelText(field), { target: { value } });
      await waitFor(() => expect(mocked.searchExpenses).toHaveBeenLastCalledWith(expect.objectContaining({ [key]: value, page: 0 })));
    });

  it('applies and clears filters', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([]));
    renderWithQuery(<ApprovalQueuePage />);
    expect(await screen.findByText('Nothing is waiting for your decision.')).toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText('Level'), 'MAJOR');
    await userEvent.type(screen.getByLabelText('Requester username'), 'ana');
    await waitFor(() => expect(mocked.searchExpenses).toHaveBeenLastCalledWith(expect.objectContaining({ level: 'MAJOR', requester: 'ana', page: 0 })));
    await userEvent.click(screen.getByRole('button', { name: 'Clear' }));
    expect(screen.getByLabelText('Level')).toHaveValue('');
  });

  it('pages through the queue and reports load errors', async () => {
    mocked.searchExpenses.mockResolvedValueOnce(pageOf([pending], 2)).mockRejectedValue({ response: { status: 500, data: {} } });
    renderWithQuery(<ApprovalQueuePage />);
    await userEvent.click(await screen.findByRole('button', { name: 'Next' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('HTTP 500');
  });
});
