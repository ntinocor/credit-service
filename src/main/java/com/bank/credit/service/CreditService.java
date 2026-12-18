package com.bank.credit.service;

import com.bank.credit.api.CreditDtos.CreateRequest;
import com.bank.credit.api.CreditDtos.Response;
import com.bank.credit.client.CustomerClient;
import com.bank.credit.model.CreditProduct;
import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.model.CreditProduct.Status;
import com.bank.credit.model.CreditProduct.Movement;
import com.bank.credit.model.CreditProduct.MovementType;
import com.bank.credit.repository.CreditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Coordinates credit operations and persists each balance and its history atomically. */
@Service
public class CreditService {
    private static final Logger LOG = LoggerFactory.getLogger(CreditService.class);
    private final CreditRepository repository;
    private final CustomerClient customers;

    public CreditService(CreditRepository repository, CustomerClient customers) {
        this.repository = repository;
        this.customers = customers;
    }

    public Mono<Response> create(Kind kind, CreateRequest request) {
        return Mono.defer(() -> customers.findActive(request.customerId()).flatMap(customer -> {
            boolean personalLoan = kind == Kind.LOAN && "PERSONAL".equals(customer.customerType());
            Mono<Boolean> exists = personalLoan
                ? repository.existsByCustomerIdAndKindAndStatus(customer.id(), kind, Status.ACTIVE)
                : Mono.just(false);
            return exists.flatMap(duplicate -> {
                if (duplicate) {
                    return Mono.error(CreditPolicy.conflict("Personal customer already has an active loan"));
                }
                return open(kind, request, personalLoan);
            });
        })).map(this::response);
    }

    private Mono<CreditProduct> open(Kind kind, CreateRequest request, boolean personalLoan) {
        BigDecimal amount = CreditPolicy.money(request.creditLimit());
        Instant now = Instant.now();
        String id = personalLoan ? "personal-loan-" + request.customerId() : UUID.randomUUID().toString();
        BigDecimal debt = kind == Kind.LOAN ? amount : BigDecimal.ZERO.setScale(2);
        List<Movement> moves = kind == Kind.LOAN
            ? List.of(new Movement(UUID.randomUUID().toString(), MovementType.DISBURSEMENT, amount, debt, now))
            : List.of();
        CreditProduct product = new CreditProduct(id, request.customerId(), kind, Status.ACTIVE,
            amount, debt, now, now, moves, null);
        return repository.insert(product)
            .onErrorMap(DuplicateKeyException.class, error -> CreditPolicy.conflict("Credit already exists"))
            .doOnNext(saved -> LOG.info("Credit product opened: {}", saved.id()));
    }

    public Flux<Response> findAll(Kind kind) {
        return repository.findByKind(kind).map(this::response);
    }

    public Flux<Response> findByCustomer(Kind kind, String customerId) {
        return repository.findByCustomerIdAndKind(customerId, kind).map(this::response);
    }

    public Mono<Response> find(Kind kind, String id) {
        return get(kind, id).map(this::response);
    }

    public Mono<Response> update(Kind kind, String id, BigDecimal limit) {
        return get(kind, id).flatMap(product -> {
            CreditPolicy.requireActive(product);
            BigDecimal amount = CreditPolicy.money(limit);
            if (kind == Kind.LOAN && amount.compareTo(product.creditLimit()) != 0) {
                return Mono.error(CreditPolicy.conflict("Disbursed loan amount cannot change"));
            }
            if (amount.compareTo(product.outstandingBalance()) < 0) {
                return Mono.error(CreditPolicy.conflict("Limit cannot be lower than debt"));
            }
            return repository.save(copy(product, amount, product.outstandingBalance(),
                product.status(), product.movements()));
        }).map(this::response);
    }

    public Mono<Void> close(Kind kind, String id) {
        return get(kind, id).flatMap(product -> {
            if (product.status() == Status.CLOSED) {
                return Mono.empty();
            }
            if (product.outstandingBalance().signum() != 0) {
                return Mono.error(CreditPolicy.conflict("Outstanding balance must be zero"));
            }
            return repository.save(copy(product, product.creditLimit(), product.outstandingBalance(),
                Status.CLOSED, product.movements()));
        }).then();
    }

    public Mono<Response> move(Kind kind, String id, MovementType type, BigDecimal amount) {
        return get(kind, id).flatMap(product -> {
            BigDecimal balance = CreditPolicy.nextBalance(product, type, amount);
            List<Movement> moves = new ArrayList<>(product.movements());
            moves.add(new Movement(UUID.randomUUID().toString(), type,
                CreditPolicy.money(amount), balance, Instant.now()));
            return repository.save(copy(product, product.creditLimit(), balance,
                product.status(), List.copyOf(moves)));
        }).map(this::response);
    }

    public Flux<Movement> history(Kind kind, String id) {
        return get(kind, id).flatMapMany(product -> Flux.fromIterable(product.movements())
            .sort(Comparator.comparing(Movement::createdAt).reversed()));
    }

    private Mono<CreditProduct> get(Kind kind, String id) {
        return repository.findById(id).filter(product -> product.kind() == kind)
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Credit product not found")));
    }

    private CreditProduct copy(CreditProduct p, BigDecimal limit, BigDecimal debt,
                               Status status, List<Movement> moves) {
        return new CreditProduct(p.id(), p.customerId(), p.kind(), status, limit, debt,
            p.createdAt(), Instant.now(), moves, p.version());
    }

    private Response response(CreditProduct p) {
        BigDecimal available = p.kind() == Kind.CREDIT_CARD && p.status() == Status.ACTIVE
            ? p.creditLimit().subtract(p.outstandingBalance()) : BigDecimal.ZERO;
        return new Response(p.id(), p.customerId(), p.kind(), p.status(), p.creditLimit(),
            p.outstandingBalance(), available, p.createdAt(), p.updatedAt());
    }
}
