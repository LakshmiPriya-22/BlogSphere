package com.blogplatform.repository;

import com.blogplatform.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByArticleIdOrderByCreatedAtAsc(Long articleId);
    long countByArticleId(Long articleId);
    long countByArticleAuthorId(Long authorId);
    void deleteByArticleId(Long articleId);
    void deleteByUserId(Long userId);
}
