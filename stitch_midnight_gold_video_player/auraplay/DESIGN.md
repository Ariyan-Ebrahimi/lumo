---
name: AuraPlay
colors:
  surface: '#0d1322'
  surface-dim: '#0d1322'
  surface-bright: '#333949'
  surface-container-lowest: '#080e1d'
  surface-container-low: '#151b2b'
  surface-container: '#191f2f'
  surface-container-high: '#242a3a'
  surface-container-highest: '#2f3445'
  on-surface: '#dde2f7'
  on-surface-variant: '#d4c4ae'
  inverse-surface: '#dde2f7'
  inverse-on-surface: '#2a3040'
  outline: '#9c8f7a'
  outline-variant: '#504534'
  surface-tint: '#fbbc36'
  primary: '#ffd893'
  on-primary: '#412d00'
  primary-container: '#f5b731'
  on-primary-container: '#684a00'
  inverse-primary: '#7c5800'
  secondary: '#f5bf2d'
  on-secondary: '#3f2e00'
  secondary-container: '#d3a100'
  on-secondary-container: '#4f3a00'
  tertiary: '#ffd798'
  on-tertiary: '#422c00'
  tertiary-container: '#f9b52e'
  on-tertiary-container: '#6a4900'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#ffdea6'
  primary-fixed-dim: '#fbbc36'
  on-primary-fixed: '#271900'
  on-primary-fixed-variant: '#5e4200'
  secondary-fixed: '#ffdf9a'
  secondary-fixed-dim: '#f5bf2d'
  on-secondary-fixed: '#251a00'
  on-secondary-fixed-variant: '#5a4300'
  tertiary-fixed: '#ffdeab'
  tertiary-fixed-dim: '#ffba33'
  on-tertiary-fixed: '#271900'
  on-tertiary-fixed-variant: '#5f4100'
  background: '#0d1322'
  on-background: '#dde2f7'
  surface-variant: '#2f3445'
typography:
  display-lg:
    fontFamily: Inter
    fontSize: 40px
    fontWeight: '700'
    lineHeight: 48px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Inter
    fontSize: 28px
    fontWeight: '600'
    lineHeight: 36px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
    letterSpacing: -0.01em
  headline-sm:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
  body-lg:
    fontFamily: Roboto Flex
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Roboto Flex
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Roboto Flex
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-lg:
    fontFamily: Roboto Flex
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 20px
    letterSpacing: 0.01em
  label-md:
    fontFamily: Roboto Flex
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.02em
  label-sm:
    fontFamily: Roboto Flex
    fontSize: 11px
    fontWeight: '600'
    lineHeight: 14px
    letterSpacing: 0.04em
  code-timecode:
    fontFamily: Roboto Flex
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.04em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-tablet: 1.5rem
  gutter-desktop: 2rem
  margin: 1rem
  margin-tablet: 2rem
  margin-desktop: 3rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
  space-2xl: 3rem
---

## Brand & Style

This design system delivers a premium, cinema-grade Android media playback experience. It fuses high-precision technical utility with tactile luxury, placing radiant solar-gold instruments against deep, optical-midnight navy canvas tiers. Designed for cinephiles, media collectors, and technical audiovisual enthusiasts, the interface prioritizes immersion by minimizing UI interference during active playback while presenting authoritative, high-density data during library navigation and audio calibration.

The aesthetic blends **Modern Material 3 Architecture** with **Dark Glassmorphic Tactility**:
- **Deep Immersion:** Canvas and backing surfaces recede completely into display bezels, preserving contrast ratios on OLED panels.
- **Solar Energy Accents:** Playhead positions, scrubbing indicators, active filters, and dynamic media tags pulse with controlled warm amber and solar gold luminescence.
- **Instrument Precision:** Technical metadata (codecs, framerates, timecodes, bitrates) is presented through disciplined, monoline typography and crisp structural dividers.

## Colors

The color palette is calibrated for high-contrast, dark-mode-first playback environments. It replaces pure black with oceanic midnight tones, eliminating harsh clipping while maximizing dynamic range for bright HDR video content.

### Palette Architecture
- **Primary (`#F5B731`):** The core solar beacon. Reserved for master playback toggles, elapsed scrubber tracks, seek thumbs, active audio states, and primary CTAs.
- **Secondary (`#FFC837`):** Elevated solar illumination. Applied to hover states, glowing thumb halos, and active badge fills.
- **Tertiary (`#E5A419`):** Deep golden ochre. Used for secondary active indicators, audio equalizer level peaks, and tactile active pressed states.
- **Midnight Surface Layers:**
  - **Canvas Base (`#070B14`):** The foundation canvas for fullscreen player views and root scaffold backgrounds.
  - **Surface Default (`#0D1322`):** Primary level for navigation bars, sheets, and modal bottom drawers.
  - **Surface Container (`#151D30`):** Elevated cards, media item tiles, and floating controller pods.
  - **Surface Container High (`#1C2640`):** Hover states, interactive item backgrounds, and drawer headers.
- **Structural Outlines & Borders:**
  - **Surface Border (`#232D48`):** Crisp 1px structural separation line on glass overlays and cards.
  - **Surface Border Subtle (`#182035`):** Secondary dividers and non-interactive track backgrounds.
- **Content & Text:**
  - **On-Surface (`#EEF2FF`):** Pure crystalline cool-white for titles, primary timecodes, and headers.
  - **On-Surface Variant (`#94A3B8`):** Cool slate for subtitles, technical metadata labels, and total duration readouts.
  - **On-Primary (`#070B14`):** Midnight charcoal text/icons when sitting directly atop solar gold fills.

## Typography

Typography pairs the structural geometric presence of **Inter** for titles and contextual player headings with the mechanical flexibility and tabular efficiency of **Roboto Flex** for labels, technical specs, and body copy.

### Typographic Principles
- **Tabular Figures & Metrics:** For timecodes (`01:24:08 / 02:15:30`), bitrate counts, and EQ frequencies, always enable tabular lining figures (`font-variant-numeric: tabular-nums`) within `Roboto Flex` to prevent horizontal jitter during active media playback and scrubbing.
- **Badge Hierarchies:** Technical badges (e.g., `4K`, `HDR10+`, `DOLBY VISION`, `FLAC`) rely on `label-sm` with forced uppercase styling and tracking (`letter-spacing: 0.04em`) to maintain sharp, legibility at micro scales.
- **Display Scale:** Headlines on handheld views drop smoothly from `display-lg` (40px) to `headline-md` (22px) during portrait-to-landscape transitions, giving the video stage maximum vertical breathing room.

## Layout & Spacing

The layout model adapts across three distinct operational states: **Library Browser**, **Landscape Cinema Mode**, and **Pro Equalizer / Settings Drawer**.

### Grid & Layout Structure
- **Mobile (< 600dp):** 4-column fluid layout with `margin: 1rem` and `gutter: 1rem`. Media lists render in single-column or 2-up compact poster grids. In landscape video mode, the system switches to dynamic edge safe-area insets (`safe-area-inset-*`) with edge-to-edge video canvas.
- **Tablet & Foldables (600dp - 1024dp):** 8-column layout with `gutter: 1.5rem`. Enables persistent split-view navigation: media browser on the left, details/now-playing inspector on the right.
- **Desktop / Android TV / Large Surfaces (> 1024dp):** 12-column layout with `margin: 3rem`. Video stage locks to a 16:9 or 21:9 focal viewport centered with floating glass inspector rails.

### Spacing Principles
- **Touch Target Safeguards:** Playback control buttons must maintain a minimum touch bounding box of `48dp x 48dp`, even when visual icons are `24dp`.
- **Edge Buffering:** Scrubber bars must sit at least `space-lg` (1.5rem) away from the bottom gesture navigation pill of the Android OS to avoid accidental task switching during scrubbing gestures.

## Elevation & Depth

Depth in this system is conveyed not through traditional murky drop shadows, but through **tonal container layering**, **frosted backdrop blur**, and **specular solar backlighting**.

### Layer Hierarchy
1. **Level 0 (Video Layer):** Deep base `#070B14`. Clean, unoccluded view for full video canvas playback.
2. **Level 1 (Card & Content Tiers):** `#151D30` with a 1px border of `#232D48`. Used for grid items, video queue cells, and non-modal content cards.
3. **Level 2 (Floating Player Pods & Overlays):** Surface `#0D1322` rendered at 80% opacity with `backdrop-filter: blur(20px)` and a crisp stroke of `#232D48` at 60% opacity.
4. **Level 3 (Modals & Sheet Menus):** Surface `#151D30` overlaid at 90% opacity, bordered with `#232D48`.

### Luminescent Solar Accents
Active controls utilize dual-intensity golden halos rather than black drop shadows:
- **Active Scrubber Thumb Glow:** `box-shadow: 0 0 16px rgba(245, 183, 49, 0.45), 0 0 4px rgba(255, 200, 55, 0.8)`.
- **Primary Play FAB Glow:** `box-shadow: 0 4px 24px rgba(245, 183, 49, 0.35)`.
- **Selected Chip Outline:** A 1px outer glow using `rgba(245, 183, 49, 0.3)`.

## Shapes

The design system uses a base roundedness scale of **2 (Rounded)**, balancing the technical precision of audio equipment with comfortable touch handling.

### Corner Radius Mapping
- **Micro Elements (2px - 4px):** Resolution tags, audio badges (`4K`, `HDR`), mini-scrubber rails, and slider tracks.
- **Base Components (8px / `0.5rem`):** Video thumbnail cards, standard input fields, dropdown menus, context menus, and equalizer track wells.
- **Containers & Surfaces (16px / `1rem`):** Floating playback control docks, bottom sheets, settings dialogs, and video detail cards.
- **Full Pills (9999px):** Android Material 3 navigation bar indicators, interactive category chips, volume/brightness HUD indicators, and playback scrubber knobs.

## Components

### Buttons & Interactive Controls
- **Primary Play/Pause Floating Action Button:**
  - Size: 56dp circular pill.
  - Background: Solar Gold (`#F5B731`) to Light Gold (`#FFC837`) subtle 135-degree linear gradient.
  - Icon: Solid Midnight Navy (`#070B14`), 28dp optical centering.
  - Elevation: Solar luminescent ambient glow (`rgba(245, 183, 49, 0.35)`).
- **Secondary Ghost Controls (Skip, Rewind, PiP):**
  - Background: Glassmorphic Navy (`#151D30` at 70% opacity, 12px blur).
  - Border: 1px `#232D48`.
  - Icon: High-contrast On-Surface (`#EEF2FF`).
  - Active State: Background shifts to `#1C2640`, icon shifts to Solar Gold (`#F5B731`).

### Video Thumbnail Cards
- **Structure:** 16:9 aspect ratio image frame with 8px (`rounded-md`) border radius.
- **Border:** 1px `#232D48` border preventing bleed into dark backgrounds.
- **Metadata Badges:**
  - Top-Right: Glass chip (`#070B14` at 85% opacity, 1px `#232D48` stroke) holding uppercase technical labels (`4K`, `HDR10`, `HEVC`).
  - Bottom-Right: Duration badge with tabular timecode typography (`code-timecode`).
- **Inline Progress Bar:** 3px height along the bottom edge; remaining duration in `#182035`, watched duration in `#F5B731`.

### Playback Scrubber & Sliders
- **Track:** 4px inactive height expanding to 6px during active dragging.
  - Background: `#1C2640`.
  - Buffer Cache: `#232D48` with 50% opacity.
  - Active Scrub: Filled with `#F5B731`.
- **Thumb:**
  - Resting: 12dp circle in `#F5B731`.
  - Active Scrubbing: Expands to 18dp circle in `#FFC837` with an outer pulsing halo (`0 0 12px rgba(245, 183, 49, 0.6)`).
- **Time Indicators:** Positioned below or inline with scrubber, formatted using `code-timecode` tabular numerals.

### Filter & Category Chips
- **Resting:** Rounded pill shape (`roundedness: 3` equivalent), background `#0D1322`, border 1px `#232D48`, text `#94A3B8`.
- **Selected:** Background `#151D30`, border 1px `#F5B731`, text `#F5B731`. Features a 4dp gold status indicator dot to the left of the label.

### Equalizer Knobs & Frequency Sliders
- **Vertical Frequency Trackers:**
  - Slider Wells: 8px wide vertical rounded tracks in `#070B14` with a centered 1px tick-mark grid.
  - Fill Level: Bottom-up vertical gradient from `#E5A419` to `#F5B731`.
  - Thumb: Tactile knurled pill in `#EEF2FF` with 1px gold center marker.
- **Gain Knobs:**
  - Circular dials with radial tick notches. Inactive notches `#232D48`; engaged notches illuminate sequentially in `#F5B731`.
  - Center readout: Monospace gain value (e.g., `+3.5 dB`) in `label-sm`.

### Android Navigation Bar (Material 3)
- **Container:** Height 80dp, surface `#0D1322` with a subtle top border of 1px `#182035`.
- **Active Indicator:** 64dp x 32dp pill container filled with `#151D30` and a delicate 1px `#232D48` border.
- **Active Icon:** Tinted `#F5B731`.
- **Inactive Icon:** Tinted `#94A3B8`.