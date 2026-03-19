package zipeditor.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

import org.junit.After;
import org.junit.Test;

import zipeditor.model.ZipContentDescriber.ContentTypeId;

/**
 * Testfälle für die {@link ZipModel#initialize} Methode: neue Dateien, leere
 * Dateien und existierende Zip-Dateien mit Inhalt.
 */
public class ZipModelInitializeTest {

	private ZipModel model;
	private File tempFile;

	@After
	public void after() {
		if (model != null) {
			model.dispose();
			model = null;
		}
		if (tempFile != null && tempFile.exists()) {
			tempFile.delete();
			tempFile = null;
		}
	}

	@Test
	public void shouldInitializeWithEmptyFile() throws Exception {
		tempFile = File.createTempFile("zipeditor-empty", ".zip");
		// Leere Datei: 0 Bytes
		try (FileOutputStream fos = new FileOutputStream(tempFile)) {
			// nichts schreiben
		}

		model = new ZipModel(tempFile, new FileInputStream(tempFile), true);

		assertEquals(ContentTypeId.ZIP_FILE, model.getType());
		assertNotNull(model.getRoot());
		assertTrue(model.getRoot().getChildren() == null || model.getRoot().getChildren().length == 0);
	}

	@Test
	public void shouldInitializeWithEmptyStreamWhenPathIsNull() throws Exception {
		InputStream emptyStream = new ByteArrayInputStream(new byte[0]);

		model = new ZipModel(null, emptyStream, true);

		assertEquals(ContentTypeId.ZIP_FILE, model.getType());
		assertNotNull(model.getRoot());
		assertTrue(model.getRoot().getChildren() == null || model.getRoot().getChildren().length == 0);
	}

	@Test
	public void shouldInitializeWithExistingZipWithContent() throws Exception {
		File path = new File("resources/archive.zip");
		model = new ZipModel(path, new FileInputStream(path), true);

		assertEquals(ContentTypeId.ZIP_FILE, model.getType());
		assertNotNull(model.getRoot());
		assertEquals(2, model.getRoot().getChildren().length);
		assertNotNull(model.getRoot().getChildByName("folder", false));
		assertNotNull(model.getRoot().getChildByName("about.html", false));
		assertNotNull(model.getRoot().getChildByName("folder", false)
				.getChildByName("about.html", false));
	}

	@Test
	public void shouldInitializeWithEmptyZipFile() throws Exception {
		// Minimales gültiges leeres Zip (nur End-of-Central-Directory Record)
		byte[] emptyZip = { 0x50, 0x4b, 0x05, 0x06, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
				0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00 };
		tempFile = File.createTempFile("zipeditor-emptyzip", ".zip");
		try (FileOutputStream fos = new FileOutputStream(tempFile)) {
			fos.write(emptyZip);
		}

		model = new ZipModel(tempFile, new FileInputStream(tempFile), true);

		assertEquals(ContentTypeId.ZIP_FILE, model.getType());
		assertNotNull(model.getRoot());
		assertTrue(model.getRoot().getChildren() == null || model.getRoot().getChildren().length == 0);
	}

}
