package com.devotedtex.crm.prospects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SalesProspectRepository extends JpaRepository<SalesProspect,Long> {
    Optional<SalesProspect> findFirstByDomainIgnoreCase(String domain);
    Optional<SalesProspect> findFirstByEmailIgnoreCase(String email);
    long countByStatus(ProspectStatus status);

    @Query("SELECT p FROM SalesProspect p WHERE " +
            "(:status IS NULL OR p.status=:status) AND " +
            "(:country='' OR LOWER(p.country)=LOWER(:country)) AND " +
            "(:keyword='' OR LOWER(p.companyName) LIKE LOWER(CONCAT('%',:keyword,'%')) OR " +
            "LOWER(COALESCE(p.domain,'')) LIKE LOWER(CONCAT('%',:keyword,'%')) OR " +
            "LOWER(COALESCE(p.contactName,'')) LIKE LOWER(CONCAT('%',:keyword,'%')) OR " +
            "LOWER(COALESCE(p.email,'')) LIKE LOWER(CONCAT('%',:keyword,'%')))" )
    Page<SalesProspect> search(@Param("status") ProspectStatus status,@Param("country") String country,
                               @Param("keyword") String keyword,Pageable pageable);
}
