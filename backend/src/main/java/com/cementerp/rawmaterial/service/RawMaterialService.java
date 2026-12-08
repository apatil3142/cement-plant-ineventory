package com.cementerp.rawmaterial.service;

import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.rawmaterial.dto.RawMaterialDtos;
import com.cementerp.rawmaterial.entity.RawMaterial;
import com.cementerp.rawmaterial.repository.RawMaterialRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RawMaterialService {

    private final RawMaterialRepository rawMaterialRepository;

    public RawMaterialService(RawMaterialRepository rawMaterialRepository) {
        this.rawMaterialRepository = rawMaterialRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<RawMaterialDtos.RawMaterialDto> list(String search, Boolean active, Pageable pageable) {
        return PagedResponse.from(rawMaterialRepository.search(search, active, pageable)
                .map(RawMaterialDtos.RawMaterialDto::from));
    }

    @Transactional(readOnly = true)
    public List<RawMaterialDtos.RawMaterialDto> listAllActive() {
        return rawMaterialRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(RawMaterialDtos.RawMaterialDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RawMaterial getEntityOrThrow(Long id) {
        return rawMaterialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RawMaterial", id));
    }

    @Transactional
    public RawMaterialDtos.RawMaterialDto create(RawMaterialDtos.UpsertRawMaterialRequest req) {
        String normalizedCode = req.code().trim().toUpperCase();
        if (rawMaterialRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "RAW_MATERIAL_CODE_EXISTS", "Raw material code already exists: " + normalizedCode);
        }

        RawMaterial rm = new RawMaterial();
        applyFields(rm, normalizedCode, req);
        rm.setActive(req.active() == null || req.active());
        return RawMaterialDtos.RawMaterialDto.from(rawMaterialRepository.save(rm));
    }

    @Transactional
    public RawMaterialDtos.RawMaterialDto update(Long id, RawMaterialDtos.UpsertRawMaterialRequest req) {
        RawMaterial rm = getEntityOrThrow(id);
        String normalizedCode = req.code().trim().toUpperCase();
        if (!rm.getCode().equalsIgnoreCase(normalizedCode) && rawMaterialRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "RAW_MATERIAL_CODE_EXISTS", "Raw material code already exists: " + normalizedCode);
        }

        applyFields(rm, normalizedCode, req);
        if (req.active() != null) {
            rm.setActive(req.active());
        }
        return RawMaterialDtos.RawMaterialDto.from(rawMaterialRepository.save(rm));
    }

    private void applyFields(RawMaterial rm, String normalizedCode, RawMaterialDtos.UpsertRawMaterialRequest req) {
        rm.setCode(normalizedCode);
        rm.setName(req.name().trim());
        rm.setBaseUnit(req.baseUnit().trim().toUpperCase());
        String purchaseUnit = req.defaultPurchaseUnit() != null && !req.defaultPurchaseUnit().isBlank()
                ? req.defaultPurchaseUnit().trim().toUpperCase()
                : null;
        rm.setDefaultPurchaseUnit(purchaseUnit);
        rm.setPurchaseToBaseFactor(req.purchaseToBaseFactor() != null ? req.purchaseToBaseFactor() : BigDecimal.ONE);
        rm.setMinStockLevel(req.minStockLevel() != null ? req.minStockLevel() : BigDecimal.ZERO);
    }
}
