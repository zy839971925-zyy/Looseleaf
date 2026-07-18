# Looseleaf Core Compose Rebuild Design

## Status

Proposed for implementation after review.

## Product intent

Looseleaf is an Android-first, offline notebook application. The first rebuilt release must make a dependable local note workflow feel calm, immediate, and intentional.

The experience combines Apple-like interaction principles with a Claude-like work surface:

- Direct manipulation, predictable hierarchy, clear system-back behavior, and restrained motion.
- Quiet, text-first visual presentation with low-contrast surfaces and strong information hierarchy.
- No imitation of either product's proprietary visual assets or layout.

The implementation remains Kotlin and Jetpack Compose. A PWA is out of scope because it would replace reliable Android integrations already present in the product: Room and file storage, SAF import/export, Android share intents, and widgets.

## Delivery sequence

### Phase 1: dependable local core

Ship and verify this closed loop before restoring advanced product areas:

1. Create a notebook.
2. Create a page within that notebook.
3. Edit text and observe save state.
4. Navigate back and see the page and accurate notebook page count.
5. Import text or Markdown into a notebook.
6. Search page titles and body content.
7. Export one notebook through Android's document picker.

### Phase 2: interaction and visual depth

Apply the complete design system to the core flow, including motion, empty states, dark theme, reduced-motion behavior, accessibility labels, and viewport validation.

Phase 2 may proceed page-by-page only after each Phase 1 route has functional loading, success, failure, and retry states.

### Deferred capabilities

AI actions/chat, batch export, backup/restore, widgets, shortcuts, cover-image customization, and preference features remain out of the primary navigation until each has a real end-to-end workflow and test coverage. They must not be represented by dead controls.

## Information architecture

The root navigation uses three destinations:

- Notebooks: home, recent pages, and all notebooks.
- Search: global search for page titles and body content.
- Settings: appearance and only verified maintenance actions.

The current notebook and editor are detail destinations, not root tabs.

### Home: notebooks

The Home screen has a compact top app bar with search and overflow actions. It contains:

- A small recent-pages section when data exists.
- A two-column responsive notebook grid using low-radius cover tiles.
- A compact empty state with a single primary notebook creation action.
- A floating add action that opens a modal bottom sheet with New notebook and Import content.

Notebook context actions live in an overflow menu, not hidden-only gestures: Rename, Export, and Delete. Long press may reveal the same menu as an enhancement but is not the sole path. Delete requires a confirmation dialog containing the notebook name and page count.

### Notebook detail

The Notebook screen has a top app bar with back, title, page count, and overflow actions. Pages appear in a scan-friendly vertical list rather than a card-stack carousel.

The primary action is an icon-only add page button with an accessible label. Adjacent secondary actions are Import text/file and Sort pages. Long press enters explicit selection mode; it never performs destructive work immediately.

A successful create, import, or delete updates page rows and the displayed page count in the same observed state update.

### Editor

The editor is full-screen and content-led. The top app bar includes:

- Back.
- A non-interactive save state: Editing, Saving, Saved, or Save failed.
- More actions: Rename, share, export page text, and future AI actions when verified.

Text uses the available vertical space. The editor has no enclosing decorative card. An autosave debounce does not obscure typing; final navigation waits for an in-flight save. A failure leaves content visible and presents a retry action.

### Import

Import is launched from the home add sheet or notebook detail. It supports direct text, Markdown, and system file selection in the first release.

The import route must display an operation state machine: choosing source, configuring split, importing with progress, success including actual imported count, or failure with an actionable message and retry. There is no enabled Start import control without an action.

### Search

Search is a root destination and also supports notebook-scoped search. The top app bar provides a working back path when entered as a detail destination.

The ViewModel owns a debounced query pipeline that cancels previous searches. Queries shorter than the defined threshold display guidance, not an empty-result error. Results display title, notebook name, and a real body-content snippet. Tapping a result opens the page editor.

### Export

Notebook export is an explicit action in the notebook overflow menu. The format choice dialog can always be dismissed. The UI presents Preparing, writing, completed, and failed states based on the actual asynchronous work. The Android document picker remains the output target.

## Visual system

### Color and surfaces

The default light palette uses a soft neutral background, a slightly elevated paper surface, muted graphite text, and one restrained green accent. The dark palette uses charcoal surfaces and warm white text; it is not a blue-black inversion.

Semantic colors are reserved for state:

- Accent green: selected navigation, primary action, focus, and completion.
- Red: destructive confirmation and error only.
- Amber: non-blocking warning only.
- Neutral gray: secondary labels, dividers, disabled state.

There are no gradients, decorative blobs, or large visual illustrations in core productivity views.

### Typography

Use Android system typography with a clear hierarchy. Display scale is restricted to major page titles. Lists and tool surfaces use compact headings. Body text is optimized for note reading and editing. Letter spacing stays at zero. Font scaling must not cause clipping or overlap.

### Layout

Pages are full-width work surfaces. Repeated notebook items may be tiles; sections are not nested cards. Corners are small and consistent. Use stable grid tracks, fixed icon-button bounds, and content-aware text wrapping.

Touch targets meet Android accessibility guidance. Icon-only controls provide meaningful content descriptions. Disabled controls explain why they cannot run when the reason is not obvious.

## Interaction and motion

Motion supports orientation and feedback, never decoration:

- Detail navigation uses a short horizontal enter/exit transition aligned with forward/back direction.
- List additions fade and translate a small fixed distance; deletions shrink then remove.
- Bottom sheets and dialogs use Material motion appropriate to the system surface.
- Save, import, and search changes animate locally without moving surrounding controls.
- All motion has stable geometry and can be disabled or reduced through the app preference and Android motion settings.

No card-swipe affordance, draggable progress bar, or gesture-only command is included unless the corresponding gesture is implemented and tested.

## State ownership and functional guarantees

Each feature owns an explicit UI state rather than relying on scattered local flags:

- Home: notebooks, recent pages, creation/deletion request, and feedback events.
- Notebook: metadata, pages, sorting, selection state, and operation feedback.
- Editor: page content, dirty status, save status, and recoverable error.
- Import: source, split configuration, progress, completed count, and error.
- Search: query, debounce/loading state, results, and failure state.
- Export: format selection, operation status, and error.

State changes are emitted from ViewModels and observed by Compose. The UI never shows success before the underlying coroutine completes. A visible action either invokes a verified operation or is omitted from this release.

## Known defects that Phase 1 resolves

- Wire notebook context menu to a visible overflow action and working long-press enhancement.
- Render a SnackbarHost or inline feedback for create/delete outcomes.
- Wire notebook clipboard/direct-input paths to import.
- Remove or implement inert card-swiping and page-progress callbacks.
- Synchronize editor content with completed transformations and visible save state.
- Replace the inert import action and await actual import completion.
- Surface import errors and retry actions.
- Make search back navigation work; debounce/cancel stale searches; include body content.
- Update notebook page counts after page mutations.
- Make export dialog dismissal and export state correct.
- Remove misleading Clear cache behavior from the rebuilt settings surface until it only clears disposable data.

## Verification strategy

### Automated tests

- Unit tests for all operation state transitions, including failure and retry.
- Repository tests for page-count maintenance and body-content search.
- Compose UI tests for home create flow, page create/edit/save flow, import result feedback, search opening a page, and export dialog cancellation.
- Navigation tests for all Phase 1 routes and system-back behavior.

### Visual and interaction validation

Run on an Android emulator or device at phone and tablet widths in light and dark themes. Capture screenshots for Home, empty Home, Notebook, Editor, Import progress/failure, Search threshold/results, and Export dialog.

Check each screenshot for text clipping, overlapping controls, touch-target sizing, color contrast, motion stability, and system inset handling. Exercise every visible Phase 1 control; no click target may be accepted as complete until it triggers the described operation or a deterministic state message.

## Acceptance criteria

- The seven-step Phase 1 local workflow works without restarting the application.
- Every visible Phase 1 control has working behavior and accessible labeling.
- All success, loading, and error feedback derives from completed work rather than predicted work.
- Notebook counts, page lists, and search results remain correct after create, edit, import, and delete operations.
- The Home, Notebook, and Editor screens share one visual system across light and dark themes.
- Motion is short, stable, interruptible, and reduced when requested.
- Emulator/device screenshots show no overflow, overlap, or missing critical visual state.
