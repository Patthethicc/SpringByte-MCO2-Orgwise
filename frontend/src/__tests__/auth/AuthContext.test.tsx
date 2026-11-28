import '@testing-library/jest-dom/vitest';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { act, cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AuthProvider, useAuth } from '../../auth/AuthContext';
import { TOKEN_STORAGE_KEY, UNAUTHORIZED_EVENT } from '../../api/client';
import * as authApi from '../../api/authApi';
import type { Officer } from '../../types';

vi.mock('../../api/authApi', () => ({
  login: vi.fn(),
  register: vi.fn(),
  getCurrentOfficer: vi.fn(),
}));

const mocked = vi.mocked(authApi);
const OFFICER_STORAGE_KEY = 'orgwise.officer';

const ana: Officer = {
  id: 7,
  username: 'ana',
  fullName: 'Ana Reyes',
  email: 'ana@example.com',
  role: 'ASSOCIATE',
  active: true,
  createdAt: '2026-11-01T00:00:00Z',
  updatedAt: '2026-11-01T00:00:00Z',
};

const session = { token: 'jwt-123', tokenType: 'Bearer', expiresInSeconds: 3600, officer: ana };

function Probe() {
  const { officer, token, isAuthenticated, isReady, signIn, signOut } = useAuth();
  return (
    <div>
      <span data-testid="ready">{isReady ? 'ready' : 'loading'}</span>
      <span data-testid="user">{officer?.username ?? 'anonymous'}</span>
      <span data-testid="token">{token ?? 'none'}</span>
      <span data-testid="authenticated">{isAuthenticated ? 'yes' : 'no'}</span>
      <button type="button" onClick={() => void signIn('ana', 'Password1!')}>
        sign in
      </button>
      <button type="button" onClick={signOut}>
        sign out
      </button>
    </div>
  );
}

function renderAuth() {
  return render(
    <AuthProvider>
      <Probe />
    </AuthProvider>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.clear();
});

afterEach(cleanup);

describe('AuthProvider', () => {
  it('FE-AUTH-12 starts anonymous and ready when no token is stored', () => {
    renderAuth();

    expect(screen.getByTestId('ready')).toHaveTextContent('ready');
    expect(screen.getByTestId('user')).toHaveTextContent('anonymous');
    expect(screen.getByTestId('authenticated')).toHaveTextContent('no');
  });

  it('FE-AUTH-13 signs in, persists the session and exposes the officer', async () => {
    const user = userEvent.setup();
    mocked.login.mockResolvedValue(session);
    renderAuth();

    await user.click(screen.getByRole('button', { name: 'sign in' }));

    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('ana'));
    expect(screen.getByTestId('authenticated')).toHaveTextContent('yes');
    expect(screen.getByTestId('token')).toHaveTextContent('jwt-123');
    expect(mocked.login).toHaveBeenCalledWith({ username: 'ana', password: 'Password1!' });
    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBe('jwt-123');
    expect(JSON.parse(localStorage.getItem(OFFICER_STORAGE_KEY) ?? '{}')).toMatchObject({ username: 'ana' });
  });

  it('FE-AUTH-14 signs out and clears storage', async () => {
    const user = userEvent.setup();
    mocked.login.mockResolvedValue(session);
    renderAuth();
    await user.click(screen.getByRole('button', { name: 'sign in' }));
    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('ana'));

    await user.click(screen.getByRole('button', { name: 'sign out' }));

    expect(screen.getByTestId('user')).toHaveTextContent('anonymous');
    expect(screen.getByTestId('authenticated')).toHaveTextContent('no');
    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBeNull();
    expect(localStorage.getItem(OFFICER_STORAGE_KEY)).toBeNull();
  });

  it('FE-AUTH-15 validates a stored token with /auth/me on mount', async () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, 'stored-token');
    localStorage.setItem(OFFICER_STORAGE_KEY, JSON.stringify(ana));
    mocked.getCurrentOfficer.mockResolvedValue({ ...ana, fullName: 'Ana R. Reyes' });

    renderAuth();

    expect(screen.getByTestId('ready')).toHaveTextContent('loading');
    await waitFor(() => expect(screen.getByTestId('ready')).toHaveTextContent('ready'));
    expect(screen.getByTestId('user')).toHaveTextContent('ana');
    expect(mocked.getCurrentOfficer).toHaveBeenCalledTimes(1);
    expect(JSON.parse(localStorage.getItem(OFFICER_STORAGE_KEY) ?? '{}')).toMatchObject({
      fullName: 'Ana R. Reyes',
    });
  });

  it('FE-AUTH-16 signs out when a stored token is rejected', async () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, 'expired');
    mocked.getCurrentOfficer.mockRejectedValue({ response: { status: 401 } });

    renderAuth();

    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('anonymous'));
    expect(screen.getByTestId('ready')).toHaveTextContent('ready');
    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBeNull();
  });

  it('FE-AUTH-17 signs out when a protected request broadcasts 401', async () => {
    const user = userEvent.setup();
    mocked.login.mockResolvedValue(session);
    renderAuth();
    await user.click(screen.getByRole('button', { name: 'sign in' }));
    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('ana'));

    act(() => {
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
    });

    expect(screen.getByTestId('user')).toHaveTextContent('anonymous');
    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBeNull();
  });

  it('FE-AUTH-18 rejects useAuth outside the provider', () => {
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    expect(() => render(<Probe />)).toThrow('useAuth must be used inside an AuthProvider');

    consoleError.mockRestore();
  });
});
