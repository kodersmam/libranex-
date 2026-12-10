package com.example.jwt.model;

import org.springframework.security.core.GrantedAuthority;

public enum Role {
    USER("ROLE_USER"),
    ADMIN("ROLE_ADMIN"),
    SUPER_USER("ROLE_SUPER_USER");

    private final String authority;

    Role(String authority) {
        this.authority = authority;
    }

    public String getAuthority() {
        return authority;
    }

    public GrantedAuthority asGrantedAuthority() {
        return () -> authority;
    }
}
