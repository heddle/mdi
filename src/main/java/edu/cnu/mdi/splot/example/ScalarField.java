package edu.cnu.mdi.splot.example;

import javax.swing.Timer;

import edu.cnu.mdi.splot.pdata.FieldData;
import edu.cnu.mdi.splot.pdata.PlotData;
import edu.cnu.mdi.splot.pdata.PlotDataException;
import edu.cnu.mdi.splot.plot.PlotChangeType;

/**
 * Demonstrates a scalar field drawn as an image: the waves from two sources that
 * oscillate together, as they spread out and interfere.
 */
@SuppressWarnings("serial")
public class ScalarField extends AExample {

	private static final int POINTS = 300;
	private static final double SIZE = 5;
	private static final double SOURCE = 1.5;
	/** How many seconds the waves take to move on by one. */
	private static final double PERIOD = 1.5;

	// the wave is wave1 * cos(phase) + wave2 * sin(phase)
	private double[] wave1;
	private double[] wave2;
	private Timer timer;
	private long start;

	/** @param headless whether to construct the example without displaying a window */
	public ScalarField(boolean headless) {
		super(headless);
		if (!headless) {
			canvas.standUp();
		}
	}

	@Override
	protected PlotData createPlotData() throws PlotDataException {
		return new PlotData(new FieldData("Height", -SIZE, SIZE, POINTS, -SIZE, SIZE, POINTS));
	}

	@Override
	protected String getXAxisLabel() {
		return "x (wavelengths)";
	}

	@Override
	protected String getYAxisLabel() {
		return "y (wavelengths)";
	}

	@Override
	protected String getPlotTitle() {
		return "Waves from Two Sources (Scalar Field)";
	}

	@Override
	public void fillData() {
		// The places never change, so their part of the work is done only once.
		FieldData field = canvas.getPlotData().getFieldData();
		field.setValues((x, y) -> part(x, y - SOURCE, 0) + part(x, y + SOURCE, 0));
		wave1 = field.snapshot();
		field.setValues((x, y) -> part(x, y - SOURCE, -Math.PI / 2) + part(x, y + SOURCE, -Math.PI / 2));
		wave2 = field.snapshot();
		show(0);
	}

	// the wave of one source, which gets weaker as it spreads
	private static double part(double x, double y, double shift) {
		double r = Math.hypot(x, y);
		return Math.cos(2 * Math.PI * r + shift) / Math.sqrt(1 + 4 * r);
	}

	private void show(double phase) {
		double c = Math.cos(phase);
		double s = Math.sin(phase);
		double[] now = new double[wave1.length];
		for (int i = 0; i < now.length; i++) {
			now[i] = c * wave1[i] + s * wave2[i];
		}
		canvas.getPlotData().getFieldData().setValues(now);
		canvas.repaint();
	}

	@Override
	public void setParameters() {
		// The same color should mean the same height all the time.
		canvas.getParameters().setZRange(-0.8, 0.8);
		// The waves are round.
		canvas.getParameters().setEqualScale(true).setRoundTicks(true);
	}

	@Override
	public void plotChanged(PlotChangeType type) {
		if (timer != null) {
			timer.stop();
			timer = null;
		}
		if (type == PlotChangeType.STOODUP) {
			start = System.nanoTime();
			timer = new Timer(33, e -> {
				if (canvas.isShowing()) {
					show(2 * Math.PI * (System.nanoTime() - start) / 1e9 / PERIOD);
				}
			});
			timer.start();
		}
	}

	@Override
	public void dispose() {
		canvas.shutDown();
		super.dispose();
	}

	// ---------------------------------------------------------------
	public static void main(String arg[]) {
		javax.swing.SwingUtilities.invokeLater(() -> new ScalarField(false).setVisible(true));
	}
}
