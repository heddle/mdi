package edu.cnu.mdi.splot.plot;

import edu.cnu.mdi.component.EnumComboBox;

/**
 * Where a plot puts its legend or its extra text. Whatever the choice, the user can
 * drag the box somewhere else, and it then stays there.
 */
public enum BoxPlacement {

	/** Wherever it hides least of the data, preferring the corners. */
	AUTOMATIC("Automatic"),

	/** The top left corner of the plot area. */
	TOP_LEFT("Top left"),

	/** The top right corner of the plot area. */
	TOP_RIGHT("Top right"),

	/** The bottom left corner of the plot area. */
	BOTTOM_LEFT("Bottom left"),

	/** The bottom right corner of the plot area. */
	BOTTOM_RIGHT("Bottom right");

	private final String displayName;

	BoxPlacement(String displayName) {
		this.displayName = displayName;
	}

	/**
	 * Get a nice label for combo boxes and menus.
	 *
	 * @return the display name
	 */
	public String getName() {
		return displayName;
	}

	@Override
	public String toString() {
		return displayName;
	}

	/**
	 * Obtain a combo box of choices.
	 *
	 * @param defaultChoice which value should be initially selected (nullable)
	 * @return the combo box
	 */
	public static EnumComboBox<BoxPlacement> getComboBox(BoxPlacement defaultChoice) {
		return new EnumComboBox<>(BoxPlacement.class, defaultChoice, null, BoxPlacement::getName);
	}
}
