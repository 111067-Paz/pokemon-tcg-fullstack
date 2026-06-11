# Pokemon TCG Backend

## Current Status
Scaffold only. This repository contains the initial backend architecture and placeholders, not the full game logic.

## Backend Description
This backend is the single source of truth for Pokemon TCG matches based on XY rules. It is responsible for validating actions, persisting match state, and exposing HTTP and WebSocket APIs.

## Tech Stack
- Java 21
- Spring Boot 3.x
- Maven
- PostgreSQL
- Docker Compose
- Spring Data JPA
- Flyway
- Spring Validation
- Spring WebSocket with STOMP
- Springdoc OpenAPI / Swagger
- JUnit 5
- Mockito
- JaCoCo

## Run Locally
1. Start PostgreSQL:
```bash
docker compose up -d
```
2. Run tests:
```bash
mvn clean test
```
3. Start application:
```bash
mvn spring-boot:run
```

## Required Environment Variables
- `DB_HOST` (default `localhost`)
- `DB_PORT` (default `5432`)
- `DB_NAME` (default `pokemon_tcg`)
- `DB_USERNAME` (default `pokemon_user`)
- `DB_PASSWORD` (default `pokemon_password`)
- `POKEMON_TCG_API_KEY` (optional)
- `POKEMON_TCG_API_BASE_URL` (default `https://api.pokemontcg.io/v2`)

## Docker PostgreSQL
The local PostgreSQL service is defined in `docker-compose.yml` using:
- Database: `pokemon_tcg`
- User: `pokemon_user`
- Password: `pokemon_password`
- Port: `5432:5432`

## Flyway Migrations
Flyway runs automatically at startup from:
- `src/main/resources/db/migration`

## Useful URLs
- Health check: http://localhost:8080/api/health
- Swagger UI: http://localhost:8080/swagger-ui/index.html
