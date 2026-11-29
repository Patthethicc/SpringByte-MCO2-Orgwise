import '@testing-library/jest-dom/vitest';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import ExpenseDetailPage from '../../pages/expenses/ExpenseDetailPage';
import { expense } from './expenseTestUtils';

afterEach(cleanup);

describe('ExpenseDetailPage', () => {
  it('shows only the Finance stage for a reimbursement', () => {
    render(<ExpenseDetailPage expense={expense()} />);
    expect(screen.getByText('Finance: Pending')).toBeInTheDocument();
    expect(screen.queryByText(/Operations:|President:/)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Close' })).not.toBeInTheDocument();
  });

  it('shows all three stages, level and event for a major rejected expense', () => {
    render(<ExpenseDetailPage expense={expense({
      type: 'EVENT_EXPENSE', level: 'MAJOR', eventId: 3, amount: 6000, financeStatus: 'APPROVED',
      operationsStatus: 'DENIED', operationsApprover: 'ops', operationsComment: 'too costly', presidentStatus: 'PENDING',
    })} />);
    expect(screen.getByText(/₱6,000.00/)).toHaveTextContent('Event expense · Major · Event #3');
    expect(screen.getByText(/Operations: Denied by ops/)).toHaveTextContent('too costly');
    expect(screen.getByText('President: Pending')).toBeInTheDocument();
  });

  it('calls onClose when Close is clicked', async () => {
    const onClose = vi.fn();
    render(<ExpenseDetailPage expense={expense()} onClose={onClose} />);
    await userEvent.click(screen.getByRole('button', { name: 'Close' }));
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});
