package com.p3ngSPA.backend.services;

import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import com.p3ngSPA.backend.repository.UserRepository;
import com.p3ngSPA.backend.security.UserDetailsAdapter;

@Service
public class AppUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public AppUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .map(UserDetailsAdapter::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }
}
