package com.blogplatform.controller;

import com.blogplatform.dto.Dtos.*;
import com.blogplatform.service.ArticleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {
    private final ArticleService service;

    public ArticleController(ArticleService service) {
        this.service = service;
    }


    @GetMapping
    public PageResponse<ArticleDto> search(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) Long categoryId,
                                           @RequestParam(required = false) Long authorId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "9") int size) {
        return service.search(q, categoryId, authorId, page, size);
    }

    @GetMapping("/feed")
    public PageResponse<ArticleDto> feed(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "9") int size) {
        return service.feed(page, size);
    }

    @GetMapping("/mine")
    public List<ArticleDto> mine() { return service.mine(); }

    @GetMapping("/{id}")
    public ArticleDto get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    public ArticleDto create(@Valid @RequestBody ArticleRequest req) { return service.create(req); }

    @PutMapping("/{id}")
    public ArticleDto update(@PathVariable Long id, @Valid @RequestBody ArticleRequest req) { return service.update(id, req); }

    @PatchMapping("/{id}/status")
    public ArticleDto status(@PathVariable Long id, @RequestParam String value) { return service.setStatus(id, value); }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        service.delete(id);
        return Map.of("message", "Article deleted");
    }

    @PostMapping("/{id}/like")
    public Map<String, Object> like(@PathVariable Long id) { return service.toggleLike(id); }

    @GetMapping("/{id}/comments")
    public List<CommentDto> comments(@PathVariable Long id) { return service.comments(id); }

    @PostMapping("/{id}/comments")
    public CommentDto addComment(@PathVariable Long id, @Valid @RequestBody CommentRequest req) {
        return service.addComment(id, req);
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    public Map<String, String> deleteComment(@PathVariable Long id, @PathVariable Long commentId) {
        service.deleteComment(id, commentId);
        return Map.of("message", "Comment deleted");
    }
}
