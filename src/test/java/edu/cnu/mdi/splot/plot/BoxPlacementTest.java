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

/**
 * Checks that the legend and the extra text go where they hide least, and stay where
 * they are dragged.
 */
class BoxPlacementTest {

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
		canvas.getExtra().getPlacer().setShortestWait(0);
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
		assertTrue(!canvas.getParameters().isLegendDrawn() || canvas.getActiveBounds().contains(legend), "in the frame: " + legend);
		return new Rectangle(legend.x, legend.y, legend.width, legend.height);
	}

	/** Which corner of the plot a box is in, such as "top left". */
	private static String where(PlotCanvas canvas, Rectangle box) {
		Rectangle frame = canvas.getActiveBounds();
		String up = Math.abs(box.y - frame.y - BoxPlacer.GAP) <= 1 ? "top"
				: Math.abs(box.getMaxY() - frame.getMaxY() + BoxPlacer.GAP) <= 1 ? "bottom" : "middle";
		String across = Math.abs(box.x - frame.x - BoxPlacer.GAP) <= 1 ? "left"
				: Math.abs(box.getMaxX() - frame.getMaxX() + BoxPlacer.GAP) <= 1 ? "right" : "middle";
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

	private static PlotCanvas withText(DoubleUnaryOperator f) throws Exception {
		PlotCanvas canvas = curve(f);
		canvas.getParameters().setExtraStrings("Some extra text", "on two lines");
		return canvas;
	}

	/** Paints, and tells where the legend and the extra text are. */
	private static String both(PlotCanvas canvas) {
		String legend = place(canvas);
		ExtraText extra = canvas.getExtra();
		assertTrue(canvas.getActiveBounds().contains(extra), "in the frame: " + extra);
		assertFalse(extra.intersects(canvas.getLegend()), "on the legend: " + extra);
		return legend + ", " + where(canvas, extra);
	}

	@Test
	void theLegendHasTheFirstChoice() throws Exception {
		edt(() -> {
			assertEquals("top right, top left", both(withText(x -> 0.1)));
			assertEquals("top left, bottom right", both(withText(x -> x)));
			assertEquals("top right, bottom left", both(withText(x -> 1 - x)));
		});
	}

	@Test
	void ofEquallyGoodPlacesTheLegendLeavesTheBetterOneToTheText() throws Exception {
		edt(() -> {
			// The small legend fits in either top corner, the wide text only on the right.
			PlotCanvas canvas = curve(x -> x > 0.27 && x < 0.3 ? 0.95 : 0.06);
			canvas.getParameters().setLegendLineLength(20);
			assertEquals("top right", place(canvas));
			canvas.getParameters().setExtraStrings("A line of extra text that is much wider than the legend")
					.setLegendPlacement(null);
			assertEquals("top left, top right", both(canvas));
		});
	}

	@Test
	void theExtraTextTakesTheBestPlaceIfThereIsNoLegend() throws Exception {
		edt(() -> {
			PlotCanvas canvas = withText(x -> 0.1);
			canvas.getParameters().setLegendDrawing(false);
			paint(canvas);
			assertEquals("top right", where(canvas, canvas.getExtra()));
		});
	}

	@Test
	void theExtraTextHidesDataRatherThanTheLegend() throws Exception {
		edt(() -> {
			// Data everywhere but in the top right corner.
			PlotCanvas canvas = withText(x -> 0);
			Curve curve = (Curve) canvas.getPlotData().getFirstCurve();
			for (int i = 0; i < 100; i++) {
				double top = i < 60 ? 1 : 0.7;
				curve.addAll(new double[] { i / 100.0, i / 100.0 }, new double[] { 0, top });
			}
			// both checks that they are apart.
			assertTrue(both(canvas).startsWith("top right, "));
		});
	}

	@Test
	void theExtraTextGetsOutOfTheWayOfADraggedLegend() throws Exception {
		edt(() -> {
			PlotCanvas canvas = withText(x -> 0.1);
			assertEquals("top right, top left", both(canvas));
			// It must not wait for the next look.
			canvas.getExtra().getPlacer().setShortestWait(Long.MAX_VALUE);
			paint(canvas);
			Rectangle extra = canvas.getExtra();
			Legend legend = canvas.getLegend();
			drag(canvas, legend.x + 5, legend.y + 5, extra.x - legend.x, 0);
			assertEquals("top left, top right", both(canvas));
		});
	}

	@Test
	void theLegendGivesWayToTextPutThereOnPurpose() throws Exception {
		edt(() -> {
			PlotCanvas canvas = withText(x -> 0.1);
			canvas.getParameters().setExtraPlacement(BoxPlacement.TOP_RIGHT);
			assertEquals("top left, top right", both(canvas));
			canvas.getParameters().setExtraPlacement(null).setLegendPlacement(null);
			assertEquals("top right, top left", both(canvas));
			ExtraText extra = canvas.getExtra();
			drag(canvas, extra.x + 5, extra.y + 5, canvas.getLegend().x - extra.x, 0);
			assertEquals("top left", place(canvas));
			assertFalse(extra.intersects(canvas.getLegend()));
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
	void aFreshChoiceTakesTheBestPlace() throws Exception {
		edt(() -> {
			PlotCanvas canvas = withText(x -> 0.1);
			assertEquals("top right, top left", both(canvas));
			// Just grazing the legend is not worth a move, unless this is another picture.
			show(canvas, x -> x > 0.976 ? 0.93 : 0.1);
			assertEquals("top right, top left", both(canvas));
			// It must not wait for the next look.
			canvas.getLegend().getPlacer().setShortestWait(Long.MAX_VALUE);
			canvas.getExtra().getPlacer().setShortestWait(Long.MAX_VALUE);
			canvas.placeBoxesAfresh();
			assertTrue(both(canvas).startsWith("top left, "));
		});
	}

	@Test
	void aFreshChoiceLeavesAloneWhatWasPutSomewhere() throws Exception {
		edt(() -> {
			PlotCanvas canvas = withText(x -> 0.1);
			canvas.getParameters().setExtraPlacement(BoxPlacement.BOTTOM_LEFT);
			Rectangle before = paint(canvas);
			drag(canvas, before.x + 5, before.y + 5, -100, 60);
			Rectangle dragged = paint(canvas);
			assertEquals(before.x - 100, dragged.x);
			show(canvas, x -> x);
			canvas.placeBoxesAfresh();
			assertEquals(dragged, paint(canvas));
			assertEquals("bottom left", where(canvas, canvas.getExtra()));

			PlotCanvas other = withText(x -> 0.1);
			paint(other);
			drag(other, other.getExtra().x + 5, other.getExtra().y + 5, 120, 90);
			paint(other);
			Rectangle text = new Rectangle(other.getExtra());
			show(other, x -> x);
			other.placeBoxesAfresh();
			paint(other);
			assertEquals(text, new Rectangle(other.getExtra()));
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
						BoxPlacementTest.paint(this);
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
			canvas.getParameters().setLegendPlacement(BoxPlacement.AUTOMATIC);
			assertEquals("top left", place(canvas));
		});
	}

	@Test
	void aChosenCornerIsUsedWhateverIsThere() throws Exception {
		edt(() -> {
			PlotCanvas canvas = curve(x -> x);
			canvas.getParameters().setLegendPlacement(BoxPlacement.TOP_RIGHT);
			assertEquals("top right", place(canvas));
			canvas.getParameters().setLegendPlacement(BoxPlacement.BOTTOM_LEFT);
			assertEquals("bottom left", place(canvas));
			canvas.getParameters().setLegendPlacement(null);
			assertEquals(BoxPlacement.AUTOMATIC, canvas.getParameters().getLegendPlacement());
		});
	}

	@Test
	void theChoiceIsSaved() throws Exception {
		PlotCanvas[] canvas = new PlotCanvas[1];
		edt(() -> {
			canvas[0] = curve(x -> x);
			canvas[0].getParameters().setLegendPlacement(BoxPlacement.BOTTOM_RIGHT)
					.setExtraPlacement(BoxPlacement.TOP_LEFT);
		});
		java.io.File file = java.io.File.createTempFile("legend", ".json");
		try {
			PlotIO.save(canvas[0], file);
			assertEquals(BoxPlacement.BOTTOM_RIGHT, PlotIO.loadCanvas(file).getParameters().getLegendPlacement());
			assertEquals(BoxPlacement.TOP_LEFT, PlotIO.loadCanvas(file).getParameters().getExtraPlacement());
			// A file from before there was a choice.
			String json = java.nio.file.Files.readString(file.toPath());
			String old = json.replaceAll("\"legendPlacement\"\\s*:\\s*\"BOTTOM_RIGHT\"\\s*,?", "");
			assertFalse(old.equals(json));
			java.nio.file.Files.writeString(file.toPath(), old);
			assertEquals(BoxPlacement.AUTOMATIC, PlotIO.loadCanvas(file).getParameters().getLegendPlacement());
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
