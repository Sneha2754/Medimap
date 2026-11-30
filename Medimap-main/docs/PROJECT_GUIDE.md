# MediMap — Project Guide

For developers who need to understand, change or extend MediMap. For *running* it, see the [README](../README.md).

## 1. Architecture

```
 Browser ──HTTP──▶  web  (nginx:80 → host :8080)
                     │  ├─ serves static pages  /  /login.html  /css /js /assets
                     │  └─ proxies   /api/*  ──────────────┐
                     │                                      ▼
                     │                           api  (Spring Boot :4000, internal only)
                     │                             ├─ JWT auth (HS256, 7-day tokens)
                     │                             ├─ REST handlers (src/server.js)
                     │                             └─ JSON datastore ─▶ volume /data/db.json
```

| Container | Image base | Responsibility | Exposed |
|---|---|---|---|
| `web` | `nginx:1.27-alpine` | static files, gzip, security headers, `/api` reverse proxy | host `WEB_PORT` → 80 |
| `api` | `eclipse-temurin:21-jre-alpine` (non-root) | auth, business rules, data | internal only (`4000` published in dev overlay) |
| volume `medimap-data` | – | persists `db.json` | – |

Because the browser only talks to nginx, there is **no CORS** and the API is not reachable from outside the Docker network in production.

## 2. Repository map

```
backend/  (Maven / Spring Boot 3, package com.medimap)
  controller/  Auth, User, Medicine(+saved), PharmacyPublic(+notifications), PharmacyOwner, Admin, Health
  web/         @Auth role guard, JsonBody (lenient JSON), error handler -> {"error": "..."}, rate limiter
  security/    PasswordService (scrypt, same hash format as before), JwtService (HS256, same tokens)
  store/       DataStore (debounced atomic JSON file writes), SeedData (deterministic demo data)
  config/      ApiFilter (security headers, request serialisation), WebConfig
frontend/
  css/style.css   whole design system + animations
  js/app.js       window.MM helper (api, auth guard, sidebar, toast, modal, counters…)
  *.html          one file per page; each has a small inline <script>
  assets/         SVG illustrations & logo
  nginx.conf      static + proxy config
```

## 3. Pages and roles

| Page | Roles | What it does |
|---|---|---|
| `index.html` | public | landing: hero, search box, how-it-works |
| `login.html` / `register.html` | public | auth; register can create a *pending* pharmacy |
| `dashboard.html` | user | stats, quick actions, saved list |
| `search.html` | user | live medicine search (debounced), availability + lowest price |
| `medicine-details.html?id=` | user | composition/uses/dosage, stockists by distance, **Reserve**, save to list |
| `nearby.html` | user | pharmacy list + animated SVG map, "use my location" |
| `notifications.html` | all | list + mark all read |
| `profile.html` | all | edit details, change password, saved medicines (users) |
| `pharmacy-dashboard.html` | pharmacy | panels via URL hash: `#overview #inventory #add #orders` |
| `admin-dashboard.html` | admin | panels: `#overview #users #pharmacies #medicines #reports` |

Visiting a page for the wrong role redirects to that role's home; no token redirects to `login.html?next=…`.

## 4. API reference

Base path `/api`. JSON in/out. Authenticated routes need `Authorization: Bearer <token>`. Errors: `{"error":"message"}` with a proper status (400 validation, 401 unauthenticated, 403 wrong role, 404, 409 conflict, 429 rate-limited).

| Method & path | Auth | Purpose |
|---|---|---|
| `GET /health` | – | liveness + user count |
| `POST /auth/register` | – | `{name,email,password(≥8), isPharmacy?, pharmacyName?, pharmacyAddress?}` → `{token,user}` |
| `POST /auth/login` | – | `{email,password}` → `{token,user}` |
| `GET /auth/me` · `PUT /auth/me` | any | read / update `{name,phone,city}` |
| `PUT /auth/password` | any | `{currentPassword,newPassword}` |
| `GET /user/stats?lat&lng` | any | `{searches,nearby,unread,saved}` |
| `GET /medicines?q=` | any | search; each result has `available`, lowest in-stock `price` |
| `GET /medicines/:id?lat&lng` | any | details + `stockists[]` sorted by distance + `saved` |
| `POST /medicines/:id/reserve` | any | `{pharmacyId,quantity}` → decrements stock, creates order, notifies owner |
| `GET /saved` · `POST /saved/:id` | any | list / toggle saved medicine |
| `GET /pharmacies/nearby?lat&lng&radius` | any | approved pharmacies within radius km (default 5) |
| `GET /notifications` · `POST /notifications/read` | any | list / mark all read |
| `GET /pharmacy/dashboard` | pharmacy | pharmacy, stats, inventory, catalogue |
| `POST /pharmacy/inventory` | pharmacy | add by `medicineId` or new `name` (+`stock`,`price`) |
| `PUT` / `DELETE /pharmacy/inventory/:id` | pharmacy | edit `{stock,price}` / remove |
| `PUT /pharmacy/status` | pharmacy | `{open:boolean}` manual open/closed |
| `GET /pharmacy/orders` · `PUT /pharmacy/orders/:id` | pharmacy | list / `{status: pending\|ready\|completed\|cancelled}` (cancel restores stock) |
| `GET /admin/stats` | admin | totals, 5-month user growth, availability split |
| `GET /admin/users` · `PUT /admin/users/:id` | admin | list / `{active}` enable-disable |
| `GET /admin/pharmacies` · `PUT /admin/pharmacies/:id` | admin | list / `{status: approved\|pending\|rejected}` |
| `GET /admin/medicines` | admin | catalogue + availability |

Quick check from a terminal:
```bash
TOKEN=$(curl -s localhost:8080/api/auth/login -H 'content-type: application/json' \
  -d '{"email":"user@medimap.dev","password":"User@1234"}' | node -pe 'JSON.parse(require("fs").readFileSync(0)).token')
curl -s "localhost:8080/api/medicines?q=cetirizine" -H "authorization: Bearer $TOKEN"
```

## 5. Data model (`db.json`)

| Collection | Key fields |
|---|---|
| `users` | id, name, email, passwordHash (`scrypt$salt$hash`), role (`user\|pharmacy\|admin`), pharmacyId?, phone, city, active, searches, createdAt |
| `pharmacies` | id, name, address, lat, lng, open24x7, opensAt/closesAt, phone, **status** (`approved\|pending\|rejected`), manualClosed, ownerId |
| `medicines` | id, name, category, generic, composition, uses, dosage, form, basePrice |
| `inventory` | id, pharmacyId, medicineId, stock, price |
| `orders` | id, pharmacyId, medicineId, medicineName, quantity, customer, userId?, status, createdAt |
| `notifications` | id, userId, type (`available\|low\|offer`), text, read, createdAt |
| `saved` | userId, medicineId |

Business rules worth knowing:
* A medicine is **Available** if ≥1 *approved* pharmacy has `stock > 0`; the displayed price is the lowest such price.
* Stock buckets: `0` = out, `1–30` = low, `>30` = in stock (used by badges, dashboards and the admin donut).
* Pending/rejected pharmacies never appear in search, nearby or details.
* Distance is great-circle (haversine). Default origin is Bhopal (23.2599, 77.4126).
* "Open" = within `opensAt–closesAt` in the container's `TZ`, 24×7 flag, and not manually closed.

## 6. Frontend internals

Every app page starts with `MM.init({roles})`, which guards access and renders the sidebar for the user's role. Useful helpers on `window.MM` (`js/app.js`):

| Helper | Use |
|---|---|
| `api(path,{method,body})` | fetch wrapper; adds token, throws `Error(message)`, auto-logout on 401 |
| `init({roles,active})` | auth guard + sidebar + mobile top bar |
| `panels(default,onShow)` | hash-routed sections (`<section class="panel" data-panel="x">`) |
| `toast(msg,'error'?)` · `modal(html)` | feedback + dialogs (Esc / backdrop closes) |
| `countUp(el,n)` · `reveal()` | number tick-up, scroll-reveal |
| `withLoading(btn,fn)` | spinner + disable while awaiting |
| `icon(name)` | inline SVG icon from the built-in set |
| `getLoc()/useMyLocation()` | session location (defaults to Bhopal) |

**Adding a page:** copy `search.html` as a template → keep the `shell/sidebar/main` skeleton → call `MM.init` → add the file to `frontend/Dockerfile` (and `docker-compose.dev.yml`) → add a nav entry in `NAV` inside `app.js` if it belongs in the sidebar.

### Animation catalogue (all in `style.css`, all honour `prefers-reduced-motion`)
Page fade-in/out transitions · scroll-reveal with stagger (`.reveal`, `--i`) · floating hero & pills · pulsing radar rings on auth art and map location · pin-drop on map · animated gradient headline · count-up stats · self-drawing line chart + animating donut · shimmer skeletons · button ripple & sheen · hover lifts · waving 👋 · input shake on error · toast/modal pop-in · sliding mobile sidebar.

### Design tokens
Colours, radius and easing live in `:root` at the top of `style.css` (`--teal-*`, `--mint`, `--ok/--warn/--bad`, `--radius`, `--ease`). Re-theme by editing those.

## 7. Security notes

* Passwords: scrypt with per-user salt, constant-time compare. Tokens: HS256, 7 days.
* The API **refuses to start in production** if `JWT_SECRET` is missing, short or still the placeholder.
* Roles are enforced server-side on every route; the frontend guards are only UX.
* All user text is HTML-escaped before rendering; request bodies capped at 1 MB; auth endpoints rate-limited (30/min/IP, in-memory).
* nginx adds `nosniff`, `X-Frame-Options`, `Referrer-Policy`. **Add TLS** (e.g. Caddy/Traefik/cloud load balancer) before exposing publicly.
* Token is stored in `localStorage` (simple, but readable by any XSS). For a hardened build, move to an HttpOnly cookie.

## 8. Limitations & next steps

* **JSON-file storage** is perfect for demos and small pilots, not for concurrent multi-instance deployments. Replace `db.js` + the array operations in `server.js` with PostgreSQL (add a `db` service to compose) when you need scale.
* The map is a stylised SVG, not real tiles (works offline, no API key). To use real maps, swap the `render()` SVG in `nearby.html` for Leaflet/OpenStreetMap or Google Maps.
* Geolocation works, but the seed data only covers Bhopal.
* Notifications are pull-based (loaded on page open). Add SSE/WebSockets for true push.
* "Real-time" stock = live from the database on each request.
* Medicine info is demo content — not medical advice. Verify any real data with a pharmacist.
* No automated unit tests; `scripts/smoke-test.sh` exercises the main API flows.

## 9. Plugging in a different backend

The frontend only depends on the `/api` contract in §4. To use your own backend, keep those paths/shapes (or adapt the small number of `api(...)` calls in each page), then point nginx at it by editing `set $api_upstream` in `frontend/nginx.conf` and removing/replacing the `api` service in compose.
