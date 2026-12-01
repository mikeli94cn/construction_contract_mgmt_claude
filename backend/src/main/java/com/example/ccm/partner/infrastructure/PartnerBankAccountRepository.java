package com.example.ccm.partner.infrastructure;

import com.example.ccm.partner.domain.PartnerBankAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerBankAccountRepository extends JpaRepository<PartnerBankAccount, Long> {
    List<PartnerBankAccount> findByPartnerIdOrderById(Long partnerId);
    Optional<PartnerBankAccount> findByIdAndPartnerId(Long id, Long partnerId);
    boolean existsByPartnerIdAndAccountNo(Long partnerId, String accountNo);
}
