package com.carinsurance.policy.dto;

import com.carinsurance.policy.PaymentMethod;
import com.carinsurance.quotation.PaymentOption;
import com.carinsurance.quotation.Plan;
import com.carinsurance.vehicle.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A policy as flat data, for listing. Selected directly by the query, so no entities are loaded. It covers
 * [validFrom, validTo): validTo is the day after the last covered day.
 */
public record PolicySummary(
        String number,
        LocalDate validFrom,
        LocalDate validTo,
        String quotationCode,
        Plan planName,
        Integer paymentOptionInstallments,
        BigDecimal paymentOptionInstallmentAmount,
        PaymentMethod paymentMethod,
        String insuredEmail,
        String vehicleLicensePlate,
        VehicleType vehicleType,
        String vehicleMake,
        String vehicleModel,
        String vehicleModelVersion,
        Integer vehicleYear,
        BigDecimal vehicleValue,
        String postalCode,
        String localityName,
        String province,
        String zoneName,
        Instant createdAt) {

    /** Used by the query: the payment option is a single JSON column, so it is selected whole and flattened here. */
    public PolicySummary(
            String number,
            LocalDate validFrom,
            LocalDate validTo,
            String quotationCode,
            Plan planName,
            PaymentOption paymentOption,
            PaymentMethod paymentMethod,
            String insuredEmail,
            String vehicleLicensePlate,
            VehicleType vehicleType,
            String vehicleMake,
            String vehicleModel,
            String vehicleModelVersion,
            Integer vehicleYear,
            BigDecimal vehicleValue,
            String postalCode,
            String localityName,
            String province,
            String zoneName,
            Instant createdAt) {
        this(
                number,
                validFrom,
                validTo,
                quotationCode,
                planName,
                paymentOption.installments(),
                paymentOption.installmentAmount(),
                paymentMethod,
                insuredEmail,
                vehicleLicensePlate,
                vehicleType,
                vehicleMake,
                vehicleModel,
                vehicleModelVersion,
                vehicleYear,
                vehicleValue,
                postalCode,
                localityName,
                province,
                zoneName,
                createdAt);
    }
}
