/**
 * Expense API (expense-service, reached only through the API gateway).
 * `./client` must default-export an Axios instance whose `baseURL` ends in `/api/v1`
 * and which attaches the JWT.
 *
 * @module api/expenseApi
 */
import type { ApiResponse, Page } from '../types';
import apiClient, { describeApiError } from './client';

export type ExpenseType = 'REIMBURSEMENT' | 'EVENT_EXPENSE';
export type ExpenseLevel = 'MINOR' | 'MAJOR';
export type ApprovalStatus = 'NOT_REQUIRED' | 'PENDING' | 'APPROVED' | 'DENIED';
export const EXPENSE_STATUSES = [
  'DRAFT', 'PENDING_FINANCE_APPROVAL', 'PENDING_OPERATIONS_APPROVAL', 'PENDING_PRESIDENT_APPROVAL',
  'APPROVED', 'REJECTED', 'DISBURSED',
] as const;
export type ExpenseStatus = (typeof EXPENSE_STATUSES)[number];

/** An expense with its approval history. */
export interface Expense {
  id: number;
  requesterId: number;
  requester: string;
  requesterName: string;
  type: ExpenseType;
  description: string;
  amount: number;
  eventId: number | null;
  level: ExpenseLevel | null;
  financeStatus: ApprovalStatus;
  operationsStatus: ApprovalStatus;
  presidentStatus: ApprovalStatus;
  status: ExpenseStatus;
  financeApprover: string | null;
  financeDecidedAt: string | null;
  financeComment: string | null;
  operationsApprover: string | null;
  operationsDecidedAt: string | null;
  operationsComment: string | null;
  presidentApprover: string | null;
  presidentDecidedAt: string | null;
  presidentComment: string | null;
  createdAt: string;
}

/** Draft input. */
export interface ExpenseInput {
  type: ExpenseType;
  description: string;
  amount: number;
  eventId: number | null;
}

export type ExpensePage = Page<Expense>;

export interface ExpenseFilters {
  page?: number;
  size?: number;
  type?: ExpenseType | '';
  status?: ExpenseStatus | '';
  level?: ExpenseLevel | '';
  eventId?: string;
  requester?: string;
  fromDate?: string;
  toDate?: string;
}

/**
 * Searches expenses. Associates get their own; reviewers get their approval queue.
 * @param filters blank values are left out of the query
 */
export async function searchExpenses(filters: ExpenseFilters = {}): Promise<ExpensePage> {
  const params = Object.fromEntries(
    Object.entries({ page: 0, size: 10, ...filters }).filter(([, v]) => v !== '' && v !== undefined),
  );
  return (await apiClient.get<ApiResponse<ExpensePage>>('/expenses', { params })).data.data;
}

/** Creates a draft. */
export async function createExpense(input: ExpenseInput): Promise<Expense> {
  return (await apiClient.post<ApiResponse<Expense>>('/expenses', input)).data.data;
}

/** Updates an owned draft. */
export async function updateExpense(id: number, input: ExpenseInput): Promise<Expense> {
  return (await apiClient.put<ApiResponse<Expense>>(`/expenses/${id}`, input)).data.data;
}

/** Deletes an owned draft. */
export async function deleteExpense(id: number): Promise<void> {
  await apiClient.delete(`/expenses/${id}`);
}

/** Submits a draft for approval. */
export async function submitExpense(id: number): Promise<Expense> {
  return (await apiClient.post<ApiResponse<Expense>>(`/expenses/${id}/submit`)).data.data;
}

/** Approves or rejects the current stage. */
export async function decideExpense(id: number, approve: boolean, comment: string): Promise<Expense> {
  const body = { approve, comment: comment.trim() || null };
  return (await apiClient.post<ApiResponse<Expense>>(`/expenses/${id}/decision`, body)).data.data;
}

/** Turns any request error into a message for the user. Field errors win over the generic text. */
export function describeExpenseError(error: unknown): string {
  const status = (error as { response?: { status?: number } })?.response?.status;
  const fallback = status === 503
    ? 'A required service is unavailable. Nothing was changed; try again shortly.'
    : `Request failed (HTTP ${status}).`;
  return describeApiError(error, fallback).message;
}

/** Formats an amount as Philippine pesos. */
export function formatPeso(amount: number): string {
  return new Intl.NumberFormat('en-PH', { style: 'currency', currency: 'PHP' }).format(amount);
}

/** `PENDING_FINANCE_APPROVAL` becomes `Pending finance approval`. */
export function label(value: string): string {
  const text = value.replace(/_/g, ' ').toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}
