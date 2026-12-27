package com.blogplatform.controller;

import com.blogplatform.dto.Dtos.*;
import com.blogplatform.model.Category;
import com.blogplatform.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/** All endpoints here require ROLE_ADMIN (enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }


    @GetMapping("/stats")
    public Map<String, Object> stats() { return admin.stats(); }

    @GetMapping("/users")
    public List<UserDto> users() { return admin.users(); }

    @PatchMapping("/users/{id}/ban")
    public UserDto ban(@PathVariable Long id) { return admin.toggleBan(id); }

    @DeleteMapping("/users/{id}")
    public Map<String, String> deleteUser(@PathVariable Long id) {
        admin.deleteUser(id);
        return Map.of("message", "User deleted");
    }

    @GetMapping("/articles")
    public PageResponse<ArticleDto> articles(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return admin.articles(page, size);
    }

    @PatchMapping("/articles/{id}/hide")
    public ArticleDto hide(@PathVariable Long id) { return admin.toggleHidden(id); }

    @DeleteMapping("/articles/{id}")
    public Map<String, String> deleteArticle(@PathVariable Long id) {
        admin.deleteArticle(id);
        return Map.of("message", "Article deleted");
    }

    @GetMapping("/comments")
    public List<CommentDto> comments() { return admin.comments(); }

    @DeleteMapping("/comments/{id}")
    public Map<String, String> deleteComment(@PathVariable Long id) {
        admin.deleteComment(id);
        return Map.of("message", "Comment deleted");
    }

    @PostMapping("/categories")
    public Category addCategory(@Valid @RequestBody CategoryRequest req) { return admin.addCategory(req.name()); }

    @DeleteMapping("/categories/{id}")
    public Map<String, String> deleteCategory(@PathVariable Long id) {
        admin.deleteCategory(id);
        return Map.of("message", "Category deleted");
    }
}
