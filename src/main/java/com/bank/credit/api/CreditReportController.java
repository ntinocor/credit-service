package com.bank.credit.api;

import com.bank.credit.model.CreditProduct;
import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.repository.CreditRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import java.math.BigDecimal;
import java.time.Instant;

/** Aggregates credit activity by product over a half-open interval. */
@RestController
public class CreditReportController {
    private final CreditRepository repository;

    public CreditReportController(CreditRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/v1/credits/reports/products")
    public Flux<ProductReport> report(@RequestParam Instant from, @RequestParam Instant to) {
        if (!from.isBefore(to)) {
            return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date interval"));
        }
        return repository.findAll().map(p -> reportProduct(p, from, to))
            .groupBy(ProductReport::kind).flatMap(group -> group.reduce(ProductReport::merge));
    }

    private ProductReport reportProduct(CreditProduct product, Instant from, Instant to) {
        return product.movements().stream()
            .filter(m -> !m.createdAt().isBefore(from) && m.createdAt().isBefore(to))
            .reduce(new ProductReport(product.kind(), 1, 0, BigDecimal.ZERO, BigDecimal.ZERO),
                (r, m) -> r.add(m),
                (a, b) -> new ProductReport(a.kind(), 1, a.movements() + b.movements(),
                    a.charges().add(b.charges()), a.payments().add(b.payments())));
    }

    public record ProductReport(Kind kind, long products, long movements,
                                BigDecimal charges, BigDecimal payments) {
        ProductReport add(CreditProduct.Movement m) {
            boolean payment = m.type() == CreditProduct.MovementType.PAYMENT;
            return new ProductReport(kind, products, movements + 1,
                charges.add(payment ? BigDecimal.ZERO : m.amount()),
                payments.add(payment ? m.amount() : BigDecimal.ZERO));
        }

        ProductReport merge(ProductReport other) {
            return new ProductReport(kind, products + other.products, movements + other.movements,
                charges.add(other.charges), payments.add(other.payments));
        }
    }
}
