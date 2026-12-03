package com.carinsurance.policy;

import com.carinsurance.policy.dto.PolicySummary;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PolicyRepository extends JpaRepository<Policy, Long> {

    /** The policy with everything its response shows. Plan coverages load lazily. */
    @EntityGraph(
            attributePaths = {"insured", "insuredVehicle.valuation.catalog", "quotationPlan.quotation", "locality.zone"
            })
    Optional<Policy> findDetailedById(Long id);

    /** Every policy as flat data, newest first. */
    @Query("""
            select new com.carinsurance.policy.dto.PolicySummary(
                p.number, p.validFrom, p.validTo,
                q.code, qp.name, p.paymentOption, p.paymentMethod,
                i.email, iv.licensePlate,
                c.vehicleType, c.make, c.model, c.modelVersion, v.year, v.value,
                l.postalCode, l.name, l.province, z.name,
                p.createdAt)
            from Policy p
            join p.quotationPlan qp join qp.quotation q
            join p.insured i
            join p.insuredVehicle iv join iv.valuation v join v.catalog c
            join p.locality l join l.zone z
            order by p.createdAt desc, p.id desc""")
    List<PolicySummary> findAllSummaries();

    /**
     * Whether a policy of a vehicle with {@code licensePlate} (normalized) covers any day of [{@code from},
     * {@code to}).
     */
    @Query("""
            select count(p) > 0 from Policy p
            where p.insuredVehicle.licensePlate = :licensePlate and p.validFrom < :to and p.validTo > :from""")
    boolean existsOverlapping(
            @Param("licensePlate") String licensePlate, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
