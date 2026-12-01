package com.example.ccm.partner.api;

import com.example.ccm.partner.application.PartnerService;
import com.example.ccm.partner.domain.BusinessPartner;
import com.example.ccm.partner.domain.PartnerBankAccount;
import com.example.ccm.partner.domain.PartnerStatus;
import com.example.ccm.partner.domain.PartnerType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/partners")
public class PartnerController {
    private static final String WRITERS = "hasAnyRole('ADMIN','CONTRACT_MANAGER')";
    private static final String BANK_ACCESS = "hasAnyRole('ADMIN','CONTRACT_MANAGER','FINANCE')";

    public record PartnerResponse(Long id, String code, String name, PartnerType type, PartnerStatus status,
                                  String taxNo, String contactName, String phone, String email, String address, long version) {
        static PartnerResponse of(BusinessPartner p) {
            return new PartnerResponse(p.getId(), p.getCode(), p.getName(), p.getType(), p.getStatus(), p.getTaxNo(),
                p.getContactName(), p.getPhone(), p.getEmail(), p.getAddress(), p.getVersion());
        }
    }
    public record CreatePartnerRequest(@NotBlank @Size(max = 50) String code, @NotBlank @Size(max = 200) String name,
                                       @NotNull PartnerType type, @Size(max = 50) String taxNo,
                                       @Size(max = 200) String contactName, @Size(max = 50) String phone,
                                       @Email @Size(max = 200) String email, @Size(max = 500) String address) {}
    public record UpdatePartnerRequest(@NotBlank @Size(max = 200) String name, @NotNull PartnerType type,
                                       @Size(max = 50) String taxNo, @Size(max = 200) String contactName,
                                       @Size(max = 50) String phone, @Email @Size(max = 200) String email,
                                       @Size(max = 500) String address, @NotNull Long version) {}
    public record StatusRequest(@NotNull PartnerStatus status, @NotNull Long version) {}
    public record AccountRequest(@NotBlank @Size(max = 200) String bankName, @NotBlank @Size(max = 100) String accountNo,
                                 @NotBlank @Size(max = 200) String accountName) {}
    public record AccountResponse(Long id, String bankName, String accountNo, String accountName) {
        static AccountResponse of(PartnerBankAccount a) {
            return new AccountResponse(a.getId(), a.getBankName(), a.getAccountNo(), a.getAccountName());
        }
    }

    private final PartnerService service;

    public PartnerController(PartnerService service) { this.service = service; }

    @GetMapping
    Page<PartnerResponse> list(@RequestParam(required = false) String q, @RequestParam(required = false) PartnerType type,
                               @RequestParam(required = false) PartnerStatus status, Pageable pageable) {
        return service.search(q, type, status, pageable).map(PartnerResponse::of);
    }

    @GetMapping("/{id}")
    PartnerResponse get(@PathVariable Long id) { return PartnerResponse.of(service.get(id)); }

    @PostMapping
    @PreAuthorize(WRITERS)
    @ResponseStatus(HttpStatus.CREATED)
    PartnerResponse create(@Valid @RequestBody CreatePartnerRequest r) {
        return PartnerResponse.of(service.create(r.code(),
            new PartnerService.Details(r.name(), r.type(), r.taxNo(), r.contactName(), r.phone(), r.email(), r.address())));
    }

    @PutMapping("/{id}")
    @PreAuthorize(WRITERS)
    PartnerResponse update(@PathVariable Long id, @Valid @RequestBody UpdatePartnerRequest r) {
        return PartnerResponse.of(service.update(id, r.version(),
            new PartnerService.Details(r.name(), r.type(), r.taxNo(), r.contactName(), r.phone(), r.email(), r.address())));
    }

    @PostMapping("/{id}/status")
    @PreAuthorize(WRITERS)
    PartnerResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return PartnerResponse.of(service.changeStatus(id, r.version(), r.status()));
    }

    @GetMapping("/{id}/bank-accounts")
    @PreAuthorize(BANK_ACCESS)
    List<AccountResponse> accounts(@PathVariable Long id) {
        return service.listAccounts(id).stream().map(AccountResponse::of).toList();
    }

    @PostMapping("/{id}/bank-accounts")
    @PreAuthorize(BANK_ACCESS)
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse addAccount(@PathVariable Long id, @Valid @RequestBody AccountRequest r) {
        return AccountResponse.of(service.addAccount(id, r.bankName(), r.accountNo(), r.accountName()));
    }

    @DeleteMapping("/{id}/bank-accounts/{accountId}")
    @PreAuthorize(BANK_ACCESS)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeAccount(@PathVariable Long id, @PathVariable Long accountId) { service.removeAccount(id, accountId); }
}
