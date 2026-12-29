package com.p3ngSPA.backend.controllers;

import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.UserRepository;
import com.p3ngSPA.backend.security.CustomUserDetailsService;
import com.p3ngSPA.backend.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, CustomUserDetailsService.class})
class AuthControllerTests {

    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean UserRepository users;
    @MockitoSpyBean SessionAuthenticationStrategy sessionStrategy;

    private User existingUser() {
        User user = new User();
        user.setId(1L);
        user.setEmail("ann@example.com");
        user.setDisplayName("Ann");
        user.setPasswordHash(encoder.encode("password123"));
        when(users.findByEmail("ann@example.com")).thenReturn(Optional.of(user));
        return user;
    }

    private MockHttpServletRequestBuilder json(String path, String body) {
        return post(path).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder login(String email, String password) {
        return json("/login", """
                {"email":"%s","password":"%s"}""".formatted(email, password));
    }

    @Test
    void registerCreatesUserWithHashedPassword() throws Exception {
        when(users.save(any(User.class))).thenAnswer(call -> {
            User saved = call.getArgument(0);
            saved.setId(1L);
            when(users.findByEmail(saved.getEmail())).thenReturn(Optional.of(saved));
            return saved;
        });

        mvc.perform(json("/register", """
                {"email":"Ann@Example.com","displayname":"Ann","password":"password123"}"""))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.email").value("ann@example.com"))
           .andExpect(jsonPath("$.role").value("user"))
           .andExpect(jsonPath("$.passwordHash").doesNotExist());

        verify(users).save(argThat(u -> encoder.matches("password123", u.getPasswordHash())));
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        when(users.existsByEmail("ann@example.com")).thenReturn(true);

        mvc.perform(json("/register", """
                {"email":"ann@example.com","displayname":"Ann","password":"password123"}"""))
           .andExpect(status().isConflict());

        verify(users, never()).save(any());
    }

    @Test
    void registerRejectsShortPassword() throws Exception {
        mvc.perform(json("/register", """
                {"email":"ann@example.com","displayname":"Ann","password":"short"}"""))
           .andExpect(status().isBadRequest());

        verify(users, never()).save(any());
    }

    @Test
    void loginAppliesSessionProtectionAndSavesSession() throws Exception {
        existingUser();
        MockHttpSession session = new MockHttpSession();

        mvc.perform(login("ann@example.com", "password123").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.displayname").value("Ann"));

        verify(sessionStrategy).onAuthentication(any(), any(), any());
        assertNotNull(session.getAttribute("SPRING_SECURITY_CONTEXT"));
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        existingUser();

        mvc.perform(login("ann@example.com", "wrongpassword"))
           .andExpect(status().isUnauthorized())
           .andExpect(jsonPath("$.error.code").value("bad_credentials"));
    }

    @Test
    void loginRejectsUnknownEmail() throws Exception {
        mvc.perform(login("nobody@example.com", "password123"))
           .andExpect(status().isUnauthorized())
           .andExpect(jsonPath("$.error.code").value("bad_credentials"));
    }

    @Test
    void sessionFromLoginWorksOnNextRequest() throws Exception {
        existingUser();
        MockHttpSession session = new MockHttpSession();
        mvc.perform(login("ann@example.com", "password123").session(session));

        mvc.perform(get("/user").session(session))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.email").value("ann@example.com"));
    }

    @Test
    void reportsWhetherEmailIsAvailable() throws Exception {
        when(users.existsByEmail("ann@example.com")).thenReturn(true);

        mvc.perform(get("/register/email-available").param("email", "ANN@example.com"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.available").value(false));
    }
}