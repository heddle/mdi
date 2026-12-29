# MDI – Multi-Document Interface for Scientific Applications

![Maven Central](https://img.shields.io/maven-central/v/io.github.heddle/mdi)
![License](https://img.shields.io/badge/license-MIT-blue)
![Java](https://img.shields.io/badge/Java-17+-orange)
[![arXiv](https://img.shields.io/badge/arXiv-2602.21026-b31b1b.svg)](https://arxiv.org/abs/2602.21026)


MDI is a Java framework for building scientific desktop applications with:

- Interactive plotting  
- Simulation engines  
- Multi-view modular architecture  
- Extensible tools and layered drawing  
- Undo and redo for supported item edits  
- Distribution via Maven Central  

It is built on pure Swing for long-term JVM stability, with only a small set of well-established runtime dependencies (listed under [Installation](#installation)).

---

## Why MDI?

Scientific desktop applications have different needs than typical GUI apps:

- Long-running simulations  
- Real-time data visualization  
- Multi-document workflows  
- Precise rendering control  
- Stability across Java versions  

MDI provides architectural infrastructure for these use cases.

It is not just a widget toolkit.  
It is a foundation for building complete scientific applications.

---

## Key Features

### Multi-Document Architecture

Each window (“view”) operates independently while sharing:

- Messaging infrastructure  
- Common models  
- Simulation engine integration  
- Extensible toolbars  
- Layered drawing support  

---

### Images of Views

Right-click a view and choose **Save Image…** to save a PNG file or copy the
picture to the clipboard, at 1, 2 or 4 times its size on screen. Capture just
the content, or the entire view with its toolbar and side panels. Lines and
text are drawn again at the larger size; pictures, terrain shading and 3D
scenes are only enlarged.

---

### Integrated Plotting (sPlot)

The built-in plotting module provides:

- Thread-safe curve updates  
- Swing EDT-safe rendering  
- Curve fitting  
- Histograms, heatmaps, and scalar fields drawn as images  
- Optional equal scales on both axes, and ticks at round numbers  
- Save and open plots as JSON, and import or export XY data as CSV  
- Lock-free staging queues for background updates  
- Coalesced repaint events  

Plots can safely receive data from worker threads without repaint storms.

---

### Built-In Simulation Framework

MDI includes:

- Step-based simulation engines  
- Cancel support  
- Reset hooks  
- Coordinated view refresh  
- Background execution integration  

Ideal for:

- Physics demonstrations  
- Optimization visualizations  
- Network simulations  
- Educational tools  

#### One-shot background tasks

Calculations that produce one result do not need to be expressed as an
artificial one-step simulation. Create a typed `TaskHandle`, register listeners
while it is still unstarted, and then start it:

```java
TaskHandle<Result> handle = BackgroundTasks.create(context -> {
    context.reportIndeterminateProgress("Building matrix…");
    Matrix matrix = buildMatrix();

    context.throwIfCancellationRequested();
    context.reportProgress(0.5, "Solving…");
    return solve(matrix);
});

handle.addListener(new TaskListener<>() {
    @Override
    public void onSucceeded(TaskHandle<Result> source, Result result) {
        // Runs on the Swing EDT; it is safe to update a view here.
        showResult(result);
    }

    @Override
    public void onFailed(TaskHandle<Result> source, Throwable error) {
        showFailure(error);
    }
});

handle.start();
```

The task body runs on MDI's daemon simulation thread. Progress, messages, and
listener callbacks use the simulation engine's EDT-safe, coalesced delivery.
Cancellation is cooperative: call `handle.cancel()` from the UI and check
`context.isCancellationRequested()` or
`context.throwIfCancellationRequested()` inside lengthy loops.

For a standard UI, embed `new TaskControlPanel<>(handle)`. It supplies Start
and Cancel buttons, progress and status displays, and elapsed time. For concise
fire-and-observe work, `BackgroundTasks.submit(task)` creates and starts a
handle immediately; use `create` when listeners must see every lifecycle event.

Existing step-oriented simulations can use the additive
`SimulationListener.onCompleted(...)` callback when they need one terminal hook
covering success, explicit stop, cancellation, and failure. Existing
`onDone`, `onFail`, and `onCancelRequested` behavior is unchanged.

---

### Layered Drawing System

Views support:

- Items  
- Layers  
- Mouse interaction  
- Selection tools  
- Virtual desktop behavior  

This makes it easy to build:

- Network graphs  
- Geometric editors  
- Data overlays  
- Interactive teaching tools  

---

### Undo and Redo

MDI supports undo and redo for common item-editing operations, including movement,
resizing, rotation, styling, and text changes. A completed gesture is recorded as a
single edit rather than a sequence of mouse movements.

The implementation uses Swing's undo infrastructure, with a separate edit history
for each container. Standard item classes provide state snapshots; custom items
can participate by implementing `captureState()` and `restoreState(ItemState)`.

Undo and redo are available through keyboard shortcuts and popup-menu commands.
Undoable creation and deletion are also supported, with restrictions for connectors
and items with attached connectors. Not every custom operation is automatically
undoable; application-specific tools must record appropriate edits.

---

## Compatibility

[COMPATIBILITY.md](COMPATIBILITY.md) sets out what is public API, what each kind
of release may change, and what your subclasses can rely on.

---

## Installation

MDI is available on Maven Central:

```xml
<dependency>
    <groupId>io.github.heddle</groupId>
    <artifactId>mdi</artifactId>
    <version>1.6.0</version>
</dependency>
```

Maven pulls in MDI's runtime dependencies automatically:

| Dependency | Used for |
|---|---|
| [FlatLaf](https://www.formdev.com/flatlaf/) and `flatlaf-extras` | Look and feel, and SVG icons (rendered through JSVG, which `flatlaf-extras` brings in) |
| [Apache Commons Math](https://commons.apache.org/proper/commons-math/) | Curve fitting in sPlot |
| [Gson](https://github.com/google/gson) | JSON handling, including GeoJSON map data |

---

## Hello MDI

The following minimal example creates an MDI application with a single `DrawingView`:

<img src="docs/images/helloMDI.png" width="800">

This example demonstrates:

- Creating an MDI application by extending `BaseMDIApplication`
- Configuring a `DrawingView` using key–value properties
- Adding initial content once the virtual desktop is ready

```java

public class HelloMDI extends BaseMDIApplication {

    private final DrawingView drawingView; // only view

    public HelloMDI(Object... keyVals) {
        super(keyVals);
        // Set to a fraction of screen.
        Dimension d = WindowPlacement.screenFraction(0.4);

        // Specify (bitwise) what will be on the toolbar.
        long toolBits = ToolBits.STATUS | ToolBits.DRAWINGTOOLS
                | ToolBits.ZOOMTOOLS | ToolBits.PAN;

        drawingView = new DrawingView(
                PropertyUtils.WORLDSYSTEM, new Rectangle2D.Double(0, 0, d.width, d.height),
                PropertyUtils.WIDTH, d.width,
                PropertyUtils.HEIGHT, d.height,
                PropertyUtils.TOOLBARBITS, toolBits,
                PropertyUtils.VISIBLE, true,
                PropertyUtils.BACKGROUND, Color.white,
                PropertyUtils.INFOBUTTON, true,
                PropertyUtils.TITLE, "Drawing View");
    }

    // Runs once after the outer frame is showing and Swing layout has stabilized.
    @Override
    protected void onVirtualDesktopReady() {
        // Desktop ready: safe to apply default placements and add content.
        drawingView.center();

        // Add some initial content to the drawing view.
        Layer layer = drawingView.getContainer().getAnnotationLayer();
        CreationSupport.createRectangleItem(layer, new Rectangle(50, 50, 100, 100));
    }

    // Main method to launch the application.
    public static void main(String[] args) {
        BaseMDIApplication.launch(() ->
                new HelloMDI(
                        PropertyUtils.TITLE, "Hello MDI",
                        PropertyUtils.FRACTION, 0.8));
    }
}
```
---

## Demo Application

The repository includes a full-featured `DemoApp` showcasing:

- DrawingView and interactive item editing
- PlotView (sPlot integration)
- Network layout and optimization demos
- Traveling Salesperson simulation
- Interactive 2D geographic mapping
- Simulation framework examples

To run the demo from the project source:

```bash
mvn clean package
mvn exec:java -Dexec.mainClass="edu.cnu.mdi.app.DemoApp"
```
Here is one of the views running inside the DemoApp:
<img src="docs/images/tsp.png" width="900">
