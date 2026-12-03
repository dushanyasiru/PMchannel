package com.dc.tracker.store;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.dc.tracker.model.AppUser;
import com.dc.tracker.security.Role;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;

/**
 * The logins. Kept in a small JSON file next to the workbook. On first start a single super user
 * ("admin") is created from application.properties so someone can sign in and add the PMs.
 */
@Component
public class UserStore {

    private static final Logger log = LoggerFactory.getLogger(UserStore.class);
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{3,30}");
    private static final int MIN_PASSWORD = 6;

    private final ObjectMapper mapper = new ObjectMapper();
    private final Path file;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private List<AppUser> users = List.of();

    public UserStore(@Value("${app.users-file}") String usersFile, PasswordEncoder encoder,
                     @Value("${app.users.admin.password}") String adminPassword) {
        this.file = Path.of(usersFile).toAbsolutePath().normalize();
        this.encoder = encoder;
        this.adminPassword = adminPassword;
    }

    @PostConstruct
    synchronized void init() throws IOException {
        Files.createDirectories(file.getParent());
        if (Files.notExists(file)) {
            users = List.of(new AppUser("admin", "Administrator", Role.SUPER_USER, encoder.encode(adminPassword), true));
            save();
            log.info("Created {} with the first super user 'admin'", file);
        } else {
            users = List.copyOf(mapper.readValue(file.toFile(), new TypeReference<List<AppUser>>() { }));
        }
    }

    public synchronized List<AppUser> all() {
        return users;
    }

    public synchronized Optional<AppUser> find(String username) {
        if (username == null) return Optional.empty();
        String u = username.trim().toLowerCase();
        return users.stream().filter(x -> x.username().equals(u)).findFirst();
    }

    /** The user if the password is right and the login is active. */
    public synchronized Optional<AppUser> authenticate(String username, String password) {
        return find(username).filter(u -> u.active() && encoder.matches(password, u.passwordHash()));
    }

    public synchronized AppUser create(String username, String name, Role role, String password) {
        String u = username == null ? "" : username.trim().toLowerCase();
        if (!USERNAME.matcher(u).matches()) {
            throw new SystemException(400, "Username must be 3-30 characters: letters, numbers, dot, dash or underscore");
        }
        if (name == null || name.isBlank()) throw new SystemException(400, "Enter the PM's name");
        if (role == null) throw new SystemException(400, "Choose an access level");
        checkPassword(password);
        if (find(u).isPresent()) throw new SystemException(409, "Username \"" + u + "\" is already taken");
        AppUser created = new AppUser(u, name.trim(), role, encoder.encode(password), true);
        List<AppUser> list = new ArrayList<>(users);
        list.add(created);
        users = List.copyOf(list);
        save();
        return created;
    }

    /** Change name, access level and/or active flag. The last active super user cannot be removed. */
    public synchronized AppUser update(String username, String name, Role role, Boolean active) {
        AppUser old = find(username).orElseThrow(() -> new SystemException(404, "User not found"));
        AppUser next = new AppUser(old.username(),
                name == null || name.isBlank() ? old.name() : name.trim(),
                role == null ? old.role() : role,
                old.passwordHash(),
                active == null ? old.active() : active);
        replace(old, next);
        return next;
    }

    public synchronized void setPassword(String username, String password) {
        checkPassword(password);
        AppUser old = find(username).orElseThrow(() -> new SystemException(404, "User not found"));
        replace(old, new AppUser(old.username(), old.name(), old.role(), encoder.encode(password), old.active()));
    }

    public synchronized void delete(String username) {
        AppUser old = find(username).orElseThrow(() -> new SystemException(404, "User not found"));
        List<AppUser> list = new ArrayList<>(users);
        list.remove(old);
        requireSuperUser(list);
        users = List.copyOf(list);
        save();
    }

    private void replace(AppUser old, AppUser next) {
        List<AppUser> list = new ArrayList<>(users);
        list.set(list.indexOf(old), next);
        requireSuperUser(list);
        users = List.copyOf(list);
        save();
    }

    private static void requireSuperUser(List<AppUser> list) {
        if (list.stream().noneMatch(u -> u.active() && u.role() == Role.SUPER_USER)) {
            throw new SystemException(400, "There must always be at least one active super user");
        }
    }

    private static void checkPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new SystemException(400, "Password must be at least " + MIN_PASSWORD + " characters");
        }
    }

    private void save() {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), users);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }
}
