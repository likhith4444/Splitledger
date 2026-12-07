package com.splitledger.expense;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** Request and response shapes for expenses, balances and settlements. All money is in cents. */
public final class LedgerDtos {

    /** $1,000,000.00: a sanity cap so a typo can't create an absurd balance. */
    public static final long MAX_AMOUNT_CENTS = 100_000_000L;

    private LedgerDtos() {
    }

    /** paidByUserId defaults to the caller; empty participantIds means "split between everyone". */
    public record CreateExpenseRequest(
            @NotBlank @Size(max = 200) String description,
            @NotNull @Positive @Max(MAX_AMOUNT_CENTS) Long amountCents,
            Long paidByUserId,
            List<Long> participantIds) {
    }

    public record ExpenseResponse(Long id, String description, long amountCents,
                                  Long paidByUserId, String paidByName,
                                  long participantCount, Instant createdAt) {
    }

    public record BalanceResponse(Long userId, String name, long balanceCents) {
    }

    public record TransferResponse(Long fromUserId, String fromName,
                                   Long toUserId, String toName, long amountCents) {
    }

    public record RecordSettlementRequest(
            @NotNull Long fromUserId,
            @NotNull Long toUserId,
            @NotNull @Positive @Max(MAX_AMOUNT_CENTS) Long amountCents) {
    }

    public record SettlementResponse(Long id, Long fromUserId, Long toUserId,
                                     long amountCents, Instant createdAt) {
    }
}
