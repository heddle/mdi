package edu.cnu.mdi.splot.plot;

import java.awt.Color;
import java.awt.Font;
import java.util.EnumSet;
import java.util.Vector;

import edu.cnu.mdi.ui.colors.ScientificColorMap;
import edu.cnu.mdi.ui.fonts.Fonts;

/**
 * A centralized, mutable set of visual and behavioral parameters used by a
 * {@link PlotCanvas}.
 * <p>
 * <b>Fluent API:</b> All mutator methods (methods that change internal state)
 * return {@code this} so calls can be chained, e.g.
 *
 * <pre>
 * params.setPlotTitle("My Plot").setXLabel("t (s)").setYLabel("V (m/s)").mustIncludeYZero(true).setLegendDrawing(true);
 * </pre>
 */
public class PlotParameters {

	/**
	 * Axes scale types.
	 */
	public static enum AxisScale {
		LINEAR,
		LOG10
	}

	// axis scales
	private AxisScale _xScale = AxisScale.LINEAR;
	private AxisScale _yScale = AxisScale.LINEAR;

	// rendering hints
	private EnumSet<RenderHint> renderHints = EnumSet.noneOf(RenderHint.class);

	// Z scale (for heatmaps / 2D histograms)
	private boolean _logZ = false;
	private ScientificColorMap _zColorMap = ScientificColorMap.VIRIDIS;
	private boolean _showEmptyBins = false;

	// scalar field images; NaN means that the data decide
	private double _zMin = Double.NaN;
	private double _zMax = Double.NaN;
	private boolean _fieldSmooth = true;


	// are the ticks at round numbers?
	private boolean _roundTicks = false;

	// is one unit as long in x as in y?
	private boolean _equalScale = false;

	//reverse axes?
	private boolean _reverseXaxis = false;
	private boolean _reverseYaxis = false;

	// for legend
	private Font _textFont = Fonts.plainFontDelta(-2);
	private Color _textFillColor = new Color(248, 248, 248, 224);
	private Color _textTextColor = Color.black;
	private Color _textBorderColor = Color.black;

	// for extra text
	private Font _extraFont = Fonts.plainFontDelta(-2);
	private Color _extraFillColor = new Color(248, 248, 248, 224);
	private Color _extraTextColor = Color.black;
	private Color _extraBorderColor = Color.black;

	// force include zero on plots?
	private boolean _includeYZero = false;
	private boolean _includeXZero = false;

	// how axis limits are determined
	private LimitsMethod _xLimitsMethod = LimitsMethod.ALGORITHMICLIMITS;
	private LimitsMethod _yLimitsMethod = LimitsMethod.ALGORITHMICLIMITS;

	// legend related
	private int _legendLineLength = 70;
	private boolean _legendBorder = true;
	private boolean _drawLegend = true;
	private BoxPlacement _legendPlacement = BoxPlacement.AUTOMATIC;

	// extra text
	private boolean _extraBorder = true;
	private boolean _drawExtra = true;
	private String[] _extraStrings;
	private BoxPlacement _extraPlacement = BoxPlacement.AUTOMATIC;

	private Font _titleFont = Fonts.plainFontDelta(8);
	private Font _axesLabelFont = Fonts.plainFontDelta(2);
	private String _plotTitle = "No Plot";
	private String _xLabel = "X Data";
	private String _yLabel = "Y Data";
	private Font _statusFont = Fonts.plainFontDelta(-2);

	// annotating lines
	private final Vector<PlotLine> _lines = new Vector<>();

	// the canvas
	private final PlotCanvas _canvas;

	// for tick values
	private int _numDecimalX = 2;
	private int _minExponentX = 2;
	private int _numDecimalY = 2;
	private int _minExponentY = 2;

	// if we set ranges manually
	private double _manualXmin = Double.NaN;
	private double _manualXmax = Double.NaN;

	private double _manualYmin = Double.NaN;
	private double _manualYmax = Double.NaN;

	/**
	 * Create plot parameters for a canvas.
	 *
	 * @param canvas the owning canvas (not {@code null})
	 */
	public PlotParameters(PlotCanvas canvas) {
		_canvas = canvas;
	}

	/**
	 * Add a rendering hint.
	 * @param hint the hint to add
	 */
	public void addRenderHint(RenderHint hint) {
	    renderHints.add(hint);
	}

	/**
	 * Get the rendering hints.
	 * @return the rendering hints
	 */
	public EnumSet<RenderHint> getRenderHints() {
	    return EnumSet.copyOf(renderHints);
	}

	/**
	 * Set the rendering hints.
	 * @param hints the rendering hints
	 */
	public void setRenderHints(EnumSet<RenderHint> hints) {
	    renderHints = EnumSet.copyOf(hints);
	}

	/**
	 * Check whether a rendering hint is present.
	 * @param hint the hint to check
	 * @return true if the hint is present
	 */
	public boolean hasRenderHint(RenderHint hint) {
	    return renderHints.contains(hint);
	}

	/**
	 * Check whether bar plot rendering is requested.
	 * @return true if bar plot rendering is requested
	 */
	public boolean isBarPlot() {
	    return hasRenderHint(RenderHint.BARPLOT);
	}

	/**
	 * Check whether Z values (heatmap intensity) are displayed on a log10 scale.
	 * Applies to heatmap/2D histogram rendering only.
	 *
	 * @return true if log10 scaling is used for Z/intensity
	 */
	public boolean isLogZ() {
	    return _logZ;
	}

	/**
	 * Check whether to show empty bins in heatmap/2D histogram rendering.
	 *
	 * @return true to show empty bins
	 */
	public boolean showEmptyBins() {
	    return _showEmptyBins;
	}

	/**
	 * Get the color scale for Z values (heatmap intensity).
	 * Applies to heatmap/2D histogram rendering only.
	 *
	 * @return the Z color scale
	 */
	public ScientificColorMap getColorMap() {
	    return _zColorMap;
	}

	/**
	 * Set the color scale for Z values (heatmap intensity).
	 * Applies to heatmap/2D histogram rendering only.
	 *
	 * @param colorMap the Z color scale (null ignored)
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setColorMap(ScientificColorMap colorMap) {
	    if (colorMap != null) {
			_canvas.remoteFirePropertyChange(PlotCanvas.COLORMAPCHANGE, _zColorMap, colorMap);
	        _zColorMap = colorMap;
	    }
	    return this;
	}

	/**
	 * Set the values at the two ends of the color scale of a scalar field image.
	 * Values beyond them get the color at that end. Set them for a field that
	 * changes, so that the same color keeps meaning the same value, or when a few
	 * values are far larger than all the rest.
	 *
	 * @param zMin the value at the lower end
	 * @param zMax the value at the higher end
	 * @return this parameters instance (for chaining)
	 * @throws IllegalArgumentException unless both are finite and zMin is below zMax
	 * @since 1.5.0
	 */
	public PlotParameters setZRange(double zMin, double zMax) {
		if (!Double.isFinite(zMin) || !Double.isFinite(zMax) || !(zMin < zMax)) {
			throw new IllegalArgumentException("Not a range of values: " + zMin + " to " + zMax);
		}
		_zMin = zMin;
		_zMax = zMax;
		return this;
	}

	/**
	 * Let the data decide the ends of the color scale of a scalar field image, which
	 * is how it starts. A diverging color map then has zero in the middle, and any
	 * other map goes from the lowest value to the highest.
	 *
	 * @return this parameters instance (for chaining)
	 * @since 1.5.0
	 */
	public PlotParameters setZRangeAutomatic() {
		_zMin = Double.NaN;
		_zMax = Double.NaN;
		return this;
	}

	/**
	 * @return the value set for the lower end of the color scale, or {@code NaN} if
	 *         the data decide
	 * @since 1.5.0
	 */
	public double getZMin() {
		return _zMin;
	}

	/**
	 * @return the value set for the higher end of the color scale, or {@code NaN} if
	 *         the data decide
	 * @since 1.5.0
	 */
	public double getZMax() {
		return _zMax;
	}

	/**
	 * Check whether one unit is as long in x as in y.
	 *
	 * @return true if the plot is drawn to scale
	 * @since 1.5.0
	 */
	public boolean isEqualScale() {
		return _equalScale;
	}

	/**
	 * Set whether one unit is as long in x as in y, so that circles stay round. The
	 * limits stay as they are: the frame gets narrower or lower instead, and sits in
	 * the middle of the space there is.
	 *
	 * <p>
	 * It makes no difference while an axis is logarithmic, or if one side of the frame
	 * would be too short to show anything.
	 * </p>
	 *
	 * @param equal true to draw to scale, false (the default) to fill the space
	 * @return this parameters instance (for chaining)
	 * @since 1.5.0
	 */
	public PlotParameters setEqualScale(boolean equal) {
		_equalScale = equal;
		return this;
	}

	/**
	 * Check whether the ticks are at round numbers.
	 *
	 * @return true if linear axes have their ticks at round numbers
	 * @since 1.6.0
	 */
	public boolean isRoundTicks() {
		return _roundTicks;
	}

	/**
	 * Set whether the ticks of linear axes are at round numbers: multiples of 1, 2 or
	 * 5 times a power of ten. Otherwise they divide the axis into equal parts, wherever
	 * its limits are.
	 *
	 * <p>
	 * The limits do not change. The numbers of ticks set in {@link PlotTicks} are then
	 * only a guide, and 0 still means none. Labels get the decimals they need, whatever
	 * {@link #setNumDecimalX(int)}, {@link #setMinExponentX(int)} and the same settings
	 * for y say. It makes no difference to logarithmic axes, the names under a bar plot,
	 * or labels with the numbers of the bins of a histogram.
	 * </p>
	 *
	 * @param round true for round numbers, false (the default) for equal parts
	 * @return this parameters instance (for chaining)
	 * @since 1.6.0
	 */
	public PlotParameters setRoundTicks(boolean round) {
		_roundTicks = round;
		return this;
	}

	/**
	 * Check whether the colors of a scalar field image blend from one cell to the
	 * next.
	 *
	 * @return true if they blend, false if every cell is a plain rectangle
	 * @since 1.5.0
	 */
	public boolean isFieldSmooth() {
		return _fieldSmooth;
	}

	/**
	 * Set whether the colors of a scalar field image blend from one cell to the next.
	 * They never do if an axis is logarithmic.
	 *
	 * @param smooth true to blend (the default), false for plain rectangles
	 * @return this parameters instance (for chaining)
	 * @since 1.5.0
	 */
	public PlotParameters setFieldSmooth(boolean smooth) {
		_fieldSmooth = smooth;
		return this;
	}

	/**
	 * Set whether Z values (heatmap intensity) are displayed on a log10 scale.
	 * Applies to heatmap/2D histogram rendering only.
	 *
	 * @param logZ true for log10 scaling of Z/intensity
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setLogZ(boolean logZ) {
		if (this._logZ != logZ) {
			_canvas.remoteFirePropertyChange(PlotCanvas.LOGZCHANGE, _logZ, logZ);
			_logZ = logZ;
		}
		return this;
	}

	/**
	 * Set whether to show empty bins in heatmap/2D histogram rendering.
	 *
	 * @param showEmptyBins true to show empty bins
	 */
	public void setShowEmptyBins(boolean showEmptyBins) {
	    _showEmptyBins = showEmptyBins;
	}

	/**
	 * Force the plot to include {@code x = 0} when determining x-axis limits.
	 *
	 * @param incZero the flag
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters includeXZero(boolean incZero) {
		_includeXZero = incZero;
		return this;
	}

	/**
	 * Force the plot to include {@code y = 0} when determining y-axis limits.
	 *
	 * @param incZero the flag
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters includeYZero(boolean incZero) {
		_includeYZero = incZero;
		return this;
	}

	/** @return x-axis scale (linear or log10). */
	public AxisScale getXScale() {
		return _xScale;
	}


	/**
	 * Set the x-axis scale.
	 * Requests that the owning canvas recompute the world system.
	 *
	 * @param scale new scale (null treated as LINEAR)
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setXScale(AxisScale scale) {
		AxisScale ns = (scale == null) ? AxisScale.LINEAR : scale;
		if (_xScale != ns) {
			_xScale = ns;
			_canvas.setWorldSystem();
		}
		return this;
	}

	/** @return y-axis scale (linear or log10). */
	public AxisScale getYScale() {
		return _yScale;
	}

	/**
	 * Set the y-axis scale.
	 * Requests that the owning canvas recompute the world system.
	 *
	 * @param scale new scale (null treated as LINEAR)
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setYScale(AxisScale scale) {
		AxisScale ns = (scale == null) ? AxisScale.LINEAR : scale;
		if (_yScale != ns) {
			_yScale = ns;
			_canvas.setWorldSystem();

			if (isBarPlot()) {
				// need to rebuild bars for log scale change
				BarPlot.rebuildBars(_canvas);
			}
		}
		return this;
	}

	/** Convenience: @return true if x axis is log10. */
	public boolean isXLog() {
		return _xScale == AxisScale.LOG10;
	}

	/** Convenience: @return true if y axis is log10. */
	public boolean isYLog() {
		return _yScale == AxisScale.LOG10;
	}

	/**
	 * Get the extra strings for a second legend-like display.
	 *
	 * @return the extra strings (may be {@code null})
	 */
	public String[] getExtraStrings() {
		return _extraStrings;
	}

	/**
	 * Set the extra strings for a second legend-like display.
	 *
	 * @param extraStrings the new extra strings array (may be {@code null})
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraStrings(String... extraStrings) {
		_extraStrings = extraStrings;
		return this;
	}

	/**
	 * Check whether to reverse the x axis.
	 * @return true if the x axis is reversed
	 */
	public boolean isReverseXaxis() {
		return _reverseXaxis;
	}

	/**
	 * Set whether to reverse the x axis.
	 * @param reverseXaxis true to reverse the x axis
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setReverseXaxis(boolean reverseXaxis) {
		_reverseXaxis = reverseXaxis;
		return this;
	}

	/**
	 * Check whether to reverse the y axis.
	 * @return true if the y axis is reversed
	 */
	public boolean isReverseYaxis() {
		return _reverseYaxis;
	}

	/**
	 * Set whether to reverse the y axis.
	 * @param reverseYaxis true to reverse the y axis
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setReverseYaxis(boolean reverseYaxis) {
		_reverseYaxis = reverseYaxis;
		return this;
	}


	/**
	 * Check whether the extra text border is drawn.
	 *
	 * @return {@code true} if the extra text border is drawn
	 */
	public boolean extraBorder() {
		return _extraBorder;
	}

	/**
	 * Set whether the extra text border is drawn.
	 *
	 * @param extraBorder {@code true} if the extra text border is drawn
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraBorder(boolean extraBorder) {
		_extraBorder = extraBorder;
		return this;
	}

	/**
	 * Check whether the legend border is drawn.
	 *
	 * @return {@code true} if the legend border is drawn
	 */
	public boolean isLegendBorder() {
		return _legendBorder;
	}

	/**
	 * Set whether the legend border is drawn.
	 *
	 * @param legBorder {@code true} if the legend border is drawn
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setLegendBorder(boolean legBorder) {
		_legendBorder = legBorder;
		return this;
	}

	/**
	 * Set the legend fill/background color.
	 *
	 * @param color the legend fill color
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setTextBackground(Color color) {
		_textFillColor = color;
		return this;
	}

	/**
	 * Get the legend fill/background color.
	 *
	 * @return the legend fill color
	 */
	public Color getTextBackground() {
		return _textFillColor;
	}

	/**
	 * Set the legend text color.
	 *
	 * @param color the legend text color
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setTextForeground(Color color) {
		_textTextColor = color;
		return this;
	}

	/**
	 * Get the legend text color.
	 *
	 * @return the legend text color
	 */
	public Color getTextForeground() {
		return _textTextColor;
	}

	/**
	 * Get the legend border color.
	 *
	 * @return the legend border color
	 */
	public Color getTextBorderColor() {
		return _textBorderColor;
	}

	/**
	 * Set the legend border color.
	 *
	 * @param color the legend border color
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setTextBorderColor(Color color) {
		_textBorderColor = color;
		return this;
	}

	/**
	 * Set the legend font.
	 *
	 * @param font the legend font
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setLegendFont(Font font) {
		_textFont = font;
		return this;
	}

	/**
	 * Get the legend font.
	 *
	 * @return the legend font
	 */
	public Font getTextFont() {
		return _textFont;
	}

	/**
	 * Set the extra text fill/background color.
	 *
	 * @param color the extra text fill color
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraBackground(Color color) {
		_extraFillColor = color;
		return this;
	}

	/**
	 * Get the extra text fill/background color.
	 *
	 * @return the extra text fill color
	 */
	public Color getExtraBackground() {
		return _extraFillColor;
	}

	/**
	 * Set the extra text color.
	 *
	 * @param color the extra text color
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraForeground(Color color) {
		_extraTextColor = color;
		return this;
	}

	/**
	 * Get the extra text color.
	 *
	 * @return the extra text color
	 */
	public Color getExtraForeground() {
		return _extraTextColor;
	}

	/**
	 * Get the extra text border color.
	 *
	 * @return the extra text border color
	 */
	public Color getExtraBorderColor() {
		return _extraBorderColor;
	}

	/**
	 * Set the extra text border color.
	 *
	 * @param color the extra text border color
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraBorderColor(Color color) {
		_extraBorderColor = color;
		return this;
	}

	/**
	 * Set the extra text font.
	 *
	 * @param font the new extra text font
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraFont(Font font) {
		_extraFont = font;
		return this;
	}

	/**
	 * Get the extra text font.
	 *
	 * @return the extra text font
	 */
	public Font getExtraFont() {
		return _extraFont;
	}

	/**
	 * Set the title font.
	 *
	 * @param font the new title font
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setTitleFont(Font font) {
		_canvas.remoteFirePropertyChange(PlotCanvas.TITLEFONTCHANGE, _titleFont, font);
		_titleFont = font;
		return this;
	}

	/**
	 * Get the title font.
	 *
	 * @return the title font
	 */
	public Font getTitleFont() {
		return _titleFont;
	}

	/**
	 * Set the axes label font.
	 *
	 * @param font the new axes font
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setAxesFont(Font font) {
		_canvas.remoteFirePropertyChange(PlotCanvas.AXESFONTCHANGE, _axesLabelFont, font);
		_axesLabelFont = font;
		return this;
	}

	/**
	 * Get the axes label font.
	 *
	 * @return the axes font
	 */
	public Font getAxesFont() {
		return _axesLabelFont;
	}

	/**
	 * Set the status font.
	 *
	 * @param font the new status font
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setStatusFont(Font font) {
		_canvas.remoteFirePropertyChange(PlotCanvas.STATUSFONTCHANGE, _statusFont, font);
		_statusFont = font;
		return this;
	}

	/**
	 * Get the status font.
	 *
	 * @return the status font
	 */
	public Font getStatusFont() {
		return _statusFont;
	}

	/**
	 * Set the legend line length.
	 *
	 * @param legLineLen the line length in pixels
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setLegendLineLength(int legLineLen) {
		_legendLineLength = legLineLen;
		return this;
	}

	/**
	 * Get the legend line length.
	 *
	 * @return the line length in pixels
	 */
	public int getLegendLineLength() {
		return _legendLineLength;
	}

	/**
	 * Check whether to include {@code x = 0}.
	 *
	 * @return {@code true} if we should include {@code x = 0}
	 */
	public boolean includeXZero() {
		return _includeXZero;
	}

	/**
	 * Check whether to include {@code y = 0}.
	 *
	 * @return {@code true} if we should include {@code y = 0}
	 */
	public boolean includeYZero() {
		return _includeYZero;
	}

	/**
	 * Add a plot line (annotation) to the plot. If the line is already present, it
	 * is moved to the end (top) of the internal list.
	 *
	 * @param line the line to add
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters addPlotLine(PlotLine line) {
		_lines.remove(line);
		_lines.add(line);
		return this;
	}

	/**
	 * Remove a plot line (annotation) from the plot.
	 *
	 * @param line the line to remove
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters removePlotLine(PlotLine line) {
		_lines.remove(line);
		return this;
	}

	/**
	 * Clear all plot lines (annotations).
	 */
	public void clearPlotLines() {
	    _lines.clear();
	}

	/**
	 * Get all plot lines (annotations).
	 *
	 * @return all plot lines (live collection)
	 */
	public Vector<PlotLine> getPlotLines() {
		return _lines;
	}

	/**
	 * Get the plot title.
	 *
	 * @return the plot title
	 */
	public String getPlotTitle() {
		return _plotTitle;
	}

	/**
	 * Set the plot title and notify listeners via the owning {@link PlotCanvas}.
	 *
	 * @param title the plot title
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setPlotTitle(String title) {
		_canvas.remoteFirePropertyChange(PlotCanvas.TITLETEXTCHANGE, getPlotTitle(), title);
		_plotTitle = title;
		return this;
	}

	/**
	 * Get the label for the x axis.
	 *
	 * @return the x axis label
	 */
	public String getXLabel() {
		return _xLabel;
	}

	/**
	 * Get the label for the y axis.
	 *
	 * @return the y axis label
	 */
	public String getYLabel() {
		return _yLabel;
	}

	/**
	 * Set the x axis label and notify listeners via the owning {@link PlotCanvas}.
	 *
	 * @param label the plot x axis label
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setXLabel(String label) {
		_canvas.remoteFirePropertyChange(PlotCanvas.XLABELTEXTCHANGE, getXLabel(), label);
		_xLabel = label;
		return this;
	}

	/**
	 * Set the y axis label and notify listeners via the owning {@link PlotCanvas}.
	 *
	 * @param label the plot y axis label
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setYLabel(String label) {
		_canvas.remoteFirePropertyChange(PlotCanvas.YLABELTEXTCHANGE, getYLabel(), label);
		_yLabel = label;
		return this;
	}

	/**
	 * Check whether we should draw the extra text block.
	 *
	 * @return whether we should draw the extra text block
	 */
	public boolean extraDrawing() {
		return _drawExtra;
	}

	/**
	 * Set whether we should draw the extra text block.
	 *
	 * @param draw the new drawing flag
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraDrawing(boolean draw) {
		_drawExtra = draw;
		return this;
	}

	/**
	 * Check whether we should draw a legend.
	 *
	 * @return whether we should draw a legend
	 */
	public boolean isLegendDrawn() {
		return _drawLegend;
	}

	/**
	 * Set whether we should draw a legend.
	 *
	 * @param draw the new drawing flag
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setLegendDrawing(boolean draw) {
		_drawLegend = draw;
		return this;
	}

	/**
	 * Get where the extra text is put. If the user has dragged it, it is where they
	 * left it instead.
	 *
	 * @return the placement, {@link BoxPlacement#AUTOMATIC} unless it was set
	 */
	public BoxPlacement getExtraPlacement() {
		return _extraPlacement;
	}

	/**
	 * Set where the extra text is put. This also moves text that the user has dragged.
	 * The user can still drag it afterwards. With automatic placement it keeps clear of
	 * the legend, which has the first choice.
	 *
	 * @param placement the placement; {@code null} means
	 *                  {@link BoxPlacement#AUTOMATIC}
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setExtraPlacement(BoxPlacement placement) {
		_extraPlacement = (placement == null) ? BoxPlacement.AUTOMATIC : placement;
		if (_canvas != null && _canvas.getExtra() != null) {
			_canvas.getExtra().resetPlace();
			_canvas.repaint();
		}
		return this;
	}

	/**
	 * Get where the legend is put. If the user has dragged it, it is where they left
	 * it instead.
	 *
	 * @return the placement, {@link BoxPlacement#AUTOMATIC} unless it was set
	 */
	public BoxPlacement getLegendPlacement() {
		return _legendPlacement;
	}

	/**
	 * Set where the legend is put. This also moves a legend that the user has
	 * dragged. The user can still drag it afterwards.
	 *
	 * @param placement the placement; {@code null} means
	 *                  {@link BoxPlacement#AUTOMATIC}
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setLegendPlacement(BoxPlacement placement) {
		_legendPlacement = (placement == null) ? BoxPlacement.AUTOMATIC : placement;
		if (_canvas != null && _canvas.getLegend() != null) {
			_canvas.getLegend().resetPlace();
			_canvas.repaint();
		}
		return this;
	}

	/**
	 * The number of decimals for tick values on the x axis.
	 *
	 * @return the number of decimals for tick values on the x axis
	 */
	public int getNumDecimalX() {
		return _numDecimalX;
	}

	/**
	 * Set the number of decimals for tick values on the x axis.
	 *
	 * @param numDecimalX the number of decimals to use on the x axis
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setNumDecimalX(int numDecimalX) {
		_numDecimalX = numDecimalX;
		return this;
	}

	/**
	 * The exponent where we switch to scientific notation on the x axis.
	 *
	 * @return the exponent threshold for scientific notation on the x axis
	 */
	public int getMinExponentX() {
		return _minExponentX;
	}

	/**
	 * Set the exponent where we switch to scientific notation on the x axis.
	 *
	 * @param minExponentX the exponent threshold for scientific notation on the x
	 *                     axis
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setMinExponentX(int minExponentX) {
		_minExponentX = minExponentX;
		return this;
	}

	/**
	 * The number of decimals for tick values on the y axis.
	 *
	 * @return the number of decimals for tick values on the y axis
	 */
	public int getNumDecimalY() {
		return _numDecimalY;
	}

	/**
	 * Set the number of decimals for tick values on the y axis.
	 *
	 * @param numDecimalY the number of decimals to use on the y axis
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setNumDecimalY(int numDecimalY) {
		_numDecimalY = numDecimalY;
		return this;
	}

	/**
	 * The exponent where we switch to scientific notation on the y axis.
	 *
	 * @return the exponent threshold for scientific notation on the y axis
	 */
	public int getMinExponentY() {
		return _minExponentY;
	}

	/**
	 * Set the exponent where we switch to scientific notation on the y axis.
	 *
	 * @param minExponentY the exponent threshold for scientific notation on the y
	 *                     axis
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setMinExponentY(int minExponentY) {
		_minExponentY = minExponentY;
		return this;
	}

	/**
	 * Manually set the x range.
	 * <p>
	 * This forces {@link #setXLimitsMethod(LimitsMethod)} to
	 * {@link LimitsMethod#MANUALLIMITS} and requests that the owning canvas
	 * recompute the world coordinate system.
	 *
	 * @param xmin the minimum x
	 * @param xmax the maximum x
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setXRange(double xmin, double xmax) {
		setXLimitsMethod(LimitsMethod.MANUALLIMITS);
		_manualXmin = xmin;
		_manualXmax = xmax;
		_canvas.setWorldSystem();
		return this;
	}

	/**
	 * Manually set the y range.
	 * <p>
	 * This forces {@link #setYLimitsMethod(LimitsMethod)} to
	 * {@link LimitsMethod#MANUALLIMITS} and requests that the owning canvas
	 * recompute the world coordinate system.
	 *
	 * @param ymin the minimum y
	 * @param ymax the maximum y
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setYRange(double ymin, double ymax) {
		setYLimitsMethod(LimitsMethod.MANUALLIMITS);
		_manualYmin = ymin;
		_manualYmax = ymax;
		_canvas.setWorldSystem();
		return this;
	}

	/**
	 * Get the minimum value for a manual X range.
	 *
	 * @return the minimum x (may be {@link Double#NaN} if not manually set)
	 */
	public double getManualXMin() {
		return _manualXmin;
	}

	/**
	 * Get the maximum value for a manual X range.
	 *
	 * @return the maximum x (may be {@link Double#NaN} if not manually set)
	 */
	public double getManualXMax() {
		return _manualXmax;
	}

	/**
	 * Get the minimum value for a manual Y range.
	 *
	 * @return the minimum y (may be {@link Double#NaN} if not manually set)
	 */
	public double getManualYMin() {
		return _manualYmin;
	}

	/**
	 * Get the maximum value for a manual Y range.
	 *
	 * @return the maximum y (may be {@link Double#NaN} if not manually set)
	 */
	public double getManualYMax() {
		return _manualYmax;
	}

	/**
	 * Get the limit method for the x axis.
	 *
	 * @return the limit method for the x axis
	 */
	public LimitsMethod getXLimitsMethod() {
		return _xLimitsMethod;
	}

	/**
	 * Set the limits method for the x axis.
	 *
	 * @param method the method
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setXLimitsMethod(LimitsMethod method) {
		if (_xLimitsMethod != method) {
			_xLimitsMethod = method;
		}
		return this;
	}

	/**
	 * Get the limit method for the y axis.
	 *
	 * @return the limit method for the y axis
	 */
	public LimitsMethod getYLimitsMethod() {
		return _yLimitsMethod;
	}

	/**
	 * Set the limits method for the y axis.
	 *
	 * @param method the method
	 * @return this parameters instance (for chaining)
	 */
	public PlotParameters setYLimitsMethod(LimitsMethod method) {
		if (_yLimitsMethod != method) {
			_yLimitsMethod = method;
		}
		return this;
	}
}
