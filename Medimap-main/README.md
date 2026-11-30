# 💊 MediMap — Find Medicines & Pharmacies Nearby

A Dockerised web app where people search for medicines, see which nearby pharmacies have them in stock, and reserve them — while pharmacies manage live inventory and admins approve stores.

* **Frontend:** 11 static pages (HTML/CSS/vanilla JS) with animations, built from your design mockup
* **Backend:** Spring Boot (Java 21) REST API with JWT auth and a JSON-file database
* **Docker:** `web` (nginx) + `api` (Spring Boot) + a persistent data volume — one command to run

> 📖 Architecture, API reference, data model and how to extend it: **[docs/PROJECT_GUIDE.md](docs/PROJECT_GUIDE.md)**

---

## 🚀 Run guide

### Prerequisites
* [Docker](https://docs.docker.com/get-docker/) with Compose v2 (`docker compose version` should work)
* Port **8080** free (or choose another, see below)

### Quick start (3 steps)

```bash
# 1. unzip and enter the project
unzip medimap.zip && cd medimap

# 2. create your .env with a random secret (needs openssl; or edit .env by hand)
make init
#   no make? →  cp .env.example .env   then set JWT_SECRET to any long random string

# 3. build and start
docker compose up -d --build
```

Open **http://localhost:8080** 🎉

First start takes ~1 minute (image downloads). The demo database is created automatically.

### Demo accounts

| Role | Email | Password | Lands on |
|---|---|---|---|
| User | `user@medimap.dev` | `User@1234` | `dashboard.html` |
| Pharmacy owner | `pharmacy@medimap.dev` | `Pharma@1234` | `pharmacy-dashboard.html` |
| Admin | `admin@medimap.dev` | `Admin@1234` | `admin-dashboard.html` |

The login page has one-click chips that fill these in. **Delete or change these before any real deployment.**

### Things to try
1. Log in as **User** → search `paracetamol` → *View Details* → **Reserve** at a pharmacy.
2. Log in as **Pharmacy** → *Orders* → your reservation appears; change its status. *Inventory* → edit stock inline.
3. Log in as **Admin** → *Pharmacies* → approve one of the 3 pending stores. Register a new pharmacy at `register.html` (tick "I own a pharmacy") and approve it.

---

## 🧰 Everyday commands

| Task | Command |
|---|---|
| Start (background) | `docker compose up -d --build` or `make up` |
| Stop (data kept) | `docker compose down` or `make down` |
| Watch logs | `docker compose logs -f` or `make logs` |
| Status / health | `docker compose ps` |
| **Reset database** (re-seed demo data) | `docker compose down -v` or `make reset` |
| Live-reload dev mode | `make dev` (edit files, refresh — no rebuild; API also on :4000) |
| API smoke test | `make test` (adds a throw-away account & medicine) |

### Change the port
In `.env`: `WEB_PORT=3000`, then `docker compose up -d`.

### Where is my data?
In the Docker named volume `medimap_medimap-data` (file `db.json`). It survives `down`, restarts and rebuilds; only `down -v` deletes it.
Backup: `docker compose cp api:/data/db.json ./db-backup.json`

---

## 🖥️ Run without Docker (optional)

Needs JDK 21 + Maven (API) and Node.js 18+ (only for the tiny static dev proxy `scripts/dev-server.js`).

```bash
# terminal 1 – API on :4000
cd backend && JWT_SECRET=dev-secret-please-change mvn spring-boot:run

# terminal 2 – static server + /api proxy on :8080
node scripts/dev-server.js
```

The frontend calls relative `/api/...` URLs, so whatever serves the HTML must forward `/api/*` to the API. With Docker that's nginx's job; without Docker, `scripts/dev-server.js` does it.

---

## 🩺 Troubleshooting

| Symptom | Fix |
|---|---|
| `Set JWT_SECRET in .env` error | Run `make init` (or copy `.env.example` → `.env` and set a secret) |
| `port is already allocated` | Change `WEB_PORT` in `.env` |
| Page shows *"Cannot reach the server"* | `docker compose ps` → `api` should be `healthy`; check `docker compose logs api` |
| Redirected to login repeatedly | Token expired or secret changed — log in again (`JWT_SECRET` changes invalidate all sessions) |
| Want a clean slate | `make reset` then `make up` |
| Pharmacies show "Closed" at odd times | Set `TZ` in `.env` to your timezone |
| Nearby shows nothing with *Use my location* | Demo pharmacies are all in Bhopal. Click **Use Bhopal demo**, or add pharmacies near you |

---

## 📁 Layout

```
medimap/
├── docker-compose.yml        # production-style stack (web + api + volume)
├── docker-compose.dev.yml    # live-reload overlay
├── .env.example  Makefile
├── frontend/                 # nginx image + static site
│   ├── *.html  css/  js/  assets/
│   ├── nginx.conf  Dockerfile
├── backend/                  # Spring Boot API (Maven project)
│   ├── src/ (server, auth, db, seed)  Dockerfile
├── scripts/smoke-test.sh
└── docs/PROJECT_GUIDE.md
```
