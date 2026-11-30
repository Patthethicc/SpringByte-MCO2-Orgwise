import apiClient from './client';
import type { ApiResponse } from '../types';

/** Financial totals for one event in the organization report. */
export interface EventFinancialSummary {
  eventId: number;
  eventName: string;
  plannedBudget: number;
  disbursedAmount: number;
  reservedAmount: number;
}

/** Organization report and the server's freshness metadata. */
export interface FinancialSummary {
  treasuryBalance: number;
  currency: string;
  totalPlannedBudget: number;
  totalDisbursed: number;
  totalReserved: number;
  events: EventFinancialSummary[];
  generatedAt: string;
  stale: boolean;
}

/**
 * Loads the organization report through the gateway using the current session.
 *
 * @param signal optional cancellation signal from React Query
 * @returns The report totals, event rows and snapshot metadata from the success envelope.
 */
export async function getFinancialSummary(signal?: AbortSignal): Promise<FinancialSummary> {
  const response = await apiClient.get<ApiResponse<FinancialSummary>>('/reports/summary', { signal });
  return response.data.data;
}
