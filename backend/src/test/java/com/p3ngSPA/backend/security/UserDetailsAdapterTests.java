package com.p3ngSPA.backend.security;

import com.p3ngSPA.backend.models.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserDetailsAdapterTests {
    @Test
    void adaptsUserCredentialsAndRole() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole(User.Role.ROLE_ADMIN);

        UserDetailsAdapter adapter = new UserDetailsAdapter(user);

        assertEquals("user@example.com", adapter.getUsername());
        assertEquals("encoded-password", adapter.getPassword());
        assertEquals(
                SimpleGrantedAuthority.class,
                adapter.getAuthorities().iterator().next().getClass()
        );
        assertTrue(adapter.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN")
        ));
        assertTrue(adapter.isAccountNonExpired());
        assertTrue(adapter.isAccountNonLocked());
        assertTrue(adapter.isCredentialsNonExpired());
        assertTrue(adapter.isEnabled());
    }
}
