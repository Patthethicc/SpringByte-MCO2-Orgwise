import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import App from '../../App';
import type { Role } from '../../types';
import { pageOf, renderWithQuery } from './expenseTestUtils';

const session = vi.hoisted(() => ({ role: 'ASSOCIATE' as string }));
vi.mock('../../auth/AuthContext', () => ({
  useAuth: () => ({
    officer: { fullName: 'Test Officer', role: session.role },
    isAuthenticated: true,
    isReady: true,
    hasRole: (...roles: string[]) => roles.includes(session.role),
    signOut: vi.fn(),
  }),
}));
vi.mock('../../api/expenseApi', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../../api/expenseApi')>()),
  searchExpenses: vi.fn(async () => pageOf([])),
}));

function open(path: string, role: Role) {
  session.role = role;
  renderWithQuery(<MemoryRouter initialEntries={[path]}><App /></MemoryRouter>);
}

afterEach(cleanup);

describe('expense routes', () => {
  it('lets an associate open My Expenses from the nav', () => {
    open('/expenses', 'ASSOCIATE');
    expect(screen.getByRole('heading', { name: 'My expenses' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'My Expenses' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Approval Queue' })).not.toBeInTheDocument();
  });

  it.each(['FINANCE_HEAD', 'OPERATIONS_HEAD', 'PRESIDENT'] as const)('lets %s open the approval queue', (role) => {
    open('/approvals', role);
    expect(screen.getByRole('heading', { name: 'Approval queue' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'My Expenses' })).not.toBeInTheDocument();
  });

  it.each([['/expenses', 'FINANCE_HEAD'], ['/approvals', 'ASSOCIATE'], ['/approvals', 'ADMIN']] as const)(
    'blocks %s for %s', (path, role) => {
      open(path, role);
      expect(screen.getByText('Access denied')).toBeInTheDocument();
    });
});
