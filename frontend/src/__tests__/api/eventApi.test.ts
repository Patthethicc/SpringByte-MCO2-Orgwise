import { beforeEach, describe, expect, it, vi } from 'vitest';
import apiClient from '../../api/client';
import {
  createEvent,
  deleteEvent,
  describeEventError,
  getEvents,
} from '../../api/eventApi';

vi.mock('../../api/client', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn(),
  },
}));

const client = vi.mocked(apiClient, true);

const envelope = <T,>(data: T) => ({
  data: {
    success: true,
    message: 'ok',
    data,
    timestamp: '',
  },
});

beforeEach(() => {
  vi.resetAllMocks();
});

describe('eventApi', () => {
  it('fetches paginated event rows', async () => {
    client.get.mockResolvedValue(
      envelope({
        content: [],
        page: 2,
        size: 5,
        totalElements: 0,
        totalPages: 0,
      }),
    );

    await getEvents(2, 5);

    expect(client.get).toHaveBeenCalledWith('/events', {
      params: { page: 2, size: 5 },
    });
  });

  it('creates an event using the shared client', async () => {
    const body = {
      name: 'Gala',
      description: '',
      location: 'Hall',
      eventDate: '2026-12-01',
      plannedBudget: 100,
    };
    client.post.mockResolvedValue(envelope({ ...body, id: 7 }));

    await expect(createEvent(body)).resolves.toMatchObject({ id: 7 });
  });

  it('deletes by event id', async () => {
    client.delete.mockResolvedValue({});

    await deleteEvent(7);

    expect(client.delete).toHaveBeenCalledWith('/events/7');
  });

  it('explains downstream 503 errors', () => {
    expect(
      describeEventError({
        response: { status: 503, data: { message: 'down' } },
      }),
    ).toEqual({
      status: 503,
      message: 'down',
    });
  });
});