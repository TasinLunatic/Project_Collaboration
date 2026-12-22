package com.projectkanban.controller;

import com.projectkanban.dto.auth.AuthResponse;
import com.projectkanban.dto.auth.LoginRequest;
import com.projectkanban.dto.auth.RegisterRequest;
import com.projectkanban.dto.auth.SocialProviderDto;
import com.projectkanban.dto.common.MessageResponse;
import com.projectkanban.dto.user.UserProfileDto;
import com.projectkanban.service.AuthService;
import com.projectkanban.service.UserService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Registration, login, logout and current user")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final ObjectProvider<ClientRegistrationRepository> oauthClientRepository;

    public AuthController(AuthService authService,
                          UserService userService,
                          ObjectProvider<ClientRegistrationRepository> oauthClientRepository) {
        this.authService = authService;
        this.userService = userService;
        this.oauthClientRepository = oauthClientRepository;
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
     * Which social providers are enabled on this server. Public: the login
     * page uses it to show working buttons (enabled) or a setup dialog
     * (disabled). Nothing here pretends a provider works without credentials.
     */
    @GetMapping("/social-providers")
    @Operation(summary = "Enabled social sign-in providers")
    public List<SocialProviderDto> socialProviders() {
        Set<String> configured = new HashSet<>();
        ClientRegistrationRepository repository = oauthClientRepository.getIfAvailable();
        if (repository != null) {
            for (String id : List.of("google", "github", "apple")) {
                if (repository.findByRegistrationId(id) != null) {
                    configured.add(id);
                }
            }
        }
        return List.of(
                new SocialProviderDto("google", "Google", configured.contains("google"), null),
                new SocialProviderDto("github", "GitHub", configured.contains("github"), null),
                new SocialProviderDto("apple", "Apple", false,
                        "Apple requires an Apple Developer account and a JWT-based client "
                                + "secret, so it is not bundled. Use email & password, or "
                                + "enable GitHub/Google."));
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
    public UserProfileDto me() {
        return userService.getProfile(SecurityUtils.currentUserId());
    }
}
