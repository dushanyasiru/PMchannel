package com.dc.tracker.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.dc.tracker.model.Activity;
import com.dc.tracker.model.Project;
import com.dc.tracker.security.AuthUser;
import com.dc.tracker.store.WorkbookStore;

/** Who may change what: super users everything, normal users only what they own. */
final class Access {

    private Access() {
    }

    static void requireProjectEdit(AuthUser user, Project p) {
        if (!user.isSuper() && !user.username().equals(p.owner())) {
            throw forbidden("This project belongs to " + (p.owner().isEmpty() ? "no one yet (ask a super user)" : p.owner())
                    + ". You can only change your own projects.");
        }
    }

    /** Creator, owner of the linked project, or a super user. */
    static void requireActivityEdit(AuthUser user, Activity a, WorkbookStore store) {
        if (user.isSuper() || user.username().equals(a.createdBy())) return;
        boolean ownsLinked = store.projects().stream()
                .anyMatch(p -> p.name().equalsIgnoreCase(a.project()) && user.username().equals(p.owner()));
        if (!ownsLinked) {
            throw forbidden("This activity belongs to someone else. You can only change your own.");
        }
    }

    static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
