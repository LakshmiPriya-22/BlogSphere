package com.blogplatform.repository;

import com.blogplatform.model.ArticleLike;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LikeRepository extends JpaRepository<ArticleLike, Long> {
    Optional<ArticleLike> findByArticleIdAndUserId(Long articleId, Long userId);
    boolean existsByArticleIdAndUserId(Long articleId, Long userId);
    long countByArticleId(Long articleId);
    long countByArticleAuthorId(Long authorId);
    void deleteByArticleId(Long articleId);
    void deleteByUserId(Long userId);
}
