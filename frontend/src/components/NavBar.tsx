import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { REPORT_READ_ROLES, TREASURY_READ_ROLES } from '../auth/routeRoles';
import { ROLE_LABELS } from '../types';

const focusClass =
  'focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-700';

/**
 * Gives the current route a persistent highlight and keeps keyboard focus visible.
 *
 * @param state.isActive whether React Router matched the destination
 * @returns Tailwind classes for a navigation link.
 */
function linkClass({ isActive }: { isActive: boolean }): string {
  return `inline-flex min-h-11 items-center rounded-md px-3 text-sm font-medium motion-safe:transition-colors ${focusClass} ${
    isActive ? 'bg-indigo-50 text-indigo-800' : 'text-gray-700 hover:bg-gray-100'
  }`;
}

/**
 * Shows the destinations allowed for a ready session and provides sign out.
 *
 * @returns The shared header with role-scoped links and the session controls.
 */
export default function NavBar() {
  const { officer, isAuthenticated, isReady, hasRole, signOut } = useAuth();
  const navigate = useNavigate();

  /** Clears the session and replaces the current route with the login page. */
  const handleSignOut = () => {
    signOut();
    navigate('/login', { replace: true });
  };

  return (
    <header className="border-b border-gray-200 bg-white">
      <nav
        aria-label="Main"
        className="mx-auto grid max-w-6xl grid-cols-1 gap-x-5 gap-y-1 px-4 py-2 sm:px-6 lg:flex lg:items-center lg:justify-between"
      >
        <div className="flex min-w-0 items-center justify-between gap-3">
          <Link
            to="/"
            className={`inline-flex min-h-11 shrink-0 items-center rounded-sm text-xl font-bold tracking-tight text-indigo-950 ${focusClass}`}
          >
            Orgwise
          </Link>
        </div>
        {isReady && isAuthenticated && officer && (
          <>
            <div className="flex flex-wrap items-center gap-x-2 gap-y-1 lg:mr-auto">
              <NavLink to="/" end className={linkClass}>
                Home
              </NavLink>
              {hasRole('ADMIN') && (
                <NavLink to="/admin/officers" className={linkClass}>
                  Officer Management
                </NavLink>
              )}
              <NavLink to="/events" className={linkClass}>Events</NavLink>
              {hasRole('ASSOCIATE') && (
                <NavLink to="/expenses" className={linkClass}>My Expenses</NavLink>
              )}
              {hasRole('FINANCE_HEAD', 'OPERATIONS_HEAD', 'PRESIDENT') && (
                <NavLink to="/approvals" className={linkClass}>Approval Queue</NavLink>
              )}
              {hasRole(...TREASURY_READ_ROLES) && (
                <NavLink to="/treasury" className={linkClass}>
                  Treasury
                </NavLink>
              )}
              {hasRole(...REPORT_READ_ROLES) && (
                <NavLink to="/reports" className={linkClass}>
                  Finance reports
                </NavLink>
              )}
              <NavLink to="/transfers/me" className={linkClass}>
                My Transfers
              </NavLink>
            </div>
            <div className="flex min-w-0 items-center justify-between gap-3 border-t border-gray-100 pt-1 lg:border-t-0 lg:pt-0">
              <div className="min-w-0 break-words text-sm leading-snug">
                <p className="font-medium text-gray-900">{officer.fullName}</p>
                <p className="text-gray-600">{ROLE_LABELS[officer.role]}</p>
              </div>
              <button
                type="button"
                onClick={handleSignOut}
                className={`min-h-11 shrink-0 rounded-md border border-gray-300 px-3 text-sm font-medium text-gray-700 hover:bg-gray-100 motion-safe:transition-colors ${focusClass}`}
              >
                Sign out
              </button>
            </div>
          </>
        )}
        {isReady && !isAuthenticated && (
          <div className="flex gap-2 text-sm">
            <NavLink to="/login" className={linkClass}>
              Sign in
            </NavLink>
            <NavLink to="/register" className={linkClass}>
              Register
            </NavLink>
          </div>
        )}
      </nav>
    </header>
  );
}
