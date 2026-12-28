package edu.cnu.mdi.splot.plot;

import java.awt.Dimension;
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
 * <p>There may be another box to keep clear of. That matters more than the data.</p>
 *
 * <p>With live data the best place may keep changing. The box stays where it is
 * unless another place is clearly better.</p>
 */
final class BoxPlacer {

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

	/** What it costs to lie on the other box: more than any amount of data. */
	private static final double COLLISION = 1e6;

	/** The least time between two looks at the data, in nanoseconds. */
	private long shortestWait = 250_000_000L;

	private Spot spot;
	/** Whether nothing had been drawn yet when the spot was chosen. */
	private boolean chosenBlind = true;
	/** What had to be avoided at the last look. */
	private Rectangle avoided;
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
	 * Find where a box belongs: where the user dragged it, or in the chosen corner, or
	 * where it hides least. It is always kept inside the plot area.
	 *
	 * @param canvas    the plot
	 * @param ink       where its data are
	 * @param box       the box, with its size set
	 * @param dragged   whether the user has dragged the box
	 * @param placement where the box should go otherwise
	 * @param avoid     something else to keep clear of, or {@code null}
	 * @param next      the size of a box to be placed after this one, or {@code null}
	 * @return where the box's top left corner should go
	 */
	Point place(PlotCanvas canvas, Ink ink, Rectangle box, boolean dragged, BoxPlacement placement, Rectangle avoid,
			Dimension next) {
		Rectangle frame = canvas.getActiveBounds();
		Point p = box.getLocation();
		if (!dragged) {
			p = switch (placement) {
			case AUTOMATIC -> findPlace(canvas, ink, box.width, box.height, avoid, next);
			case TOP_LEFT -> Spot.TOP_LEFT.locate(frame, box.width, box.height);
			case TOP_RIGHT -> Spot.TOP_RIGHT.locate(frame, box.width, box.height);
			case BOTTOM_LEFT -> Spot.BOTTOM_LEFT.locate(frame, box.width, box.height);
			case BOTTOM_RIGHT -> Spot.BOTTOM_RIGHT.locate(frame, box.width, box.height);
			};
		}
		return new Point(Math.max(frame.x, Math.min(frame.x + frame.width - box.width, p.x)),
				Math.max(frame.y, Math.min(frame.y + frame.height - box.height, p.y)));
	}

	/**
	 * Find the place where a box hides least.
	 *
	 * @param canvas the plot
	 * @param ink    where its data are
	 * @param width  the width of the box
	 * @param height the height of the box
	 * @param avoid  something else to keep clear of, or {@code null}
	 * @param next   the size of a box to be placed after this one, or {@code null}
	 * @return where the box's top left corner should go
	 */
	private Point findPlace(PlotCanvas canvas, Ink ink, int width, int height, Rectangle avoid,
			Dimension next) {
		Rectangle frame = canvas.getActiveBounds();
		long now = System.nanoTime();
		if (spot == null || now - lastLook >= wait || isInTheWay(avoid, spot, frame, width, height)) {
			spot = look(canvas, ink, width, height, avoid, next);
			avoided = avoid == null ? null : new Rectangle(avoid);
			lastLook = System.nanoTime();
			// Slow plots are looked at less often, so that this never takes much of the time.
			wait = shortestWait == 0 ? 0 : Math.max(shortestWait, 20 * (lastLook - now));
		} else {
			// The data may have changed since the last look, so look once more when it is time.
			lookAgain(canvas, wait - (now - lastLook));
		}
		return spot.locate(frame, width, height);
	}

	/** Whether something that has moved since the last look is now where the box is. */
	private boolean isInTheWay(Rectangle avoid, Spot spot, Rectangle frame, int width, int height) {
		if (avoid == null || new Rectangle(avoid).equals(avoided)) {
			return false;
		}
		Point p = spot.locate(frame, width, height);
		return withMargin(p, width, height).intersects(avoid);
	}

	private static Rectangle withMargin(Point p, int width, int height) {
		return new Rectangle(p.x - MARGIN, p.y - MARGIN, width + 2 * MARGIN, height + 2 * MARGIN);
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

	private Spot look(PlotCanvas canvas, Ink ink, int width, int height, Rectangle avoid, Dimension next) {
		Rectangle frame = canvas.getActiveBounds();
		int[][] sums = ink.sums();
		boolean blank = sums == null || sums[sums.length - 1][sums[0].length - 1] == 0;

		double[] hidden = new double[Spot.values().length];
		Spot best = null;
		double bestLeft = 0;
		for (Spot candidate : Spot.values()) {
			double cost = cost(candidate, sums, frame, width, height, avoid);
			hidden[candidate.ordinal()] = cost;
			if (best != null && cost > hidden[best.ordinal()]) {
				continue;
			}
			// Of equally good places, take the one that is best for the other box.
			double left = 0;
			if (next != null) {
				Rectangle taken = new Rectangle(candidate.locate(frame, width, height), new Dimension(width, height));
				left = Double.MAX_VALUE;
				for (Spot other : Spot.values()) {
					left = Math.min(left, cost(other, sums, frame, next.width, next.height, taken));
				}
			}
			if (best == null || cost < hidden[best.ordinal()] || left < bestLeft) {
				best = candidate;
				bestLeft = left;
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

	/** How bad it is to put a box somewhere. */
	private static double cost(Spot candidate, int[][] sums, Rectangle frame, int width, int height, Rectangle avoid) {
		Rectangle box = withMargin(candidate.locate(frame, width, height), width, height);
		double count = sums == null ? 0 : count(sums, box, frame);
		if (avoid != null && !avoid.isEmpty() && box.intersects(avoid)) {
			Rectangle shared = box.intersection(avoid);
			count += COLLISION + shared.width * (double) shared.height / (CELL * CELL);
		}
		// The middle of a side has to be worth it.
		return candidate.isCorner() ? count : 2 * count + 4;
	}

	/** Where the data are, worked out only if someone asks. Good for one repaint. */
	static final class Ink {
		private final PlotCanvas canvas;
		private final DataDrawer drawer;
		private int[][] sums;

		Ink(PlotCanvas canvas, DataDrawer drawer) {
			this.canvas = canvas;
			this.drawer = drawer;
		}

		/** The running sums, or null if no place can be better than another. */
		private int[][] sums() {
			PlotData data = canvas.getPlotData();
			// A heatmap or an image covers everything.
			if (sums == null && data != null && !data.isHisto2DData() && !data.isFieldData()) {
				sums = draw(canvas, drawer, data, canvas.getActiveBounds());
			}
			return sums;
		}
	}

	/**
	 * Draws the data on the hidden image and adds up what shows.
	 *
	 * @return at [row][column], the number of marked cells above and to the left
	 */
	private static int[][] draw(PlotCanvas canvas, DataDrawer drawer, PlotData data, Rectangle frame) {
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
