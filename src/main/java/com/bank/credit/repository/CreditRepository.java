package com.bank.credit.repository;

import com.bank.credit.model.CreditProduct;
import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.model.CreditProduct.Status;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Reactive persistence for credits and cards. */
public interface CreditRepository extends ReactiveMongoRepository<CreditProduct, String> {
    Flux<CreditProduct> findByKind(Kind kind);
    Flux<CreditProduct> findByCustomerIdAndKind(String customerId, Kind kind);
    Mono<Boolean> existsByCustomerIdAndKindAndStatus(String customerId, Kind kind, Status status);
}
