# ReservationETS: visual design

Both apps follow this file for how they **look**. `SPEC.md` still decides how they **behave**: a
redesign never changes behavior, data, or the French copy's meaning.

## Concept: "Plan de campus"

A student looks for a room between two classes, often standing, often on a phone. The look borrows from
two things they already read well: **transit signage** (big condensed letters, flat color, strong
shapes) and **architectural plans** (thin ink lines, hatching, labelled rooms).

The one memorable element is the **seat meter**: a row of 10 small pips, filled in proportion to
occupancy, colored by the crowding level. It is the same component on the home tiles, the floors and
the rooms. On first display, the pips fill left to right once (about 600 ms total). Nothing else moves
on its own. With reduced motion, they appear already filled.

Everything around the seat meter stays quiet: flat surfaces, no shadows, no gradients, no decorative
icons.

## Tokens

Names are shared; each platform maps them to its own theme (CSS variables on web, `ColorScheme` plus
a small `ExtendedColors` object on Android).

| Token | Light | Dark | Use |
|---|---|---|---|
| `paper` | `#EEF1F4` | `#0E1621` | page background |
| `surface` | `#FFFFFF` | `#162232` | tiles, sheets |
| `ink` | `#12202E` | `#E8EEF5` | text, plan lines, outlines |
| `ink-soft` | `#52606F` | `#9FB0C2` | secondary text (4.5:1 or better on paper) |
| `rule` | `#CBD3DC` | `#2A3A4E` | hairlines, dividers |
| `brand` | `#C8102E` | `#FF4D63` | primary buttons, brand mark, nothing else |
| `route` | `#1D5FD1` | `#6FA0FF` | itinerary line, links, focus ring |
| `calm` (green) | `#1F8A4C` | `#3DD27A` | crowding "Calme" |
| `busy` (yellow) | `#F2B705` | `#FFD23F` | crowding "Moyen" (text on it is always `ink` in light mode, `paper` in dark) |
| `full` (red) | `#D92D20` | `#FF6B5E` | crowding "Plein" |

Each crowding level has a **shape** besides its color, used next to the label and the percentage:
circle (Calme), triangle (Moyen), square (Plein). Color is never the only signal (SPEC §3).

## Type

- **Barlow Condensed** (600, 700): building letters, big numbers (free rooms, %, times), screen titles.
- **Barlow** (400, 500, 600): everything else.
- Scale (px or sp): 12 / 14 / 16 / 20 / 28 / 44 / 72. Body is 16. Line height 1.5 for body, 1.05 for
  condensed display. Sentence case everywhere. **No all-caps labels, no tracked-out eyebrows**, no
  small headings above headings.
- Tabular figures for times and counts, so live updates do not jitter.

## Shape and structure

- Corners: **2 px** (4 dp) on tiles and plan elements, **pill** only on filter chips and the status
  badge. No other radius.
- Structure comes from **1.5 px ink outlines** and `rule` hairlines, not from shadows or tinted fills.
- Home tiles are not identical: the building letter is huge (72), and the tile's left edge carries the
  crowding color as a 6 px bar. The tile order is fixed (A, B, D, E, F, Bibliothèque).
- Floor plans read as drawings: ink walls, room fill by availability, **diagonal hatching** for a class
  in progress, room numbers in Barlow Condensed. The selected room gets a `route` outline.
- The itinerary is a real sequence, so it is drawn as a transit line: a vertical `route` line with a
  stop at each step. Only there may steps be numbered or joined by a line.
- The reservation confirmation looks like a **ticket**: room id very large, time range, a dashed tear
  line, the confirmation code below it.

## Quality floor (unchanged from SPEC §5)

Touch targets 44 px / 48 dp or more. Contrast AA in both themes. Visible focus (`route`, 2 px offset).
Reduced motion respected. Works at 320 dp wide with the largest system font and display size: rows wrap,
nothing overlaps, no horizontal scroll.

## Platform extras

- **Web:** dark mode that follows `prefers-color-scheme`, with a header toggle (system / clair /
  sombre) remembered in `localStorage`. Home: the campus map and the tiles sit together on desktop.
- **Android:** night theme uses the dark column. On screens 600 dp wide or more, Home shows the campus
  map beside the tiles (two panes), as the web already does. Phones stay single column.

## Do not

Cream backgrounds with serif display type, terracotta accents, near-black with a neon accent, a shadow
under every card, gradient washes, monospace for small labels, "A · B · C" meta strings, "→" on every
button, fade-and-slide entrances on every section.
