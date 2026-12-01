import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { describeApiError } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import AuthShell from '../../components/AuthShell';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const USERNAME_PATTERN = /^[a-zA-Z0-9._-]+$/;
const MIN_PASSWORD_LENGTH = 8;

type FieldErrors = Partial<Record<'username' | 'fullName' | 'email' | 'password' | 'confirmPassword', string>>;

/**
 * Public registration. New accounts always start as ASSOCIATE; an administrator changes the
 * role afterwards on the Officer Management page.
 */
export default function RegisterPage() {
  const { signUp } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const validate = (): FieldErrors => {
    const errors: FieldErrors = {};
    if (username.trim().length < 3) {
      errors.username = 'Username must be at least 3 characters.';
    } else if (!USERNAME_PATTERN.test(username.trim())) {
      errors.username = 'Use only letters, numbers, dots, underscores or hyphens.';
    }
    if (!fullName.trim()) {
      errors.fullName = 'Full name is required.';
    }
    if (!EMAIL_PATTERN.test(email.trim())) {
      errors.email = 'Enter a valid email address.';
    }
    if (password.length < MIN_PASSWORD_LENGTH) {
      errors.password = `Password must be at least ${MIN_PASSWORD_LENGTH} characters.`;
    }
    if (confirmPassword !== password) {
      errors.confirmPassword = 'Passwords do not match.';
    }
    return errors;
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);
    const errors = validate();
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }
    setSubmitting(true);
    try {
      await signUp({
        username: username.trim(),
        password,
        fullName: fullName.trim(),
        email: email.trim(),
      });
      navigate('/', { replace: true });
    } catch (caught) {
      setFormError(describeApiError(caught, 'Could not create the account.').message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthShell>
      <div className="rounded-2xl border border-gray-200 bg-white p-8 shadow-[0_18px_40px_rgba(71,60,51,0.10)]">
        <h1 className="text-3xl font-bold tracking-tight text-gray-900">Create an account</h1>
        <p className="mt-1 text-sm text-gray-600">
          New accounts start with the Associate role. An administrator can change it later.
        </p>

        {formError && (
          <div role="alert" className="mt-4 rounded-md border border-red-300 bg-red-50 p-3 text-sm text-red-800">
            {formError}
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
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              aria-invalid={Boolean(fieldErrors.username)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
            {fieldErrors.username && <p className="mt-1 text-sm text-red-700">{fieldErrors.username}</p>}
          </div>

          <div>
            <label htmlFor="fullName" className="block text-sm font-medium text-gray-700">
              Full name
            </label>
            <input
              id="fullName"
              name="fullName"
              type="text"
              autoComplete="name"
              value={fullName}
              onChange={(event) => setFullName(event.target.value)}
              aria-invalid={Boolean(fieldErrors.fullName)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
            {fieldErrors.fullName && <p className="mt-1 text-sm text-red-700">{fieldErrors.fullName}</p>}
          </div>

          <div>
            <label htmlFor="email" className="block text-sm font-medium text-gray-700">
              Email
            </label>
            <input
              id="email"
              name="email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              aria-invalid={Boolean(fieldErrors.email)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
            {fieldErrors.email && <p className="mt-1 text-sm text-red-700">{fieldErrors.email}</p>}
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700">
              Password
            </label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete="new-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              aria-invalid={Boolean(fieldErrors.password)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
            {fieldErrors.password && <p className="mt-1 text-sm text-red-700">{fieldErrors.password}</p>}
          </div>

          <div>
            <label htmlFor="confirmPassword" className="block text-sm font-medium text-gray-700">
              Confirm password
            </label>
            <input
              id="confirmPassword"
              name="confirmPassword"
              type="password"
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(event) => setConfirmPassword(event.target.value)}
              aria-invalid={Boolean(fieldErrors.confirmPassword)}
              className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 focus:border-brand-green focus:outline-none focus:ring-2 focus:ring-brand-green/40"
            />
            {fieldErrors.confirmPassword && (
              <p className="mt-1 text-sm text-red-700">{fieldErrors.confirmPassword}</p>
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="btn-primary w-full"
          >
            {submitting ? 'Creating account…' : 'Create account'}
          </button>
        </form>

        <p className="mt-4 text-sm text-gray-600">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-indigo-700 hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </AuthShell>
  );
}
