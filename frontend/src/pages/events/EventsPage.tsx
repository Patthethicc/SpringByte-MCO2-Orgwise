import { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { deleteEvent, describeEventError, formatBudget, getEvents } from '../../api/eventApi';

/** Paginated event overview. The server remains the authority for role permissions. */
export default function EventsPage() {
  const [page, setPage] = useState(0);
  const [notice, setNotice] = useState('');
  const location = useLocation();
  const qc = useQueryClient();

  const events = useQuery({
    queryKey: ['events', page],
    queryFn: () => getEvents(page, 10),
  });

  const remove = useMutation({
    mutationFn: deleteEvent,
    onSuccess: () => {
      setNotice('Event deleted.');
      void qc.invalidateQueries({ queryKey: ['events'] });
    },
  });

  const onDelete = (id: number, name: string) => {
    if (window.confirm(`Delete “${name}”? This cannot be undone.`)) {
      remove.mutate(id);
    }
  };

  return (
    <main className="space-y-6">
      <header className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">Events</h1>
          <p className="text-sm text-gray-600">Events and their planned spending caps.</p>
        </div>
        <Link className="rounded bg-blue-700 px-4 py-2 text-white" to="/events/new">
          Create event
        </Link>
      </header>

      {!!(location.state as { notice?: string } | null)?.notice && (
        <p role="status" className="rounded bg-green-50 p-3 text-green-800">
          {(location.state as { notice: string }).notice}
        </p>
      )}

      {notice && (
        <p role="status" className="rounded bg-green-50 p-3 text-green-800">
          {notice}
        </p>
      )}

      <section className="rounded-lg border bg-white p-5">
        {events.isPending && <p>Loading events…</p>}
        {events.isError && (
          <p role="alert">
            Could not load events. {describeEventError(events.error).message}
          </p>
        )}
        {remove.isError && (
          <p role="alert">
            Could not delete event. {describeEventError(remove.error).message}
          </p>
        )}

        {events.data && events.data.content.length === 0 && (
          <p>No events have been created yet.</p>
        )}

        {!!events.data?.content.length && (
          <>
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y text-sm">
                <thead>
                  <tr className="text-left">
                    <th className="px-3 py-2">Event</th>
                    <th className="px-3 py-2">Date</th>
                    <th className="px-3 py-2">Location</th>
                    <th className="px-3 py-2 text-right">Planned budget</th>
                    <th className="px-3 py-2">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {events.data.content.map((e) => (
                    <tr key={e.id}>
                      <td className="px-3 py-2">
                        <strong>{e.name}</strong>
                        {e.description && (
                          <span className="block text-gray-500">{e.description}</span>
                        )}
                      </td>
                      <td className="px-3 py-2">{e.eventDate}</td>
                      <td className="px-3 py-2">{e.location}</td>
                      <td className="px-3 py-2 text-right">
                        {formatBudget(e.plannedBudget)}
                      </td>
                      <td className="space-x-3 px-3 py-2">
                        <Link to={`/events/${e.id}/edit`}>Edit</Link>
                        <button
                          className="text-red-700"
                          disabled={remove.isPending}
                          onClick={() => onDelete(e.id, e.name)}
                        >
                          Delete
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <nav aria-label="Event pages" className="flex items-center justify-between pt-4">
              <span>
                Page {events.data.page + 1} of {Math.max(events.data.totalPages, 1)} ·{' '}
                {events.data.totalElements} events
              </span>
              <div className="space-x-2">
                <button disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                  Previous
                </button>
                <button
                  disabled={page + 1 >= events.data.totalPages}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </button>
              </div>
            </nav>
          </>
        )}
      </section>
    </main>
  );
}