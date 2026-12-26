package edu.cnu.mdi.splot.plot;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.util.Collection;
import java.util.Vector;

import edu.cnu.mdi.graphics.GraphicsUtils;
import edu.cnu.mdi.splot.pdata.ACurve;
import edu.cnu.mdi.splot.pdata.PlotData;

/**
 * Draws the data on the plot canvas. It draws the fixed lines, then the curves.
 *
 * @author heddle
 *
 */
public class DataDrawer {

	// the owner canvas
	private PlotCanvas _plotCanvas;

	/**
	 * Create a DataDrawer
	 *
	 * @param plotCanvas the owner canvas
	 */
	public DataDrawer(PlotCanvas plotCanvas) {
		_plotCanvas = plotCanvas;
	}

	/**
	 * Draw a data set on the canvas.Draws the optional fixed lines, then the
	 * curves.
	 *
	 * @param g2       the graphics context
	 * @param plotData the PlotData to draw.
	 */
	public void draw(Graphics2D g2, PlotData plotData) {
		draw(g2, plotData, false);
	}

	/**
	 * Draw a rough version of a data set, which shows where the data are. It covers
	 * the same places as {@link #draw(Graphics2D, PlotData)}, but is much quicker if
	 * there are many points.
	 *
	 * @param g2       the graphics context
	 * @param plotData the PlotData to draw.
	 */
	void sketch(Graphics2D g2, PlotData plotData) {
		draw(g2, plotData, true);
	}

	private void draw(Graphics2D g2, PlotData plotData, boolean rough) {

		// if no curves, bail
		// clip checks
		if ((plotData == null) || plotData.size() < 1 || !(g2.getClip().intersects(_plotCanvas.getActiveBounds()))) {
			return;
		}

		Rectangle clipRect = GraphicsUtils.minClip(g2.getClip(), _plotCanvas.getActiveBounds());
		if ((clipRect == null) || (clipRect.width == 0) || (clipRect.height == 0)) {
			return;
		}

		// save the clip, set clip to active area
		Shape oldClip = g2.getClip();

		g2.setClip(clipRect);

		// any fixed horizontal or verticallines?
		Vector<PlotLine> lines = _plotCanvas.getParameters().getPlotLines();
		if (!lines.isEmpty()) {
			for (PlotLine line : lines) {
				line.draw(g2);
			}
		}

		//heatmaps have no curves, treated separately
		if (plotData.isHisto2DData()) {
			HeatmapDrawer.drawHeatmap(g2, _plotCanvas, plotData.getHisto2DData());
		} else {
			Collection<ACurve> curves = plotData.getCurves();
			for (ACurve curve : curves) {
				if (!curve.isVisible()) {
					continue;
				}
				if (rough) {
					CurveDrawer.sketchCurve(g2, _plotCanvas, curve);
				} else {
					CurveDrawer.drawCurve(g2, _plotCanvas, curve);
				}
			}
		}

		// restore the old clip
		g2.setClip(oldClip);
	}

}
