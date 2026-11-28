/**
 * The single Axios instance used by every page.
 *
 * - `baseURL` ends in `/api/v1` (the gateway prefix).
 * - The JWT is read from `localStorage` on every request, so signing in or out takes effect
 *   immediately without rebuilding the client.
 * - A 401 from a protected endpoint clears the token and broadcasts
 *   {@link UNAUTHORIZED_EVENT}; `AuthContext` listens for it and signs the officer out.
 *   A 401 from login/register is a normal bad-credentials response and must not log anyone out.
 *
 * @module api/client
 */
import axios from 'axios';
import type { AxiosError } from 'axios';
import type { ApiErrorBody } from '../types';

/** `localStorage` key holding the compact JWT. */
export const TOKEN_STORAGE_KEY = 'orgwise.token';

/** Window event fired when a protected request comes back 401. */
export const UNAUTHORIZED_EVENT = 'orgwise:unauthorized';

/** Shared Axios client for the API gateway. */
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_STORAGE_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

/**
 * Login and registration return 401 for wrong credentials; those must not trigger the
 * global sign-out path.
 *
 * @param url request URL relative to the client's baseURL
 * @returns true for the two public auth endpoints
 */
export function isPublicAuthRequest(url?: string): boolean {
  if (!url) {
    return false;
  }
  return url.endsWith('/auth/login') || url.endsWith('/auth/register');
}

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiErrorBody>) => {
    if (error.response?.status === 401 && !isPublicAuthRequest(error.config?.url)) {
      localStorage.removeItem(TOKEN_STORAGE_KEY);
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
    }
    return Promise.reject(error);
  },
);

/** A user-facing description of a failed API request. */
export interface ApiErrorInfo {
  status: number | null;
  message: string;
  details?: Record<string, string>;
}

/**
 * Turns an Axios/network error into something the UI can show. Field-level validation errors
 * (the `details` map) win over the generic "Validation failed" message.
 *
 * @param error    anything thrown by the API helpers
 * @param fallback message to use when the body has none
 * @returns status, message and optional field errors
 */
export function describeApiError(error: unknown, fallback = 'Something went wrong. Please try again.'): ApiErrorInfo {
  const axiosError = error as AxiosError<ApiErrorBody>;
  const status = axiosError?.response?.status ?? null;
  if (status === null) {
    return { status, message: 'Cannot reach the server. Check your connection and try again.' };
  }
  const body = axiosError.response?.data;
  const firstDetail = body?.details ? Object.values(body.details)[0] : undefined;
  return {
    status,
    message: firstDetail ?? body?.message ?? fallback,
    details: body?.details,
  };
}

export default apiClient;
