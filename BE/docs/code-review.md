# Backend Code Review Checklist

## General
- [ ] Code is in English.
- [ ] Comments are in English.
- [ ] No Spanish names were added.
- [ ] The branch modifies only the assigned module.
- [ ] No frontend files were created.
- [ ] No unrelated code was rewritten.

## Architecture
- [ ] Controllers are thin.
- [ ] Business logic is not inside controllers.
- [ ] Services contain use case logic.
- [ ] Validators contain validation rules.
- [ ] Repositories only access persistence.
- [ ] DTOs are used for API input and output.
- [ ] JPA entities are not exposed directly.
- [ ] Mappers are used where needed.

## Game Engine
- [ ] Game Engine classes do not depend on controllers.
- [ ] Game Engine classes do not depend on repositories.
- [ ] Game Engine classes do not depend on JPA entities.
- [ ] Game Engine classes do not depend on WebSockets.
- [ ] Game Engine classes do not call external APIs.
- [ ] Game Engine uses plain Java models.

## Database
- [ ] Existing shared migrations were not rewritten.
- [ ] New migrations use PostgreSQL-compatible SQL.
- [ ] Indexes and constraints are reasonable.

## Security and Hidden Information
- [ ] Opponent hand contents are not exposed.
- [ ] Deck order is not exposed.
- [ ] Hidden Prize card contents are not exposed.
- [ ] Full internal GameState is not returned directly to clients.

## Testing
- [ ] mvn clean test passes.
- [ ] Unit tests were added for business logic.
- [ ] External APIs are mocked in tests.
- [ ] Tests have descriptive English names.
- [ ] Tests cover invalid cases, not only happy paths.

## Documentation
- [ ] README or docs were updated if behavior changed.
- [ ] TODOs are clear and actionable.
- [ ] Known limitations are documented.
