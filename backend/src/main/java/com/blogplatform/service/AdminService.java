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
public class AdminService {
    private final UserRepository users;
    private final ArticleRepository articles;
    private final CommentRepository comments;
    private final LikeRepository likes;
    private final FollowRepository follows;
    private final CategoryRepository categories;
    private final ArticleService articleService;
    private final UserService userService;
    private final Mapper mapper;

    public AdminService(UserRepository users, ArticleRepository articles, CommentRepository comments, LikeRepository likes, FollowRepository follows, CategoryRepository categories, ArticleService articleService, UserService userService, Mapper mapper) {
        this.users = users;
        this.articles = articles;
        this.comments = comments;
        this.likes = likes;
        this.follows = follows;
        this.categories = categories;
        this.articleService = articleService;
        this.userService = userService;
        this.mapper = mapper;
    }


    public Map<String, Object> stats() {
        return Map.of(
                "users", users.count(),
                "articles", articles.count(),
                "published", articles.countByStatus(ArticleStatus.PUBLISHED),
                "hidden", articles.countByHiddenTrue(),
                "comments", comments.count(),
                "likes", likes.count());
    }

    // ---------- users ----------
    public List<UserDto> users() {
        return users.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream().map(mapper::user).toList();
    }

    @Transactional
    public UserDto toggleBan(Long id) {
        User u = userService.getOrThrow(id);
        if (u.getRole() == Role.ADMIN)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrators cannot be suspended");
        u.setBanned(!u.isBanned());
        return mapper.user(users.save(u));
    }

    @Transactional
    public void deleteUser(Long id) {
        User u = userService.getOrThrow(id);
        if (u.getRole() == Role.ADMIN)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrators cannot be deleted");
        for (Article a : articles.findByAuthorId(id)) articleService.removeArticle(a);
        comments.deleteByUserId(id);
        likes.deleteByUserId(id);
        follows.deleteByFollowerId(id);
        follows.deleteByFollowingId(id);
        users.delete(u);
    }

    // ---------- articles ----------
    public PageResponse<ArticleDto> articles(int page, int size) {
        Page<Article> p = articles.findAll(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResponse<>(p.getContent().stream().map(a -> mapper.article(a, false, null)).toList(),
                p.getNumber(), p.getTotalPages(), p.getTotalElements());
    }

    @Transactional
    public ArticleDto toggleHidden(Long id) {
        Article a = articles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        a.setHidden(!a.isHidden());
        return mapper.article(articles.save(a), false, null);
    }

    @Transactional
    public void deleteArticle(Long id) {
        Article a = articles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        articleService.removeArticle(a);
    }

    // ---------- comments ----------
    public List<CommentDto> comments() {
        return comments.findAll(PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream().map(mapper::comment).toList();
    }

    @Transactional
    public void deleteComment(Long id) {
        if (!comments.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
        comments.deleteById(id);
    }

    // ---------- categories ----------
    @Transactional
    public Category addCategory(String name) {
        String n = name.trim();
        if (categories.existsByNameIgnoreCase(n))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        return categories.save(new Category(n));
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categories.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found");
        articles.clearCategory(id);
        categories.deleteById(id);
    }
}
