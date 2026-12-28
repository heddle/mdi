package edu.cnu.mdi.splot.plot;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

import edu.cnu.mdi.splot.pdata.FieldData;
import edu.cnu.mdi.ui.colors.ScientificColorMap;

/** Draws a {@link FieldData} as an image. */
final class FieldDrawer {

	/** The number of different colors. */
	private static final int SHADES = 1024;

	private FieldDrawer() {
	}

	/**
	 * Get the values at the two ends of the color scale.
	 *
	 * <p>
	 * They are the ones set in the plot parameters, if any. If not, they span the
	 * data, except that a diverging color map always has zero in the middle.
	 * </p>
	 *
	 * @param params the plot parameters
	 * @param field  the data
	 * @return the lower and the higher value, which always differ
	 */
	static double[] range(PlotParameters params, FieldData field) {
		if (!Double.isNaN(params.getZMin())) {
			return new double[] { params.getZMin(), params.getZMax() };
		}
		double low = field.minValue();
		double high = field.maxValue();
		if (Double.isNaN(low)) {
			return new double[] { -1, 1 };
		}
		if (params.getColorMap().isDiverging()) {
			double most = Math.max(Math.abs(low), Math.abs(high));
			return most > 0 ? new double[] { -most, most } : new double[] { -1, 1 };
		}
		if (high > low) {
			return new double[] { low, high };
		}
		double pad = low == 0 ? 1 : 0.01 * Math.abs(low);
		return new double[] { low - pad, high + pad };
	}

	/**
	 * Draw the field. The caller sets the clip.
	 *
	 * @param g2     the graphics context
	 * @param canvas the canvas to draw on
	 * @param field  the data
	 */
	static void draw(Graphics2D g2, PlotCanvas canvas, FieldData field) {
		Rectangle frame = canvas.getActiveBounds();
		if (field == null || frame == null || frame.width < 1 || frame.height < 1) {
			return;
		}
		PlotParameters params = canvas.getParameters();
		Shader shader = new Shader(params.getColorMap(), range(params, field));
		double[] values = field.snapshot();
		if (canvas.isXLogActive() || canvas.isYLogActive()) {
			drawByPixel(g2, canvas, field, values, shader, frame);
		} else {
			drawScaled(g2, canvas, field, values, shader, frame);
		}
	}

	/** One pixel for each visible cell, stretched to fit. */
	private static void drawScaled(Graphics2D g2, PlotCanvas canvas, FieldData field, double[] values, Shader shader,
			Rectangle frame) {
		Point2D.Double a = new Point2D.Double();
		Point2D.Double b = new Point2D.Double();
		canvas.screenToData(new Point(frame.x, frame.y), a);
		canvas.screenToData(new Point(frame.x + frame.width, frame.y + frame.height), b);
		double dx = (field.xMax() - field.xMin()) / field.nx();
		double dy = (field.yMax() - field.yMin()) / field.ny();
		// One more than can be seen, because neighbors blend.
		int left = first((Math.min(a.x, b.x) - field.xMin()) / dx, field.nx());
		int right = last((Math.max(a.x, b.x) - field.xMin()) / dx, field.nx());
		int low = first((Math.min(a.y, b.y) - field.yMin()) / dy, field.ny());
		int high = last((Math.max(a.y, b.y) - field.yMin()) / dy, field.ny());
		int width = right - left;
		int height = high - low;
		if (width < 1 || height < 1) {
			return;
		}
		Point p = canvas.dataToScreen(field.xMin() + left * dx, field.yMin() + low * dy);
		Point q = canvas.dataToScreen(field.xMin() + right * dx, field.yMin() + high * dy);
		if (p == null || q == null) {
			return;
		}
		boolean flipX = q.x < p.x;
		boolean flipY = q.y < p.y;
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		for (int row = 0; row < height; row++) {
			int from = field.nx() * (flipY ? high - 1 - row : low + row);
			for (int column = 0; column < width; column++) {
				pixels[column + width * row] = shader.color(values[from + (flipX ? right - 1 - column : left + column)]);
			}
		}
		Rectangle place = new Rectangle(Math.min(p.x, q.x), Math.min(p.y, q.y), Math.max(1, Math.abs(q.x - p.x)),
				Math.max(1, Math.abs(q.y - p.y)));
		if (canvas.getParameters().isFieldSmooth()) {
			drawSmooth(g2, image, place, frame);
		} else {
			g2.drawImage(image, place.x, place.y, place.width, place.height, null);
		}
	}

	/**
	 * Stretches the image in memory, at the resolution of the screen, and then copies
	 * the result. Doing it straight on the screen can take ten times as long.
	 */
	private static void drawSmooth(Graphics2D g2, BufferedImage image, Rectangle place, Rectangle frame) {
		Rectangle seen = place.intersection(frame);
		if (seen.isEmpty()) {
			return;
		}
		AffineTransform transform = g2.getTransform();
		double scaleX = Math.hypot(transform.getScaleX(), transform.getShearY());
		double scaleY = Math.hypot(transform.getScaleY(), transform.getShearX());
		int width = Math.max(1, (int) Math.round(seen.width * scaleX));
		int height = Math.max(1, (int) Math.round(seen.height * scaleY));
		BufferedImage stretched = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
		Graphics2D inMemory = stretched.createGraphics();
		try {
			inMemory.scale(width / (double) seen.width, height / (double) seen.height);
			inMemory.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			inMemory.drawImage(image, place.x - seen.x, place.y - seen.y, place.width, place.height, null);
		} finally {
			inMemory.dispose();
		}
		g2.drawImage(stretched, seen.x, seen.y, seen.width, seen.height, null);
	}

	private static int first(double cell, int count) {
		return (int) Math.max(0, Math.min(count, Math.floor(cell) - 1));
	}

	private static int last(double cell, int count) {
		return (int) Math.max(0, Math.min(count, Math.ceil(cell) + 1));
	}

	/** Looks up the cell of each pixel. With a log axis the cells are not equally wide. */
	private static void drawByPixel(Graphics2D g2, PlotCanvas canvas, FieldData field, double[] values, Shader shader,
			Rectangle frame) {
		int[] columns = new int[frame.width];
		int[] rows = new int[frame.height];
		Point2D.Double place = new Point2D.Double();
		for (int i = 0; i < columns.length; i++) {
			canvas.screenToData(new Point(frame.x + i, frame.y), place);
			columns[i] = cell(place.x, field.xMin(), field.xMax(), field.nx());
		}
		for (int j = 0; j < rows.length; j++) {
			canvas.screenToData(new Point(frame.x, frame.y + j), place);
			rows[j] = cell(place.y, field.yMin(), field.yMax(), field.ny());
		}
		BufferedImage image = new BufferedImage(frame.width, frame.height, BufferedImage.TYPE_INT_ARGB_PRE);
		int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
		for (int j = 0; j < rows.length; j++) {
			for (int i = 0; i < columns.length; i++) {
				if (rows[j] >= 0 && columns[i] >= 0) {
					pixels[i + frame.width * j] = shader.color(values[columns[i] + field.nx() * rows[j]]);
				}
			}
		}
		g2.drawImage(image, frame.x, frame.y, null);
	}

	private static int cell(double at, double min, double max, int count) {
		return at >= min && at <= max ? Math.min(count - 1, (int) ((at - min) / (max - min) * count)) : -1;
	}

	/** Turns values into colors. */
	private static final class Shader {
		private final int[] shades = new int[SHADES + 1];
		private final double low;
		private final double high;

		Shader(ScientificColorMap map, double[] range) {
			Color[] scale = map.scale();
			for (int i = 0; i <= SHADES; i++) {
				shades[i] = ScientificColorMap.interpolate(scale, i / (double) SHADES).getRGB();
			}
			low = range[0];
			high = range[1];
		}

		/** The color of a value, or nothing at all if it is not finite. */
		int color(double value) {
			if (!Double.isFinite(value)) {
				return 0;
			}
			double share = (value - low) / (high - low);
			return shades[(int) Math.round(SHADES * Math.max(0, Math.min(1, share)))];
		}
	}
}
