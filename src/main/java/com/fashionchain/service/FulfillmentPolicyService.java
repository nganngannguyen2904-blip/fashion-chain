package com.fashionchain.service;

import com.fashionchain.entity.BranchInventory;
import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.TransferPolicy;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.BranchInventoryRepository;
import com.fashionchain.repository.StoreBranchRepository;
import com.fashionchain.repository.TransferPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Chính sách điều phối hàng giữa các chi nhánh dựa trên Khu vực điều phối (Fulfillment Zone),
 * khoảng cách địa lý ước tính theo tuyến đường, thời gian vận chuyển và tồn kho khả dụng thực tế.
 * Không tự mặc định các chi nhánh cùng miền là đủ điều kiện điều chuyển.
 */
@Service
public class FulfillmentPolicyService {

    /** Hệ số đường bộ ước tính so với đường chim bay (Haversine * 1.25). */
    private static final double ROAD_DETOUR_FACTOR = 1.25;
    private static final BigDecimal COST_PER_KM = BigDecimal.valueOf(5000);

    private final TransferPolicyRepository policyRepository;
    private final StoreBranchRepository branchRepository;
    private final BranchInventoryRepository inventoryRepository;

    public FulfillmentPolicyService(TransferPolicyRepository policyRepository,
                                    StoreBranchRepository branchRepository,
                                    BranchInventoryRepository inventoryRepository) {
        this.policyRepository = policyRepository;
        this.branchRepository = branchRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional
    public TransferPolicy getPolicy() {
        return policyRepository.findAll().stream().findFirst().orElseGet(() -> policyRepository.save(new TransferPolicy()));
    }

    @Transactional
    public TransferPolicy updatePolicy(BigDecimal maxDistanceKm, int maxTransitMinutes, BigDecimal maxTransferCost,
                                       boolean requireSameZone, boolean allowCrossRegionException, BigDecimal avgSpeedKmh) {
        if (maxDistanceKm == null || maxDistanceKm.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Khoảng cách tối đa phải lớn hơn 0 km");
        }
        if (maxTransitMinutes <= 0) {
            throw new BusinessException("Thời gian vận chuyển tối đa phải lớn hơn 0 phút");
        }
        TransferPolicy p = getPolicy();
        p.setMaxDistanceKm(maxDistanceKm);
        p.setMaxTransitMinutes(maxTransitMinutes);
        if (maxTransferCost != null && maxTransferCost.compareTo(BigDecimal.ZERO) >= 0) {
            p.setMaxTransferCost(maxTransferCost);
        }
        p.setRequireSameZone(requireSameZone);
        p.setAllowCrossRegionException(allowCrossRegionException);
        if (avgSpeedKmh != null && avgSpeedKmh.compareTo(BigDecimal.ZERO) > 0) {
            p.setAvgSpeedKmh(avgSpeedKmh);
        }
        return policyRepository.save(p);
    }

    /**
     * Đánh giá điều kiện điều chuyển giữa 2 chi nhánh theo chính sách hiện hành.
     * - Thiếu tọa độ đáng tin cậy -> KHÔNG bao giờ tự kết luận đủ điều kiện (INELIGIBLE).
     * - Khác Fulfillment Zone hoặc vượt ngưỡng khoảng cách / thời gian -> SPECIAL_APPROVAL (chỉ ADMIN duyệt ngoại lệ).
     */
    public TransferEvaluation evaluate(StoreBranch source, StoreBranch target, int availableQty, int requestedQty, TransferPolicy policy) {
        if (source == null || target == null || source.getId().equals(target.getId())) {
            return new TransferEvaluation(source, EligibilityStatus.INELIGIBLE, availableQty, null, null, null,
                    "Chi nhánh nguồn và đích không hợp lệ");
        }
        if (!source.isActive() || !source.isTransferEnabled()) {
            return new TransferEvaluation(source, EligibilityStatus.INELIGIBLE, availableQty, null, null, null,
                    "Chi nhánh nguồn đang tạm ngưng hoặc không bật điều chuyển");
        }
        if (availableQty <= 0) {
            return new TransferEvaluation(source, EligibilityStatus.INELIGIBLE, 0, null, null, null,
                    "Hết hàng khả dụng tại chi nhánh này");
        }
        if (source.getLatitude() == null || source.getLongitude() == null
                || target.getLatitude() == null || target.getLongitude() == null) {
            return new TransferEvaluation(source, EligibilityStatus.INELIGIBLE, availableQty, null, null, null,
                    "Chưa có dữ liệu tọa độ đáng tin cậy — không tự động đề xuất điều chuyển");
        }

        BigDecimal distanceKm = estimateRoadDistanceKm(source, target);
        double speed = policy.getAvgSpeedKmh() != null && policy.getAvgSpeedKmh().doubleValue() > 0
                ? policy.getAvgSpeedKmh().doubleValue() : 25.0;
        int transitMinutes = (int) Math.max(5, Math.round((distanceKm.doubleValue() / speed) * 60.0));
        BigDecimal estCost = distanceKm.multiply(COST_PER_KM).setScale(0, RoundingMode.HALF_UP);

        boolean sameRegion = source.getRegion() != null && target.getRegion() != null
                && Objects.equals(source.getRegion().getId(), target.getRegion().getId());
        boolean sameZone = source.getFulfillmentZone() != null && !source.getFulfillmentZone().isBlank()
                && source.getFulfillmentZone().equalsIgnoreCase(target.getFulfillmentZone());

        List<String> reasons = new ArrayList<>();
        if (policy.isRequireSameZone() && !sameZone) {
            reasons.add("Khác khu vực điều phối (" + nullSafe(source.getFulfillmentZone()) + " ≠ " + nullSafe(target.getFulfillmentZone()) + ")");
        }
        if (distanceKm.compareTo(policy.getMaxDistanceKm()) > 0) {
            reasons.add("Khoảng cách ước tính " + distanceKm + " km vượt giới hạn " + policy.getMaxDistanceKm() + " km");
        }
        if (transitMinutes > policy.getMaxTransitMinutes()) {
            reasons.add("Thời gian dự kiến " + transitMinutes + " phút vượt giới hạn " + policy.getMaxTransitMinutes() + " phút");
        }
        if (availableQty < requestedQty) {
            reasons.add("Chỉ đáp ứng một phần (" + availableQty + "/" + requestedQty + ")");
        }

        if (reasons.isEmpty()) {
            return new TransferEvaluation(source, EligibilityStatus.ELIGIBLE, availableQty, distanceKm, transitMinutes, estCost,
                    "Đủ điều kiện điều chuyển (" + distanceKm + " km · ~" + transitMinutes + " phút · cùng khu vực " + source.getFulfillmentZone() + ")");
        }

        if (!sameRegion && !policy.isAllowCrossRegionException()) {
            return new TransferEvaluation(source, EligibilityStatus.INELIGIBLE, availableQty, distanceKm, transitMinutes, estCost,
                    "Chính sách không cho phép điều chuyển khác miền");
        }
        return new TransferEvaluation(source, EligibilityStatus.SPECIAL_APPROVAL, availableQty, distanceKm, transitMinutes, estCost,
                "Cần phê duyệt đặc biệt (ADMIN): " + String.join("; ", reasons));
    }

    /** Tìm và xếp hạng tất cả chi nhánh ứng viên có thể hỗ trợ cho một biến thể tại chi nhánh đích. */
    @Transactional(readOnly = true)
    public List<TransferEvaluation> findCandidates(Long targetBranchId, Long variantId, int neededQty) {
        StoreBranch target = branchRepository.findWithRegionById(targetBranchId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy chi nhánh đích"));
        TransferPolicy policy = getPolicy();
        List<StoreBranch> others = branchRepository.findAllByOrderByIdAsc().stream()
                .filter(b -> !b.getId().equals(targetBranchId))
                .toList();

        Map<Long, Integer> availByBranch = new HashMap<>();
        for (BranchInventory inv : inventoryRepository.findByVariantId(variantId)) {
            availByBranch.put(inv.getBranch().getId(), inv.getAvailableQuantity());
        }

        List<TransferEvaluation> results = new ArrayList<>();
        for (StoreBranch src : others) {
            int avail = availByBranch.getOrDefault(src.getId(), 0);
            results.add(evaluate(src, target, avail, Math.max(1, neededQty), policy));
        }

        results.sort(Comparator
                .comparingInt((TransferEvaluation e) -> e.status().sortRank())
                .thenComparing(e -> e.estimatedDistanceKm() != null ? e.estimatedDistanceKm() : BigDecimal.valueOf(999999))
                .thenComparing(Comparator.comparingInt(TransferEvaluation::availableQty).reversed()));
        return results;
    }

    public static BigDecimal estimateRoadDistanceKm(StoreBranch a, StoreBranch b) {
        double lat1 = Math.toRadians(a.getLatitude().doubleValue());
        double lon1 = Math.toRadians(a.getLongitude().doubleValue());
        double lat2 = Math.toRadians(b.getLatitude().doubleValue());
        double lon2 = Math.toRadians(b.getLongitude().doubleValue());
        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;
        double sinLat = Math.sin(dLat / 2);
        double sinLon = Math.sin(dLon / 2);
        double h = sinLat * sinLat + Math.cos(lat1) * Math.cos(lat2) * sinLon * sinLon;
        double km = 2 * 6371.0 * Math.asin(Math.sqrt(h)) * ROAD_DETOUR_FACTOR;
        return BigDecimal.valueOf(km).setScale(1, RoundingMode.HALF_UP);
    }

    private static String nullSafe(String s) {
        return s == null || s.isBlank() ? "Chưa gán" : s;
    }

    public enum EligibilityStatus {
        ELIGIBLE("Có thể điều chuyển", "fc-badge-success", 0),
        SPECIAL_APPROVAL("Cần phê duyệt đặc biệt", "fc-badge-warning", 1),
        INELIGIBLE("Không đủ điều kiện", "fc-badge-muted", 2);

        private final String label;
        private final String badge;
        private final int sortRank;

        EligibilityStatus(String label, String badge, int sortRank) {
            this.label = label;
            this.badge = badge;
            this.sortRank = sortRank;
        }
        public String getLabel() { return label; }
        public String getBadge() { return badge; }
        public int sortRank() { return sortRank; }
    }

    public record TransferEvaluation(
            StoreBranch sourceBranch,
            EligibilityStatus status,
            int availableQty,
            BigDecimal estimatedDistanceKm,
            Integer estimatedTransitMinutes,
            BigDecimal estimatedCost,
            String reason
    ) {}
}
