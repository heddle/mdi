package edu.cnu.mdi.splot.pdata;

/**
 * Types of data sets
 *
 * @author heddle These are the different types of data sets.
 *         <ul>
 *         <li><code>XYXY</code> An arbitrary number of (x, y) columns
 *         <li><code>XYEXYE</code> An arbitrary number of (x, y, yerr) columns
 *         <li><code>H1D</code> Data values for a 1D histogram
 *         <li><code>STRIP</code> xy strip chart
 *         <li><code>H2D</code> Data values for a 2D histogram
 *         <li><code>FIELD</code> A scalar field to be drawn as an image
 *         </ul>
 */
public enum PlotDataType {
	XYXY, XYEXYE, H1D, STRIP, H2D, FIELD;

}
