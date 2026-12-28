package edu.cnu.mdi.splot.plot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.nio.file.Path;

import javax.swing.JCheckBox;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import edu.cnu.mdi.splot.edit.AxesTabPanel;
import edu.cnu.mdi.splot.io.PlotIO;
import edu.cnu.mdi.splot.pdata.Curve;
import edu.cnu.mdi.splot.pdata.FieldData;
import edu.cnu.mdi.splot.pdata.Histo2DData;
import edu.cnu.mdi.splot.pdata.HistoData;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.PlotDataType;
import edu.cnu.mdi.splot.pdata.StripChartCurve;

/** Checks plots drawn to scale. */
class EqualScaleTest {

	@TempDir
	Path folder;

	private interface Check {
		void run() throws Exception;
	}

	private static void edt(Check check) throws Exception {
		Throwable[] failure = new Throwable[1];
		SwingUtilities.invokeAndWait(() -> {
			try {
				check.run();
			} catch (Throwable t) {
				failure[0] = t;
			}
		});
		if (failure[0] instanceof Error error) {
			throw error;
		}
		if (failure[0] != null) {
			throw new AssertionError(failure[0]);
		}
	}

	private static PlotCanvas canvas(double width, double height, int across, int down) throws Exception {
		PlotData data = new PlotData(PlotDataType.XYXY, new String[] { "c" }, null);
		((Curve) data.getFirstCurve()).addAll(new double[] { 1, 1 + width }, new double[] { 1, 1 + height });
		PlotCanvas canvas = new PlotCanvas(data, "t", "x", "y");
		canvas.getParameters().setXLimitsMethod(LimitsMethod.USEDATALIMITS);
		canvas.getParameters().setYLimitsMethod(LimitsMethod.USEDATALIMITS);
		canvas.setSize(across, down);
		canvas.setWorldSystem();
		return canvas;
	}

	private static void assertToScale(PlotCanvas canvas) {
		Rectangle frame = canvas.getActiveBounds();
		Rectangle2D world = canvas.getWorld();
		double unit = frame.width / world.getWidth();
		assertEquals(unit * world.getHeight(), frame.height, 0.51 + 0.51 * world.getHeight() / world.getWidth());
	}

	@Test
	void theFrameShrinksOneWayAndStaysInTheMiddle() throws Exception {
		edt(() -> {
			for (double[] c : new double[][] { { 4, 4, 700, 400 }, { 4, 4, 300, 600 }, { 8, 2, 500, 500 },
					{ 2, 8, 500, 500 } }) {
				PlotCanvas canvas = canvas(c[0], c[1], (int) c[2], (int) c[3]);
				Rectangle all = new Rectangle(canvas.getActiveBounds());
				Rectangle2D world = (Rectangle2D) canvas.getWorld().clone();
				canvas.getParameters().setEqualScale(true);
				canvas.setAffineTransforms();
				Rectangle frame = canvas.getActiveBounds();
				assertToScale(canvas);
				assertTrue(all.contains(frame));
				assertTrue(frame.width == all.width || frame.height == all.height);
				assertEquals(all.getCenterX(), frame.getCenterX(), 1);
				assertEquals(all.getCenterY(), frame.getCenterY(), 1);
				assertEquals(world, canvas.getWorld());
				// Places still go both ways.
				Point p = canvas.dataToScreen(1 + c[0], 1 + c[1]);
				assertEquals(new Point(frame.x + frame.width, frame.y), p);
				Point2D.Double back = new Point2D.Double();
				canvas.screenToData(p, back);
				assertEquals(1 + c[0], back.x, 1e-9);
				canvas.getParameters().setEqualScale(false);
				canvas.setAffineTransforms();
				assertEquals(all, canvas.getActiveBounds());
			}
		});
	}

	@Test
	void zoomingAndReversingStayToScale() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(4, 4, 700, 400);
			canvas.getParameters().setEqualScale(true).setReverseXaxis(true);
			canvas.setAffineTransforms();
			Rectangle frame = canvas.getActiveBounds();
			canvas.zoomToRect(new Rectangle(frame.x + 20, frame.y + 30, 200, 50));
			assertToScale(canvas);
			canvas.scale(0.5);
			canvas.setAffineTransforms();
			assertToScale(canvas);
		});
	}

	@Test
	void logAxesAndVeryThinFramesFillTheSpace() throws Exception {
		edt(() -> {
			PlotCanvas thin = canvas(1000, 1, 500, 500);
			Rectangle all = new Rectangle(thin.getActiveBounds());
			thin.getParameters().setEqualScale(true);
			thin.setAffineTransforms();
			assertEquals(all, thin.getActiveBounds());

			PlotCanvas log = canvas(8, 2, 500, 500);
			log.getParameters().setEqualScale(true).setXScale(PlotParameters.AxisScale.LOG10);
			log.setWorldSystem();
			assertTrue(log.isXLogActive());
			assertEquals(all, log.getActiveBounds());
		});
	}

	private static boolean offered(PlotCanvas canvas) {
		for (Component c : new AxesTabPanel(canvas).getComponents()) {
			if (c instanceof JCheckBox box && box.getText().startsWith("Same scale")) {
				return box.isEnabled();
			}
		}
		throw new AssertionError("no such preference");
	}

	private static PlotCanvas plot(PlotData data) {
		return new PlotCanvas(data, "t", "x", "y");
	}

	@Test
	void preferencesOfferItOnlyWhereTheAxesCanBeCompared() throws Exception {
		edt(() -> {
			PlotCanvas xy = canvas(4, 4, 700, 400);
			assertTrue(offered(xy));
			assertTrue(offered(plot(new PlotData(new Histo2DData("h", 0, 1, 2, 0, 1, 2)))));
			assertTrue(offered(plot(new PlotData(new FieldData("f", 0, 1, 2, 0, 1, 2)))));
			assertFalse(offered(plot(new PlotData(new HistoData("h", 0, 1, 2)))));
			StripChartCurve strip = new StripChartCurve("s", 10, x -> x, 60_000);
			try {
				assertFalse(offered(plot(new PlotData(strip))));
			} finally {
				strip.shutdown();
			}
			xy.getParameters().setXScale(PlotParameters.AxisScale.LOG10);
			assertFalse(offered(xy));
			xy.getParameters().setXScale(PlotParameters.AxisScale.LINEAR).addRenderHint(RenderHint.BARPLOT);
			assertFalse(offered(xy));
			// What a program has set is not lost.
			xy.getParameters().setEqualScale(true);
			new AxesTabPanel(xy).apply();
			assertTrue(xy.getParameters().isEqualScale());
		});
	}

	@Test
	void preferencesAndFilesKeepIt() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(4, 4, 700, 400);
			assertFalse(canvas.getParameters().isEqualScale());
			new AxesTabPanel(canvas).apply();
			assertFalse(canvas.getParameters().isEqualScale());
			canvas.getParameters().setEqualScale(true);
			new AxesTabPanel(canvas).apply();
			PlotIO.save(canvas, folder.resolve("a.plot.json").toFile());
			assertTrue(PlotIO.loadCanvas(folder.resolve("a.plot.json").toFile()).getParameters().isEqualScale());
		});
	}
}
