package edu.cnu.mdi.splot.plot;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import javax.swing.Timer;

import edu.cnu.mdi.splot.pdata.PlotData;

/**
 * Finds the place in a plot where a box hides least of the data.
 *
 * <p>The data are drawn a second time, roughly, on a small hidden image, so
 * everything that shows is counted: lines, fits, symbols, error bars, bars and
 * histograms. How much of it lies under the box is then
 * counted for each corner and for the middle of each side.</p>
 *
 * <p>With live data the best place may keep changing. The box stays where it is
 * unless another place is clearly better.</p>
 */
final class LegendPlacer {

	/** Candidate places, best liked first. The corners come before the sides. */
	enum Spot {
		TOP_RIGHT(1, 0), TOP_LEFT(0, 0), BOTTOM_RIGHT(1, 1), BOTTOM_LEFT(0, 1),
		RIGHT(1, 0.5), LEFT(0, 0.5), TOP(0.5, 0), BOTTOM(0.5, 1);

		private final double fx;
		private final double fy;

		Spot(double fx, double fy) {
			this.fx = fx;
			this.fy = fy;
		}

		boolean isCorner() {
			return fx != 0.5 && fy != 0.5;
		}

		/** Where the box's corner goes to put the box here. */
		Point locate(Rectangle frame, int width, int height) {
			int x = frame.x + GAP + (int) Math.round(fx * (frame.width - width - 2 * GAP));
			int y = frame.y + GAP + (int) Math.round(fy * (frame.height - height - 2 * GAP));
			return new Point(x, y);
		}
	}

	/** Pixels between the box and the frame. */
	static final int GAP = 10;

	/** Pixels of plot to each pixel of the hidden image. */
	private static final int CELL = 3;

	/** Pixels around the box that should be clear as well. */
	private static final int MARGIN = 4;

	/** The least time between two looks at the data, in nanoseconds. */
	private long shortestWait = 250_000_000L;

	private Spot spot;
	/** Whether nothing had been drawn yet when the spot was chosen. */
	private boolean chosenBlind = true;
	private long lastLook;
	private long wait;
	private Timer later;

	/**
	 * Set the least time between two looks at the data.
	 *
	 * @param nanos the time in nanoseconds; 0 means to look every time
	 */
	void setShortestWait(long nanos) {
		shortestWait = nanos;
		wait = Math.min(wait, nanos);
	}

	/** Start again, with no place to hold on to. */
	void reset() {
		spot = null;
		chosenBlind = true;
	}

	/**
	 * Find a place for a box.
	 *
	 * @param canvas the plot
	 * @param drawer what draws its data
	 * @param width  the width of the box
	 * @param height the height of the box
	 * @param avoid  something else to keep clear of, or {@code null}
	 * @return where the box's top left corner should go
	 */
	Point place(PlotCanvas canvas, DataDrawer drawer, int width, int height, Rectangle avoid) {
		Rectangle frame = canvas.getActiveBounds();
		long now = System.nanoTime();
		if (spot == null || now - lastLook >= wait) {
			spot = look(canvas, drawer, width, height, avoid);
			lastLook = System.nanoTime();
			// Slow plots are looked at less often, so that this never takes much of the time.
			wait = shortestWait == 0 ? 0 : Math.max(shortestWait, 20 * (lastLook - now));
		} else {
			// The data may have changed since the last look, so look once more when it is time.
			lookAgain(canvas, wait - (now - lastLook));
		}
		return spot.locate(frame, width, height);
	}

	private void lookAgain(PlotCanvas canvas, long nanos) {
		if (later == null) {
			later = new Timer(0, e -> canvas.repaint());
			later.setRepeats(false);
		}
		if (!later.isRunning()) {
			later.setInitialDelay((int) Math.min(60_000, nanos / 1_000_000 + 1));
			later.start();
		}
	}

	private Spot look(PlotCanvas canvas, DataDrawer drawer, int width, int height, Rectangle avoid) {
		PlotData data = canvas.getPlotData();
		Rectangle frame = canvas.getActiveBounds();
		// A heatmap covers everything, so no place is better than another.
		boolean full = data.isHisto2DData();
		int[][] ink = full ? null : ink(canvas, drawer, data, frame);
		boolean blank = full || ink[ink.length - 1][ink[0].length - 1] == 0;

		double[] hidden = new double[Spot.values().length];
		Spot best = null;
		for (Spot candidate : Spot.values()) {
			Point p = candidate.locate(frame, width, height);
			Rectangle box = new Rectangle(p.x - MARGIN, p.y - MARGIN, width + 2 * MARGIN, height + 2 * MARGIN);
			double count = full ? 0 : count(ink, box, frame);
			if (avoid != null && !avoid.isEmpty() && box.intersects(avoid)) {
				Rectangle shared = box.intersection(avoid);
				count += shared.width * (double) shared.height / (CELL * CELL);
			}
			// The middle of a side has to be worth it.
			hidden[candidate.ordinal()] = candidate.isCorner() ? count : 2 * count + 4;
			if (best == null || hidden[candidate.ordinal()] < hidden[best.ordinal()]) {
				best = candidate;
			}
		}
		if (spot != null && !chosenBlind) {
			double here = hidden[spot.ordinal()];
			double slight = 0.01 * width * height / (CELL * CELL);
			if (here <= slight + 4 || hidden[best.ordinal()] > 0.5 * here) {
				best = spot;
			}
		}
		chosenBlind = blank;
		return best;
	}

	/**
	 * Draws the data on the hidden image and adds up what shows.
	 *
	 * @return at [row][column], the number of marked cells above and to the left
	 */
	private static int[][] ink(PlotCanvas canvas, DataDrawer drawer, PlotData data, Rectangle frame) {
		int columns = Math.max(1, (frame.width + CELL - 1) / CELL);
		int rows = Math.max(1, (frame.height + CELL - 1) / CELL);
		BufferedImage image = new BufferedImage(columns, rows, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = image.createGraphics();
		try {
			g2.scale(1.0 / CELL, 1.0 / CELL);
			g2.translate(-frame.x, -frame.y);
			g2.setClip(frame);
			g2.setFont(canvas.getFont());
			drawer.sketch(g2, data);
		} finally {
			g2.dispose();
		}
		int[] pixels = image.getRGB(0, 0, columns, rows, null, 0, columns);
		int[][] sums = new int[rows + 1][columns + 1];
		for (int row = 0; row < rows; row++) {
			int line = 0;
			for (int column = 0; column < columns; column++) {
				if (pixels[row * columns + column] >>> 24 != 0) {
					line++;
				}
				sums[row + 1][column + 1] = sums[row][column + 1] + line;
			}
		}
		return sums;
	}

	/** The number of marked cells under a box. */
	private static int count(int[][] sums, Rectangle box, Rectangle frame) {
		int rows = sums.length - 1;
		int columns = sums[0].length - 1;
		int left = clamp((box.x - frame.x) / CELL, columns);
		int right = clamp((box.x + box.width - frame.x + CELL - 1) / CELL, columns);
		int top = clamp((box.y - frame.y) / CELL, rows);
		int bottom = clamp((box.y + box.height - frame.y + CELL - 1) / CELL, rows);
		return sums[bottom][right] - sums[top][right] - sums[bottom][left] + sums[top][left];
	}

	private static int clamp(int value, int most) {
		return Math.max(0, Math.min(most, value));
	}
}
