package com.blogplatform.model;

import jakarta.persistence.*;

@Entity
@Table(name = "article_likes", uniqueConstraints = @UniqueConstraint(columnNames = {"article_id", "user_id"}))

public class ArticleLike {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Article article;
    @ManyToOne(optional = false)
    private User user;

    public ArticleLike() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Article getArticle() { return article; }
    public void setArticle(Article article) { this.article = article; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
