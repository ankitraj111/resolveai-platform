package com.resolveai.ticket;

import com.resolveai.ai.MlPredictionRepository;
import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.customer.Customer;
import com.resolveai.customer.CustomerRepository;
import com.resolveai.message.Message;
import com.resolveai.message.MessageRepository;
import com.resolveai.organization.Membership;
import com.resolveai.organization.MembershipRepository;
import com.resolveai.organization.Organization;
import com.resolveai.user.User;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceAndIsolationTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private MembershipRepository membershipRepository;
    @Mock
    private MlPredictionRepository predictionRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private TicketAnalysisService analysisService;

    private TicketService ticketService;
    private UUID orgA;
    private UUID userA;

    @BeforeEach
    void setUp() {
        orgA = UUID.randomUUID();
        userA = UUID.randomUUID();
        TenantContext.set(new AuthenticatedUser(userA, orgA, "agent@orga.com", Enums.Role.AGENT));
        ticketService = new TicketService(
                ticketRepository,
                customerRepository,
                messageRepository,
                membershipRepository,
                predictionRepository,
                auditLogService,
                eventPublisher,
                analysisService
        );
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void createTicketReturnsPendingAndPublishesEventWithinTenant() {
        when(customerRepository.findByOrganizationIdAndEmailIgnoreCase(orgA, "priya@example.com"))
                .thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });

        var created = ticketService.createTicket(new TicketDtos.CreateTicketRequest(
                "Payment deducted",
                "Charged twice on checkout",
                "Priya",
                "Priya@Example.com"
        ));

        assertThat(created.status()).isEqualTo(Enums.TicketStatus.OPEN);
        assertThat(created.analysisStatus()).isEqualTo(Enums.AnalysisStatus.PENDING);
        verify(messageRepository).save(any(Message.class));

        ArgumentCaptor<TicketCreatedEvent> eventCaptor = ArgumentCaptor.forClass(TicketCreatedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().organizationId()).isEqualTo(orgA);
        assertThat(eventCaptor.getValue().ticketId()).isEqualTo(created.id());
    }

    @Test
    void deniesCrossTenantTicketLookup() {
        UUID foreignTicketId = UUID.randomUUID();
        when(ticketRepository.findByIdAndOrganizationId(foreignTicketId, orgA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getTicket(foreignTicketId))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void blocksAssigningUserFromAnotherOrganization() {
        UUID ticketId = UUID.randomUUID();
        UUID foreignUserId = UUID.randomUUID();
        Ticket ownTicket = new Ticket(orgA, new Customer(orgA, "Priya", "priya@example.com"), "T", "D");
        ownTicket.setId(ticketId);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgA)).thenReturn(Optional.of(ownTicket));
        when(membershipRepository.findByOrganizationIdAndUserId(orgA, foreignUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.assignTicket(ticketId, new TicketDtos.AssignTicketRequest(foreignUserId)))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo("MEMBER_NOT_FOUND");
    }

    @Test
    void resolvingSetsResolvedAtAndReopeningClearsIt() {
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(orgA, new Customer(orgA, "Priya", "priya@example.com"), "T", "D");
        ticket.setId(ticketId);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgA)).thenReturn(Optional.of(ticket));
        when(predictionRepository.findFirstByOrganizationIdAndTicketIdOrderByCreatedAtDesc(orgA, ticketId))
                .thenReturn(Optional.empty());

        var resolved = ticketService.updateStatus(
                ticketId,
                new TicketDtos.UpdateStatusRequest(Enums.TicketStatus.RESOLVED, "Gateway settlement confirmed.")
        );
        assertThat(resolved.status()).isEqualTo(Enums.TicketStatus.RESOLVED);
        assertThat(resolved.resolvedAt()).isNotNull();
        assertThat(resolved.resolutionNote()).isEqualTo("Gateway settlement confirmed.");

        var reopened = ticketService.updateStatus(
                ticketId,
                new TicketDtos.UpdateStatusRequest(Enums.TicketStatus.IN_PROGRESS, null)
        );
        assertThat(reopened.resolvedAt()).isNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void listTicketsBuildsSpecificationWithOptionalFiltersSafely() {
        Ticket ticket = new Ticket(orgA, new Customer(orgA, "Priya", "priya@example.com"), "Billing", "Double charge");
        ticket.setId(UUID.randomUUID());
        when(ticketRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ticket)));

        var page = ticketService.listTickets(0, 10, null, null, null, null);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).hasSize(1);

        var filtered = ticketService.listTickets(0, 10, Enums.TicketStatus.OPEN, Enums.Priority.HIGH, " Refund ", " charge ");
        assertThat(filtered.content()).hasSize(1);
    }

    @Test
    void addsAndListsMessagesWithinTenantAndRejectsInvalidSenderType() {
        UUID ticketId = UUID.randomUUID();
        Customer customer = new Customer(orgA, "Priya", "priya@example.com");
        Ticket ticket = new Ticket(orgA, customer, "Refund inquiry", "Charged twice");
        ticket.setId(ticketId);

        User agent = new User("agent@orga.com", "hash", "Agent A");
        agent.setId(userA);
        Membership membership = new Membership(new Organization("Org A", "FREE", 100), agent, Enums.Role.AGENT);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgA)).thenReturn(Optional.of(ticket));
        when(membershipRepository.findByOrganizationIdAndUserId(orgA, userA)).thenReturn(Optional.of(membership));
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> inv.getArgument(0));

        var added = ticketService.addMessage(ticketId, new TicketDtos.CreateMessageRequest("Checking settlement status.", "INTERNAL_NOTE"));
        assertThat(added.senderType()).isEqualTo("INTERNAL_NOTE");
        assertThat(added.senderName()).isEqualTo("Agent A");
        assertThat(added.content()).isEqualTo("Checking settlement status.");

        assertThatThrownBy(() -> ticketService.addMessage(ticketId, new TicketDtos.CreateMessageRequest("Hi", "CUSTOMER")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getCode())
                .isEqualTo("INVALID_SENDER_TYPE");
    }
}
