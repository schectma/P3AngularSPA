package com.p3ngSPA.backend.controllers;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.dto.UpdateUserRequest;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.UserRepository;
import com.p3ngSPA.backend.security.UserDetailsAdapter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
public class AuthController {
    
    record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    record RegisterRequest(@NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(max = 50) String displayname,
                           @NotBlank @Size(min = 8, max = 72) String password) {}
    record UserResponse(Long id, String email, String displayname, String role) {}

    private final AuthenticationManager authManager;
    private final SessionAuthenticationStrategy sessionStrategy;
    private final SecurityContextRepository contextRepo;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(AuthenticationManager authManager,
                          SessionAuthenticationStrategy sessionStrategy,
                          SecurityContextRepository contextRepo,
                          UserRepository users, PasswordEncoder encoder) {
        this.authManager = authManager;
        this.sessionStrategy = sessionStrategy;
        this.contextRepo = contextRepo;
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping("/login")
    ResponseEntity<Map<String, UserResponse>> login(@Valid @RequestBody LoginRequest body,
            HttpServletRequest req, HttpServletResponse res) {
        return ResponseEntity.ok(Map.of("user", signIn(body.email(), body.password(), req, res)));
    }

    @PostMapping("/register")
    ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest body,
            HttpServletRequest req, HttpServletResponse res) {
        String email = body.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = new User();
        user.setEmail(email);
        user.setDisplayName(body.displayname());
        user.setPasswordHash(encoder.encode(body.password()));
        users.save(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(signIn(email, body.password(), req, res));
    }

    @GetMapping("/user")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal UserDetailsAdapter user) {
        String role = user.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())) ? "admin" : "user";

        UserResponse response = new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                role
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id) {

        UserResponse response = users.findById(id).map(user -> new UserResponse(
                        user.getId(),
                        user.getEmail(),
                        user.getDisplayName(),
                        "user"
                ))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        return ResponseEntity.ok(response);
    }

    @GetMapping("/register/email-available")
    public ResponseEntity<Map<String, Boolean>> emailAvailable(
            @RequestParam String email) {

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        return ResponseEntity.ok(
                Map.of("available", !users.existsByEmail(normalized))
        );
    }

    @PatchMapping("/user")
    public ResponseEntity<UserResponse> updateUser(
            @AuthenticationPrincipal UserDetailsAdapter authenticatedUser,
            @Valid @RequestBody UpdateUserRequest request) {

        User user = users.findById(authenticatedUser.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        // Verify the current password before making any changes.
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Incorrect current password");
        }

        // Normalize and validate the requested email.
        String email = request.email() == null
                ? null
                : request.email().trim().toLowerCase(Locale.ROOT);

        // Check email availability before modifying the user.
        if (email != null && !email.isBlank()
                && !email.equalsIgnoreCase(user.getEmail())
                && users.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already registered");
        }

        // Apply requested changes.
        if (request.displayname() != null && !request.displayname().isBlank()) {
            user.setDisplayName(request.displayname().trim());
        }

        if (email != null && !email.isBlank()) {
            user.setEmail(email);
        }

        if (request.newPassword() != null) {
            user.setPasswordHash(encoder.encode(request.newPassword()));
        }

        User updatedUser = users.save(user);

        String role = authenticatedUser.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))
                ? "admin" : "user";

        return ResponseEntity.ok(new UserResponse(
                updatedUser.getId(),
                updatedUser.getEmail(),
                updatedUser.getDisplayName(),
                role
        ));
    }


    private UserResponse signIn(String email, String password, HttpServletRequest req, HttpServletResponse res) {
        Authentication auth = authManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        sessionStrategy.onAuthentication(auth, req, res);
        CsrfToken csrf = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
        csrf.getToken();

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contextRepo.saveContext(context, req, res);

        UserDetailsAdapter user = (UserDetailsAdapter) auth.getPrincipal();
        String role = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())) ? "admin" : "user";
        return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName(), role);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Map<String, Object>> badCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error",
                Map.of("code", "bad_credentials", "message", "Wrong email or password")));
    }






}
