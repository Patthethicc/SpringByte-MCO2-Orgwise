import { render } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import type { ReactElement } from 'react';
import type { Expense, ExpensePage } from '../../api/expenseApi';

export function expense(overrides: Partial<Expense> = {}): Expense {
  return {
    id: 1, requesterId: 7, requester: 'ana', requesterName: 'Ana Reyes', type: 'REIMBURSEMENT', description: 'Taxi',
    amount: 150, eventId: null, level: null, financeStatus: 'PENDING', operationsStatus: 'NOT_REQUIRED',
    presidentStatus: 'NOT_REQUIRED', status: 'DRAFT', financeApprover: null, financeDecidedAt: null,
    financeComment: null, operationsApprover: null, operationsDecidedAt: null, operationsComment: null,
    presidentApprover: null, presidentDecidedAt: null, presidentComment: null, createdAt: '2026-11-20T08:00:00',
    ...overrides,
  };
}

export function pageOf(content: Expense[], totalPages = 1, page = 0): ExpensePage {
  return { content, page, size: 10, totalElements: content.length, totalPages };
}

export function renderWithQuery(ui: ReactElement) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>);
}
