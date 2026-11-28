import '@testing-library/jest-dom/vitest';
import { describe, it, expect, vi, afterEach } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProtectedRoute from '../../auth/ProtectedRoute';
import { useAuth, type AuthContextValue } from '../../auth/AuthContext';
import type { Officer, Role } from '../../types';

vi.mock('../../auth/AuthContext', () => ({ useAuth: vi.fn() }));

const mockedUseAuth = vi.mocked(useAuth);

const admin: Officer = {
  id: 1,
  username: 'admin',
  fullName: 'System Administrator',
  email: 'admin@orgwise.local',
  role: 'ADMIN',
  active: true,
  createdAt: '',
  updatedAt: '',
};

function authValue(overrides: Partial<AuthContextValue> = {}): AuthContextValue {
  return {
    officer: admin,
    token: 'jwt',
    isAuthenticated: true,
    isReady: true,
    signIn: vi.fn(),
    signUp: vi.fn(),
    signOut: vi.fn(),
    hasRole: vi.fn(),
    ...overrides,
  };
}

function renderAt(path: string, roles?: Role[]) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/login" element={<div>Login screen</div>} />
        <Route
          path="/private"
          element={
            <ProtectedRoute roles={roles}>
              <div>Secret page</div>
            </ProtectedRoute>
          }
        />
      </Routes>
    </MemoryRouter>,
  );
}

afterEach(cleanup);

describe('ProtectedRoute', () => {
  it('FE-AUTH-19 waits for a stored session before deciding', () => {
    mockedUseAuth.mockReturnValue(authValue({ isReady: false, isAuthenticated: false, officer: null }));

    renderAt('/private');

    expect(screen.getByText('Checking your session…')).toBeInTheDocument();
  });

  it('FE-AUTH-20 sends anonymous visitors to the login page', () => {
    mockedUseAuth.mockReturnValue(authValue({ isAuthenticated: false, officer: null, token: null }));

    renderAt('/private');

    expect(screen.getByText('Login screen')).toBeInTheDocument();
  });

  it('FE-AUTH-21 blocks a role that is not allowed', () => {
    mockedUseAuth.mockReturnValue(
      authValue({ officer: { ...admin, role: 'ASSOCIATE' }, hasRole: vi.fn() }),
    );

    renderAt('/private', ['ADMIN']);

    expect(screen.getByRole('alert')).toHaveTextContent('Access denied');
    expect(screen.queryByText('Secret page')).not.toBeInTheDocument();
  });

  it('FE-AUTH-22 renders the page for an allowed role', () => {
    mockedUseAuth.mockReturnValue(authValue());

    renderAt('/private', ['ADMIN']);

    expect(screen.getByText('Secret page')).toBeInTheDocument();
  });

  it('FE-AUTH-23 allows any signed-in officer when no roles are listed', () => {
    mockedUseAuth.mockReturnValue(authValue({ officer: { ...admin, role: 'ASSOCIATE' } }));

    renderAt('/private');

    expect(screen.getByText('Secret page')).toBeInTheDocument();
  });
});
