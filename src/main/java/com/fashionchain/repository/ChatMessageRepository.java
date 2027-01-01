package com.fashionchain.repository;

import com.fashionchain.entity.ChatMessage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    @EntityGraph(attributePaths = {"customer", "sender"})
    List<ChatMessage> findByCustomerIdOrderByCreatedAtAscIdAsc(Long customerId);

    /** Tin nhắn mới nhất của mỗi hội thoại, cho danh sách chat phía nhân viên. */
    @EntityGraph(attributePaths = {"customer", "sender"})
    @Query("""
            select m from ChatMessage m
            where m.id in (select max(m2.id) from ChatMessage m2 group by m2.customer.id)
            order by m.createdAt desc, m.id desc
            """)
    List<ChatMessage> findLatestPerCustomer();

    @Modifying
    @Query("update ChatMessage m set m.read = true where m.customer.id = :customerId and m.sender.id <> :readerId and m.read = false")
    int markReadByReader(@Param("customerId") Long customerId, @Param("readerId") Long readerId);

    @Query("select count(m) from ChatMessage m where m.customer.id = :customerId and m.sender.id <> :readerId and m.read = false")
    long countUnreadForReader(@Param("customerId") Long customerId, @Param("readerId") Long readerId);
}
