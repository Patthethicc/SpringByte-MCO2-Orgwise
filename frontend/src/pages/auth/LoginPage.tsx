import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { describeApiError } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import AuthShell from '../../components/AuthShell';

interface LoginLocationState {
  from?: string;
}

/** Login page: username + password, then back to the page the visitor originally wanted. */
export default function LoginPage() {
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const from = (location.state as LoginLocationState | null)?.from ?? '/';

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await signIn(username.trim(), password);
      navigate(from, { replace: true });
    } catch (caught) {
      setError(describeApiError(caught, 'Could not sign in.').message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthShell>
      <div className="rounded-2xl border border-gray-200 bg-white p-8 shadow-[0_18px_40px_rgba(71,60,51,0.10)]">
        <h1 className="text-3xl font-bold tracking-tight text-gray-900">Sign in</h1>
        <p className="mt-1 text-sm text-gray-600">Welcome back. Use your Orgwise officer account.</p>

        {error && (
          <div role="alert" className="mt-4 rounded-md border border-red-300 bg-red-50 p-3 text-sm text-red-800">
            {error}
          </div>
        )}

        <form className="mt-6 space-y-4" onSubmit={handleSubmit} noValidate>
          <div>
            <label htmlFor="username" className="block text-sm font-medium text-gray-700">
              Username
            </label>
            <input
              id="username"
              name="username"
              type="text"
              autoComplete="username"
              required
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700">
              Password
            </label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="btn-primary w-full"
          >
            {submitting ? 'Signing in…' : 'Sign in'}
          </button>
        </form>

        <p className="mt-4 text-sm text-gray-600">
          New to Orgwise?{' '}
          <Link to="/register" className="font-medium text-indigo-700 hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </AuthShell>
  );
}
