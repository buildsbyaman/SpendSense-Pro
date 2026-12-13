# Design System & Skill Specification (`design.md`)

Use this document as a complete, self-contained design skill to replicate the exact visual language, typography, color tokens, grid architecture, text effects, animations, and transitions from `style.css` (and its companion behaviors in `script.js` / `index.html`).

---

## 1. Design Philosophy & Aesthetic

- **Style:** Minimalist, Swiss-inspired editorial typography with strict grid alignment and generous negative space.
- **Surfaces:** Flat, sharp-edged surfaces (`border-radius: 0` except `1px` on focusable link/button boxes). No drop shadows, no glassmorphism, no gradients on UI chrome—hierarchy is created purely through typographic scale, color contrast, and hairline/2px structural rules.
- **Motion:** Restrained, physical deceleration (`cubic-bezier(0.22, 1, 0.36, 1)`) paired with a subtle blur-and-rise reveal (`blurFadeIn` / `.reveal`) and a signature two-tone underline sweep on interactive text.

---

## 2. Color System & Theme Tokens

The palette is strictly achromatic/neutral with subtle cool-plum charcoal undertones (`#242126`, `#2b292e`, `#4e4752`), plus a single blue focus ring for keyboard accessibility.

### Primitive Tokens (`:root`)

| Token                       | Value     | Role                                                      |
| :-------------------------- | :-------- | :-------------------------------------------------------- |
| `--color-black`             | `#000000` | Media frame border                                        |
| `--color-custom-black`      | `#242126` | Light mode primary text / Dark mode background            |
| `--color-custom-soft-black` | `#2b292e` | Dark mode borders & dividers                              |
| `--color-custom-midnight`   | `#4e4752` | Dark mode tertiary / Dark mode text selection             |
| `--color-custom-dark-gray`  | `#575757` | Light mode secondary text                                 |
| `--color-custom-gray`       | `#969696` | Light mode tertiary / Dark mode secondary text            |
| `--color-custom-light-gray` | `#c4c5c9` | Dark mode primary text                                    |
| `--color-custom-off-white`  | `#dbdbdb` | Light mode borders & dividers / Light mode text selection |
| `--color-focus-ring`        | `#3b82f6` | Keyboard `:focus-visible` ring base                       |

### Semantic Theme Mapping

| Semantic Token    | Light (`:root, .light`)                     | Dark (`.dark`)                               |
| :---------------- | :------------------------------------------ | :------------------------------------------- |
| `--bg`            | `#ffffff`                                   | `var(--color-custom-black)` (`#242126`)      |
| `--fg`            | `var(--color-custom-black)` (`#242126`)     | `var(--color-custom-light-gray)` (`#c4c5c9`) |
| `--border`        | `var(--color-custom-off-white)` (`#dbdbdb`) | `var(--color-custom-soft-black)` (`#2b292e`) |
| `--secondary`     | `var(--color-custom-dark-gray)` (`#575757`) | `var(--color-custom-gray)` (`#969696`)       |
| `--tertiary`      | `var(--color-custom-gray)` (`#969696`)      | `var(--color-custom-midnight)` (`#4e4752`)   |
| `--selected-text` | `var(--color-custom-off-white)` (`#dbdbdb`) | `var(--color-custom-midnight)` (`#4e4752`)   |

### Theme Switching Behavior

- Applied via `.light` or `.dark` class on `<html>` (with `style.colorScheme` set to `"light"` or `"dark"`).
- `body` smoothly cross-fades theme changes:
  ```css
  transition:
    background-color 0.35s ease,
    color 0.35s ease;
  ```
- Text selection across all sections uses:
  ```css
  *::selection {
    background-color: var(--selected-text);
  }
  ```
- Theme toggle labels swap purely via CSS:
  - `.label-dark-mode` is `inline` in light mode and `none` in `.dark`.
  - `.label-light-mode` is `none` in light mode and `inline` in `.dark`.

---

## 3. Typography

### Font Family & Rendering

```css
--font-sans:
  "PP Neue Montreal", "Neue Montreal", -apple-system, BlinkMacSystemFont,
  "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
```

- **Font Weight:** `500` (Medium) is used uniformly across all headings, body copy, metadata, and interactive links.
- **Rendering:**
  ```css
  html {
    line-height: 1.5;
    -webkit-text-size-adjust: 100%;
    -webkit-font-smoothing: antialiased;
    -moz-osx-font-smoothing: grayscale;
    text-rendering: optimizeLegibility;
    font-family: var(--font-sans);
  }
  ```
- **Tabular Numerals:** Dates/periods and numeric scores (`.edu-period`, `.edu-score`) use `font-variant-numeric: tabular-nums;`.

### Modular Responsive Type Scale

The type scale follows a $\sqrt{2}$ ratio (`16px` $\rightarrow$ `22.62px` $\rightarrow$ `31.99px` $\rightarrow$ `45.23px` $\rightarrow$ `63.96px` $\rightarrow$ `90.44px`).

| Role / Class                                   | Mobile (default)               | Tablet (`>= 48rem`)          | Desktop (`>= 64rem` / `>= 80rem`)          | Line Height | Tracking   |
| :--------------------------------------------- | :----------------------------- | :--------------------------- | :----------------------------------------- | :---------- | :--------- |
| **Hero Display** (`.hero-title`)               | `clamp(5.25rem, 23vw, 8.5rem)` | `clamp(7rem, 16vw, 10.5rem)` | `clamp(11.5rem, 17vw, 17rem)` (`>= 64rem`) | `1.05`      | `-0.025em` |
| **Footer Display CTA** (`.footer-heading`)     | `31.99px`                      | `63.96px`                    | `90.44px` (`>= 80rem`)                     | `160%`      | `0`        |
| **Section Heading** (`.section-heading`)       | `31.99px`                      | `63.96px`                    | `63.96px`                                  | `160%`      | `0`        |
| **Experience Company** (`.experience-company`) | `22.62px`                      | `45.23px`                    | `45.23px`                                  | `125%`      | `0`        |
| **Footer Email** (`.footer-email`)             | `22.62px`                      | `31.99px`                    | `45.23px` (`>= 80rem`)                     | `160%`      | `0`        |
| **About Lead** (`.about-lead`)                 | `22.62px`                      | `22.62px`                    | `31.99px` (`>= 64rem`)                     | `160%`      | `0`        |
| **Project Title** (`.project-title`)           | `22.62px`                      | `31.99px`                    | `31.99px`                                  | `160%`      | `0`        |
| **Education Degree** (`.edu-degree`)           | `22.62px`                      | `22.62px`                    | `22.62px`                                  | `140%`      | `0`        |
| **Mobile Nav Link** (`.mobile-nav-btn`)        | `22.62px`                      | `22.62px`                    | —                                          | `160%`      | `0`        |
| **Hero Subtitle** (`.hero-subtitle`)           | `16px`                         | `16px`                       | `22.62px` (`>= 64rem`)                     | `160%`      | `0`        |
| **Body / Meta / Links**                        | `16px`                         | `16px`                       | `16px`                                     | `160%`      | `0`        |

### Hero Split-Line Composition

The hero title splits into two full-width `nowrap` block lines for an editorial staggered alignment:

- `.hero-last`: `display: block; width: 100%; white-space: nowrap;` (left-aligned)
- `.hero-first`: `display: block; width: 100%; text-align: end; margin-top: -0.04em; white-space: nowrap;` (right-aligned, tightly tucked underneath)

---

## 4. Spacing, Breakpoints & Grid Architecture

### Spacing Scale

```css
--spacing-1: 0.25rem; /* 4px */
--spacing-2: 0.5rem; /* 8px */
--spacing-3: 0.75rem; /* 12px */
--spacing-4: 1rem; /* 16px */
--spacing-6: 1.5rem; /* 24px */
--spacing-8: 2rem; /* 32px */
--spacing-10: 2.5rem; /* 40px */
--spacing-12: 3rem; /* 48px */
--spacing-14: 3.5rem; /* 56px */
--spacing-16: 4rem; /* 64px */
--spacing-20: 5rem; /* 80px */
--spacing-24: 6rem; /* 96px */
--spacing-28: 7rem; /* 112px */
--spacing-32: 8rem; /* 128px */
--spacing-48: 12rem; /* 192px */
--spacing-52: 13rem; /* 208px */
--spacing-56: 14rem; /* 224px */
```

### Breakpoints

- **Tablet:** `48rem` (`768px`)
- **Laptop / Desktop:** `64rem` (`1024px`)
- **Large Desktop:** `80rem` (`1280px`)
- **Max Container:** `96rem` (`1536px`)

### Container & Vertical Rhythm

- **Shared Container** (`.site-header`, `.hero-section`, `.page-section`, `.site-footer`):
  - `max-width: 1512px` (`--container-max`)
  - Mobile: `margin-inline: var(--spacing-6)` (`24px`)
  - `>= 48rem`: `margin-inline: var(--spacing-16)` (`64px`)
  - `>= 96rem`: `min-width: var(--container-max); padding-inline: var(--spacing-14); margin-inline: auto;`
- **Main Section Stack** (`.main-stack`):
  - Mobile: `row-gap: var(--spacing-20); margin-bottom: var(--spacing-20);` (`80px`)
  - `>= 48rem`: `row-gap: var(--spacing-32); margin-bottom: var(--spacing-32);` (`128px`)
  - `>= 64rem`: `row-gap: var(--spacing-48); margin-bottom: var(--spacing-48);` (`192px`)
- **Item Stack** (`.items-stack`): `gap: var(--spacing-28)` (`112px`).

### Grid Patterns

- **2 $\rightarrow$ 6 $\rightarrow$ 8 Column Progression:** Used by `.hero-section`, `.about-grid`, `.experience-item`, and `.project-item` (`column-gap: var(--spacing-8)`).
- **Header (`.site-header`):** `position: absolute; top: var(--spacing-10); z-index: 10;`. Mobile: 2-col `space-between`. `>= 64rem`: 8-col grid (`location` 2 cols, `email` 2 cols, `theme-toggle` 1 col, `nav` 3 cols right-aligned).
- **Section Divider (`.section-divider`):** `height: 2px; background: var(--border); margin-bottom: var(--spacing-12)` (`var(--spacing-16)` on `>= 48rem`).
- **Alternating Project Showcase:** On `>= 48rem`, `.project-item:nth-of-type(even)` sets `direction: rtl;` on the grid container while resetting `.project-item:nth-of-type(even) * { direction: ltr; }`, flipping media and text columns automatically without duplicating markup.
- **Education Timeline:** Single column on mobile, `grid-template-columns: 2fr 3fr 3fr` on `>= 48rem`, separated by `border-bottom: 1px dashed var(--border)` (`padding-block: var(--spacing-8)`).

---

## 5. Interactive Primitives & Text Effects

### Signature Underline Sweep (`.action-link`, `.action-btn`, `.arrow-link`, `.footer-email`, `.nav-btn`)

All text links and buttons share a grid-based underline system:

```css
.action-link,
.action-btn,
.arrow-link,
.footer-email,
.nav-btn {
  padding: 0;
  background: transparent;
  color: inherit;
  font-size: 16px;
  line-height: 160%;
  font-family: var(--font-sans);
  font-weight: 500;
  text-decoration: none;
  display: grid;
  grid-template-rows: auto;
  height: min-content;
  row-gap: var(--spacing-1);
  border: none;
  border-radius: 1px;
  white-space: nowrap;
  cursor: pointer;
  width: min-content;
}
```

- **Underline Element (`.link-underline`):**
  - `grid-column-start: 1; grid-column-end: 3;`
  - `height: 0.075em; min-height: 2px; width: 100%;`
  - **Mobile (`< 48rem`):** Solid `background: var(--fg);`
  - **Tablet/Desktop (`>= 48rem`):** Two-tone wipe gradient:
    ```css
    background: linear-gradient(to left, var(--tertiary) 50%, var(--fg) 50%)
      right;
    background-size: 201%;
    transition-property: background-position;
    transition-duration: var(--duration-slow); /* 300ms */
    transition-timing-function: ease-out;
    ```
  - **Hover / Focus State:** `background-position: left;` sweeps the foreground color (`--fg`) over the resting muted color (`--tertiary`) from left to right.
- **Arrow Icon (`.arrow-icon`):** `1rem x 1rem`, `align-self: end`, with `path { transform: translateX(25%) translateY(-25%); }` to visually nudge the diagonal arrow upward-right.
- **Focus Ring (`:focus-visible`):**
  ```css
  outline: 3px solid
    color-mix(in srgb, var(--color-focus-ring), transparent 60%);
  outline-offset: 8px;
  ```

---

## 6. Animations, Transitions & Scroll Behavior

### Motion Tokens

- `--duration-fast: 150ms` (modal/menu fade)
- `--duration-slow: 300ms` (underline sweep)
- **Primary Easing:** `cubic-bezier(0.22, 1, 0.36, 1)` (exponential ease-out)

### 1. Hero Entrance (`@keyframes blurFadeIn`)

```css
@keyframes blurFadeIn {
  from {
    opacity: 0;
    transform: translateY(14px);
    filter: blur(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
    filter: blur(0);
  }
}
```

Staggered on load (`0.75s cubic-bezier(0.22, 1, 0.36, 1) both`):

- `.hero-last`: `0s` delay
- `.hero-first`: `0.1s` delay
- `.hero-subtitle`: `0.22s` delay

### 2. Scroll-Triggered Blur & Fade (`.reveal` / `.is-visible`)

Elements enter with a subtle rise and defocus:

```css
.reveal {
  opacity: 0;
  transform: translateY(14px);
  filter: blur(6px);
  transition:
    opacity 0.65s cubic-bezier(0.22, 1, 0.36, 1),
    transform 0.65s cubic-bezier(0.22, 1, 0.36, 1),
    filter 0.65s cubic-bezier(0.22, 1, 0.36, 1);
  will-change: opacity, transform, filter;
}

.reveal.is-visible {
  opacity: 1;
  transform: translateY(0);
  filter: blur(0);
}
```

- **Media Column Variant (`.project-media-col.reveal`):** Drops `filter` (`filter: none`) and animates only `opacity` and `transform` to keep embedded iframes/SVGs crisp.
- **Divider Variant (`.section-divider.reveal`):** `transform: scaleX(0); transform-origin: left; filter: none;` $\rightarrow$ `transform: scaleX(1);` when `.is-visible`.
- **Observer Config (`script.js`):** `IntersectionObserver` with `threshold: 0.08`, `rootMargin: "0px 0px -30px 0px"` (adds `.is-visible` when intersecting, removes it when leaving).

### 3. Mobile Menu Overlay (`.mobile-menu-dialog`)

- `position: fixed; inset: 0; z-index: 1400; background: var(--bg);`
- `opacity: 0; transition: opacity var(--duration-fast) linear;` $\rightarrow$ `.is-open { opacity: 1; }` (toggled via `requestAnimationFrame` after removing `[hidden]`).

### 4. Smooth Scrolling (Lenis)

- `duration: 1.2`, easing `Math.min(1, 1.001 - Math.pow(2, -10 * t))`, vertical gesture orientation.

### 5. Reduced Motion (`@media (prefers-reduced-motion: reduce)`)

- Disables `animation` on `.hero-last`, `.hero-first`, `.hero-subtitle`.
- Resets `.reveal` to `opacity: 1; transform: none; filter: none; transition: none;`.
- `script.js` skips attaching `.reveal` and `IntersectionObserver` when `prefers-reduced-motion: reduce` matches.

---

## 7. Media Frames & Preview Viewports

- **Frame (`.project-media-frame`):** `border: 1px solid var(--color-black); background-color: transparent;`
- **Aspect Ratio (`.project-aspect-box`):** `aspect-ratio: 1.51153846154;` (~3:2 editorial frame)
- **Viewport (`.preview-viewport`):** `background: #0a0a0a; overflow: hidden; contain: strict; transform: translateZ(0);`
- **Architecture Backdrop (`.preview-arch`):**
  ```css
  background:
    radial-gradient(
      circle at 75% 35%,
      rgba(232, 53, 43, 0.06),
      transparent 60%
    ),
    #0a0a0a;
  ```

---

## 8. Quick-Start Implementation Checklist

When building a new page or project using this design skill:

1. **Include `:root, .light` and `.dark` CSS variables** verbatim, plus the `*` reset and `html`/`body` smoothing rules.
2. **Use `--font-sans` with `font-weight: 500`** everywhere; avoid mixing weights—use size, `var(--secondary)`, and `var(--tertiary)` for hierarchy.
3. **Wrap major sections in `.page-section`** inside `.main-stack` so container margins and vertical rhythm (`80px` / `128px` / `192px`) stay consistent.
4. **Build every link and button** with `.action-link` / `.action-btn` / `.arrow-link` + a `<span class="link-underline"></span>` child to preserve the `300ms` two-tone underline sweep.
5. **Apply `blurFadeIn`** to above-the-fold hero elements (staggered `0s`, `0.1s`, `0.22s`) and **`.reveal`** + `IntersectionObserver` to below-the-fold sections, dividers (`scaleX`), and cards.
6. **Always include `@media (prefers-reduced-motion: reduce)`** overrides.
