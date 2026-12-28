package edu.cnu.mdi.splot.pdata;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FieldDataTest {

	@Test
	void valuesBelongToCellCentersWithXFastest() {
		FieldData field = new FieldData("f", 0, 3, 3, 10, 14, 2);
		field.setValues((x, y) -> x + 100 * y);
		assertArrayEquals(new double[] { 1100.5, 1101.5, 1102.5, 1300.5, 1301.5, 1302.5 }, field.snapshot(), 1e-9);
		assertEquals(1302.5, field.value(2, 1), 1e-9);
		assertEquals(1300.5, field.valueAt(0.1, 13.9), 1e-9);
		assertEquals(1302.5, field.valueAt(3, 14), 1e-9);
		assertTrue(Double.isNaN(field.valueAt(3.01, 12)));
		assertTrue(Double.isNaN(field.valueAt(Double.NaN, 12)));
	}

	@Test
	void extremesFollowTheDataAndSkipWhatIsNotFinite() {
		FieldData field = new FieldData("f", 0, 1, 2, 0, 1, 2);
		assertEquals(0, field.maxValue());
		field.setValues(new double[] { -3, Double.NaN, Double.POSITIVE_INFINITY, 2 });
		assertEquals(-3, field.minValue());
		assertEquals(2, field.maxValue());
		field.setValue(0, 0, 7);
		assertEquals(2, field.minValue());
		assertEquals(7, field.maxValue());
		field.setValues((x, y) -> Double.NaN);
		assertTrue(Double.isNaN(field.minValue()));
		assertTrue(Double.isNaN(field.maxValue()));
	}

	@Test
	void arraysAreCopied() {
		FieldData field = new FieldData("f", 0, 1, 1, 0, 1, 1);
		double[] mine = { 5 };
		field.setValues(mine);
		mine[0] = 6;
		field.snapshot()[0] = 7;
		assertEquals(5, field.value(0, 0));
	}

	@Test
	void nonsenseIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> new FieldData("f", 1, 1, 2, 0, 1, 2));
		assertThrows(IllegalArgumentException.class, () -> new FieldData("f", 0, Double.NaN, 2, 0, 1, 2));
		assertThrows(IllegalArgumentException.class, () -> new FieldData("f", 0, 1, 0, 0, 1, 2));
		assertThrows(IllegalArgumentException.class, () -> new FieldData("f", 0, 1, 100000, 0, 1, 100000));
		FieldData field = new FieldData("f", 0, 1, 2, 0, 1, 2);
		assertThrows(IllegalArgumentException.class, () -> field.setValues(new double[3]));
		assertThrows(IndexOutOfBoundsException.class, () -> field.value(2, 0));
		assertThrows(PlotDataException.class, () -> new PlotData((FieldData) null));
		assertThrows(PlotDataException.class, () -> new PlotData(PlotDataType.FIELD, new String[] { "a" }, null));
	}
}
