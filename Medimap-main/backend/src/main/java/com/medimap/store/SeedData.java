package com.medimap.store;

import com.medimap.model.*;
import com.medimap.security.PasswordService;
import com.medimap.util.Time;

import java.time.ZonedDateTime;

/**
 * Demo data. Port of seed.js: same deterministic PRNG (mulberry32, seed 42) and the same call order,
 * so a fresh install produces the same medicines, pharmacies, stock levels and demo accounts as before.
 */
public final class SeedData {
    private SeedData() { }

    /** JS Math.imul-compatible PRNG returning [0,1). */
    private static final class Rng {
        private int seed;
        Rng(int seed) { this.seed = seed; }

        double next() {
            seed += 0x6d2b79f5;
            int t = (seed ^ (seed >>> 15)) * (1 | seed);
            t = (t + ((t ^ (t >>> 7)) * (61 | t))) ^ t;
            return ((t ^ (t >>> 14)) & 0xFFFFFFFFL) / 4294967296.0;
        }
    }

    private static double round5(double v) { return Math.round(v * 1e5) / 1e5; }

    public static Database generate(PasswordService pw) {
        Rng rand = new Rng(42);
        long now = System.currentTimeMillis();
        final long H = 3_600_000L, D = 24 * H;
        Database db = new Database();

        // ---------- Medicines ----------
        String[][] meds = {
            {"Paracetamol 500 mg", "Pain relief & fever reducer", "Paracetamol", "Paracetamol 500 mg", "Relieves fever, headache and mild pain.", "1 tablet every 4–6 hours (or as advised by doctor).", "Tablet strip", "32"},
            {"Paracetamol 650 mg", "High strength pain relief", "Paracetamol", "Paracetamol 650 mg", "Relieves fever, body ache and moderate pain.", "1 tablet every 6 hours (max 4 per day).", "Tablet strip", "45"},
            {"Paracetamol (Strip of 10)", "General pain & fever", "Paracetamol", "Paracetamol 500 mg × 10", "General relief from pain and fever.", "1 tablet every 4–6 hours.", "Tablet strip", "28"},
            {"Amoxicillin 500 mg", "Antibiotic", "Amoxicillin", "Amoxicillin 500 mg", "Treats bacterial infections of ear, throat, chest and urinary tract.", "1 capsule every 8 hours for the prescribed course.", "Capsule strip", "110"},
            {"Cetirizine 10 mg", "Anti-allergy", "Cetirizine", "Cetirizine HCl 10 mg", "Relieves sneezing, runny nose, itching and watery eyes.", "1 tablet once daily, preferably at night.", "Tablet strip", "62"},
            {"Ibuprofen 400 mg", "Anti-inflammatory", "Ibuprofen", "Ibuprofen 400 mg", "Relieves pain, swelling and fever.", "1 tablet after food every 6–8 hours.", "Tablet strip", "38"},
            {"Azithromycin 500 mg", "Antibiotic", "Azithromycin", "Azithromycin 500 mg", "Treats respiratory, skin and ear infections.", "1 tablet once daily for 3 days (or as advised).", "Tablet strip", "118"},
            {"Pantoprazole 40 mg", "Acidity & GERD", "Pantoprazole", "Pantoprazole 40 mg", "Reduces stomach acid; treats acidity and heartburn.", "1 tablet before breakfast.", "Tablet strip", "74"},
            {"Metformin 500 mg", "Diabetes care", "Metformin", "Metformin HCl 500 mg", "Helps control blood sugar in type 2 diabetes.", "1 tablet with meals as prescribed.", "Tablet strip", "28"},
            {"Omeprazole 20 mg", "Acidity & GERD", "Omeprazole", "Omeprazole 20 mg", "Treats acid reflux and stomach ulcers.", "1 capsule daily before food.", "Capsule strip", "52"},
            {"ORS Sachet", "Rehydration", "Oral rehydration salts", "Sodium chloride, glucose, potassium chloride", "Replaces fluids and electrolytes during diarrhoea or heat exhaustion.", "Dissolve 1 sachet in 1 litre of clean water; sip through the day.", "Sachet", "22"},
            {"Vitamin C 500 mg", "Supplement", "Ascorbic acid", "Ascorbic acid 500 mg", "Supports immunity and general wellbeing.", "1 chewable tablet daily.", "Chewable strip", "48"},
            {"Cough Syrup 100 ml", "Cough & cold", "Dextromethorphan", "Dextromethorphan + Chlorpheniramine", "Relieves dry cough and allergic cold symptoms.", "10 ml three times a day.", "Syrup", "85"},
            {"Aspirin 75 mg", "Heart care", "Acetylsalicylic acid", "Aspirin 75 mg", "Helps prevent blood clots as advised by a doctor.", "1 tablet daily after food.", "Tablet strip", "14"},
            {"Loratadine 10 mg", "Anti-allergy", "Loratadine", "Loratadine 10 mg", "Non-drowsy relief from allergy symptoms.", "1 tablet once daily.", "Tablet strip", "55"},
            {"Azelastine Nasal Spray", "Anti-allergy", "Azelastine", "Azelastine HCl 0.1%", "Relieves nasal congestion and sneezing.", "1 spray per nostril twice daily.", "Spray", "190"},
        };
        for (int i = 0; i < meds.length; i++) {
            String[] r = meds[i];
            Medicine m = new Medicine();
            m.id = i + 1; m.name = r[0]; m.category = r[1]; m.generic = r[2]; m.composition = r[3];
            m.uses = r[4]; m.dosage = r[5]; m.form = r[6]; m.basePrice = Double.parseDouble(r[7]);
            db.medicines.add(m);
        }

        // ---------- Pharmacies (Bhopal) ----------
        final double cLat = 23.2599, cLng = 77.4126;
        // id, name, dLat, dLng, area, open24x7, opens, closes, status
        Object[][] ph = {
            {1, "MediPlus Pharmacy", 0.004, 0.0066, "MP Nagar Zone-1", true, "00:00", "23:59", "approved"},
            {2, "LifeCare Pharmacy", -0.008, -0.0085, "New Market", false, "08:00", "22:30", "approved"},
            {3, "HealthOne Pharmacy", 0.010, -0.0105, "Arera Colony", false, "09:00", "22:00", "approved"},
            {4, "CityMed Pharmacy", -0.012, 0.0125, "Shahpura", false, "08:30", "21:30", "approved"},
            {5, "Sanjeevani Medicals", 0.016, 0.004, "Kolar Road", false, "09:00", "21:00", "approved"},
            {6, "Arogya Pharmacy", -0.002, -0.016, "Hamidia Road", true, "00:00", "23:59", "approved"},
            {7, "Jeevan Rekha Chemist", 0.021, -0.013, "Bairagarh", false, "09:00", "20:30", "approved"},
            {8, "Shree Care Pharmacy", -0.020, -0.004, "Habibganj", false, "08:00", "23:00", "approved"},
            {9, "Wellness Hub Pharmacy", 0.006, 0.020, "Ayodhya Bypass", false, "09:30", "21:30", "approved"},
            {10, "Lotus Chemist", -0.024, 0.018, "Bawadiya Kalan", false, "09:00", "21:00", "approved"},
            {11, "GreenCross Pharmacy", 0.013, 0.011, "Ashoka Garden", false, "09:00", "21:00", "pending"},
            {12, "Nova Medico", -0.016, 0.007, "Berasia Road", false, "10:00", "21:00", "pending"},
            {13, "Pulse Pharmacy", 0.003, -0.022, "Idgah Hills", false, "09:00", "20:00", "pending"},
        };
        for (Object[] r : ph) {
            int id = (Integer) r[0];
            Pharmacy p = new Pharmacy();
            p.id = id; p.name = (String) r[1];
            p.address = r[4] + ", Bhopal, MP";
            p.lat = round5(cLat + (Double) r[2]); p.lng = round5(cLng + (Double) r[3]);
            p.open24x7 = (Boolean) r[5]; p.opensAt = (String) r[6]; p.closesAt = (String) r[7];
            p.phone = "+91 755 " + (4000000 + id * 1371);
            p.status = (String) r[8];
            p.manualClosed = false;
            p.ownerId = id == 1 ? 2 : null;
            p.createdAt = Time.iso(now - (60 - id * 3) * D);
            db.pharmacies.add(p);
        }

        // ---------- Inventory ----------
        int[] invId = {1};
        // MediPlus (matches the mockup exactly for the first rows)
        int[][] mediPlus = {{1, 120, 32}, {4, 28, 110}, {5, 5, 62}, {2, 64, 45}, {6, 90, 38}, {8, 44, 74}, {11, 210, 22}, {12, 16, 48}, {14, 0, 14}, {9, 75, 28}};
        for (int[] r : mediPlus) addInv(db, invId, 1, r[0], r[1], r[2]);

        for (Pharmacy p : db.pharmacies) {
            if (!"approved".equals(p.status) || p.id == 1) continue;
            for (Medicine m : db.medicines) {
                if (m.id == 3) continue; // "Strip of 10" is out of stock everywhere (as in the mockup)
                if (rand.next() < 0.62) {
                    double r = rand.next();
                    int stock = r < 0.12 ? 0 : r < 0.3 ? (int) Math.ceil(rand.next() * 25) : 30 + (int) Math.floor(rand.next() * 150);
                    addInv(db, invId, p.id, m.id, stock, m.basePrice + ((p.id * 7 + m.id * 3) % 5));
                }
            }
        }

        // ---------- Users ----------
        addUser(db, 1, "Manish", "user@medimap.dev", pw.hash("User@1234"), "user", null, 12, "+91 98765 43210", Time.iso(now - 90 * D));
        addUser(db, 2, "MediPlus Owner", "pharmacy@medimap.dev", pw.hash("Pharma@1234"), "pharmacy", 1, 0, "", Time.iso(now - 90 * D));
        addUser(db, 3, "MediMap Admin", "admin@medimap.dev", pw.hash("Admin@1234"), "admin", null, 0, "", Time.iso(now - 90 * D));

        // Extra synthetic users (shared unusable hash) with a growth curve over 5 months
        String fakeHash = pw.hash("unused-" + Math.random());
        String[] first = {"Aarav", "Diya", "Kabir", "Isha", "Rohan", "Meera", "Vikram", "Ananya", "Arjun", "Sana", "Neha", "Yash", "Tanvi", "Dev", "Riya"};
        String[] last = {"Sharma", "Verma", "Khan", "Patel", "Joshi", "Mishra", "Singh", "Gupta", "Yadav", "Tiwari"};
        ZonedDateTime startMonth = ZonedDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay(ZonedDateTime.now().getZone()).minusMonths(4);
        int[] perMonth = {14, 20, 27, 34, 41};
        int uid = 4;
        for (int mi = 0; mi < perMonth.length; mi++) {
            long m0 = startMonth.plusMonths(mi).toInstant().toEpochMilli();
            for (int i = 0; i < perMonth[mi]; i++) {
                String name = first[(int) Math.floor(rand.next() * first.length)] + " " + last[(int) Math.floor(rand.next() * last.length)];
                long t = Math.min(m0 + (long) Math.floor(rand.next() * 27) * D, now - H);
                int searches = (int) Math.floor(rand.next() * 20);
                addUser(db, uid, name, "user" + uid + "@example.com", fakeHash, "user", null, searches, "", Time.iso(t));
                uid++;
            }
        }
        // Owners for pending pharmacies
        for (int pid : new int[]{11, 12, 13}) {
            Pharmacy p = db.pharmacies.stream().filter(x -> x.id == pid).findFirst().orElseThrow();
            addUser(db, uid, p.name + " Owner", "owner" + pid + "@example.com", fakeHash, "pharmacy", pid, 0, "", Time.iso(now - 2 * D));
            p.ownerId = uid;
            uid++;
        }

        // ---------- Orders (reservations) ----------
        String[] customers = {"Rahul K.", "Priya S.", "Amit V.", "Sneha P.", "Imran A.", "Kavita J.", "Deepak R.", "Pooja M.", "Sandeep T.", "Nisha B."};
        long startOfToday = ZonedDateTime.now().toLocalDate().atStartOfDay(ZonedDateTime.now().getZone()).toInstant().toEpochMilli();
        for (int i = 0; i < 14; i++) {
            Medicine m = db.medicines.get((int) Math.floor(rand.next() * 8));
            int qty = 1 + (int) Math.floor(rand.next() * 3);
            String status = i < 5 ? "pending" : i < 10 ? "ready" : "completed";
            long at = Math.min(now - 60_000L, startOfToday + (long) ((i + 1) * 0.6 * H));
            addOrder(db, m, qty, customers[i % customers.length], status, Time.iso(at));
        }
        for (int i = 0; i < 18; i++) {
            Medicine m = db.medicines.get((int) Math.floor(rand.next() * 8));
            int qty = 1 + (int) Math.floor(rand.next() * 3);
            long at = (long) (now - (1 + rand.next() * 12) * D);
            addOrder(db, m, qty, customers[(i + 3) % customers.length], "completed", Time.iso(at));
        }

        // ---------- Notifications ----------
        addNote(db, 1, "available", "Paracetamol is now available at MediPlus Pharmacy.", 2, now);
        addNote(db, 1, "low", "Stock update: Amoxicillin is running low.", 5, now);
        addNote(db, 1, "offer", "Flat 10% off on selected medicines at LifeCare Pharmacy.", 24, now);
        addNote(db, 2, "low", "Low stock alert: Cetirizine 10 mg has only 5 strips left.", 1, now);
        addNote(db, 2, "available", "New reservation: Rahul K. reserved Paracetamol 500 mg.", 3, now);
        addNote(db, 2, "offer", "Your pharmacy appeared in 48 searches this week.", 30, now);
        addNote(db, 3, "low", "3 pharmacies are waiting for approval.", 1, now);
        addNote(db, 3, "offer", "Weekly report: user signups are up 21% vs last week.", 28, now);

        db.saved.add(new SavedItem(1, 1));
        return db;
    }

    private static void addInv(Database db, int[] idCounter, int pharmacyId, int medicineId, int stock, double price) {
        InventoryItem i = new InventoryItem();
        i.id = idCounter[0]++; i.pharmacyId = pharmacyId; i.medicineId = medicineId; i.stock = stock; i.price = price;
        db.inventory.add(i);
    }

    private static void addUser(Database db, int id, String name, String email, String hash, String role,
                                Integer pharmacyId, int searches, String phone, String createdAt) {
        User u = new User();
        u.id = id; u.name = name; u.email = email; u.passwordHash = hash; u.role = role; u.phone = phone;
        u.city = "Bhopal"; u.active = true; u.searches = searches; u.createdAt = createdAt; u.pharmacyId = pharmacyId;
        db.users.add(u);
    }

    private static void addOrder(Database db, Medicine m, int qty, String customer, String status, String createdAt) {
        Order o = new Order();
        o.id = db.orders.size() + 1; o.pharmacyId = 1; o.medicineId = m.id; o.medicineName = m.name;
        o.quantity = qty; o.customer = customer; o.status = status; o.createdAt = createdAt;
        db.orders.add(o);
    }

    private static void addNote(Database db, int userId, String type, String text, double hoursAgo, long now) {
        Notification n = new Notification();
        n.id = db.notifications.size() + 1; n.userId = userId; n.type = type; n.text = text; n.read = false;
        n.createdAt = Time.iso((long) (now - hoursAgo * 3_600_000L));
        db.notifications.add(n);
    }
}
