package com.medimap.controller;

import com.medimap.model.Pharmacy;
import com.medimap.model.User;
import com.medimap.security.JwtService;
import com.medimap.security.PasswordService;
import com.medimap.service.Views;
import com.medimap.store.DataStore;
import com.medimap.util.Loc;
import com.medimap.util.Time;
import com.medimap.web.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    private final DataStore store;
    private final PasswordService passwords;
    private final JwtService jwt;
    private final Views views;

    public AuthController(DataStore store, PasswordService passwords, JwtService jwt, Views views) {
        this.store = store;
        this.passwords = passwords;
        this.jwt = jwt;
        this.views = views;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(JsonBody body) {
        var db = store.db();
        String name = body.str("name").trim();
        String email = body.str("email").trim().toLowerCase(Locale.ROOT);
        String password = body.str("password");
        if (name.length() < 2) throw HttpError.bad("Please enter your full name");
        if (!EMAIL.matcher(email).matches()) throw HttpError.bad("Please enter a valid email address");
        if (password.length() < 8) throw HttpError.bad("Password must be at least 8 characters");
        if (db.users.stream().anyMatch(u -> u.email.equals(email))) throw new HttpError(409, "An account with this email already exists");

        User user = new User();
        user.id = Views.nextId(db.users, u -> u.id);
        user.name = name; user.email = email; user.passwordHash = passwords.hash(password);
        user.role = "user"; user.phone = ""; user.city = "Bhopal"; user.active = true; user.searches = 0;
        user.createdAt = Time.nowIso();

        if (body.truthy("isPharmacy")) {
            String pname = body.str("pharmacyName").trim();
            if (pname.length() < 3) throw HttpError.bad("Please enter your pharmacy name");
            var rnd = ThreadLocalRandom.current();
            Pharmacy ph = new Pharmacy();
            ph.id = Views.nextId(db.pharmacies, p -> p.id);
            ph.name = pname;
            ph.address = body.str("pharmacyAddress", "Bhopal, MP").trim();
            ph.lat = Math.round((Loc.DEFAULT.lat() + (rnd.nextDouble() - 0.5) * 0.02) * 1e5) / 1e5;
            ph.lng = Math.round((Loc.DEFAULT.lng() + (rnd.nextDouble() - 0.5) * 0.02) * 1e5) / 1e5;
            ph.open24x7 = false; ph.opensAt = "09:00"; ph.closesAt = "21:00"; ph.phone = "";
            ph.status = "pending"; ph.manualClosed = false; ph.ownerId = user.id; ph.createdAt = Time.nowIso();
            db.pharmacies.add(ph);
            user.role = "pharmacy";
            user.pharmacyId = ph.id;
            db.users.stream().filter(u -> "admin".equals(u.role)).toList()
                    .forEach(a -> views.notify(a.id, "low", pname + " is waiting for approval."));
        }
        db.users.add(user);
        views.notify(user.id, "available", "Welcome to MediMap! Search any medicine to see nearby availability.");
        store.save();
        return ResponseEntity.status(201).body(session(user));
    }

    @PostMapping("/login")
    public Map<String, Object> login(JsonBody body) {
        String email = body.str("email").trim().toLowerCase(Locale.ROOT);
        User user = store.db().users.stream().filter(u -> u.email.equals(email)).findFirst().orElse(null);
        if (user == null || !passwords.verify(body.str("password"), user.passwordHash)) throw new HttpError(401, "Invalid email or password");
        if (!user.active) throw new HttpError(403, "This account has been disabled");
        return session(user);
    }

    @Auth
    @GetMapping("/me")
    public Map<String, Object> me(@CurrentUser User user) {
        return Map.of("user", views.publicUser(user));
    }

    @Auth
    @PutMapping("/me")
    public Map<String, Object> updateMe(@CurrentUser User user, JsonBody body) {
        if (body.has("name")) {
            String n = body.strExact("name").trim();
            if (n.length() < 2) throw HttpError.bad("Name is too short");
            user.name = n;
        }
        if (body.has("phone")) user.phone = clip(body.strExact("phone").trim(), 20);
        if (body.has("city")) user.city = clip(body.strExact("city").trim(), 60);
        store.save();
        return Map.of("user", views.publicUser(user));
    }

    @Auth
    @PutMapping("/password")
    public Map<String, Object> changePassword(@CurrentUser User user, JsonBody body) {
        if (!passwords.verify(body.str("currentPassword"), user.passwordHash)) throw new HttpError(403, "Current password is incorrect");
        String next = body.str("newPassword");
        if (next.length() < 8) throw HttpError.bad("New password must be at least 8 characters");
        user.passwordHash = passwords.hash(next);
        store.save();
        return Map.of("ok", true);
    }

    private Map<String, Object> session(User user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", jwt.sign(user.id, user.role));
        m.put("user", views.publicUser(user));
        return m;
    }

    private static String clip(String s, int max) { return s.length() > max ? s.substring(0, max) : s; }
}
