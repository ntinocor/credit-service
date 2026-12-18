package com.bank.credit.service;
import com.bank.credit.api.CreditDtos.CreateRequest;
import com.bank.credit.client.CustomerClient;
import com.bank.credit.model.CreditProduct;
import com.bank.credit.model.CreditProduct.*;
import com.bank.credit.repository.CreditRepository;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import java.math.BigDecimal;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class CreditServiceTest {
    @Test void cardNeedsNoBankAccount() {
        CreditRepository repo = mock(CreditRepository.class);
        CustomerClient customers = mock(CustomerClient.class);
        when(customers.findActive("c")).thenReturn(Mono.just(new CustomerClient.CustomerInfo("c", "PERSONAL", "ACTIVE")));
        when(repo.insert(any(CreditProduct.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        CreditService service = new CreditService(repo, customers);
        StepVerifier.create(service.create(Kind.CREDIT_CARD, new CreateRequest("c", new BigDecimal("500"))))
            .expectNextMatches(card -> card.availableBalance().compareTo(new BigDecimal("500")) == 0)
            .verifyComplete();
        verify(repo).insert(any(CreditProduct.class));
    }
    @Test void duplicatePersonalLoan() {
        CreditRepository repo = mock(CreditRepository.class);
        CustomerClient customers = mock(CustomerClient.class);
        when(customers.findActive("c")).thenReturn(Mono.just(new CustomerClient.CustomerInfo("c", "PERSONAL", "ACTIVE")));
        when(repo.existsByCustomerIdAndKindAndStatus("c", Kind.LOAN, Status.ACTIVE)).thenReturn(Mono.just(true));
        StepVerifier.create(new CreditService(repo, customers).create(Kind.LOAN, new CreateRequest("c", BigDecimal.TEN)))
            .expectError(org.springframework.web.server.ResponseStatusException.class).verify();
        verify(repo, never()).insert(any(CreditProduct.class));
    }
}
