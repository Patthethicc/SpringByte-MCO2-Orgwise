import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import EventFormPage from '../../pages/events/EventFormPage';
import * as api from '../../api/eventApi';

vi.mock('../../api/eventApi', async () => {
  const actual = await vi.importActual<typeof import('../../api/eventApi')>(
    '../../api/eventApi'
  );
  return {
    ...actual,
    createEvent: vi.fn(),
    updateEvent: vi.fn(),
    getEvent: vi.fn(),
  };
});

afterEach(cleanup);

function renderForm() {
  const q = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
    },
  });

  return render(
    <QueryClientProvider client={q}>
      <MemoryRouter initialEntries={['/events/new']}>
        <Routes>
          <Route path="/events/new" element={<EventFormPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>
  );
}

describe('EventFormPage', () => {
  it('shows required-field validation', () => {
    renderForm();
    fireEvent.click(screen.getByRole('button', { name: 'Create event' }));
    expect(screen.getByRole('alert').textContent).toContain('Enter an event name');
  });

  it('rejects a non-positive budget', () => {
    renderForm();
    fireEvent.change(screen.getByLabelText('Event name'), {
      target: { value: 'Gala' },
    });
    fireEvent.change(screen.getByLabelText('Location'), {
      target: { value: 'Hall' },
    });
    fireEvent.change(screen.getByLabelText('Event date'), {
      target: { value: '2026-12-01' },
    });
    fireEvent.change(screen.getByLabelText('Planned budget (PHP)'), {
      target: { value: '0' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Create event' }));
    expect(screen.getByRole('alert').textContent).toContain('positive amount');
  });
});