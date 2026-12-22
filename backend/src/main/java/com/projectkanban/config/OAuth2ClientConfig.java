package com.projectkanban.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

import java.util.ArrayList;
import java.util.List;

/**
 * Social sign-in providers (Change Request 5).
 *
 * <p>Registrations are built ONLY from environment credentials
 * (GITHUB_CLIENT_ID / GOOGLE_CLIENT_ID etc.), so:</p>
 * <ul>
 *   <li>without credentials, the OAuth endpoints simply don't exist and the
 *       frontend shows an explanatory dialog instead of broken buttons,</li>
 *   <li>with credentials in backend/.env.properties + a restart, the buttons
 *       become live — no code changes.</li>
 * </ul>
 * Apple is intentionally not bundled: it requires an Apple Developer account
 * and a JWT-based client secret (documented in the UI dialog).
 */
@Configuration
public class OAuth2ClientConfig {

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${GITHUB_CLIENT_ID:}") String githubClientId,
            @Value("${GITHUB_CLIENT_SECRET:}") String githubClientSecret,
            @Value("${GOOGLE_CLIENT_ID:}") String googleClientId,
            @Value("${GOOGLE_CLIENT_SECRET:}") String googleClientSecret) {

        List<ClientRegistration> registrations = new ArrayList<>();
        if (isSet(githubClientId) && isSet(githubClientSecret)) {
            registrations.add(githubRegistration(githubClientId, githubClientSecret));
        }
        if (isSet(googleClientId) && isSet(googleClientSecret)) {
            registrations.add(googleRegistration(googleClientId, googleClientSecret));
        }
        if (registrations.isEmpty()) {
            // No provider configured: a no-op repository (the in-memory
            // implementation rejects empty lists).
            return registrationId -> null;
        }
        return new InMemoryClientRegistrationRepository(registrations);
    }

    private ClientRegistration githubRegistration(String clientId, String clientSecret) {
        return ClientRegistration.withRegistrationId("github")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("read:user", "user:email")
                .authorizationUri("https://github.com/login/oauth/authorize")
                .tokenUri("https://github.com/login/oauth/access_token")
                .userInfoUri("https://api.github.com/user")
                .userNameAttributeName("login")
                .clientName("GitHub")
                .build();
    }

    private ClientRegistration googleRegistration(String clientId, String clientSecret) {
        return ClientRegistration.withRegistrationId("google")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "email", "profile")
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .tokenUri("https://oauth2.googleapis.com/token")
                .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
                .userInfoUri("https://www.googleapis.com/oauth2/v3/userinfo")
                .userNameAttributeName("sub")
                .clientName("Google")
                .build();
    }

    private boolean isSet(String value) {
        return value != null && !value.isBlank();
    }
}
