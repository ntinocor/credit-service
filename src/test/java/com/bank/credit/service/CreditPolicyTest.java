package com.bank.credit.service;
import com.bank.credit.model.CreditProduct;
import com.bank.credit.model.CreditProduct.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CreditPolicyTest {
    private CreditProduct card(Status status) {
        return new CreditProduct("card", "customer", Kind.CREDIT_CARD, status,
            new BigDecimal("1000.00"), new BigDecimal("100.00"), Instant.EPOCH, Instant.EPOCH, List.of(), 0L);
    }
    @Test void purchase() {
        assertEquals(new BigDecimal("150.00"), CreditPolicy.nextBalance(card(Status.ACTIVE),
            MovementType.PURCHASE, new BigDecimal("50")));
    }
    @Test void payment() {
        assertEquals(new BigDecimal("0.00"), CreditPolicy.nextBalance(card(Status.ACTIVE),
            MovementType.PAYMENT, new BigDecimal("100")));
    }
    @Test void overLimit() {
        assertThrows(ResponseStatusException.class, () -> CreditPolicy.nextBalance(card(Status.ACTIVE),
            MovementType.PURCHASE, new BigDecimal("901")));
    }
    @Test void overPayment() {
        assertThrows(ResponseStatusException.class, () -> CreditPolicy.nextBalance(card(Status.ACTIVE),
            MovementType.PAYMENT, new BigDecimal("101")));
    }
    @Test void closed() {
        assertThrows(ResponseStatusException.class, () -> CreditPolicy.nextBalance(card(Status.CLOSED),
            MovementType.PURCHASE, BigDecimal.ONE));
    }
    @Test void invalidMoney() {
        assertThrows(ResponseStatusException.class, () -> CreditPolicy.money(BigDecimal.ZERO));
        assertThrows(ResponseStatusException.class, () -> CreditPolicy.money(new BigDecimal("1.001")));
    }
}
