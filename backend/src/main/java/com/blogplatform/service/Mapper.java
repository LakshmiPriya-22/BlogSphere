package com.blogplatform.service;

import com.blogplatform.dto.Dtos.*;
import com.blogplatform.model.*;
import com.blogplatform.repository.*;
import org.springframework.stereotype.Component;

@Component
public class Mapper {
    private final LikeRepository likes;
    private final CommentRepository comments;
    private final FollowRepository follows;
    private final ArticleRepository articles;

    public Mapper(LikeRepository likes, CommentRepository comments, FollowRepository follows, ArticleRepository articles) {
        this.likes = likes;
        this.comments = comments;
        this.follows = follows;
        this.articles = articles;
    }


    public UserDto user(User u) {
        return new UserDto(u.getId(), u.getUsername(), u.getEmail(), u.getBio(), u.getAvatarUrl(),
                u.getRole().name(), u.isBanned(), u.getCreatedAt());
    }

    public ProfileDto profile(User u, User me) {
        boolean following = me != null && follows.existsByFollowerIdAndFollowingId(me.getId(), u.getId());
        return new ProfileDto(u.getId(), u.getUsername(), u.getBio(), u.getAvatarUrl(), u.getCreatedAt(),
                follows.countByFollowingId(u.getId()), follows.countByFollowerId(u.getId()),
                articles.countByAuthorIdAndStatusAndHiddenFalse(u.getId(), ArticleStatus.PUBLISHED), following);
    }

    public ArticleDto article(Article a, boolean withContent, User me) {
        Category c = a.getCategory();
        return new ArticleDto(a.getId(), a.getTitle(), a.getSummary(), withContent ? a.getContent() : null,
                c == null ? null : c.getId(), c == null ? null : c.getName(),
                a.getAuthor().getId(), a.getAuthor().getUsername(), a.getStatus().name(), a.isHidden(),
                likes.countByArticleId(a.getId()), comments.countByArticleId(a.getId()),
                me != null && likes.existsByArticleIdAndUserId(a.getId(), me.getId()),
                a.getCreatedAt(), a.getUpdatedAt());
    }

    public CommentDto comment(Comment c) {
        return new CommentDto(c.getId(), c.getArticle().getId(), c.getArticle().getTitle(),
                c.getUser().getId(), c.getUser().getUsername(), c.getContent(), c.getCreatedAt());
    }
}
