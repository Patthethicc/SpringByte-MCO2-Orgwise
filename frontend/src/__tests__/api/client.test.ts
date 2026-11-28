import { describe, it, expect, vi, beforeEach } from 'vitest';

// Capture the interceptors that client.ts registers without making any HTTP calls.
const mocks = vi.hoisted(() => {
  const requestHandlers: Array<(config: any) => any> = [];
  const responseHandlers: Array<{ fulfilled: (value: any) => any; rejected: (error: any) => any }> = [];
  const client = {
    interceptors: {
      request: {
        use: (handler: (config: any) => any) => {
          requestHandlers.push(handler);
          return 0;
        },
      },
      response: {
        use: (fulfilled: (value: any) => any, rejected: (error: any) => any) => {
          responseHandlers.push({ fulfilled, rejected });
          return 0;
        },
      },
    },
  };
  return { requestHandlers, responseHandlers, client, create: vi.fn(() => client) };
});

vi.mock('axios', () => ({ default: { create: mocks.create } }));

import {
  TOKEN_STORAGE_KEY,
  UNAUTHORIZED_EVENT,
  describeApiError,
  isPublicAuthRequest,
} from '../../api/client';

beforeEach(() => {
  // The interceptors are registered once when client.ts is imported, so keep the captured
  // handlers; only reset the per-test browser storage.
  localStorage.clear();
});

describe('api client configuration', () => {
  it('FE-AUTH-01 targets the gateway /api/v1 prefix', () => {
    expect(mocks.create).toHaveBeenCalledWith(
      expect.objectContaining({ baseURL: '/api/v1' }),
    );
  });

  it('FE-AUTH-02 attaches a stored JWT to every request', () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, 'jwt-123');

    const config = mocks.requestHandlers[0]({ headers: {} });

    expect(config.headers.Authorization).toBe('Bearer jwt-123');
  });

  it('FE-AUTH-03 sends no Authorization header when signed out', () => {
    const config = mocks.requestHandlers[0]({ headers: {} });

    expect(config.headers.Authorization).toBeUndefined();
  });
});

describe('api client 401 handling', () => {
  it('FE-AUTH-04 clears the token and broadcasts on a protected 401', async () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, 'jwt-123');
    const listener = vi.fn();
    window.addEventListener(UNAUTHORIZED_EVENT, listener);

    const error = { response: { status: 401 }, config: { url: '/admin/officers' } };
    await expect(mocks.responseHandlers[0].rejected(error)).rejects.toBe(error);

    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBeNull();
    expect(listener).toHaveBeenCalledTimes(1);
    window.removeEventListener(UNAUTHORIZED_EVENT, listener);
  });

  it('FE-AUTH-05 leaves the session alone when login rejects bad credentials', async () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, 'jwt-123');
    const listener = vi.fn();
    window.addEventListener(UNAUTHORIZED_EVENT, listener);

    const error = { response: { status: 401 }, config: { url: '/auth/login' } };
    await expect(mocks.responseHandlers[0].rejected(error)).rejects.toBe(error);

    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBe('jwt-123');
    expect(listener).not.toHaveBeenCalled();
    window.removeEventListener(UNAUTHORIZED_EVENT, listener);
  });

  it('FE-AUTH-06 ignores non-401 failures and passes them through', async () => {
    const error = { response: { status: 500 }, config: { url: '/admin/officers' } };

    await expect(mocks.responseHandlers[0].rejected(error)).rejects.toBe(error);
    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBeNull();
  });
});

describe('isPublicAuthRequest', () => {
  it('FE-AUTH-07 recognises login and registration', () => {
    expect(isPublicAuthRequest('/auth/login')).toBe(true);
    expect(isPublicAuthRequest('/auth/register')).toBe(true);
  });

  it('FE-AUTH-08 treats other and missing URLs as protected', () => {
    expect(isPublicAuthRequest('/admin/officers')).toBe(false);
    expect(isPublicAuthRequest(undefined)).toBe(false);
  });
});

describe('describeApiError', () => {
  it('FE-AUTH-09 prefers the first field-level validation error', () => {
    const info = describeApiError({
      response: {
        status: 400,
        data: { status: 400, message: 'Validation failed', details: { username: 'Username is required' } },
      },
    });

    expect(info).toEqual({
      status: 400,
      message: 'Username is required',
      details: { username: 'Username is required' },
    });
  });

  it('FE-AUTH-10 uses the server message, then the fallback', () => {
    expect(describeApiError({ response: { status: 409, data: { message: 'Username already taken' } } }).message)
      .toBe('Username already taken');
    expect(describeApiError({ response: { status: 500, data: {} } }, 'Try later.').message).toBe('Try later.');
  });

  it('FE-AUTH-11 explains a network failure', () => {
    expect(describeApiError(new Error('Network Error'))).toEqual({
      status: null,
      message: 'Cannot reach the server. Check your connection and try again.',
    });
    expect(describeApiError(undefined).status).toBeNull();
  });
});
