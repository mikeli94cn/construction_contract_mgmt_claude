package com.example.ccm.partner.domain;

import com.example.ccm.shared.web.AuditedEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "business_partner")
public class BusinessPartner extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private String code;
    @Column(nullable = false)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PartnerType type;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PartnerStatus status = PartnerStatus.ACTIVE;
    @Column(name = "tax_no")
    private String taxNo;
    @Column(name = "contact_name")
    private String contactName;
    private String phone;
    private String email;
    private String address;

    protected BusinessPartner() {}

    public BusinessPartner(String code, PartnerType type) {
        this.code = code;
        this.type = type;
    }

    public void updateDetails(String name, PartnerType type, String taxNo, String contactName,
                              String phone, String email, String address) {
        this.name = name;
        this.type = type;
        this.taxNo = blankToNull(taxNo);
        this.contactName = blankToNull(contactName);
        this.phone = blankToNull(phone);
        this.email = blankToNull(email);
        this.address = blankToNull(address);
    }

    public void changeStatus(PartnerStatus status) { this.status = status; }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public PartnerType getType() { return type; }
    public PartnerStatus getStatus() { return status; }
    public String getTaxNo() { return taxNo; }
    public String getContactName() { return contactName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
}
