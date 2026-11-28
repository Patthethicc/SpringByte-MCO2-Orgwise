/**
 * Admin officer-directory API (identity-service, ADMIN only).
 *
 * @module api/officerApi
 */
import apiClient from './client';
import type { ApiResponse, Officer, Page, Role } from '../types';

/** Filters accepted by `GET /admin/officers`. */
export interface OfficerQuery {
  /** Case-insensitive fragment of username, full name or email. */
  search?: string;
  /** Exact role filter; omit or use '' for all roles. */
  role?: Role | '';
  /** true = active only, false = inactive only, null/undefined = both. */
  active?: boolean | null;
  /** Zero-based page number. */
  page?: number;
  /** Page size. */
  size?: number;
}

/**
 * Lists officers with optional search, role and activation filters.
 *
 * @param query filters and paging
 * @returns a page of officers
 */
export async function listOfficers(query: OfficerQuery = {}): Promise<Page<Officer>> {
  const params: Record<string, string | number | boolean> = {
    page: query.page ?? 0,
    size: query.size ?? 20,
  };
  if (query.search?.trim()) {
    params.search = query.search.trim();
  }
  if (query.role) {
    params.role = query.role;
  }
  if (query.active !== null && query.active !== undefined) {
    params.active = query.active;
  }
  const response = await apiClient.get<ApiResponse<Page<Officer>>>('/admin/officers', { params });
  return response.data.data;
}

/**
 * Changes another officer's role. The server refuses to demote the last active admin or the
 * caller themselves.
 *
 * @param id   officer ID
 * @param role new role
 * @returns the updated officer
 */
export async function changeOfficerRole(id: number, role: Role): Promise<Officer> {
  const response = await apiClient.patch<ApiResponse<Officer>>(`/admin/officers/${id}/role`, { role });
  return response.data.data;
}

/**
 * Activates or deactivates an officer. Deactivation keeps the row for audit history.
 *
 * @param id     officer ID
 * @param active desired state
 * @returns the updated officer
 */
export async function setOfficerActive(id: number, active: boolean): Promise<Officer> {
  const response = await apiClient.patch<ApiResponse<Officer>>(`/admin/officers/${id}/status`, { active });
  return response.data.data;
}
