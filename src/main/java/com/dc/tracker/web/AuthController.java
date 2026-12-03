package com.dc.tracker.web;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.dc.tracker.model.AppUser;
import com.dc.tracker.security.AuthUser;
import com.dc.tracker.security.JwtService;
import com.dc.tracker.store.UserStore;
import com.dc.tracker.web.dto.LoginRequest;
import com.dc.tracker.web.dto.LoginResponse;
import com.dc.tracker.web.dto.PasswordRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String BAD_LOGIN = "Invalid username or password";

    private final UserStore users;
    private final JwtService jwt;

    public AuthController(UserStore users, JwtService jwt) {
        this.users = users;
        this.jwt = jwt;
    }

    /** Exchange username + password for a token. */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        AppUser user = users.authenticate(req.username(), req.password())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, BAD_LOGIN));
        AuthUser authUser = new AuthUser(user.username(), user.role());
        return new LoginResponse(jwt.generate(authUser), user.username(), user.name(), user.role().name());
    }

    /** Who am I? */
    @GetMapping("/me")
    public Map<String, String> me(@AuthenticationPrincipal AuthUser user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not logged in");
        }
        return Map.of("username", user.username(), "role", user.role().name());
    }

    /** Anyone can change their own password (they must know the current one). */
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody PasswordRequest req, @AuthenticationPrincipal AuthUser user) {
        users.authenticate(user.username(), req.currentPassword() == null ? "" : req.currentPassword())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is wrong"));
        users.setPassword(user.username(), req.newPassword());
    }
}
