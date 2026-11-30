/**
 * Route guard: sends anonymous visitors to /login and blocks roles that are not allowed.
 *
 * @module auth/ProtectedRoute
 */
import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext';
import type { Role } from '../types';

/** Props for {@link ProtectedRoute}. */
export interface ProtectedRouteProps {
  /** Roles allowed to view the page; omit to allow every signed-in officer. */
  roles?: readonly Role[];
  children: ReactNode;
}

/**
 * Wraps a page that requires a session.
 *
 * @param props.roles allowed roles
 * @param props.children the protected page
 */
export default function ProtectedRoute({ roles, children }: ProtectedRouteProps) {
  const { isAuthenticated, isReady, officer } = useAuth();
  const location = useLocation();

  if (!isReady) {
    return <p className="p-6 text-gray-600">Checking your session…</p>;
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search + location.hash }} />;
  }

  if (roles && roles.length > 0 && (!officer || !roles.includes(officer.role))) {
    return (
      <div role="alert" className="rounded-lg border border-amber-300 bg-amber-50 p-6 text-amber-900">
        <h1 className="text-lg font-semibold">Access denied</h1>
        <p className="mt-1 text-sm">Your role does not allow you to view this page.</p>
      </div>
    );
  }

  return <>{children}</>;
}
