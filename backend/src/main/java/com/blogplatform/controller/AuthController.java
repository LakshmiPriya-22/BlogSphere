package com.blogplatform.controller;


import com.blogplatform.dto.Dtos.*;
import com.blogplatform.model.Role;
import com.blogplatform.model.User;
import com.blogplatform.repository.UserRepository;
import com.blogplatform.security.JwtUtil;
import com.blogplatform.service.Mapper;
import jakarta.validation.Valid;



import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.AuthenticationException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtUtil jwt;
    private final Mapper mapper;

    public AuthController(UserRepository users, PasswordEncoder encoder, AuthenticationManager authManager, JwtUtil jwt, Mapper mapper) {
        this.users = users;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwt = jwt;
        this.mapper = mapper;
    }


    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        if (users.existsByUsername(req.username().trim()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        User u = new User();
        u.setUsername(req.username().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(req.password()));
        u.setRole(Role.USER);
        users.save(u);
        return new AuthResponse(jwt.generate(u.getEmail(), u.getRole().name()), mapper.user(u));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        try {
            authManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));
        } catch (DisabledException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account has been suspended by an administrator");
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect email or password");
        }
        User u = users.findByEmail(email).orElseThrow();
        return new AuthResponse(jwt.generate(u.getEmail(), u.getRole().name()), mapper.user(u));
    }
}
