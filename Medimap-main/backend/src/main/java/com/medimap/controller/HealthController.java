package com.medimap.controller;

import com.medimap.store.DataStore;
import com.medimap.util.Time;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {
    private final DataStore store;

    public HealthController(DataStore store) { this.store = store; }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "ok");
        m.put("time", Time.nowIso());
        m.put("users", store.db().users.size());
        return m;
    }
}
