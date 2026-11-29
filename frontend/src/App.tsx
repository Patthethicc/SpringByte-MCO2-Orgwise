import { Link, Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './auth/ProtectedRoute';
import { useAuth } from './auth/AuthContext';
import { REPORT_READ_ROLES, TREASURY_READ_ROLES } from './auth/routeRoles';
import Layout from './components/Layout';
import OfficerManagementPage from './pages/admin/OfficerManagementPage';
import LoginPage from './pages/auth/LoginPage';
import ApprovalQueuePage from './pages/expenses/ApprovalQueuePage';
import MyExpensesPage from './pages/expenses/MyExpensesPage';
import RegisterPage from './pages/auth/RegisterPage';
import EventsPage from './pages/events/EventsPage';
import EventFormPage from './pages/events/EventFormPage';
import ReportsDashboardPage from './pages/reports/ReportsDashboardPage';
import TransferHistoryPage from './pages/treasury/TransferHistoryPage';
import TreasuryPage from './pages/treasury/TreasuryPage';
import { ROLE_LABELS } from './types';

/**
 * Greets the signed-in officer and shows shortcuts for their role.
 *
 * @returns The protected home page.
 */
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
        {hasRole(...TREASURY_READ_ROLES) && (
          <Link
            to="/treasury"
            className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
          >
            <h2 className="font-semibold text-gray-900">Treasury</h2>
            <p className="mt-1 text-sm text-gray-600">
              {hasRole('FINANCE_HEAD')
                ? 'Review the balance and disburse approved expenses.'
                : 'Review the balance and transfer ledger.'}
            </p>
          </Link>
        )}
        {hasRole(...REPORT_READ_ROLES) && (
          <Link
            to="/reports"
            className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm hover:border-indigo-300"
          >
            <h2 className="font-semibold text-gray-900">Finance reports</h2>
            <p className="mt-1 text-sm text-gray-600">Review organization totals and spending by event.</p>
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

/**
 * Registers public and protected SPA destinations with their access rules.
 *
 * @returns The application route tree inside the router and auth providers.
 */
export default function App() {
  const { hasRole } = useAuth();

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
        <Route path="/events" element={<ProtectedRoute><EventsPage /></ProtectedRoute>} />
        <Route path="/events/new" element={<ProtectedRoute roles={['PRESIDENT', 'ADMIN']}><EventFormPage /></ProtectedRoute>} />
        <Route path="/events/:id/edit" element={<ProtectedRoute roles={['PRESIDENT', 'ADMIN']}><EventFormPage /></ProtectedRoute>} />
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
            <ProtectedRoute roles={TREASURY_READ_ROLES}>
              <TreasuryPage canDisburse={hasRole('FINANCE_HEAD')} />
            </ProtectedRoute>
          }
        />
        <Route
          path="/reports"
          element={
            <ProtectedRoute roles={REPORT_READ_ROLES}>
              <ReportsDashboardPage />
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
