package com.djam.leadsapi.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.djam.leadsapi.admin.AdminController;
import com.djam.leadsapi.admin.AdminService;
import com.djam.leadsapi.advisor.AdvisorRole;
import com.djam.leadsapi.auth.AuthenticatedAdvisor;
import com.djam.leadsapi.common.error.GlobalExceptionHandler;
import com.djam.leadsapi.common.web.CorrelationIdFilter;
import com.djam.leadsapi.config.RateLimitFilter;
import com.djam.leadsapi.config.SecurityConfig;
import com.djam.leadsapi.lead.Lead;
import com.djam.leadsapi.lead.LeadController;
import com.djam.leadsapi.lead.LeadDtos.CursorPageResponse;
import com.djam.leadsapi.lead.LeadDtos.PreferredChannel;
import com.djam.leadsapi.lead.LeadService;
import com.djam.leadsapi.lead.LeadStreamHub;
import com.djam.leadsapi.market.CoverageTier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Fast Spring Boot 4 WebMvc slice test (@WebMvcTest + @MockitoBean + Spring Security jwt())
 * validating HTTP security boundaries, @Valid RFC 7807 field violations, headers, and CSV streaming
 * in milliseconds without starting JPA, Flyway, or Docker/Testcontainers.
 */
@WebMvcTest(controllers = {AdminController.class, LeadController.class})
@Import({SecurityConfig.class, RateLimitFilter.class, CorrelationIdFilter.class, GlobalExceptionHandler.class})
class WebMvcSecurityAndValidationSliceTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID ADVISOR_ID = UUID.fromString("22222222-0000-4000-8000-000000000001");
    private static final UUID SUPERVISOR_ID = UUID.fromString("22222222-0000-4000-8000-000000000003");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminService adminService;

    @MockitoBean
    private LeadService leadService;

    @MockitoBean
    private LeadStreamHub leadStreamHub;

    @Test
    void enforcesRfc7807OnUnauthenticatedAndInsufficientRoleCalls() throws Exception {
        mockMvc.perform(get("/api/v1/admin/advisors"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:authentication-required"));

        mockMvc.perform(get("/api/v1/admin/advisors").with(mockJwt(ADVISOR_ID, AdvisorRole.ADVISOR)))
                .andExpect(status().isForbidden())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:access-denied"));
    }

    @Test
    void returns422ProblemDetailWithSortedFieldViolationsOnInvalidAdminPayload() throws Exception {
        mockMvc.perform(post("/api/v1/admin/advisors")
                        .with(mockJwt(SUPERVISOR_ID, AdvisorRole.SUPERVISOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "not-an-email",
                                  "fullName": "A",
                                  "password": "short",
                                  "role": "ADVISOR",
                                  "primaryCountryCode": "BENIN"
                                }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:validation-error"))
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors[0].field").value("email"))
                .andExpect(jsonPath("$.errors[1].field").value("fullName"))
                .andExpect(jsonPath("$.errors[2].field").value("password"))
                .andExpect(jsonPath("$.errors[3].field").value("primaryCountryCode"));
    }

    @Test
    void bindsJwtTenantClaimsIntoAuthenticatedAdvisorOnLeadQueueSlice() throws Exception {
        when(leadService.listLeads(any(AuthenticatedAdvisor.class), eq("BJ"), any(), eq(true), eq(false), eq("229"), any(), eq(15)))
                .thenReturn(new CursorPageResponse<>(List.of(), null, false));

        mockMvc.perform(get("/api/v1/leads")
                        .with(mockJwt(ADVISOR_ID, AdvisorRole.ADVISOR))
                        .param("countryCode", "BJ")
                        .param("assignedToMe", "true")
                        .param("q", "229")
                        .param("limit", "15"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.hasMore").value(false));

        verify(leadService).listLeads(
                eq(new AuthenticatedAdvisor(
                        ADVISOR_ID, TENANT_ID, "sante-malin", "staff@sante-malin.local",
                        "Test Staff", AdvisorRole.ADVISOR, "BJ")),
                eq("BJ"), eq(null), eq(true), eq(false), eq("229"), eq(null), eq(15));
    }

    @Test
    void neutralizesAllSpreadsheetFormulaInjectionPrefixesDuringCsvStreaming() throws Exception {
        Instant now = Instant.parse("2026-12-08T09:00:00Z");
        UUID tariffId = UUID.fromString("11111111-0001-4000-8000-000000000002");

        Lead eqLead = Lead.createNew(TENANT_ID, "t1", "BJ", tariffId, CoverageTier.BALANCED, "XOF",
                "=SUM(1,2)", "+2290166000001", PreferredChannel.WHATSAPP, null, (short) 1990, (short) 0,
                new BigDecimal("18000"), null, now);
        Lead atLead = Lead.createNew(TENANT_ID, "t2", "BJ", tariffId, CoverageTier.BALANCED, "XOF",
                "@IMPORTXML()", "+2290166000002", PreferredChannel.PHONE_CALL, null, (short) 1990, (short) 0,
                new BigDecimal("18000"), null, now);
        atLead.claimForAdvisor(ADVISOR_ID, now);

        when(adminService.leadsForExport(any(), eq("BJ"), eq(null))).thenReturn(List.of(eqLead, atLead));
        when(adminService.advisorNameIndex(any())).thenReturn(Map.of(ADVISOR_ID, "+MaliciousAdvisor"));

        String csv = mockMvc.perform(get("/api/v1/admin/leads/export.csv")
                        .with(mockJwt(SUPERVISOR_ID, AdvisorRole.SUPERVISOR))
                        .param("countryCode", "BJ"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(csv)
                .contains("'=SUM(1,2)")
                .contains("'@IMPORTXML()")
                .contains("'+MaliciousAdvisor");
    }

    private static JwtRequestPostProcessor mockJwt(UUID subjectId, AdvisorRole role) {
        return jwt()
                .jwt(builder -> builder
                        .subject(subjectId.toString())
                        .claim("tid", TENANT_ID.toString())
                        .claim("tSlug", "sante-malin")
                        .claim("email", "staff@sante-malin.local")
                        .claim("name", "Test Staff")
                        .claim("role", role.name())
                        .claim("market", "BJ"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
