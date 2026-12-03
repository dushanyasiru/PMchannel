package com.dc.tracker.web.dto;

import com.dc.tracker.security.Role;

/** Body of POST/PUT /api/users. Which fields matter depends on the call; the store validates them. */
public record UserRequest(String username, String name, Role role, String password, Boolean active) {
}
