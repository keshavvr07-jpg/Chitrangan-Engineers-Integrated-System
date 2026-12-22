package com.fabrication;

import com.fabrication.dto.Requests.Decision;
import com.fabrication.dto.Requests.DecisionRequest;
import com.fabrication.entity.AppUser;
import com.fabrication.entity.Quotation;
import com.fabrication.entity.QuotationStatus;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.EnquiryRepository;
import com.fabrication.repository.QuotationRepository;
import com.fabrication.service.ActivityLogService;
import com.fabrication.service.QuotationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuotationServiceTest {
    @Mock QuotationRepository quotes;
    @Mock EnquiryRepository enquiries;
    @Mock AppUserRepository users;
    @Mock ActivityLogService log;
    QuotationService service;

    @BeforeEach
    void setUp() { service = new QuotationService(quotes, enquiries, users, log); }

    private AppUser customerWithId(long id) {
        AppUser c = mock(AppUser.class);
        when(c.getId()).thenReturn(id);
        return c;
    }

    private static Quotation quote(QuotationStatus status, LocalDate validUntil) {
        Quotation q = new Quotation();
        q.setStatus(status);
        q.setValidUntil(validUntil);
        return q;
    }

    @Test
    void customerCannotDecideOnSomeoneElsesQuotation() {
        AppUser c = customerWithId(5L);
        when(users.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(c));
        when(quotes.findByIdAndEnquiryCustomerId(9L, 5L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.decide("a@example.com", 9L, new DecisionRequest(Decision.ACCEPT, null)));
    }

    @Test
    void draftQuotationIsInvisibleToTheCustomer() {
        AppUser c = customerWithId(5L);
        when(users.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(c));
        when(quotes.findByIdAndEnquiryCustomerId(9L, 5L)).thenReturn(Optional.of(quote(QuotationStatus.DRAFT, LocalDate.now().plusDays(5))));
        assertThrows(NotFoundException.class, () -> service.decide("a@example.com", 9L, new DecisionRequest(Decision.ACCEPT, null)));
    }

    @Test
    void expiredQuotationCannotBeAccepted() {
        AppUser c = customerWithId(5L);
        when(users.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(c));
        when(quotes.findByIdAndEnquiryCustomerId(9L, 5L)).thenReturn(Optional.of(quote(QuotationStatus.SENT, LocalDate.now().minusDays(1))));
        ConflictException ex = assertThrows(ConflictException.class, () -> service.decide("a@example.com", 9L, new DecisionRequest(Decision.ACCEPT, null)));
        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    void alreadyDecidedQuotationCannotBeDecidedAgain() {
        AppUser c = customerWithId(5L);
        when(users.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(c));
        when(quotes.findByIdAndEnquiryCustomerId(9L, 5L)).thenReturn(Optional.of(quote(QuotationStatus.ACCEPTED, LocalDate.now().plusDays(5))));
        assertThrows(ConflictException.class, () -> service.decide("a@example.com", 9L, new DecisionRequest(Decision.REJECT, "no")));
    }

    @Test
    void onlyADraftCanBeSent() {
        when(quotes.findById(1L)).thenReturn(Optional.of(quote(QuotationStatus.SENT, LocalDate.now().plusDays(5))));
        assertThrows(ConflictException.class, () -> service.send(1L, "admin@test.local"));
    }

    @Test
    void sentQuotationCannotBeEditedOnlyRevised() {
        when(quotes.findById(2L)).thenReturn(Optional.of(quote(QuotationStatus.SENT, LocalDate.now().plusDays(5))));
        assertThrows(ConflictException.class, () -> service.update(2L, null, "admin@test.local"));
    }
}
