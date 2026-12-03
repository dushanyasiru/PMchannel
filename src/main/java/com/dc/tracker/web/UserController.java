package com.dc.tracker.web;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.dc.tracker.model.AppUser;
import com.dc.tracker.security.AuthUser;
import com.dc.tracker.security.Role;
import com.dc.tracker.store.SystemException;
import com.dc.tracker.store.UserStore;
import com.dc.tracker.store.WorkbookStore;
import com.dc.tracker.web.dto.UserRequest;

/** User management is super-user only (see SecurityConfig); the directory is open to every login. */
@RestController
public class UserController {

    /** What the screens see of a user: never the password hash. */
    public record UserView(String username, String name, Role role, boolean active) {
        static UserView of(AppUser u) {
            return new UserView(u.username(), u.name(), u.role(), u.active());
        }
    }

    private final UserStore users;
    private final WorkbookStore store;

    public UserController(UserStore users, WorkbookStore store) {
        this.users = users;
        this.store = store;
    }

    /** Names for showing the owner on projects; any logged-in user. */
    @GetMapping("/api/directory")
    public List<Map<String, String>> directory() {
        return users.all().stream().map(u -> Map.of("username", u.username(), "name", u.name())).toList();
    }

    @GetMapping("/api/users")
    public List<UserView> list() {
        return users.all().stream().map(UserView::of).toList();
    }

    @PostMapping("/api/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@RequestBody UserRequest req) {
        return UserView.of(users.create(req.username(), req.name(), req.role(), req.password()));
    }

    @PutMapping("/api/users/{username}")
    public UserView update(@PathVariable String username, @RequestBody UserRequest req,
                           @AuthenticationPrincipal AuthUser me) {
        boolean self = me.username().equalsIgnoreCase(username);
        if (self && ((req.role() != null && req.role() != me.role()) || Boolean.FALSE.equals(req.active()))) {
            throw new SystemException(400, "You cannot change your own access level or disable yourself");
        }
        AppUser updated = users.update(username, req.name(), req.role(), req.active());
        if (req.password() != null && !req.password().isEmpty()) {
            users.setPassword(username, req.password());
        }
        return UserView.of(updated);
    }

    @DeleteMapping("/api/users/{username}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String username, @AuthenticationPrincipal AuthUser me) {
        if (me.username().equalsIgnoreCase(username)) {
            throw new SystemException(400, "You cannot delete your own login");
        }
        long owned = store.projects().stream().filter(p -> p.owner().equalsIgnoreCase(username)).count();
        if (owned > 0) {
            throw new SystemException(409, username + " still owns " + owned + " project" + (owned == 1 ? "" : "s")
                    + ". Reassign them to another PM first, or just disable the login.");
        }
        users.delete(username);
    }
}
