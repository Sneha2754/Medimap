package com.medimap.controller;

import com.medimap.model.User;
import com.medimap.service.Views;
import com.medimap.store.DataStore;
import com.medimap.util.Loc;
import com.medimap.web.Auth;
import com.medimap.web.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class UserController {
    private final DataStore store;

    public UserController(DataStore store) { this.store = store; }

    @Auth
    @GetMapping("/api/user/stats")
    public Map<String, Object> stats(@CurrentUser User user,
                                     @RequestParam(required = false) String lat,
                                     @RequestParam(required = false) String lng) {
        var db = store.db();
        Loc loc = Loc.parse(lat, lng);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("searches", user.searches);
        m.put("nearby", db.pharmacies.stream()
                .filter(p -> "approved".equals(p.status) && Views.haversineKm(loc, p.lat, p.lng) <= 5).count());
        m.put("unread", db.notifications.stream().filter(n -> n.userId == user.id && !n.read).count());
        m.put("saved", db.saved.stream().filter(s -> s.userId == user.id).count());
        return m;
    }
}
