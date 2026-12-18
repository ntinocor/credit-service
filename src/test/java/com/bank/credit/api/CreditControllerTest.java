package com.bank.credit.api;
import com.bank.credit.model.CreditProduct.Kind;
import com.bank.credit.service.CreditService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import static org.mockito.Mockito.*;

class CreditControllerTest {
    @Test void emptyCustomerCards() {
        CreditService service = mock(CreditService.class);
        when(service.findByCustomer(Kind.CREDIT_CARD, "c")).thenReturn(Flux.empty());
        WebTestClient.bindToController(new CreditController(service)).build()
            .get().uri("/api/v1/credit-cards/customer/c").exchange()
            .expectStatus().isOk().expectBody().json("[]");
        verify(service).findByCustomer(Kind.CREDIT_CARD, "c");
    }
}
