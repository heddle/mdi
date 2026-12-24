package edu.cnu.mdi.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;

import javax.swing.JDesktopPane;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/** The information dialog, which all the views in a window share. */
class ViewInfoTest {

	private static AbstractViewInfo info(String title) {
		return new AbstractViewInfo() {
			@Override
			public String getTitle() {
				return title;
			}

			@Override
			public String getPurpose() {
				return "Tests the information dialog.";
			}
		};
	}

	private static BaseView newView(String title) {
		return new BaseView(new ViewPropertiesBuilder().title(title).visible(true).width(300).height(200).build()) {
			private static final long serialVersionUID = 1L;

			@Override
			public AbstractViewInfo getViewInfo() {
				return info(title + " page");
			}
		};
	}

	private static JEditorPane page(Container root) {
		for (Component child : root.getComponents()) {
			if (child instanceof JEditorPane pane) {
				return pane;
			}
			JEditorPane found = child instanceof Container inside ? page(inside) : null;
			if (found != null) {
				return found;
			}
		}
		return null;
	}

	@Test
	void onlyADifferentPageReplacesTheOneShown() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			JEditorPane pane = InfoDialogHelper.buildEditorPane(info("First"));
			assertFalse(InfoDialogHelper.setPage(pane, info("First")), "the reader would lose their place");
			assertTrue(InfoDialogHelper.setPage(pane, info("Second")));
			assertTrue(pane.getText().contains("Second"));
			assertTrue(InfoDialogHelper.setPage(pane, info("First")));
			assertTrue(pane.getText().contains("First"));
		});
	}

	/** Needs a display, so it is skipped in the headless build. */
	@Test
	void eachViewShowsItsOwnPageInTheSharedDialog() throws Exception {
		assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
		SwingUtilities.invokeAndWait(() -> {
			JFrame frame = new JFrame("ViewInfoTest");
			try {
				JDesktopPane desktop = new JDesktopPane();
				frame.setContentPane(desktop);
				frame.setSize(700, 400);
				BaseView first = newView("First");
				BaseView second = newView("Second");
				desktop.add(first);
				desktop.add(second);
				frame.setVisible(true);

				first.viewInfo();
				JDialog dialog = first.infoDialog;
				second.viewInfo();
				assertSame(dialog, second.infoDialog);
				assertTrue(page(dialog.getContentPane()).getText().contains("Second page"));

				first.viewInfo();
				assertSame(dialog, first.infoDialog);
				assertTrue(page(dialog.getContentPane()).getText().contains("First page"));

				// Asking again for the page on show leaves the reader's place alone.
				page(dialog.getContentPane()).setCaretPosition(5);
				first.viewInfo();
				assertEquals(5, page(dialog.getContentPane()).getCaretPosition());

				dialog.dispose();
				first.viewInfo();
				assertTrue(first.infoDialog.isShowing());
				assertTrue(page(first.infoDialog.getContentPane()).getText().contains("First page"));
			} finally {
				frame.dispose();
			}
		});
	}
}
