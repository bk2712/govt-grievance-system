package com.example.demo.websocket;

import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.entity.Users;
import com.example.demo.service.JwtServiceImpl;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP CONNECT frames using the Bearer JWT. Any frame that follows a
 * successful CONNECT inherits the resolved Spring Security principal.
 *
 * On auth failure we THROW a MessagingException with a well-known message so Spring's
 * STOMP broker sends an ERROR frame back to the client — the client can then shut down
 * its SockJS reconnect loop instead of silently retrying forever on an expired token.
 */
@Component
public class JwtChannelInterceptor implements ChannelInterceptor {

    private static final Logger LOG = LoggerFactory.getLogger(JwtChannelInterceptor.class);

    private final JwtServiceImpl jwtService;
    private final UserRegLoginRepo userRepo;

    public JwtChannelInterceptor(JwtServiceImpl jwtService, UserRegLoginRepo userRepo) {
        this.jwtService = jwtService;
        this.userRepo = userRepo;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }
        String auth = accessor.getFirstNativeHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new MessagingException("Unauthorized: missing bearer token");
        }
        String token = auth.substring(7);
        try {
            if (jwtService.isTokenBlacklisted(token)) {
                throw new MessagingException("Unauthorized: token invalidated");
            }
            String email = jwtService.extractParticularClaim(token, Claims::getSubject);
            Users user = userRepo.findByEmail(email);
            if (user == null) {
                throw new MessagingException("Unauthorized: user not found");
            }
            if (!jwtService.isValid(token, user)) {
                throw new MessagingException("Unauthorized: invalid token");
            }
            UsernamePasswordAuthenticationToken principal = new UsernamePasswordAuthenticationToken(
                    user, null, user.getAuthorities());
            accessor.setUser(principal);
            return message;
        } catch (ExpiredJwtException ex) {
            // WHY: throw with explicit text so the client (ws.ts) matches /jwt|expired/ and
            // calls onAuthExpired → stops SockJS from reconnecting forever.
            throw new MessagingException("Unauthorized: JWT expired");
        } catch (MessagingException ex) {
            throw ex;
        } catch (Exception ex) {
            LOG.debug("WebSocket CONNECT auth failed: {}", ex.getMessage());
            throw new MessagingException("Unauthorized: " + ex.getMessage());
        }
    }
}
