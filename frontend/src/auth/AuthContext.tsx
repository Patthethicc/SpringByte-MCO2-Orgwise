/**
 * Session state for the SPA.
 *
 * The JWT and officer snapshot are persisted in `localStorage` so a refresh keeps the officer
 * signed in. On mount a stored token is validated with `GET /auth/me`; a 401 from any protected
 * request also signs the officer out. The role in the snapshot is only used to hide navigation
 * and guard routes — every service re-checks the JWT, so the UI is never the security boundary.
 *
 * @module auth/AuthContext
 */
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import * as authApi from '../api/authApi';
import { TOKEN_STORAGE_KEY, UNAUTHORIZED_EVENT } from '../api/client';
import type { Officer, Role } from '../types';

const OFFICER_STORAGE_KEY = 'orgwise.officer';

/** Values exposed by {@link useAuth}. */
export interface AuthContextValue {
  officer: Officer | null;
  token: string | null;
  isAuthenticated: boolean;
  /** False while a stored token is being validated. */
  isReady: boolean;
  signIn: (username: string, password: string) => Promise<Officer>;
  signUp: (input: authApi.RegisterRequest) => Promise<Officer>;
  signOut: () => void;
  hasRole: (...roles: Role[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function readStoredOfficer(): Officer | null {
  const raw = localStorage.getItem(OFFICER_STORAGE_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as Officer;
  } catch {
    return null;
  }
}

function storeSession(result: authApi.AuthResult): void {
  localStorage.setItem(TOKEN_STORAGE_KEY, result.token);
  localStorage.setItem(OFFICER_STORAGE_KEY, JSON.stringify(result.officer));
}

function clearSession(): void {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
  localStorage.removeItem(OFFICER_STORAGE_KEY);
}

/**
 * Provides the session to the whole SPA.
 *
 * @param props.children the routed application
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_STORAGE_KEY));
  const [officer, setOfficer] = useState<Officer | null>(() => readStoredOfficer());
  const [isReady, setIsReady] = useState<boolean>(() => !localStorage.getItem(TOKEN_STORAGE_KEY));

  const signOut = useCallback(() => {
    clearSession();
    setToken(null);
    setOfficer(null);
    setIsReady(true);
  }, []);

  const accept = useCallback((result: authApi.AuthResult): Officer => {
    storeSession(result);
    setToken(result.token);
    setOfficer(result.officer);
    setIsReady(true);
    return result.officer;
  }, []);

  const signIn = useCallback(
    async (username: string, password: string) => accept(await authApi.login({ username, password })),
    [accept],
  );

  const signUp = useCallback(
    async (input: authApi.RegisterRequest) => accept(await authApi.register(input)),
    [accept],
  );

  // Sign out as soon as any protected request comes back 401.
  useEffect(() => {
    const handleUnauthorized = () => signOut();
    window.addEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
  }, [signOut]);

  // Validate a session restored from localStorage exactly once, on mount.
  useEffect(() => {
    if (!localStorage.getItem(TOKEN_STORAGE_KEY)) {
      setIsReady(true);
      return;
    }
    let cancelled = false;
    authApi.getCurrentOfficer()
      .then((current) => {
        if (!cancelled) {
          localStorage.setItem(OFFICER_STORAGE_KEY, JSON.stringify(current));
          setOfficer(current);
        }
      })
      .catch(() => {
        if (!cancelled) {
          signOut();
        }
      })
      .finally(() => {
        if (!cancelled) {
          setIsReady(true);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [signOut]);

  const hasRole = useCallback(
    (...roles: Role[]) => officer !== null && roles.includes(officer.role),
    [officer],
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      officer,
      token,
      isAuthenticated: token !== null && officer !== null,
      isReady,
      signIn,
      signUp,
      signOut,
      hasRole,
    }),
    [officer, token, isReady, signIn, signUp, signOut, hasRole],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

/**
 * @returns the current session and its actions
 * @throws Error when called outside an {@link AuthProvider}
 */
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside an AuthProvider');
  }
  return context;
}
