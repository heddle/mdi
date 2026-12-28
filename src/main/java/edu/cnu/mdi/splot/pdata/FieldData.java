package edu.cnu.mdi.splot.pdata;

import java.util.Objects;
import java.util.function.DoubleBinaryOperator;

/**
 * A number at every place in a rectangle, such as a wave, a potential or a
 * temperature, to be drawn as an image.
 *
 * <p>
 * Unlike the counts in a {@link Histo2DData}, the values may be negative. The
 * rectangle is divided into {@code nx * ny} equal cells, and each value belongs to
 * the center of its cell. A value that is not finite means that there is nothing
 * there, and the background shows.
 * </p>
 *
 * <p>
 * Values may be set on any thread while the plot is painted. Setting them does not
 * repaint the plot: call {@code repaint()} on its canvas when all are set.
 * </p>
 *
 * @since 1.5.0
 */
public final class FieldData {

	private final String name;
	private final double xMin;
	private final double xMax;
	private final int nx;
	private final double yMin;
	private final double yMax;
	private final int ny;

	private final Object lock = new Object();
	// x runs fastest
	private final double[] values;
	private double[] extremes;

	/**
	 * Create a field that is zero everywhere.
	 *
	 * @param name the name of what is shown, used in the legend
	 * @param xMin the left edge of the first cell
	 * @param xMax the right edge of the last cell
	 * @param nx   the number of cells in x
	 * @param yMin the lower edge of the first cell
	 * @param yMax the upper edge of the last cell
	 * @param ny   the number of cells in y
	 */
	public FieldData(String name, double xMin, double xMax, int nx, double yMin, double yMax, int ny) {
		this.name = Objects.requireNonNull(name, "name");
		if (nx < 1 || ny < 1) {
			throw new IllegalArgumentException("nx and ny must be at least 1");
		}
		if ((long) nx * ny > Integer.MAX_VALUE - 8) {
			throw new IllegalArgumentException("Too many cells: " + nx + " by " + ny);
		}
		if (!Double.isFinite(xMin) || !Double.isFinite(xMax) || !Double.isFinite(yMin) || !Double.isFinite(yMax)) {
			throw new IllegalArgumentException("The limits must be finite");
		}
		if (!(xMax > xMin) || !(yMax > yMin)) {
			throw new IllegalArgumentException("Each upper limit must be above the lower one");
		}
		this.xMin = xMin;
		this.xMax = xMax;
		this.nx = nx;
		this.yMin = yMin;
		this.yMax = yMax;
		this.ny = ny;
		values = new double[nx * ny];
	}

	/** @return the name of what is shown */
	public String name() {
		return name;
	}

	/** @return the left edge of the first cell */
	public double xMin() {
		return xMin;
	}

	/** @return the right edge of the last cell */
	public double xMax() {
		return xMax;
	}

	/** @return the number of cells in x */
	public int nx() {
		return nx;
	}

	/** @return the lower edge of the first cell */
	public double yMin() {
		return yMin;
	}

	/** @return the upper edge of the last cell */
	public double yMax() {
		return yMax;
	}

	/** @return the number of cells in y */
	public int ny() {
		return ny;
	}

	/**
	 * @param ix a cell number in x, from 0
	 * @return the x at the center of the cell
	 */
	public double xCenter(int ix) {
		return xMin + (ix + 0.5) * (xMax - xMin) / nx;
	}

	/**
	 * @param iy a cell number in y, from 0 at the bottom
	 * @return the y at the center of the cell
	 */
	public double yCenter(int iy) {
		return yMin + (iy + 0.5) * (yMax - yMin) / ny;
	}

	/**
	 * Set every value from a function of x and y, worked out at the center of each
	 * cell.
	 *
	 * @param function gives the value at (x, y)
	 */
	public void setValues(DoubleBinaryOperator function) {
		Objects.requireNonNull(function, "function");
		double[] made = new double[values.length];
		for (int iy = 0; iy < ny; iy++) {
			double y = yCenter(iy);
			for (int ix = 0; ix < nx; ix++) {
				made[ix + nx * iy] = function.applyAsDouble(xCenter(ix), y);
			}
		}
		setValues(made);
	}

	/**
	 * Set every value. The array is copied.
	 *
	 * @param all the value of cell (ix, iy) is at {@code ix + nx * iy}
	 */
	public void setValues(double[] all) {
		Objects.requireNonNull(all, "all");
		if (all.length != values.length) {
			throw new IllegalArgumentException("Expected " + values.length + " values but got " + all.length);
		}
		synchronized (lock) {
			System.arraycopy(all, 0, values, 0, values.length);
			extremes = null;
		}
	}

	/**
	 * Set one value.
	 *
	 * @param ix    the cell number in x, from 0
	 * @param iy    the cell number in y, from 0 at the bottom
	 * @param value the value
	 */
	public void setValue(int ix, int iy, double value) {
		int at = index(ix, iy);
		synchronized (lock) {
			values[at] = value;
			extremes = null;
		}
	}

	/**
	 * @param ix the cell number in x, from 0
	 * @param iy the cell number in y, from 0 at the bottom
	 * @return the value of the cell
	 */
	public double value(int ix, int iy) {
		int at = index(ix, iy);
		synchronized (lock) {
			return values[at];
		}
	}

	/**
	 * Get the value of the cell that holds a place.
	 *
	 * @param x where in x
	 * @param y where in y
	 * @return the value, or {@code NaN} outside the rectangle
	 */
	public double valueAt(double x, double y) {
		if (!(x >= xMin && x <= xMax && y >= yMin && y <= yMax)) {
			return Double.NaN;
		}
		int ix = Math.min(nx - 1, (int) ((x - xMin) / (xMax - xMin) * nx));
		int iy = Math.min(ny - 1, (int) ((y - yMin) / (yMax - yMin) * ny));
		return value(ix, iy);
	}

	/** @return a copy of all values, where cell (ix, iy) is at {@code ix + nx * iy} */
	public double[] snapshot() {
		synchronized (lock) {
			return values.clone();
		}
	}

	/** @return the lowest finite value, or {@code NaN} if there is none */
	public double minValue() {
		return extremes()[0];
	}

	/** @return the highest finite value, or {@code NaN} if there is none */
	public double maxValue() {
		return extremes()[1];
	}

	private double[] extremes() {
		synchronized (lock) {
			if (extremes == null) {
				double low = Double.POSITIVE_INFINITY;
				double high = Double.NEGATIVE_INFINITY;
				for (double v : values) {
					if (Double.isFinite(v)) {
						low = Math.min(low, v);
						high = Math.max(high, v);
					}
				}
				extremes = low > high ? new double[] { Double.NaN, Double.NaN } : new double[] { low, high };
			}
			return extremes;
		}
	}

	private int index(int ix, int iy) {
		return Objects.checkIndex(ix, nx) + nx * Objects.checkIndex(iy, ny);
	}
}
