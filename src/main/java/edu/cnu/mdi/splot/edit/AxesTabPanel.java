package edu.cnu.mdi.splot.edit;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import edu.cnu.mdi.component.CommonBorder;
import edu.cnu.mdi.splot.pdata.PlotDataType;
import edu.cnu.mdi.splot.plot.PlotCanvas;
import edu.cnu.mdi.splot.plot.PlotParameters;
import edu.cnu.mdi.ui.colors.ColorMapSelectorPanel;
import edu.cnu.mdi.ui.fonts.Fonts;

/**
 * Tab for axis behavior: limits, scaling (linear/log), include-zero, tick formatting.
 */
@SuppressWarnings("serial")
public class AxesTabPanel extends JPanel {

    private final PlotParameters _params;

	private final AxesLimitsPanel _limitsPanel;

	private final JCheckBox _includeXZero;
	private final JCheckBox _includeYZero;

	private final JCheckBox _reverseX;
	private final JCheckBox _reverseY;

	private final JCheckBox _logX;
	private final JCheckBox _logY;
	private final JCheckBox _logZ;           // heatmap only
	private final JCheckBox _showEmptyBins;  // heatmap only
	private final ColorMapSelectorPanel _colorMapPanel; // heatmap and scalar field only
	private final JCheckBox _equalScale;
	private final JCheckBox _roundTicks;
	private final JCheckBox _smooth;         // scalar field only

	private final JSpinner _decX;
	private final JSpinner _expX;
	private final JSpinner _decY;
	private final JSpinner _expY;

	// snapshot for deciding if world system must be recomputed
	private final boolean _xZero0, _yZero0;
	private final boolean _xLog0, _yLog0;

	private final PlotDataType _plotDataType;

	// can x and y be the same kind of quantity?
	private final boolean _comparableAxes;

	/**
	 * Create the axes tab panel. This includes controls for axis limits, scaling,
	 * @param canvas the plot canvas
	 */
    public AxesTabPanel(PlotCanvas canvas) {
        _params = canvas.getParameters();
        _plotDataType = canvas.getPlotData().getType();
        // Counts, categories and times are not comparable with what is on the other axis.
        _comparableAxes = _plotDataType != PlotDataType.H1D && _plotDataType != PlotDataType.STRIP
        		&& !canvas.isBarPlot();

		setBorder(new CommonBorder("Axes"));
		setLayout(new GridBagLayout());

		// include zero in auto limits
		_xZero0 = _params.includeXZero();
		_yZero0 = _params.includeYZero();

		//reverse axes
        boolean _xReverse0 = _params.isReverseXaxis();
        boolean _yReverse0 = _params.isReverseYaxis();

		_xLog0 = (_params.getXScale() == PlotParameters.AxisScale.LOG10);
		_yLog0 = (_params.getYScale() == PlotParameters.AxisScale.LOG10);

        int _decX0 = _params.getNumDecimalX();
        int _expX0 = _params.getMinExponentX();
        int _decY0 = _params.getNumDecimalY();
        int _expY0 = _params.getMinExponentY();

		_limitsPanel = new AxesLimitsPanel(canvas);

		_includeXZero = new JCheckBox("Include X=0 in auto limits", _xZero0);
		_includeYZero = new JCheckBox("Include Y=0 in auto limits", _yZero0);

		_reverseX = new JCheckBox("Reverse X axis", _xReverse0);
		_reverseY = new JCheckBox("Reverse Y axis", _yReverse0);

		_logX = new JCheckBox("Log X (base 10)", _xLog0);
		_logY = new JCheckBox("Log Y (base 10)", _yLog0);
		_logZ = new JCheckBox("Log Z (heatmap)");
		_logZ.setToolTipText("Applies to heatmap/2D histogram intensity only");
		_logZ.setSelected(_params.isLogZ());

		// show empty bins (heatmap only)
		_showEmptyBins = new JCheckBox("Show empty bins (heatmap)");
		_showEmptyBins.setToolTipText("If selected, bins with zero counts are shown in white");
		_showEmptyBins.setSelected(_params.showEmptyBins());

		_equalScale = new JCheckBox("Same scale on both axes", _params.isEqualScale());
		_equalScale.setToolTipText("If selected, one unit is as long in x as in y, so circles stay round");

		_roundTicks = new JCheckBox("Ticks at round numbers", _params.isRoundTicks());
		_roundTicks.setToolTipText("If selected, linear axes have ticks at numbers like 0, 20, 40, with only the decimals needed");
		_roundTicks.addActionListener(e -> updateForLogSelection());

		// scalar field only
		_smooth = new JCheckBox("Smooth colors (field)", _params.isFieldSmooth());
		_smooth.setToolTipText("If selected, colors blend from one cell of a scalar field to the next");

		//color map for heatmap and scalar field
		_colorMapPanel = new ColorMapSelectorPanel(_params.getColorMap());

		// When log is selected, equal scales and include-zero are meaningless/invalid.
		_logX.addActionListener(e -> updateForLogSelection());
		_logY.addActionListener(e -> updateForLogSelection());

		_decX = new JSpinner(new SpinnerNumberModel(_decX0, 0, 10, 1));
		_expX = new JSpinner(new SpinnerNumberModel(_expX0, 0, 12, 1));
		_decY = new JSpinner(new SpinnerNumberModel(_decY0, 0, 10, 1));
		_expY = new JSpinner(new SpinnerNumberModel(_expY0, 0, 12, 1));

		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(4, 6, 4, 6);
		c.gridx = 0;
		c.gridy = 0;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1.0;

		// Limits editor
		c.gridwidth = 2;
		add(_limitsPanel, c);

		c.gridwidth = 1;

		// Row: include-zero + reverse (X)
		c.gridy++;
		c.gridx = 0;
		add(_includeXZero, c);
		c.gridx = 1;
		add(_reverseX, c);

		// Row: include-zero + reverse (Y)
		c.gridy++;
		c.gridx = 0;
		add(_includeYZero, c);
		c.gridx = 1;
		add(_reverseY, c);

		// Row: log toggles
		c.gridy++;
		c.gridx = 0;
		add(_logX, c);
		c.gridx = 1;
		add(_logY, c);

		// Row: log Z (heatmap only)
		// add Log Z in a new column
		c.gridx = 2;
		// a small inset so it doesn't jam against _logY
		int oldLeft = c.insets.left;
		c.insets = new Insets(c.insets.top, 12, c.insets.bottom, c.insets.right);
		add(_logZ, c);
		c.gridy++;
		add(_showEmptyBins, c);
		c.gridy -= 3;
		JLabel cmLabel = new JLabel("Color Map (heatmap, field)");
		cmLabel.setFont(Fonts.defaultFont);
		add(cmLabel, c);
		c.gridy++;
		add(_colorMapPanel, c);
		c.gridy++;
		int row = c.gridy;
		c.gridy = row + 2; // below the empty bins
		add(_smooth, c);
		c.gridy++;
		add(_equalScale, c);
		c.gridy++;
		add(_roundTicks, c);
		c.gridy = row;
		c.insets = new Insets(c.insets.top, oldLeft, c.insets.bottom, c.insets.right); // res


		// Tick formatting block
		c.gridy++;
		c.gridx = 0;
		add(new JLabel("X ticks: decimals"), c);
		c.gridx = 1;
		add(_decX, c);

		c.gridy++;
		c.gridx = 0;
		add(new JLabel("X ticks: sci exponent threshold"), c);
		c.gridx = 1;
		add(_expX, c);

		c.gridy++;
		c.gridx = 0;
		add(new JLabel("Y ticks: decimals"), c);
		c.gridx = 1;
		add(_decY, c);

		c.gridy++;
		c.gridx = 0;
		add(new JLabel("Y ticks: sci exponent threshold"), c);
		c.gridx = 1;
		add(_expY, c);

		// initial enforcement
		updateForLogSelection();
	}

	private void updateForLogSelection() {
		boolean xlog = _logX.isSelected();
		boolean ylog = _logY.isSelected();

		// log axes cannot include zero (and really shouldn't auto-include 0 anyway)
		_includeXZero.setEnabled(!xlog);
		if (xlog) {
			_includeXZero.setSelected(false);
		}

		_includeYZero.setEnabled(!ylog);
		if (ylog) {
			_includeYZero.setSelected(false);
		}

		_equalScale.setEnabled(_comparableAxes && !xlog && !ylog);

		_roundTicks.setEnabled(!xlog || !ylog);
		// Round ticks choose their own decimals, but the statistics of a histogram use these too.
		boolean formats = !_roundTicks.isSelected() || _plotDataType == PlotDataType.H1D;
		_decX.setEnabled(formats);
		_expX.setEnabled(formats);
		_decY.setEnabled(formats);
		_expY.setEnabled(formats);

		// log Z only for heatmaps, colormap also for scalar fields
		_logZ.setEnabled(_plotDataType == PlotDataType.H2D);
		_smooth.setEnabled(_plotDataType == PlotDataType.FIELD);
		_colorMapPanel.setEnabled(_plotDataType == PlotDataType.H2D || _plotDataType == PlotDataType.FIELD);
	}

	/**
	 * Apply changes.
	 *
	 * @return true if changes require recomputing the world system
	 */
	public boolean apply() {

		// Apply limits/methods first (may set manual ranges)
		_limitsPanel.apply();

		_params.setColorMap(_colorMapPanel.getSelectedColorMap());

		// Apply scale before include-zero, since include-zero is disabled in log mode.
		_params.setXScale(_logX.isSelected() ? PlotParameters.AxisScale.LOG10 : PlotParameters.AxisScale.LINEAR);
		_params.setYScale(_logY.isSelected() ? PlotParameters.AxisScale.LOG10 : PlotParameters.AxisScale.LINEAR);

		_params.setLogZ(_logZ.isSelected());
		_params.setShowEmptyBins(_showEmptyBins.isSelected());
		_params.setEqualScale(_equalScale.isSelected());
		_params.setRoundTicks(_roundTicks.isSelected());
		_params.setFieldSmooth(_smooth.isSelected());

		_params.includeXZero(_includeXZero.isSelected());
		_params.includeYZero(_includeYZero.isSelected());

		_params.setReverseXaxis(_reverseX.isSelected());
		_params.setReverseYaxis(_reverseY.isSelected());

		_params.setNumDecimalX(((Number) _decX.getValue()).intValue());
		_params.setMinExponentX(((Number) _expX.getValue()).intValue());
		_params.setNumDecimalY(((Number) _decY.getValue()).intValue());
		_params.setMinExponentY(((Number) _expY.getValue()).intValue());

		// Recompute world system if:
		//  - include-zero toggled (linear only)
		//  - log scale toggled (either axis)
		boolean includeZeroChanged = (_xZero0 != _includeXZero.isSelected()) || (_yZero0 != _includeYZero.isSelected());
		boolean scaleChanged = (_xLog0 != _logX.isSelected()) || (_yLog0 != _logY.isSelected());

		return includeZeroChanged || scaleChanged;
	}
}
