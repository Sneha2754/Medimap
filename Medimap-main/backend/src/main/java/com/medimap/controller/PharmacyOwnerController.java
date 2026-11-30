package com.medimap.controller;

import com.medimap.model.*;
import com.medimap.service.Views;
import com.medimap.store.DataStore;
import com.medimap.util.Js;
import com.medimap.util.Time;
import com.medimap.web.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/pharmacy")
public class PharmacyOwnerController {
    private static final List<String> ORDER_STATUSES = List.of("pending", "ready", "completed", "cancelled");

    private final DataStore store;
    private final Views views;

    public PharmacyOwnerController(DataStore store, Views views) {
        this.store = store;
        this.views = views;
    }

    private Pharmacy pharmacyOf(User user) {
        if (user.pharmacyId == null) throw HttpError.notFound("No pharmacy linked to this account");
        return views.pharmacy(user.pharmacyId).orElseThrow(() -> HttpError.notFound("No pharmacy linked to this account"));
    }

    private static int itemId(String raw) {
        double d = Js.number(raw);
        return Js.isInteger(d) ? (int) d : -1;
    }

    @Auth(roles = "pharmacy")
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(@CurrentUser User user) {
        var db = store.db();
        Pharmacy ph = pharmacyOf(user);
        List<InventoryItem> inv = db.inventory.stream().filter(i -> i.pharmacyId == ph.id).toList();
        long startOfDay = ZonedDateTime.now().toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();

        List<Map<String, Object>> rows = new ArrayList<>();
        for (InventoryItem i : inv) {
            Medicine m = views.medicine(i.medicineId).orElseThrow();
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", i.id); r.put("medicineId", m.id); r.put("name", m.name); r.put("category", m.category);
            r.put("stock", i.stock); r.put("price", i.price); r.put("status", Views.stockStatus(i.stock));
            rows.add(r);
        }
        rows.sort(Comparator.<Map<String, Object>, String>comparing(r -> (String) r.get("name"), java.text.Collator.getInstance(Locale.ENGLISH)));

        Map<String, Object> pharmacy = views.pharmView(ph, null);
        pharmacy.put("manualClosed", ph.manualClosed);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", inv.size());
        stats.put("inStock", inv.stream().filter(i -> i.stock > 30).count());
        stats.put("low", inv.stream().filter(i -> i.stock > 0 && i.stock <= 30).count());
        stats.put("out", inv.stream().filter(i -> i.stock == 0).count());
        stats.put("ordersToday", db.orders.stream()
                .filter(o -> o.pharmacyId == ph.id && Time.parse(o.createdAt).toEpochMilli() >= startOfDay).count());

        List<Map<String, Object>> catalog = db.medicines.stream().map(m -> {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", m.id); c.put("name", m.name);
            return c;
        }).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pharmacy", pharmacy);
        out.put("stats", stats);
        out.put("inventory", rows);
        out.put("catalog", catalog);
        return out;
    }

    @Auth(roles = "pharmacy")
    @PostMapping("/inventory")
    public ResponseEntity<Map<String, Object>> addInventory(@CurrentUser User user, JsonBody body) {
        var db = store.db();
        Pharmacy ph = pharmacyOf(user);
        double stock = body.num("stock"), price = body.num("price");
        if (!Js.isInteger(stock) || stock < 0 || stock > 100000) throw HttpError.bad("Stock must be a whole number ≥ 0");
        if (!(price > 0) || price > 100000) throw HttpError.bad("Enter a valid price");

        double medId = body.num("medicineId");
        Medicine med = db.medicines.stream().filter(m -> m.id == medId).findFirst().orElse(null);
        if (med == null) {
            String name = body.str("name").trim();
            if (name.length() < 2) throw HttpError.bad("Choose a medicine or enter a new name");
            med = db.medicines.stream().filter(m -> m.name.equalsIgnoreCase(name)).findFirst().orElse(null);
            if (med == null) {
                med = new Medicine();
                med.id = Views.nextId(db.medicines, m -> m.id);
                med.name = name;
                String cat = body.str("category", "General").trim();
                med.category = cat.isEmpty() ? "General" : cat;
                med.generic = name; med.composition = name; med.uses = "Details to be added.";
                med.dosage = "As advised by your doctor."; med.form = "Tablet strip"; med.basePrice = price;
                db.medicines.add(med);
            }
        }
        final Medicine chosen = med;
        if (db.inventory.stream().anyMatch(i -> i.pharmacyId == ph.id && i.medicineId == chosen.id)) {
            throw new HttpError(409, "Already in your inventory – edit the stock instead");
        }
        InventoryItem item = new InventoryItem();
        item.id = Views.nextId(db.inventory, i -> i.id);
        item.pharmacyId = ph.id; item.medicineId = chosen.id; item.stock = (int) stock; item.price = price;
        db.inventory.add(item);
        store.save();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", item.id);
        out.put("name", chosen.name);
        return ResponseEntity.status(201).body(out);
    }

    @Auth(roles = "pharmacy")
    @PutMapping("/inventory/{id}")
    public Map<String, Object> updateInventory(@CurrentUser User user, @PathVariable String id, JsonBody body) {
        Pharmacy ph = pharmacyOf(user);
        int itemId = itemId(id);
        InventoryItem item = store.db().inventory.stream()
                .filter(i -> i.id == itemId && i.pharmacyId == ph.id).findFirst()
                .orElseThrow(() -> HttpError.notFound("Inventory item not found"));
        if (body.has("stock")) {
            double s = body.num("stock");
            if (!Js.isInteger(s) || s < 0 || s > 100000) throw HttpError.bad("Stock must be a whole number ≥ 0");
            item.stock = (int) s;
        }
        if (body.has("price")) {
            double p = body.num("price");
            if (!(p > 0) || p > 100000) throw HttpError.bad("Enter a valid price");
            item.price = p;
        }
        store.save();
        return Map.of("ok", true);
    }

    @Auth(roles = "pharmacy")
    @DeleteMapping("/inventory/{id}")
    public Map<String, Object> deleteInventory(@CurrentUser User user, @PathVariable String id) {
        Pharmacy ph = pharmacyOf(user);
        int itemId = itemId(id);
        boolean removed = store.db().inventory.removeIf(i -> i.id == itemId && i.pharmacyId == ph.id);
        if (!removed) throw HttpError.notFound("Inventory item not found");
        store.save();
        return Map.of("ok", true);
    }

    @Auth(roles = "pharmacy")
    @PutMapping("/status")
    public Map<String, Object> status(@CurrentUser User user, JsonBody body) {
        Pharmacy ph = pharmacyOf(user);
        ph.manualClosed = !body.truthy("open");
        store.save();
        return Map.of("isOpen", Views.isOpenNow(ph));
    }

    @Auth(roles = "pharmacy")
    @GetMapping("/orders")
    public Map<String, Object> orders(@CurrentUser User user) {
        Pharmacy ph = pharmacyOf(user);
        List<Order> items = store.db().orders.stream().filter(o -> o.pharmacyId == ph.id)
                .sorted((a, b) -> b.createdAt.compareTo(a.createdAt)).limit(100).toList();
        return Map.of("items", items);
    }

    @Auth(roles = "pharmacy")
    @PutMapping("/orders/{id}")
    public Map<String, Object> updateOrder(@CurrentUser User user, @PathVariable String id, JsonBody body) {
        var db = store.db();
        Pharmacy ph = pharmacyOf(user);
        int orderId = itemId(id);
        Order o = db.orders.stream().filter(x -> x.id == orderId && x.pharmacyId == ph.id).findFirst()
                .orElseThrow(() -> HttpError.notFound("Order not found"));
        String status = body.strictString("status");
        if (status == null || !ORDER_STATUSES.contains(status)) throw HttpError.bad("Invalid status");
        if ("cancelled".equals(status) && !"cancelled".equals(o.status)) {
            db.inventory.stream().filter(i -> i.pharmacyId == ph.id && i.medicineId == o.medicineId).findFirst()
                    .ifPresent(i -> i.stock += o.quantity);
        }
        o.status = status;
        if (o.userId != null) views.notify(o.userId, "available", "Your reservation for " + o.medicineName + " is now " + o.status + ".");
        store.save();
        return Map.of("ok", true);
    }
}
