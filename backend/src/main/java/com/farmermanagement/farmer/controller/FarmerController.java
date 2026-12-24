package com.farmermanagement.farmer.controller;

import com.farmermanagement.farmer.dto.FarmerDtos.*;
import com.farmermanagement.farmer.service.FarmerContactService;
import com.farmermanagement.farmer.service.FarmerDeletionService;
import com.farmermanagement.farmer.service.FarmerHistoryService;
import com.farmermanagement.farmer.service.FarmerHouseService;
import com.farmermanagement.farmer.service.FarmerLookupService;
import com.farmermanagement.farmer.service.FarmerRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/farmers")
@RequiredArgsConstructor
public class FarmerController {

    private final FarmerRegistrationService registrationService;
    private final FarmerLookupService lookupService;
    private final FarmerDeletionService deletionService;
    private final FarmerContactService contactService;
    private final FarmerHouseService houseService;
    private final FarmerHistoryService historyService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FarmerResponse> register(@Valid @RequestBody CreateFarmerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrationService.register(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FarmerResponse>> list(@RequestParam(required = false) UUID kebeleId) {
        return ResponseEntity.ok(registrationService.list(kebeleId));
    }

    @GetMapping("/trash")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<FarmerResponse>> listDeleted() {
        return ResponseEntity.ok(registrationService.listDeleted());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<FarmerResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(registrationService.get(id));
    }

    @GetMapping("/lookup")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<BankFarmerLookupResponse> lookupByCode(@RequestParam String farmerCode) {
        return ResponseEntity.ok(lookupService.lookupByCode(farmerCode));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FarmerResponse> update(@PathVariable UUID id,
                                                 @Valid @RequestBody UpdateFarmerRequest request) {
        return ResponseEntity.ok(registrationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> softDelete(@PathVariable UUID id) {
        deletionService.softDelete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<FarmerResponse> restore(@PathVariable UUID id) {
        return ResponseEntity.ok(deletionService.restore(id));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> permanentDelete(@PathVariable UUID id,
                                                @RequestParam(defaultValue = "false") boolean confirm) {
        deletionService.permanentDelete(id, confirm);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/contacts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FarmerContactResponse> addContact(@PathVariable UUID id,
                                                            @Valid @RequestBody FarmerContactRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contactService.add(id, request));
    }

    @GetMapping("/{id}/contacts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FarmerContactResponse>> listContacts(@PathVariable UUID id) {
        return ResponseEntity.ok(contactService.list(id));
    }

    @PostMapping("/{id}/houses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FarmerHouseResponse> addHouse(@PathVariable UUID id,
                                                        @Valid @RequestBody FarmerHouseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(houseService.add(id, request));
    }

    @GetMapping("/{id}/houses")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FarmerHouseResponse>> listHouses(@PathVariable UUID id) {
        return ResponseEntity.ok(houseService.list(id));
    }

    @PutMapping("/contacts/{contactId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FarmerContactResponse> updateContact(@PathVariable UUID contactId,
                                                               @Valid @RequestBody FarmerContactRequest request) {
        return ResponseEntity.ok(contactService.update(contactId, request));
    }

    @PostMapping("/contacts/{contactId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeContact(@PathVariable UUID contactId,
                                              @Valid @RequestBody RemoveWithReasonRequest request) {
        contactService.remove(contactId, request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/houses/{houseId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<FarmerHouseResponse> updateHouse(@PathVariable UUID houseId,
                                                           @Valid @RequestBody FarmerHouseRequest request) {
        return ResponseEntity.ok(houseService.update(houseId, request));
    }

    @PostMapping("/houses/{houseId}/remove")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA')")
    public ResponseEntity<Void> removeHouse(@PathVariable UUID houseId,
                                            @Valid @RequestBody RemoveWithReasonRequest request) {
        houseService.remove(houseId, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','DA','BANK_SUPER_OFFICER','BANK_SUB_OFFICER')")
    public ResponseEntity<List<FarmerHistoryResponse>> listHistory(@PathVariable UUID id) {
        return ResponseEntity.ok(historyService.listByFarmer(id));
    }
}
