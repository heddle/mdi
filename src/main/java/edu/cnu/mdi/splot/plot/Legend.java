package edu.cnu.mdi.splot.plot;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.Collection;

import edu.cnu.mdi.graphics.GraphicsUtils;
import edu.cnu.mdi.graphics.SymbolDraw;
import edu.cnu.mdi.graphics.style.Styled;
import edu.cnu.mdi.graphics.style.SymbolType;
import edu.cnu.mdi.splot.fit.CurveDrawingMethod;
import edu.cnu.mdi.splot.pdata.ACurve;
import edu.cnu.mdi.splot.pdata.FieldData;
import edu.cnu.mdi.splot.pdata.Histo2DData;
import edu.cnu.mdi.splot.pdata.HistoCurve;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.PlotDataType;
import edu.cnu.mdi.util.UnicodeUtils;

@SuppressWarnings("serial")
public class Legend extends DraggableRectangle {

	// the owner plot panel
	private PlotCanvas _canvas;

	// the plot parameters
	private PlotParameters _params;

	// gap before text
	private final int HGAP = 8;

	// extra v gap
	private final int VGAP = 6;

	// the color scale of a scalar field
	private static final int BAR_WIDTH = 140;
	private static final int BAR_HEIGHT = 12;

	private int _maxStringWidth;
	private int _extra;

	private int _numVisCurves;

	// finds a good place
	private final BoxPlacer _placer = new BoxPlacer();

	/**
	 * Create a Legend rectangle
	 *
	 * @param canvas the parent plot canvas
	 */
	public Legend(PlotCanvas canvas) {
		_canvas = canvas;
		_params = canvas.getParameters();
	}

	/**
	 * Draw the legend
	 *
	 * @param g2 the graphics context
	 */
	public void draw(Graphics2D g2) {
		PlotData plotData = _canvas.getPlotData();

		//as always, Histo2D has no curves to show so
		//we put some useful stats instead
		if (plotData.getType() == PlotDataType.H2D) {
			Histo2DData h2d = plotData.getHisto2DData();
			if (h2d != null) {
				histo2DDraw(g2, h2d);
			}
			return;
		}

		// a scalar field has a color scale
		if (plotData.getType() == PlotDataType.FIELD) {
			drawFieldKey(g2, plotData.getFieldData());
			return;
		}

		// are there any visible curves?
		if ((plotData == null) || plotData.getVisibleCurves().isEmpty()) {
			return;
		}

		measure(plotData);

		g2.setColor(_params.getTextBackground());
		g2.fillRect(x, y, width, height);

		if (_params.isLegendBorder()) {
			g2.setColor(_params.getTextBorderColor());
			g2.drawRect(x, y, width, height);
		}

		int yi = y + VGAP;

		Collection<ACurve> curves = plotData.getVisibleCurves();
		for (ACurve curve : curves) {
			if (curve.isVisible()) {
				yi = drawCurveLegendInfo(g2, yi, curve);
			}
		}
	}

	/**
	 * Work out the size of the legend.
	 *
	 * @param plotData the data the legend is for
	 * @return {@code true} if there is anything to draw
	 */
	private boolean measure(PlotData plotData) {
		if (plotData == null) {
			return false;
		}
		if (plotData.getType() == PlotDataType.H2D) {
			Histo2DData h2d = plotData.getHisto2DData();
			if (h2d == null) {
				return false;
			}
			FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
			width = 0;
			height = 0;
			for (String s : histo2DStrings(h2d)) {
				width = Math.max(width, 2 * HGAP + fm.stringWidth(s));
				height += fm.getHeight();
			}
			return true;
		}
		if (plotData.getType() == PlotDataType.FIELD) {
			FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
			int labels = 0;
			for (String label : fieldLabels(plotData.getFieldData())) {
				labels += fm.stringWidth(label) + 2 * HGAP;
			}
			width = 2 * HGAP + Math.max(BAR_WIDTH, Math.max(labels, fm.stringWidth(plotData.getFieldData().name())));
			height = 2 * VGAP + 2 * fm.getHeight() + BAR_HEIGHT;
			return true;
		}
		_numVisCurves = plotData.getVisibleCurves().size();
		if (_numVisCurves == 0) {
			return false;
		}
		width = getLegendWidth();
		height = getLegendHeight();
		return true;
	}

	/**
	 * Move the legend to where it belongs. The canvas does this before it draws the
	 * legend.
	 *
	 * @param ink   where the data are
	 * @param avoid something else to keep clear of, or {@code null}
	 * @param next  the size of a box to be placed after the legend, or {@code null}
	 * @return whether there is a legend to draw
	 */
	boolean place(BoxPlacer.Ink ink, Rectangle avoid, Dimension next) {
		if (!measure(_canvas.getPlotData())) {
			return false;
		}
		setLocation(_placer.place(_canvas, ink, this, _beenMoved, _params.getLegendPlacement(), avoid, next));
		return true;
	}

	/** Forget where the user dragged the legend, and choose its place afresh. */
	void resetPlace() {
		_beenMoved = false;
		_placer.reset();
	}

	/**
	 * Get what chooses the automatic place.
	 *
	 * @return the placer
	 */
	BoxPlacer getPlacer() {
		return _placer;
	}

	// the statistics shown for a 2D histogram
	private ArrayList<String> histo2DStrings(Histo2DData h2d) {
		ArrayList<String> strings = new ArrayList<>();
		long totalEntries = h2d.getTotalCount();
		if (totalEntries <  10000) {
			strings.add(String.format("Total Entries: %d", totalEntries));
		} else  {
			strings.add(String.format("Total Entries: %.2e", (double)totalEntries));
		}

		//empty bins, occupancy
		long totalBins = h2d.nx() * h2d.ny();
		long emptyBins = h2d.getEmptyBinCount();
		double occupancy = 100.0 * (totalBins - emptyBins) / totalBins;
		strings.add(String.format("Bins: %d ( %.2f%% occupied) ", totalBins, occupancy));

		//count range
		double maxCount = h2d.maxBin();
		double minCount = ((emptyBins > 0) ? 0.0 : h2d.minNonZero());

		boolean logZ = _params.isLogZ();
		if (logZ) {
			double logMin = Math.log10(minCount + 1.0);
			double logMax = Math.log10(maxCount + 1.0);
			strings.add(String.format("%s(Z): [%.1f - %.2f]", UnicodeUtils.LOG10, logMin, logMax));
		} else {
			strings.add(String.format("Z: [%.0f - %.0f]", minCount,
					maxCount));
		}

		// mean
		strings.add(String.format("<Z>: %.1f (occupied bins)", h2d.meanBin()));
		return strings;
	}

	// draw the legend for a 2D histogram
	private void histo2DDraw(Graphics2D g2, Histo2DData h2d) {
		FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
		ArrayList<String> strings = histo2DStrings(h2d);
		measure(_canvas.getPlotData());

		g2.setColor(_params.getTextBackground());
		g2.fillRect(x, y, width, height);

		if (_params.isLegendBorder()) {
			g2.setColor(_params.getTextBorderColor());
			g2.drawRect(x, y, width, height);
		}

		g2.setFont(_params.getTextFont());
		g2.setColor(_params.getTextForeground());

		//draw the strings
		int ys = y;
		for (String s : strings) {
			g2.drawString(s, x + HGAP, ys + fm.getAscent());
			ys += fm.getHeight();
		}

	}

	// what it says under the left end, the middle and the right end of the color scale
	private String[] fieldLabels(FieldData field) {
		double[] range = FieldDrawer.range(_params, field);
		double size = Math.max(Math.abs(range[0]), Math.abs(range[1]));
		return new String[] { fieldLabel(range[0], size), fieldLabel(0.5 * (range[0] + range[1]), size),
				fieldLabel(range[1], size) };
	}

	private static String fieldLabel(double value, double size) {
		if (Math.abs(value) < 1e-9 * size) {
			return "0";
		}
		if (Math.abs(value) >= 1e-3 && Math.abs(value) < 1e5) {
			return new BigDecimal(value).round(new MathContext(3)).stripTrailingZeros().toPlainString();
		}
		return String.format("%.1e", value);
	}

	// draw the color scale of a scalar field
	private void drawFieldKey(Graphics2D g2, FieldData field) {
		FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
		measure(_canvas.getPlotData());

		g2.setColor(_params.getTextBackground());
		g2.fillRect(x, y, width, height);

		if (_params.isLegendBorder()) {
			g2.setColor(_params.getTextBorderColor());
			g2.drawRect(x, y, width, height);
		}

		g2.setFont(_params.getTextFont());
		g2.setColor(_params.getTextForeground());
		g2.drawString(field.name(), x + (width - fm.stringWidth(field.name())) / 2, y + VGAP + fm.getAscent());

		int left = x + HGAP;
		int top = y + VGAP + fm.getHeight();
		int across = width - 2 * HGAP;
		for (int i = 0; i < across; i++) {
			g2.setColor(_params.getColorMap().colorAt(i / (across - 1.0)));
			g2.fillRect(left + i, top, 1, BAR_HEIGHT);
		}
		g2.setColor(_params.getTextForeground());
		g2.drawRect(left, top, across - 1, BAR_HEIGHT);

		String[] labels = fieldLabels(field);
		for (int i = 0; i < labels.length; i++) {
			int spare = across - fm.stringWidth(labels[i]);
			g2.drawString(labels[i], left + i * spare / 2, top + BAR_HEIGHT + 2 + fm.getAscent());
		}
	}

	// draw the info for the given curve
	private int drawCurveLegendInfo(Graphics2D g2, int y, ACurve curve) {
		FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
		g2.setFont(_params.getTextFont());
		g2.setColor(_params.getTextForeground());

		Styled style = curve.getStyle();
		CurveDrawingMethod cdm = curve.getCurveDrawingMethod();
		int space = verticalSpaceNeeded(curve);
		int yc = y + space / 2;

		String legStr = curve.name();
		if (legStr == null) {
			legStr = "";
		}

		if (curve.isHistogram()) {
			HistoCurve hc = (HistoCurve) curve;
			legStr += (" " + hc.getHistoData().statStr());
		}

		g2.drawString(legStr, x + width - _maxStringWidth - HGAP, yc + fm.getHeight() / 2);

		if ((_numVisCurves > 0) && cdm != CurveDrawingMethod.NONE) {
			GraphicsUtils.drawStyleLine(g2, style.getLineColor(), style.getLineWidth(), style.getLineStyle(), x + HGAP,
					yc, x + HGAP + _params.getLegendLineLength(), yc);
		}

		// draw symbol if any but only for xy curves
		if (curve.isXYCurve()) {
			SymbolDraw.drawSymbol(g2, x + HGAP + _extra / 2, yc, curve.getStyle());
		}

		return y + space + VGAP;
	}

	// get required width of the legend
	private int getLegendWidth() {
		FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
		PlotData plotData = _canvas.getPlotData();

		_maxStringWidth = 0;
		_extra = 0;

		Collection<ACurve> curves = plotData.getVisibleCurves();
		for (ACurve curve : curves) {
			if (curve.isVisible()) {

				CurveDrawingMethod cdm = curve.getCurveDrawingMethod();
				if ((_numVisCurves > 0) && cdm != CurveDrawingMethod.NONE) {
					_extra = _params.getLegendLineLength();
				} else {
					Styled style = curve.getStyle();
					if (style.getSymbolType() != SymbolType.NOSYMBOL) {
						_extra = Math.max(_extra, style.getSymbolSize());
					}
				}

				String legStr = curve.name();
				if (curve.isHistogram()) {
					HistoCurve hc = (HistoCurve) curve;
					legStr += (" " + hc.getHistoData().statStr());
				}

				int sw = fm.stringWidth(legStr);

				_maxStringWidth = Math.max(_maxStringWidth, sw);
			}

		}

		return _extra + _maxStringWidth + 3 * HGAP;
	}

	// get required height of the legend based
	// on the currently visible curves
	private int getLegendHeight() {
		PlotData plotData = _canvas.getPlotData();

		int height = VGAP;

		Collection<ACurve> curves = plotData.getVisibleCurves();
		for (ACurve curve : curves) {
			if (curve.isVisible()) {
				height += (VGAP + verticalSpaceNeeded(curve));
			}
		}

		return height;
	}

	// get the vertical space needed for a curve based on symbol
	// size and font height
	private int verticalSpaceNeeded(ACurve curve) {
		FontMetrics fm = _canvas.getFontMetrics(_params.getTextFont());
		return Math.max(fm.getHeight(), curve.getStyle().getSymbolSize());
	}

}
