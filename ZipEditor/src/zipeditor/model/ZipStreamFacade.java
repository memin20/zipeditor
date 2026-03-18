package zipeditor.model;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipMethod;

/**
 * Facade for sequential ZIP reading that hides the underlying ZIP stream implementation.
 * <p>
 * Outside this facade, no {@link ZipInputStream}/{@link ZipArchiveInputStream} methods are used.
 */
final class ZipStreamFacade extends InputStream {

	private interface Backend {
		InputStream stream();

		ZipEntry getNextEntry() throws IOException;

		void closeEntry() throws IOException;
	}

	private final Backend backend;

	private ZipStreamFacade(Backend backend) {
		this.backend = backend;
	}

	static ZipStreamFacade openForModel(ZipModel model, InputStream in) {
		if (model.getType() == ZipContentDescriber.ContentTypeId.ZIP_ZSTD_FILE) {
			return new ZipStreamFacade(new CommonsBackend(in));
		}
		return new ZipStreamFacade(new JavaBackend(in));
	}

	static ZipStreamFacade openForModelPath(ZipModel model) throws IOException {
		return openForModel(model, new BufferedInputStream(new FileInputStream(model.getZipPath())));
	}

	/**
	 * Detect whether any entry in the stream uses Zstd compression.
	 * <p>
	 * The provided stream must support {@code mark/reset} (caller wraps if needed).
	 */
	static boolean containsZstdEntry(InputStream contents) throws IOException {
		ZipArchiveInputStream zip = new ZipArchiveInputStream(contents);
		for (ZipArchiveEntry e = zip.getNextZipEntry(); e != null; e = zip.getNextZipEntry()) {
			int method = e.getMethod();
			if (method == ZipMethod.ZSTD.getCode() || method == ZipMethod.ZSTD_DEPRECATED.getCode()) {
				return true;
			}
		}
		return false;
	}

	ZipEntry getNextEntry() throws IOException {
		return backend.getNextEntry();
	}

	void closeEntry() throws IOException {
		backend.closeEntry();
	}

	@Override
	public int read() throws IOException {
		return backend.stream().read();
	}

	@Override
	public int read(byte[] b, int off, int len) throws IOException {
		return backend.stream().read(b, off, len);
	}

	@Override
	public void close() throws IOException {
		backend.stream().close();
	}
	
	private static final class JavaBackend implements Backend {
		private final ZipInputStream in;

		private JavaBackend(InputStream in) {
			this.in = new ZipInputStream(in);
		}

		@Override
		public InputStream stream() {
			return in;
		}

		@Override
		public ZipEntry getNextEntry() throws IOException {
			return in.getNextEntry();
		}

		@Override
		public void closeEntry() throws IOException {
			in.closeEntry();
		}
	}

	private static final class CommonsBackend implements Backend {
		private final ZipArchiveInputStream in;

		private CommonsBackend(InputStream in) {
			this.in = new ZstdAwareZipArchiveInputStream(in);
		}

		@Override
		public InputStream stream() {
			return in;
		}

		@Override
		public ZipEntry getNextEntry() throws IOException {
			ZipArchiveEntry e = in.getNextZipEntry();
			return e != null ? toZipEntry(e) : null;
		}

		@Override
		public void closeEntry() throws IOException {
			// ZipArchiveInputStream doesn't expose a public per-entry close API; advancing is sufficient.
		}

		private ZipEntry toZipEntry(ZipArchiveEntry zipArchiveEntry) {
			ZipEntry e = new ZipEntry(zipArchiveEntry.getName());
			e.setMethod(zipArchiveEntry.getMethod());
			e.setTime(zipArchiveEntry.getTime());
			if (zipArchiveEntry.getSize() >= 0) {
				e.setSize(zipArchiveEntry.getSize());
			}
			if (zipArchiveEntry.getComment() != null) {
				e.setComment(zipArchiveEntry.getComment());
			}
			return e;
		}
	}
}

