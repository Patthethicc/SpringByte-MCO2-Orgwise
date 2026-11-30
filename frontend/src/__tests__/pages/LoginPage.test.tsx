import '@testing-library/jest-dom/vitest';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import LoginPage from '../../pages/auth/LoginPage';
import type { Officer } from '../../types';

const auth = vi.hoisted(() => ({ signIn: vi.fn() }));

vi.mock('../../auth/AuthContext', () => ({
  useAuth: () => auth,
}));

const ana: Officer = {
  id: 7,
  username: 'ana',
  fullName: 'Ana Reyes',
  email: 'ana@example.com',
  role: 'ASSOCIATE',
  active: true,
  createdAt: '',
  updatedAt: '',
};

function renderLogin(entry: string | { pathname: string; state: { from: string } } = '/login') {
  return render(
    <MemoryRouter initialEntries={[entry]}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<div>Home screen</div>} />
        <Route path="/register" element={<div>Register screen</div>} />
        <Route path="/admin/officers" element={<div>Admin screen</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

beforeEach(() => {
  vi.resetAllMocks();
});

afterEach(cleanup);

describe('LoginPage', () => {
  it('FE-AUTH-24 renders the sign-in form', () => {
    renderLogin();

    expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument();
    expect(screen.getByLabelText('Username')).toBeInTheDocument();
    expect(screen.getByLabelText('Password')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Sign in' })).toBeEnabled();
  });

  it('FE-AUTH-25 signs in with trimmed credentials and goes home', async () => {
    const user = userEvent.setup();
    auth.signIn.mockResolvedValue(ana);
    renderLogin();

    await user.type(screen.getByLabelText('Username'), '  ana  ');
    await user.type(screen.getByLabelText('Password'), 'Password1!');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    await waitFor(() => expect(auth.signIn).toHaveBeenCalledWith('ana', 'Password1!'));
    expect(await screen.findByText('Home screen')).toBeInTheDocument();
  });

  it('FE-AUTH-26 returns to the page the visitor originally requested', async () => {
    const user = userEvent.setup();
    auth.signIn.mockResolvedValue(ana);
    renderLogin({ pathname: '/login', state: { from: '/admin/officers' } });

    await user.type(screen.getByLabelText('Username'), 'admin');
    await user.type(screen.getByLabelText('Password'), 'Admin@12345');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByText('Admin screen')).toBeInTheDocument();
  });

  it('FE-AUTH-27 shows the server message for bad credentials', async () => {
    const user = userEvent.setup();
    auth.signIn.mockRejectedValue({
      response: { status: 401, data: { status: 401, message: 'Invalid username or password' } },
    });
    renderLogin();

    await user.type(screen.getByLabelText('Username'), 'ana');
    await user.type(screen.getByLabelText('Password'), 'wrong');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid username or password');
    expect(screen.queryByText('Home screen')).not.toBeInTheDocument();
  });

  it('FE-AUTH-28 disables the button while the request is in flight', async () => {
    const user = userEvent.setup();
    auth.signIn.mockReturnValue(new Promise(() => {}));
    renderLogin();

    await user.type(screen.getByLabelText('Username'), 'ana');
    await user.type(screen.getByLabelText('Password'), 'Password1!');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByRole('button', { name: 'Signing in…' })).toBeDisabled();
  });

  it('FE-AUTH-29 links to registration', async () => {
    const user = userEvent.setup();
    renderLogin();

    await user.click(screen.getByRole('link', { name: 'Create an account' }));

    expect(await screen.findByText('Register screen')).toBeInTheDocument();
  });
});
