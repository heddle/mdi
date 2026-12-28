package edu.cnu.mdi.splot.plot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.DoubleBinaryOperator;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import edu.cnu.mdi.splot.edit.AxesTabPanel;
import edu.cnu.mdi.splot.io.PlotIO;
import edu.cnu.mdi.splot.pdata.FieldData;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.PlotDataException;
import edu.cnu.mdi.ui.colors.ScientificColorMap;

/** Checks scalar field images: colors, places, axes and files. */
class FieldPlotTest {

	private static final int LOW = new Color(214, 104, 32).getRGB();
	private static final int HIGH = new Color(43, 95, 176).getRGB();
	private static final int WHITE = Color.WHITE.getRGB();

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

	/** A field on a 4 by 4 square whose lower left corner is given, without a legend. */
	private static PlotCanvas canvas(double corner, int points, DoubleBinaryOperator f) throws PlotDataException {
		FieldData field = new FieldData("f", corner, corner + 4, points, corner, corner + 4, points);
		field.setValues(f);
		PlotCanvas canvas = new PlotCanvas(new PlotData(field), "Test", "x", "y");
		canvas.getParameters().setLegendDrawing(false);
		canvas.setSize(500, 400);
		canvas.setWorldSystem();
		return canvas;
	}

	private static BufferedImage paint(PlotCanvas canvas) {
		canvas.setAffineTransforms();
		BufferedImage image = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, canvas.getWidth(), canvas.getHeight());
		canvas.paintComponent(g2);
		g2.dispose();
		return image;
	}

	private static int at(PlotCanvas canvas, BufferedImage image, double x, double y) {
		Point p = canvas.dataToScreen(x, y);
		return image.getRGB(p.x, p.y);
	}

	private static double quarters(double x, double y) {
		return x < 0 ? (y < 0 ? -2 : 0) : (y < 0 ? 1 : 2);
	}

	@Test
	void zeroIsWhiteAndEachCornerIsWhereItBelongs() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 4, FieldPlotTest::quarters);
			for (int turn = 0; turn < 4; turn++) {
				canvas.getParameters().setReverseXaxis(turn % 2 == 1);
				canvas.getParameters().setReverseYaxis(turn > 1);
				for (boolean smooth : new boolean[] { true, false }) {
					canvas.getParameters().setFieldSmooth(smooth);
					BufferedImage image = paint(canvas);
					assertEquals(LOW, at(canvas, image, -1.4, -1.4));
					assertEquals(WHITE, at(canvas, image, -1.4, 1.4));
					assertEquals(HIGH, at(canvas, image, 1.4, 1.4));
					int half = at(canvas, image, 1.4, -1.4);
					assertTrue(half != WHITE && half != HIGH, "half as strong");
				}
			}
		});
	}

	@Test
	void smoothBlendsAndPlainDoesNot() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 4, (x, y) -> x < 0 ? -1 : 1);
			int mixed = at(canvas, paint(canvas), 0.1, 0.3);
			assertTrue(mixed != LOW && mixed != HIGH);
			canvas.getParameters().setFieldSmooth(false);
			BufferedImage plain = paint(canvas);
			assertEquals(HIGH, at(canvas, plain, 0.1, 0.3));
			assertEquals(LOW, at(canvas, plain, -0.1, 0.3));
		});
	}

	@Test
	void zoomingInKeepsPlacesRight() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 400, (x, y) -> Math.abs(x - 1) < 0.1 && Math.abs(y + 1) < 0.1 ? 1 : 0);
			for (double size : new double[] { 3, 0.5, 0.02 }) {
				canvas.getParameters().setXRange(1.1 - size / 2, 1.1 + size / 2).setYRange(-1.05 - size / 2, -1.05 + size / 2);
				canvas.getParameters().setXLimitsMethod(LimitsMethod.MANUALLIMITS);
				canvas.getParameters().setYLimitsMethod(LimitsMethod.MANUALLIMITS);
				canvas.setWorldSystem();
				BufferedImage image = paint(canvas);
				// The edge is at 1.1. Cells are 0.01 wide.
				double off = Math.max(0.0085, 0.02 * size);
				assertEquals(HIGH, at(canvas, image, 1.1 - off, -1.05), "in at " + size);
				assertEquals(WHITE, at(canvas, image, 1.1 + off, -1.05), "out at " + size);
			}
			canvas.getParameters().setXRange(50, 60);
			canvas.setWorldSystem();
			assertEquals(WHITE, at(canvas, paint(canvas), 55, -1.05), "nothing to see");
		});
	}

	@Test
	void whatIsNotFiniteShowsTheBackground() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 40, (x, y) -> Math.hypot(x, y) < 1 ? Double.NaN : 1);
			canvas.setBackground(Color.GREEN);
			BufferedImage image = paint(canvas);
			assertEquals(Color.GREEN.getRGB(), at(canvas, image, 0.3, 0.3));
			assertEquals(HIGH, at(canvas, image, 1.5, 1.4));
		});
	}

	@Test
	void logAxesPutCellsWhereTheyBelong() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(1, 400, (x, y) -> x < 2 && y < 3 ? -1 : 1);
			canvas.getParameters().setXScale(PlotParameters.AxisScale.LOG10);
			canvas.getParameters().setYScale(PlotParameters.AxisScale.LOG10);
			canvas.setWorldSystem();
			assertTrue(canvas.isXLogActive() && canvas.isYLogActive());
			BufferedImage image = paint(canvas);
			assertEquals(LOW, at(canvas, image, 1.95, 2.9));
			assertEquals(HIGH, at(canvas, image, 2.05, 2.9));
			assertEquals(HIGH, at(canvas, image, 1.95, 3.1));
			assertEquals(WHITE, at(canvas, image, 7, 2.5), "past the edge");
		});
	}

	@Test
	void theColorScaleFollowsTheDataUnlessItIsSet() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 4, (x, y) -> x < 0 ? 1 : 3);
			PlotParameters params = canvas.getParameters();
			FieldData field = canvas.getPlotData().getFieldData();
			assertArrayEquals(new double[] { -3, 3 }, FieldDrawer.range(params, field));
			params.setColorMap(ScientificColorMap.VIRIDIS);
			assertArrayEquals(new double[] { 1, 3 }, FieldDrawer.range(params, field));
			params.setZRange(0, 2);
			assertArrayEquals(new double[] { 0, 2 }, FieldDrawer.range(params, field));
			params.setZRangeAutomatic();
			for (double same : new double[] { 0, 5, -5, Double.NaN }) {
				field.setValues((x, y) -> same);
				for (ScientificColorMap map : ScientificColorMap.values()) {
					params.setColorMap(map);
					double[] range = FieldDrawer.range(params, field);
					assertTrue(range[0] < range[1]);
					paint(canvas);
				}
			}
			assertThrows(IllegalArgumentException.class, () -> params.setZRange(2, 2));
			assertThrows(IllegalArgumentException.class, () -> params.setZRange(0, Double.NaN));
		});
	}

	@Test
	void legendEditMenuAndPreferencesKnowAboutFields() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 4, FieldPlotTest::quarters);
			canvas.getParameters().setLegendDrawing(true);
			paint(canvas);
			assertTrue(canvas.getActiveBounds().contains(canvas.getLegend()));
			assertFalse(canvas.getLegend().isEmpty());
			assertNull(new SplotEditMenu(canvas).getCurveItem());
			canvas.getParameters().setZRange(-1, 1).setFieldSmooth(false);
			new AxesTabPanel(canvas).apply();
			assertFalse(canvas.getParameters().isFieldSmooth());
			assertEquals(ScientificColorMap.ORANGE_BLUE, canvas.getParameters().getColorMap());
		});
	}

	@Test
	void filesKeepEverything() throws Exception {
		File file = folder.resolve("field.plot.json").toFile();
		edt(() -> {
			PlotCanvas canvas = canvas(-2, 5, (x, y) -> x == 0 && y == 0 ? Double.NaN : x * y / 3);
			canvas.getParameters().setZRange(-1, 2).setFieldSmooth(false).setColorMap(ScientificColorMap.BLUE_RED);
			PlotIO.save(canvas, file);
			PlotCanvas back = PlotIO.loadCanvas(file);
			assertArrayEquals(canvas.getPlotData().getFieldData().snapshot(),
					back.getPlotData().getFieldData().snapshot());
			assertEquals("f", back.getPlotData().getFieldData().name());
			assertEquals(-2, back.getPlotData().xMin());
			assertEquals(2, back.getPlotData().yMax());
			assertEquals(-1, back.getParameters().getZMin());
			assertEquals(2, back.getParameters().getZMax());
			assertFalse(back.getParameters().isFieldSmooth());
			assertEquals(ScientificColorMap.BLUE_RED, back.getParameters().getColorMap());
		});
		Files.writeString(file.toPath(), Files.readString(file.toPath()).replace("\"nx\": 5", "\"nx\": 6"));
		assertThrows(PlotDataException.class, () -> PlotIO.loadCanvas(file));
	}
}
