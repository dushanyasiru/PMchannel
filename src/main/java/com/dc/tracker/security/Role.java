package com.dc.tracker.security;

/** SUPER_USER manages users and can edit everything; NORMAL can edit only their own projects. */
public enum Role {
    SUPER_USER,
    NORMAL
}
