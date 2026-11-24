<p align="center"> <img src="./BE/docs/assets/images/pokemon-tcg.png" alt="Pokemon TCG"/> </p>

# Pokémon Trading Card Game — Plataforma Multijugador en Tiempo Real

Versión digital **full-stack** del **Pokémon Trading Card Game (set XY1)** con partidas multijugador en tiempo real, motor de reglas **backend-authoritative**, Pokédex interactiva, Deck Builder con validación oficial, sistema de ranking global e historial de partidas.

Desarrollado en un equipo de **6 integrantes** como Trabajo Práctico Integrador de **Programación III** en la Tecnicatura Universitaria en Programación (**UTN — Facultad Regional Córdoba**).

---

## Stack Tecnológico

| Capa | Tecnologías |
| --- | --- |
| **Backend (`BE/`)** | Java 21, Spring Boot 4.0, Maven, Spring WebMVC, Spring Data JPA (Hibernate + Specifications), Spring Security + JJWT, Spring WebSocket (STOMP / SockJS), Spring Cache, Spring Validation, Springdoc OpenAPI (Swagger), ModelMapper, Lombok. |
| **Base de Datos y Migraciones** | PostgreSQL (Neon Serverless), H2 en memoria (tests), Flyway (`V1`–`V8`). |
| **Frontend (`FE/`)** | Angular 20 (Standalone Components, Signals, `NgOptimizedImage`, Lazy Loading), TypeScript 5.9, Tailwind CSS v4, RxJS, `@stomp/stompjs`, `sockjs-client`. |
| **Testing y Calidad** | JUnit 5, Mockito, Spring Boot Test (`@WebMvcTest` / integración), JaCoCo (gates automáticos ≥ 80 % global / ≥ 90 % componentes críticos), Playwright (E2E contra servidores reales sin mocks), Jasmine/Karma. |
| **Integración Externa** | Pokémon TCG API v2 (`pokemontcg.io`, set `xy1`) con caché local en PostgreSQL y retry acotado ante timeouts/5xx. |

---

## Arquitectura Destacada

- **Backend como única fuente de verdad:** Todas las reglas del juego, validaciones de turno, cálculo de daño, condiciones especiales y resolución de victoria se ejecutan en el servidor; el frontend solo proyecta vistas seguras por jugador (`PlayerViewDTO` / `OpponentViewDTO`) protegiendo información oculta (`RNF-05`).
- **Aislamiento del Motor de Juego (`services/game/`):** Separado de controllers, persistencia, WebSockets y API externa, modelado con patrones de diseño:
  - **Facade:** `GameEngine` como único punto de entrada.
  - **State:** `TurnPhaseState` (`DRAW`, `MAIN`, `ATTACK`, `BETWEEN_TURNS`).
  - **Chain of Responsibility:** Cadena de resolución de ataques en 10 etapas.
  - **Strategy:** Efectos de cartas/habilidades y ataques de cambio forzado.
  - **Specifications + Registry:** Búsqueda combinable de cartas en SQL sin intersecciones en memoria.
- **Persistencia y Concurrencia:** Snapshots JSON por acción + logs de auditoría inmutables (`game_snapshots`, `game_logs`) con **Optimistic Locking (`@Version`)**, manejo de conflictos `409 Conflict` vía cola privada `/user/queue/errors` y aislamiento transaccional de la publicación WebSocket.

---

## Mi Rol y Contribuciones Clave (`111067-Paz`)

En este proyecto lideré la **integración técnica del equipo**, el diseño del **catálogo y persistencia (Flyway/PostgreSQL)**, la evolución de reglas del **motor en tiempo real**, los principales módulos de **interfaz en Angular** y el **endurecimiento de seguridad, resiliencia y calidad** (**109 commits propios**, ~40 % del desarrollo del equipo).

### Entregas verificables (enlaces directos a los commits)

| Fecha | Área | Qué construí / Problema resuelto | Commit |
| --- | --- | --- | --- |
| 2026-05-05 | Backend / DB | Modelado de cartas con herencia JPA `SINGLE_TABLE`, integración con `pokemontcg.io`, caché local y migración inicial `V1`. | [`de3f79a`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/de3f79a7d42ba1c67a093857e367a7c78442ad92) |
| 2026-05-22 | Rendimiento / Tests | Eliminación de **N+1** en carga de catálogo (batch `findBySetCode`/`saveAll` transaccional), H2 para tests y `@WebMvcTest`. | [`378ccd9`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/378ccd930c8e9a4aefcb1412c6704a4fa9a15e4e) |
| 2026-05-28 | Frontend | Pokédex accesible (HTML semántico + WAI-ARIA + WCAG AA), filtros reactivos y modal de detalle. | [`083ae37`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/083ae37c0fb58cb44fee6d9f5ef5515caf6b07d1) |
| 2026-06-01 | Arquitectura BE | Refactor de búsqueda dinámica hacia **Spring Data JPA Specifications + patrón Registry** (100 % cobertura). | [`cd019da`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/cd019da4bbccfc46351c9493c3ecec8a6976a471) |
| 2026-06-06 | Base de Datos | Consolidación de esquema `V1__initial_schema.sql`, corrección de N+1 y migración de Neon PostgreSQL a `sa-east-1`. | [`9f48a40`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/9f48a406e9061b872056e748a9036f8ee4fc5034) · [`e4b6ae4`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/e4b6ae4901f23a9301fdfbc343eb3da1dc620232) |
| 2026-06-12 | Frontend | Home, NotFoundPage y **Dashboard con carrusel 3D accesible** responsive y scroll con rueda. | [`91e5de3`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/91e5de3e6ab749e6ab65e9b30b13e1e2bcd9b34e) · [`fc9a40c`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/fc9a40c59947f7def0ec8362be12be36e4040050) |
| 2026-06-21 | Motor / VFX | Efectos de estado en `PostDamageHandler`, `UseAbility` end-to-end, fix de bucle de redirección post-partida y **`ParticleEngine` con object pooling**. | [`38113b9`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/38113b995922444273a3f85cf8fec95376a3d3e9) · [`6794c4c`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/6794c4cc482f560a2be4f25e93804f762eac5d99) · [`8aaa4cb`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/8aaa4cb017b4ec6343cc30a97ff03e8989080a82) |
| 2026-06-22 | Patrones | Encapsulación de ataques de cambio forzado mediante **Strategy Pattern**. | [`30734f1`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/30734f111dd3c6d6a9b0c15aa5682387da9ec249) |
| 2026-06-24 | Motor / Flyway | **Setup interactivo por etapas** (`COIN_FLIP_PENDING`, `MULLIGAN_PENDING`, `SETUP_PLACEMENT`, migración `V4`) y acción real `SURRENDER`. | [`b689bde`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/b689bde0531e7e2cb0fe68c9e91732750292815d) · [`a94e513`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/a94e5134320ccf11d135ba33a70277b801e3ef3e) |
| 2026-06-25 | Reglas / FE | Habilidad pasiva *Forest's Curse* (Trevenant), descartes de energía/debilidad dinámica y eliminación de simulación offline en cliente. | [`d6faad6`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/d6faad6fd99f36930add538542c55ea00fc6847a) · [`589a1a9`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/589a1a9772603941dfaa468a157eefa7491aaefa) · [`e8a921c`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/e8a921cf4cc082ab2802d2f7e86362a440b9e2c8) |
| 2026-06-26 | Calidad / JaCoCo | Gates **JaCoCo** (≥ 80 % global, ≥ 90 % en `RuleValidator`/`DamageCalculator`/`StatusEffectManager`, 100 % en `engine`) + tests de integración y corrección de reglas. | [`61f9a6e`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/61f9a6e2513243cfe4b7337916c690c95d7ade95) · [`e501ef2`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/e501ef2f9ecae6d531d26186ffe76bd3293c78fc) |
| 2026-06-26 | Resiliencia / DB | Semántica HTTP 400 vs 404, retry acotado en `PokemonTcgApiClient`, **aislamiento transaccional de publicación WS** y FKs `ON DELETE CASCADE` (`V5`). | [`a95295f`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/a95295f4ade529da1af2a102a9e0ddcf19bf8281) |
| 2026-06-26 | Concurrencia / E2E | Manejo de `409 Conflict` (Optimistic Locking) por cola privada `/user/queue/errors` + **suite E2E Playwright contra servidores reales sin mocks**. | [`3ab01e8`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/3ab01e889a7665e2edf95068293ccab1b9ce2edd) · [`96d5bb8`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/96d5bb80227c496a0eff4e71cac31bed14a98d4d) · [`53fd4df`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/53fd4dfe6e4d52818c275185a3866712fd8e9e7f) |
| 2026-06-26 | Seguridad | Mulligan en paralelo, WebSocket autenticado y **externalización fail-fast de secretos DB/JWT**. | [`985be45`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/985be455e75125266cc6f1e5edf6941e6140b2f4) · [`86ec335`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/86ec335b30848e9f2bef8c20fc80f87a11c45d93) |
| 2026-06-27 | Seguridad / Stats | Cierre de **fuga de información oculta (`RNF-05`)**, resolución de colisión Flyway (`V5`→`V6`), módulo de **Ranking e Historial** (`V7` + vista Angular) y `NgOptimizedImage`. | [`29b3966`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/29b39666fda8785be067a464e68d1bf98a1772d4) · [`7390796`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/739079616824922f38b058fdbfc3208f2ab4c1ec) · [`948033d`](https://github.com/111067-Paz/pokemon-tcg-fullstack/commit/948033db0f9de13ffcb002a9b42279c84515766f) |

---

## Ejecución Local

### 1. Configuración de variables de entorno (`.env`)
Copia `.env.example` a `.env` en la raíz del repositorio (o dentro de `BE/`) y completa tus credenciales locales. Spring Boot importa `.env` automáticamente y `.gitignore` impide commitearlo:

```bash
cp .env.example .env
```

Variables requeridas:
- `SPRING_DATASOURCE_URL` — JDBC URL de PostgreSQL (Neon o local)
- `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` — credenciales de BD
- `JWT_SECRET` — clave en Base64 de al menos 256 bits
- `CORS_ALLOWED_ORIGINS` — orígenes permitidos para REST y WebSockets (por defecto `http://localhost:4200`)

### 2. Backend (`BE/`)
```bash
cd BE
mvn clean test         # Ejecuta la suite JUnit 5 + Mockito (H2 en memoria)
mvn spring-boot:run    # Levanta la API en http://localhost:8080 (Swagger en /swagger-ui.html)
```

### 3. Frontend (`FE/`)
```bash
cd FE
npm install
npm start              # Levanta Angular en http://localhost:4200 con proxy hacia :8080
npm run e2e            # Ejecuta la suite E2E con Playwright (requiere BE y FE activos)
```

---

## Créditos y Nota de Privacidad

Proyecto grupal desarrollado junto a 5 compañeros de la **UTN — Facultad Regional Córdoba** (Programación III, 2026). Para esta publicación pública de portfolio se conservaron intactos todos los commits y fechas originales del proyecto, saneando credenciales de entrega y anonimizando los correos de terceros en el historial de Git por respeto a su privacidad.

<p align="center"> <img src="./BE/docs/assets/images/UTN-FRC_logo.png" alt="UTN - FRC"/> </p>
<p align="center"> <img src="./BE/docs/assets/images/Tup_completo_negro_transparente.png" alt="TUP"/> </p>
