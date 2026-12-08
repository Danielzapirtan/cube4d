# Cube4D Repository Guide

## Project shape

- This is a dependency-free, static 4D twisty-puzzle demo. The complete application is in `index.html`: HTML structure, CSS, and browser JavaScript are all embedded.
- The app has three tabbed views: the original dashboard, an isometric canvas projection, and a compact lite view. All views share the same in-memory puzzle state and move history.
- There is no package manifest, build system, test framework, or lint configuration.
- `index.html` is the browser entry point. Do not introduce module imports or external asset dependencies unless the project structure is intentionally expanded.

## Run locally

Open `index.html` directly in a browser, or serve the repository for browser features that require HTTP:

```sh
python3 -m http.server 4173
```

Then use `http://localhost:4173/`.

There are currently no automated build, lint, or test commands. Verify behavior in a browser, including desktop and narrow layouts.

## Architecture

The script is wrapped in an IIFE with `"use strict"` and maintains the puzzle as in-memory state:

- `axes` is the fixed axis order `["x", "y", "z", "w"]`; coordinates are 4-vectors with values `0`, `1`, or `2`.
- `cubies` is the 81-cubie state for the `3 x 3 x 3 x 3` puzzle. Each cubie has a `coord` and a `stickers` map keyed by normals such as `x-`, `x+`, and `w+`.
- `makeSolved()` creates the solved state. Sticker colors are assigned only to cubies on the outer boundary; `colors` maps normal directions to display names and CSS colors.
- `performMove(plane, fixedAxis, layer, direction, record)` is the core 4D move implementation. It selects a plane and slab, permutes cubie coordinates in the plane, and rotates sticker normal vectors so stickers stay attached to their cubies. `rotate()` adapts the dashboard controls to that operation.
- `renderFaces()` projects the eight hyperfaces (`x-/x+`, `y-/y+`, `z-/z+`, `w-/w+`) into the DOM. For each face it scans the boundary cubies and renders three 3 x 3 depth rows.
- `renderLiteFaces()` lays out the same eight faces compactly. `drawHypercube()` projects the 4D cubie lattice to a 2D canvas and draws translucent cubie frames plus oriented sticker solids; the fullscreen control expands that view.
- `moveHistory` records move notation for display and undo. `undo()` restores the plane, fixed axis, and layer, then applies the inverse rotation without adding a history entry.
- Scramble applies 20 random valid moves through `performMove()`; reset reconstructs the solved state.
- The two alternate views restrict move selection to outer hyperfaces: the selected face chooses the fixed axis and outer layer; the remaining three axes provide three valid rotation planes.

## State and DOM conventions

- Coordinates use integer grid positions, with `1` as the middle coordinate and `0`/`2` as outer positions.
- Move plane and fixed slice are both derived from the control selections: a plane has two of the four axes, and `populateSliceAxes()` populates the fixed-axis control with the remaining two axes.
- Position notation is displayed as `-1`, `0`, or `+1`, corresponding to coordinate indices `0`, `1`, or `2`.
- Rendering is centralized through `render()` -> `renderFaces()` and `renderHistory()`. Prefer updating `cubies`, `moveHistory`, or `changedFaces` and calling `render()` rather than manipulating rendered face cards directly.
- `changedFaces` is a set of normal keys used to trigger face-turn highlighting in the dashboard and lite view; `render()` clears it after refreshing all views.
- DOM construction is intentionally done with `document.createElement()`/`replaceChildren()` and inline style variables for puzzle face and sticker colors. Preserve accessible labels and the existing `aria-live` behavior when changing rendered elements.

## Editing constraints

- Keep the application self-contained in `index.html`; avoid adding dependencies or build tooling for small changes.
- Preserve the 4D model semantics when modifying rotations: a move is a slab permutation, not an independent 2D face turn.
- Changes to axis, plane, color, or face definitions must remain consistent across `axes`, `colors`, `populateSliceAxes()`, `rotate()`, and `renderFaces()`.
