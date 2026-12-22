package com.projectkanban.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectkanban.entity.User;
import com.projectkanban.mapper.UserMapper;
import com.projectkanban.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * After a successful social login: finds (or creates) the local user for the
 * provider identity, issues our own JWT, and redirects the browser to the
 * frontend callback with the session — the API then authenticates exactly
 * like an email/password login.
 */
@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final String frontendUrl;

    public OAuth2LoginSuccessHandler(AuthService authService,
                                     JwtService jwtService,
                                     ObjectMapper objectMapper,
                                     @Value("${app.frontend-url:http://localhost:3001}") String frontendUrl) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;

        User user = authService.findOrCreateOAuthUser(
                token.getAuthorizedClientRegistrationId(),
                token.getPrincipal().getAttributes());

        String jwt = jwtService.generateToken(user.getId(), user.getUsername());
        String userJson = objectMapper.writeValueAsString(UserMapper.toSummary(user));
        String userParam = URLEncoder.encode(
                Base64.getEncoder().encodeToString(userJson.getBytes(StandardCharsets.UTF_8)),
                StandardCharsets.UTF_8);

        response.sendRedirect(frontendUrl + "/auth-callback?token="
                + URLEncoder.encode(jwt, StandardCharsets.UTF_8)
                + "&user=" + userParam);
    }
}
