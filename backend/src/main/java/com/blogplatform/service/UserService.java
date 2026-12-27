package com.blogplatform.service;

import com.blogplatform.dto.Dtos.*;
import com.blogplatform.model.*;
import com.blogplatform.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Service
public class UserService {
    private final UserRepository users;
    private final FollowRepository follows;
    private final ArticleRepository articles;
    private final LikeRepository likes;
    private final CommentRepository comments;
    private final Mapper mapper;

    public UserService(UserRepository users, FollowRepository follows, ArticleRepository articles, LikeRepository likes, CommentRepository comments, Mapper mapper) {
        this.users = users;
        this.follows = follows;
        this.articles = articles;
        this.likes = likes;
        this.comments = comments;
        this.mapper = mapper;
    }


    /** Logged-in user, or null for anonymous visitors. */
    public User currentUserOrNull() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return null;
        return users.findByEmail(a.getName()).orElse(null);
    }

    public User currentUser() {
        User u = currentUserOrNull();
        if (u == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue");
        return u;
    }

    public User getOrThrow(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public ProfileDto profile(Long id) {
        User u = getOrThrow(id);
        if (u.isBanned()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        return mapper.profile(u, currentUserOrNull());
    }

    @Transactional
    public UserDto updateMe(ProfileUpdateRequest req) {
        User u = currentUser();
        u.setBio(req.bio());
        u.setAvatarUrl(req.avatarUrl());
        return mapper.user(users.save(u));
    }

    @Transactional
    public Map<String, Object> toggleFollow(Long targetId) {
        User me = currentUser();
        User target = getOrThrow(targetId);
        if (me.getId().equals(target.getId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot follow yourself");
        var existing = follows.findByFollowerIdAndFollowingId(me.getId(), target.getId());
        boolean following;
        if (existing.isPresent()) {
            follows.delete(existing.get());
            following = false;
        } else {
            Follow f = new Follow();
            f.setFollower(me);
            f.setFollowing(target);
            follows.save(f);
            following = true;
        }
        return Map.of("following", following, "followers", follows.countByFollowingId(target.getId()));
    }

    public List<ProfileDto> following() {
        User me = currentUser();
        return follows.findByFollowerId(me.getId()).stream()
                .map(f -> mapper.profile(f.getFollowing(), me)).toList();
    }

    public Map<String, Object> dashboard() {
        User me = currentUser();
        Long id = me.getId();
        return Map.of(
                "totalArticles", articles.countByAuthorId(id),
                "published", articles.countByAuthorIdAndStatus(id, ArticleStatus.PUBLISHED),
                "drafts", articles.countByAuthorIdAndStatus(id, ArticleStatus.DRAFT),
                "totalLikes", likes.countByArticleAuthorId(id),
                "totalComments", comments.countByArticleAuthorId(id),
                "followers", follows.countByFollowingId(id),
                "following", follows.countByFollowerId(id));
    }
}
