package com.example.ccm.partner.application;

import com.example.ccm.partner.domain.BusinessPartner;
import com.example.ccm.partner.domain.PartnerBankAccount;
import com.example.ccm.partner.domain.PartnerStatus;
import com.example.ccm.partner.domain.PartnerType;
import com.example.ccm.partner.infrastructure.BusinessPartnerRepository;
import com.example.ccm.partner.infrastructure.PartnerBankAccountRepository;
import com.example.ccm.shared.security.CurrentUser;
import com.example.ccm.shared.web.BusinessRuleException;
import com.example.ccm.shared.web.NotFoundException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PartnerService {
    public record Details(String name, PartnerType type, String taxNo, String contactName,
                          String phone, String email, String address) {}

    private final BusinessPartnerRepository partners;
    private final PartnerBankAccountRepository accounts;

    public PartnerService(BusinessPartnerRepository partners, PartnerBankAccountRepository accounts) {
        this.partners = partners;
        this.accounts = accounts;
    }

    public BusinessPartner create(String code, Details d) {
        if (partners.existsByCode(code)) throw new BusinessRuleException("Partner code already exists: " + code);
        String tax = normalize(d.taxNo());
        if (tax != null && partners.existsByTaxNo(tax)) throw new BusinessRuleException("Tax number already registered: " + tax);
        BusinessPartner p = new BusinessPartner(code, d.type());
        p.updateDetails(d.name(), d.type(), d.taxNo(), d.contactName(), d.phone(), d.email(), d.address());
        return partners.save(p);
    }

    @Transactional(readOnly = true)
    public Page<BusinessPartner> search(String q, PartnerType type, PartnerStatus status, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        return partners.search(query, type, status, pageable);
    }

    @Transactional(readOnly = true)
    public BusinessPartner get(Long id) {
        return partners.findById(id).orElseThrow(() -> new NotFoundException("Partner not found: " + id));
    }

    public BusinessPartner update(Long id, long expectedVersion, Details d) {
        BusinessPartner p = get(id);
        checkVersion(p, expectedVersion);
        String tax = normalize(d.taxNo());
        if (tax != null && partners.existsByTaxNoAndIdNot(tax, id)) {
            throw new BusinessRuleException("Tax number already registered: " + tax);
        }
        p.updateDetails(d.name(), d.type(), d.taxNo(), d.contactName(), d.phone(), d.email(), d.address());
        return partners.saveAndFlush(p);
    }

    public BusinessPartner changeStatus(Long id, long expectedVersion, PartnerStatus target) {
        BusinessPartner p = get(id);
        checkVersion(p, expectedVersion);
        if (p.getStatus() == target) throw new BusinessRuleException("Partner is already " + target);
        // Blacklisting (and lifting a blacklist) is a compliance decision reserved for admins.
        boolean touchesBlacklist = target == PartnerStatus.BLACKLISTED || p.getStatus() == PartnerStatus.BLACKLISTED;
        if (touchesBlacklist && !CurrentUser.hasRole("ADMIN")) {
            throw new AccessDeniedException("Only an administrator can change blacklist status");
        }
        p.changeStatus(target);
        return partners.saveAndFlush(p);
    }

    @Transactional(readOnly = true)
    public List<PartnerBankAccount> listAccounts(Long partnerId) {
        get(partnerId);
        return accounts.findByPartnerIdOrderById(partnerId);
    }

    public PartnerBankAccount addAccount(Long partnerId, String bankName, String accountNo, String accountName) {
        get(partnerId);
        String no = accountNo.trim();
        if (accounts.existsByPartnerIdAndAccountNo(partnerId, no)) {
            throw new BusinessRuleException("Account already exists for this partner");
        }
        return accounts.save(new PartnerBankAccount(partnerId, bankName, no, accountName));
    }

    public void removeAccount(Long partnerId, Long accountId) {
        get(partnerId);
        PartnerBankAccount a = accounts.findByIdAndPartnerId(accountId, partnerId)
            .orElseThrow(() -> new NotFoundException("Bank account not found: " + accountId));
        accounts.delete(a);
    }

    private static String normalize(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private void checkVersion(BusinessPartner p, long expected) {
        if (p.getVersion() != expected) throw new ObjectOptimisticLockingFailureException(BusinessPartner.class, p.getId());
    }
}
