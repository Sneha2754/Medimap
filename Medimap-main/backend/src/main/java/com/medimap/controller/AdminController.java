package com.medimap.controller;

import com.medimap.model.*;
import com.medimap.service.Views;
import com.medimap.store.DataStore;
import com.medimap.util.Js;
import com.medimap.util.Time;
import com.medimap.web.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private static final List<String> PHARMACY_STATUSES = List.of("approved", "pending", "rejected");

    private final DataStore store;
    private final Views views;

    public AdminController(DataStore store, Views views) {
        this.store = store;
        this.views = views;
    }

    private static int idOf(String raw) {
        double d = Js.number(raw);
        return Js.isInteger(d) ? (int) d : -1;
    }

    @Auth(roles = "admin")
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        var db = store.db();
        Set<Integer> approved = db.pharmacies.stream().filter(p -> "approved".equals(p.status)).map(p -> p.id).collect(Collectors.toSet());
        List<InventoryItem> inv = db.inventory.stream().filter(i -> approved.contains(i.pharmacyId)).toList();

        List<Map<String, Object>> growth = new ArrayList<>();
        ZoneId zone = ZoneId.systemDefault();
        ZonedDateTime first = ZonedDateTime.now(zone).toLocalDate().withDayOfMonth(1).atStartOfDay(zone);
        for (int i = 4; i >= 0; i--) {
            ZonedDateTime m = first.minusMonths(i);
            Instant end = m.plusMonths(1).toInstant();
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("label", m.getMonth().getDisplayName(TextStyle.SHORT, Locale.US));
            g.put("users", db.users.stream().filter(u -> Time.parse(u.createdAt).isBefore(end)).count());
            growth.add(g);
        }

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("users", db.users.size());
        totals.put("pharmacies", approved.size());
        totals.put("medicines", db.medicines.size());
        totals.put("pending", db.pharmacies.stream().filter(p -> "pending".equals(p.status)).count());

        Map<String, Object> availability = new LinkedHashMap<>();
        availability.put("ok", inv.stream().filter(i -> i.stock > 30).count());
        availability.put("low", inv.stream().filter(i -> i.stock > 0 && i.stock <= 30).count());
        availability.put("out", inv.stream().filter(i -> i.stock == 0).count());
        availability.put("total", inv.size());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totals", totals);
        out.put("growth", growth);
        out.put("availability", availability);
        out.put("topSearched", db.users.stream().mapToInt(u -> u.searches).sum());
        return out;
    }

    @Auth(roles = "admin")
    @GetMapping("/users")
    public Map<String, Object> users() {
        List<Map<String, Object>> items = store.db().users.stream()
                .sorted((a, b) -> b.createdAt.compareTo(a.createdAt)).limit(200)
                .map(u -> {
                    Map<String, Object> m = views.publicUser(u);
                    m.put("active", u.active);
                    m.put("searches", u.searches);
                    return m;
                }).toList();
        return Map.of("items", items);
    }

    @Auth(roles = "admin")
    @PutMapping("/users/{id}")
    public Map<String, Object> updateUser(@CurrentUser User admin, @PathVariable String id, JsonBody body) {
        int uid = idOf(id);
        User u = store.db().users.stream().filter(x -> x.id == uid).findFirst().orElseThrow(() -> HttpError.notFound("User not found"));
        if (u.id == admin.id) throw HttpError.bad("You cannot disable your own account");
        u.active = body.truthy("active");
        store.save();
        return Map.of("ok", true);
    }

    @Auth(roles = "admin")
    @GetMapping("/pharmacies")
    public Map<String, Object> pharmacies() {
        var db = store.db();
        List<Map<String, Object>> items = db.pharmacies.stream()
                .sorted(Comparator.<Pharmacy>comparingInt(p -> "pending".equals(p.status) ? -1 : 1).thenComparingInt(p -> p.id))
                .map(p -> {
                    Map<String, Object> m = views.pharmView(p, null);
                    m.put("owner", db.users.stream().filter(u -> p.ownerId != null && u.id == p.ownerId).map(u -> u.name).findFirst().orElse("—"));
                    m.put("medicines", db.inventory.stream().filter(i -> i.pharmacyId == p.id).count());
                    m.put("createdAt", p.createdAt);
                    return m;
                }).toList();
        return Map.of("items", items);
    }

    @Auth(roles = "admin")
    @PutMapping("/pharmacies/{id}")
    public Map<String, Object> updatePharmacy(@PathVariable String id, JsonBody body) {
        Pharmacy p = views.pharmacy(idOf(id)).orElseThrow(() -> HttpError.notFound("Pharmacy not found"));
        String status = body.strictString("status");
        if (status == null || !PHARMACY_STATUSES.contains(status)) throw HttpError.bad("Invalid status");
        p.status = status;
        if (p.ownerId != null) {
            views.notify(p.ownerId, "approved".equals(status) ? "available" : "low", p.name + " was " + status + " by the admin team.");
        }
        store.save();
        return Map.of("ok", true);
    }

    @Auth(roles = "admin")
    @GetMapping("/medicines")
    public Map<String, Object> medicines() {
        return Map.of("items", store.db().medicines.stream().map(views::medView).toList());
    }
}
