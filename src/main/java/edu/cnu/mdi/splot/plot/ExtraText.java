package edu.cnu.mdi.splot.plot;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * A legend like rectangle for extra text
 *
 * @author heddle
 *
 */
@SuppressWarnings("serial")
public class ExtraText extends DraggableRectangle {

	// the owner plot panel
	private PlotCanvas _canvas;

	// the plot parameters
	private PlotParameters _params;

	// gap before text
	private final int HGAP = 8;

	// extra v gap
	private final int VGAP = 2;

	// finds a good place
	private final BoxPlacer _placer = new BoxPlacer();

	/**
	 * Create a Extra Text rectangle
	 *
	 * @param canvas the parent plot canvas
	 */
	public ExtraText(PlotCanvas canvas) {
		_canvas = canvas;
		_params = canvas.getParameters();
	}

	/**
	 * Draw the extra text
	 *
	 * @param g2 the graphics context
	 */
	public void draw(Graphics2D g2) {

		String[] extraStrings = _params.getExtraStrings();
		if (!measure()) {
			return;
		}

		g2.setColor(_params.getExtraBackground());
		g2.setFont(_params.getExtraFont());
		g2.fillRect(x, y, width, height);

		g2.setColor(_params.getExtraForeground());
		FontMetrics fm = _canvas.getFontMetrics(_params.getExtraFont());

		int xs = x + HGAP;
		int ys = y + VGAP + fm.getHeight();
		for (String s : extraStrings) {
			g2.drawString(s, xs, ys);
			ys += fm.getHeight();
		}

		if (_params.extraBorder()) {
			g2.setColor(_params.getExtraBorderColor());
			g2.drawRect(x, y, width, height);
		}

	}

	/**
	 * Get the size the text needs.
	 *
	 * @return the size, or {@code null} if there is nothing to draw
	 */
	Dimension neededSize() {
		return measure() ? getSize() : null;
	}

	// Work out the size. Returns whether there is anything to draw.
	private boolean measure() {
		width = getExtraWidth();
		height = getExtraHeight();
		return width >= 2 && height >= 2;
	}

	/**
	 * Move the text to where it belongs. The canvas does this before it draws the
	 * text.
	 *
	 * @param ink   where the data are
	 * @param avoid something else to keep clear of, or {@code null}
	 * @return whether there is any text to draw
	 */
	boolean place(BoxPlacer.Ink ink, Rectangle avoid) {
		if (!measure()) {
			return false;
		}
		setLocation(_placer.place(_canvas, ink, this, _beenMoved, _params.getExtraPlacement(), avoid, null));
		return true;
	}

	/** Whether the text was put somewhere on purpose, so that others should give way. */
	boolean isPinned() {
		return !_dragging && (_beenMoved || _params.getExtraPlacement() != BoxPlacement.AUTOMATIC);
	}

	/** Forget where the user dragged the text, and choose its place afresh. */
	void resetPlace() {
		_beenMoved = false;
		_placer.reset();
	}

	/**
	 * Get what chooses the automatic place.
	 *
	 * @return the placer
	 */
	BoxPlacer getPlacer() {
		return _placer;
	}

	// get required width of the extra box
	private int getExtraWidth() {
		FontMetrics fm = _canvas.getFontMetrics(_params.getExtraFont());
		String[] extraStrings = _params.getExtraStrings();
		if ((extraStrings == null) || (extraStrings.length < 1)) {
			return 0;
		}

		int maxStringWidth = 0;
		for (String s : extraStrings) {
			maxStringWidth = Math.max(maxStringWidth, fm.stringWidth(s));
		}

		return maxStringWidth + 2 * HGAP;
	}

	// get required height of the extra text rectangle
	private int getExtraHeight() {
		FontMetrics fm = _canvas.getFontMetrics(_params.getExtraFont());
		String[] extraStrings = _params.getExtraStrings();
		if ((extraStrings == null) || (extraStrings.length < 1)) {
			return 0;
		}

		return VGAP + (extraStrings.length) * (VGAP + fm.getHeight());
	}

}
