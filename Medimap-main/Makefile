.PHONY: init up down logs reset test dev ps
init:   ## create .env with a random JWT secret
	@test -f .env && echo ".env already exists" || (sed "s/replace-me-with-a-long-random-string/$$(openssl rand -hex 32)/" .env.example > .env && echo "created .env")
up: init ## build & start (http://localhost:8080)
	docker compose up -d --build
down:   ## stop containers (data kept)
	docker compose down
logs:   ## follow logs
	docker compose logs -f
ps:
	docker compose ps
reset:  ## stop AND wipe the database volume (re-seeds demo data)
	docker compose down -v
dev:    ## live-reload development stack
	docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
test:   ## API smoke test against a running stack
	bash scripts/smoke-test.sh http://localhost:$${WEB_PORT:-8080}/api
