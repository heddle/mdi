package edu.cnu.mdi.splot.plot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.DoubleUnaryOperator;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import edu.cnu.mdi.graphics.style.SymbolType;
import edu.cnu.mdi.splot.fit.CurveDrawingMethod;
import edu.cnu.mdi.splot.io.PlotIO;
import edu.cnu.mdi.splot.pdata.Curve;
import edu.cnu.mdi.splot.pdata.HistoData;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.PlotDataType;

/** Checks that the legend goes where it hides least, and stays where it is dragged. */
class LegendPlacementTest {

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

	/** A plot from 0 to 1 both ways, looked at afresh on every repaint. */
	private static PlotCanvas canvas(PlotData data) {
		PlotCanvas canvas = new PlotCanvas(data, "Test", "x", "y");
		canvas.getParameters().setXRange(0, 1).setYRange(0, 1);
		canvas.getLegend().getPlacer().setShortestWait(0);
		canvas.setSize(600, 400);
		canvas.setWorldSystem();
		return canvas;
	}

	private static PlotCanvas curve(DoubleUnaryOperator f) throws Exception {
		PlotCanvas canvas = canvas(new PlotData(PlotDataType.XYXY, new String[] { "A curve" }, null));
		show(canvas, f);
		return canvas;
	}

	private static void show(PlotCanvas canvas, DoubleUnaryOperator f) {
		Curve curve = (Curve) canvas.getPlotData().getFirstCurve();
		curve.clearData();
		curve.setCurveDrawingMethod(CurveDrawingMethod.CONNECT);
		curve.getStyle().setSymbolType(SymbolType.NOSYMBOL);
		double[] x = new double[201];
		double[] y = new double[201];
		for (int i = 0; i <= 200; i++) {
			x[i] = i / 200.0;
			y[i] = f.applyAsDouble(x[i]);
		}
		curve.addAll(x, y);
	}

	private static Rectangle paint(PlotCanvas canvas) {
		BufferedImage image = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, canvas.getWidth(), canvas.getHeight());
		canvas.paintComponent(g2);
		g2.dispose();
		Legend legend = canvas.getLegend();
		assertTrue(canvas.getActiveBounds().contains(legend), "in the frame: " + legend);
		return new Rectangle(legend.x, legend.y, legend.width, legend.height);
	}

	/** Which corner of the plot a box is in, such as "top left". */
	private static String where(PlotCanvas canvas, Rectangle box) {
		Rectangle frame = canvas.getActiveBounds();
		String up = Math.abs(box.y - frame.y - LegendPlacer.GAP) <= 1 ? "top"
				: Math.abs(box.getMaxY() - frame.getMaxY() + LegendPlacer.GAP) <= 1 ? "bottom" : "middle";
		String across = Math.abs(box.x - frame.x - LegendPlacer.GAP) <= 1 ? "left"
				: Math.abs(box.getMaxX() - frame.getMaxX() + LegendPlacer.GAP) <= 1 ? "right" : "middle";
		return up + " " + across;
	}

	private static String place(PlotCanvas canvas) {
		return where(canvas, paint(canvas));
	}

	@Test
	void itGoesToTheFirstCornerThatIsClear() throws Exception {
		edt(() -> {
			assertEquals("top right", place(curve(x -> 0.1)));
			assertEquals("top left", place(curve(x -> x)));
			assertEquals("top right", place(curve(x -> 1 - x)));
			assertEquals("bottom right", place(curve(x -> 0.9)));
			assertEquals("bottom left", place(curve(x -> x < 0.9 ? 0.95 : Math.max(0.05, 0.95 - 18 * (x - 0.9)))));
		});
	}

	@Test
	void itUsesASideIfEveryCornerIsBusy() throws Exception {
		edt(() -> {
			// A cross fills the corners, and leaves the middle of each side clear.
			PlotData data = new PlotData(PlotDataType.XYXY, new String[] { "Up", "Down" }, null);
			for (int i = 0; i < 2; i++) {
				Curve curve = (Curve) data.getCurve(i);
				curve.setCurveDrawingMethod(CurveDrawingMethod.CONNECT);
				curve.getStyle().setSymbolType(SymbolType.NOSYMBOL);
				curve.addAll(new double[] { 0, 1 }, i == 0 ? new double[] { 0, 1 } : new double[] { 1, 0 });
			}
			assertEquals("middle right", place(canvas(data)));
		});
	}

	@Test
	void symbolsAndErrorBarsCount() throws Exception {
		edt(() -> {
			PlotData data = new PlotData(PlotDataType.XYEXYE, new String[] { "Points" }, null);
			Curve curve = (Curve) data.getFirstCurve();
			curve.setCurveDrawingMethod(CurveDrawingMethod.NONE);
			curve.getStyle().setSymbolType(SymbolType.CIRCLE);
			// Only the error bar of the point on the right reaches the top.
			curve.addAll(new double[] { 0.1, 0.9 }, new double[] { 0.2, 0.5 }, new double[] { 0, 0.5 });
			assertEquals("top left", place(canvas(data)));
		});
	}

	@Test
	void histogramsCount() throws Exception {
		edt(() -> {
			HistoData histo = new HistoData("Falling", 0.0, 1.0, 10);
			for (int bin = 0; bin < 10; bin++) {
				for (int n = 0; n < 10 * bin; n++) {
					histo.add((bin + 0.5) / 10);
				}
			}
			PlotCanvas canvas = canvas(new PlotData(histo));
			canvas.getParameters().setYRange(0, 100);
			canvas.setWorldSystem();
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void itKeepsClearOfTheExtraText() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> 0.1);
			canvas.getParameters().setExtraStrings("Some extra text", "in the usual corner");
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void itMovesOnlyForAMuchBetterPlace() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> 0.1);
			assertEquals("top right", place(canvas));
			// Just grazing the box is not worth a move.
			show(canvas, x -> x > 0.985 ? 0.93 : 0.1);
			assertEquals("top right", place(canvas));
			// Running through it is.
			show(canvas, x -> 0.1 + 0.85 * x);
			assertEquals("top left", place(canvas));
			// And it does not go back just because it could.
			show(canvas, x -> 0.1);
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void anEmptyPlotDoesNotFixThePlace() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> 5);
			assertEquals("top right", place(canvas));
			show(canvas, x -> x > 0.97 ? 0.95 : 0.1);
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void aLookIsNotTakenOnEveryRepaint() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> 0.1);
			canvas.getLegend().getPlacer().setShortestWait(Long.MAX_VALUE);
			assertEquals("top right", place(canvas));
			show(canvas, x -> x);
			assertEquals("top right", place(canvas));
			canvas.getLegend().getPlacer().setShortestWait(0);
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void aPlotThatIsLeftAloneStopsRepainting() throws Exception {
		int[] repaints = new int[1];
		edt(() -> {
			PlotData data = new PlotData(PlotDataType.XYXY, new String[] { "A curve" }, null);
			PlotCanvas canvas = new PlotCanvas(data, "Test", "x", "y") {
				@Override
				public void repaint() {
					repaints[0]++;
					if (getLegend() != null && getWidth() > 0) {
						LegendPlacementTest.paint(this);
					}
				}
			};
			canvas.getParameters().setXRange(0, 1).setYRange(0, 1);
			canvas.setSize(600, 400);
			canvas.setWorldSystem();
			show(canvas, x -> x);
			canvas.getLegend().getPlacer().setShortestWait(50_000_000L);
			paint(canvas);
			paint(canvas);
			paint(canvas);
			repaints[0] = 0;
		});
		Thread.sleep(700);
		edt(() -> assertTrue(repaints[0] >= 1 && repaints[0] <= 2, "repaints: " + repaints[0]));
	}

	@Test
	void aDraggedLegendStaysPutInsideTheFrame() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> 0.1);
			Rectangle before = paint(canvas);
			drag(canvas, before.x + 5, before.y + 5, -100, 60);
			Rectangle after = paint(canvas);
			assertEquals(before.x - 100, after.x);
			assertEquals(before.y + 60, after.y);
			show(canvas, x -> x);
			assertEquals(after, paint(canvas));
			// A smaller window must not lose it. paint checks that it is inside.
			canvas.setSize(300, 200);
			paint(canvas);
			// Setting a place takes it back.
			canvas.getParameters().setLegendPlacement(LegendPlacement.AUTOMATIC);
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void aChosenCornerIsUsedWhateverIsThere() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> x);
			canvas.getParameters().setLegendPlacement(LegendPlacement.TOP_RIGHT);
			assertEquals("top right", place(canvas));
			canvas.getParameters().setLegendPlacement(LegendPlacement.BOTTOM_LEFT);
			assertEquals("bottom left", place(canvas));
			canvas.getParameters().setLegendPlacement(null);
			assertEquals(LegendPlacement.AUTOMATIC, canvas.getParameters().getLegendPlacement());
		});
	}

	@Test
	void theChoiceIsSaved() throws Exception {
		PlotCanvas[] canvas = new PlotCanvas[1];
		edt(() -> {
			canvas[0] = curve(x -> x);
			canvas[0].getParameters().setLegendPlacement(LegendPlacement.BOTTOM_RIGHT);
		});
		java.io.File file = java.io.File.createTempFile("legend", ".json");
		try {
			PlotIO.save(canvas[0], file);
			assertEquals(LegendPlacement.BOTTOM_RIGHT, PlotIO.loadCanvas(file).getParameters().getLegendPlacement());
			// A file from before there was a choice.
			String json = java.nio.file.Files.readString(file.toPath());
			String old = json.replaceAll("\"legendPlacement\"\\s*:\\s*\"BOTTOM_RIGHT\"\\s*,?", "");
			assertFalse(old.equals(json));
			java.nio.file.Files.writeString(file.toPath(), old);
			assertEquals(LegendPlacement.AUTOMATIC, PlotIO.loadCanvas(file).getParameters().getLegendPlacement());
		} finally {
			file.delete();
		}
	}

	private static void drag(PlotCanvas canvas, int x, int y, int dx, int dy) {
		int[] ids = { MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_RELEASED };
		for (int id : ids) {
			boolean moved = id != MouseEvent.MOUSE_PRESSED;
			canvas.dispatchEvent(new MouseEvent(canvas, id, 0, InputEvent.BUTTON1_DOWN_MASK, moved ? x + dx : x,
					moved ? y + dy : y, 1, false, MouseEvent.BUTTON1));
		}
	}
}
