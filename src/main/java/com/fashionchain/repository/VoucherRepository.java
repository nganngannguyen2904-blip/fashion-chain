package com.fashionchain.repository;

import com.fashionchain.entity.Voucher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Optional<Voucher> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            select v from Voucher v
            where (:kw is null or lower(v.code) like lower(concat('%', :kw, '%'))
                   or lower(v.name) like lower(concat('%', :kw, '%')))
              and (:active is null or v.active = :active)
            order by v.createdAt desc, v.id desc
            """)
    Page<Voucher> adminSearch(@Param("kw") String keyword, @Param("active") Boolean active, Pageable pageable);

    @Query("""
            select v from Voucher v
            where v.active = true and v.startAt <= :now and v.endAt >= :now
              and (v.maxUses is null or v.usedCount < v.maxUses)
            order by v.endAt asc
            """)
    List<Voucher> findAvailable(@Param("now") LocalDateTime now);

    /** Tăng số lượt dùng nguyên tử: tránh vượt maxUses khi nhiều khách checkout đồng thời. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Voucher v set v.usedCount = v.usedCount + 1
            where v.id = :id and v.active = true
              and (v.maxUses is null or v.usedCount < v.maxUses)
            """)
    int incrementUsedCountIfAvailable(@Param("id") Long id);
}
