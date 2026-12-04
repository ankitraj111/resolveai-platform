package com.resolveai.organization;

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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AdminController.class,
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
class AdminControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private AdminService adminService;

    @Test
    void rejectsNonAdminRolesWith403() throws Exception {
        String agentToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "agent@acme.com", Enums.Role.AGENT)
        );
        String viewerToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "viewer@acme.com", Enums.Role.VIEWER)
        );

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/admin/members")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"User\",\"email\":\"u@acme.com\",\"password\":\"StrongPass@1\",\"role\":\"VIEWER\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsAdminToCreateMemberAndReadAuditLogs() throws Exception {
        String adminToken = jwtService.generateToken(
                new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "admin@acme.com", Enums.Role.ADMIN)
        );
        UUID memberId = UUID.randomUUID();
        when(adminService.addMember(any())).thenReturn(
                new OrganizationDtos.OrganizationMember(memberId, "Riya Support", "riya@acme.com", Enums.Role.AGENT, Instant.now())
        );
        when(adminService.listAuditLogs()).thenReturn(List.of(
                new OrganizationDtos.AuditLogEntry(UUID.randomUUID(), "admin@acme.com", "MEMBER_ADDED", "USER", memberId, Instant.now())
        ));

        mockMvc.perform(post("/api/admin/members")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Riya Support\",\"email\":\"riya@acme.com\",\"password\":\"StrongPass@1\",\"role\":\"AGENT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("riya@acme.com"))
                .andExpect(jsonPath("$.role").value("AGENT"));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("MEMBER_ADDED"));
    }
}
