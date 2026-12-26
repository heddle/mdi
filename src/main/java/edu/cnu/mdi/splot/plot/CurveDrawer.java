package edu.cnu.mdi.splot.plot;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import edu.cnu.mdi.graphics.GraphicsUtils;
import edu.cnu.mdi.graphics.SymbolDraw;
import edu.cnu.mdi.graphics.style.IStyled;
import edu.cnu.mdi.graphics.style.Styled;
import edu.cnu.mdi.graphics.style.SymbolType;
import edu.cnu.mdi.splot.fit.CurveDrawingMethod;
import edu.cnu.mdi.splot.fit.Evaluator;
import edu.cnu.mdi.splot.fit.FitResult;
import edu.cnu.mdi.splot.pdata.ACurve;
import edu.cnu.mdi.splot.pdata.Curve;
import edu.cnu.mdi.splot.pdata.HistoCurve;
import edu.cnu.mdi.splot.pdata.HistoData;
import edu.cnu.mdi.splot.pdata.HistoDrawingUtils;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.Snapshot;
import edu.cnu.mdi.splot.pdata.StripChartCurve;
import edu.cnu.mdi.ui.fonts.Fonts;

public class CurveDrawer {

	// a transparent gray for default bar borders
	private static final Color _transGray = new Color(80, 80, 80, 16);

	/** Render-path warnings already emitted, preventing repaint-driven log storms. */
	private static final Set<String> loggedWarnings = ConcurrentHashMap.newKeySet();

	// lock for synchronizing access to curve data when drawing
	protected final Object lock = new Object();

	/**
	 * Draw the given curve on the given plot canvas
	 *
	 * @param g2         the graphics context
	 * @param plotCanvas the plot canvas
	 * @param curve      the curve to be drawn
	 */
	public static void drawCurve(Graphics2D g2, PlotCanvas plotCanvas, ACurve curve) {

		Objects.requireNonNull(curve, "curve");
		Objects.requireNonNull(plotCanvas, "plotCanvas");

		if (!curve.isVisible()) {
			return;
		}

		if (curve instanceof Curve) {
			if (plotCanvas.isBarPlot()) {
				drawBar(g2, plotCanvas, (Curve) curve);
				return;
			}
			drawXYCurve(g2, plotCanvas, (Curve) curve);
		} else if (curve instanceof StripChartCurve) {
			drawStripChart(g2, plotCanvas, (StripChartCurve) curve);
		} else if (curve instanceof HistoCurve) {
			drawHistoCurve(g2, plotCanvas, (HistoCurve) curve);
		} else {
			warningOnce("unsupported:" + curve.getClass().getName(),
					"Unsupported curve type in CurveDrawer: " + curve.getClass().getName());
			return;
		}

	}

	/**
	 * Draw a bar for the given curve. The curve must have exactly 4 points, which are the corners of the bar.
	 *
	 * @param g2         the graphics context
	 * @param canvas the plot canvas
	 * @param curve      the curve to be drawn as a bar
	 */
	public static void drawBar(Graphics2D g2, PlotCanvas canvas, Curve curve) {
		if (!curve.isVisible()) {
			return;
		}


		// get threadsafe copy of the data
		Snapshot snapshot = curve.snapshot();

		double x[] = snapshot.x;
		double y[] = snapshot.y;

		//bars require exactly 4 points
		if ((x == null) || (x.length != 4)) {
			return;
		}

		Polygon poly = new Polygon();
		Point2D.Double wp = new Point2D.Double();
		Point p = new Point();
		for (int i = 0; i < x.length; i++) {
			wp.setLocation(x[i], y[i]);
			canvas.dataToScreen(p, wp);
			poly.addPoint(p.x, p.y);
		}
		IStyled style = curve.getStyle();
		g2.setColor(style.getFillColor());
		g2.fillPolygon(poly);
		Color lineColor = style.getLineColor();
		g2.setColor(lineColor);
		g2.drawPolygon(poly);

		g2.setColor(Color.black);
		g2.setFont(Fonts.smallFont);
		String label = String.format("%.4f", y[1]);
		wp.x = 0.5 * (x[1] + x[2]);
		wp.y = y[1];


		canvas.dataToScreen(p, wp);
		FontMetrics fm = g2.getFontMetrics();
		int strWidth = fm.stringWidth(label);

		Rectangle plotRect = canvas.getActiveBounds();
		p.y = Math.max(p.y, plotRect.y + fm.getHeight() + 2); // don't go above plot area

	    GraphicsUtils.drawEtchedText(g2, label, p.x - strWidth / 2, p.y -
				4);


	}

	/**
	 * Draw a standard XY(with optional errors) curve
	 *
	 * @param g2         the graphics context
	 * @param canvas the plot canvas
	 * @param curve      the XY(E)curve to be drawn
	 */
	public static void drawXYCurve(Graphics2D g2, PlotCanvas canvas, Curve curve) {
		if (!curve.isVisible()) {
			return;
		}

		if (curve.isDirty()) {
			curve.doFit(true);
		}

		Point2D.Double wp = new Point2D.Double();
		Point p0 = new Point();
		Point p1 = new Point();

		// get threadsafe copy of the data
		Snapshot snapshot = curve.snapshot();

		double x[] = snapshot.x;
		double y[] = snapshot.y;
		double ysig[] = snapshot.e; // can be null

		if ((x == null) || (x.length < 1)) {
			return;
		}

		// draw the fit line or basic connector lines
		drawFitOrLines(g2, canvas, curve, x, y);

		// symbols?
		Styled style = curve.getStyle();

		if (style.getSymbolType() != SymbolType.NOSYMBOL) {
			for (int i = 0; i < x.length; i++) {

				// draw sigmaY error bars
				if ((ysig != null) && (ysig[i] > 0.0)) {
					double y0 = y[i] - ysig[i];
					double y1 = y[i] + ysig[i];
					wp.setLocation(x[i], y0);
					canvas.dataToScreen(p0, wp);
					wp.setLocation(x[i], y1);
					canvas.dataToScreen(p1, wp);
					g2.drawLine(p0.x, p0.y, p1.x, p1.y);
				}

				wp.setLocation(x[i], y[i]);
				canvas.dataToScreen(p0, wp);
				SymbolDraw.drawSymbol(g2, p0.x, p0.y, style);

			}
		}
	}

	/** Pixels that count as the same place in a rough drawing. */
	private static final int ROUGH = 3;

	/**
	 * Draw a rough version of a curve, which shows where it is. Symbols become
	 * plain squares, and points that fall on the last one are left out.
	 *
	 * @param g2     the graphics context
	 * @param canvas the plot canvas
	 * @param curve  the curve to be drawn
	 */
	static void sketchCurve(Graphics2D g2, PlotCanvas canvas, ACurve curve) {
		if (canvas.isBarPlot() || !(curve instanceof Curve || curve instanceof StripChartCurve)) {
			drawCurve(g2, canvas, curve);
			return;
		}
		if (curve.isDirty()) {
			curve.doFit(true);
		}
		Snapshot snapshot = curve.snapshot();
		if (snapshot.x == null || snapshot.x.length < 1) {
			return;
		}

		boolean symbols = curve instanceof Curve && curve.getStyle().getSymbolType() != SymbolType.NOSYMBOL;
		int size = Math.max(ROUGH, curve.getStyle().getSymbolSize());
		int length = snapshot.x.length;
		double[] x = new double[length];
		double[] y = new double[length];
		int kept = 0;
		Point last = new Point();
		Point p = new Point();
		Point p1 = new Point();
		Point2D.Double wp = new Point2D.Double();
		g2.setColor(Color.black);
		for (int i = 0; i < length; i++) {
			wp.setLocation(snapshot.x[i], snapshot.y[i]);
			canvas.dataToScreen(p, wp);
			if (symbols && snapshot.e != null && snapshot.e[i] > 0) {
				wp.setLocation(snapshot.x[i], snapshot.y[i] + snapshot.e[i]);
				canvas.dataToScreen(p1, wp);
				int top = p1.y;
				wp.setLocation(snapshot.x[i], snapshot.y[i] - snapshot.e[i]);
				canvas.dataToScreen(p1, wp);
				g2.fillRect(p.x - ROUGH / 2, Math.min(top, p1.y), ROUGH, Math.abs(p1.y - top));
			}
			if (i > 0 && i < length - 1 && Math.abs(p.x - last.x) < ROUGH && Math.abs(p.y - last.y) < ROUGH) {
				continue;
			}
			if (symbols) {
				g2.fillRect(p.x - size / 2, p.y - size / 2, size, size);
			}
			x[kept] = snapshot.x[i];
			y[kept++] = snapshot.y[i];
			last.setLocation(p);
		}
		drawFitOrLines(g2, canvas, curve, Arrays.copyOf(x, kept), Arrays.copyOf(y, kept));
	}

	/**
	 * Draw a strip chart
	 *
	 * @param g2              the graphics context
	 * @param canvas      the plot canvas
	 * @param stripChartCurve the strip chart curve
	 */
	public static void drawStripChart(Graphics2D g2, PlotCanvas canvas, StripChartCurve stripChartCurve) {

		Objects.requireNonNull(stripChartCurve, "stripChartCurve");
		Objects.requireNonNull(canvas, "canvas");

		if (!stripChartCurve.isVisible()) {
			return;
		}

		if (stripChartCurve.isDirty()) {
			stripChartCurve.doFit(true);
		}

		// get threadsafe copy of the data
		Snapshot snapshot = stripChartCurve.snapshot();

		double x[] = snapshot.x;
		double y[] = snapshot.y;

		if ((x == null) || (x.length < 1)) {
			return;
		}

		// draw the fit line or basic connector lines
		drawFitOrLines(g2, canvas, stripChartCurve, x, y);
	}

	/**
	 * Draw a 1D histogram
	 *
	 * @param g2         the graphics context
	 * @param plotCanvas the plot canvas
	 * @param histoCurve the histogram curve
	 */
	private static void drawHistoCurve(Graphics2D g2, PlotCanvas canvas, HistoCurve histoCurve) {

		HistoData hd = histoCurve.getHistoData();
		if (histoCurve.isDirty()) {
			histoCurve.doFit(true);
		}

		Polygon poly = HistoDrawingUtils.buildScreenPolygon(canvas, hd);
		IStyled style = histoCurve.getStyle();

		g2.setColor(style.getFillColor());
		g2.fillPolygon(poly);

		Color borderColor = style.getBorderColor();
		if (borderColor == null) {
			borderColor = _transGray;
		}
		g2.setColor(borderColor);
		g2.drawPolygon(poly);

		long counts[] = hd.getCounts();
		int numBin = hd.getNumberBins();
		double x[] = new double[numBin];
		double y[] = new double[numBin];
		double err[] = new double[numBin];
		for (int bin = 0; bin < numBin; bin++) {
			x[bin] = hd.getBinMidValue(bin);
			y[bin] = counts[bin];
			err[bin] = Math.sqrt(y[bin]);
		}

		// draw the fit line
		drawFitOrLines(g2, canvas, histoCurve, x, y);

		// draw statistical errors
		if (hd.drawStatisticalErrors()) {
			Point p0 = new Point();
			Point p1 = new Point();
			Point.Double wp = new Point.Double();

			for (int bin = 0; bin < numBin; bin++) {
				if (hd.getCount(bin) > 0) {
					double ymin = y[bin] - err[bin];
					double ymax = y[bin] + err[bin];
					wp.setLocation(x[bin], ymin);
					canvas.dataToScreen(p0, wp);
					wp.setLocation(x[bin], ymax);
					canvas.dataToScreen(p1, wp);
					g2.drawLine(p0.x, p0.y, p1.x, p1.y);
					g2.drawLine(p0.x - 2, p0.y, p0.x + 2, p0.y);
					g2.drawLine(p1.x - 2, p1.y, p1.x + 2, p1.y);
				}
			}

		}

		// draw the bin borders
		Rectangle b = canvas.getActiveBounds();
		int n = poly.npoints;
		g2.setColor(borderColor);
		for (int i = 0; i < n; i++) {
			g2.drawLine(poly.xpoints[i], poly.ypoints[i], poly.xpoints[i], b.y + b.height);
		}

	}

	/**
	 * Draw the fit or basic no-fit connections for the given curve
	 *
	 * @param g2         the graphics context
	 *
	 * @param plotCanvas the plot canvas
	 *
	 * @param curve      the curve
	 */
	private static void drawFitOrLines(Graphics2D g2, PlotCanvas canvas, ACurve curve, double x[], double y[]) {

		IStyled style = curve.getStyle();
		Point2D.Double wp = new Point2D.Double();
		Point p0 = new Point();
		Point p1 = new Point();

		Stroke oldStroke = g2.getStroke();
		g2.setStroke(style.getStroke());

		Color lineColor = style.getLineColor();
		if (lineColor == null) {
			return;
		}
		g2.setColor(lineColor);
		CurveDrawingMethod drawMethod = curve.getCurveDrawingMethod();

		switch (drawMethod) {
		case NONE:
			break;

		case CONNECT: // simple connections
			wp.setLocation(x[0], y[0]);
			canvas.dataToScreen(p0, wp);

			for (int i = 1; i < x.length; i++) {
				wp.setLocation(x[i], y[i]);
				canvas.dataToScreen(p1, wp);
				g2.drawLine(p0.x, p0.y, p1.x, p1.y);
				p0.setLocation(p1);
			}
			break;

		case STAIRS:
			wp.setLocation(x[0], y[0]);
			canvas.dataToScreen(p0, wp);

			Rectangle rr = canvas.getActiveBounds();
			int bottom = rr.y + rr.height;

			for (int i = 1; i < x.length; i++) {
				wp.setLocation(x[i], y[i]);
				canvas.dataToScreen(p1, wp);

				g2.setColor(style.getFillColor());
				g2.fillRect(p0.x, p0.y, p1.x - p0.x, bottom - p0.y);

				g2.setColor(style.getLineColor());
				g2.drawLine(p0.x, p0.y, p1.x, p0.y);
				g2.drawLine(p1.x, p0.y, p1.x, p1.y);
				p0.setLocation(p1);
			}

			break;

		case CUBICSPLINE:
			Evaluator ivg = curve.getCubicSpline();
			if (ivg == null) {
				warningOnce("spline:" + curve.name(),
						"Cubic spline fit is unavailable for curve " + curve.name());
				return;
			}
			drawEvaluator(g2, canvas, ivg);
			break;

		// all the true fits
		default:
			FitResult fr = curve.fitResult();
			if (fr == null) {
				warningOnce("fit-result:" + curve.name(),
						"No fit result is available for curve " + curve.name()
						+ (curve.isDirty() ? " (curve is dirty)" : ""));
				return;
			}

			// this is the evaluator for the fit
			ivg = curve.getFitValueGetter();
			if (ivg == null) {
				warningOnce("fit-evaluator:" + curve.name(),
						"Fit evaluator is unavailable for curve " + curve.name());
				return;
			}
			drawEvaluator(g2, canvas, ivg);
			break;
		}

		g2.setStroke(oldStroke);
	}

	/** Emits a warning only once for a stable render-path condition. */
	private static void warningOnce(String key, String message) {
		if (loggedWarnings.add(key)) {
			edu.cnu.mdi.log.Log.getInstance().warning(message);
		}
	}

	// draw a value getter
	private static void drawEvaluator(Graphics2D g, PlotCanvas plotCanvas, Evaluator ivg) {

		Objects.requireNonNull(plotCanvas, "plotCanvas");
		Objects.requireNonNull(ivg, "evaluator");

		// the plot screen rectangle
		Rectangle rect = plotCanvas.getActiveBounds();
		int iy = rect.y;
		Path2D poly = null;

		Point pp = new Point();
		Point.Double wp = new Point.Double();

		PlotData plotData = plotCanvas.getPlotData();
		double ymid = 0.5 * (plotData.yMin() + plotData.yMax());

		wp.setLocation(plotData.xMin(), ymid);
		plotCanvas.dataToScreen(pp, wp);
		int xsmin;
		wp.setLocation(plotData.xMax(), ymid);
		plotCanvas.dataToScreen(pp, wp);
		int xsmax;

		xsmin = rect.x;
		xsmax = rect.x + rect.width;

		for (int ix = xsmin; ix <= xsmax + rect.width; ix++) {
			pp.setLocation(ix, iy);
			plotCanvas.screenToData(pp, wp);
			wp.y = ivg.value(wp.x);
			boolean goodPoint = plotCanvas.dataToScreen(pp, wp);
			if (!goodPoint) {
				continue;
			}

			if (poly == null) {
				poly = new Path2D.Float();
				poly.moveTo(pp.x, pp.y);

			} else {
				poly.lineTo(pp.x, pp.y);
			}
		}

        Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		g.draw(poly);
		// restore
		if (oldAA != null) {
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
		}
	}

}
