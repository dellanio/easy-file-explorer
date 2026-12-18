# DESIGN.md — Easy File Explorer

Visual source of truth. Inspired by a modern light alarm-app look (reference kept out of the repository). Mode: **Operate**
(an everyday tool): precision and restraint, Material 3 structure, brand in the details.

## 1. World

A quiet instrument panel. Cool light-gray ground, white cards with generous radius, near-black ink and
**one red accent** that only ever means "here / now / attention": the used-space marker, a warning,
a destructive action. Numbers are the heroes: big, tabular, tightly tracked, with a small gray unit.
Measurement is drawn, not boxed: ruler ticks, tick bars and dot matrices instead of progress bars.

## 2. Color tokens

| Token | Light | Dark | Use |
|---|---|---|---|
| ground (`background`) | `#EEEFF1` | `#0E0E10` | screen background |
| card (`surface`) | `#FFFFFF` | `#1A1A1D` | cards, bottom bar |
| ink (`primary`, `onSurface`) | `#111111` | `#F2F2F3` | text, primary buttons, used ticks |
| ink-soft (`onSurfaceVariant`) | `#5F6066` | `#A3A4AA` | secondary text (≥ 4.5:1 on card) |
| track (`surfaceVariant`) | `#E4E5E9` | `#2A2A2F` | pills, unused ticks and dots |
| hairline (`outline`) | `#DDDEE2` | `#2C2C31` | dividers |
| accent (`tertiary`) | `#E5322D` | `#FF5A52` | markers, warnings — never body text on white |
| accent-text (`error`) | `#C4201B` | `#FF5A52` | red text, destructive labels |

No gradients, no glass, no colored halos. Dynamic color is off: the brief pins this palette.

## 3. Type

Inter (bundled, OFL) in every Material role. Display roles use tabular numerals and negative tracking
(−0.035em at 72 sp). Hierarchy by size and weight only. No eyebrow labels above headings.

| Role | Size / line | Weight |
|---|---|---|
| displayLarge | 72/76 | SemiBold, tnum |
| displayMedium | 56/60 | SemiBold, tnum |
| headlineMedium | 26/32 | SemiBold |
| titleMedium | 16/22 | SemiBold |
| bodyLarge / bodyMedium | 16/24, 14/20 | Regular |
| labelMedium | 12/16 | Medium, tnum |

## 4. Shape, space, depth

Radii: 8 / 12 / 20 / **28 (cards)** / 36. Pills are full circles. Spacing on a 4 dp grid; screen
margin 20 dp; 12 dp between cards; tight groups inside cards (8 dp), 24 dp between groups.
Depth: cards get `shadowElevation = 1dp` (soft, offset) on the gray ground; nothing else floats.

## 5. Components

- **StorageDial** — 270° ruler of 72 ticks (every 6th long). Used ticks ink, rest track, one red
  marker line + dot at the used boundary. Center: big number + small unit, caption below.
- **TickBar** — horizontal ruler of 48 ticks (every 4th tall) for any proportion, red marker at the
  boundary. Replaces progress bars everywhere.
- **DotGrid** — 10×4 dot matrix for compact counts or shares.
- **SegmentedPill** — track pill with the chosen option as a solid ink pill (AM/PM in the reference).
- **SectionCard** — white card, radius 28, 20 dp padding.
- **PrimaryRoundButton** — 56 dp black circle with a white icon; one per screen at most.
- **Switch** — Material 3 switch, checked track in accent (the reference's red toggles).
- **NavigationBar** — Material 3, white, selected item as a solid ink indicator with white icon.
- **File row** — 56 dp min height, leading 40 dp rounded-square icon on track (thumbnail for media),
  name in titleSmall, size · date in labelMedium ink-soft, trailing overflow.
- **File tile** — square thumbnail with radius 20, name below, two lines max.

Icons: Material Symbols Rounded, single weight, monochrome ink. No emoji.

## 6. Motion

Material standard easing, 150–300 ms. One authored moment: the dial's ticks fill from zero on first
load. Everything respects "Remove animations".

## 7. Accessibility floor

48 dp targets, content descriptions on every drawn measurement (dial, tick bar, dot grid say their
value), font scale 1.3 without clipping, system Back always works, edge-to-edge with insets.
