package com.project.krikbuzz.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    public record User(long id, String email, String name, String role) {}
    public record AuthResponse(String token, User user) {}
    record UserRow(long id, String email, String name, String role, String passwordHash) {}

    private final JdbcClient jdbc;
    private final SecretKey key;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    public AuthService(JdbcClient jdbc, @Value("${JWT_SECRET}") String secret) {
        this.jdbc = jdbc;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public AuthResponse signup(String email, String password, String name) {
        if (email == null || !email.contains("@") || name == null || name.isBlank()
                || password == null || password.length() < 6
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email, name or password");
        }
        String cleanEmail = email.trim().toLowerCase();
        try {
            long id = jdbc.sql("insert into users (email, password_hash, name) values (?, ?, ?) returning id")
                    .params(cleanEmail, encoder.encode(password), name.trim())
                    .query(Long.class)
                    .single();
            return respond(new User(id, cleanEmail, name.trim(), "fan"));
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
    }

    public AuthResponse login(String email, String password) {
        if (email == null || password == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email and password required");
        }
        UserRow row = jdbc.sql("select id, email, name, role, password_hash from users where email = ?")
                .param(email.trim().toLowerCase())
                .query(UserRow.class)
                .optional()
                .filter(u -> encoder.matches(password, u.passwordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return respond(new User(row.id(), row.email(), row.name(), row.role()));
    }

    public long requireUser(String header) {
        return Long.parseLong(readToken(header).getSubject());
    }

    public void requireAdmin(String header) {
        if (!"admin".equals(readToken(header).get("role", String.class))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin only");
        }
    }

    private Claims readToken(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing token");
        }
        try {
            return Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(header.substring(7)).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }
    }

    private AuthResponse respond(User user) {
        String token = Jwts.builder()
                .subject(String.valueOf(user.id()))
                .claim("role", user.role())
                .expiration(Date.from(Instant.now().plus(7, ChronoUnit.DAYS)))
                .signWith(key)
                .compact();
        return new AuthResponse(token, user);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void createAdmin() {
        if (adminEmail.isBlank() || adminPassword.isBlank()) return;
        jdbc.sql("""
                insert into users (email, password_hash, name, role) values (?, ?, 'Admin', 'admin')
                on conflict (email) do update set role = 'admin', password_hash = excluded.password_hash
                """)
                .params(adminEmail.trim().toLowerCase(), encoder.encode(adminPassword))
                .update();
    }
}