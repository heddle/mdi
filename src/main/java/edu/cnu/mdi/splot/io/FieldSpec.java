package edu.cnu.mdi.splot.io;

/** How a scalar field image is saved. */
public final class FieldSpec {

	public String name;

	public int nx;
	public int ny;
	public double xmin;
	public double xmax;
	public double ymin;
	public double ymax;

	/** The value of cell (ix, iy) is at {@code ix + nx * iy}. Null means that there is nothing there. */
	public Double[] values;
}
