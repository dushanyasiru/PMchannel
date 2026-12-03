package com.dc.tracker.security;

/**
 * The logged-in user, rebuilt on every request from the token plus the current user list.
 * Injected into controllers with @AuthenticationPrincipal.
 */
public record AuthUser(String username, Role role) {

    public boolean isSuper() {
        return role == Role.SUPER_USER;
    }
}
