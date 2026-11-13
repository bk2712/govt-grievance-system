package com.example.demo.config;

import com.example.demo.config.properties.FrontendProperties;
import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.Role;
import com.example.demo.service.JwtServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.net.URI;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

/**
 * On successful OAuth2 login, mint a JWT and set it as a short-lived cookie, then
 * redirect to a frontend callback page where JS can exchange cookie → in-memory state.
 * This replaces the previous insecure approach of appending the token to the redirect URL
 * (which leaked tokens into browser history, referer headers, and server access logs).
 */
@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger LOG = LoggerFactory.getLogger(OAuth2SuccessHandler.class);

    // WHY: 60-second one-shot cookie — long enough for the client to redeem, short enough that a
    // leaked cookie is near-useless. The real session cookie / Authorization header replaces it immediately.
    private static final int OAUTH_HANDOFF_COOKIE_MAX_AGE_SECONDS = 60;
    private static final String HANDOFF_COOKIE_NAME = "oauth_handoff";

    private final UserRegLoginRepo userRepo;
    private final JwtServiceImpl jwtService;
    private final OAuth2AuthorizedClientService oAuth2AuthorizedClientService;
    private final FrontendProperties frontendProps;

    public OAuth2SuccessHandler(UserRegLoginRepo userRepo,
                                JwtServiceImpl jwtService,
                                OAuth2AuthorizedClientService oAuth2AuthorizedClientService,
                                FrontendProperties frontendProps) {
        this.userRepo = userRepo;
        this.jwtService = jwtService;
        this.oAuth2AuthorizedClientService = oAuth2AuthorizedClientService;
        this.frontendProps = frontendProps;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String registrationId = "unknown";
        if (authentication instanceof OAuth2AuthenticationToken token) {
            registrationId = token.getAuthorizedClientRegistrationId();
        }
        LOG.info("OAuth2 success via provider={}", registrationId);

        Users dbUser = switch (registrationId) {
            case "google" -> onGoogleLogin(oauthUser);
            case "github" -> onGithubLogin((OAuth2AuthenticationToken) authentication, oauthUser);
            default -> throw new IllegalStateException("Unsupported OAuth2 provider: " + registrationId);
        };

        String jwt = jwtService.generateToken(dbUser);
        writeHandoffCookie(response, jwt, request.isSecure());
        response.sendRedirect(URI.create(
                frontendProps.baseUrl() + frontendProps.oauthSuccessPath()
        ).toString());
    }

    private Users onGoogleLogin(OAuth2User oauthUser) {
        String email = str(oauthUser.getAttributes().get("email"));
        String name  = str(oauthUser.getAttributes().get("name"));
        Users dbUser = userRepo.findByEmail(email);
        if (dbUser == null) {
            dbUser = new Users();
            dbUser.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            dbUser.setEmail(email);
            dbUser.setEnabled(true);
            dbUser.setRole(Role.CITIZEN);
            String[] parts = name.split("\\s+", 2);
            dbUser.setFirstname(parts.length > 0 ? parts[0] : "");
            dbUser.setLastname(parts.length > 1 ? parts[1] : "");
            dbUser = userRepo.save(dbUser);
            LOG.info("Registered new Google user: {}", email);
        }
        return dbUser;
    }

    @SuppressWarnings("unchecked")
    private Users onGithubLogin(OAuth2AuthenticationToken auth, OAuth2User oauthUser) {
        OAuth2AuthorizedClient client = oAuth2AuthorizedClientService.loadAuthorizedClient(
                auth.getAuthorizedClientRegistrationId(), auth.getName());
        String accessToken = client.getAccessToken().getTokenValue();

        WebClient webClient = WebClient.create("https://api.github.com");
        List<Map<String, Object>> emails = webClient.get()
                .uri("/user/emails")
                .headers(h -> {
                    h.setBearerAuth(accessToken);
                    h.set("Accept", "application/vnd.github+json");
                })
                .retrieve()
                .bodyToMono(List.class)
                .block();

        String githubEmail = (emails == null) ? null : emails.stream()
                .filter(e -> Boolean.TRUE.equals(e.get("primary")) && Boolean.TRUE.equals(e.get("verified")))
                .map(e -> e.get("email").toString())
                .findFirst()
                .orElse(null);

        String login    = str(oauthUser.getAttribute("login"));
        String fullName = str(oauthUser.getAttribute("name"));
        String resolvedEmail = (githubEmail != null) ? githubEmail : login + "@github.local";

        Users dbUser = userRepo.findByEmail(resolvedEmail);
        if (dbUser == null) {
            dbUser = new Users();
            dbUser.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            dbUser.setEnabled(true);
            dbUser.setRole(Role.CITIZEN);
            dbUser.setEmail(resolvedEmail);
            if (fullName != null && fullName.contains(" ")) {
                String[] parts = fullName.split("\\s+", 2);
                dbUser.setFirstname(parts[0]);
                dbUser.setLastname(parts[1]);
            } else {
                dbUser.setFirstname(login);
                dbUser.setLastname("");
            }
            dbUser = userRepo.save(dbUser);
            LOG.info("Registered new GitHub user: {}", resolvedEmail);
        }
        return dbUser;
    }

    private void writeHandoffCookie(HttpServletResponse response, String jwt, boolean secure) {
        Cookie cookie = new Cookie(HANDOFF_COOKIE_NAME, jwt);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        cookie.setPath("/");
        cookie.setMaxAge(OAUTH_HANDOFF_COOKIE_MAX_AGE_SECONDS);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }

    private static String str(Object o) { return o == null ? "" : o.toString(); }
}
