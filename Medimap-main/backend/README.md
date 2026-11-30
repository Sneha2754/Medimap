# MediMap API (Spring Boot)

Drop-in replacement for the former Node.js backend: same `/api/*` paths, JSON shapes, status codes and error
messages, same env vars (`JWT_SECRET`, `PORT`, `DATA_DIR`, `TZ`, `CORS_ORIGIN`), same `db.json` format
(existing data and passwords keep working). `NODE_ENV` is replaced by `MEDIMAP_ENV` (`production` enforces a real JWT_SECRET).

    JWT_SECRET=$(openssl rand -hex 32) mvn spring-boot:run     # http://localhost:4000/api/health
    mvn package && java -jar target/medimap-api.jar
