package com.dc.tracker.model;

import com.dc.tracker.security.Role;

/** One login. Stored in data/users.json (never in the Excel workbook, so password hashes stay out of it). */
public record AppUser(String username, String name, Role role, String passwordHash, boolean active) {
}
