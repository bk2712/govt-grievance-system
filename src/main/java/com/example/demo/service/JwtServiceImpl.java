package com.example.demo.service;

import com.example.demo.entity.Users;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@Service
public class JwtServiceImpl {
//    To-Do:: Make this configurable
    private final String SECRET_KEY= "c82edea70473ebde4f4d05ff231c226e0b119e79d2f6623e2aa692acaa785de0";

    private Set<String> blacklistedTokens = ConcurrentHashMap.newKeySet();

    private static final Logger LOG = LoggerFactory.getLogger(JwtServiceImpl.class);

    public String generateToken(Users users){

        String name= users.getFirstname() + " "+ users.getLastname();
        String token= Jwts
                .builder()
                .claim("role", users.getRole())
                .claim("name", name)
                .claim("userId", users.getId().toString())
                .subject(users.getEmail())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + 60 * 60 * 1000))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();

        return token;
    }
    private SecretKey getSignInKey(){
        byte[] keyBytes= Decoders.BASE64URL.decode(SECRET_KEY);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public Claims extractAllClaims(String token){
        return Jwts
                .parser()
                .verifyWith(getSignInKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public <T> T extractParticularClaim(String token, Function<Claims, T> resolver){
        Claims claim= extractAllClaims(token);
        return resolver.apply(claim);
    }

    public boolean isValid(String token, UserDetails user) {
        String email = String.valueOf(extractParticularClaim(token, Claims::getSubject));
        boolean usernameMatches = email.equals(user.getUsername());
        LOG.info("Username: {}, email: {}", user.getUsername(), email);
        return usernameMatches && !tokenExpired(token);
    }

    public Boolean tokenExpired(String token){
        LOG.info("Expiry time: {}", extractParticularClaim(token, Claims::getExpiration).before(new Date()));
        return extractParticularClaim(token, Claims::getExpiration).before(new Date());
    }

    public void logoutUser(String token) {
        blacklistedTokens.add(token);
    }

    public boolean isTokenBlacklisted(String token) {
        return blacklistedTokens.contains(token);
    }
}
