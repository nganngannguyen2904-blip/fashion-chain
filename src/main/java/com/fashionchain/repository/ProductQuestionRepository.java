package com.fashionchain.repository;

import com.fashionchain.entity.ProductQuestion;
import com.fashionchain.entity.enums.QuestionStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductQuestionRepository extends JpaRepository<ProductQuestion, Long> {

    @EntityGraph(attributePaths = {"user", "answeredBy"})
    List<ProductQuestion> findByProductIdAndStatusOrderByCreatedAtDesc(Long productId, QuestionStatus status);

    @EntityGraph(attributePaths = {"product", "user", "answeredBy"})
    List<ProductQuestion> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"product", "user", "answeredBy"})
    List<ProductQuestion> findByStatusOrderByCreatedAtDesc(QuestionStatus status);
}
