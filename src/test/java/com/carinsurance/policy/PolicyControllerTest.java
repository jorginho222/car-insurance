package com.carinsurance.policy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.carinsurance.common.exception.ConflictException;
import com.carinsurance.common.exception.ResourceNotFoundException;
import com.carinsurance.common.security.ApiKeyTestData;
import com.carinsurance.common.security.SecurityConfig;
import com.carinsurance.policy.dto.PolicyResponse;
import com.carinsurance.policy.dto.PolicySummary;
import com.carinsurance.quotation.Plan;
import com.carinsurance.vehicle.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PolicyController.class)
@Import(SecurityConfig.class)
class PolicyControllerTest {

    private static final String BASE = "/api/v1/policies";
    private static final LocalDate VALID_FROM = LocalDate.of(2026, 12, 1);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PolicyService service;

    private static PolicyResponse response(long id) {
        return new PolicyResponse(
                id,
                "AU-2026-0000001",
                VALID_FROM,
                VALID_FROM.plusYears(1),
                new PolicyResponse.Quotation(7L, "Q-2026-000007"),
                null,
                null,
                PaymentMethod.CBU,
                null,
                null,
                null,
                Instant.now());
    }

    private static String body(String licensePlate, String engineNumber, String chassisNumber) {
        return PolicyTestData.json(
                7L, 72L, 12, VALID_FROM, "30123456", "jane@example.com", licensePlate, engineNumber, chassisNumber);
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        given(service.create(any())).willReturn(response(9L));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("AB 123 CD", "ENG-12345", "8AP17000000123456")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/policies/9"))
                .andExpect(jsonPath("$.number").value("AU-2026-0000001"))
                .andExpect(jsonPath("$.validTo").value("2027-12-01"))
                .andExpect(jsonPath("$.quotation.code").value("Q-2026-000007"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC123", "abc-123", "AB123CD", "ab 123 cd", "123ABC", "A123BCD"})
    void acceptsArgentinePlates(String plate) throws Exception {
        given(service.create(any())).willReturn(response(9L));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(plate, "ENG-12345", "8AP17000000123456")))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"AB12CD", "ABCD123", "AB-123-C", "AB_123_CD", "1234567"})
    void rejectsInvalidPlates(String plate) throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(plate, "ENG-12345", "8AP17000000123456")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.licensePlate").exists());
        verify(service, never()).create(any());
    }

    @Test
    void rejectsInvalidEngineAndChassisNumbers() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("AB123CD", "E1", "8AP1700000012345O")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.engineNumber").exists())
                .andExpect(jsonPath("$.errors.chassisNumber").exists());
    }

    @Test
    void rejectsMissingFields() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quotationId").exists())
                .andExpect(jsonPath("$.errors.planId").exists())
                .andExpect(jsonPath("$.errors.installments").exists())
                .andExpect(jsonPath("$.errors.paymentMethod").exists())
                .andExpect(jsonPath("$.errors.validFrom").exists())
                .andExpect(jsonPath("$.errors.documentNumber").exists())
                .andExpect(jsonPath("$.errors.street").exists())
                .andExpect(jsonPath("$.errors.licensePlate").exists());
    }

    @Test
    void acceptsAnExistingInsuredWithoutTheirData() throws Exception {
        given(service.create(any())).willReturn(response(9L));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PolicyTestData.jsonForInsured(7L, 72L, 12, VALID_FROM, 3L, "AB123CD")))
                .andExpect(status().isCreated());
        verify(service).create(argThat(request -> request.insuredId() == 3L && request.firstName() == null));
    }

    @Test
    void rejectsInsuredDataTogetherWithAnExistingInsured() throws Exception {
        String body = body("AB123CD", "ENG-12345", "8AP17000000123456")
                .replace("\"quotationId\": 7,", "\"quotationId\": 7, \"insuredId\": 3,");

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("must be left out when insuredId is given"))
                .andExpect(jsonPath("$.errors.documentNumber").value("must be left out when insuredId is given"))
                .andExpect(jsonPath("$.errors.licenseIssueDate").value("must be left out when insuredId is given"));
        verify(service, never()).create(any());
    }

    @Test
    void rejectsPartialInsuredDataWithoutAnExistingInsured() throws Exception {
        String body = body("AB123CD", "ENG-12345", "8AP17000000123456")
                .replace("\"firstName\": \"Jane\"", "\"firstName\": \" \"")
                .replace("\"licenseIssueDate\": \"2010-06-01\",", "");

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors.firstName").value("must not be blank when insuredId is not given"))
                .andExpect(
                        jsonPath("$.errors.licenseIssueDate").value("must not be blank when insuredId is not given"));
        verify(service, never()).create(any());
    }

    @Test
    void rejectsUnknownPaymentMethod() throws Exception {
        String body = body("AB123CD", "ENG-12345", "8AP17000000123456")
                .replace("\"paymentMethod\": \"CARD\"", "\"paymentMethod\": \"CASH\"");

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.paymentMethod").value("must be one of [CARD, CBU]"));
    }

    @Test
    void createReturns409OnConflict() throws Exception {
        given(service.create(any())).willThrow(new ConflictException("already a policy"));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("AB123CD", "ENG-12345", "8AP17000000123456")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("already a policy"));
    }

    @Test
    void findsAllPoliciesAsAPlainListOfSummaries() throws Exception {
        PolicySummary summary = new PolicySummary(
                "AU-2026-0000001",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 12, 1),
                "Q-2026-000007",
                Plan.FULL_COVERAGE,
                12,
                new BigDecimal("105.60"),
                PaymentMethod.CARD,
                VehicleType.CAR,
                "Toyota",
                "Corolla",
                "2.0 XEI CVT",
                2021,
                new BigDecimal("20000.00"),
                "1602",
                "FLORIDA",
                "Buenos Aires",
                "GBA",
                Instant.parse("2026-11-27T15:00:00Z"));
        given(service.findAll()).willReturn(List.of(summary));

        mockMvc.perform(get(BASE + "/all").header(ApiKeyTestData.HEADER, ApiKeyTestData.KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].length()").value(19))
                .andExpect(jsonPath("$[0].number").value("AU-2026-0000001"))
                .andExpect(jsonPath("$[0].validFrom").value("2026-12-01"))
                .andExpect(jsonPath("$[0].validTo").value("2027-12-01"))
                .andExpect(jsonPath("$[0].quotationCode").value("Q-2026-000007"))
                .andExpect(jsonPath("$[0].planName").value("FULL_COVERAGE"))
                .andExpect(jsonPath("$[0].paymentOptionInstallments").value(12))
                .andExpect(jsonPath("$[0].paymentOptionInstallmentAmount").value(105.60))
                .andExpect(jsonPath("$[0].paymentMethod").value("CARD"))
                .andExpect(jsonPath("$[0].insuredEmail").doesNotExist())
                .andExpect(jsonPath("$[0].vehicleLicensePlate").doesNotExist())
                .andExpect(jsonPath("$[0].vehicleType").value("CAR"))
                .andExpect(jsonPath("$[0].vehicleMake").value("Toyota"))
                .andExpect(jsonPath("$[0].vehicleModel").value("Corolla"))
                .andExpect(jsonPath("$[0].vehicleModelVersion").value("2.0 XEI CVT"))
                .andExpect(jsonPath("$[0].vehicleYear").value(2021))
                .andExpect(jsonPath("$[0].vehicleValue").value(20000.00))
                .andExpect(jsonPath("$[0].postalCode").value("1602"))
                .andExpect(jsonPath("$[0].localityName").value("FLORIDA"))
                .andExpect(jsonPath("$[0].province").value("Buenos Aires"))
                .andExpect(jsonPath("$[0].zoneName").value("GBA"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-11-27T15:00:00Z"));
    }

    @Test
    void getReturns404WhenMissing() throws Exception {
        given(service.findById(5L)).willThrow(new ResourceNotFoundException("Policy", 5L));

        mockMvc.perform(get(BASE + "/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Policy with id 5 not found"));
    }
}
