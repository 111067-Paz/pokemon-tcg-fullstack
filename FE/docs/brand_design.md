# Pokémon TCG — Brand Design System & UI Division

Este documento establece la identidad de marca, el sistema de diseño reactivo, el flujo de pantallas y la **división visual exacta de responsabilidades por miembro** para el frontend desarrollado en **Angular v21** utilizando **Tailwind CSS v4** de forma local, bajo estrictos estándares de **HTML5 Semántico y Accesibilidad (A11y)**.

---

## 🎨 1. Identidad Visual: Cyber-Glassmorphism

Adoptamos una estética **Cyber-Glassmorphism / Synthwave Neon** para crear una experiencia visual inmersiva, futurista y ultra-premium. Las cartas de Pokémon resaltan mediante un juego de luces de neón vibrantes sobre fondos oscuros y texturas de vidrio translúcido con desenfoque de fondo.

### Sistema de Colores (Curated Palette en Tailwind v4)

Configuramos nuestra paleta de colores nativa utilizando la directiva `@theme` en el CSS global de Tailwind v4:

| Token Tailwind | Valor Hex | Valor HSL | Rol de Negocio |
| :--- | :--- | :--- | :--- |
| `bg-void` | `#0b0f19` | `hsl(225, 39%, 6%)` | Fondo principal oscuro (Dark Mode base de la app). |
| `bg-glass-navy` | `#161c2d` | `hsl(223, 37%, 14%)` | Fondo de contenedores con opacidad esmerilada (`bg-glass-navy/70`). |
| `text-cyber-indigo` | `#6366f1` | `hsl(239, 84%, 67%)` | Color primario (Botones principales, bordes de cartas activas). |
| `text-electric-purple`| `#a855f7` | `hsl(270, 91%, 65%)` | Color secundario (Condiciones especiales, efectos mágicos). |
| `text-neon-emerald` | `#10b981` | `hsl(160, 84%, 39%)` | Color de éxito (Mazo validado, HP completo, checks correctos). |
| `text-vibrant-amber` | `#f59e0b` | `hsl(38, 92%, 50%)` | Color de advertencia (Mulligans, daño moderado, alertas). |
| `text-crimson-laser` | `#ef4444` | `hsl(0, 84%, 60%)` | Color de error/peligro (Knockouts, mazo inválido, daño crítico). |

### Tipografía Premium

* **Headers & Títulos (`font-outfit`):** `Outfit` (sans-serif, geométrica, de gran peso visual `font-extrabold` / `font-black` para títulos).
* **Cuerpo e Interfaz (`font-sans`):** `Inter` (sans-serif, neutral, con excelente legibilidad en textos pequeños y espaciado limpio).
* **Estadísticas y Números (`font-mono`):** `Fira Code` (monospace, ideal para contadores de daño `120 HP`, cantidad de cartas `60/60`, temporizadores).

---

## 📱 2. Secuencia Visual de Pantallas en Orden (User Flow)

El flujo de pantallas guía al usuario desde su registro inicial hasta el fragor del combate, garantizando que cada pantalla se sienta conectada y fluida:

![Flow Visual de Pantallas](/C:/Users/Luciano Paz/.gemini/antigravity/brain/f6195a17-4e3d-49fc-b4b4-8c3810070524/pokemon_tcg_ui_flow_1779925596488.png)

1. **Login & Registro Rápido:** Formulario de vidrio esmerilado con iluminación neón para ingresar el nombre de usuario de forma segura.
2. **Pokedex & Catálogo:** Grilla interactiva de cartas con filtros combinables rápidos y carga reactiva instantánea.
3. **Deck Builder & Validator:** Panel dividido con las cartas disponibles, el mazo en construcción y el widget lateral que valida las reglas en tiempo real.
4. **Lobby de Partidas:** Listado dinámico de salas de juego activas e indicador de mazo activo.
5. **Tablero de Juego (Battle Board):** Arena de combate completa con zonas delimitadas para Pokémon activo, banca, premios, mazo, descartes, mano del jugador y feed lateral de logs históricos.

---

## 👥 3. Mapa Visual de Responsabilidades por Miembro

Para organizar el desarrollo del frontend de forma simétrica a nuestro backend y garantizar que **ningún integrante se pise código con otro**, hemos estructurado las responsabilidades visuales en **6 áreas independientes**. 

A continuación se muestra el **Dashboard Técnico de UI por Miembros** que delimita visualmente el alcance de cada uno:

![Mapa de UI por Miembro](/C:/Users/Luciano Paz/.gemini/antigravity/brain/f6195a17-4e3d-49fc-b4b4-8c3810070524/ui_member_map_1779925839927.png)

---

## 📝 4. Guía Detallada de Tareas por Miembro

### 👤 MIEMBRO 1 — Pokedex & Card Catalog (luciano paz)
* **Pantalla asignada:** Catálogo de Cartas (`src/app/features/pokedex/`)
* **¿Qué debe hacer en el Frontend?**
  1. **`card.service.ts`:** Consumir los endpoints de lectura del backend (`GET /api/cards` e `GET /api/cards/{id}`). Debe utilizar el nuevo **`resource()`** de Angular v21 para que la petición HTTP se dispare de forma reactiva y automática en base a los cambios de la señal de filtros.
  2. **`card-filters` (Filtros Reactivos):** Crear el panel de búsqueda superior utilizando **Signal Forms** de v21. Debe estructurarse con etiquetas semánticas y accesibilidad nativa:
     * Una etiqueta `<section aria-labelledby="filter-heading">` para encuadrar la barra de filtros.
     * Inputs y selectores con etiquetas `<label for="inputId">` obligatorias.
  3. **`card-list` (Grilla de Cartas):** Maquetar la grilla responsiva premium para mostrar las cartas. Debe ser una lista semántica **`<ul>` y `<li>`** usando clases de Tailwind: `grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-6 list-none p-0`.
  4. **`card-detail` (Modal Detallado):** Vista expandida al hacer clic en una carta. Mostrar estéticamente el HP, debilidad, resistencia, coste de retirada y el listado de ataques de la carta como un artículo independiente (`<article>`) encapsulado en un modal accesible con roles ARIA (`role="dialog"`, `aria-modal="true"`, `aria-labelledby`).

---

### 👤 MIEMBRO 2 — Session Auth & Deck CRUD (lucho)
* **Pantalla asignada:** Pantalla de Login y CRUD del Deck Builder (`src/app/features/auth/` y `src/app/features/deck-builder/` base)
* **¿Qué debe hacer en el Frontend?**
  1. **`login` (Simulación de Sesión):** Crear la pantalla de inicio rápido usando un contenedor semántico `<main>` y un formulario estructurado con `<form>`, inputs asociados a `<label for="...">` mediante Signal Forms, y un botón accesible `<button type="submit">`.
  2. **`deck-list` (Administración de Mazos):** Página para listar los mazos guardados del jugador usando una lista semántica `<ul>` y `<li>`, con un botón accesible `<button type="button">` para crear un nuevo mazo vacío y botones para eliminar.
  3. **`builder` (Constructor de Mazos - Base):** Estructurar la interfaz del creador de mazos. Debe integrar el catálogo de cartas de **Member 1** (`pokedex`) en una estructura responsiva semántica para permitir añadir o quitar copias.
  4. **Reactividad de Edición:** Utilizar **`linkedSignal()`** para sincronizar el estado temporal de la lista de cartas del mazo editable a partir de los datos cargados desde el servidor, permitiendo deshacer cambios de forma síncrona si el usuario cancela la edición.

---

### 👤 MIEMBRO 3 — Live Deck Validator UI (clari)
* **Pantalla asignada:** Widget Flotante de Validación de Mazos (`src/app/features/deck-builder/components/validation-widget/`)
* **¿Qué debe hacer en el Frontend?**
  1. **Integración con API del Backend:** Consumir el endpoint `GET /api/decks/{deckId}/validate` enviando el mazo temporal para contrastar la validación física en el servidor antes de guardar.
  2. **`validation-widget` (Widget de Feedback en Tiempo Real):** Crear el panel flotante interactivo (un `<aside role="complementary" aria-label="Validación de mazo">`) dentro de la interfaz del Deck Builder de **Lucho**.
     * Progreso total de cartas (0/60) con indicador circular SVG dinámico o barra de carga de Tailwind (`bg-crimson-laser` transicionando a `bg-neon-emerald`).
     * Indicador de límite de copias (máximo 4 por nombre). Resaltar en rojo brillante (`text-crimson-laser`) la carta que infrinja la regla.
     * Alerta de Pokémon Básico obligatorio (icono de advertencia amarillo si no tiene ninguno; check de éxito verde en cuanto se añade uno).
     * Límite de cartas Ace Spec (máximo 1).
  3. **Control del Guardado:** Deshabilitar visualmente el botón de "Guardar Mazo" si el estado de validación es inválido.

---

### 👤 MIEMBRO 4 — Lobby, WebSockets & Action Dispatcher (lucas)
* **Pantalla asignada:** Lobby de Partidas y Core de Red (`src/app/features/lobby/` y `src/app/core/services/`)
* **¿Qué debe hacer en el Frontend?**
  1. **`websocket.service.ts`:** Levantar la conexión central bidireccional STOMP/SockJS conectando al endpoint `/ws` del backend. Mantener y exponer la señal reactiva central **`gameState`** que alimentará la mesa de juego. Implementar la lógica de desconexión y auto-reconexión fluida usando un overlay de bloqueo visual.
  2. **`action.service.ts` (Despachador de Acciones):** **[Carga Heredada]** Crear el servicio que envía los DTOs polimórficos estrictos sobre el canal WebSocket (`/app/matches/{matchId}/actions`). Diseñar interfaces de TypeScript que mapeen 1-a-1 con las clases del backend (como `AttachEnergyRequest`, `PlayBasicPokemonRequest`, `EndTurnRequest`), asegurando **cero uso de `any`**.
  3. **`lobby` (Lobby de Partidas):** Maquetar la sala de espera para listar partidas `WAITING` mediante una lista semántica `<ul>` y `<li>`. Implementar los formularios y botones de acción rápida para "Crear Partida" (seleccionando un mazo válido de **Lucho/Clari**) y "Unirse" a una partida existente con animaciones hover y sombras neón de Tailwind.

---

### 👤 MIEMBRO 5 — Board Setup & Turn Phase Visualizer (tomi)
* **Pantalla asignada:** Tablero y Flujo de Setup (`src/app/features/game/components/setup/` y `pages/board/`)
* **¿Qué debe hacer en el Frontend?**
  1. **`board` (Scaffolding del Tablero):** Diseñar la cuadrícula responsiva base de la mesa de juego Pokémon TCG. Utilizar la grilla de Tailwind y etiquetas semánticas (`<main>` para el tablero, `<section role="region" aria-label="Banca">`, etc.) para delimitar las zonas.
  2. **Cinemática de Lanzamiento de Moneda:** Programar la animación premium 3D del sorteo de moneda (cara o cruz) usando transiciones de CSS puro controladas por el estado inicial devuelto por el WebSocket.
  3. **Modal de Mulligan:** Renderizar la secuencia de mulligan interactiva mostrando el número de mulligans realizados, cartas extra reveladas y botones dinámicos para robar cartas adicionales si corresponde usando un modal `max-w-4xl` de Tailwind con roles ARIA estrictos.
  4. **`action-bar` (Visualizador de Turno & Fases):** **[Carga Heredada]** Encabezado interactivo del tablero que muestra de quién es el turno, temporizador regresivo y fase activa (`DRAW`, `MAIN`, `ATTACK`, `BETWEEN_TURNS`). Vincular la habilitación/deshabilitación de botones de la interfaz del jugador según las flags reactivas de turno (`TurnFlags`) provistas en el snapshot del backend.

---

### 👤 MIEMBRO 7 — Combat Engine, Special Conditions & Card Menus (damian)
* **Pantalla asignada:** Motor de Combate, Estados Visuales y Historial (`src/app/features/game/components/combat/` y `components/log-feed/`)
* **¿Qué debe hacer en el Frontend?**
  1. **Visualizador de Daño y Combate:** Renderizar contadores de daño sobre las cartas Pokémon basado en la señal de `damageCounters * 10` usando tipografía `font-mono text-neon-emerald`. Añadir micro-animaciones (vibración y destellos rojos) en las cartas al recibir daño o declarar un ataque.
  2. **Overlays de Condiciones Especiales:** Implementar los efectos de diseño estético para denotar condiciones especiales en las cartas de Pokémon en juego usando utilidades de Tailwind:
     * `ASLEEP`: Rotación de 90° (`-rotate-90`) con overlay sutil de burbujas Zzz.
     * `PARALYZED`: Rotación de 90° (`rotate-90`) con overlay de electricidad neon amarillo.
     * `CONFUSED`: Carta invertida 180° de cabeza (`rotate-180`).
     * `POISONED` y `BURNED`: Badges de neón flotantes color púrpura y naranja respectivamente.
  3. **Menús Contextuales de Cartas:** **[Carga Heredada]** Menús interactivos al hacer clic derecho o mantener presionado un Pokémon en juego, permitiendo abrir las acciones contextuales de "Evolucionar" (validando visualmente las condiciones) o "Retirar", llamando a `action.service.ts` de **Lucas**.
  4. **`log-feed` (Feed Inmutable de Logs):** Side-panel chat-like estilizado (un `<aside role="log" aria-live="polite">`) que lee la lista de `GameLog` históricos en tiempo real, describiendo las jugadas en lenguaje humano de forma impecable con tipografía `font-mono`.
  5. **Splash Screen de Fin de Partida:** Overlay de victoria/derrota épica al finalizar el juego, mostrando la causa exacta (`PRIZES`, `KNOCKOUT_NO_BENCH`, `DECK_OUT`).

---

> [!IMPORTANT]
> **CONCEPTS > CODE:** El desarrollo coordinado en el frontend depende de la inmutabilidad de la señal global `gameState` (Miembro 4). Todos los miembros que trabajen en el tablero (5 y 7) deben consumir esta señal única o señales computadas derivadas de ella para garantizar que la interfaz se redibuje a la par de las actualizaciones del servidor de forma instantánea.
