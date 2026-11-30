package com.medimap.service;

import com.medimap.model.*;
import com.medimap.store.DataStore;
import com.medimap.store.Database;
import com.medimap.util.Loc;
import com.medimap.util.Time;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.util.*;
import java.util.function.ToIntFunction;

/** Shared business helpers + JSON "view" builders (the exact shapes the frontend consumes). */
@Component
public class Views {
    private final DataStore store;

    public Views(DataStore store) { this.store = store; }

    private Database db() { return store.db(); }

    // ---------- small utilities ----------
    public static <T> int nextId(List<T> list, ToIntFunction<T> id) {
        return list.stream().mapToInt(id).max().orElse(0) + 1;
    }

    public static double haversineKm(Loc a, double lat, double lng) {
        double r = 6371;
        double dLat = Math.toRadians(lat - a.lat()), dLng = Math.toRadians(lng - a.lng());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(lat)) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    public static String stockStatus(int stock) { return stock == 0 ? "out" : stock <= 30 ? "low" : "ok"; }

    public static boolean isOpenNow(Pharmacy p) {
        if (p.manualClosed) return false;
        if (p.open24x7) return true;
        LocalTime now = LocalTime.now();
        int mins = now.getHour() * 60 + now.getMinute();
        return mins >= toMinutes(p.opensAt) && mins < toMinutes(p.closesAt);
    }

    private static int toMinutes(String hhmm) {
        String[] t = hhmm.split(":");
        return Integer.parseInt(t[0]) * 60 + Integer.parseInt(t[1]);
    }

    public void notify(int userId, String type, String text) {
        Notification n = new Notification();
        n.id = nextId(db().notifications, x -> x.id);
        n.userId = userId; n.type = type; n.text = text; n.read = false; n.createdAt = Time.nowIso();
        db().notifications.add(n);
    }

    // ---------- lookups ----------
    public Optional<Pharmacy> pharmacy(int id) { return db().pharmacies.stream().filter(p -> p.id == id).findFirst(); }

    public Optional<Medicine> medicine(int id) { return db().medicines.stream().filter(m -> m.id == id).findFirst(); }

    // ---------- views ----------
    public Map<String, Object> publicUser(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.id); m.put("name", u.name); m.put("email", u.email); m.put("role", u.role);
        m.put("phone", u.phone); m.put("city", u.city); m.put("pharmacyId", u.pharmacyId); m.put("createdAt", u.createdAt);
        return m;
    }

    /** @param from null for no distance */
    public Map<String, Object> pharmView(Pharmacy p, Loc from) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.id); m.put("name", p.name); m.put("address", p.address); m.put("lat", p.lat); m.put("lng", p.lng);
        m.put("phone", p.phone); m.put("open24x7", p.open24x7); m.put("opensAt", p.opensAt); m.put("closesAt", p.closesAt);
        m.put("isOpen", isOpenNow(p)); m.put("status", p.status);
        if (from != null) m.put("distanceKm", Math.round(haversineKm(from, p.lat, p.lng) * 10) / 10.0);
        return m;
    }

    public Map<String, Object> medView(Medicine med) {
        List<InventoryItem> stock = db().inventory.stream().filter(i -> {
            if (i.medicineId != med.id || i.stock <= 0) return false;
            return pharmacy(i.pharmacyId).filter(p -> "approved".equals(p.status)).isPresent();
        }).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", med.id); m.put("name", med.name); m.put("category", med.category); m.put("generic", med.generic);
        m.put("form", med.form);
        m.put("available", !stock.isEmpty());
        m.put("price", stock.isEmpty() ? null : stock.stream().mapToDouble(s -> s.price).min().getAsDouble());
        m.put("pharmacies", stock.size());
        return m;
    }
}
