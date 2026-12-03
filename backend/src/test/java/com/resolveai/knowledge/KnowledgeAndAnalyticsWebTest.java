package com.resolveai.knowledge;

import com.resolveai.ai.CopilotController;
import com.resolveai.ai.CopilotDtos;
import com.resolveai.ai.CopilotService;
import com.resolveai.analytics.AnalyticsController;
import com.resolveai.analytics.AnalyticsDtos;
import com.resolveai.analytics.AnalyticsService;
import com.resolveai.common.Enums;
import com.resolveai.common.VectorSqlHelper;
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
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {KnowledgeController.class, CopilotController.class, AnalyticsController.class},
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
class KnowledgeAndAnalyticsWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private KnowledgeService knowledgeService;

    @MockBean
    private CopilotService copilotService;

    @MockBean
    private AnalyticsService analyticsService;

    @Test
    void viewerBlockedFromDeletingDocsAndGeneratingDrafts() throws Exception {
        String viewerToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "viewer@acme.com", Enums.Role.VIEWER)
        );

        mockMvc.perform(delete("/api/knowledge/documents/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/tickets/" + UUID.randomUUID() + "/generate-response")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void agentCanReadAnalyticsAndGenerateDraft() throws Exception {
        String agentToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "agent@acme.com", Enums.Role.AGENT)
        );
        UUID ticketId = UUID.randomUUID();
        UUID genId = UUID.randomUUID();

        when(analyticsService.getOverview()).thenReturn(
                new AnalyticsDtos.AnalyticsOverview(12, 4, 8, 1, Map.of("OPEN", 4L), Map.of("NEGATIVE", 5L))
        );
        when(copilotService.generateDraft(ticketId)).thenReturn(
                new CopilotDtos.AiGenerationDto(
                        genId, "gpt-4o-mini", "Draft text", Enums.GenerationStatus.DRAFT, List.of(), null, null, Instant.now()
                )
        );

        mockMvc.perform(get("/api/analytics/overview").header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTickets").value(12))
                .andExpect(jsonPath("$.needsReviewTickets").value(1));

        mockMvc.perform(post("/api/tickets/" + ticketId + "/generate-response")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(genId.toString()))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void vectorLiteralFormatterHandlesValidAndEmptyVectors() {
        assertThat(VectorSqlHelper.toPgVectorLiteral(List.of(0.1, -0.25, 0.5))).isEqualTo("[0.1,-0.25,0.5]");
        assertThatThrownBy(() -> VectorSqlHelper.toPgVectorLiteral(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
