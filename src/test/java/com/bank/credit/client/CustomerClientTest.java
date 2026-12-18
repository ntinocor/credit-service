package com.bank.credit.client;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import java.util.function.Function;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class CustomerClientTest {
    @Test void readsActiveCustomer() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json")
                .setBody("{\"id\":\"c\",\"customerType\":\"PERSONAL\",\"status\":\"ACTIVE\"}"));
            ReactiveCircuitBreakerFactory<?, ?> factory = mock(ReactiveCircuitBreakerFactory.class);
            ReactiveCircuitBreaker breaker = mock(ReactiveCircuitBreaker.class);
            when(factory.create("customer-service")).thenReturn(breaker);
            when(breaker.run(org.mockito.ArgumentMatchers.<Mono<CustomerClient.CustomerInfo>>any(),
                org.mockito.ArgumentMatchers.<Function<Throwable, Mono<CustomerClient.CustomerInfo>>>any()))
                .thenAnswer(inv -> inv.getArgument(0));
            CustomerClient client = new CustomerClient(server.url("/").toString(), factory);
            StepVerifier.create(client.findActive("c")).expectNextMatches(info -> info.id().equals("c")).verifyComplete();
            org.junit.jupiter.api.Assertions.assertEquals("/api/v1/customers/c", server.takeRequest().getPath());
        }
    }
}
