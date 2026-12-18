package com.bank.credit.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Credit aggregate with embedded movement history and optimistic locking. */
@Document("credit_products")
public record CreditProduct(
    @Id String id, String customerId, Kind kind, Status status,
    BigDecimal creditLimit, BigDecimal outstandingBalance,
    Instant createdAt, Instant updatedAt, List<Movement> movements,
    @Version Long version
) {
    public enum Kind { LOAN, CREDIT_CARD }
    public enum Status { ACTIVE, CLOSED }
    public enum MovementType { DISBURSEMENT, PAYMENT, PURCHASE }
    public record Movement(String id, MovementType type, BigDecimal amount,
                           BigDecimal balanceAfter, Instant createdAt) {}
}
