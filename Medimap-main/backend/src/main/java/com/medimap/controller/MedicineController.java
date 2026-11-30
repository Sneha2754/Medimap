package com.medimap.controller;

import com.medimap.model.*;
import com.medimap.service.Views;
import com.medimap.store.DataStore;
import com.medimap.util.Js;
import com.medimap.util.Loc;
import com.medimap.util.Time;
import com.medimap.web.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.text.Collator;
import java.util.*;

@RestController
public class MedicineController {
    private final DataStore store;
    private final Views views;
    private final Collator collator = Collator.getInstance(Locale.ENGLISH);

    public MedicineController(DataStore store, Views views) {
        this.store = store;
        this.views = views;
    }

    private static int idOf(String raw) {
        double d = Js.number(raw);
        return Js.isInteger(d) ? (int) d : -1;
    }

    @Auth
    @GetMapping("/api/medicines")
    public Map<String, Object> search(@CurrentUser User user, @RequestParam(required = false) String q) {
        var db = store.db();
        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<Medicine> list = db.medicines;
        if (!query.isEmpty()) {
            list = list.stream().filter(m -> Arrays.asList(m.name, m.category, m.generic, m.uses).stream()
                    .anyMatch(f -> f.toLowerCase(Locale.ROOT).contains(query))).toList();
            user.searches++;
            store.save();
        }
        List<Map<String, Object>> results = new ArrayList<>(list.stream().map(views::medView).toList());
        results.sort(Comparator
                .<Map<String, Object>>comparingInt(r -> ((Boolean) r.get("available")) ? 0 : 1)
                .thenComparing((Map<String, Object> r) -> (String) r.get("name"), collator));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", query);
        out.put("count", results.size());
        out.put("results", results.size() > 50 ? results.subList(0, 50) : results);
        return out;
    }

    @Auth
    @GetMapping("/api/medicines/{id}")
    public Map<String, Object> details(@CurrentUser User user, @PathVariable String id,
                                       @RequestParam(required = false) String lat,
                                       @RequestParam(required = false) String lng) {
        var db = store.db();
        Medicine m = views.medicine(idOf(id)).orElseThrow(() -> HttpError.notFound("Medicine not found"));
        Loc loc = Loc.parse(lat, lng);

        List<Map<String, Object>> stockists = new ArrayList<>();
        for (InventoryItem inv : db.inventory) {
            if (inv.medicineId != m.id || inv.stock <= 0) continue;
            views.pharmacy(inv.pharmacyId).filter(p -> "approved".equals(p.status)).ifPresent(ph -> {
                Map<String, Object> s = views.pharmView(ph, loc);
                s.put("stock", inv.stock);
                s.put("price", inv.price);
                s.put("stockStatus", Views.stockStatus(inv.stock));
                stockists.add(s);
            });
        }
        stockists.sort(Comparator.comparingDouble((Map<String, Object> s) -> (Double) s.get("distanceKm")));

        Map<String, Object> med = new LinkedHashMap<>();
        med.put("id", m.id); med.put("name", m.name); med.put("category", m.category); med.put("generic", m.generic);
        med.put("composition", m.composition); med.put("uses", m.uses); med.put("dosage", m.dosage);
        med.put("form", m.form); med.put("basePrice", m.basePrice);
        med.putAll(views.medView(m));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("medicine", med);
        out.put("stockists", stockists);
        out.put("saved", db.saved.stream().anyMatch(s -> s.userId == user.id && s.medicineId == m.id));
        return out;
    }

    /** Reserve = take stock out of a pharmacy and create an order for it. */
    @Auth
    @PostMapping("/api/medicines/{id}/reserve")
    public ResponseEntity<Map<String, Object>> reserve(@CurrentUser User user, @PathVariable String id, JsonBody body) {
        var db = store.db();
        Medicine m = views.medicine(idOf(id)).orElseThrow(() -> HttpError.notFound("Medicine not found"));
        double pharmacyId = body.num("pharmacyId");
        InventoryItem inv = db.inventory.stream()
                .filter(i -> i.medicineId == m.id && i.pharmacyId == pharmacyId).findFirst().orElse(null);
        Pharmacy ph = inv == null ? null : views.pharmacy(inv.pharmacyId).orElse(null);
        if (inv == null || ph == null || !"approved".equals(ph.status)) throw HttpError.notFound("This pharmacy does not stock the medicine");

        double requested = body.num("quantity");
        if (Double.isNaN(requested) || requested == 0) requested = 1;
        int qty = (int) Math.max(1, Math.min(10, requested));
        if (inv.stock < qty) throw new HttpError(409, "Not enough stock available");
        inv.stock -= qty;

        Order o = new Order();
        o.id = Views.nextId(db.orders, x -> x.id);
        o.pharmacyId = ph.id; o.medicineId = m.id; o.medicineName = m.name; o.quantity = qty;
        o.customer = user.name; o.userId = user.id; o.status = "pending"; o.createdAt = Time.nowIso();
        db.orders.add(o);

        if (ph.ownerId != null) views.notify(ph.ownerId, "available", "New reservation: " + user.name + " reserved " + qty + " × " + m.name + ".");
        if (inv.stock > 0 && inv.stock <= 10 && ph.ownerId != null) views.notify(ph.ownerId, "low", "Low stock alert: " + m.name + " has only " + inv.stock + " left.");
        views.notify(user.id, "available", m.name + " reserved at " + ph.name + ". Show your name at the counter.");
        store.save();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("pharmacy", ph.name);
        return ResponseEntity.status(201).body(out);
    }

    // ---------- saved list ----------
    @Auth
    @GetMapping("/api/saved")
    public Map<String, Object> saved(@CurrentUser User user) {
        var db = store.db();
        List<Map<String, Object>> items = db.saved.stream().filter(s -> s.userId == user.id)
                .map(s -> views.medicine(s.medicineId).orElse(null)).filter(Objects::nonNull)
                .map(views::medView).toList();
        return Map.of("items", items);
    }

    @Auth
    @PostMapping("/api/saved/{id}")
    public Map<String, Object> toggleSaved(@CurrentUser User user, @PathVariable String id) {
        var db = store.db();
        int medId = idOf(id);
        if (views.medicine(medId).isEmpty()) throw HttpError.notFound("Medicine not found");
        boolean removed = db.saved.removeIf(s -> s.userId == user.id && s.medicineId == medId);
        if (!removed) db.saved.add(new SavedItem(user.id, medId));
        store.save();
        return Map.of("saved", !removed);
    }
}
