package com.carinsurance.quotation;

import com.carinsurance.quotation.dto.QuotationSummary;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {

    /** The quotation with its valuation (and catalog entry) and locality (and zone). Plans load lazily. */
    @EntityGraph(attributePaths = {"valuation.catalog", "locality.zone"})
    Optional<Quotation> findDetailedById(Long id);

    /** The quotation with what a policy needs: valuation (and catalog entry), locality (and zone) and plans. */
    @EntityGraph(attributePaths = {"valuation.catalog", "locality.zone", "plans"})
    Optional<Quotation> findForPolicyById(Long id);

    /**
     * Every quotation without its plans, newest first. The status is as of {@code today}, by the same rule as
     * {@link Quotation#statusOn(LocalDate)}. {@code q.status} must stay the first result of the {@code case}: Hibernate
     * takes the type from it, and would otherwise write the enum literal as its ordinal.
     */
    @Query("""
            select new com.carinsurance.quotation.dto.QuotationSummary(
                q.code,
                case when q.status <> com.carinsurance.quotation.QuotationStatus.QUOTED or q.validUntil >= :today
                    then q.status else com.carinsurance.quotation.QuotationStatus.EXPIRED end,
                q.quotedAt, q.validUntil,
                c.make, c.model, c.modelVersion, v.year, c.vehicleType, v.value,
                l.postalCode, l.name, l.province, z.name)
            from Quotation q
            join q.valuation v join v.catalog c
            join q.locality l join l.zone z
            order by q.quotedAt desc, q.id desc""")
    List<QuotationSummary> findAllSummaries(@Param("today") LocalDate today);

    /**
     * Open quotations of an email (stored lower-cased): {@link QuotationStatus#QUOTED} and valid through at least
     * {@code today}. Detailed like {@link #findDetailedById(Long)}.
     */
    @EntityGraph(attributePaths = {"valuation.catalog", "locality.zone"})
    @Query("""
            select q from Quotation q
            where q.email = :email
                and q.status = com.carinsurance.quotation.QuotationStatus.QUOTED and q.validUntil >= :today""")
    Page<Quotation> findOpenByEmail(@Param("email") String email, @Param("today") LocalDate today, Pageable pageable);

    /** The open quotation with a code (at most one), as in {@link #findOpenByEmail}. */
    @EntityGraph(attributePaths = {"valuation.catalog", "locality.zone"})
    @Query("""
            select q from Quotation q
            where q.code = :code
                and q.status = com.carinsurance.quotation.QuotationStatus.QUOTED and q.validUntil >= :today""")
    Page<Quotation> findOpenByCode(@Param("code") String code, @Param("today") LocalDate today, Pageable pageable);

    /** Marks as expired every quoted quotation whose valid-until date is before {@code today}. */
    @Modifying
    @Query("""
            update Quotation q set q.status = com.carinsurance.quotation.QuotationStatus.EXPIRED,
                q.version = q.version + 1
            where q.status = com.carinsurance.quotation.QuotationStatus.QUOTED and q.validUntil < :today""")
    int expireQuotedBefore(@Param("today") LocalDate today);
}
