package com.bank.credit.service;

import com.bank.credit.model.CreditProduct;
import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.model.CreditProduct.MovementType;
import com.bank.credit.model.CreditProduct.Status;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;

/** Rules for amounts, debt, available credit and product closure. */
public final class CreditPolicy {
    private CreditPolicy() {}

    public static BigDecimal money(BigDecimal value) {
        if (value == null || value.signum() <= 0 || value.stripTrailingZeros().scale() > 2
            || value.compareTo(new BigDecimal("999999999999999.99")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid monetary amount");
        }
        return value.setScale(2);
    }

    public static BigDecimal nextBalance(CreditProduct product, MovementType type, BigDecimal amount) {
        requireActive(product);
        BigDecimal money = money(amount);
        if (type == MovementType.PAYMENT) {
            if (money.compareTo(product.outstandingBalance()) > 0) {
                throw conflict("Payment exceeds outstanding balance");
            }
            return product.outstandingBalance().subtract(money);
        }
        if (type != MovementType.PURCHASE || product.kind() != Kind.CREDIT_CARD) {
            throw conflict("Only credit cards accept purchases");
        }
        BigDecimal next = product.outstandingBalance().add(money);
        if (next.compareTo(product.creditLimit()) > 0) {
            throw conflict("Credit limit exceeded");
        }
        return next;
    }

    public static void requireActive(CreditProduct product) {
        if (product.status() != Status.ACTIVE) {
            throw conflict("Credit product is closed");
        }
    }

    public static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
