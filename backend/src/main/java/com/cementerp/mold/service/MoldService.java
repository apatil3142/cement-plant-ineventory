package com.cementerp.mold.service;

import com.cementerp.catalog.service.ProductService;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import com.cementerp.mold.dto.MoldDtos;
import com.cementerp.mold.entity.Mold;
import com.cementerp.mold.entity.MoldMaintenance;
import com.cementerp.mold.entity.MoldUsage;
import com.cementerp.mold.repository.MoldMaintenanceRepository;
import com.cementerp.mold.repository.MoldRepository;
import com.cementerp.mold.repository.MoldUsageRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MoldService {

    private final MoldRepository repository;
    private final MoldUsageRepository usageRepository;
    private final MoldMaintenanceRepository maintenanceRepository;
    private final PlantService plantService;
    private final ProductService productService;

    public MoldService(
            MoldRepository repository,
            MoldUsageRepository usageRepository,
            MoldMaintenanceRepository maintenanceRepository,
            PlantService plantService,
            ProductService productService) {
        this.repository = repository;
        this.usageRepository = usageRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.plantService = plantService;
        this.productService = productService;
    }

    @Transactional(readOnly = true)
    public PagedResponse<MoldDtos.MoldResponse> search(
            Long plantId, String search, Mold.Status status, Boolean active, Pageable pageable) {
        Plant plant = resolvePlant(plantId);
        return PagedResponse.from(
                repository.searchByPlant(plant.getId(), search, status, active, pageable)
                        .map(MoldDtos.MoldResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public List<MoldDtos.MoldResponse> listActiveByPlant(Long plantId) {
        Plant plant = resolvePlant(plantId);
        return repository.findAllByPlantIdAndActiveTrueOrderByMoldCodeAsc(plant.getId()).stream()
                .map(MoldDtos.MoldResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public Mold getOrThrow(Long id) {
        return repository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mold", id));
    }

    @Transactional(readOnly = true)
    public Mold validateCompatibleAndReady(Long moldId, Long productId, Long plantId) {
        Mold mold = getOrThrow(moldId);
        if (!mold.isActive()) {
            throw new BusinessRuleException("MOLD_INACTIVE", "Mold is inactive: " + mold.getMoldCode());
        }
        if (!mold.getPlant().getId().equals(plantId)) {
            throw new BusinessRuleException("MOLD_WRONG_PLANT", "Mold does not belong to the selected plant");
        }
        if (mold.getStatus() == Mold.Status.MAINTENANCE || mold.getStatus() == Mold.Status.RETIRED) {
            throw new BusinessRuleException("MOLD_UNAVAILABLE", "Mold is currently " + mold.getStatus() + ": " + mold.getMoldCode());
        }
        if (!mold.getCompatibleProducts().isEmpty()) {
            boolean matches = mold.getCompatibleProducts().stream().anyMatch(p -> p.getId().equals(productId));
            if (!matches) {
                throw new BusinessRuleException(
                        "MOLD_INCOMPATIBLE_PRODUCT",
                        "Mold " + mold.getMoldCode() + " is not compatible with the selected product");
            }
        }
        return mold;
    }

    @Transactional
    public void recordBatchUsage(Long moldId, Long batchId, int totalMoldedUnits, LocalDate date, String shift, String batchNo) {
        Mold mold = repository.findForUpdate(moldId)
                .orElseThrow(() -> new ResourceNotFoundException("Mold", moldId));

        int capacity = Math.max(mold.getCavityCapacity(), 1);
        int cycles = Math.max(1, (int) Math.ceil((double) totalMoldedUnits / capacity));

        MoldUsage usage = new MoldUsage();
        usage.setMold(mold);
        usage.setProductionBatchId(batchId);
        usage.setCyclesRun(cycles);
        usage.setUsedDate(date);
        usage.setShift(shift);
        usage.setNotes("Batch " + batchNo + " (" + totalMoldedUnits + " molded units)");
        usage.setCreatedBy(currentUsername());
        usageRepository.save(usage);

        mold.setTotalCyclesUsed(mold.getTotalCyclesUsed() + cycles);
        if (mold.getTotalCyclesUsed() >= mold.getMaintenanceCycleLimit() && mold.getCondition() == Mold.Condition.GOOD) {
            mold.setCondition(Mold.Condition.NEEDS_REPAIR);
        }
        repository.save(mold);
    }

    @Transactional(readOnly = true)
    public List<MoldDtos.MoldUsageDto> listUsageHistory(Long moldId) {
        getOrThrow(moldId);
        return usageRepository.findTop50ByMoldIdOrderByCreatedAtDesc(moldId).stream()
                .map(MoldDtos.MoldUsageDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MoldDtos.MoldMaintenanceDto> listMaintenanceHistory(Long moldId) {
        getOrThrow(moldId);
        return maintenanceRepository.findTop50ByMoldIdOrderByServiceDateDescIdDesc(moldId).stream()
                .map(MoldDtos.MoldMaintenanceDto::from)
                .toList();
    }

    @Transactional
    public MoldDtos.MoldMaintenanceDto logMaintenance(Long moldId, MoldDtos.LogMaintenanceRequest req) {
        Mold mold = repository.findForUpdate(moldId)
                .orElseThrow(() -> new ResourceNotFoundException("Mold", moldId));

        MoldMaintenance m = new MoldMaintenance();
        m.setMold(mold);
        m.setServiceDate(req.serviceDate());
        m.setMaintenanceType(req.maintenanceType());
        m.setCost(req.cost() != null ? req.cost() : BigDecimal.ZERO);
        m.setResetCycleCounter(req.resetCycleCounter());
        m.setNotes(req.notes() != null && !req.notes().isBlank() ? req.notes().trim() : null);

        if (req.resetCycleCounter()) {
            mold.setTotalCyclesUsed(0);
        }
        if (req.newStatus() != null) {
            mold.setStatus(req.newStatus());
        }
        if (req.newCondition() != null) {
            mold.setCondition(req.newCondition());
        }
        repository.save(mold);

        return MoldDtos.MoldMaintenanceDto.from(maintenanceRepository.save(m));
    }

    @Transactional
    public MoldDtos.MoldResponse create(Long headerPlantId, MoldDtos.SaveMoldRequest req) {
        String code = req.moldCode().trim().toUpperCase();
        if (repository.existsByMoldCodeIgnoreCase(code)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "MOLD_CODE_EXISTS", "Mold code already exists: " + code);
        }
        Mold mold = new Mold();
        mold.setPlant(resolvePlant(req.plantId() != null ? req.plantId() : headerPlantId));
        apply(mold, code, req);
        mold.setActive(req.active() == null || req.active());
        return MoldDtos.MoldResponse.fromEntity(repository.save(mold));
    }

    @Transactional
    public MoldDtos.MoldResponse update(Long id, Long headerPlantId, MoldDtos.SaveMoldRequest req) {
        Mold mold = getOrThrow(id);
        String code = req.moldCode().trim().toUpperCase();
        if (!mold.getMoldCode().equalsIgnoreCase(code) && repository.existsByMoldCodeIgnoreCase(code)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "MOLD_CODE_EXISTS", "Mold code already exists: " + code);
        }
        if (req.plantId() != null || headerPlantId != null) {
            mold.setPlant(resolvePlant(req.plantId() != null ? req.plantId() : headerPlantId));
        }
        apply(mold, code, req);
        if (req.active() != null) {
            mold.setActive(req.active());
        }
        return MoldDtos.MoldResponse.fromEntity(repository.save(mold));
    }

    private void apply(Mold mold, String code, MoldDtos.SaveMoldRequest req) {
        mold.setMoldCode(code);
        mold.setName(req.name().trim());
        mold.setCategory(req.category() != null && !req.category().isBlank() ? req.category().trim() : null);
        mold.setCavityCapacity(req.cavityCapacity());
        mold.setStatus(req.status() != null ? req.status() : Mold.Status.AVAILABLE);
        mold.setCondition(req.condition() != null ? req.condition() : Mold.Condition.GOOD);
        mold.setMaintenanceCycleLimit(req.maintenanceCycleLimit() != null ? req.maintenanceCycleLimit() : 50000);
        mold.setCompatibleProducts(productService.getEntitiesByIdsOrThrow(req.compatibleProductIds()));
    }

    private Plant resolvePlant(Long plantId) {
        return plantId != null ? plantService.getActivePlantOrThrow(plantId) : plantService.getDefaultPlantOrThrow();
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && auth.getName() != null ? auth.getName() : "system";
    }
}
