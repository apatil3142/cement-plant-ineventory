package com.cementerp.rawmaterial.service;

import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialDtos;
import com.cementerp.rawmaterial.entity.Supplier;
import com.cementerp.rawmaterial.repository.SupplierRepository;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<RawMaterialDtos.SupplierDto> list(String search, Boolean active, Pageable pageable) {
        return PagedResponse.from(supplierRepository.search(search, active, pageable)
                .map(RawMaterialDtos.SupplierDto::from));
    }

    @Transactional(readOnly = true)
    public List<RawMaterialDtos.SupplierDto> listAllActive() {
        return supplierRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(RawMaterialDtos.SupplierDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Supplier getEntityOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
    }

    @Transactional
    public RawMaterialDtos.SupplierDto create(RawMaterialDtos.UpsertSupplierRequest req) {
        Supplier supplier = new Supplier();
        applyFields(supplier, req);
        supplier.setActive(req.active() == null || req.active());
        return RawMaterialDtos.SupplierDto.from(supplierRepository.save(supplier));
    }

    @Transactional
    public RawMaterialDtos.SupplierDto update(Long id, RawMaterialDtos.UpsertSupplierRequest req) {
        Supplier supplier = getEntityOrThrow(id);
        applyFields(supplier, req);
        if (req.active() != null) {
            supplier.setActive(req.active());
        }
        return RawMaterialDtos.SupplierDto.from(supplierRepository.save(supplier));
    }

    private void applyFields(Supplier supplier, RawMaterialDtos.UpsertSupplierRequest req) {
        supplier.setName(req.name().trim());
        supplier.setContactPerson(trimOrNull(req.contactPerson()));
        supplier.setPhone(trimOrNull(req.phone()));
        supplier.setEmail(trimOrNull(req.email()));
        supplier.setAddress(trimOrNull(req.address()));
        supplier.setTaxId(trimOrNull(req.taxId()));
    }

    private String trimOrNull(String val) {
        return val == null || val.isBlank() ? null : val.trim();
    }
}
