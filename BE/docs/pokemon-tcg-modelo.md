# Pokémon TCG — Backend Model (Spring Boot)
> TPI — Programación III
> Stack: Java 21 · Spring Boot 3.x · PostgreSQL · WebSockets (STOMP) · JUnit · Mockito
> Base package: `ar.edu.utn.frc.tup.piii`

---

## General conventions

- All business logic lives in **Services**, never in Controllers or Entities.
- **Controllers** only receive requests, delegate to the Service, and return DTOs.
- **Entities** are JPA mappings only. No business logic.
- **DTOs** (records) are what is sent/received from the client. Never expose an Entity directly.
- **Repositories** extend `JpaRepository`. Queries only, no logic.
- **GameEngine** is the only entry point for all game logic. It is independent of transport (REST/WebSocket).
- All class names, method names, field names, and comments must be in **English** (RNF-02, code-review.md).
- The backend is the **only source of truth** at all times. The frontend is a presentation layer only (RF-03).

---

## Package structure

> Base package: `ar.edu.utn.frc.tup.piii`
> No `models` package — in-memory state lives in `services/game/`
> The `game` module must NOT depend on persistence, repositories, WebSockets, or external APIs (AGENTS.md)

```
ar.edu.utn.frc.tup.piii
│
├── common/                          ← shared constants and health endpoint
│   └── HealthController.java        GET /api/health → 200 OK
│
├── configs/                         ← Spring configuration
│   ├── WebMvcConfig.java            CORS for Angular (localhost:4200)
│   ├── WebSocketConfig.java         STOMP broker, endpoint /ws
│   ├── JpaConfig.java               @EnableJpaAuditing
│   ├── ObjectMapperConfig.java      Jackson: enums, LocalDateTime, Card polymorphism
│   └── OpenApiConfig.java           Swagger UI at /swagger-ui/index.html
│
├── controllers/                     ← thin layer, receive request, delegate to service
│   ├── CardController.java
│   ├── UserController.java
│   ├── DeckController.java
│   ├── MatchController.java
│   ├── GameStateController.java
│   └── GameActionController.java
│
├── dtos/                            ← immutable records, API contracts
│   ├── card/
│   │   ├── CardDTO.java
│   │   ├── AttackDTO.java
│   │   ├── AbilityDTO.java
│   │   └── CardSearchRequest.java
│   ├── user/
│   │   ├── CreateUserRequest.java
│   │   └── UserDTO.java
│   ├── deck/
│   │   ├── DeckRequest.java
│   │   ├── DeckResponse.java
│   │   ├── DeckSummaryDTO.java
│   │   ├── DeckCardDTO.java
│   │   └── DeckCardRequest.java
│   ├── match/
│   │   ├── CreateMatchRequest.java
│   │   ├── JoinMatchRequest.java
│   │   ├── MatchDTO.java
│   │   ├── LobbyMatchDTO.java
│   │   └── GameLogEntryDTO.java
│   └── game/                        ← game state DTOs (safe views sent to clients)
│       ├── GameStateDTO.java
│       ├── PlayerViewDTO.java
│       ├── OpponentViewDTO.java
│       ├── PokemonInPlayDTO.java
│       └── action/                  ← strongly typed action requests (Jackson polymorphism)
│           ├── GameActionRequest.java       abstract base with @JsonTypeInfo
│           ├── DrawCardRequest.java
│           ├── PlayBasicPokemonRequest.java
│           ├── EvolvePokemonRequest.java
│           ├── AttachEnergyRequest.java
│           ├── PlayItemRequest.java
│           ├── PlaySupporterRequest.java
│           ├── PlayStadiumRequest.java
│           ├── AttachToolRequest.java
│           ├── RetreatPokemonRequest.java
│           ├── UseAbilityRequest.java
│           ├── DeclareAttackRequest.java
│           └── EndTurnRequest.java
│
├── entities/                        ← JPA mapping to DB, no business logic
│   ├── Card.java                    abstract, SINGLE_TABLE inheritance (dtype discriminator)
│   ├── PokemonCard.java
│   ├── EnergyCard.java
│   ├── TrainerCard.java
│   ├── Attack.java
│   ├── Ability.java
│   ├── User.java
│   ├── Deck.java
│   ├── DeckCard.java
│   ├── Match.java
│   ├── GameLog.java
│   └── GameSnapshot.java
│
├── enums/                           ← all domain enumerations
│   ├── CardSupertype.java           POKEMON, ENERGY, TRAINER
│   ├── PokemonStage.java            BASIC, STAGE_1, STAGE_2, EX, MEGA
│   ├── EnergyType.java              FIRE, WATER, GRASS, LIGHTNING, PSYCHIC,
│   │                                FIGHTING, DARKNESS, METAL, FAIRY, DRAGON, COLORLESS
│   ├── TrainerSubtype.java          ITEM, SUPPORTER, STADIUM, POKEMON_TOOL, ACE_SPEC
│   ├── GameStatus.java              WAITING, SETUP, ACTIVE, FINISHED
│   ├── TurnPhase.java               DRAW, MAIN, ATTACK, BETWEEN_TURNS
│   ├── SpecialCondition.java        ASLEEP, BURNED, CONFUSED, PARALYZED, POISONED
│   ├── GameActionType.java          DRAW_CARD, PLAY_BASIC_POKEMON, ATTACH_ENERGY, ...
│   ├── CoinFlipResult.java          HEADS, TAILS
│   └── VictoryType.java             PRIZES, KNOCKOUT_NO_BENCH, DECK_OUT, SUDDEN_DEATH
│
├── exceptions/                      ← domain exceptions
│   ├── GlobalExceptionHandler.java  @RestControllerAdvice
│   ├── InvalidActionException.java
│   ├── GameNotFoundException.java
│   ├── DeckValidationException.java
│   ├── NotYourTurnException.java
│   ├── InsufficientEnergyException.java
│   ├── InvalidEvolutionException.java
│   ├── PlayerNotFoundException.java
│   └── MatchAlreadyFullException.java
│
├── repositories/                    ← JpaRepository, queries only
│   ├── CardRepository.java
│   ├── UserRepository.java
│   ├── DeckRepository.java
│   ├── DeckCardRepository.java
│   ├── MatchRepository.java
│   ├── GameLogRepository.java
│   └── GameSnapshotRepository.java
│
├── services/                        ← all business logic
│   ├── CardCacheService.java
│   ├── UserService.java
│   ├── DeckService.java
│   ├── MatchService.java
│   ├── MatchPlayService.java        Imperative Shell — orchestrates: load snapshot → GameEngine → save → WebSocket
│   ├── GameLogService.java
│   ├── GamePersistenceService.java  serializes GameState to JSON snapshot after each action (RF-05)
│   ├── GameStateService.java        builds safe GameStateDTO per player (hides opponent hand)
│   ├── ReconnectService.java        rebuilds GameState from latest snapshot on reconnect (RF-06)
│   │
│   └── game/                        ← in-memory game state (NOT JPA entities)
│       │                              The game module must not depend on repositories,
│       │                              WebSockets, persistence entities, or external APIs.
│       ├── GameState.java
│       ├── PlayerState.java
│       ├── PokemonInPlay.java
│       ├── TurnFlags.java
│       ├── engine/
│       │   ├── GameEngine.java      Facade — sole entry point for all game logic (RNF-04)
│       │   └── GameResult.java
│       ├── setup/
│       │   ├── GameSetupService.java
│       │   ├── MulliganService.java
│       │   └── CoinFlipService.java
│       ├── turn/
│       │   ├── TurnManager.java
│       │   ├── TurnPhaseState.java          interface — State pattern (RNF-04)
│       │   ├── DrawPhaseState.java          implements TurnPhaseState
│       │   ├── MainPhaseState.java          implements TurnPhaseState
│       │   ├── AttackPhaseState.java        implements TurnPhaseState
│       │   └── BetweenTurnsPhaseState.java  implements TurnPhaseState
│       ├── action/
│       │   ├── GameAction.java              sealed interface
│       │   ├── GameActionDispatcher.java
│       │   └── effect/                      ← Strategy pattern for card effects (RNF-04)
│       │       ├── CardEffectStrategy.java  interface
│       │       ├── HealStrategy.java
│       │       ├── SearchDeckStrategy.java
│       │       ├── DrawCardsStrategy.java
│       │       ├── EnergyRecycleStrategy.java
│       │       └── BenchDamageStrategy.java
│       ├── rule/
│       │   ├── RuleValidator.java   mandatory >90% coverage (RNF-03)
│       │   ├── ValidationResult.java
│       │   └── RuleViolation.java   enum
│       ├── attack/
│       │   ├── AttackHandler.java   abstract — Chain of Responsibility (RNF-04)
│       │   ├── AttackContext.java
│       │   ├── AttackResult.java
│       │   ├── AttackChainBuilder.java
│       │   ├── EnergyValidationHandler.java   step 1
│       │   ├── ConfusionCheckHandler.java     step 2
│       │   ├── SelectionHandler.java          step 3
│       │   ├── PreAttackHandler.java          step 4
│       │   ├── ModifierHandler.java           step 5
│       │   ├── DamageCalculationHandler.java  step 6
│       │   ├── PostDamageHandler.java         step 7
│       │   ├── KnockoutCheckHandler.java      step 8
│       │   ├── VictoryCheckHandler.java       step 9
│       │   └── EndTurnHandler.java            step 10
│       ├── damage/
│       │   ├── DamageCalculator.java  mandatory >90% coverage (RNF-03)
│       │   └── DamageContext.java
│       ├── status/
│       │   ├── StatusEffectManager.java    mandatory >90% coverage (RNF-03)
│       │   └── BetweenTurnsProcessor.java
│       ├── knockout/
│       │   ├── KnockoutService.java
│       │   └── KnockoutResult.java
│       └── victory/
│           ├── VictoryConditionChecker.java
│           ├── VictoryResult.java
│           └── VictoryType.java     enum
│
├── websocket/                       ← real-time communication layer (STOMP)
│   │                                  Depends on game module output (GameResult, events).
│   │                                  Game Engine does NOT depend on this package.
│   ├── GameWebSocketController.java @Controller — receives actions via STOMP
│   ├── WebSocketSessionManager.java tracks active sessions per match/player
│   ├── StompEventListener.java      listens SessionConnectEvent / SessionDisconnectEvent
│   ├── WebSocketEventPublisher.java converts GameResult events into STOMP messages
│   └── event/
│       ├── GameEvent.java           abstract base
│       ├── GameStateChangedEvent.java
│       ├── TurnStartEvent.java
│       ├── AttackResolvedEvent.java
│       ├── KnockoutEvent.java
│       ├── PrizeTakenEvent.java
│       ├── SpecialConditionEvent.java
│       ├── VictoryEvent.java
│       └── MulliganEvent.java
│
├── validators/                      ← deck validation rules
│   └── DeckValidatorService.java
│
└── external/                        ← pokemontcg.io client (ONLY module allowed to call the API)
    ├── PokemonTcgApiClient.java
    ├── PokemonTcgCardResponse.java  record — maps API JSON
    ├── CardMapper.java
    └── ApplicationStartupRunner.java
```

---

## MEMBER 1 — Card Catalog + API Cache
**Branch:** `feature/card-catalog-cache`

### Enums (`enums/`)

> Member 1 defines these four. All enums go in the shared `enums/` package.

```
CardSupertype   → POKEMON, ENERGY, TRAINER
PokemonStage    → BASIC, STAGE_1, STAGE_2, EX, MEGA
EnergyType      → FIRE, WATER, GRASS, LIGHTNING, PSYCHIC,
                  FIGHTING, DARKNESS, METAL, FAIRY, DRAGON, COLORLESS
TrainerSubtype  → ITEM, SUPPORTER, STADIUM, POKEMON_TOOL, ACE_SPEC
```

### Entities (`entities/`)

> All JPA entities go in the flat `entities/` package. No sub-packages per module.

**Card** *(abstract — SINGLE_TABLE inheritance)*

> **Why SINGLE_TABLE and not TABLE_PER_CLASS:** The card catalog is static (xy1 = 146 cards).
> `CardCacheService` performs cross-supertype searches (e.g. find by name regardless of type).
> With TABLE_PER_CLASS, JPA generates a UNION across 3 tables for every such query — expensive in PostgreSQL.
> SINGLE_TABLE uses a single `cards` table with a `dtype` discriminator column, making all searches
> simple single-table queries with no UNION. Trade-off: nullable columns for subtype-specific fields,
> which is acceptable given the static and small size of the catalog.

```
id              UUID            PK generated
dtype           String          discriminator column: "POKEMON", "ENERGY", "TRAINER"
apiId           String          unique id from pokemontcg.io (e.g. "xy1-1")
name            String
imageUrlSmall   String
imageUrlLarge   String
setCode         String          e.g. "xy1"
setName         String
supertype       CardSupertype
subtypes        List<String>    @ElementCollection
```

**PokemonCard** *(extends Card)*
```
hp              int
stage           PokemonStage
evolvesFrom     String          name of the base Pokemon
isEx            boolean
isMega          boolean
retreatCost     int             number of energies required to retreat
weakness        String          type (e.g. "Fire")
weaknessMult    int             always 2 in XY ruleset
resistance      String          type (e.g. "Psychic")
resistanceValue int             always -20 in XY ruleset
attacks         List<Attack>    @OneToMany cascade
abilities       List<Ability>   @OneToMany cascade
```

**Attack** *(own entity)*
```
id              Long            PK
name            String
baseDamage      int
effectText      String
energyCost      List<EnergyType> @ElementCollection
pokemonCard     PokemonCard     @ManyToOne
```

**Ability** *(own entity)*
```
id              Long            PK
name            String
abilityType     String          "Ability" or "Ancient Trait"
effectText      String
pokemonCard     PokemonCard     @ManyToOne
```

**EnergyCard** *(extends Card)*
```
energyType      EnergyType
isBasic         boolean         true = no copy limit in deck
```

**TrainerCard** *(extends Card)*
```
trainerSubtype  TrainerSubtype
effectText      String
```

### Repository (`repositories/`)

**CardRepository** → JpaRepository<Card, UUID>
```
findByApiId(String apiId)                    → Optional<Card>
findBySetCode(String setCode)                → List<Card>
findByNameContainingIgnoreCase(String name)  → List<Card>
findBySupertype(CardSupertype supertype)      → List<Card>
existsByApiId(String apiId)                  → boolean
```

### DTOs (`dtos/card/`)

**CardDTO** (record)
```
id, apiId, name, supertype, subtypes,
imageUrlSmall, imageUrlLarge, setCode, setName,
hp, stage, evolvesFrom, isEx, isMega,
retreatCost, weakness, resistance,
energyType, isBasic, trainerSubtype, effectText,
attacks: List<AttackDTO>, abilities: List<AbilityDTO>
```

**AttackDTO** (record) → `id, name, baseDamage, energyCost, effectText`

**AbilityDTO** (record) → `id, name, abilityType, effectText`

**CardSearchRequest** (record) → `setCode, name, supertype, energyType`

### Service (`services/`)

**CardCacheService**
```
loadCardsFromApi(String setCode): void
  → calls PokemonTcgApiClient
  → for each card: if not found by apiId, persist to DB
  → logs how many were imported

findAll(CardSearchRequest request): List<CardDTO>
findById(UUID id): CardDTO
```

### Controller (`controllers/`)

**CardController** → `@RestController @RequestMapping("/api/cards")`
```
POST /api/cards/import/{setCode}   → cardCacheService.loadCardsFromApi(setCode)
GET  /api/cards                    → cardCacheService.findAll(request)
GET  /api/cards/{id}               → cardCacheService.findById(id)
```

### External API (`external/`)

> This is the ONLY module allowed to call pokemontcg.io (AGENTS.md).

**PokemonTcgApiClient** → `@Component`
```
getCardsBySet(String setCode): List<PokemonTcgCardResponse>
  → GET https://api.pokemontcg.io/v2/cards?q=set.id:{setCode}&pageSize=250
```

**PokemonTcgCardResponse** (record) → maps JSON response from the API

**CardMapper** → `@Component`
```
toEntity(PokemonTcgCardResponse response): Card
  → detects supertype and creates PokemonCard, EnergyCard, or TrainerCard
```

**ApplicationStartupRunner** → `implements ApplicationRunner`
```
run(): void
  → if cards table is empty, calls loadCardsFromApi("xy1")
```

---

## MEMBER 2 — Player + Deck Base
**Branch:** `feature/player-deck-base`

### Entities (`entities/`)

**User**
```
id              Long            PK autoincrement
username        String          unique
email           String          unique
passwordHash    String
createdAt       LocalDateTime   @CreationTimestamp
role            String          "PLAYER" (extensible)
```

**Deck**
```
id              Long            PK
name            String
owner           User            @ManyToOne
isValid         boolean         default false
createdAt       LocalDateTime
updatedAt       LocalDateTime
deckCards       List<DeckCard>  @OneToMany cascade
```

**DeckCard**
```
id              Long            PK
deck            Deck            @ManyToOne
card            Card            @ManyToOne
quantity        int             max 4 (except Basic Energy: no limit — RF-04)
```

### Repositories (`repositories/`)

**UserRepository** → JpaRepository<User, Long>
```
findByUsername(String username)     → Optional<User>
findByEmail(String email)           → Optional<User>
existsByEmail(String email)         → boolean
existsByUsername(String username)   → boolean
```

**DeckRepository** → JpaRepository<Deck, Long>
```
findByOwner(User owner)                       → List<Deck>
findByOwnerAndName(User owner, String name)   → Optional<Deck>
```

**DeckCardRepository** → JpaRepository<DeckCard, Long>
```
findByDeck(Deck deck)     → List<DeckCard>
deleteByDeck(Deck deck)   → void
```

### DTOs (`dtos/user/` and `dtos/deck/`)

**CreateUserRequest** (record) → `username, email, password`

**UserDTO** (record) → `id, username, email, createdAt`

**DeckRequest** (record)
```
name: String
cards: List<DeckCardRequest>   → { cardId: UUID, quantity: int }
```

**DeckResponse** (record)
```
id, name, isValid, cardCount, createdAt,
ownerId, ownerUsername,
cards: List<DeckCardDTO>,
validationErrors: List<String>
```

**DeckCardDTO** (record) → `cardId, cardName, quantity, imageUrlSmall, supertype`

**DeckSummaryDTO** (record) → `id, name, isValid, cardCount, createdAt`

### Services (`services/`)

**UserService**
```
createUser(CreateUserRequest req): UserDTO
findById(Long id): UserDTO
findAll(): List<UserDTO>
```

**DeckService**
```
createDeck(Long userId, DeckRequest req): DeckResponse
updateDeck(Long deckId, Long userId, DeckRequest req): DeckResponse
deleteDeck(Long deckId, Long userId): void
getDeck(Long deckId): DeckResponse
listDecksByPlayer(Long userId): List<DeckSummaryDTO>
addCardsToDeck(Long deckId, List<DeckCardRequest> cards): DeckResponse
removeCardFromDeck(Long deckId, UUID cardId): DeckResponse
```

### Controllers (`controllers/`)

**UserController** → `@RestController @RequestMapping("/api/players")`
```
POST   /api/players       → userService.createUser()
GET    /api/players       → userService.findAll()
GET    /api/players/{id}  → userService.findById()
```

**DeckController** → `@RestController @RequestMapping("/api/decks")`
```
POST   /api/decks                         → deckService.createDeck()
GET    /api/decks/player/{playerId}       → deckService.listDecksByPlayer()
GET    /api/decks/{deckId}                → deckService.getDeck()
PUT    /api/decks/{deckId}                → deckService.updateDeck()
DELETE /api/decks/{deckId}                → deckService.deleteDeck()
POST   /api/decks/{deckId}/cards          → deckService.addCardsToDeck()
DELETE /api/decks/{deckId}/cards/{cardId} → deckService.removeCardFromDeck()
```

---

## MEMBER 3 — Deck Validator
**Branch:** `feature/deck-validator`

### Classes in `validators/`

**DeckValidationResult** (record)
```
valid: boolean
errors: List<String>    descriptive and actionable messages (RNF-06)
```

**DeckValidatorService** → `@Service`
```
validate(Long deckId): DeckValidationResult
  → loads Deck with its DeckCards and Cards
  → runs all checks in order
  → updates deck.isValid in DB
  → returns DeckValidationResult

checkExactly60Cards(List<DeckCard>): Optional<String>
checkMaxFourCopies(List<DeckCard>): Optional<String>
  → Basic Energy is excluded from this check (RF-04)
checkMaxOneAceSpec(List<DeckCard>): Optional<String>
checkAtLeastOneBasicPokemon(List<DeckCard>): Optional<String>
```

### Endpoint (added to DeckController from member 2)

```
GET /api/decks/{deckId}/validate → deckValidatorService.validate(deckId)
```

**Expected error messages (RNF-06 — must be descriptive and actionable):**
```
"Deck must contain exactly 60 cards. Current count: {N}."
"Card '{name}' exceeds the 4-copy limit. Current count: {N}."
"Deck cannot contain more than 1 Ace Spec card."
"Deck must contain at least 1 Basic Pokemon."
```

---

## MEMBER 4 — Match Management + Persistence
**Branch:** `feature/match-management`

### Entities (`entities/`)

**Match**
```
id              Long            PK
player1         User            @ManyToOne
player2         User            @ManyToOne nullable (joins later)
deck1           Deck            @ManyToOne
deck2           Deck            @ManyToOne nullable
status          GameStatus
createdAt       LocalDateTime
startedAt       LocalDateTime   nullable
finishedAt      LocalDateTime   nullable
updatedAt       LocalDateTime   updated on every action — used to trigger @Version bump
winnerId        Long            nullable (User.id)
version         int             @Version — optimistic locking.
                                Prevents two simultaneous actions from corrupting state.
                                On every action: MatchPlayService updates updatedAt and saves Match.
                                If two requests arrive simultaneously, the second throws
                                OptimisticLockException → caught as ConcurrentActionException (HTTP 409).
```

**GameLog** *(immutable — RF-05)*
```
id              Long            PK autoincrement
match           Match           @ManyToOne
turnNumber      int
playerId        Long
actionType      GameActionType
payload         String          JSON serialized action detail
description     String          human-readable summary
timestamp       LocalDateTime   @CreationTimestamp
```

**GameSnapshot** *(full state persistence — RF-05)*
```
id              Long            PK
match           Match           @ManyToOne
snapshotData    String          @Lob — full JSON of GameState
createdAt       LocalDateTime   @CreationTimestamp

Note: NO @Version here. GameSnapshot is INSERT-only (append-only history).
@Version on JPA works only for UPDATE, not INSERT.
Concurrency is controlled via @Version on Match instead.
```

### Enum (`enums/`)

**GameActionType**
```
DRAW_CARD, PLAY_BASIC_POKEMON, ATTACH_ENERGY, EVOLVE_POKEMON,
PLAY_ITEM, PLAY_SUPPORTER, PLAY_STADIUM, ATTACH_TOOL,
RETREAT_POKEMON, USE_ABILITY, DECLARE_ATTACK, END_TURN,
PRIZE_TAKEN, KNOCKOUT, MULLIGAN, GAME_START, GAME_END
```

### Repositories (`repositories/`)

**MatchRepository** → JpaRepository<Match, Long>
```
findByStatus(GameStatus status)                               → List<Match>
findByPlayer1OrPlayer2(User p1, User p2)                      → List<Match>
findByPlayer1OrPlayer2AndStatus(User p1, User p2, GameStatus) → Optional<Match>
```

**GameLogRepository** → JpaRepository<GameLog, Long>
```
findByMatchOrderByTimestampAsc(Match match)      → List<GameLog>
findByMatchAndTurnNumber(Match match, int turn)   → List<GameLog>
```

**GameSnapshotRepository** → JpaRepository<GameSnapshot, Long>
```
findTopByMatchOrderByCreatedAtDesc(Match match)  → Optional<GameSnapshot>
```

### DTOs (`dtos/match/`)

**CreateMatchRequest** (record) → `Long deckId`

**JoinMatchRequest** (record) → `Long deckId`

**MatchDTO** (record)
```
id, status, createdAt, startedAt,
player1Id, player1Username,
player2Id, player2Username,
winnerId
```

**LobbyMatchDTO** (record) → `id, player1Username, status, createdAt`

**GameLogEntryDTO** (record) → `turnNumber, playerId, actionType, description, timestamp`

### Services (`services/`)

**MatchService**
```
createMatch(Long userId, CreateMatchRequest req): MatchDTO
joinMatch(Long matchId, Long userId, JoinMatchRequest req): MatchDTO
getAvailableMatches(): List<LobbyMatchDTO>
getMatch(Long matchId): MatchDTO
getMatchEvents(Long matchId): List<GameLogEntryDTO>
```

**GameLogService**
```
log(Match match, int turn, Long playerId,
    GameActionType type, String payload, String description): void
findByMatch(Long matchId): List<GameLogEntryDTO>
```

**GamePersistenceService**
```
saveSnapshot(Long matchId, GameState gameState): void
  → serializes GameState to JSON and persists as GameSnapshot
  → called after every relevant action (RF-05)
getLatestSnapshot(Long matchId): Optional<String>
  → returns JSON of latest snapshot for reconnection (RF-06)
```

### Controller (`controllers/`)

**MatchController** → `@RestController @RequestMapping("/api/matches")`
```
POST  /api/matches              → matchService.createMatch()
POST  /api/matches/{id}/join    → matchService.joinMatch()
GET   /api/matches/available    → matchService.getAvailableMatches()
GET   /api/matches/{id}         → matchService.getMatch()
GET   /api/matches/{id}/events  → matchService.getMatchEvents()
```

---

## MEMBER 5 — Game Setup
**Branch:** `feature/game-setup`

> These classes live in memory during the match.
> State is persisted as JSON via `GamePersistenceService` after each relevant action (RF-05).
> The game module must NOT depend on repositories or WebSockets (AGENTS.md).

### In-memory model classes (`services/game/`)

**GameState** *(central in-memory state — NOT a JPA entity)*
```
matchId             Long
status              GameStatus
turnNumber          int
activePlayerId      Long
turnPhase           TurnPhase
player1State        PlayerState
player2State        PlayerState
stadiumCard         CardDTO         nullable — active stadium
turnFlags           TurnFlags
isFirstTurnOfGame   boolean         used to skip draw and block attack on turn 1 (RF-01b)
```

**PlayerState**
```
userId          Long
hand            List<CardDTO>
deck            Deque<CardDTO>      Stack structure — index 0 = top of deck.
                                    Use ArrayDeque<CardDTO> in implementation.
                                    peek() = look at top card.
                                    poll() = draw (removes from top).
                                    push() = place on top (e.g. after mulligan shuffle).
                                    Justification: the deck has strict order semantics —
                                    draw always takes from the top, prize cards are
                                    taken from the top after shuffle. Deque/Stack
                                    makes these operations explicit and O(1).
discardPile     List<CardDTO>
prizeCards      List<CardDTO>       6 cards face-down (RF-01a)
activePokemon   PokemonInPlay       nullable
bench           List<PokemonInPlay> max 5 (RF-01b)
mulliganCount   int                 tracks mulligans per player (RF-01a)
```

**PokemonInPlay**
```
inPlayId            UUID                unique id within the match
baseCard            CardDTO             card data
currentHp           int
damageCounters      int                 1 counter = 10 damage (RF-01c)
attachedEnergies    List<CardDTO>
attachedTool        CardDTO             nullable
conditions          Set<SpecialCondition>
turnEnteredPlay     int                 used to validate evolution restrictions (RF-01b)
isActive            boolean
```

**TurnFlags**
```
hasDrawn            boolean
hasAttachedEnergy   boolean
hasRetreated        boolean
hasPlayedSupporter  boolean
hasPlayedStadium    boolean
hasAttacked         boolean

reset(): void   → sets all flags to false at the start of each turn
```

### Services (`services/game/setup/`)

**GameSetupService**
```
setupGame(Long matchId): GameState
  → creates PlayerState for both players
  → calls shuffleDeck() for each
  → calls drawInitialHand() for each (with mulligan handling — RF-01a)
  → calls separatePrizeCards(): 6 cards from top of deck (RF-01a)
  → determines first player via coinFlipService.flip() (RF-01a)
  → returns GameState ready for SETUP → ACTIVE transition
```

**MulliganService**
```
processMulligan(PlayerState player, PlayerState opponent): void
  → if player.hand has no Basic Pokemon (RF-01a):
      log the hand reveal
      shuffle hand back into deck
      draw 7 new cards
      opponent draws +1 card per mulligan declared
      increment player.mulliganCount
      repeat until player has at least 1 Basic Pokemon
```

**CoinFlipService**
```
flip(): CoinFlipResult
  → returns HEADS or TAILS randomly
  → mockable in tests (RNF-03)
```

### Controller (`controllers/`)

**GameStateController** → `@RestController @RequestMapping("/api/game")`
```
POST /api/game/{matchId}/setup/active-pokemon
  → player chooses their Active Pokemon during setup phase
POST /api/game/{matchId}/setup/bench
  → player places up to 5 Basic Pokemon on Bench during setup phase
POST /api/game/{matchId}/setup/ready
  → player signals ready — when both are ready, match transitions to ACTIVE
GET  /api/game/{matchId}/state
  → returns safe GameStateDTO for the authenticated player
```

---

## MEMBER 6 — Turn Engine + Basic Actions
**Branch:** `feature/turn-engine-actions`

### Action classes (`services/game/action/`)

**GameAction** *(sealed interface — one record per action type)*
```
record DrawCard()
record PlayBasicPokemon(UUID cardId, int benchSlot)
record EvolvePokemon(UUID inPlayId, UUID evolutionCardId)
record AttachEnergy(UUID energyCardId, UUID targetInPlayId)
record PlayItem(UUID cardId, UUID targetId)
record PlaySupporter(UUID cardId, UUID targetId)
record PlayStadium(UUID cardId)
record AttachTool(UUID toolCardId, UUID targetInPlayId)
record RetreatPokemon(List<UUID> energiesToDiscard, UUID benchPokemonId)
record UseAbility(UUID inPlayId, String abilityName, UUID targetId)
record DeclareAttack(String attackName)
record EndTurn()
```

**GameActionRequest** *(polymorphic DTO — strongly typed via Jackson)*

> **Why not `Map<String, Object>`:** Using a raw map destroys type safety in the backend
> and produces very poor Swagger/OpenAPI documentation (a mandatory deliverable — RNF-02).
> Instead, Jackson's `@JsonTypeInfo` + `@JsonSubTypes` deserializes each action directly
> into its concrete typed class based on the `actionType` discriminator field.
> This avoids manual map parsing and makes the API contract explicit and documented.

```java
// Base class — Jackson discriminator on "actionType" field
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "actionType")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DrawCardRequest.class,        name = "DRAW_CARD"),
        @JsonSubTypes.Type(value = PlayBasicPokemonRequest.class, name = "PLAY_BASIC_POKEMON"),
        @JsonSubTypes.Type(value = EvolvePokemonRequest.class,   name = "EVOLVE_POKEMON"),
        @JsonSubTypes.Type(value = AttachEnergyRequest.class,    name = "ATTACH_ENERGY"),
        @JsonSubTypes.Type(value = PlayItemRequest.class,        name = "PLAY_ITEM"),
        @JsonSubTypes.Type(value = PlaySupporterRequest.class,   name = "PLAY_SUPPORTER"),
        @JsonSubTypes.Type(value = PlayStadiumRequest.class,     name = "PLAY_STADIUM"),
        @JsonSubTypes.Type(value = AttachToolRequest.class,      name = "ATTACH_TOOL"),
        @JsonSubTypes.Type(value = RetreatPokemonRequest.class,  name = "RETREAT_POKEMON"),
        @JsonSubTypes.Type(value = UseAbilityRequest.class,      name = "USE_ABILITY"),
        @JsonSubTypes.Type(value = DeclareAttackRequest.class,   name = "DECLARE_ATTACK"),
        @JsonSubTypes.Type(value = EndTurnRequest.class,         name = "END_TURN")
})
abstract class GameActionRequest { }
```

**Concrete request types (all in `dtos/game/action/`):**
```
DrawCardRequest          → (no fields)
PlayBasicPokemonRequest  → cardId: UUID, benchSlot: int
EvolvePokemonRequest     → inPlayId: UUID, evolutionCardId: UUID
AttachEnergyRequest      → energyCardId: UUID, targetInPlayId: UUID
PlayItemRequest          → cardId: UUID, targetId: UUID (nullable)
PlaySupporterRequest     → cardId: UUID, targetId: UUID (nullable)
PlayStadiumRequest       → cardId: UUID
AttachToolRequest        → toolCardId: UUID, targetInPlayId: UUID
RetreatPokemonRequest    → energiesToDiscard: List<UUID>, benchPokemonId: UUID
UseAbilityRequest        → inPlayId: UUID, abilityName: String, targetId: UUID (nullable)
DeclareAttackRequest     → attackName: String
EndTurnRequest           → (no fields)
```

### Card effect strategies (`services/game/action/effect/`)

**CardEffectStrategy** *(interface — Strategy pattern — RNF-04)*

> **Why an explicit Strategy interface:**
> Trainer cards and Pokemon abilities break the base rules (e.g. heal 60 HP, search the deck,
> deal bench damage). Without Strategy, `GameActionDispatcher` becomes a massive switch
> that handles every card effect — untestable and unmaintainable.
> Each concrete Strategy encapsulates one effect. `GameActionDispatcher` resolves the
> correct strategy for each card via `CardEffectStrategyResolver` and executes it.
> Adding a new card effect = adding one new class, touching nothing else.

```java
interface CardEffectStrategy {
    void execute(GameState state, Long playerId, CardDTO card);
    boolean supports(CardDTO card);   // used by the resolver to find the right strategy
}
```

**Concrete strategies (examples — one class per distinct effect type):**
```
HealStrategy              → restores HP to a target Pokemon
SearchDeckStrategy        → searches the deck for a card matching criteria
DrawCardsStrategy         → draws N cards from the deck
EnergyRecycleStrategy     → retrieves energy cards from discard pile
BenchDamageStrategy       → deals damage to all Bench Pokemon
ShuffleHandStrategy       → shuffles hand back into deck and draws N new cards
EnergyAccelerationStrategy → attaches extra energy from hand or deck
```

**CardEffectStrategyResolver** → `@Component`
```
resolve(CardDTO card): CardEffectStrategy
  → iterates registered strategies
  → returns the first one where supports(card) is true
  → throws InvalidActionException if no strategy found for the card
```

**GameActionDispatcher** → `@Component`
```
dispatch(GameState state, Long playerId, GameAction action): GameResult
  → for PLAY_ITEM / PLAY_SUPPORTER / PLAY_STADIUM / USE_ABILITY:
      cardEffectStrategyResolver.resolve(card).execute(state, playerId, card)
  → for all other actions: delegates to the specific handler method
```

### Turn classes (`services/game/turn/`)

**TurnPhaseState** *(interface — State pattern — RNF-04)*

> **Why a pure State pattern and not a switch on TurnPhase enum:**
> The TPI explicitly requires the State pattern (RNF-04). With a plain enum, all phase logic
> ends up in a giant switch inside `RuleValidator` or `GameEngine`, making both classes
> impossible to maintain and hard to test in isolation.
> Each `TurnPhaseState` implementation encapsulates exactly which actions are valid
> in that phase — the `RuleValidator` simply delegates to the current phase state,
> and adding a new phase never requires touching existing classes.

```java
interface TurnPhaseState {
    boolean canDraw();
    boolean canPlayBasicPokemon();
    boolean canEvolve();
    boolean canAttachEnergy();
    boolean canPlayTrainer();
    boolean canRetreat();
    boolean canUseAbility();
    boolean canAttack();
    boolean canEndTurn();
    TurnPhase getPhase();
}
```

**Concrete implementations:**
```
DrawPhaseState
  → canDraw(): true
  → all others: false
  → transitions to MAIN after draw is executed

MainPhaseState
  → canPlayBasicPokemon(): true
  → canEvolve(): true
  → canAttachEnergy(): true (if not already attached this turn)
  → canPlayTrainer(): true (with supporter/stadium limits)
  → canRetreat(): true (if not already retreated this turn)
  → canUseAbility(): true
  → canAttack(): true (triggers transition to ATTACK phase)
  → canDraw(): false

AttackPhaseState
  → canAttack(): true (executes and then transitions to BETWEEN_TURNS)
  → all others: false

BetweenTurnsPhaseState
  → all player actions: false
  → processed automatically by BetweenTurnsProcessor
  → transitions to DRAW of next player when done
```

**TurnManager** → `@Component`
```
currentPhaseState(GameState state): TurnPhaseState
  → returns the correct TurnPhaseState implementation for state.turnPhase

startTurn(GameState state): void
  → sets phase to DRAW
  → if first turn of the starting player: skip draw (RF-01b), go directly to MAIN

endTurn(GameState state): void
  → switches activePlayerId
  → increments turnNumber
  → resets turnFlags
  → transitions to BETWEEN_TURNS

advancePhase(GameState state, TurnPhase next): void

isFirstTurnOfGame(GameState state): boolean
```

### Rule validation (`services/game/rule/`)

**RuleValidator** → `@Component` *(mandatory >90% test coverage — RNF-03)*
```
validateAction(GameState state, Long playerId, GameAction action): ValidationResult
  → delegates to specific methods by action type

validateDrawCard(GameState state, Long playerId): ValidationResult
validatePlayBasicPokemon(GameState state, PlayBasicPokemon action): ValidationResult
validateEvolvePokemon(GameState state, EvolvePokemon action): ValidationResult
  → cannot evolve on the turn the Pokemon entered play (RF-01b)
  → cannot evolve on the player's first turn (RF-01b)
  → Special Conditions are removed on evolution (RF-01e)
validateAttachEnergy(GameState state, AttachEnergy action): ValidationResult
  → only 1 energy attachment per turn (RF-01b)
validatePlayTrainer(GameState state, GameAction action): ValidationResult
  → only 1 Supporter per turn (RF-01b)
  → only 1 Stadium per turn (RF-01b)
validateRetreat(GameState state, RetreatPokemon action): ValidationResult
  → only 1 retreat per turn (RF-01b)
  → Special Conditions are removed on retreat (RF-01e)
validateUseAbility(GameState state, UseAbility action): ValidationResult
validateDeclareAttack(GameState state, Long playerId): ValidationResult
  → cannot attack on the starting player's first turn (RF-01b)
```

**ValidationResult** (record)
```
valid: boolean
errorCode: String    from RuleViolation enum
message: String      descriptive and actionable message for the frontend (RNF-06)
```

**RuleViolation** (enum)
```
NOT_YOUR_TURN, WRONG_PHASE, ALREADY_ATTACHED_ENERGY,
ALREADY_RETREATED, ALREADY_PLAYED_SUPPORTER, ALREADY_PLAYED_STADIUM,
BENCH_FULL, CANNOT_EVOLVE_YET, CANNOT_EVOLVE_FIRST_TURN,
CANNOT_ATTACK_FIRST_TURN, DECK_EMPTY, INSUFFICIENT_ENERGY,
ACTIVE_POKEMON_REQUIRED, BENCH_POKEMON_REQUIRED
```

### Game result

**GameResult** *(plain class — not a Spring bean)*
```
success: boolean
message: String
updatedGameState: GameState
events: List<GameEvent>
validationErrors: List<String>
```

### WebSocket controller (`websocket/`)

**GameWebSocketController** → `@Controller`
```
@MessageMapping("/game/{matchId}/action")
handleAction(GameActionRequest req, Principal principal): void
  → validates it is the player's turn
  → maps GameActionRequest payload to the correct GameAction
  → calls GameEngine.executeAction()
  → passes GameResult events to WebSocketEventPublisher
```

---

## MEMBER 7 — Combat Rules Engine
**Branch:** `feature/combat-rules-engine`

### Chain of Responsibility — Attack chain (`services/game/attack/`)

> Exact 10-step resolution order per RF-01c and game-rules-contract.md.

**AttackContext** *(flows through the entire chain)*
```
gameState           GameState
attacker            PokemonInPlay
defender            PokemonInPlay
attack              AttackDTO
calculatedDamage    int             updated at each step
coinFlipResults     List<CoinFlipResult>
isCancelled         boolean
cancelReason        String
postEffects         List<AttackEffect>
```

**AttackHandler** *(abstract)*
```
next: AttackHandler
handle(AttackContext ctx): AttackResult
  → executes step logic, then calls next.handle(ctx) if not cancelled
setNext(AttackHandler next): AttackHandler
```

**10-step attack resolution chain (RF-01c + game-rules-contract.md):**
```
Step 1  — EnergyValidationHandler     validates required energy on Active Pokemon
Step 2  — ConfusionCheckHandler       if Confused: flip coin
                                        HEADS → continue
                                        TAILS → 3 damage counters on attacker, cancel attack
Step 3  — SelectionHandler            collects target selections required by the attack
Step 4  — PreAttackHandler            executes pre-attack coin flips and requirements
Step 5  — ModifierHandler             applies previous-turn opponent effects that modify/cancel
Step 6  — DamageCalculationHandler    calculates and applies damage (delegates to DamageCalculator)
Step 7  — PostDamageHandler           applies post-damage effects (conditions, discards, bench damage, healing)
Step 8  — KnockoutCheckHandler        checks and processes knockouts after damage (RF-01d)
Step 9  — VictoryCheckHandler         checks all victory conditions after knockouts (RF-01f)
Step 10 — EndTurnHandler              ends the turn automatically after attack (RF-01b)
```

**AttackChainBuilder** → `@Component`
```
buildChain(): AttackHandler
  → assembles all 10 handlers in correct order and returns the first
```

**AttackResult**
```
damageDealt: int
cancelled: boolean
cancelReason: String
conditionsApplied: List<SpecialCondition>
knockoutsOccurred: List<PokemonInPlay>
victoryResult: VictoryResult    nullable
```

### Damage Calculator (`services/game/damage/`)

**DamageCalculator** → `@Component` *(mandatory >90% test coverage — RNF-03)*

> Exact calculation order per RF-01c and game-rules-contract.md:

```
calculate(AttackContext ctx): int
  1. base damage from the attack card
  2. attacker modifiers (+/-)
  3. apply defender Weakness (× 2)
  4. apply defender Resistance (− 20)
  5. defender modifiers (+/-)
  6. final minimum is 0   ← applied LAST, after all modifiers
  → updates ctx.calculatedDamage
  → converts to damage counters: 1 counter per 10 damage points
```

**DamageContext** (record) → `attacker, defender, baseDamage, modifiers`

### Knockout (`services/game/knockout/`)

**KnockoutService** → `@Component`
```
checkAndProcessKnockouts(GameState state): List<KnockoutResult>
  → for each Pokemon in play:
      if damageCounters * 10 >= currentHp → knocked out (RF-01d)
      → send Pokemon and all attached cards to discard pile
      → opponent takes 1 Prize card (or 2 if knocked out Pokemon is EX) (RF-01d, RF-02)
      → if owner has no Pokemon on Bench to replace → owner loses (RF-01d)

isPokemonKnockedOut(PokemonInPlay p): boolean
```

**KnockoutResult** (record)
```
knockedOutPokemon: PokemonInPlay
ownerPlayerId: Long
prizesToAward: int              1 normally, 2 if EX (RF-02)
requiresBenchReplacement: boolean
```

### Special Conditions (`services/game/status/`)

**StatusEffectManager** → `@Component` *(mandatory >90% test coverage — RNF-03)*
```
applyCondition(PokemonInPlay pokemon, SpecialCondition condition): void
  → ASLEEP / CONFUSED / PARALYZED are mutually exclusive:
      newest replaces the previous one (RF-01e)
  → BURNED and POISONED are independent:
      can coexist with each other and with any other condition (RF-01e)

removeCondition(PokemonInPlay pokemon, SpecialCondition condition): void

removeAllConditions(PokemonInPlay pokemon): void
  → called when Pokemon retreats or evolves (RF-01e)

processAllConditions(GameState state): void
  → processes in fixed order (RF-01e):
      1. POISONED  → +1 damage counter (no coin flip)
      2. BURNED    → flip coin: TAILS → +2 damage counters
      3. ASLEEP    → flip coin: HEADS → remove ASLEEP; TAILS → remains ASLEEP
      4. PARALYZED → removed automatically (no coin flip)
```

**BetweenTurnsProcessor** → `@Component`
```
process(GameState state): void
  → statusEffectManager.processAllConditions(state)   fixed order (RF-01e)
  → knockoutService.checkAndProcessKnockouts(state)
  → victoryConditionChecker.check(state)
  → turnManager.endTurn(state)
```

### Victory (`services/game/victory/`)

**VictoryConditionChecker** → `@Component`
```
check(GameState state): Optional<VictoryResult>
  → checkPrizesWin(state)       player takes last Prize card (RF-01f)
  → checkKnockoutWin(state)     opponent has no Pokemon in play (RF-01f)
  → checkDeckOutWin(state)      player must draw but deck is empty (RF-01f)
  → checkSuddenDeath(state)     both conditions triggered simultaneously:
                                  new match with 1 Prize card each (RF-01f)
```

**VictoryResult** (record)
```
winnerId: Long
loserId: Long
condition: VictoryType
```

---

## SHARED — GameEngine Facade
> Built by Member 6. Used only by MatchPlayService.
> Does NOT depend on repositories, WebSockets, persistence services, or external APIs (AGENTS.md, RNF-04).
>
> **Functional Core / Imperative Shell pattern:**
> GameEngine is the "functional core" — it receives a state, computes a new state and returns it.
> It does NOT know that a database exists. It does NOT save anything.
> MatchPlayService is the "imperative shell" — it handles all I/O: load from DB, call engine, save to DB, publish via WebSocket.
> This makes GameEngine 100% unit-testable without mocking any repository or persistence service.

### `services/game/engine/`

**GameEngine** → `@Component` *(Functional Core — RNF-04)*
```
processAction(GameState currentState, Long playerId, GameAction action): GameResult
  → ruleValidator.validateAction(currentState, playerId, action)
  → if invalid: returns GameResult(success=false, validationErrors) — state unchanged
  → gameActionDispatcher.dispatch(currentState, playerId, action) — mutates state
  → victoryConditionChecker.check(currentState)
  → returns GameResult(success=true, updatedState=currentState, events)
  → never calls any repository, persistence service, WebSocket, or external API
```

**GameResult** *(plain class — returned by GameEngine)*
```
success: boolean
updatedState: GameState       the new state after the action
events: List<GameEvent>       events generated during this action
validationErrors: List<String>
message: String
```

---

## SHARED — MatchPlayService (Imperative Shell)
> Built by Member 6. This is the orchestrator that connects the pure GameEngine to the real world.
> Called by GameWebSocketController and GameActionController.
> Handles all I/O: load snapshot → call engine → save snapshot → publish WebSocket events.

### `services/`

**MatchPlayService** → `@Service` *(Imperative Shell)*
```
handleAction(Long matchId, Long playerId, GameActionRequest request): GameResult
  → maps GameActionRequest to GameAction (sealed interface)
  → latestJson = gamePersistenceService.getLatestSnapshot(matchId)
  → currentState = objectMapper.readValue(latestJson, GameState.class)
  → result = gameEngine.processAction(currentState, playerId, action)
  → if result.success:
      match.setUpdatedAt(now())         ← forces @Version bump on Match (optimistic lock)
      matchRepository.save(match)       ← triggers OptimisticLockException if concurrent
      gamePersistenceService.saveSnapshot(matchId, result.updatedState)
      gameLogService.log(...)
      webSocketEventPublisher.publish(matchId, result.updatedState, result.events)
  → returns result
```

---

## WebSocket layer (`websocket/`)

> This package depends on the game module output (GameResult, events).
> The game module must NOT depend on this package (AGENTS.md isolation rule).

**WebSocketEventPublisher** → `@Component`
```
publish(Long matchId, List<GameEvent> events): void
  → for GameStateChangedEvent: sends a safe view to each player separately
      /topic/game/{matchId}/player1   ← includes own hand
      /topic/game/{matchId}/player2   ← includes own hand
  → for other events: /topic/game/{matchId}/events
```

**WebSocketSessionManager** → `@Component`
```
sessions: Map<String matchId, Map<String playerId, WebSocketSession>>
registerSession(matchId, playerId, session): void
removeSession(matchId, playerId): void
isConnected(matchId, playerId): boolean
```

**StompEventListener** → `@Component`
```
listens SessionConnectEvent and SessionDisconnectEvent
→ updates WebSocketSessionManager on connect/disconnect
→ on reconnect: calls ReconnectService and sends latest safe state to player (RF-06)
```

### WebSocket events (`websocket/event/`)

**GameEvent** *(abstract)*
```
matchId: Long
timestamp: LocalDateTime
eventType: String
```

**Implementations:**
```
GameStateChangedEvent   → payload: safe GameStateDTO per player (own hand visible, opponent hidden)
TurnStartEvent          → payload: playerId, turnNumber
AttackResolvedEvent     → payload: attacker, defender, damage dealt, effects applied
KnockoutEvent           → payload: knocked out Pokemon, prizes awarded (1 or 2)
PrizeTakenEvent         → payload: playerId, prizes remaining
SpecialConditionEvent   → payload: affected Pokemon, condition applied or removed
VictoryEvent            → payload: winnerId, loserId, VictoryType
MulliganEvent           → payload: player who mulliganed, extra cards drawn by opponent
```

---

## Game state DTOs (`dtos/game/`)

> Safe views — never expose hidden information (RNF-05, architecture.md).

**GameStateDTO** (record)
```
matchId, status, turnPhase, activePlayerId, turnNumber,
myView: PlayerViewDTO,
opponentView: OpponentViewDTO,
stadiumCard: CardDTO,
recentEvents: List<GameLogEntryDTO>
```

**PlayerViewDTO** (record)
```
userId, username,
activePokemon: PokemonInPlayDTO,
bench: List<PokemonInPlayDTO>,
hand: List<CardDTO>,        ← own hand, fully visible
deckSize: int,              ← count only, order hidden (RNF-05)
prizesRemaining: int,       ← count only, contents hidden until revealed (RNF-05)
discardPile: List<CardDTO>
```

**OpponentViewDTO** (record)
```
userId, username,
activePokemon: PokemonInPlayDTO,
bench: List<PokemonInPlayDTO>,
handSize: int,              ← count only, NEVER card contents (RNF-05)
deckSize: int,
prizesRemaining: int
```

**PokemonInPlayDTO** (record)
```
inPlayId, baseCard: CardDTO,
currentHp, maxHp, damageCounters,
attachedEnergies: List<CardDTO>,
attachedTool: CardDTO,
conditions: Set<SpecialCondition>,
turnsInPlay: int
```

---

## Exceptions (`exceptions/`)

```
GlobalExceptionHandler       @RestControllerAdvice — handles all exceptions centrally

InvalidActionException       RuntimeException — illegal action            HTTP 400
GameNotFoundException        RuntimeException — match not found           HTTP 404
DeckValidationException      RuntimeException — invalid deck with errors  HTTP 422
NotYourTurnException         RuntimeException — action out of turn        HTTP 403
InsufficientEnergyException  extends InvalidActionException               HTTP 400
InvalidEvolutionException    extends InvalidActionException               HTTP 400
PlayerNotFoundException      RuntimeException                             HTTP 404
MatchAlreadyFullException    RuntimeException                             HTTP 409
ConcurrentActionException    RuntimeException — wraps OptimisticLockException
                               triggered when two simultaneous actions collide
                               client should retry the action              HTTP 409
```

---

## Test coverage requirements (RNF-03 — mandatory, not optional)

| Component | Minimum coverage |
|-----------|-----------------|
| Global project | 80% |
| RuleValidator | 90% |
| DamageCalculator | 90% |
| StatusEffectManager | 90% |

**Mandatory integration tests must cover (RNF-03):**
- Full match from start to finish
- Multiple mulligans
- Evolution
- Knockout
- Victory

**Mandatory E2E test must cover (RNF-03):**
- Create deck → join match → execute one complete turn

---

## Responsibility summary by layer

| Layer | Responsibility | Who touches it |
|-------|---------------|----------------|
| Entity | JPA mapping to DB. No logic. | All (each their own entities) |
| Repository | JPA queries. No logic. | All (each their own repos) |
| Service | All business logic | All (each their own services) |
| services/game | In-memory game state + engine | Members 5, 6, 7 |
| GameEngine | Orchestrates the match | Member 6 (coordinated with 5 and 7) |
| REST Controller | Receives request, returns DTO | All (each their own endpoints) |
| websocket/ | Real-time STOMP communication | Member 6 |
| DTO | API contracts. Immutable records. | All |
| websocket/event | Real-time event notifications | Members 6 and 7 |

---

## Recommended merge order

```
1. feature/card-catalog-cache       (Member 1)
2. feature/player-deck-base         (Member 2)
3. feature/deck-validator           (Member 3) — needs cards well modeled
4. feature/match-management         (Member 4) — needs User and Deck
5. feature/game-setup               (Member 5) — needs Match and game models
6. feature/turn-engine-actions      (Member 6) — needs GameState ready
7. feature/combat-rules-engine      (Member 7) — needs Turn Engine
```

**Can work in parallel from day 1:**
- Members 1 and 2 are independent from each other
- Member 4 can start Match structure without waiting for full Deck
- Member 5 can define GameState / PlayerState / PokemonInPlay models in parallel
- Member 6 can define enums and empty Turn Engine classes while waiting for GameState
- Member 7 can implement DamageCalculator and StatusEffectManager in full isolation — no external dependencies needed