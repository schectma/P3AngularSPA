package com.p3ngSPA.backend.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** The logged-in principal. Carries the database ID for ownership checks. */
public class AppUser extends User {
    private final Long id;
    private final String displayName;

    public AppUser(com.p3ngSPA.backend.models.User account) {
    super(account.getEmail(), account.getPasswordHash(),
            AuthorityUtils.createAuthorityList(account.getRole().name()));
    this.id = account.getId();
    this.displayName = account.getDisplayName();
}

    public Long getId() { return id; }
    public String getDisplayName() { return displayName; }
}
