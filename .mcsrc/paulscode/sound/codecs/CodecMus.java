package paulscode.sound.codecs;

import java.io.InputStream;
import java.net.URL;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class CodecMus extends CodecJOrbis {
	@Override
	protected InputStream openInputStream() {
		return new CodecMus.MusInputStream(this.url, this.urlConnection.getInputStream());
	}

	@Environment(EnvType.CLIENT)
	class MusInputStream extends InputStream {
		private int hash;
		private InputStream inputStream;
		byte[] buffer = new byte[1];

		public MusInputStream(URL fileURL, InputStream inputStream) {
			this.inputStream = inputStream;
			String string = fileURL.getPath();
			string = string.substring(string.lastIndexOf("/") + 1);
			this.hash = string.hashCode();
		}

		@Override
		public int read() {
			int i = this.read(this.buffer, 0, 1);
			return i < 0 ? i : this.buffer[0];
		}

		@Override
		public int read(byte[] bs, int i, int j) {
			j = this.inputStream.read(bs, i, j);

			for (int i4 = 0; i4 < j; i4++) {
				int j5 = bs[i + i4] = (byte)(bs[i + i4] ^ this.hash >> 8);
				this.hash = this.hash * 498729871 + 85731 * j5;
			}

			return j;
		}
	}
}
