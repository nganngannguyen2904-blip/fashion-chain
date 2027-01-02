package com.fashionchain.service;

import com.fashionchain.entity.Order;
import com.fashionchain.entity.ReferralCode;
import com.fashionchain.entity.ReferralTransaction;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.LoyaltyTransactionType;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.ReferralStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ReferralCodeRepository;
import com.fashionchain.repository.ReferralTransactionRepository;
import com.fashionchain.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ReferralService {

    public static final int REFERRAL_REWARD_POINTS = 50;
    public static final BigDecimal MIN_QUALIFYING_ORDER = new BigDecimal("300000");

    private final ReferralCodeRepository codeRepository;
    private final ReferralTransactionRepository txRepository;
    private final UserRepository userRepository;
    private final LoyaltyService loyaltyService;

    public ReferralService(ReferralCodeRepository codeRepository,
                           ReferralTransactionRepository txRepository,
                           UserRepository userRepository,
                           LoyaltyService loyaltyService) {
        this.codeRepository = codeRepository;
        this.txRepository = txRepository;
        this.userRepository = userRepository;
        this.loyaltyService = loyaltyService;
    }

    @Transactional
    public ReferralCode getOrCreateCode(Long userId) {
        return codeRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
            String candidate;
            do {
                candidate = "NEP-" + userId + "-" + randomAlphaNum(4);
            } while (codeRepository.existsByCodeIgnoreCase(candidate));
            ReferralCode rc = new ReferralCode();
            rc.setUser(user);
            rc.setCode(candidate);
            return codeRepository.save(rc);
        });
    }

    /**
     * Khách nhập mã giới thiệu: chỉ ghi nhận PENDING, KHÔNG cộng điểm ngay.
     * Chống gian lận: chặn tự giới thiệu, chặn dùng nhiều mã, chặn trùng SĐT bất thường.
     */
    @Transactional
    public ReferralTransaction applyReferralCode(Long refereeUserId, String rawCode) {
        if (!StringUtils.hasText(rawCode)) {
            throw new BusinessException("Vui lòng nhập mã giới thiệu");
        }
        ReferralCode refCode = codeRepository.findByCodeIgnoreCase(rawCode.trim())
                .orElseThrow(() -> new BusinessException("Mã giới thiệu không tồn tại"));

        User referrer = refCode.getUser();
        if (referrer.getId().equals(refereeUserId)) {
            throw new BusinessException("Bạn không thể tự sử dụng mã giới thiệu của chính mình");
        }
        if (txRepository.existsByRefereeId(refereeUserId)) {
            throw new BusinessException("Tài khoản của bạn đã áp dụng một mã giới thiệu trước đó");
        }
        User referee = userRepository.findById(refereeUserId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản"));

        if (StringUtils.hasText(referrer.getPhone()) && StringUtils.hasText(referee.getPhone())
                && referrer.getPhone().trim().equals(referee.getPhone().trim())) {
            throw new BusinessException("Phát hiện trùng thông tin liên hệ bất thường — không thể áp dụng mã giới thiệu này");
        }

        ReferralTransaction tx = new ReferralTransaction();
        tx.setReferrer(referrer);
        tx.setReferee(referee);
        tx.setReferralCode(refCode.getCode());
        tx.setStatus(ReferralStatus.PENDING);
        tx.setRewardPoints(REFERRAL_REWARD_POINTS);
        return txRepository.save(tx);
    }

    /** Chỉ thưởng điểm cho cả 2 bên khi người được giới thiệu hoàn thành đơn hàng hợp lệ >= 300.000 ₫. */
    @Transactional
    public boolean rewardIfEligibleOnOrderCompleted(Order order) {
        if (order == null || order.getStatus() != OrderStatus.COMPLETED || order.getUser() == null) {
            return false;
        }
        if (order.getTotal() == null || order.getTotal().compareTo(MIN_QUALIFYING_ORDER) < 0) {
            return false;
        }
        Optional<ReferralTransaction> opt = txRepository.findByRefereeIdAndStatus(order.getUser().getId(), ReferralStatus.PENDING);
        if (opt.isEmpty()) {
            return false;
        }
        ReferralTransaction tx = opt.get();
        tx.setStatus(ReferralStatus.REWARDED);
        tx.setQualifyingOrder(order);
        tx.setRewardedAt(LocalDateTime.now());
        txRepository.save(tx);

        int pts = tx.getRewardPoints() > 0 ? tx.getRewardPoints() : REFERRAL_REWARD_POINTS;
        loyaltyService.applyPoints(tx.getReferrer().getId(), pts, true, LoyaltyTransactionType.REFERRAL_BONUS,
                "Thưởng giới thiệu bạn bè hoàn thành đơn " + order.getCode(), order);
        loyaltyService.applyPoints(tx.getReferee().getId(), pts, true, LoyaltyTransactionType.REFERRAL_BONUS,
                "Quà chào mừng từ mã giới thiệu " + tx.getReferralCode(), order);
        return true;
    }

    /** Thu hồi thưởng giới thiệu nếu đơn đủ điều kiện bị hoàn trả. */
    @Transactional
    public void revokeIfOrderReturned(Order order) {
        if (order == null) return;
        txRepository.findByQualifyingOrderIdAndStatus(order.getId(), ReferralStatus.REWARDED).ifPresent(tx -> {
            tx.setStatus(ReferralStatus.REVOKED);
            txRepository.save(tx);
            int pts = tx.getRewardPoints() > 0 ? tx.getRewardPoints() : REFERRAL_REWARD_POINTS;
            loyaltyService.applyPoints(tx.getReferrer().getId(), -pts, false, LoyaltyTransactionType.REFERRAL_REVOKE,
                    "Thu hồi thưởng giới thiệu do hoàn trả đơn " + order.getCode(), order);
            loyaltyService.applyPoints(tx.getReferee().getId(), -pts, false, LoyaltyTransactionType.REFERRAL_REVOKE,
                    "Thu hồi quà giới thiệu do hoàn trả đơn " + order.getCode(), order);
        });
    }

    @Transactional(readOnly = true)
    public List<ReferralTransaction> listReferredBy(Long userId) {
        return txRepository.findByReferrerIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Optional<ReferralTransaction> findAppliedBy(Long userId) {
        return txRepository.findByRefereeId(userId);
    }

    private String randomAlphaNum(int len) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }
}
