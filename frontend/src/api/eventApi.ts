import type { AxiosError } from 'axios';
import apiClient from './client';

export interface EventRecord {
  id: number;
  name: string;
  description: string | null;
  location: string;
  eventDate: string;
  plannedBudget: number;
}

export interface EventInput {
  name: string;
  description: string;
  location: string;
  eventDate: string;
  plannedBudget: number;
}

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface EventPage {
  content: EventRecord[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface EventError {
  status: number | null;
  message: string;
}

export async function getEvents(page = 0, size = 10): Promise<EventPage> {
  const response = await apiClient.get<ApiResponse<EventPage>>('/events', {
    params: { page, size },
  });
  return response.data.data;
}

export async function getEvent(id: number): Promise<EventRecord> {
  const response = await apiClient.get<ApiResponse<EventRecord>>(`/events/${id}`);
  return response.data.data;
}

export async function createEvent(input: EventInput): Promise<EventRecord> {
  const response = await apiClient.post<ApiResponse<EventRecord>>('/events', input);
  return response.data.data;
}

export async function updateEvent(id: number, input: EventInput): Promise<EventRecord> {
  const response = await apiClient.put<ApiResponse<EventRecord>>(`/events/${id}`, input);
  return response.data.data;
}

export async function deleteEvent(id: number): Promise<void> {
  await apiClient.delete(`/events/${id}`);
}

export function describeEventError(error: unknown): EventError {
  const axiosError = error as AxiosError<{ message?: string }>;
  const status = axiosError.response?.status ?? null;

  let fallbackMessage: string;
  if (status === 503) {
    fallbackMessage = 'Expense service is unavailable. The event was not changed.';
  } else if (status === null) {
    fallbackMessage = 'Cannot reach the server. Check your connection and try again.';
  } else {
    fallbackMessage = `Request failed (HTTP ${status}).`;
  }

  return {
    status,
    message: axiosError.response?.data?.message ?? fallbackMessage,
  };
}

export function formatBudget(value: number): string {
  return new Intl.NumberFormat('en-PH', {
    style: 'currency',
    currency: 'PHP',
  }).format(value);
}