package com.bank.credit.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import java.time.Duration;

/** Resolves customer identity over HTTP, failing closed when unavailable. */
@Component
public class CustomerClient {
    private final WebClient web;
    private final ReactiveCircuitBreakerFactory<?, ?> breakers;
    public CustomerClient(@Value("${bank.customer-url}") String url,
                          ReactiveCircuitBreakerFactory<?, ?> breakers) {
        this.web = WebClient.builder().baseUrl(url).build();
        this.breakers = breakers;
    }

    public Mono<CustomerInfo> findActive(String id) {
        Mono<CustomerInfo> request = web.get().uri("/api/v1/customers/{id}", id)
            .retrieve().bodyToMono(CustomerInfo.class).timeout(Duration.ofSeconds(2))
            .onErrorResume(WebClientResponseException.NotFound.class, error -> Mono.empty());
        return breakers.create("customer-service").run(request,
            error -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Customer service unavailable", error)))
            .filter(info -> "ACTIVE".equals(info.status()))
            .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Customer not found or inactive")));
    }
    public record CustomerInfo(String id, String customerType, String status) {}
}
