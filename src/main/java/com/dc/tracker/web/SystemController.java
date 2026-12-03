package com.dc.tracker.web;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.dc.tracker.store.WorkbookStore;

/** Add/remove systems. Reads go through /api/meta; changes are super-user only (see SecurityConfig). */
@RestController
@RequestMapping("/api/systems")
public class SystemController {

    private final WorkbookStore store;

    public SystemController(WorkbookStore store) {
        this.store = store;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<String> add(@RequestBody Map<String, String> body) {
        store.addSystem(body.get("name"));
        return store.systems();
    }

    @DeleteMapping
    public List<String> remove(@RequestParam("name") String name) {
        store.removeSystem(name);
        return store.systems();
    }
}
