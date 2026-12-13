package paulscode.sound.codecs;

import com.jcraft.jogg.Packet;
import com.jcraft.jogg.Page;
import com.jcraft.jogg.StreamState;
import com.jcraft.jogg.SyncState;
import com.jcraft.jorbis.Block;
import com.jcraft.jorbis.Comment;
import com.jcraft.jorbis.DspState;
import com.jcraft.jorbis.Info;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.net.UnknownServiceException;
import java.nio.ByteOrder;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import paulscode.sound.ICodec;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.SoundSystemLogger;

@Environment(EnvType.CLIENT)
public class CodecJOrbis implements ICodec {
	private static final boolean GET = false;
	private static final boolean SET = true;
	private static final boolean XXX = false;
	protected URL url;
	protected URLConnection urlConnection = null;
	private InputStream inputStream;
	private AudioFormat audioFormat;
	private boolean endOfStream = false;
	private boolean initialized = false;
	private byte[] buffer = null;
	private int bufferSize;
	private int count = 0;
	private int index = 0;
	private int convertedBufferSize;
	private float[][][] pcmInfo;
	private int[] pcmIndex;
	private Packet joggPacket = new Packet();
	private Page joggPage = new Page();
	private StreamState joggStreamState = new StreamState();
	private SyncState joggSyncState = new SyncState();
	private DspState jorbisDspState = new DspState();
	private Block jorbisBlock = new Block(this.jorbisDspState);
	private Comment jorbisComment = new Comment();
	private Info jorbisInfo = new Info();
	private SoundSystemLogger logger = SoundSystemConfig.getLogger();
	private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

	@Override
	public void reverseByteOrder(boolean bl) {
	}

	@Override
	public boolean initialize(URL uRL) {
		this.initialized(true, false);
		if (this.joggStreamState != null) {
			this.joggStreamState.clear();
		}

		if (this.jorbisBlock != null) {
			this.jorbisBlock.clear();
		}

		if (this.jorbisDspState != null) {
			this.jorbisDspState.clear();
		}

		if (this.jorbisInfo != null) {
			this.jorbisInfo.clear();
		}

		if (this.joggSyncState != null) {
			this.joggSyncState.clear();
		}

		if (this.inputStream != null) {
			try {
				this.inputStream.close();
			} catch (IOException var7) {
			}
		}

		this.url = uRL;
		this.bufferSize = SoundSystemConfig.getStreamingBufferSize() / 2;
		this.buffer = null;
		this.count = 0;
		this.index = 0;
		this.joggStreamState = new StreamState();
		this.jorbisBlock = new Block(this.jorbisDspState);
		this.jorbisDspState = new DspState();
		this.jorbisInfo = new Info();
		this.joggSyncState = new SyncState();

		try {
			this.urlConnection = uRL.openConnection();
		} catch (UnknownServiceException unknownServiceException) {
			this.errorMessage("Unable to create a UrlConnection in method 'initialize'.");
			this.printStackTrace(unknownServiceException);
			this.cleanup();
			return false;
		} catch (IOException iOException3) {
			this.errorMessage("Unable to create a UrlConnection in method 'initialize'.");
			this.printStackTrace(iOException3);
			this.cleanup();
			return false;
		}

		if (this.urlConnection != null) {
			try {
				this.inputStream = this.openInputStream();
			} catch (IOException iOException4) {
				this.errorMessage("Unable to acquire inputstream in method 'initialize'.");
				this.printStackTrace(iOException4);
				this.cleanup();
				return false;
			}
		}

		this.endOfStream(true, false);
		this.joggSyncState.init();
		this.joggSyncState.buffer(this.bufferSize);
		this.buffer = this.joggSyncState.data;

		try {
			if (!this.readHeader()) {
				this.errorMessage("Error reading the header");
				return false;
			}
		} catch (IOException iOException5) {
			this.errorMessage("Error reading the header");
			return false;
		}

		this.convertedBufferSize = this.bufferSize * 2;
		this.jorbisDspState.synthesis_init(this.jorbisInfo);
		this.jorbisBlock.init(this.jorbisDspState);
		int i = this.jorbisInfo.channels;
		int j = this.jorbisInfo.rate;
		this.audioFormat = new AudioFormat(j, 16, i, true, false);
		this.pcmInfo = new float[1][][];
		this.pcmIndex = new int[this.jorbisInfo.channels];
		this.initialized(true, true);
		return true;
	}

	protected InputStream openInputStream() {
		return this.urlConnection.getInputStream();
	}

	@Override
	public boolean initialized() {
		return this.initialized(false, false);
	}

	@Override
	public SoundBuffer read() {
		byte[] bs = this.readBytes();
		return bs == null ? null : new SoundBuffer(bs, this.audioFormat);
	}

	@Override
	public SoundBuffer readAll() {
		byte[] bs = this.readBytes();

		while (!this.endOfStream(false, false)) {
			bs = appendByteArrays(bs, this.readBytes());
			if (bs != null && bs.length >= SoundSystemConfig.getMaxFileSize()) {
				break;
			}
		}

		return new SoundBuffer(bs, this.audioFormat);
	}

	@Override
	public boolean endOfStream() {
		return this.endOfStream(false, false);
	}

	@Override
	public void cleanup() {
		this.joggStreamState.clear();
		this.jorbisBlock.clear();
		this.jorbisDspState.clear();
		this.jorbisInfo.clear();
		this.joggSyncState.clear();
		if (this.inputStream != null) {
			try {
				this.inputStream.close();
			} catch (IOException var2) {
			}
		}

		this.joggStreamState = null;
		this.jorbisBlock = null;
		this.jorbisDspState = null;
		this.jorbisInfo = null;
		this.joggSyncState = null;
		this.inputStream = null;
	}

	@Override
	public AudioFormat getAudioFormat() {
		return this.audioFormat;
	}

	private boolean readHeader() {
		this.index = this.joggSyncState.buffer(this.bufferSize);
		int i = this.inputStream.read(this.joggSyncState.data, this.index, this.bufferSize);
		if (i < 0) {
			i = 0;
		}

		this.joggSyncState.wrote(i);
		if (this.joggSyncState.pageout(this.joggPage) != 1) {
			if (i < this.bufferSize) {
				return true;
			}

			this.errorMessage("Ogg header not recognized in method 'readHeader'.");
			return false;
		} else {
			this.joggStreamState.init(this.joggPage.serialno());
			this.jorbisInfo.init();
			this.jorbisComment.init();
			if (this.joggStreamState.pagein(this.joggPage) < 0) {
				this.errorMessage("Problem with first Ogg header page in method 'readHeader'.");
				return false;
			}

			if (this.joggStreamState.packetout(this.joggPacket) != 1) {
				this.errorMessage("Problem with first Ogg header packet in method 'readHeader'.");
				return false;
			}

			if (this.jorbisInfo.synthesis_headerin(this.jorbisComment, this.joggPacket) < 0) {
				this.errorMessage("File does not contain Vorbis header in method 'readHeader'.");
				return false;
			}

			int j = 0;

			while (j < 2) {
				while (j < 2) {
					int k = this.joggSyncState.pageout(this.joggPage);
					if (k == 0) {
						break;
					}

					if (k == 1) {
						this.joggStreamState.pagein(this.joggPage);

						while (j < 2) {
							k = this.joggStreamState.packetout(this.joggPacket);
							if (k == 0) {
								break;
							}

							if (k == -1) {
								this.errorMessage("Secondary Ogg header corrupt in method 'readHeader'.");
								return false;
							}

							this.jorbisInfo.synthesis_headerin(this.jorbisComment, this.joggPacket);
							j++;
						}
					}
				}

				this.index = this.joggSyncState.buffer(this.bufferSize);
				i = this.inputStream.read(this.joggSyncState.data, this.index, this.bufferSize);
				if (i < 0) {
					i = 0;
				}

				if (i == 0 && j < 2) {
					this.errorMessage("End of file reached before finished readingOgg header in method 'readHeader'");
					return false;
				}

				this.joggSyncState.wrote(i);
			}

			this.index = this.joggSyncState.buffer(this.bufferSize);
			this.buffer = this.joggSyncState.data;
			return true;
		}
	}

	private byte[] readBytes() {
		if (!this.initialized(false, false)) {
			return null;
		}

		if (this.endOfStream(false, false)) {
			return null;
		}

		Object object = null;
		switch (this.joggSyncState.pageout(this.joggPage)) {
			case -1:
			case 0:
				this.endOfStream(true, true);
				break;
			case 1:
				this.joggStreamState.pagein(this.joggPage);
				if (this.joggPage.granulepos() == 0L) {
					this.endOfStream(true, true);
				} else {
					label45:
					while (true) {
						switch (this.joggStreamState.packetout(this.joggPacket)) {
							case -1:
							case 0:
								if (this.joggPage.eos() != 0) {
									this.endOfStream(true, true);
								}
								break label45;
							case 1:
								object = appendByteArrays((byte[])object, this.decodeCurrentPacket());
						}
					}
				}
		}

		if (!this.endOfStream(false, false)) {
			this.index = this.joggSyncState.buffer(this.bufferSize);
			if (this.index == -1) {
				this.endOfStream(true, true);
			} else {
				this.buffer = this.joggSyncState.data;

				try {
					this.count = this.inputStream.read(this.buffer, this.index, this.bufferSize);
				} catch (Exception exception) {
					this.printStackTrace(exception);
					return (byte[])object;
				}

				this.joggSyncState.wrote(this.count);
				if (this.count == 0) {
					this.endOfStream(true, true);
				}
			}
		}

		return (byte[])object;
	}

	private byte[] decodeCurrentPacket() {
		byte[] bs = new byte[this.convertedBufferSize];
		if (this.jorbisBlock.synthesis(this.joggPacket) == 0) {
			this.jorbisDspState.synthesis_blockin(this.jorbisBlock);
		}

		int l = this.convertedBufferSize / (this.jorbisInfo.channels * 2);
		int m = 0;

		int i;
		while (m < this.convertedBufferSize && (i = this.jorbisDspState.synthesis_pcmout(this.pcmInfo, this.pcmIndex)) > 0) {
			int k;
			if (i < l) {
				k = i;
			} else {
				k = l;
			}

			for (int n = 0; n < this.jorbisInfo.channels; n++) {
				int o = n * 2;

				for (int p = 0; p < k; p++) {
					int q = (int)(this.pcmInfo[0][n][this.pcmIndex[n] + p] * 32767.0F);
					if (q > 32767) {
						q = 32767;
					}

					if (q < -32768) {
						q = -32768;
					}

					if (q < 0) {
						q |= 32768;
					}

					if (LITTLE_ENDIAN) {
						bs[m + o] = (byte)q;
						bs[m + o + 1] = (byte)(q >>> 8);
					} else {
						bs[m + o + 1] = (byte)q;
						bs[m + o] = (byte)(q >>> 8);
					}

					o += 2 * this.jorbisInfo.channels;
				}
			}

			m += k * this.jorbisInfo.channels * 2;
			this.jorbisDspState.synthesis_read(k);
		}

		return trimArray(bs, m);
	}

	private synchronized boolean initialized(boolean bl, boolean bl2) {
		if (bl) {
			this.initialized = (boolean)bl2;
		}

		return this.initialized;
	}

	private synchronized boolean endOfStream(boolean bl, boolean bl2) {
		if (bl) {
			this.endOfStream = (boolean)bl2;
		}

		return this.endOfStream;
	}

	private static byte[] trimArray(byte[] bs, int i) {
		Object object = null;
		if (bs != null && bs.length > i) {
			object = new byte[i];
			System.arraycopy(bs, 0, object, 0, i);
		}

		return (byte[])object;
	}

	private static byte[] appendByteArrays(byte[] bs, byte[] cs) {
		if (bs == null && cs == null) {
			return null;
		}

		byte[] bs2;
		if (bs == null) {
			bs2 = new byte[cs.length];
			System.arraycopy(cs, 0, bs2, 0, cs.length);
			byte[] var5 = null;
		} else if (cs == null) {
			bs2 = new byte[bs.length];
			System.arraycopy(bs, 0, bs2, 0, bs.length);
			byte[] var3 = null;
		} else {
			bs2 = new byte[bs.length + cs.length];
			System.arraycopy(bs, 0, bs2, 0, bs.length);
			System.arraycopy(cs, 0, bs2, bs.length, cs.length);
			Object var4 = null;
			Object var6 = null;
		}

		return bs2;
	}

	private void errorMessage(String string) {
		this.logger.errorMessage("CodecJOrbis", string, 0);
	}

	private void printStackTrace(Exception exception) {
		this.logger.printStackTrace(exception, 1);
	}
}
