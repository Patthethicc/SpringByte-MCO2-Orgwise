import type { Role } from '../types';

/** Matches the roles accepted by the Treasury account and ledger endpoints. */
export const TREASURY_READ_ROLES = ['FINANCE_HEAD', 'PRESIDENT', 'ADMIN'] as const satisfies readonly Role[];

/** Matches the roles accepted by the organization report endpoint. */
export const REPORT_READ_ROLES = ['FINANCE_HEAD', 'PRESIDENT', 'ADMIN'] as const satisfies readonly Role[];
