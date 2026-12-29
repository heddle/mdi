package edu.cnu.mdi.splot.plot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.swing.JCheckBox;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import edu.cnu.mdi.splot.edit.AxesTabPanel;
import edu.cnu.mdi.splot.io.PlotIO;
import edu.cnu.mdi.splot.pdata.Curve;
import edu.cnu.mdi.splot.pdata.HistoData;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.PlotDataType;
import edu.cnu.mdi.ui.fonts.Fonts;

/** Checks ticks at round numbers. */
class RoundTicksTest {

	@TempDir
	Path folder;

	private static List<String> labels(double min, double max, int wanted) {
		return labels(new RoundTicks(min, max, wanted));
	}

	private static List<String> labels(RoundTicks ticks) {
		List<String> labels = new ArrayList<>();
		for (int i = 0; i < ticks.count(); i++) {
			labels.add(ticks.label(i));
		}
		return labels;
	}

	@Test
	void labelsAreRoundWithOnlyTheDecimalsNeeded() {
		assertEquals(List.of("0", "2", "4", "6", "8"), labels(0, 8, 4));
		assertEquals(List.of("-5", "0", "5"), labels(-9, 9, 4));
		assertEquals(List.of("0.2", "0.4", "0.6"), labels(0.13, 0.71, 2));
		assertEquals(List.of("0", "50", "100", "150", "200"), labels(0, 200, 4));
		assertEquals(List.of("1000.0002", "1000.0004", "1000.0006"), labels(1000.00011, 1000.00069, 2));
		assertEquals(List.of("0", "5.0E5", "1.0E6", "1.5E6", "2.0E6"), sameDigits(labels(0, 2e6, 4)));
		assertEquals(List.of("0", "1E-6", "2E-6", "3E-6"), labels(0, 3.1e-6, 2));
	}

	/** Trailing zeros of a mantissa do not matter here. */
	private static List<String> sameDigits(List<String> labels) {
		return labels.stream().map(s -> s.matches("\\dE.*") ? s.charAt(0) + ".0" + s.substring(1) : s).toList();
	}

	@Test
	void ticksStayInsideAnyLimits() {
		Random random = new Random(1);
		for (int n = 0; n < 20_000; n++) {
			double size = Math.pow(10, 24 * random.nextDouble() - 12);
			double min = size * (random.nextDouble() - 0.5) * 4;
			double max = min + size * (0.01 + random.nextDouble());
			int wanted = 1 + random.nextInt(10);
			RoundTicks ticks = new RoundTicks(min, max, wanted);
			double step = ticks.step();
			assertTrue(ticks.count() >= wanted / 2 && ticks.count() <= 1.5 * wanted + 3, ticks.count() + " of " + wanted);
			for (int i = 0; i < ticks.count(); i++) {
				double value = ticks.value(i);
				assertTrue(value > min - 1e-5 * step && value < max + 1e-5 * step);
				assertEquals(value, Double.parseDouble(ticks.label(i)), 1e-6 * step);
			}
			// None is missing at either end.
			if (ticks.count() > 0) {
				assertTrue(ticks.value(0) - step < min);
				assertTrue(ticks.value(ticks.count() - 1) + step > max);
			}
			assertTrue(ticks.coarser().step() > step);
		}
	}

	@Test
	void theSmallTicksAreRoundAndMeetTheLargeOnes() {
		for (double max : new double[] { 5, 10, 25 }) {
			RoundTicks major = new RoundTicks(0, max, 4);
			for (int wanted = 0; wanted < 7; wanted++) {
				RoundTicks minor = major.finer(wanted);
				if (minor.count() == 0) {
					continue;
				}
				double parts = major.step() / minor.step();
				assertEquals(Math.rint(parts), parts, 1e-9);
				assertTrue(parts > 1 && parts <= wanted + 1);
			}
			assertEquals(0, major.finer(0).count());
			assertTrue(major.finer(4).count() > major.count());
		}
	}

	@Test
	void hopelessLimitsHaveNoTicks() {
		assertEquals(0, new RoundTicks(1, 1, 4).count());
		assertEquals(0, new RoundTicks(2, 1, 4).count());
		assertEquals(0, new RoundTicks(Double.NaN, 1, 4).count());
		assertEquals(0, new RoundTicks(0, Double.POSITIVE_INFINITY, 4).count());
		assertEquals(0, new RoundTicks(1e17, 1e17 + 32, 4).count());
	}

	@Test
	void labelsDoNotRunIntoEachOther() {
		Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
		FontMetrics fm = g.getFontMetrics(Fonts.plainFontDelta(-1));
		for (int pixels = 5; pixels < 900; pixels += 13) {
			RoundTicks ticks = PlotTicks.roundTicks(1000.0001, 1000.0101, 12, pixels, fm);
			double apart = ticks.step() / 0.01 * pixels;
			assertTrue(ticks.count() <= 1 || fm.stringWidth(ticks.label(0)) < apart);
		}
		assertTrue(PlotTicks.roundTicks(0, 10, 4, 600, fm).count() >= 4);
		g.dispose();
	}

	private static void edt(java.util.concurrent.Callable<Void> check) throws Exception {
		Throwable[] failure = new Throwable[1];
		SwingUtilities.invokeAndWait(() -> {
			try {
				check.call();
			} catch (Throwable t) {
				failure[0] = t;
			}
		});
		if (failure[0] != null) {
			throw new AssertionError(failure[0]);
		}
	}

	private static PlotCanvas canvas() throws Exception {
		PlotData data = new PlotData(PlotDataType.XYXY, new String[] { "c" }, null);
		((Curve) data.getFirstCurve()).addAll(new double[] { -7, 13 }, new double[] { 0, 1 });
		PlotCanvas canvas = new PlotCanvas(data, "t", "x", "y");
		canvas.getParameters().setXLimitsMethod(LimitsMethod.USEDATALIMITS).setYLimitsMethod(LimitsMethod.USEDATALIMITS);
		canvas.setSize(640, 480);
		canvas.setWorldSystem();
		return canvas;
	}

	/** Where the long ticks at the bottom are. */
	private static List<Integer> longTicks(PlotCanvas canvas) {
		BufferedImage image = new BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(Color.white);
		g.fillRect(0, 0, 640, 480);
		canvas.getPlotTicks().draw(g);
		g.dispose();
		Rectangle frame = canvas.getActiveBounds();
		List<Integer> found = new ArrayList<>();
		// Ticks on the sides are short of the middle part.
		for (int x = frame.x + 10; x < frame.x + frame.width - 10; x++) {
			if (image.getRGB(x, frame.y + frame.height - 5) == Color.black.getRGB()) {
				found.add(x);
			}
		}
		return found;
	}

	private static List<Integer> places(PlotCanvas canvas, double... values) {
		List<Integer> places = new ArrayList<>();
		for (double value : values) {
			places.add(canvas.dataToScreen(value, 0.5).x);
		}
		return places;
	}

	@Test
	void theyAreDrawnAtRoundNumbers() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas();
			assertEquals(places(canvas, -3, 1, 5, 9), longTicks(canvas));
			canvas.getParameters().setRoundTicks(true);
			assertEquals(places(canvas, -5, 0, 5, 10), longTicks(canvas));
			canvas.getParameters().setReverseXaxis(true);
			canvas.setAffineTransforms();
			assertEquals(places(canvas, 10, 5, 0, -5), longTicks(canvas));
			canvas.getPlotTicks().setNumMajorTickX(0);
			assertEquals(List.of(), longTicks(canvas));
			return null;
		});
	}

	private static JCheckBox box(AxesTabPanel panel) {
		for (Component c : panel.getComponents()) {
			if (c instanceof JCheckBox box && box.getText().startsWith("Ticks at round")) {
				return box;
			}
		}
		throw new AssertionError("no such preference");
	}

	private static boolean formats(AxesTabPanel panel) {
		for (Component c : panel.getComponents()) {
			if (c instanceof JSpinner spinner) {
				return spinner.isEnabled();
			}
		}
		throw new AssertionError("no such preference");
	}

	@Test
	void preferencesAndFilesKeepIt() throws Exception {
		edt(() -> {
			PlotCanvas canvas = canvas();
			AxesTabPanel panel = new AxesTabPanel(canvas);
			assertFalse(box(panel).isSelected());
			assertTrue(formats(panel));
			box(panel).doClick();
			assertFalse(formats(panel));
			panel.apply();
			assertTrue(canvas.getParameters().isRoundTicks());
			PlotIO.save(canvas, folder.resolve("a.plot.json").toFile());
			assertTrue(PlotIO.loadCanvas(folder.resolve("a.plot.json").toFile()).getParameters().isRoundTicks());

			canvas.getParameters().setXScale(PlotParameters.AxisScale.LOG10);
			assertTrue(box(new AxesTabPanel(canvas)).isEnabled());
			canvas.getParameters().setYScale(PlotParameters.AxisScale.LOG10);
			assertFalse(box(new AxesTabPanel(canvas)).isEnabled());

			// The statistics of a histogram use the decimals as well.
			PlotCanvas histogram = new PlotCanvas(new PlotData(new HistoData("h", 0, 1, 2)), "t", "x", "y");
			histogram.getParameters().setRoundTicks(true);
			assertTrue(formats(new AxesTabPanel(histogram)));
			return null;
		});
	}
}
