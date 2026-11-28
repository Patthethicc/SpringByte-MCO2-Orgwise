/**
 * Types shared by the SPA and the identity-service contract.
 *
 * The backend records serialize to the field names below; `Page` matches
 * `orgwise-common`'s `PageResponseDTO`, and `ApiResponse` matches `ApiResponseDTO`.
 *
 * @module types
 */

/** Roles understood by every Orgwise service and encoded in the JWT `role` claim. */
export type Role = 'ADMIN' | 'PRESIDENT' | 'FINANCE_HEAD' | 'OPERATIONS_HEAD' | 'ASSOCIATE';

/** Every role, in the order shown in the admin role picker. */
export const ROLES: readonly Role[] = [
  'ADMIN',
  'PRESIDENT',
  'FINANCE_HEAD',
  'OPERATIONS_HEAD',
  'ASSOCIATE',
];

/** Human-readable labels for the role picker and navigation. */
export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrator',
  PRESIDENT: 'President',
  FINANCE_HEAD: 'Finance Head',
  OPERATIONS_HEAD: 'Operations Head',
  ASSOCIATE: 'Associate',
};

/** An officer account, without the password hash. */
export interface Officer {
  id: number;
  username: string;
  fullName: string;
  email: string;
  role: Role;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

/** Standard success envelope used by every Orgwise service. */
export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

/** Standard error body produced by the shared exception handler. */
export interface ApiErrorBody {
  timestamp?: string;
  status: number;
  error?: string;
  message: string;
  path?: string;
  details?: Record<string, string>;
}

/** Stable pagination shape returned by every service. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
