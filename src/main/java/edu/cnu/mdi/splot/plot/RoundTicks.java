package edu.cnu.mdi.splot.plot;

import edu.cnu.mdi.format.DoubleFormat;

/**
 * Tick values at round numbers: all the multiples of 1, 2 or 5 times a power of
 * ten between two limits. The limits themselves need not be round.
 */
final class RoundTicks {

	/** Beyond this many ticks something is wrong with the limits. */
	private static final int MOST = 10_000;

	private final double min;
	private final double max;

	// the step is mantissa x 10^exponent
	private final int mantissa;
	private final int exponent;

	// the ticks are at first x step, (first + 1) x step, ...
	private final long first;
	private final int count;

	/**
	 * Finds about as many ticks as asked for.
	 *
	 * @param min    the lower limit
	 * @param max    the upper limit
	 * @param wanted how many ticks there should be, roughly, between the limits
	 */
	RoundTicks(double min, double max, int wanted) {
		this(min, max, split((max - min) / (Math.max(1, wanted) + 1)));
	}

	private RoundTicks(double min, double max, int[] step) {
		this.min = min;
		this.max = max;
		mantissa = step[0];
		exponent = step[1];
		// Rounding should not cost a tick that is right on a limit.
		double low = Math.ceil(min / step() - 1e-6);
		double high = Math.floor(max / step() + 1e-6);
		boolean usable = max > min && step() > 0 && high - low < MOST
				&& step() > 8 * Math.ulp(Math.max(Math.abs(min), Math.abs(max)));
		first = usable ? (long) low : 0;
		count = usable ? (int) (high - low) + 1 : 0;
	}

	/** The mantissa and the exponent of the round number closest to a step. */
	private static int[] split(double step) {
		if (!(step > 0) || Double.isInfinite(step)) {
			return new int[] { 1, 0 };
		}
		int exponent = (int) Math.floor(Math.log10(step));
		double fraction = step / Math.pow(10, exponent);
		if (fraction < 1.5) {
			return new int[] { 1, exponent };
		}
		if (fraction < 3) {
			return new int[] { 2, exponent };
		}
		return fraction < 7 ? new int[] { 5, exponent } : new int[] { 1, exponent + 1 };
	}

	/** The same limits with the next larger step. */
	RoundTicks coarser() {
		int[] step = switch (mantissa) {
		case 1 -> new int[] { 2, exponent };
		case 2 -> new int[] { 5, exponent };
		default -> new int[] { 1, exponent + 1 };
		};
		return new RoundTicks(min, max, step);
	}

	/**
	 * The unlabeled ticks between these, which are at round numbers too.
	 *
	 * @param wanted the most there should be between two labeled ticks
	 */
	RoundTicks finer(int wanted) {
		// 1 = 5 x 0.2 = 2 x 0.5, 2 = 4 x 0.5 = 2 x 1, 5 = 5 x 1
		int[] step = switch (mantissa) {
		case 1 -> wanted >= 4 ? new int[] { 2, exponent - 1 } : new int[] { 5, exponent - 1 };
		case 2 -> wanted >= 3 ? new int[] { 5, exponent - 1 } : new int[] { 1, exponent };
		default -> wanted >= 4 ? new int[] { 1, exponent } : null;
		};
		return step == null || wanted < 1 ? new RoundTicks(0, 0, new int[] { 1, 0 }) : new RoundTicks(min, max, step);
	}

	double step() {
		return scaled(mantissa);
	}

	/** A number of units of the last decimal; dividing keeps 0.3 from becoming 0.30000000000000004. */
	private double scaled(double units) {
		return exponent < 0 ? units / Math.pow(10, -exponent) : units * Math.pow(10, exponent);
	}

	int count() {
		return count;
	}

	double value(int i) {
		return scaled((double) (first + i) * mantissa);
	}

	/** The label of a tick, with as many decimals as the step needs. */
	String label(int i) {
		double value = value(i);
		if (first + i == 0) {
			return "0";
		}
		double largest = Math.max(Math.abs(min), Math.abs(max));
		// All the labels of an axis are written the same way.
		boolean scientific = largest >= 1e6 && exponent >= 3 || largest < 0.01 && exponent < -4;
		if (!scientific) {
			return DoubleFormat.doubleFormat(value, Math.max(0, -exponent));
		}
		int power = (int) Math.floor(Math.log10(Math.abs(value)) + 1e-9);
		return DoubleFormat.doubleFormat(value, Math.max(0, power - exponent), true);
	}
}
