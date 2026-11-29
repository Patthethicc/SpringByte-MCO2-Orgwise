import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { ROLE_LABELS } from '../types';

const linkClass = ({ isActive }: { isActive: boolean }) =>
  `rounded px-2 py-1 ${isActive ? 'bg-indigo-100 text-indigo-800' : 'text-gray-700 hover:bg-gray-100'}`;

/** Top navigation. Links are filtered by role, but the server enforces every rule. */
export default function NavBar() {
  const { officer, isAuthenticated, hasRole, signOut } = useAuth();
  const navigate = useNavigate();

  const handleSignOut = () => {
    signOut();
    navigate('/login', { replace: true });
  };

  return (
    <header className="border-b border-gray-200 bg-white">
      <nav aria-label="Main" className="mx-auto flex max-w-6xl flex-wrap items-center gap-3 px-4 py-3">
        <Link to="/" className="mr-2 text-lg font-bold text-indigo-700">
          Orgwise
        </Link>
        {isAuthenticated && (
          <>
            <NavLink to="/" end className={linkClass}>
              Home
            </NavLink>
            {hasRole('ADMIN') && (
              <NavLink to="/admin/officers" className={linkClass}>
                Officer Management
              </NavLink>
            )}
            {hasRole('ASSOCIATE') && (
              <NavLink to="/expenses" className={linkClass}>
                My Expenses
              </NavLink>
            )}
            {hasRole('FINANCE_HEAD', 'OPERATIONS_HEAD', 'PRESIDENT') && (
              <NavLink to="/approvals" className={linkClass}>
                Approval Queue
              </NavLink>
            )}
            {hasRole('FINANCE_HEAD', 'ADMIN') && (
              <NavLink to="/treasury" className={linkClass}>
                Treasury
              </NavLink>
            )}
            <NavLink to="/transfers/me" className={linkClass}>
              My Transfers
            </NavLink>
            <span className="ml-auto text-sm text-gray-600">
              {officer?.fullName} ({officer ? ROLE_LABELS[officer.role] : ''})
            </span>
            <button
              type="button"
              onClick={handleSignOut}
              className="rounded border border-gray-300 px-3 py-1 text-sm hover:bg-gray-100"
            >
              Sign out
            </button>
          </>
        )}
        {!isAuthenticated && (
          <div className="ml-auto flex gap-2 text-sm">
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
