import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  createEvent,
  describeEventError,
  getEvent,
  updateEvent,
  type EventInput,
} from '../../api/eventApi';

/** President's create/edit form with local validation and downstream business error feedback. */
export default function EventFormPage() {
  const { id } = useParams();
  const eventId = id ? Number(id) : null;
  const edit = eventId !== null;
  const navigate = useNavigate();
  const qc = useQueryClient();

  const event = useQuery({
    queryKey: ['events', 'detail', eventId],
    queryFn: () => getEvent(eventId!),
    enabled: edit,
  });

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [location, setLocation] = useState('');
  const [eventDate, setEventDate] = useState('');
  const [budget, setBudget] = useState('');
  const [validation, setValidation] = useState('');

  useEffect(() => {
    if (event.data) {
      setName(event.data.name);
      setDescription(event.data.description ?? '');
      setLocation(event.data.location);
      setEventDate(event.data.eventDate);
      setBudget(String(event.data.plannedBudget));
    }
  }, [event.data]);

  const save = useMutation({
    mutationFn: (body: EventInput) =>
      edit ? updateEvent(eventId!, body) : createEvent(body),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['events'] });
      navigate('/events', {
        state: { notice: edit ? 'Event updated.' : 'Event created.' },
      });
    },
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const amount = Number(budget);

    if (!name.trim() || !location.trim() || !eventDate) {
      setValidation('Enter an event name, location, and date.');
      return;
    }

    if (!Number.isFinite(amount) || amount <= 0) {
      setValidation('Planned budget must be a positive amount.');
      return;
    }

    setValidation('');
    save.mutate({
      name: name.trim(),
      description: description.trim(),
      location: location.trim(),
      eventDate,
      plannedBudget: amount,
    });
  };

  const failure = save.isError ? describeEventError(save.error) : null;

  return (
    <main className="mx-auto max-w-2xl space-y-5">
      <header>
        <h1 className="text-2xl font-bold">
          {edit ? 'Edit event' : 'Create event'}
        </h1>
        <p className="text-sm text-gray-600">
          Set a planned budget that acts as the event’s spending cap.
        </p>
      </header>

      {event.isPending && <p>Loading event…</p>}
      {event.isError && (
        <p role="alert">
          Could not load event. {describeEventError(event.error).message}
        </p>
      )}

      <form
        noValidate
        className="space-y-4 rounded-lg border bg-white p-6"
        onSubmit={submit}
        noValidate
      >
        <label className="block">
          Event name
          <input
            className="mt-1 w-full rounded border p-2"
            maxLength={120}
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
        </label>

        <label className="block">
          Description
          <textarea
            className="mt-1 w-full rounded border p-2"
            maxLength={2000}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </label>

        <label className="block">
          Location
          <input
            className="mt-1 w-full rounded border p-2"
            maxLength={180}
            value={location}
            onChange={(e) => setLocation(e.target.value)}
            required
          />
        </label>

        <label className="block">
          Event date
          <input
            className="mt-1 w-full rounded border p-2"
            type="date"
            value={eventDate}
            onChange={(e) => setEventDate(e.target.value)}
            required
          />
        </label>

        <label className="block">
          Planned budget (PHP)
          <input
            className="mt-1 w-full rounded border p-2"
            type="number"
            min="0.01"
            step="0.01"
            value={budget}
            onChange={(e) => setBudget(e.target.value)}
            required
          />
        </label>

        {validation && (
          <p role="alert" className="text-red-700">
            {validation}
          </p>
        )}

        {failure && (
          <div
            role="alert"
            className="rounded border border-red-300 bg-red-50 p-3 text-red-800"
          >
            <strong>
              {failure.status === 503
                ? 'Expense service unavailable'
                : failure.status === 409
                  ? 'Budget or event rule prevents this change'
                  : 'Could not save event'}
            </strong>
            <p>{failure.message}</p>
            {failure.status === 503 && (
              <p>
                The event was not changed. Try again when expense checks are
                available.
              </p>
            )}
          </div>
        )}

        <div className="flex gap-3">
          <button
            className="rounded bg-blue-700 px-4 py-2 text-white disabled:opacity-50"
            disabled={save.isPending || event.isPending}
          >
            {save.isPending ? 'Saving…' : edit ? 'Save changes' : 'Create event'}
          </button>
          <Link className="rounded border px-4 py-2" to="/events">
            Cancel
          </Link>
        </div>
      </form>
    </main>
  );
}