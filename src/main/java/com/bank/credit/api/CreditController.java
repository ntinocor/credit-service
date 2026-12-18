package com.bank.credit.api;

import com.bank.credit.api.CreditDtos.*;
import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.model.CreditProduct.Movement;
import com.bank.credit.model.CreditProduct.MovementType;
import com.bank.credit.service.CreditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** REST resources for loans and credit cards. */
@RestController
@RequestMapping("/api/v1/{resource:credits|credit-cards}")
public class CreditController {
    private final CreditService service;

    public CreditController(CreditService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Response> create(@PathVariable String resource, @Valid @RequestBody CreateRequest request) {
        return service.create(kind(resource), request);
    }

    @GetMapping
    public Flux<Response> all(@PathVariable String resource) {
        return service.findAll(kind(resource));
    }

    @GetMapping("/customer/{customerId}")
    public Flux<Response> byCustomer(@PathVariable String resource, @PathVariable String customerId) {
        return service.findByCustomer(kind(resource), customerId);
    }

    @GetMapping("/{id}")
    public Mono<Response> find(@PathVariable String resource, @PathVariable String id) {
        return service.find(kind(resource), id);
    }

    @PutMapping("/{id}")
    public Mono<Response> update(@PathVariable String resource, @PathVariable String id,
                                 @Valid @RequestBody UpdateRequest request) {
        return service.update(kind(resource), id, request.creditLimit());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> close(@PathVariable String resource, @PathVariable String id) {
        return service.close(kind(resource), id);
    }

    @PostMapping("/{id}/payments")
    public Mono<Response> pay(@PathVariable String resource, @PathVariable String id,
                              @Valid @RequestBody AmountRequest request) {
        return service.move(kind(resource), id, MovementType.PAYMENT, request.amount());
    }

    @PostMapping("/{id}/purchases")
    public Mono<Response> purchase(@PathVariable String resource, @PathVariable String id,
                                   @Valid @RequestBody AmountRequest request) {
        return service.move(kind(resource), id, MovementType.PURCHASE, request.amount());
    }

    @GetMapping("/{id}/movements")
    public Flux<Movement> history(@PathVariable String resource, @PathVariable String id) {
        return service.history(kind(resource), id);
    }

    @GetMapping("/{id}/movements/latest")
    public Flux<Movement> latest(@PathVariable String resource, @PathVariable String id) {
        return service.history(kind(resource), id).take(10);
    }

    private Kind kind(String resource) {
        return "credits".equals(resource) ? Kind.LOAN : Kind.CREDIT_CARD;
    }
}
