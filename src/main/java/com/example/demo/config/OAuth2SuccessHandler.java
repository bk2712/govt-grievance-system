package com.example.demo.config;

import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.Role;
import com.example.demo.service.JwtServiceImpl;
import com.example.demo.service.StripePaymentServiceImpl;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;


import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    @Autowired
    UserRegLoginRepo userRepo;

    @Autowired
    JwtServiceImpl jwtService;

    @Autowired
    private OAuth2AuthorizedClientService oAuth2AuthorizedClientService;

    private static final Logger LOG = LoggerFactory.getLogger(OAuth2SuccessHandler.class);

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        LOG.info("Login Successfull via oauth");
        LOG.info(authentication.toString());

        OAuth2User oauthUser= (OAuth2User) authentication.getPrincipal();

        String registrationId= "UNKOWN";
        if(authentication instanceof OAuth2AuthenticationToken token){
            registrationId= token.getAuthorizedClientRegistrationId();
        }

        Users dbUser;
        switch (registrationId){
            case "google":
                String googleId= oauthUser.getAttributes().getOrDefault("sub","").toString();
                String email= oauthUser.getAttributes().getOrDefault("email", "").toString();
                String name= oauthUser.getAttributes().getOrDefault("name", "").toString();

                dbUser = userRepo.findByEmail(email);
                if(dbUser == null){
                    LOG.info("SHHH, Email does not exist in oauth we have to register it");
                    //build user
                    Users newUser= new Users();
                    newUser.setCreatedAt(new Timestamp(System.currentTimeMillis()));
                    newUser.setLastname(name.split(" ")[1]);
                    newUser.setFirstname(name.split(" ")[0]);
                    newUser.setEmail(email);
                    newUser.setEnabled(true);
                    newUser.setRole(Role.PUBLIC);
                    dbUser= userRepo.save(newUser);
                }else{
                    LOG.info("Yess, User already exists");
                }
                //generate token
                LOG.info("Redirect URL: {}", "http://localhost:5173/oauth2/success?token="+jwtService.generateToken(dbUser));
                response.sendRedirect("http://localhost:5173/oauth2/success?token="+jwtService.generateToken(dbUser));
                break;

            case "github":

                OAuth2AuthenticationToken oauthToken =
                        (OAuth2AuthenticationToken) authentication;

                OAuth2AuthorizedClient client =
                        oAuth2AuthorizedClientService.loadAuthorizedClient(
                                oauthToken.getAuthorizedClientRegistrationId(),
                                oauthToken.getName()
                        );

                String accessToken = client.getAccessToken().getTokenValue();

                // Fetch primary verified email from GitHub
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

                String githubEmail = emails.stream()
                        .filter(e -> Boolean.TRUE.equals(e.get("primary")) &&
                                Boolean.TRUE.equals(e.get("verified")))
                        .map(e -> e.get("email").toString())
                        .findFirst()
                        .orElse(null);

                String githubId = oauthUser.getAttribute("id").toString();
                String username = oauthUser.getAttribute("login");
                String fullName = oauthUser.getAttribute("name");

                dbUser = userRepo.findByEmail(githubEmail);

                if (dbUser == null) {
                    LOG.info("Registering new GitHub user");

                    Users newUser = new Users();
                    newUser.setCreatedAt(new Timestamp(System.currentTimeMillis()));
                    newUser.setEnabled(true);
                    newUser.setRole(Role.PUBLIC);

                    if (fullName != null && fullName.contains(" ")) {
                        newUser.setFirstname(fullName.split(" ")[0]);
                        newUser.setLastname(fullName.split(" ", 2)[1]);
                    } else {
                        newUser.setFirstname(username);
                        newUser.setLastname("");
                    }

                    // Fallback if GitHub email is still null
                    newUser.setEmail(
                            githubEmail != null
                                    ? githubEmail
                                    : username + "@github.local"
                    );

                    dbUser = userRepo.save(newUser);
                } else {
                    LOG.info("GitHub user already exists");
                }

                String token = jwtService.generateToken(dbUser);
                response.sendRedirect("http://localhost:5173/oauth2/success?token=" + token);
                break;
            default:
                new RuntimeException("Invalid Provider");

        }


        response.getWriter().write("Login is success!! hurrag");
    }
}
