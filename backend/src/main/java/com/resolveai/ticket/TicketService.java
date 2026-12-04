package com.resolveai.ticket;

import com.resolveai.ai.MlPrediction;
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
import com.resolveai.security.TenantContext;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Multi-tenant ticket management service enforcing strict JWT-derived {@code organizationId} isolation.
 */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CustomerRepository customerRepository;
    private final MessageRepository messageRepository;
    private final MembershipRepository membershipRepository;
    private final MlPredictionRepository predictionRepository;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final TicketAnalysisService analysisService;

    public TicketService(
            TicketRepository ticketRepository,
            CustomerRepository customerRepository,
            MessageRepository messageRepository,
            MembershipRepository membershipRepository,
            MlPredictionRepository predictionRepository,
            AuditLogService auditLogService,
            ApplicationEventPublisher eventPublisher,
            TicketAnalysisService analysisService
    ) {
        this.ticketRepository = ticketRepository;
        this.customerRepository = customerRepository;
        this.messageRepository = messageRepository;
        this.membershipRepository = membershipRepository;
        this.predictionRepository = predictionRepository;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
        this.analysisService = analysisService;
    }

    @Transactional
    public TicketDtos.TicketSummary createTicket(TicketDtos.CreateTicketRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();
        String email = request.customerEmail().trim().toLowerCase(Locale.ROOT);

        Customer customer = customerRepository.findByOrganizationIdAndEmailIgnoreCase(orgId, email)
                .orElseGet(() -> customerRepository.save(new Customer(orgId, request.customerName().trim(), email)));

        Ticket ticket = ticketRepository.save(
                new Ticket(orgId, customer, request.title().trim(), request.description().trim())
        );

        messageRepository.save(
                new Message(orgId, ticket.getId(), customer.getId(), "CUSTOMER", ticket.getDescription())
        );

        auditLogService.record(orgId, actorUserId, "TICKET_CREATED", "TICKET", ticket.getId(), Map.of());
        eventPublisher.publishEvent(new TicketCreatedEvent(orgId, ticket.getId()));
        return TicketDtos.TicketSummary.from(ticket);
    }

    @Transactional(readOnly = true)
    public TicketDtos.PageResponse<TicketDtos.TicketSummary> listTickets(
            int page,
            int size,
            Enums.TicketStatus status,
            Enums.Priority priority,
            String category,
            String search
    ) {
        UUID orgId = TenantContext.requireOrganizationId();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        String normalizedCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;

        Specification<Ticket> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("organizationId"), orgId));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (normalizedCategory != null) {
                predicates.add(cb.equal(cb.lower(root.get("category")), normalizedCategory.toLowerCase(Locale.ROOT)));
            }
            if (normalizedSearch != null) {
                String pattern = "%" + normalizedSearch.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Ticket> result = ticketRepository.findAll(spec, pageable);
        List<TicketDtos.TicketSummary> content = result.getContent().stream()
                .map(TicketDtos.TicketSummary::from)
                .toList();
        return new TicketDtos.PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public TicketDtos.TicketDetail getTicket(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return toDetail(findTenantTicket(ticketId, orgId), orgId);
    }

    @Transactional
    public TicketDtos.TicketDetail updateTicket(UUID ticketId, TicketDtos.UpdateTicketRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        Ticket ticket = findTenantTicket(ticketId, orgId);

        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description().trim());
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        if (request.category() != null && !request.category().isBlank()) {
            ticket.setCategory(request.category().trim());
        }
        ticketRepository.save(ticket);
        return toDetail(ticket, orgId);
    }

    @Transactional
    public TicketDtos.TicketDetail updateStatus(UUID ticketId, TicketDtos.UpdateStatusRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();
        Ticket ticket = findTenantTicket(ticketId, orgId);

        ticket.setStatus(request.status());
        if (request.resolutionNote() != null) {
            ticket.setResolutionNote(request.resolutionNote().trim());
        }
        if (request.status() == Enums.TicketStatus.RESOLVED || request.status() == Enums.TicketStatus.CLOSED) {
            if (ticket.getResolvedAt() == null) {
                ticket.setResolvedAt(Instant.now());
            }
        } else {
            ticket.setResolvedAt(null);
        }

        ticketRepository.save(ticket);
        auditLogService.record(
                orgId,
                actorUserId,
                "TICKET_STATUS_UPDATED",
                "TICKET",
                ticket.getId(),
                Map.of("status", request.status().name())
        );
        return toDetail(ticket, orgId);
    }

    @Transactional
    public TicketDtos.TicketDetail assignTicket(UUID ticketId, TicketDtos.AssignTicketRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();
        Ticket ticket = findTenantTicket(ticketId, orgId);

        // Enforce tenant boundary: assignee MUST belong to the exact same organization
        Membership membership = membershipRepository
                .findByOrganizationIdAndUserId(orgId, request.assignedUserId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MEMBER_NOT_FOUND",
                        "Assignee does not belong to this organization"
                ));

        ticket.setAssignedUser(membership.getUser());
        ticketRepository.save(ticket);
        auditLogService.record(
                orgId,
                actorUserId,
                "TICKET_ASSIGNED",
                "TICKET",
                ticket.getId(),
                Map.of("assignedUserId", request.assignedUserId().toString())
        );
        return toDetail(ticket, orgId);
    }

    @Transactional(readOnly = true)
    public void triggerAnalysis(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        Ticket ticket = findTenantTicket(ticketId, orgId);
        if (ticket.getAnalysisStatus() != Enums.AnalysisStatus.PROCESSING) {
            analysisService.triggerManualReanalysis(orgId, ticketId);
        }
    }

    @Transactional(readOnly = true)
    public List<TicketDtos.MlPredictionDto> listPredictions(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        findTenantTicket(ticketId, orgId);
        return predictionRepository.findAllByOrganizationIdAndTicketIdOrderByCreatedAtDesc(orgId, ticketId)
                .stream()
                .map(TicketDtos.MlPredictionDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TicketDtos.MessageDto> listMessages(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        Ticket ticket = findTenantTicket(ticketId, orgId);
        Map<UUID, String> memberNames = membershipRepository.findAllByOrganizationIdOrderByCreatedAtAsc(orgId)
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        m -> m.getUser().getId(),
                        m -> m.getUser().getFullName(),
                        (a, b) -> a
                ));
        return messageRepository.findAllByOrganizationIdAndTicketIdOrderByCreatedAtAsc(orgId, ticketId)
                .stream()
                .map(m -> toMessageDto(m, ticket, memberNames))
                .toList();
    }

    @Transactional
    public TicketDtos.MessageDto addMessage(UUID ticketId, TicketDtos.CreateMessageRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();
        Ticket ticket = findTenantTicket(ticketId, orgId);

        String senderType = normalizeSenderType(request.senderType());
        Message saved = messageRepository.save(
                new Message(orgId, ticket.getId(), actorUserId, senderType, request.content().trim())
        );

        auditLogService.record(
                orgId,
                actorUserId,
                "TICKET_MESSAGE_ADDED",
                "TICKET",
                ticket.getId(),
                Map.of("senderType", senderType)
        );

        String senderName = membershipRepository.findByOrganizationIdAndUserId(orgId, actorUserId)
                .map(m -> m.getUser().getFullName())
                .orElse("Support Agent");
        return new TicketDtos.MessageDto(
                saved.getId(),
                saved.getSenderType(),
                senderName,
                saved.getContent(),
                saved.getCreatedAt()
        );
    }

    private static String normalizeSenderType(String raw) {
        if (raw == null || raw.isBlank()) {
            return "AGENT";
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if (!"AGENT".equals(upper) && !"INTERNAL_NOTE".equals(upper)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SENDER_TYPE",
                    "Sender type must be AGENT or INTERNAL_NOTE"
            );
        }
        return upper;
    }

    private static TicketDtos.MessageDto toMessageDto(
            Message message,
            Ticket ticket,
            Map<UUID, String> memberNames
    ) {
        String senderName;
        if ("CUSTOMER".equalsIgnoreCase(message.getSenderType())) {
            senderName = ticket.getCustomer().getName();
        } else if (message.getSenderId() != null) {
            senderName = memberNames.getOrDefault(message.getSenderId(), "Support Agent");
        } else {
            senderName = "Support Agent";
        }
        return new TicketDtos.MessageDto(
                message.getId(),
                message.getSenderType(),
                senderName,
                message.getContent(),
                message.getCreatedAt()
        );
    }

    private Ticket findTenantTicket(UUID ticketId, UUID orgId) {
        return ticketRepository.findByIdAndOrganizationId(ticketId, orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Ticket not found"));
    }

    private TicketDtos.TicketDetail toDetail(Ticket ticket, UUID orgId) {
        MlPrediction latest = predictionRepository
                .findFirstByOrganizationIdAndTicketIdOrderByCreatedAtDesc(orgId, ticket.getId())
                .orElse(null);
        return TicketDtos.TicketDetail.from(ticket, latest);
    }
}
