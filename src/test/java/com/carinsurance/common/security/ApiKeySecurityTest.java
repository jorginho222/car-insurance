package com.carinsurance.common.security;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.carinsurance.policy.PolicyController;
import com.carinsurance.policy.PolicyService;
import com.carinsurance.quotation.QuotationController;
import com.carinsurance.quotation.QuotationService;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({QuotationController.class, PolicyController.class})
@Import(SecurityConfig.class)
class ApiKeySecurityTest {

    private static final String QUOTATIONS = "/api/v1/quotations/all";
    private static final String POLICIES = "/api/v1/policies/all";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QuotationService quotationService;

    @MockitoBean
    private PolicyService policyService;

    @ParameterizedTest
    @ValueSource(strings = {QUOTATIONS, POLICIES})
    void rejectsMissingKey(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "ApiKey"))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(head(path)).andExpect(status().isUnauthorized());
        verifyNoInteractions(quotationService, policyService);
    }

    @ParameterizedTest
    @ValueSource(strings = {QUOTATIONS, POLICIES})
    void rejectsWrongKey(String path) throws Exception {
        mockMvc.perform(get(path).header(ApiKeyTestData.HEADER, "wrong")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(path).header(ApiKeyTestData.HEADER, "")).andExpect(status().isUnauthorized());
        verifyNoInteractions(quotationService, policyService);
    }

    @ParameterizedTest
    @ValueSource(strings = {QUOTATIONS, POLICIES})
    void acceptsEveryActiveKeyOfTheClient(String path) throws Exception {
        given(quotationService.findAll()).willReturn(List.of());
        given(policyService.findAll()).willReturn(List.of());

        mockMvc.perform(get(path).header(ApiKeyTestData.HEADER, ApiKeyTestData.KEY))
                .andExpect(status().isOk());
        mockMvc.perform(get(path).header(ApiKeyTestData.HEADER, ApiKeyTestData.NEXT_KEY))
                .andExpect(status().isOk());
    }

    @Test
    void otherEndpointsNeedNoKey() throws Exception {
        mockMvc.perform(get("/api/v1/quotations/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/policies/1").header(ApiKeyTestData.HEADER, "wrong"))
                .andExpect(status().isOk());
        // 400 from the validation: the POST reached the controller without a key or a CSRF token.
        mockMvc.perform(post("/api/v1/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    /** What the app gets when the environment variable with the hashes is not set. */
    @Nested
    @TestPropertySource(properties = "api-key.clients.reports-mcp=")
    class WithoutConfiguredKeys {

        @ParameterizedTest
        @ValueSource(strings = {QUOTATIONS, POLICIES})
        void rejectsEveryKey(String path) throws Exception {
            mockMvc.perform(get(path).header(ApiKeyTestData.HEADER, ApiKeyTestData.KEY))
                    .andExpect(status().isUnauthorized());
            mockMvc.perform(get(path).header(ApiKeyTestData.HEADER, "")).andExpect(status().isUnauthorized());
        }
    }
}
