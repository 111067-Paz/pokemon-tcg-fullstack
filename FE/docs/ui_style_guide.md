# Pokémon TCG — Visual Design Guide & UI Style Tokens (Tailwind v4)

Este documento es la **Única Fuente de Verdad (Single Source of Truth)** para el diseño de interfaces de nuestro Pokémon TCG en **Angular v21**, utilizando el moderno paradigma de **Tailwind CSS v4** y respetando estrictamente el **HTML5 Semántico y la Accesibilidad (A11y)** de la cátedra de la UTN.

---

## ⚙️ 1. Configuración del Tema en Tailwind v4

En la v4, toda la personalización del sistema de diseño (Design Tokens) se realiza directamente dentro del archivo CSS global de la aplicación (por ejemplo, `src/app/app.css` o `src/index.css`) mediante la directiva `@theme`. No se requiere ningún archivo `tailwind.config.js`.

### Declaración en tu CSS Global (`src/app/app.css`):

```css
@import "tailwindcss";

@theme {
  /* 🎨 Colores de Marca Personalizados */
  --color-void: #0b0f19;           /* Fondo principal oscuro */
  --color-glass-navy: #161c2d;     /* Fondo de contenedores esmerilados */
  --color-dark-panel: #030712;     /* Fondos oscuros de tablas/código */
  
  --color-cyber-indigo: #6366f1;   /* Indigo - Color de acción principal */
  --color-electric-purple: #a855f7;/* Purple - Color secundario / turnos */
  
  /* Estados de Reglas y Alertas */
  --color-neon-emerald: #10b981;   /* Verde éxito */
  --color-vibrant-amber: #f59e0b;  /* Naranja advertencia */
  --color-crimson-laser: #ef4444;  /* Rojo error / daño crítico */

  /* 🌌 Sombras con Halo de Neón (Glows) */
  --shadow-indigo-glow: 0 4px 15px rgba(99, 102, 241, 0.4);
  --shadow-purple-glow: 0 4px 15px rgba(168, 85, 247, 0.4);
  --shadow-emerald-glow: 0 4px 15px rgba(16, 185, 129, 0.3);
  --shadow-crimson-glow: 0 4px 15px rgba(239, 68, 68, 0.3);
  
  /* 🔤 Fuentes del Sistema */
  --font-sans: 'Inter', system-ui, sans-serif;
  --font-outfit: 'Outfit', sans-serif;
  --font-mono: 'Fira Code', monospace;
}
```

---

## 📐 2. Pantallas & Breakpoints (Responsive Design)

Tailwind v4 utiliza breakpoints responsivos integrados de forma nativa. Diseñamos bajo enfoque **Mobile-First**:

| Breakpoint | Prefijo Tailwind | Ancho Mínimo | Comportamiento en Pokémon TCG |
| :--- | :--- | :--- | :--- |
| **Mobile** | *Ninguno* | `< 640px` | Layout vertical. Banca en carrusel vertical y mano oculta en drawer. |
| **Tablet** | `sm:` | `>= 640px` | Grilla de cartas a 2-3 columnas. |
| **Desktop Base**| `lg:` | `>= 1024px` | Tablero de juego completo en horizontal. Deck builder en dos columnas. |
| **Desktop Pro** | `xl:` | `>= 1440px` | Ancho máximo contenedor (`max-w-[1440px]`). |

### Contenedor Responsivo Semántico en HTML:
```html
<main class="w-full max-w-[1440px] mx-auto px-4 sm:px-6 lg:px-8">
  <!-- Contenido principal de la página -->
</main>
```

---

## 🔤 3. Escala Tipográfica & Fuentes

Clases de utilidad recomendadas para estandarizar textos respetando la jerarquía tipográfica:

```html
<!-- Encabezado de Sección (Siempre dentro de un <section>) -->
<section aria-labelledby="section-heading-01" class="my-6">
  <h2 id="section-heading-01" class="font-outfit font-extrabold text-2xl sm:text-3xl tracking-tight text-slate-100">
    Catálogo de Cartas
  </h2>
</section>

<!-- Texto de Estadísticas y Números de Combate (Monospace) -->
<span class="font-mono text-base font-bold text-neon-emerald" aria-label="120 puntos de vida">
  120 HP
</span>
```

---

## 🖲️ 4. Sistema de Botones Accesibles (Button System)

Todos los botones interactivos **deben usar la etiqueta `<button>` con `type="button"` o `type="submit"`** para garantizar la accesibilidad nativa del teclado y lectores de pantalla.

### Botón Primario (Cyber Indigo Degradado y shadow)
```html
<button type="button" class="h-11 px-5 font-outfit font-semibold text-sm text-white bg-gradient-to-r from-cyber-indigo to-electric-purple rounded-lg shadow-indigo-glow hover:-translate-y-0.5 hover:scale-[1.02] hover:brightness-110 active:translate-y-0 transition-all duration-200 disabled:bg-white/5 disabled:text-white/20 disabled:pointer-events-none cursor-pointer">
  Guardar Mazo
</button>
```

### Botón Peligro (Crimson Laser para Daños/Ataques)
```html
<button type="button" class="h-11 px-5 font-outfit font-semibold text-sm text-white bg-crimson-laser rounded-lg shadow-crimson-glow hover:-translate-y-0.5 hover:scale-[1.02] hover:brightness-110 active:translate-y-0 transition-all duration-200 disabled:bg-white/5 disabled:text-white/20 disabled:pointer-events-none cursor-pointer">
  Declarar Ataque
</button>
```

### Botón Ghost / Cancelar (Secundario tenue)
```html
<button type="button" class="h-11 px-5 font-outfit font-semibold text-sm text-slate-400 bg-transparent border border-white/8 rounded-lg hover:bg-white/3 hover:text-slate-100 hover:border-white/20 transition-all duration-200 cursor-pointer">
  Cancelar
</button>
```

---

## 🪟 5. Sistema de Modales Semánticos y Accesibles (WAI-ARIA)

Los modales **deben usar la etiqueta `<section>` o `<dialog>` con atributos de accesibilidad estrictos** para evitar que los lectores de pantalla se pierdan y asegurar que el foco del teclado quede atrapado dentro del modal.

### Estructura de Modal Accesible:
```html
<!-- Backdrop Overlay (Fondo oscuro translúcido) -->
<div class="fixed inset-0 bg-void/70 backdrop-blur-md flex items-center justify-center z-50">
  
  <!-- Contenedor del Modal Semántico -->
  <section role="dialog" 
           aria-modal="true" 
           aria-labelledby="modal-title-01" 
           class="w-full max-w-xl mx-4 bg-glass-navy/90 border border-white/8 rounded-2xl shadow-2xl flex flex-col overflow-hidden">
    
    <!-- Encabezado del Modal (Usa <header> y vincula el título con id) -->
    <header class="px-6 py-4 border-b border-white/8 flex items-center justify-between">
      <h2 id="modal-title-01" class="font-outfit text-xl text-slate-100 font-bold">Detalle de la Carta</h2>
      <button type="button" 
              aria-label="Cerrar modal" 
              class="text-slate-400 hover:text-slate-100 transition-colors p-1 rounded-md hover:bg-white/5 cursor-pointer">
        <span aria-hidden="true">&times;</span>
      </button>
    </header>
    
    <!-- Cuerpo del Modal (Usa <article>) -->
    <article class="p-6 text-slate-300 text-sm font-sans">
      <p>Estadísticas completas del Pokémon seleccionado...</p>
    </article>
    
    <!-- Pie del Modal (Usa <footer> para agrupamiento de acciones) -->
    <footer class="px-6 py-4 border-t border-white/8 bg-void/20 flex justify-end gap-3">
      <button type="button" class="btn-ghost">Cancelar</button>
      <button type="button" class="btn-primary">Confirmar</button>
    </footer>
  </section>
</div>
```

---

## 🃏 6. Cartas Pokémon (Aspect Ratio & Semantic Lists)

Para cumplir con el estándar UTN, **las cartas son artículos independientes (`<article>`)** y deben agruparse siempre dentro de **listas semánticas (`<ul>` y `<li>`)** en lugar de grillas basadas en divs planos.

### Grilla Reactiva Semántica en Pokedex:
```html
<!-- <ul> para la lista de cartas (list-none remueve los viñetas de lista) -->
<ul class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-6 list-none p-0 m-0">
  
  <!-- Cada elemento iterado es un <li> -->
  <li class="w-full">
    
    <!-- La carta es un <article> independiente -->
    <article class="aspect-[2.5/3.5] w-full rounded-xl overflow-hidden border border-white/5 shadow-lg transition-all duration-300 hover:-translate-y-2 hover:scale-105 hover:border-cyber-indigo/40 hover:shadow-indigo-glow cursor-pointer relative bg-glass-navy">
      
      <!-- Encabezado de la Carta -->
      <header class="p-4 flex justify-between items-center">
        <h3 class="font-outfit font-bold text-sm text-slate-100">Pikachu</h3>
        <span class="font-mono text-xs text-neon-emerald" aria-label="60 puntos de vida">60 HP</span>
      </header>
      
      <!-- Contenido de ataques -->
      <div class="px-4 py-2">
        <p class="text-xs text-slate-400 font-sans">Ataque: Impactrueno (20 daño)</p>
      </div>
      
      <!-- Pie de la carta con botón accesible -->
      <footer class="absolute bottom-0 left-0 right-0 p-4 bg-gradient-to-t from-void to-transparent">
        <button type="button" 
                aria-label="Ver detalles de Pikachu" 
                class="w-full btn-primary text-xs py-2 h-8">
          Ver Detalles
        </button>
      </footer>
    </article>
  </li>
</ul>
```

---

## 📐 7. Escala de Espaciado (Padding & Margins)

* `p-1` / `m-1` -> **4px** (Micro-espaciados entre iconos y textos).
* `p-2` / `m-2` -> **8px** (Espacios pequeños entre elementos de un mismo bloque).
* `p-4` / `m-4` -> **16px** (Relleno general estándar de cards y lists).
* `p-6` / `m-6` -> **24px** (Margen interno del validator widget y paneles del lobby).
* `p-8` / `m-8` -> **32px** (Separación entre grandes componentes en el tablero).
