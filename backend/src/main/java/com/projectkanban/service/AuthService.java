package com.projectkanban.service;

import com.projectkanban.dto.auth.AuthResponse;
import com.projectkanban.dto.auth.LoginRequest;
import com.projectkanban.dto.auth.RegisterRequest;
import com.projectkanban.entity.User;
import com.projectkanban.exception.BadRequestException;
import com.projectkanban.exception.ConflictException;
import com.projectkanban.exception.UnauthorizedException;
import com.projectkanban.mapper.UserMapper;
import com.projectkanban.repository.UserRepository;
import com.projectkanban.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Registration, login and token issuing.
 *
 * <p>Registration grants NO project-level privileges: a new user has no
 * memberships until a Team Leader adds them to a project.</p>
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Registers a new account and auto-logs the user in (201 + token). */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match");
        }
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new ConflictException("Username '" + request.username() + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("Email '" + request.email() + "' is already registered");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setShowEmail(true); // privacy default: email visible in rosters
        // BCrypt: the hash is the only thing ever stored or returned.
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        return new AuthResponse(
                jwtService.generateToken(user.getId(), user.getUsername()),
                UserMapper.toSummary(user));
    }

    /**
     * Social sign-in (Change Request 5): finds the local user for a provider
     * identity, or creates one. Accounts LINK automatically by email when the
     * provider email matches an existing account; otherwise a new account is
     * created with a synthesized username/email and a random password hash
     * (password login is disabled until the user sets one — impossible to
     * guess, by design).
     */
    @Transactional
    public User findOrCreateOAuthUser(String provider, Map<String, Object> attributes) {
        String email = firstNonBlank(attributes.get("email"));
        if (email != null) {
            User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
            if (existing != null) {
                return existing; // account linking by email
            }
        }

        String providerId = firstNonBlank(
                attributes.get("sub"), attributes.get("id"), attributes.get("login"),
                UUID.randomUUID().toString().substring(0, 8));
        String displayName = firstNonBlank(
                attributes.get("name"), attributes.get("login"), provider + "_user");

        String username = uniqueUsername(sanitizeUsername(provider + "_" + providerId));

        User user = new User();
        user.setFullName(displayName.length() > 100 ? displayName.substring(0, 100) : displayName);
        user.setUsername(username);
        user.setEmail(email != null ? email.toLowerCase() : username + "@oauth.local");
        user.setShowEmail(true);
        // random BCrypt hash: email/password login stays disabled for this account
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        userRepository.save(user);
        return user;
    }

    private String firstNonBlank(Object... values) {
        for (Object value : values) {
            if (value != null && !value.toString().isBlank()) {
                return value.toString().trim();
            }
        }
        return null;
    }

    private String sanitizeUsername(String raw) {
        String sanitized = raw.toLowerCase().replaceAll("[^a-z0-9._-]", "_");
        return sanitized.length() > 40 ? sanitized.substring(0, 40) : sanitized;
    }

    private String uniqueUsername(String base) {
        String candidate = base;
        int suffix = 1;
        while (userRepository.existsByUsernameIgnoreCase(candidate)) {
            candidate = base + suffix++;
        }
        return candidate;
    }

    /** Authenticates with username OR email and returns a fresh JWT. */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username().trim(), request.password()));
        } catch (BadCredentialsException ex) {
            // One generic message for unknown user AND wrong password:
            // never reveal which of the two was wrong.
            throw new UnauthorizedException("Invalid username or password");
        }

        User user = userRepository.findByUsernameOrEmailIgnoreCase(request.username().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid username or password"));

        return new AuthResponse(
                jwtService.generateToken(user.getId(), user.getUsername()),
                UserMapper.toSummary(user));
    }
}
