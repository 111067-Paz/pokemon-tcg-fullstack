# AGENTS.md — Pokemon TCG Project Instructions

## Project Overview
This repository contains a university project for building a digital version of Pokemon TCG.

The backend is located in:

`BE/`

Backend stack:
- Java 21
- Spring Boot 3.x
- Maven
- PostgreSQL
- Spring Data JPA
- Spring Validation
- Spring WebSocket with STOMP
- Springdoc OpenAPI / Swagger
- JUnit 5
- Mockito
- JaCoCo
- Spy

The frontend will be implemented separately and must not be created or modified unless explicitly requested.

---

## Main Rule
Everything must be written in English:
- Code
- Files
- Packages
- Classes
- Interfaces
- Methods
- Variables
- Constants
- Comments
- TODOs
- Database names
- Documentation
- Test names

Do not write code or comments in Spanish.

---

## Backend Location
All backend work must happen inside:

`BE/`

Do not create duplicate backend folders.
Do not move the backend outside `BE/`.

## Base Package
All Java code must remain under:

`BE/src/main/java/ar/edu/utn/frc/tup/piii`

## Build and Test Commands
Use these commands from inside `BE/`:

```bash
mvn clean test
mvn spring-boot:run
```

## Local URLs
Health check:

http://localhost:8080/api/health

Swagger UI:

http://localhost:8080/swagger-ui/index.html

## Backend Package
All Java code must stay under:

`ar.edu.utn.frc.tup.piii`

## Module Responsibilities
### card
Responsible for:
- Pokemon TCG API client
- Importing set xy1
- Local card cache
- Card search
- Card DTOs and mappers

The card module is the only module allowed to call pokemontcg.io.

### player
Responsible for:
- Player creation
- Player lookup
- Player listing

### deck
Responsible for:
- Deck CRUD
- Deck cards
- Deck validation
- Deck validation errors

Deck rules:
- exactly 60 cards
- max 4 copies by card name
- Basic Energy has no copy limit
- max 1 Ace Spec
- at least 1 Basic Pokemon

### match
Responsible for:
- Creating matches
- Joining matches
- Match statuses
- Match players
- Game state snapshots
- Immutable event logs

### game
Responsible for:
- Game Engine
- Game state models
- Setup
- Mulligan
- Turn management
- Rule validation
- Attack resolution
- Damage
- Knockout
- Status effects
- Victory conditions
- Safe state view model creation

The game module must not depend on persistence or WebSockets.

### websocket
Responsible for:
- STOMP endpoints
- Match topics
- Private player queues
- Real-time notifications
- Reconnection handling
- Sending safe state views only

## Layering Rules
Controllers can call services.
Services can call repositories.
Repositories access the database.
Mappers convert between DTOs, entities, and models.
Game Engine classes use plain Java models.
Game Engine classes do not call repositories.
Game Engine classes do not call controllers.
Game Engine classes do not call WebSockets.
Game Engine classes do not call external APIs.

## API Rules
Use request and response DTOs.
Do not return JPA entities from controllers.
Use validation annotations on request DTOs when appropriate.
Use clear HTTP status codes.
Use GlobalExceptionHandler for errors.

## Testing Rules
Unit tests should not require Docker or PostgreSQL.
Integration tests may use Spring Boot Test.
Do not call pokemontcg.io in automated tests.
Mock external API clients.

Before finishing any task:

```bash
mvn clean test
```

## Documentation Rules
Update documentation when adding significant behavior.

Relevant docs:
- README.md
- docs/architecture.md
- docs/ai-workflow.md
- docs/team-standards.md
- docs/backend-modules.md
- docs/final-backend-review.md

## Task Scope Rule
Each task must stay inside its assigned module.
If a task needs changes in another module, explain why before making the change.
Prefer minimal changes.
Do not rewrite unrelated code.
