package com.dc.tracker.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.dc.tracker.model.Activity;
import com.dc.tracker.security.AuthUser;
import com.dc.tracker.store.WorkbookStore;
import com.dc.tracker.web.dto.ActivityRequest;

import jakarta.validation.Valid;

/** Anyone logged in can read. Changes: your own activities (or ones on your projects), or all for a super user. */
@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final WorkbookStore store;

    public ActivityController(WorkbookStore store) {
        this.store = store;
    }

    @GetMapping
    public List<Activity> list() {
        return store.activities();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Activity create(@Valid @RequestBody ActivityRequest req, @AuthenticationPrincipal AuthUser user) {
        return store.saveActivity(toActivity(WorkbookStore.newId(), req, store, user.username()));
    }

    @PutMapping("/{id}")
    public Activity update(@PathVariable String id, @Valid @RequestBody ActivityRequest req,
                           @AuthenticationPrincipal AuthUser user) {
        Activity existing = store.findActivity(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found - it may have been deleted"));
        Access.requireActivityEdit(user, existing, store);
        return store.saveActivity(toActivity(id, req, store, existing.createdBy()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal AuthUser user) {
        store.findActivity(id).ifPresent(a -> Access.requireActivityEdit(user, a, store));
        if (!store.deleteActivity(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Activity not found - it may have been deleted");
        }
    }

    private static Activity toActivity(String id, ActivityRequest req, WorkbookStore store, String createdBy) {
        String system = "";
        if (!req.pmo()) {
            system = store.canonicalSystem(req.system());
            if (system == null) {
                throw ProjectController.badRequest("Choose a valid system");
            }
        }
        return new Activity(id, req.date(), system, req.title().trim(),
                req.pmo() ? "" : ProjectController.trim(req.project()), ProjectController.trim(req.notes()), createdBy, req.pmo());
    }
}
