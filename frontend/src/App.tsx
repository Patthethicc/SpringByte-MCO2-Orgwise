import { Link, Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './auth/ProtectedRoute';
import { useAuth } from './auth/AuthContext';
import Layout from './components/Layout';
import OfficerManagementPage from './pages/admin/OfficerManagementPage';
import LoginPage from './pages/auth/LoginPage';
import ApprovalQueuePage from './pages/expenses/ApprovalQueuePage';
import MyExpensesPage from './pages/expenses/MyExpensesPage';
import RegisterPage from './pages/auth/RegisterPage';
import TransferHistoryPage from './pages/treasury/TransferHistoryPage';
import TreasuryPage from './pages/treasury/TreasuryPage';
import { ROLE_LABELS } from './types';

/** Landing page shown after sign-in, with shortcuts appropriate to the officer's role. */
function HomePage() {
  const { officer, hasRole } = useAuth();

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold text-gray-900">Welcome, {officer?.fullName ?? 'Officer'}</h1>
        <p className="text-sm text-gray-600">
          Signed in as <span className="font-medium">{officer ? ROLE_LABELS[officer.role] : ''}</span>.
        </p>
      </header>

      <section className="grid gap-4 sm:grid-cols-2">
        {hasRole('ADMIN') && (
          <Link
            to="/admin/officers"
            className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
          >
            <h2 className="font-semibold text-gray-900">Officer Management</h2>
            <p className="mt-1 text-sm text-gray-600">Search officers, change roles and deactivate accounts.</p>
          </Link>
        )}
        {hasRole('FINANCE_HEAD', 'ADMIN') && (
          <Link
            to="/treasury"
            className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
          >
            <h2 className="font-semibold text-gray-900">Treasury</h2>
            <p className="mt-1 text-sm text-gray-600">Review the balance and disburse approved expenses.</p>
          </Link>
        )}
        {hasRole('ASSOCIATE') && (
          <Link
            to="/expenses"
            className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
          >
            <h2 className="font-semibold text-gray-900">My Expenses</h2>
            <p className="mt-1 text-sm text-gray-600">Draft requests, submit them and follow their approval.</p>
          </Link>
        )}
        {hasRole('FINANCE_HEAD', 'OPERATIONS_HEAD', 'PRESIDENT') && (
          <Link
            to="/approvals"
            className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
          >
            <h2 className="font-semibold text-gray-900">Approval Queue</h2>
            <p className="mt-1 text-sm text-gray-600">Approve or reject the requests waiting for you.</p>
          </Link>
        )}
        <Link
          to="/transfers/me"
          className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
        >
          <h2 className="font-semibold text-gray-900">My Transfers</h2>
          <p className="mt-1 text-sm text-gray-600">See the money the treasury has paid out for your expenses.</p>
        </Link>
      </section>
    </div>
  );
}

/** Route table for the SPA. */
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route element={<Layout />}>
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <HomePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/officers"
          element={
            <ProtectedRoute roles={['ADMIN']}>
              <OfficerManagementPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/expenses"
          element={
            <ProtectedRoute roles={['ASSOCIATE']}>
              <MyExpensesPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/approvals"
          element={
            <ProtectedRoute roles={['FINANCE_HEAD', 'OPERATIONS_HEAD', 'PRESIDENT']}>
              <ApprovalQueuePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/treasury"
          element={
            <ProtectedRoute roles={['FINANCE_HEAD', 'ADMIN']}>
              <TreasuryPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/transfers/me"
          element={
            <ProtectedRoute>
              <TransferHistoryPage />
            </ProtectedRoute>
          }
        />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
