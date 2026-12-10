package com.carinsurance.policy.dto;

import com.carinsurance.insured.ValidLicensePlate;
import com.carinsurance.policy.PaymentMethod;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates a policy from plan {@code planId} of quotation {@code quotationId}, paid with the payment option of
 * {@code installments} installments. The vehicle, locality and premiums come from the quotation; the rest comes from
 * this request.
 *
 * <p>The insured is either an existing one, {@code insuredId}, or a new one made from the insured fields
 * (firstName to licenseIssueDate) and the quotation's driver birth date: see {@link ValidInsuredChoice}.
 */
@ValidInsuredChoice
public record PolicyRequest(
        @NotNull Long quotationId,
        @NotNull Long planId,
        @NotNull Integer installments,
        @NotNull PaymentMethod paymentMethod,
        @NotNull LocalDate validFrom,
        Long insuredId,
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Size(max = 50) String documentNumber,
        @Email @Size(max = 255) String email,

        @Pattern(regexp = "^\\+?[0-9 ()-]{7,30}$", message = "must be a valid phone number")
        String phone,

        @Size(max = 255) String street,
        @Size(max = 50) String licenseNumber,
        @PastOrPresent LocalDate licenseIssueDate,
        @NotBlank @ValidLicensePlate String licensePlate,

        @NotBlank
        @Pattern(regexp = "^\\s*[A-Za-z0-9-]{5,20}\\s*$", message = "must be 5 to 20 letters, digits or hyphens")
        String engineNumber,

        @NotBlank
        @Pattern(
                regexp = "^\\s*[A-HJ-NPR-Za-hj-npr-z0-9]{17}\\s*$",
                message = "must be a 17-character VIN (letters except I, O and Q, and digits)")
        String chassisNumber) {

    /** The fields of a new insured by name, values may be null: required without insuredId, left out with it. */
    Map<String, Object> insuredFields() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("firstName", firstName);
        fields.put("lastName", lastName);
        fields.put("documentNumber", documentNumber);
        fields.put("email", email);
        fields.put("phone", phone);
        fields.put("street", street);
        fields.put("licenseNumber", licenseNumber);
        fields.put("licenseIssueDate", licenseIssueDate);
        return fields;
    }
}
