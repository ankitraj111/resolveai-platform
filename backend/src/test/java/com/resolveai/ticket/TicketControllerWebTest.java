package com.resolveai.ticket;

import com.resolveai.ai.AiServiceException;
import com.resolveai.common.Enums;
import com.resolveai.config.CorsConfig;
import com.resolveai.config.SecurityConfig;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.JwtAuthenticationFilter;
import com.resolveai.security.JwtProperties;
import com.resolveai.security.JwtService;
import com.resolveai.security.RestAccessDeniedHandler;
import com.resolveai.security.RestAuthenticationEntryPoint;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = TicketController.class,
        excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class
)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
@EnableConfigurationProperties(JwtProperties.class)
class TicketControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private TicketService ticketService;

    @Test
    void viewerCanReadTicketsButGets403OnCreateTicket() throws Exception {
        String viewerToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "viewer@acme.com", Enums.Role.VIEWER)
        );

        when(ticketService.listTickets(anyInt(), anyInt(), any(), any(), any(), any()))
                .thenReturn(new TicketDtos.PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Need help",
                                  "description": "Issue details",
                                  "customerName": "Priya",
                                  "customerEmail": "priya@example.com"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void agentCanCreateTicketAndReceives201() throws Exception {
        String agentToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "agent@acme.com", Enums.Role.AGENT)
        );
        UUID ticketId = UUID.randomUUID();
        when(ticketService.createTicket(any())).thenReturn(
                new TicketDtos.TicketSummary(
                        ticketId,
                        "Payment issue",
                        "Deducted twice",
                        "Priya",
                        "priya@example.com",
                        null,
                        Enums.Priority.MEDIUM,
                        Enums.TicketStatus.OPEN,
                        Enums.ReviewStatus.NOT_REQUIRED,
                        Enums.AnalysisStatus.PENDING,
                        null,
                        Instant.now(),
                        Instant.now()
                )
        );

        mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Payment issue",
                                  "description": "Deducted twice",
                                  "customerName": "Priya",
                                  "customerEmail": "priya@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ticketId.toString()))
                .andExpect(jsonPath("$.analysisStatus").value("PENDING"));
    }

    @Test
    void returns503WhenOpenAiKeyIsNotConfigured() throws Exception {
        String agentToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "agent@acme.com", Enums.Role.AGENT)
        );
        UUID ticketId = UUID.randomUUID();
        when(ticketService.getTicket(ticketId))
                .thenThrow(new AiServiceException("AI API key is not configured"));

        mockMvc.perform(get("/api/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_NOT_CONFIGURED"))
                .andExpect(jsonPath("$.message").value("AI draft generation is unavailable because the AI API key is not configured on the server."));
    }

    @Test
    void enforcesRbacAndAddsAgentMessage() throws Exception {
        String viewerToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "viewer@acme.com", Enums.Role.VIEWER)
        );
        String agentToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "agent@acme.com", Enums.Role.AGENT)
        );
        UUID ticketId = UUID.randomUUID();
        UUID msgId = UUID.randomUUID();
        when(ticketService.addMessage(any(), any())).thenReturn(
                new TicketDtos.MessageDto(msgId, "AGENT", "Agent One", "Refund initiated.", Instant.now())
        );

        mockMvc.perform(post("/api/tickets/" + ticketId + "/messages")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Attempt\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/tickets/" + ticketId + "/messages")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Refund initiated.\",\"senderType\":\"AGENT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderType").value("AGENT"))
                .andExpect(jsonPath("$.senderName").value("Agent One"));
    }
}
