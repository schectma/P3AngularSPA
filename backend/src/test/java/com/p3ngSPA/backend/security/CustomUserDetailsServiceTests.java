package com.p3ngSPA.backend.security;

import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomUserDetailsServiceTests {
    private final UserRepository userRepository = mock(UserRepository.class);
    private final CustomUserDetailsService userDetailsService =
            new CustomUserDetailsService(userRepository);

    @Test
    void loadsUserByEmail() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole(User.Role.ROLE_USER);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        UserDetails userDetails = userDetailsService.loadUserByUsername("user@example.com");

        assertEquals("user@example.com", userDetails.getUsername());
        assertEquals("encoded-password", userDetails.getPassword());
        assertTrue(
                userDetails.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void throwsWhenEmailIsNotFound() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("missing@example.com")
        );
    }
}
