package com.medimap.controller;

import com.medimap.model.Notification;
import com.medimap.model.User;
import com.medimap.service.Views;
import com.medimap.store.DataStore;
import com.medimap.util.Js;
import com.medimap.util.Loc;
import com.medimap.web.Auth;
import com.medimap.web.CurrentUser;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** Nearby pharmacies + notifications (any logged-in user). */
@RestController
public class PharmacyPublicController {
    private final DataStore store;
    private final Views views;

    public PharmacyPublicController(DataStore store, Views views) {
        this.store = store;
        this.views = views;
    }

    @Auth
    @GetMapping("/api/pharmacies/nearby")
    public Map<String, Object> nearby(@RequestParam(required = false) String lat,
                                      @RequestParam(required = false) String lng,
                                      @RequestParam(required = false) String radius) {
        Loc loc = Loc.parse(lat, lng);
        double r = Js.number(radius);
        double rad = Math.min(50, (Double.isNaN(r) || r == 0) ? 5 : r);
        List<Map<String, Object>> list = new ArrayList<>(store.db().pharmacies.stream()
                .filter(p -> "approved".equals(p.status))
                .map(p -> views.pharmView(p, loc))
                .filter(p -> (Double) p.get("distanceKm") <= rad).toList());
        list.sort(Comparator.comparingDouble((Map<String, Object> p) -> (Double) p.get("distanceKm")));

        Map<String, Object> origin = new LinkedHashMap<>();
        origin.put("lat", loc.lat());
        origin.put("lng", loc.lng());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("origin", origin);
        out.put("count", list.size());
        out.put("results", list);
        return out;
    }

    @Auth
    @GetMapping("/api/notifications")
    public Map<String, Object> notifications(@CurrentUser User user) {
        List<Notification> items = store.db().notifications.stream().filter(n -> n.userId == user.id)
                .sorted((a, b) -> b.createdAt.compareTo(a.createdAt)).limit(50).toList();
        return Map.of("items", items);
    }

    @Auth
    @PostMapping("/api/notifications/read")
    public Map<String, Object> markRead(@CurrentUser User user) {
        store.db().notifications.stream().filter(n -> n.userId == user.id).forEach(n -> n.read = true);
        store.save();
        return Map.of("ok", true);
    }
}
