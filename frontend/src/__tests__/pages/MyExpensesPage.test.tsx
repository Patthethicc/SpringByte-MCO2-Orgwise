import '@testing-library/jest-dom/vitest';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import MyExpensesPage from '../../pages/expenses/MyExpensesPage';
import * as api from '../../api/expenseApi';
import { expense, pageOf, renderWithQuery } from './expenseTestUtils';

vi.mock('../../api/expenseApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../../api/expenseApi')>()),
  searchExpenses: vi.fn(), submitExpense: vi.fn(), deleteExpense: vi.fn(),
}));
const mocked = vi.mocked(api);
const button = (name: string) => screen.getByRole('button', { name });

afterEach(() => { cleanup(); vi.restoreAllMocks(); });
beforeEach(() => vi.resetAllMocks());

describe('MyExpensesPage', () => {
  it('lists my expenses with draft actions', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([expense()]));
    renderWithQuery(<MyExpensesPage />);
    expect(await screen.findByText('Taxi')).toBeInTheDocument();
    for (const name of ['Edit', 'Submit', 'Delete']) expect(button(name)).toBeInTheDocument();
  });

  it('hides draft actions on submitted requests', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([expense({ status: 'APPROVED' })]));
    renderWithQuery(<MyExpensesPage />);
    await screen.findByText('Taxi');
    expect(screen.queryByRole('button', { name: 'Submit' })).not.toBeInTheDocument();
  });

  it('filters by status', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([]));
    renderWithQuery(<MyExpensesPage />);
    expect(await screen.findByText('No expenses found.')).toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText('Status'), 'REJECTED');
    await waitFor(() => expect(mocked.searchExpenses).toHaveBeenLastCalledWith({ status: 'REJECTED', page: 0 }));
  });

  it('submits a draft', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([expense()]));
    renderWithQuery(<MyExpensesPage />);
    await screen.findByText('Taxi');
    await userEvent.click(button('Submit'));
    await waitFor(() => expect(mocked.submitExpense).toHaveBeenCalledWith(1));
  });

  it('deletes only after confirmation', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([expense()]));
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false);
    renderWithQuery(<MyExpensesPage />);
    await screen.findByText('Taxi');
    await userEvent.click(button('Delete'));
    expect(mocked.deleteExpense).not.toHaveBeenCalled();
    confirm.mockReturnValue(true);
    await userEvent.click(button('Delete'));
    await waitFor(() => expect(mocked.deleteExpense).toHaveBeenCalledWith(1));
  });

  it('shows the server message when an action fails', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([expense()]));
    mocked.submitExpense.mockRejectedValue({ response: { status: 503, data: { message: 'Event service is unavailable' } } });
    renderWithQuery(<MyExpensesPage />);
    await screen.findByText('Taxi');
    await userEvent.click(button('Submit'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Event service is unavailable');
  });

  it('shows a load error', async () => {
    mocked.searchExpenses.mockRejectedValue(new Error('offline'));
    renderWithQuery(<MyExpensesPage />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach the server');
  });

  it('opens details, the new form and the edit form, and pages', async () => {
    mocked.searchExpenses.mockResolvedValue(pageOf([expense()], 2));
    renderWithQuery(<MyExpensesPage />);
    await screen.findByText('Taxi');
    await userEvent.click(button('View'));
    expect(screen.getByText('Decision history')).toBeInTheDocument();
    await userEvent.click(button('Close'));
    expect(screen.queryByText('Decision history')).not.toBeInTheDocument();
    await userEvent.click(button('New expense'));
    expect(screen.getByRole('heading', { name: 'New expense' })).toBeInTheDocument();
    await userEvent.click(button('Edit'));
    expect(screen.getByRole('heading', { name: 'Edit draft' })).toBeInTheDocument();
    await userEvent.click(button('Cancel'));
    await userEvent.click(button('Next'));
    await waitFor(() => expect(mocked.searchExpenses).toHaveBeenLastCalledWith({ status: '', page: 1 }));
  });
});
