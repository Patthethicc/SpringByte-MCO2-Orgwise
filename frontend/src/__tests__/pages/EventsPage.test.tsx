import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import EventsPage from '../../pages/events/EventsPage';
import * as api from '../../api/eventApi';

vi.mock('../../api/eventApi', async () => {
  const actual = await vi.importActual<typeof import('../../api/eventApi')>(
    '../../api/eventApi',
  );
  return {
    ...actual,
    getEvents: vi.fn(),
    deleteEvent: vi.fn(),
  };
});

afterEach(cleanup);

function renderPage() {
  const q = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={q}>
      <MemoryRouter>
        <EventsPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('EventsPage', () => {
  it('shows the event and planned budget', async () => {
    vi.mocked(api.getEvents).mockResolvedValue({
      content: [
        {
          id: 2,
          name: 'Gala',
          description: null,
          location: 'Hall',
          eventDate: '2026-12-01',
          plannedBudget: 1250,
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
    });

    renderPage();

    expect(await screen.findByText('Gala')).toBeTruthy();
    expect(screen.getByText('₱1,250.00')).toBeTruthy();
  });

  it('shows an empty state', async () => {
    vi.mocked(api.getEvents).mockResolvedValue({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
    });

    renderPage();

    expect(await screen.findByText(/No events have been created/)).toBeTruthy();
  });
});