package com.fashionchain.service;

import com.fashionchain.dto.BranchForm;
import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.Region;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.OrderRepository;
import com.fashionchain.repository.ProductVariantRepository;
import com.fashionchain.repository.RegionRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.security.AppUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class BranchService {

    private static final List<OrderStatus> OPEN = List.of(
            OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.SHIPPING, OrderStatus.DELIVERED);

    private final StoreBranchRepository branchRepository;
    private final OrderRepository orderRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final ProductVariantRepository variantRepository;
    private final RegionRepository regionRepository;

    @Autowired
    public BranchService(StoreBranchRepository branchRepository, OrderRepository orderRepository,
                         BranchInventoryRepository inventoryRepository, ProductVariantRepository variantRepository,
                         RegionRepository regionRepository) {
        this.branchRepository = branchRepository;
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.variantRepository = variantRepository;
        this.regionRepository = regionRepository;
    }

    /** Constructor tương thích ngược 4 tham số cho unit test cũ. */
    public BranchService(StoreBranchRepository branchRepository, OrderRepository orderRepository,
                         BranchInventoryRepository inventoryRepository, ProductVariantRepository variantRepository) {
        this(branchRepository, orderRepository, inventoryRepository, variantRepository, null);
    }

    @Transactional(readOnly = true)
    public List<StoreBranch> findAll() {
        return branchRepository.findAllByOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<StoreBranch> findActive() {
        return branchRepository.findByActiveTrueOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<StoreBranch> findByRegion(Long regionId) {
        return regionId == null ? findAll() : branchRepository.findByRegionIdOrderByIdAsc(regionId);
    }

    @Transactional(readOnly = true)
    public List<Region> findAllRegions() {
        return regionRepository == null ? List.of() : regionRepository.findAllByOrderByDisplayOrderAscIdAsc();
    }

    @Transactional(readOnly = true)
    public List<RegionBranchGroup> groupedByRegion(boolean activeOnly, Long restrictRegionId) {
        List<Region> regions = regionRepository == null ? List.of() : regionRepository.findAllByOrderByDisplayOrderAscIdAsc();
        List<StoreBranch> branches = activeOnly ? findActive() : findAll();

        Map<Long, List<StoreBranch>> byRegion = new LinkedHashMap<>();
        List<StoreBranch> unassigned = new ArrayList<>();
        for (Region r : regions) {
            if (restrictRegionId == null || r.getId().equals(restrictRegionId)) {
                byRegion.put(r.getId(), new ArrayList<>());
            }
        }
        for (StoreBranch b : branches) {
            if (b.getRegion() != null && byRegion.containsKey(b.getRegion().getId())) {
                byRegion.get(b.getRegion().getId()).add(b);
            } else if (restrictRegionId == null && b.getRegion() == null) {
                unassigned.add(b);
            }
        }
        List<RegionBranchGroup> result = new ArrayList<>();
        for (Region r : regions) {
            if (byRegion.containsKey(r.getId())) {
                result.add(new RegionBranchGroup(r, byRegion.get(r.getId())));
            }
        }
        if (!unassigned.isEmpty()) {
            Region other = new Region();
            other.setRegionCode("OTHER");
            other.setRegionName("Chi nhánh khác");
            result.add(new RegionBranchGroup(other, unassigned));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public StoreBranch get(Long id) {
        return branchRepository.findWithRegionById(id)
                .or(() -> branchRepository.findById(id))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy chi nhánh"));
    }

    /** Kiểm tra quyền xem chi nhánh: ADMIN xem tất cả; REGION_MANAGER chỉ xem chi nhánh trong miền mình. */
    public void requireViewAccess(AppUserDetails actor, StoreBranch branch) {
        if (actor.hasRole(Role.ADMIN)) return;
        if (actor.hasRole(Role.REGION_MANAGER)) {
            if (branch.getRegion() != null && actor.regionId() != null
                    && branch.getRegion().getId().equals(actor.regionId())) {
                return;
            }
        }
        if (actor.hasRole(Role.BRANCH_MANAGER) && actor.branchId() != null && actor.branchId().equals(branch.getId())) {
            return;
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập dữ liệu chi nhánh này");
    }

    /** Chi nhánh mới có sẵn dòng tồn kho = 0 cho mọi biến thể, để quản lý chỉ cần nhập số lượng. */
    @Transactional
    public StoreBranch create(BranchForm form) {
        String code = normalizeCode(form.getBranchCode());
        if (code != null && branchRepository.existsByBranchCodeIgnoreCase(code)) {
            throw new BusinessException("Mã chi nhánh \"" + code + "\" đã tồn tại");
        }
        StoreBranch branch = new StoreBranch();
        apply(branch, form, code);
        branchRepository.save(branch);
        inventoryRepository.saveAll(variantRepository.findAll().stream().map(v -> {
            BranchInventory row = new BranchInventory();
            row.setBranch(branch);
            row.setVariant(v);
            return row;
        }).toList());
        return branch;
    }

    @Transactional
    public void update(Long id, BranchForm form) {
        StoreBranch branch = get(id);
        String code = normalizeCode(form.getBranchCode());
        if (code != null && branchRepository.existsByBranchCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException("Mã chi nhánh \"" + code + "\" đã tồn tại");
        }
        apply(branch, form, code);
    }

    /** Không cho tạm ngưng chi nhánh còn đơn chưa xong, tránh đơn bị treo. */
    @Transactional
    public void setActive(Long id, boolean active) {
        StoreBranch branch = get(id);
        if (!active && orderRepository.existsByBranchIdAndStatusIn(id, OPEN)) {
            throw new BusinessException("Chi nhánh còn đơn hàng chưa hoàn tất, không thể tạm ngưng");
        }
        branch.setActive(active);
    }

    private void apply(StoreBranch branch, BranchForm form, String code) {
        if (code != null) branch.setBranchCode(code);
        branch.setName(form.getName().trim());
        branch.setAddress(form.getAddress().trim());
        branch.setCity(blankToNull(form.getCity()));
        branch.setWard(blankToNull(form.getWard()));
        branch.setPhone(blankToNull(form.getPhone()));
        branch.setEmail(blankToNull(form.getEmail()));
        branch.setManagerName(blankToNull(form.getManagerName()));
        branch.setOpeningHours(blankToNull(form.getOpeningHours()));
        branch.setImageUrl(blankToNull(form.getImageUrl()));
        branch.setDemoLocation(form.isDemoLocation());
        if (regionRepository != null && form.getRegionId() != null) {
            Region region = regionRepository.findById(form.getRegionId())
                    .orElseThrow(() -> new BusinessException("Miền không hợp lệ"));
            branch.setRegion(region);
        }
    }

    private static String normalizeCode(String raw) {
        return StringUtils.hasText(raw) ? raw.trim().toUpperCase(Locale.ROOT) : null;
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    public record RegionBranchGroup(Region region, List<StoreBranch> branches) {}
}
