package com.fashionchain.service;

import com.fashionchain.entity.LoyaltyAccount;
import com.fashionchain.entity.LoyaltyTransaction;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.LoyaltyTier;
import com.fashionchain.entity.enums.LoyaltyTransactionType;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.LoyaltyAccountRepository;
import com.fashionchain.repository.LoyaltyTransactionRepository;
import com.fashionchain.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class LoyaltyService {

    /** 10.000 ₫ giá trị đơn hàng thuần = 1 điểm NẾP Circle. */
    public static final BigDecimal VND_PER_POINT = new BigDecimal("10000");

    private final LoyaltyAccountRepository accountRepository;
    private final LoyaltyTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public LoyaltyService(LoyaltyAccountRepository accountRepository,
                          LoyaltyTransactionRepository transactionRepository,
                          UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public LoyaltyAccount getOrCreateAccount(Long userId) {
        return accountRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
            LoyaltyAccount acc = new LoyaltyAccount();
            acc.setUser(user);
            acc.setTier(LoyaltyTier.MEMBER);
            acc.setPointsBalance(0);
            acc.setLifetimePoints(0);
            acc.setPersonalizationEnabled(true);
            return accountRepository.save(acc);
        });
    }

    @Transactional(readOnly = true)
    public List<LoyaltyTransaction> history(Long userId) {
        return transactionRepository.findTop30ByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    /** Cộng điểm khi đơn hàng hoàn thành (idempotent, chỉ cộng 1 lần cho mỗi đơn). */
    @Transactional
    public int awardForCompletedOrder(Order order) {
        if (order == null || order.getStatus() != OrderStatus.COMPLETED || order.getUser() == null) {
            return 0;
        }
        if (transactionRepository.existsByOrderIdAndType(order.getId(), LoyaltyTransactionType.EARN_ORDER)) {
            return 0;
        }
        BigDecimal net = order.getTotal().subtract(order.getDiscountAmount() == null ? BigDecimal.ZERO : order.getDiscountAmount());
        if (net.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        int earned = net.divide(VND_PER_POINT, 0, RoundingMode.DOWN).intValue();
        if (earned <= 0) {
            return 0;
        }
        applyPoints(order.getUser().getId(), earned, true, LoyaltyTransactionType.EARN_ORDER,
                "Tích điểm từ đơn hàng hoàn thành " + order.getCode(), order);
        return earned;
    }

    /** Thu hồi điểm khi đơn hàng được trả hàng/hoàn tiền. */
    @Transactional
    public void revokeForReturnedOrder(Order order) {
        if (order == null || order.getUser() == null) return;
        if (transactionRepository.existsByOrderIdAndType(order.getId(), LoyaltyTransactionType.REVOKE_RETURN)) {
            return;
        }
        transactionRepository.findFirstByOrderIdAndType(order.getId(), LoyaltyTransactionType.EARN_ORDER)
                .ifPresent(earnedTx -> applyPoints(
                        order.getUser().getId(),
                        -Math.abs(earnedTx.getPointsDelta()),
                        false,
                        LoyaltyTransactionType.REVOKE_RETURN,
                        "Điều chỉnh trừ điểm do trả hàng đơn " + order.getCode(),
                        order
                ));
    }

    @Transactional
    public void applyPoints(Long userId, int delta, boolean countTowardsTier,
                            LoyaltyTransactionType type, String reason, Order order) {
        LoyaltyAccount acc = getOrCreateAccount(userId);
        int newBalance = Math.max(0, acc.getPointsBalance() + delta);
        acc.setPointsBalance(newBalance);
        if (countTowardsTier && delta > 0) {
            acc.setLifetimePoints(acc.getLifetimePoints() + delta);
            acc.setTier(LoyaltyTier.resolve(acc.getLifetimePoints()));
        } else if (delta < 0 && type == LoyaltyTransactionType.REVOKE_RETURN) {
            acc.setLifetimePoints(Math.max(0, acc.getLifetimePoints() + delta));
            acc.setTier(LoyaltyTier.resolve(acc.getLifetimePoints()));
        }
        accountRepository.save(acc);

        LoyaltyTransaction tx = new LoyaltyTransaction();
        tx.setUser(acc.getUser());
        tx.setPointsDelta(delta);
        tx.setType(type);
        tx.setReason(reason);
        tx.setOrder(order);
        transactionRepository.save(tx);
    }

    @Transactional
    public void setPersonalization(Long userId, boolean enabled) {
        LoyaltyAccount acc = getOrCreateAccount(userId);
        acc.setPersonalizationEnabled(enabled);
        accountRepository.save(acc);
    }
}
