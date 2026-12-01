package com.example.ccm.partner.domain;

import com.example.ccm.shared.web.AuditedEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "partner_bank_account")
public class PartnerBankAccount extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "partner_id", nullable = false, updatable = false)
    private Long partnerId;
    @Column(name = "bank_name", nullable = false)
    private String bankName;
    @Column(name = "account_no", nullable = false)
    private String accountNo;
    @Column(name = "account_name", nullable = false)
    private String accountName;

    protected PartnerBankAccount() {}

    public PartnerBankAccount(Long partnerId, String bankName, String accountNo, String accountName) {
        this.partnerId = partnerId;
        this.bankName = bankName;
        this.accountNo = accountNo;
        this.accountName = accountName;
    }

    public Long getId() { return id; }
    public Long getPartnerId() { return partnerId; }
    public String getBankName() { return bankName; }
    public String getAccountNo() { return accountNo; }
    public String getAccountName() { return accountName; }
}
