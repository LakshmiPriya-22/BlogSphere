package com.blogplatform.repository;

import com.blogplatform.model.Article;
import com.blogplatform.model.ArticleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Long> {

    @Query("select a from Article a where a.status = :status and a.hidden = false and a.author.banned = false "
         + "and (:cat is null or a.category.id = :cat) "
         + "and (:author is null or a.author.id = :author) "
         + "and (lower(a.title) like lower(concat('%', :q, '%')) "
         + "  or lower(a.content) like lower(concat('%', :q, '%')) "
         + "  or lower(a.summary) like lower(concat('%', :q, '%')) "
         + "  or lower(a.author.username) like lower(concat('%', :q, '%')))")
    Page<Article> search(@Param("q") String q, @Param("cat") Long categoryId, @Param("author") Long authorId,
                         @Param("status") ArticleStatus status, Pageable pageable);

    @Query("select a from Article a where a.status = :status and a.hidden = false and a.author.banned = false "
         + "and a.author.id in (select f.following.id from Follow f where f.follower.id = :uid)")
    Page<Article> feed(@Param("uid") Long userId, @Param("status") ArticleStatus status, Pageable pageable);

    List<Article> findByAuthorIdOrderByCreatedAtDesc(Long authorId);
    List<Article> findByAuthorId(Long authorId);
    long countByAuthorIdAndStatus(Long authorId, ArticleStatus status);
    long countByAuthorIdAndStatusAndHiddenFalse(Long authorId, ArticleStatus status);
    long countByAuthorId(Long authorId);
    long countByStatus(ArticleStatus status);
    long countByHiddenTrue();

    @Modifying
    @Query("update Article a set a.category = null where a.category.id = :id")
    void clearCategory(@Param("id") Long categoryId);
}
