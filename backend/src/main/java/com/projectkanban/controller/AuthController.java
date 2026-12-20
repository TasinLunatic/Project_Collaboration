package com.projectkanban.controller;

import com.projectkanban.dto.auth.AuthResponse;
import com.projectkanban.dto.auth.LoginRequest;
import com.projectkanban.dto.auth.RegisterRequest;
import com.projectkanban.dto.common.MessageResponse;
import com.projectkanban.dto.user.UserProfileDto;
import com.projectkanban.security.UserPrincipal;
import com.projectkanban.service.AuthService;
import com.projectkanban.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration, login, logout and current user")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new account (auto-login, returns JWT)")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Login with username or email, returns JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * Stateless logout: JWTs are self-contained, so "logging out" means the
     * client discards its token. The endpoint exists for API completeness and
     * to keep the contract stable if a token blacklist is added later.
     */
    @PostMapping("/logout")
    @Operation(summary = "Logout (client discards the JWT)")
    public MessageResponse logout() {
        return new MessageResponse("Logged out successfully");
    }

    @GetMapping("/me")
    @Operation(summary = "Profile of the currently authenticated user")
    public UserProfileDto me(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return userService.getProfile(principal.getId());
    }
}
