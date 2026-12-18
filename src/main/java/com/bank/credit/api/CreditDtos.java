package com.bank.credit.api;

import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.model.CreditProduct.Status;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

/** REST contracts independent of persistence fields. */
public final class CreditDtos {
    private CreditDtos() {}
    public record CreateRequest(@NotBlank String customerId,
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal creditLimit) {}
    public record UpdateRequest(
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal creditLimit) {}
    public record AmountRequest(
        @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount) {}
    public record Response(String id, String customerId, Kind kind, Status status,
        BigDecimal creditLimit, BigDecimal outstandingBalance, BigDecimal availableBalance,
        Instant createdAt, Instant updatedAt) {}
}
