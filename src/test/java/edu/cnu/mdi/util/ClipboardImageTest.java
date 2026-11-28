package edu.cnu.mdi.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** What "Copy to Clipboard" offers. */
class ClipboardImageTest {

	private final BufferedImage image = new BufferedImage(30, 20, BufferedImage.TYPE_INT_RGB);

	@Test
	void onMacRealPngAndJpegBytesComeBeforeTheImage() throws Exception {
		var contents = new TakePicture.TransferableImage(image, true);

		// Order decides which one fills the PNG and JPEG clipboard types.
		assertArrayEquals(new DataFlavor[] { TakePicture.PNG_FLAVOR, TakePicture.JPEG_FLAVOR,
				DataFlavor.imageFlavor }, contents.getTransferDataFlavors());
		try (InputStream png = (InputStream) contents.getTransferData(TakePicture.PNG_FLAVOR)) {
			assertArrayEquals(new byte[] { (byte) 0x89, 'P', 'N', 'G' }, png.readNBytes(4));
		}
		try (InputStream jpeg = (InputStream) contents.getTransferData(TakePicture.JPEG_FLAVOR)) {
			assertArrayEquals(new byte[] { (byte) 0xFF, (byte) 0xD8 }, jpeg.readNBytes(2));
		}
		try (InputStream png = (InputStream) contents.getTransferData(TakePicture.PNG_FLAVOR)) {
			assertEquals(30, ImageIO.read(png).getWidth(), "can be read more than once");
		}
		assertSame(image, contents.getTransferData(DataFlavor.imageFlavor));
	}

	@Test
	void elsewhereOnlyTheImageIsOffered() throws Exception {
		var contents = new TakePicture.TransferableImage(image, false);

		assertArrayEquals(new DataFlavor[] { DataFlavor.imageFlavor }, contents.getTransferDataFlavors());
		assertThrows(UnsupportedFlavorException.class,
				() -> contents.getTransferData(TakePicture.PNG_FLAVOR));
	}
}
