package paulscode.sound.codecs;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import paulscode.sound.ICodec;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.SoundSystemLogger;

@Environment(EnvType.CLIENT)
public class CodecWav implements ICodec {
	private static final boolean GET = false;
	private static final boolean SET = true;
	private static final boolean XXX = false;
	private boolean endOfStream = false;
	private boolean initialized = false;
	private AudioInputStream myAudioInputStream = null;
	private SoundSystemLogger logger = SoundSystemConfig.getLogger();

	@Override
	public void reverseByteOrder(boolean bl) {
	}

	@Override
	public boolean initialize(URL uRL) {
		this.initialized(true, false);
		this.cleanup();
		if (uRL == null) {
			this.errorMessage("url null in method 'initialize'");
			this.cleanup();
			return false;
		}

		try {
			this.myAudioInputStream = AudioSystem.getAudioInputStream(new BufferedInputStream(uRL.openStream()));
		} catch (UnsupportedAudioFileException unsupportedAudioFileException) {
			this.errorMessage("Unsupported audio format in method 'initialize'");
			this.printStackTrace(unsupportedAudioFileException);
			return false;
		} catch (IOException iOException) {
			this.errorMessage("Error setting up audio input stream in method 'initialize'");
			this.printStackTrace(iOException);
			return false;
		}

		this.endOfStream(true, false);
		this.initialized(true, true);
		return true;
	}

	@Override
	public boolean initialized() {
		return this.initialized(false, false);
	}

	@Override
	public SoundBuffer read() {
		if (this.myAudioInputStream == null) {
			return null;
		}

		AudioFormat audioFormat = this.myAudioInputStream.getFormat();
		if (audioFormat == null) {
			this.errorMessage("Audio Format null in method 'read'");
			return null;
		}

		int i = 0;
		int j = 0;
		byte[] bs = new byte[SoundSystemConfig.getStreamingBufferSize()];

		try {
			while (!this.endOfStream(false, false) && i < bs.length) {
				if ((j = this.myAudioInputStream.read(bs, i, bs.length - i)) <= 0) {
					this.endOfStream(true, true);
					break;
				}

				i += j;
			}
		} catch (IOException iOException) {
			this.endOfStream(true, true);
			return null;
		}

		if (i <= 0) {
			return null;
		}

		if (i < bs.length) {
			bs = trimArray(bs, i);
		}

		byte[] cs = convertAudioBytes(bs, audioFormat.getSampleSizeInBits() == 16);
		return new SoundBuffer(cs, audioFormat);
	}

	@Override
	public SoundBuffer readAll() {
		if (this.myAudioInputStream == null) {
			this.errorMessage("Audio input stream null in method 'readAll'");
			return null;
		}

		AudioFormat audioFormat = this.myAudioInputStream.getFormat();
		if (audioFormat == null) {
			this.errorMessage("Audio Format null in method 'readAll'");
			return null;
		}

		Object object2 = null;
		int i = audioFormat.getChannels() * (int)this.myAudioInputStream.getFrameLength() * audioFormat.getSampleSizeInBits() / 8;
		if (i > 0) {
			object2 = new byte[audioFormat.getChannels() * (int)this.myAudioInputStream.getFrameLength() * audioFormat.getSampleSizeInBits() / 8];
			int ds = 0;
			int l = 0;

			try {
				while ((ds = this.myAudioInputStream.read((byte[])object2, l, ((Object[])object2).length - l)) != -1 && l < ((Object[])object2).length) {
					l += ds;
				}
			} catch (IOException iOException13) {
				this.errorMessage("Exception thrown while reading from the AudioInputStream (location #1).");
				this.printStackTrace(iOException13);
				return null;
			}
		} else {
			int var13 = 0;
			int var15 = 0;
			int n = 0;
			Object object15 = null;
			object15 = new byte[SoundSystemConfig.getFileChunkSize()];

			while (!this.endOfStream(false, false) && var13 < SoundSystemConfig.getMaxFileSize()) {
				var15 = 0;
				int var18 = 0;

				try {
					while (var15 < ((Object[])object15).length) {
						if ((var18 = this.myAudioInputStream.read((byte[])object15, var15, ((Object[])object15).length - var15)) <= 0) {
							this.endOfStream(true, true);
							break;
						}

						var15 += var18;
					}
				} catch (IOException iOException17) {
					this.errorMessage("Exception thrown while reading from the AudioInputStream (location #2).");
					this.printStackTrace(iOException17);
					return null;
				}

				var13 += var15;
				object2 = appendByteArrays((byte[])object2, (byte[])object15, var15);
			}
		}

		byte[] ds = convertAudioBytes((byte[])object2, audioFormat.getSampleSizeInBits() == 16);
		SoundBuffer soundBuffer = new SoundBuffer(ds, audioFormat);

		try {
			this.myAudioInputStream.close();
		} catch (IOException var9) {
		}

		return soundBuffer;
	}

	@Override
	public boolean endOfStream() {
		return this.endOfStream(false, false);
	}

	@Override
	public void cleanup() {
		if (this.myAudioInputStream != null) {
			try {
				this.myAudioInputStream.close();
			} catch (Exception var2) {
			}
		}

		this.myAudioInputStream = null;
	}

	@Override
	public AudioFormat getAudioFormat() {
		return this.myAudioInputStream == null ? null : this.myAudioInputStream.getFormat();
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

	private static byte[] convertAudioBytes(byte[] bs, boolean bl) {
		ByteBuffer byteBuffer2 = ByteBuffer.allocateDirect(bs.length);
		byteBuffer2.order(ByteOrder.nativeOrder());
		ByteBuffer byteBuffer3 = ByteBuffer.wrap(bs);
		byteBuffer3.order(ByteOrder.LITTLE_ENDIAN);
		if (bl) {
			ShortBuffer shortBuffer4 = byteBuffer2.asShortBuffer();
			ShortBuffer shortBuffer6 = byteBuffer3.asShortBuffer();

			while (shortBuffer6.hasRemaining()) {
				shortBuffer4.put(shortBuffer6.get());
			}
		} else {
			while (byteBuffer3.hasRemaining()) {
				byteBuffer2.put(byteBuffer3.get());
			}
		}

		((Buffer)byteBuffer2).rewind();
		if (!byteBuffer2.hasArray()) {
			byte[] bs5 = new byte[byteBuffer2.capacity()];
			byteBuffer2.get(bs5);
			((Buffer)byteBuffer2).clear();
			return bs5;
		} else {
			return byteBuffer2.array();
		}
	}

	private static byte[] appendByteArrays(byte[] bs, byte[] cs, int i) {
		if (bs == null && cs == null) {
			return null;
		}

		byte[] bs3;
		if (bs == null) {
			bs3 = new byte[i];
			System.arraycopy(cs, 0, bs3, 0, i);
			byte[] var6 = null;
		} else if (cs == null) {
			bs3 = new byte[bs.length];
			System.arraycopy(bs, 0, bs3, 0, bs.length);
			byte[] var4 = null;
		} else {
			bs3 = new byte[bs.length + i];
			System.arraycopy(bs, 0, bs3, 0, bs.length);
			System.arraycopy(cs, 0, bs3, bs.length, i);
			Object var5 = null;
			Object var7 = null;
		}

		return bs3;
	}

	private void errorMessage(String string) {
		this.logger.errorMessage("CodecWav", string, 0);
	}

	private void printStackTrace(Exception exception) {
		this.logger.printStackTrace(exception, 1);
	}
}
