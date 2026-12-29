# Changelog

All notable changes to the MDI Scientific Visualization Framework are documented
in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/).

No changelog was kept during development prior to this file, so the entry below
for 1.2.2 has been reconstructed from the commit history between the `v1.2.1`
tag and release. For versions 1.2.1 and earlier, see the corresponding `vX.Y.Z`
git tags.

## [Unreleased]

## [1.6.0] - 2026-12-29

### Added

- `PlotParameters.setRoundTicks(true)` puts the ticks of linear sPlot axes at round
  numbers such as 0, 20, 40, whatever the limits are. Labels get only the decimals
  they need, and there are fewer ticks when the labels would not fit. It is off by
  default, is in the plot preferences as "Ticks at round numbers", and is saved with
  the plot. The Scalar Field demo uses it.

## [1.5.0] - 2026-12-28

### Added

- sPlot draws scalar fields as images: waves, potentials, temperatures, or
  anything else with a number at every place. Values may be negative, and cells
  without a finite value stay empty. Put the numbers in a `FieldData` and pass it
  to `new PlotData(field)`. The legend shows the color scale, and the plot can be
  zoomed, edited and saved like any other. For a moving picture, call `setValues`
  and then `repaint()` on the canvas.
- `PlotParameters.setZRange(zMin, zMax)` fixes the color scale of a scalar field,
  and `setFieldSmooth(false)` shows its cells as plain rectangles.
- `PlotParameters.setEqualScale(true)` makes one unit as long in x as in y, so
  that circles stay round. The frame gets narrower or lower to fit; the limits do
  not change. It works for every kind of plot with linear axes, is in the plot
  preferences ("Same scale on both axes"), and is saved with the plot. The
  preference is grayed out for 1D histograms, bar plots and strip charts, where
  the axes are never comparable.
- Two diverging color maps, `ScientificColorMap.ORANGE_BLUE` and `BLUE_RED`, with
  white in the middle for zero. They also appear wherever a color map can be
  chosen. `isDiverging()` tells them from the others.
- A "Scalar Field" demo in the plot gallery: moving waves from two sources.

## [1.4.1] - 2026-12-26

### Added

- `PlotCanvas.placeBoxesAfresh()` chooses the automatic places of the legend and
  the extra text again. Call it when a plot is about to show something else.
  Whatever the user has dragged stays where it is.

## [1.4.0] - 2026-12-26

### Added

- A plot's legend finds its own place. It goes in the corner where it hides
  least of the data, or in the middle of a side if every corner is busy. With
  live data it moves only when another place is clearly better. Once the user
  drags it, it stays there.
- The extra text finds its own place in the same way. The legend has the first
  choice, and the extra text keeps clear of it.
- `PlotParameters.setLegendPlacement(BoxPlacement)` and `setExtraPlacement`
  put them in a corner of your choice instead. The choices are also in the plot
  preferences, and are saved with the plot.

### Changed

- Legends used to start at the top left of the canvas, over the y axis. Every
  plot that shows one will look different.
- The extra text used to start at the top right, partly above the plot area.
- Both stay inside the plot area when they are dragged or the window shrinks,
  and the legend is drawn over the extra text if they meet.

## [1.3.0] - 2026-12-25

### Added

- **Save Image…** in every view's popup menu. It saves a PNG file or copies to
  the clipboard, at 1, 2 or 4 times the size on screen, of either the content
  area or the entire view (title bar, menus, toolbar and side panels). Larger
  images are painted again, not enlarged, and the file records a matching
  resolution so that it pastes at its original size. Pictures, terrain shading
  and OpenGL (MDI-3D) scenes gain no detail. API: `BaseView.saveImage()`,
  `BaseView.addViewPopupTrigger(Component)` and
  `GraphicsUtils.getComponentImage(Component, int)`.
- The popup menu now also opens on plot views, the log view and the JSON view.

### Changed

- The demo map keeps the Mercator projection in proportion instead of
  stretching it to fill the window, so the highest latitudes are out of view
  until you zoom out or make the window taller. Its box zoom now keeps the
  proportions too.
- The network declutter demo shows six lines of feedback under its plots, and
  so does the traveling salesperson demo.
- `EvsTPlotPanel` draws accepted moves in a darker, less transparent gray.
- Note for subclasses: every view's popup menu gains the "Save Image…" item. A
  `PlotView`'s menu is now shown (right-click the plot), and holds that item and
  whatever you add to it; the undo and layer items it held, never visible, are
  gone.
- The camera button, and everything else that calls
  `TakePicture.takePicture(Component)`, shows the new dialog.

### Fixed

- On macOS, an image copied to the clipboard now pastes into browsers and
  Electron applications, which reported that they could not process it. Java
  labels uncompressed TIFF data as PNG and JPEG there; real PNG and JPEG data
  are now supplied. (Word and PowerPoint, which read the TIFF, already worked.)
- A canvas in a scroll pane no longer paints outside the visible area.
  `BaseContainer.clipBounds` now narrows the current clip instead of replacing
  it.
- Saving an image over a larger file no longer leaves the end of the old file
  behind.
- A failure to save an image is reported, not only logged.
- A view's info button always shows that view's information. The views in a
  window share one dialog, and after it had shown another view's information,
  going back to the first view only brought the dialog forward.

## [1.2.5] - 2026-11-25

### Added

- A [compatibility policy](COMPATIBILITY.md): what is public API, what each kind
  of release may change, and what subclasses can rely on. The build now checks
  the public and protected API against the last release (japicmp) and fails on
  an incompatible change.

### Fixed

- Undo and redo now report what they changed to a layer's
  `ItemChangeListener`s: `MOVED`, `RESIZED` or `ROTATED` for a gesture, and
  `MODIFIED` for style and text edits, once every item has been restored. In
  1.2.4 they changed items silently, so an application that kept its own data in
  step with its items (such as the n-body demo) disagreed with the canvas after
  an undo. `ItemEdits.changedStates` has a new overload taking the
  `ItemChangeType` to report.
- Note for subclasses: a subclass of an undoable item inherits undo support. If
  it has editable state of its own, add it to `captureState()`/`restoreState`, or
  return `null` from `captureState()` to opt out.

## [1.2.4] - 2026-11-18

### Added

- **Undo and redo for item editing** in `BaseContainer`-based views. Cmd/Ctrl+Z
  undoes and Cmd/Ctrl+Shift+Z (or Ctrl+Y) redoes, and the view's right-click
  menu gains "Undo"/"Redo" entries labelled with the edit (for example "Undo
  Move"). Moving, resizing and rotating items (a group drag is one step),
  restyling them, editing text, creating items with the creation tools, and
  deleting items are all undoable, up to `BaseContainer.UNDO_LIMIT` (100) steps.
  A deleted item is kept, not disposed, until its history entry expires, so
  undoing a deletion restores the very same object. API: `IContainer.canUndo()`,
  `canRedo()`, `undo()`, `redo()` and the matching presentation names (default
  methods, so existing implementations are unaffected);
  `BaseContainer.getUndoManager()`, `recordEdit(UndoableEdit)`,
  `clearUndoHistory()` and `deleteSelectedItemsUndoably()`;
  `AItem.captureState()`/`restoreState(ItemState)`, with which an item opts in
  to having its edits undone (the default is not to, so an item type is never
  restored incorrectly); `Layer.detach(AItem)`/`reattach(AItem, int)`; and
  `BaseToolHandler.recordCreated(String, AItem)` for tool handlers that create
  their own item types. Map items are undoable too: lines, polylines, polygons,
  points, military symbols and text labels can be moved, resized and rotated
  (and have their style, text, location edits and placement undone) like any
  other item. Items of a custom class that has not opted in are not yet undoable
  when moved, resized or rotated, though creating and deleting them is. Deleting an item that has connectors, or deleting a connector, is done
  as before and clears the history, as does any deletion made outside it (for
  example `Layer.remove`), because those dispose the item.
- **CSV import and export for sPlot** (`CsvPlotIO`). `PlotView`'s File menu has
  "Import Data (CSV)..." and "Export Data (CSV)...", and a `.csv` file dropped on
  a `PlotView` is imported as a new plot. CSV carries data only: curve names,
  points and optional y errors, plus the plot title and axis labels as
  `# title:`, `# xlabel:` and `# ylabel:` header comments. Styling, axis limits
  and fits stay in the `.plot.json` format. Export writes one point per row
  (`curve,x,y[,e]`) with full numeric precision, so a round trip reproduces the
  data exactly. Import also accepts a wide layout (`x,curve1,curve2,...`, blank
  cells meaning no point) and headerless numeric files. Malformed values are
  rejected with the offending line number. XY plots only; histograms are not
  supported.
- `Environment.setConfigurationDirectory(File)` chooses the directory that
  holds the layout configuration file (`~/.<application>.xml`). It defaults to
  the user's home directory, as before; passing `null` restores the default.

### Fixed

- Editing a text item (`TextItem`) through its edit dialog no longer snaps a
  resized box back to the text's natural size. Changing only colors keeps the
  box exactly as it was; changing the text or font keeps a resized box's size
  (growing it only if the new text would not fit), and still refits a box that
  was never resized.

### Removed

- Dropped the unused Apache Batik dependencies (`batik-transcoder` and
  `batik-codec`). SVG icons are rendered by FlatLaf's `FlatSVGIcon`, which
  uses JSVG. Applications that relied on Batik arriving transitively through
  MDI must now declare it themselves.
- Dropped the Jackson dependency (`jackson-databind`). The GeoJSON country
  and city loaders now parse with Gson, which MDI already used elsewhere, so
  MDI has a single JSON library. Loaded data is unchanged. The loaders now
  reject trailing content after the JSON document, which Jackson ignored.
  Applications that relied on Jackson arriving transitively through MDI must
  now declare it themselves.

## [1.2.3] - 2026-09-15

### Added

- **"Recent Shapefiles" menu**: a persistent, most-recently-used list of
  loaded `.shp` files under the Shapefiles menu's "Open Shapefile...",
  populated by both the menu and drag-and-drop, matching sPlot's existing
  "Recent Plots". A file that fails to load, or is later found missing, is
  pruned rather than left as a dead entry.
- **Equal Earth map projection**, available alongside Mercator,
  Orthographic, Mollweide, and Lambert Azimuthal Equal-Area projections.
- Persistent, per-purpose last-directory tracking for file dialogs. The new
  `FileDialogs.lastDirectory()` and `rememberDirectory()` methods also let
  custom file choosers share the same remembered locations.
- Previously open lazy views can now be reopened automatically at startup,
  with their saved positions and Views-menu state restored.
- Delayed hover callbacks are now enabled for every `BaseContainer`-based
  view. `FeedbackPane.stripStyle()` is available for converting styled
  feedback strings to plain hover-popup text.
- `PlotView` accepts the `ADDFEEDBACK` property, allowing applications to
  create plot views without a feedback pane.

### Changed

- MDI child views now use outline-only dragging, improving responsiveness for
  content-heavy views such as detector displays and maps.
- `StartupWindow` remains above the application window until explicitly
  closed.
- Removed repeated post-show repaint pulses that could freeze the Swing event
  thread for several seconds in applications with complex virtual desktops.
- `Environment.dataDirectory` is now strictly an application-configured
  default; opening or saving files no longer overwrites it with the most
  recently used directory.

### Fixed

- Shapefile drag-and-drop on the map view (`MapView2D`, and therefore
  `RadarView`) never worked — dropping a `.shp` file onto the map silently
  did nothing. File-drop was never wired up in the first place, and once it
  was, a pre-existing raw AWT drop target for NATO military symbols on the
  same component unconditionally shadowed it. Both are fixed.
- Saved-layout restoration could shift every view by the stale column of the
  last view created; virtual-desktop column bookkeeping is now synchronized
  after applying a saved layout.
- Restoring lazy views at startup could leave stale italic placeholders in the
  Views menu and navigate the virtual desktop to the last restored view's
  column.
- Moving the mouse over a `PlotView` configured without a feedback pane no
  longer throws a `NullPointerException`.

### Documentation & Testing

- Added regression tests for shapefile drag-and-drop and recent files,
  persistent file-dialog directories, saved lazy-view state, desktop drag
  mode, map projection round trips, and hover feedback.

## [1.2.2] - 2026-08-31

### Added

- **Mapping subsystem** (`edu.cnu.mdi.mapping`), new in this release: 2D map
  views with four built-in projections (Mercator, Orthographic, Mollweide,
  Lambert Azimuthal Equal-Area); country-fill, ETOPO5 terrain, graticule, and
  country-boundary layers, plus an optional city layer; a capability-driven
  layer-style editor; a map control panel for switching projection and theme;
  support for registering custom application-supplied projections; shapefile
  loading and rendering, including a Shapefiles menu, a DBF attribute-field
  selector dialog, and per-layer style editing; and multi-tick color-scale
  legends.
- **Simulation subsystem** (`edu.cnu.mdi.sim`): substantially expanded genetic
  algorithm and simulated-annealing support, including an image-evolution demo
  problem, a robust-statistics-based initial-temperature heuristic
  (`EnergyDistributionHeuristic`), a `TaskControlPanel` for one-shot background
  tasks, and a network-decluttering force-directed layout demo.
- New Swing components: `VerticalFlowLayout`, `CheckBoxArray`,
  `LabeledTextField`, an aspect-ratio-preserving panel host, and a
  FlatLaf-aware font-factory helper (`Fonts`).
- `StartupWindow`: an optional lightweight startup window showing application
  metadata and live log history while the main frame comes up.
- `BaseMDIApplication.exitOnClose()`: opt-in hook to terminate the JVM when the
  application frame closes.
- Clipboard support for `TakePicture`, alongside file export.
- Support for reversed world axes in container coordinate systems.
- `CreationSupport.defaultConfigureItem` is now public, so applications can
  reuse the framework's default item-configuration flags directly.

### Changed

- Tiled view layout controls improved; application views now stay above the
  virtual-desktop navigator instead of behind it.
- The JSON view is hidden by default.
- `ShapefileCountryLoader.load()` now throws `IOException` on a `.shp`/`.dbf`
  record-count mismatch instead of silently substituting an empty attribute
  row and dropping the affected countries with no warning.
- `IpField.setText()` now sets the given text verbatim, like the standard
  `JTextField` contract, instead of silently substituting a hardcoded
  `127.0.0.1` for any text that fails validation; validity is still tracked
  via `validText()`.
- `VerticalFlowLayout.minimumLayoutSize()` is now computed from the contained
  components' actual minimum sizes, instead of returning the parent's
  current (possibly not-yet-laid-out) size.
- `APointerButton`'s gesture-start dispatch now correctly distinguishes
  click-based rubberband policies (Polygon, Polyline, Line, RadArc,
  TwoClickLine) from drag-based ones.
- `RubberTwoClickLine` now correctly reports its own policy instead of
  inheriting `RubberLine`'s.
- `DraggableRectangle`/plot overlays: dragging state is only considered
  "moved" once an actual drag begins, not on every mouse release — fixes
  `ExtraText` losing its default position after the first click anywhere on
  a plot canvas.
- `HistoCurve.clearData()` now honors the documented `ACurve` contract (safe
  to call off the Swing EDT) instead of throwing when called off-EDT.
- `Histo2DData`'s backing bin storage is no longer publicly mutable, closing
  a gap in its documented thread-safety guarantee.

### Fixed

- Adaptive graticule spacing bug on the map view.
- Polygon map rendering across the antimeridian seam.
- Plot image capture (`TakePicture`) losing the title, legend, and axis
  labels.
- Null-frame-size guard in `BaseView`'s `FRACTION`-based sizing.
- Color-scale legend layout now respects component borders.
- Startup painting hardened on macOS; the virtual desktop's initial paint is
  finalized correctly on startup.

### Documentation & Testing

- Full pass over the public/protected API for Javadoc accuracy and
  completeness: corrected roughly 65 instances of missing, stale, or
  actively misleading documentation across every package (wrong documented
  defaults, claimed exceptions that don't occur, stale field/class
  references, and copy-pasted descriptions that no longer matched the code
  they described).
- Added roughly 110 new unit tests targeting previously-untested core logic,
  including the plot coordinate-transform pipeline (`PlotCanvas
  .setWorldSystem()`), great-circle geodesic math, genetic-algorithm and
  simulated-annealing operators, gesture-classification priority, and
  histogram peak-finding.
- Chapters 1–9 of the MDI reference book were independently verified against
  the current source and corrected where they had drifted.

[Unreleased]: https://github.com/heddle/mdi/compare/v1.2.3...develop
[1.2.3]: https://github.com/heddle/mdi/compare/v1.2.2...v1.2.3
[1.2.2]: https://github.com/heddle/mdi/compare/v1.2.1...v1.2.2
