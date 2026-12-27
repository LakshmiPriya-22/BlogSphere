package com.blogplatform.service;

import com.blogplatform.dto.Dtos.*;
import com.blogplatform.model.*;
import com.blogplatform.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Service
public class ArticleService {
    private final ArticleRepository articles;
    private final CategoryRepository categories;
    private final CommentRepository comments;
    private final LikeRepository likes;
    private final UserService userService;
    private final Mapper mapper;

    public ArticleService(ArticleRepository articles, CategoryRepository categories, CommentRepository comments, LikeRepository likes, UserService userService, Mapper mapper) {
        this.articles = articles;
        this.categories = categories;
        this.comments = comments;
        this.likes = likes;
        this.userService = userService;
        this.mapper = mapper;
    }


    // ---------- explore / search ----------
    public PageResponse<ArticleDto> search(String q, Long categoryId, Long authorId, int page, int size) {
        User me = userService.currentUserOrNull();
        Page<Article> p = articles.search(q == null ? "" : q.trim(), categoryId, authorId, ArticleStatus.PUBLISHED,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "createdAt")));
        return toPage(p, me);
    }

    public PageResponse<ArticleDto> feed(int page, int size) {
        User me = userService.currentUser();
        Page<Article> p = articles.feed(me.getId(), ArticleStatus.PUBLISHED,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by(Sort.Direction.DESC, "createdAt")));
        return toPage(p, me);
    }

    public List<ArticleDto> mine() {
        User me = userService.currentUser();
        return articles.findByAuthorIdOrderByCreatedAtDesc(me.getId()).stream()
                .map(a -> mapper.article(a, false, me)).toList();
    }

    public ArticleDto get(Long id) {
        User me = userService.currentUserOrNull();
        Article a = find(id);
        boolean publicVisible = a.getStatus() == ArticleStatus.PUBLISHED && !a.isHidden() && !a.getAuthor().isBanned();
        boolean owner = me != null && me.getId().equals(a.getAuthor().getId());
        boolean admin = me != null && me.getRole() == Role.ADMIN;
        if (!publicVisible && !owner && !admin)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found");
        return mapper.article(a, true, me);
    }

    // ---------- author actions ----------
    @Transactional
    public ArticleDto create(ArticleRequest req) {
        User me = userService.currentUser();
        Article a = new Article();
        a.setAuthor(me);
        apply(a, req);
        return mapper.article(articles.save(a), true, me);
    }

    @Transactional
    public ArticleDto update(Long id, ArticleRequest req) {
        User me = userService.currentUser();
        Article a = find(id);
        requireOwner(a, me);
        apply(a, req);
        return mapper.article(articles.save(a), true, me);
    }

    @Transactional
    public ArticleDto setStatus(Long id, String value) {
        User me = userService.currentUser();
        Article a = find(id);
        requireOwner(a, me);
        a.setStatus(parseStatus(value, a.getStatus()));
        return mapper.article(articles.save(a), false, me);
    }

    @Transactional
    public void delete(Long id) {
        User me = userService.currentUser();
        Article a = find(id);
        requireOwner(a, me);
        removeArticle(a);
    }

    /** Deletes an article together with its comments and likes. */
    @Transactional
    public void removeArticle(Article a) {
        comments.deleteByArticleId(a.getId());
        likes.deleteByArticleId(a.getId());
        articles.delete(a);
    }

    // ---------- likes ----------
    @Transactional
    public Map<String, Object> toggleLike(Long id) {
        User me = userService.currentUser();
        Article a = findInteractive(id);
        var existing = likes.findByArticleIdAndUserId(a.getId(), me.getId());
        boolean liked;
        if (existing.isPresent()) {
            likes.delete(existing.get());
            liked = false;
        } else {
            ArticleLike l = new ArticleLike();
            l.setArticle(a);
            l.setUser(me);
            likes.save(l);
            liked = true;
        }
        return Map.of("liked", liked, "likeCount", likes.countByArticleId(a.getId()));
    }

    // ---------- comments ----------
    public List<CommentDto> comments(Long articleId) {
        get(articleId); // enforces visibility rules
        return comments.findByArticleIdOrderByCreatedAtAsc(articleId).stream().map(mapper::comment).toList();
    }

    @Transactional
    public CommentDto addComment(Long articleId, CommentRequest req) {
        User me = userService.currentUser();
        Article a = findInteractive(articleId);
        Comment c = new Comment();
        c.setArticle(a);
        c.setUser(me);
        c.setContent(req.content().trim());
        return mapper.comment(comments.save(c));
    }

    @Transactional
    public void deleteComment(Long articleId, Long commentId) {
        User me = userService.currentUser();
        Comment c = comments.findById(commentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
        if (!c.getArticle().getId().equals(articleId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
        boolean allowed = c.getUser().getId().equals(me.getId())
                || c.getArticle().getAuthor().getId().equals(me.getId())
                || me.getRole() == Role.ADMIN;
        if (!allowed) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this comment");
        comments.delete(c);
    }

    // ---------- helpers ----------
    private Article find(Long id) {
        return articles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
    }

    private Article findInteractive(Long id) {
        Article a = find(id);
        if (a.getStatus() != ArticleStatus.PUBLISHED || a.isHidden() || a.getAuthor().isBanned())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found");
        return a;
    }

    private void requireOwner(Article a, User me) {
        if (!a.getAuthor().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage your own articles");
    }

    private void apply(Article a, ArticleRequest req) {
        a.setTitle(req.title().trim());
        a.setContent(req.content());
        String summary = req.summary();
        if (summary == null || summary.isBlank()) {
            String plain = req.content().replaceAll("\\s+", " ").trim();
            summary = plain.length() > 200 ? plain.substring(0, 200) + "..." : plain;
        }
        a.setSummary(summary.trim());
        if (req.categoryId() == null) {
            a.setCategory(null);
        } else {
            a.setCategory(categories.findById(req.categoryId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category")));
        }
        a.setStatus(parseStatus(req.status(), a.getStatus() == null ? ArticleStatus.DRAFT : a.getStatus()));
    }

    private ArticleStatus parseStatus(String s, ArticleStatus fallback) {
        if (s == null || s.isBlank()) return fallback;
        try {
            return ArticleStatus.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be DRAFT or PUBLISHED");
        }
    }

    private PageResponse<ArticleDto> toPage(Page<Article> p, User me) {
        return new PageResponse<>(p.getContent().stream().map(a -> mapper.article(a, false, me)).toList(),
                p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }
}
