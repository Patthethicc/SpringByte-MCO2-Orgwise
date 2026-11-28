import '@testing-library/jest-dom/vitest';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import OfficerManagementPage from '../../pages/admin/OfficerManagementPage';
import * as officerApi from '../../api/officerApi';
import type { Officer, Page, Role } from '../../types';

vi.mock('../../api/officerApi', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../../api/officerApi')>();
  return {
    ...actual,
    listOfficers: vi.fn(),
    changeOfficerRole: vi.fn(),
    setOfficerActive: vi.fn(),
  };
});

const mocked = vi.mocked(officerApi);

function officer(id: number, username: string, role: Role, active = true): Officer {
  return {
    id,
    username,
    fullName: username === 'ana' ? 'Ana Reyes' : `${username} Officer`,
    email: `${username}@example.com`,
    role,
    active,
    createdAt: '2026-11-01T00:00:00Z',
    updatedAt: '2026-11-01T00:00:00Z',
  };
}

const admin = officer(1, 'admin', 'ADMIN');
const ana = officer(7, 'ana', 'ASSOCIATE');
const old = officer(8, 'old', 'ASSOCIATE', false);

function page(content: Officer[], extra: Partial<Page<Officer>> = {}): Page<Officer> {
  return { content, page: 0, size: 10, totalElements: content.length, totalPages: 1, ...extra };
}

function renderPage() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <OfficerManagementPage />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  mocked.listOfficers.mockResolvedValue(page([admin, ana]));
  mocked.changeOfficerRole.mockImplementation(async (id, role) => ({
    ...(id === 1 ? admin : ana),
    role,
  }));
  mocked.setOfficerActive.mockImplementation(async (id, active) => ({
    ...(id === 1 ? admin : ana),
    active,
  }));
});

afterEach(cleanup);

describe('OfficerManagementPage: directory', () => {
  it('FE-AUTH-37 lists officers with role and status', async () => {
    renderPage();

    expect(await screen.findByText('Ana Reyes')).toBeInTheDocument();
    expect(screen.getByText('@ana')).toBeInTheDocument();
    expect(screen.getByText('ana@example.com')).toBeInTheDocument();
    expect(screen.getByLabelText('Role for ana')).toHaveValue('ASSOCIATE');
    const row = screen.getByText('Ana Reyes').closest('tr');
    expect(within(row as HTMLElement).getByText('Active')).toBeInTheDocument();
  });

  it('FE-AUTH-38 applies search, role and status filters', async () => {
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Ana Reyes');

    await user.type(screen.getByLabelText('Search officers'), '  ana  ');
    await user.selectOptions(screen.getByLabelText('Filter by role'), 'FINANCE_HEAD');
    await user.selectOptions(screen.getByLabelText('Filter by status'), 'active');
    await user.click(screen.getByRole('button', { name: 'Apply filters' }));

    await waitFor(() =>
      expect(mocked.listOfficers).toHaveBeenLastCalledWith({
        search: '  ana  ',
        role: 'FINANCE_HEAD',
        active: true,
        page: 0,
        size: 10,
      }),
    );
  });

  it('FE-AUTH-39 shows an empty state when nothing matches', async () => {
    mocked.listOfficers.mockResolvedValue(page([]));
    renderPage();

    expect(await screen.findByText('No officers match these filters.')).toBeInTheDocument();
  });

  it('FE-AUTH-40 shows a load error', async () => {
    mocked.listOfficers.mockRejectedValue({
      response: { status: 500, data: { status: 500, message: 'An unexpected error occurred' } },
    });
    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('An unexpected error occurred');
  });

  it('FE-AUTH-41 pages through the directory', async () => {
    const user = userEvent.setup();
    mocked.listOfficers.mockImplementation(async ({ page: requested = 0 } = {}) =>
      page([{ ...ana, fullName: `Page ${requested}` }], {
        page: requested,
        totalPages: 2,
        totalElements: 2,
      }),
    );
    renderPage();
    expect(await screen.findByText('Page 0')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Next' }));

    await waitFor(() => expect(mocked.listOfficers).toHaveBeenLastCalledWith({ page: 1, size: 10 }));
    expect(await screen.findByText('Page 1')).toBeInTheDocument();
  });
});

describe('OfficerManagementPage: role changes', () => {
  it('FE-AUTH-42 changes a role and confirms it', async () => {
    const user = userEvent.setup();
    renderPage();
    await screen.findByText('Ana Reyes');

    await user.selectOptions(screen.getByLabelText('Role for ana'), 'FINANCE_HEAD');

    await waitFor(() => expect(mocked.changeOfficerRole).toHaveBeenCalledWith(7, 'FINANCE_HEAD'));
    expect(await screen.findByRole('status')).toHaveTextContent('ana is now Finance Head.');
  });

  it('FE-AUTH-43 surfaces a server rule violation such as the last admin', async () => {
    const user = userEvent.setup();
    mocked.changeOfficerRole.mockRejectedValue({
      response: {
        status: 409,
        data: { status: 409, message: 'At least one active admin must remain' },
      },
    });
    renderPage();
    await screen.findByText('admin Officer');

    await user.selectOptions(screen.getByLabelText('Role for admin'), 'ASSOCIATE');

    expect(await screen.findByRole('alert')).toHaveTextContent('At least one active admin must remain');
  });
});

describe('OfficerManagementPage: activation', () => {
  it('FE-AUTH-44 deactivates only after confirmation', async () => {
    const user = userEvent.setup();
    renderPage();
    const row = (await screen.findByText('Ana Reyes')).closest('tr');
    expect(row).not.toBeNull();

    await user.click(within(row as HTMLElement).getByRole('button', { name: 'Deactivate' }));
    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveTextContent('Deactivate Ana Reyes?');
    expect(dialog).toHaveTextContent('@ana');

    await user.click(within(dialog).getByRole('button', { name: 'Confirm deactivate' }));

    await waitFor(() => expect(mocked.setOfficerActive).toHaveBeenCalledWith(7, false));
    expect(await screen.findByRole('status')).toHaveTextContent('ana was deactivated.');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('FE-AUTH-45 cancel leaves the account active', async () => {
    const user = userEvent.setup();
    renderPage();
    const row = (await screen.findByText('Ana Reyes')).closest('tr');

    await user.click(within(row as HTMLElement).getByRole('button', { name: 'Deactivate' }));
    await user.click(screen.getByRole('button', { name: 'Cancel' }));

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(mocked.setOfficerActive).not.toHaveBeenCalled();
  });

  it('FE-AUTH-46 reactivates an inactive officer without a dialog', async () => {
    const user = userEvent.setup();
    mocked.listOfficers.mockResolvedValue(page([admin, old]));
    mocked.setOfficerActive.mockResolvedValue({ ...old, active: true });
    renderPage();
    const row = (await screen.findByText('old Officer')).closest('tr');

    await user.click(within(row as HTMLElement).getByRole('button', { name: 'Reactivate' }));

    await waitFor(() => expect(mocked.setOfficerActive).toHaveBeenCalledWith(8, true));
    expect(await screen.findByRole('status')).toHaveTextContent('old was reactivated.');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });
});
