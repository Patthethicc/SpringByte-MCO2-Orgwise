package com.fintech.orgwise.expense.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** State of one approval stage. */
@Schema(description = "State of one approval stage")
public enum ApprovalStatus {
    @Schema(description = "This stage is not part of the approval flow") NOT_REQUIRED,
    @Schema(description = "Waiting for this reviewer") PENDING,
    @Schema(description = "This reviewer approved") APPROVED,
    @Schema(description = "This reviewer rejected; the expense is final") DENIED
}
