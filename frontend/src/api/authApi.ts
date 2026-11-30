/**
 * Authentication API (identity-service, reached through the gateway).
 *
 * @module api/authApi
 */
import apiClient from './client';
import type { ApiResponse, Officer } from '../types';

/** Body of `POST /auth/login`. */
export interface LoginRequest {
  username: string;
  password: string;
}

/** Body of `POST /auth/register`. Public registration always creates an ASSOCIATE. */
export interface RegisterRequest {
  username: string;
  password: string;
  fullName: string;
  email: string;
}

/** Successful login/registration payload. */
export interface AuthResult {
  token: string;
  tokenType: string;
  expiresInSeconds: number;
  officer: Officer;
}

/**
 * Signs an officer in.
 *
 * @param request username and raw password
 * @returns the JWT and the signed-in officer
 */
export async function login(request: LoginRequest): Promise<AuthResult> {
  const response = await apiClient.post<ApiResponse<AuthResult>>('/auth/login', request);
  return response.data.data;
}

/**
 * Registers a new associate account and signs it in.
 *
 * @param request registration data
 * @returns the JWT and the created officer
 */
export async function register(request: RegisterRequest): Promise<AuthResult> {
  const response = await apiClient.post<ApiResponse<AuthResult>>('/auth/register', request);
  return response.data.data;
}

/**
 * Re-reads the signed-in officer, used to refresh a session restored from localStorage.
 *
 * @returns the officer behind the stored token
 */
export async function getCurrentOfficer(): Promise<Officer> {
  const response = await apiClient.get<ApiResponse<Officer>>('/auth/me');
  return response.data.data;
}
