package com.fintech.orgwise.treasury.dto;

import com.fintech.orgwise.treasury.entity.TreasuryAccount;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Public view of the treasury balance.
 *
 * @param id        account ID
 * @param name      display name
 * @param balance   current balance
 * @param currency  ISO-4217 code
 * @param updatedAt last change
 */
@Schema(description = "Public view of the treasury balance")
public record TreasuryAccountDTO(
        @Schema(description = "Account ID", example = "1") Long id,
        @Schema(description = "Display name", example = "Main Treasury") String name,
        @Schema(description = "Current balance in PHP", example = "250000.00") BigDecimal balance,
        @Schema(description = "ISO-4217 currency code", example = "PHP") String currency,
        @Schema(description = "Last change", example = "2026-12-02T10:15:30Z") Instant updatedAt) {

    /**
     * Converts the treasury account to its public view.
     *
     * <p><b>Precondition:</b> account is non-null.</p>
     * <p><b>Postcondition:</b> No state changes.</p>
     *
     * @param account entity to convert
     * @return the DTO
     */
    public static TreasuryAccountDTO from(TreasuryAccount account) {
        return new TreasuryAccountDTO(account.getId(), account.getName(), account.getBalance(),
                account.getCurrency(), account.getUpdatedAt());
    }
}
