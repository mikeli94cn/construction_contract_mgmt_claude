package com.example.ccm.partner.infrastructure;

import com.example.ccm.partner.domain.BusinessPartner;
import com.example.ccm.partner.domain.PartnerStatus;
import com.example.ccm.partner.domain.PartnerType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BusinessPartnerRepository extends JpaRepository<BusinessPartner, Long> {
    boolean existsByCode(String code);
    boolean existsByTaxNo(String taxNo);
    boolean existsByTaxNoAndIdNot(String taxNo, Long id);

    @Query("select p from BusinessPartner p where "
        + "(:q is null or lower(p.name) like lower(concat('%', :q, '%')) or lower(p.code) like lower(concat('%', :q, '%'))) "
        + "and (:type is null or p.type = :type) and (:status is null or p.status = :status)")
    Page<BusinessPartner> search(@Param("q") String q, @Param("type") PartnerType type,
                                 @Param("status") PartnerStatus status, Pageable pageable);
}
