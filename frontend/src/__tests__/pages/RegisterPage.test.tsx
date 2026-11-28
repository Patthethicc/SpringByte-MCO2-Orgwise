import '@testing-library/jest-dom/vitest';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import RegisterPage from '../../pages/auth/RegisterPage';
import type { Officer } from '../../types';

const auth = vi.hoisted(() => ({ signUp: vi.fn() }));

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

function renderRegister() {
  return render(
    <MemoryRouter initialEntries={['/register']}>
      <Routes>
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/" element={<div>Home screen</div>} />
        <Route path="/login" element={<div>Login screen</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

async function fillValidForm(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByLabelText('Username'), 'ana.reyes');
  await user.type(screen.getByLabelText('Full name'), 'Ana Reyes');
  await user.type(screen.getByLabelText('Email'), 'ana@example.com');
  await user.type(screen.getByLabelText('Password'), 'Password1!');
  await user.type(screen.getByLabelText('Confirm password'), 'Password1!');
}

beforeEach(() => {
  vi.resetAllMocks();
});

afterEach(cleanup);

describe('RegisterPage', () => {
  it('FE-AUTH-30 explains that public registration creates an associate', () => {
    renderRegister();

    expect(screen.getByRole('heading', { name: 'Create an account' })).toBeInTheDocument();
    expect(screen.getByText(/New accounts start with the Associate role/i)).toBeInTheDocument();
  });

  it('FE-AUTH-31 rejects an empty form without calling the API', async () => {
    const user = userEvent.setup();
    renderRegister();

    await user.click(screen.getByRole('button', { name: 'Create account' }));

    expect(screen.getByText('Username must be at least 3 characters.')).toBeInTheDocument();
    expect(screen.getByText('Full name is required.')).toBeInTheDocument();
    expect(screen.getByText('Enter a valid email address.')).toBeInTheDocument();
    expect(screen.getByText('Password must be at least 8 characters.')).toBeInTheDocument();
    expect(auth.signUp).not.toHaveBeenCalled();
  });

  it('FE-AUTH-32 rejects a malformed username, email and mismatched passwords', async () => {
    const user = userEvent.setup();
    renderRegister();

    await user.type(screen.getByLabelText('Username'), 'ana reyes!');
    await user.type(screen.getByLabelText('Full name'), 'Ana Reyes');
    await user.type(screen.getByLabelText('Email'), 'not-an-email');
    await user.type(screen.getByLabelText('Password'), 'Password1!');
    await user.type(screen.getByLabelText('Confirm password'), 'Password2!');
    await user.click(screen.getByRole('button', { name: 'Create account' }));

    expect(screen.getByText('Use only letters, numbers, dots, underscores or hyphens.')).toBeInTheDocument();
    expect(screen.getByText('Enter a valid email address.')).toBeInTheDocument();
    expect(screen.getByText('Passwords do not match.')).toBeInTheDocument();
    expect(auth.signUp).not.toHaveBeenCalled();
  });

  it('FE-AUTH-33 registers with trimmed values and goes home', async () => {
    const user = userEvent.setup();
    auth.signUp.mockResolvedValue(ana);
    renderRegister();

    await user.type(screen.getByLabelText('Username'), '  ana.reyes  ');
    await user.type(screen.getByLabelText('Full name'), '  Ana Reyes  ');
    await user.type(screen.getByLabelText('Email'), '  ana@example.com  ');
    await user.type(screen.getByLabelText('Password'), 'Password1!');
    await user.type(screen.getByLabelText('Confirm password'), 'Password1!');
    await user.click(screen.getByRole('button', { name: 'Create account' }));

    await waitFor(() =>
      expect(auth.signUp).toHaveBeenCalledWith({
        username: 'ana.reyes',
        password: 'Password1!',
        fullName: 'Ana Reyes',
        email: 'ana@example.com',
      }),
    );
    expect(await screen.findByText('Home screen')).toBeInTheDocument();
  });

  it('FE-AUTH-34 shows a server conflict such as a taken username', async () => {
    const user = userEvent.setup();
    auth.signUp.mockRejectedValue({
      response: { status: 409, data: { status: 409, message: "Username 'ana.reyes' is already taken" } },
    });
    renderRegister();
    await fillValidForm(user);

    await user.click(screen.getByRole('button', { name: 'Create account' }));

    expect(await screen.findByRole('alert')).toHaveTextContent("Username 'ana.reyes' is already taken");
  });

  it('FE-AUTH-35 disables the button while submitting', async () => {
    const user = userEvent.setup();
    auth.signUp.mockReturnValue(new Promise(() => {}));
    renderRegister();
    await fillValidForm(user);

    await user.click(screen.getByRole('button', { name: 'Create account' }));

    expect(await screen.findByRole('button', { name: 'Creating account…' })).toBeDisabled();
  });

  it('FE-AUTH-36 links back to sign in', async () => {
    const user = userEvent.setup();
    renderRegister();

    await user.click(screen.getByRole('link', { name: 'Sign in' }));

    expect(await screen.findByText('Login screen')).toBeInTheDocument();
  });
});
