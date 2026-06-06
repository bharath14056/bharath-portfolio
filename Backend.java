// ============================================================
// ENTITY LAYER
// ============================================================
// ContactMessage.java
package com.bharath.portfolio.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "contact_messages")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ContactMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() { this.createdAt = LocalDateTime.now(); }
}


// ============================================================
// DTO LAYER
// ============================================================
// ContactRequest.java
package com.bharath.portfolio.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ContactRequest {
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Subject is required")
    @Size(min = 3, max = 200)
    private String subject;

    @NotBlank(message = "Message is required")
    @Size(min = 10, max = 5000)
    private String message;
}

// ContactResponse.java
package com.bharath.portfolio.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ContactResponse {
    private Long id;
    private String name;
    private String email;
    private String subject;
    private String message;
    private LocalDateTime createdAt;
}

// AdminLoginRequest.java
package com.bharath.portfolio.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AdminLoginRequest {
    private String username;
    private String password;
}


// ============================================================
// REPOSITORY LAYER
// ============================================================
// ContactRepository.java
package com.bharath.portfolio.repository;

import com.bharath.portfolio.entity.ContactMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ContactRepository extends JpaRepository<ContactMessage, Long> {
    List<ContactMessage> findAllByOrderByCreatedAtDesc();

    @Query("SELECT c FROM ContactMessage c WHERE " +
           "LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.subject) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<ContactMessage> search(String q);
}


// ============================================================
// SERVICE LAYER
// ============================================================
// ContactService.java
package com.bharath.portfolio.service;

import com.bharath.portfolio.dto.*;
import com.bharath.portfolio.entity.ContactMessage;
import com.bharath.portfolio.repository.ContactRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContactService {
    private final ContactRepository repo;

    public ContactResponse save(ContactRequest req) {
        ContactMessage msg = ContactMessage.builder()
            .name(req.getName())
            .email(req.getEmail())
            .subject(req.getSubject())
            .message(req.getMessage())
            .build();
        return toResponse(repo.save(msg));
    }

    public List<ContactResponse> getAll() {
        return repo.findAllByOrderByCreatedAtDesc().stream()
            .map(this::toResponse).collect(Collectors.toList());
    }

    public List<ContactResponse> search(String q) {
        return repo.search(q).stream()
            .map(this::toResponse).collect(Collectors.toList());
    }

    public ContactResponse getById(Long id) {
        return toResponse(repo.findById(id).orElseThrow(() ->
            new RuntimeException("Message not found: " + id)));
    }

    public void delete(Long id) {
        if (!repo.existsById(id)) throw new RuntimeException("Message not found: " + id);
        repo.deleteById(id);
    }

    public long count() { return repo.count(); }

    private ContactResponse toResponse(ContactMessage m) {
        return ContactResponse.builder()
            .id(m.getId()).name(m.getName()).email(m.getEmail())
            .subject(m.getSubject()).message(m.getMessage())
            .createdAt(m.getCreatedAt()).build();
    }
}


// ============================================================
// SECURITY LAYER
// ============================================================
// JwtUtil.java
package com.bharath.portfolio.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {
    @Value("${jwt.secret}") private String secret;
    @Value("${jwt.expiration:86400000}") private long expiration;

    private Key key() { return Keys.hmacShaKeyFor(secret.getBytes()); }

    public String generate(String username) {
        return Jwts.builder()
            .setSubject(username)
            .setIssuedAt(new Date())
            .setExpiration(new Date(System.currentTimeMillis() + expiration))
            .signWith(key(), SignatureAlgorithm.HS256)
            .compact();
    }

    public String extractUsername(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build()
            .parseClaimsJws(token).getBody().getSubject();
    }

    public boolean isValid(String token) {
        try { Jwts.parserBuilder().setSigningKey(key()).build().parseClaimsJws(token); return true; }
        catch (Exception e) { return false; }
    }
}

// JwtFilter.java
package com.bharath.portfolio.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Collections;

@Component @RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                                    FilterChain chain) throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtUtil.isValid(token)) {
                String username = jwtUtil.extractUsername(token);
                var auth = new UsernamePasswordAuthenticationToken(
                    new User(username, "", Collections.emptyList()), null, Collections.emptyList());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(req, res);
    }
}

// SecurityConfig.java
package com.bharath.portfolio.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import java.util.List;

@Configuration @EnableWebSecurity @RequiredArgsConstructor
public class SecurityConfig {
    private final JwtFilter jwtFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(c -> c.disable())
            .cors(c -> c.configurationSource(corsSource()))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/contact", "/api/admin/login").permitAll()
                .requestMatchers("/api/admin/**", "/api/contact/**").authenticated()
                .anyRequest().permitAll())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public CorsConfigurationSource corsSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOriginPatterns(List.of("*"));
        cfg.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        cfg.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", cfg);
        return src;
    }
}


// ============================================================
// CONTROLLER LAYER
// ============================================================
// ContactController.java
package com.bharath.portfolio.controller;

import com.bharath.portfolio.dto.*;
import com.bharath.portfolio.service.ContactService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContactController {
    private final ContactService service;

    @PostMapping("/contact")
    public ResponseEntity<?> submit(@Valid @RequestBody ContactRequest req) {
        ContactResponse saved = service.save(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "success", true,
            "message", "Message received! Bharath will get back to you within 24 hours.",
            "id", saved.getId()
        ));
    }
}

// AdminController.java
package com.bharath.portfolio.controller;

import com.bharath.portfolio.dto.*;
import com.bharath.portfolio.security.JwtUtil;
import com.bharath.portfolio.service.ContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdminController {
    private final ContactService service;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder encoder;

    // Hardcoded admin for demo — use DB in production
    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASS_HASH = "$2a$12$demoHashReplaceInProduction";

    @PostMapping("/admin/login")
    public ResponseEntity<?> login(@RequestBody AdminLoginRequest req) {
        if (ADMIN_USER.equals(req.getUsername()) &&
            encoder.matches(req.getPassword(), ADMIN_PASS_HASH)) {
            return ResponseEntity.ok(Map.of("token", jwtUtil.generate(req.getUsername())));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","Invalid credentials"));
    }

    @GetMapping("/contact")
    public ResponseEntity<List<ContactResponse>> getAll(
            @RequestParam(required = false) String search) {
        List<ContactResponse> list = (search != null && !search.isBlank())
            ? service.search(search) : service.getAll();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/contact/{id}")
    public ResponseEntity<ContactResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @DeleteMapping("/contact/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Deleted"));
    }

    @GetMapping("/contact/stats")
    public ResponseEntity<?> stats() {
        return ResponseEntity.ok(Map.of("totalMessages", service.count()));
    }
}


// ============================================================
// EXCEPTION HANDLING
// ============================================================
// GlobalExceptionHandler.java
package com.bharath.portfolio.exception;

import org.springframework.http.*;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage));
        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<?> handleRuntime(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneral(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(Map.of("error", "An unexpected error occurred"));
    }
}
