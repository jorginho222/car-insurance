package com.carinsurance.quotation.dto;

import com.carinsurance.quotation.QuotationStatus;
import com.carinsurance.vehicle.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** A stored quotation without its plans, for listing. Selected directly by the query, so no entities are loaded. */
public record QuotationSummary(
        String code,
        QuotationStatus status,
        Instant quotedAt,
        LocalDate validUntil,
        String vehicleMake,
        String vehicleModel,
        String vehicleModelVersion,
        Integer vehicleYear,
        VehicleType vehicleType,
        BigDecimal sumInsured,
        String postalCode,
        String locality,
        String province,
        String zone) {}
