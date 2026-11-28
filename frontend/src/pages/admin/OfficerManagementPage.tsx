import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { describeApiError } from '../../api/client';
import {
  changeOfficerRole,
  listOfficers,
  setOfficerActive,
  type OfficerQuery,
} from '../../api/officerApi';
import { ROLE_LABELS, ROLES, type Officer, type Role } from '../../types';

const PAGE_SIZE = 10;

type StatusFilter = 'all' | 'active' | 'inactive';

type Feedback = { kind: 'success' | 'error'; message: string };

function statusToActive(status: StatusFilter): boolean | null {
  if (status === 'active') {
    return true;
  }
  if (status === 'inactive') {
    return false;
  }
  return null;
}

/**
 * Admin officer directory: search/filter, change a role, and deactivate or reactivate an account.
 *
 * The server is the authority on the safety rules (you cannot demote or deactivate yourself, and
 * at least one active admin must remain); a rejection is shown verbatim in the feedback banner.
 */
export default function OfficerManagementPage() {
  const queryClient = useQueryClient();
  const [searchInput, setSearchInput] = useState('');
  const [roleFilter, setRoleFilter] = useState<Role | ''>('');
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('all');
  const [applied, setApplied] = useState<OfficerQuery>({ page: 0, size: PAGE_SIZE });
  const [pendingDeactivate, setPendingDeactivate] = useState<Officer | null>(null);
  const [feedback, setFeedback] = useState<Feedback | null>(null);

  const officers = useQuery({
    queryKey: ['officers', applied],
    queryFn: () => listOfficers(applied),
  });

  const roleMutation = useMutation({
    mutationFn: ({ id, role }: { id: number; role: Role }) => changeOfficerRole(id, role),
    onSuccess: (updated) => {
      setFeedback({
        kind: 'success',
        message: `${updated.username} is now ${ROLE_LABELS[updated.role]}.`,
      });
      void queryClient.invalidateQueries({ queryKey: ['officers'] });
    },
    onError: (error) => {
      setFeedback({ kind: 'error', message: describeApiError(error, 'Could not change the role.').message });
    },
  });

  const statusMutation = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => setOfficerActive(id, active),
    onSuccess: (updated) => {
      setFeedback({
        kind: 'success',
        message: updated.active
          ? `${updated.username} was reactivated.`
          : `${updated.username} was deactivated.`,
      });
      setPendingDeactivate(null);
      void queryClient.invalidateQueries({ queryKey: ['officers'] });
    },
    onError: (error) => {
      setFeedback({ kind: 'error', message: describeApiError(error, 'Could not update the account.').message });
      setPendingDeactivate(null);
    },
  });

  const currentPage = applied.page ?? 0;
  const busy = roleMutation.isPending || statusMutation.isPending;

  const applyFilters = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFeedback(null);
    setApplied({
      search: searchInput,
      role: roleFilter,
      active: statusToActive(statusFilter),
      page: 0,
      size: PAGE_SIZE,
    });
  };

  const changePage = (page: number) => {
    setApplied((previous) => ({ ...previous, page }));
  };

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold text-gray-900">Officer Management</h1>
        <p className="text-sm text-gray-600">
          Search the directory, change roles, and deactivate accounts that should no longer sign in.
        </p>
      </header>

      {feedback && (
        <div
          role={feedback.kind === 'error' ? 'alert' : 'status'}
          className={
            feedback.kind === 'error'
              ? 'rounded-md border border-red-300 bg-red-50 p-3 text-sm text-red-800'
              : 'rounded-md border border-green-300 bg-green-50 p-3 text-sm text-green-800'
          }
        >
          {feedback.message}
        </div>
      )}

      <form
        onSubmit={applyFilters}
        aria-label="Officer filters"
        className="flex flex-wrap items-end gap-3 rounded-lg border border-gray-200 bg-white p-4 shadow-sm"
      >
        <div>
          <label htmlFor="officer-search" className="block text-sm font-medium text-gray-700">
            Search officers
          </label>
          <input
            id="officer-search"
            type="search"
            value={searchInput}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Username, name or email"
            className="mt-1 rounded border border-gray-300 px-3 py-2"
          />
        </div>

        <div>
          <label htmlFor="officer-role" className="block text-sm font-medium text-gray-700">
            Filter by role
          </label>
          <select
            id="officer-role"
            value={roleFilter}
            onChange={(event) => setRoleFilter(event.target.value as Role | '')}
            className="mt-1 rounded border border-gray-300 px-3 py-2"
          >
            <option value="">All roles</option>
            {ROLES.map((role) => (
              <option key={role} value={role}>
                {ROLE_LABELS[role]}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="officer-status" className="block text-sm font-medium text-gray-700">
            Filter by status
          </label>
          <select
            id="officer-status"
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value as StatusFilter)}
            className="mt-1 rounded border border-gray-300 px-3 py-2"
          >
            <option value="all">All statuses</option>
            <option value="active">Active</option>
            <option value="inactive">Inactive</option>
          </select>
        </div>

        <button
          type="submit"
          className="rounded bg-indigo-600 px-4 py-2 font-medium text-white hover:bg-indigo-700"
        >
          Apply filters
        </button>
      </form>

      <section aria-labelledby="officers-heading" className="rounded-lg border border-gray-200 bg-white p-5 shadow-sm">
        <h2 id="officers-heading" className="mb-3 text-lg font-semibold text-gray-900">
          Officers
        </h2>

        {officers.isPending && <p className="text-gray-500">Loading officers…</p>}

        {officers.isError && (
          <p role="alert" className="text-red-700">
            {describeApiError(officers.error, 'Could not load officers.').message}
          </p>
        )}

        {officers.data && officers.data.content.length === 0 && (
          <p className="text-gray-500">No officers match these filters.</p>
        )}

        {officers.data && officers.data.content.length > 0 && (
          <>
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-gray-200 text-sm">
                <thead className="bg-gray-50 text-left text-xs uppercase text-gray-500">
                  <tr>
                    <th scope="col" className="px-3 py-2">Officer</th>
                    <th scope="col" className="px-3 py-2">Email</th>
                    <th scope="col" className="px-3 py-2">Role</th>
                    <th scope="col" className="px-3 py-2">Status</th>
                    <th scope="col" className="px-3 py-2">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {officers.data.content.map((officer) => (
                    <tr key={officer.id}>
                      <td className="px-3 py-2">
                        <span className="font-medium">{officer.fullName}</span>
                        <span className="block text-xs text-gray-500">@{officer.username}</span>
                      </td>
                      <td className="px-3 py-2">{officer.email}</td>
                      <td className="px-3 py-2">
                        <select
                          aria-label={`Role for ${officer.username}`}
                          value={officer.role}
                          disabled={busy}
                          onChange={(event) =>
                            roleMutation.mutate({ id: officer.id, role: event.target.value as Role })
                          }
                          className="rounded border border-gray-300 px-2 py-1"
                        >
                          {ROLES.map((role) => (
                            <option key={role} value={role}>
                              {ROLE_LABELS[role]}
                            </option>
                          ))}
                        </select>
                      </td>
                      <td className="px-3 py-2">
                        <span
                          className={
                            officer.active
                              ? 'rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-800'
                              : 'rounded-full bg-gray-200 px-2 py-0.5 text-xs font-medium text-gray-700'
                          }
                        >
                          {officer.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td className="px-3 py-2">
                        {officer.active ? (
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => {
                              setFeedback(null);
                              setPendingDeactivate(officer);
                            }}
                            className="rounded border border-red-300 px-3 py-1 text-red-700 hover:bg-red-50 disabled:opacity-50"
                          >
                            Deactivate
                          </button>
                        ) : (
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => statusMutation.mutate({ id: officer.id, active: true })}
                            className="rounded border border-green-300 px-3 py-1 text-green-800 hover:bg-green-50 disabled:opacity-50"
                          >
                            Reactivate
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {officers.data.totalPages > 1 && (
              <nav aria-label="Pagination" className="mt-3 flex items-center justify-between text-sm">
                <button
                  type="button"
                  className="rounded border px-3 py-1 disabled:opacity-40"
                  disabled={currentPage <= 0}
                  onClick={() => changePage(currentPage - 1)}
                >
                  Previous
                </button>
                <span>
                  Page {currentPage + 1} of {officers.data.totalPages}
                </span>
                <button
                  type="button"
                  className="rounded border px-3 py-1 disabled:opacity-40"
                  disabled={currentPage >= officers.data.totalPages - 1}
                  onClick={() => changePage(currentPage + 1)}
                >
                  Next
                </button>
              </nav>
            )}
          </>
        )}
      </section>

      {pendingDeactivate && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="deactivate-heading"
          className="rounded-lg border border-red-300 bg-red-50 p-4"
        >
          <h3 id="deactivate-heading" className="font-semibold text-red-900">
            Deactivate {pendingDeactivate.fullName}?
          </h3>
          <p className="text-sm text-red-900">
            @{pendingDeactivate.username} will no longer be able to sign in. The account is kept so
            its history remains auditable, and an administrator can reactivate it later.
          </p>
          <div className="mt-3 flex gap-2">
            <button
              type="button"
              disabled={statusMutation.isPending}
              onClick={() => statusMutation.mutate({ id: pendingDeactivate.id, active: false })}
              className="rounded bg-red-700 px-3 py-1 text-white hover:bg-red-800 disabled:bg-gray-300"
            >
              {statusMutation.isPending ? 'Deactivating…' : 'Confirm deactivate'}
            </button>
            <button
              type="button"
              disabled={statusMutation.isPending}
              onClick={() => setPendingDeactivate(null)}
              className="rounded border border-gray-300 bg-white px-3 py-1"
            >
              Cancel
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
