package com.resolveai.auth;

import com.resolveai.common.Enums;
import com.resolveai.config.CorsConfig;
import com.resolveai.config.SecurityConfig;
import com.resolveai.organization.MembershipRepository;
import com.resolveai.organization.Organization;
import com.resolveai.organization.OrganizationController;
import com.resolveai.organization.OrganizationRepository;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.JwtAuthenticationFilter;
import com.resolveai.security.JwtProperties;
import com.resolveai.security.JwtService;
import com.resolveai.security.RestAccessDeniedHandler;
import com.resolveai.security.RestAuthenticationEntryPoint;
import com.resolveai.security.TenantContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {AuthController.class, OrganizationController.class},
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
class AuthAndSecurityWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private AuthService authService;

    @MockBean
    private OrganizationRepository organizationRepository;

    @MockBean
    private MembershipRepository membershipRepository;

    @Test
    void protectedEndpointsRejectMissingOrInvalidJwtWith401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/organizations/current")
                        .header("Authorization", "Bearer bad.jwt.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void registerValidatesInputAndReturns201() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"organizationName\":\"\",\"fullName\":\"\",\"email\":\"bad\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        UUID orgId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        var userResp = new AuthDtos.AuthUserResponse(userId, orgId, "ankit@acme.com", "Ankit", "Acme", Enums.Role.ADMIN);
        when(authService.register(any(), any())).thenReturn(new AuthDtos.AuthResponse("jwt-token", userResp));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"organizationName\":\"Acme\",\"fullName\":\"Ankit\",\"email\":\"ankit@acme.com\",\"password\":\"StrongPass1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.user.role").value("ADMIN"));
    }

    @Test
    void authenticatedOrgEndpointUsesJwtTenantContextAndClearsAfterRequest() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(userId, orgId, "admin@acme.com", Enums.Role.ADMIN);
        String token = jwtService.generateToken(principal);

        Organization org = new Organization("Acme Support", "FREE", 100);
        org.setId(orgId);
        when(organizationRepository.findById(eq(orgId))).thenReturn(Optional.of(org));

        mockMvc.perform(get("/api/organizations/current")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orgId.toString()))
                .andExpect(jsonPath("$.name").value("Acme Support"))
                .andExpect(jsonPath("$.dailyAiQuota").value(100));

        assertThat(TenantContext.getCurrentUser()).isEmpty();
    }
}
