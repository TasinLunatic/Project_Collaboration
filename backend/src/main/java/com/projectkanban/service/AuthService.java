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
