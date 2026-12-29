package edu.cnu.mdi.splot.io;

import java.util.EnumSet;

import edu.cnu.mdi.splot.plot.BoxPlacement;
import edu.cnu.mdi.splot.plot.LimitsMethod;
import edu.cnu.mdi.splot.plot.PlotParameters;
import edu.cnu.mdi.splot.plot.RenderHint;

/**
 * Persisted subset of PlotParameters that materially affects plot appearance/behavior.
 */
public final class PlotParametersSpec {

    // Titles / labels
    public String plotTitle;
    public String xLabel;
    public String yLabel;

    // Axis direction
    public boolean reverseXaxis;
    public boolean reverseYaxis;

    // Axis scaling
    public PlotParameters.AxisScale xScale = PlotParameters.AxisScale.LINEAR;
    public PlotParameters.AxisScale yScale = PlotParameters.AxisScale.LINEAR;

	// rendering hints
	public EnumSet<RenderHint> renderHints = EnumSet.noneOf(RenderHint.class);

    // Include-zero behavior
    public boolean includeXZero;
    public boolean includeYZero;

    // Limits
    public LimitsMethod xLimitsMethod;
    public LimitsMethod yLimitsMethod;

    public Double manualXmin;
    public Double manualXmax;
    public Double manualYmin;
    public Double manualYmax;

    // Heatmap (H2D) rendering knobs
    public boolean logZ;
    /** Stored as enum name from ScientificColorMap, e.g. "VIRIDIS". */
    public String zColorMap;
    public boolean showEmptyBins;

    /** False in files saved before this was added. */
    public boolean equalScale;

    /** False in files saved before this was added. */
    public boolean roundTicks;

    // Scalar field knobs
    /** Null when the data decide. */
    public Double zMin;
    public Double zMax;
    /** Null in files saved before this was added, which means smooth. */
    public Boolean fieldSmooth;

    // Tick formatting knobs
    public int numDecimalX;
    public int minExponentX;
    public int numDecimalY;
    public int minExponentY;

    // Legend drawing bits
    public boolean drawLegend;
    public boolean legendBorder;
    public int legendLineLength;
    /** Null in files saved before this was added, which means automatic. */
    public BoxPlacement legendPlacement;

    // Extra strings
    public boolean drawExtra;
    public boolean extraBorder;
    public String[] extraStrings;
    /** Null in files saved before this was added, which means automatic. */
    public BoxPlacement extraPlacement;
}
