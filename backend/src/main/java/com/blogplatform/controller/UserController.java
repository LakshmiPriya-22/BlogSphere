package com.blogplatform.controller;

import com.blogplatform.dto.Dtos.*;
import com.blogplatform.service.Mapper;
import com.blogplatform.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;
    private final Mapper mapper;

    public UserController(UserService userService, Mapper mapper) {
        this.userService = userService;
        this.mapper = mapper;
    }


    @GetMapping("/me")
    public UserDto me() { return mapper.user(userService.currentUser()); }

    @PutMapping("/me")
    public UserDto updateMe(@Valid @RequestBody ProfileUpdateRequest req) { return userService.updateMe(req); }

    @GetMapping("/me/dashboard")
    public Map<String, Object> dashboard() { return userService.dashboard(); }

    @GetMapping("/me/following")
    public List<ProfileDto> following() { return userService.following(); }

    @GetMapping("/{id}/profile")
    public ProfileDto profile(@PathVariable Long id) { return userService.profile(id); }

    @PostMapping("/{id}/follow")
    public Map<String, Object> follow(@PathVariable Long id) { return userService.toggleFollow(id); }
}
