package paulscode.sound;

import java.net.URL;
import java.util.LinkedList;
import java.util.ListIterator;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Source {
	protected Class libraryType = Library.class;
	private static final boolean GET = false;
	private static final boolean SET = true;
	private static final boolean XXX = false;
	private SoundSystemLogger logger;
	public boolean rawDataStream = false;
	public AudioFormat rawDataFormat = null;
	public boolean temporary = false;
	public boolean priority = false;
	public boolean toStream = false;
	public boolean toLoop = false;
	public boolean toPlay = false;
	public String sourcename = "";
	public FilenameURL filenameURL = null;
	public Vector3D position;
	public int attModel = 0;
	public float distOrRoll = 0.0F;
	public float gain = 1.0F;
	public float sourceVolume = 1.0F;
	protected float pitch = 1.0F;
	public float distanceFromListener = 0.0F;
	public Channel channel = null;
	private boolean active = true;
	private boolean stopped = true;
	private boolean paused = false;
	protected SoundBuffer soundBuffer = null;
	protected ICodec codec = null;
	protected boolean reverseByteOrder = false;
	protected LinkedList soundSequenceQueue = null;
	protected final Object soundSequenceLock = new Object();
	public boolean preLoad = false;
	protected float fadeOutGain = -1.0F;
	protected float fadeInGain = 1.0F;
	protected long fadeOutMilis = 0L;
	protected long fadeInMilis = 0L;
	protected long lastFadeCheck = 0L;

	public Source(
		boolean bl, boolean bl2, boolean bl3, String string, FilenameURL filenameURL, SoundBuffer soundBuffer, float f, float g, float h, int i, float j, boolean bl4
	) {
		this.logger = SoundSystemConfig.getLogger();
		this.priority = (boolean)bl;
		this.toStream = (boolean)bl2;
		this.toLoop = (boolean)bl3;
		this.sourcename = string;
		this.filenameURL = filenameURL;
		this.soundBuffer = soundBuffer;
		this.position = new Vector3D(f, g, h);
		this.attModel = i;
		this.distOrRoll = j;
		this.temporary = (boolean)bl4;
		if (bl2 && filenameURL != null) {
			this.codec = SoundSystemConfig.getCodec(filenameURL.getFilename());
		}
	}

	public Source(Source source, SoundBuffer soundBuffer) {
		this.logger = SoundSystemConfig.getLogger();
		this.priority = source.priority;
		this.toStream = source.toStream;
		this.toLoop = source.toLoop;
		this.sourcename = source.sourcename;
		this.filenameURL = source.filenameURL;
		this.position = source.position.clone();
		this.attModel = source.attModel;
		this.distOrRoll = source.distOrRoll;
		this.temporary = source.temporary;
		this.sourceVolume = source.sourceVolume;
		this.rawDataStream = source.rawDataStream;
		this.rawDataFormat = source.rawDataFormat;
		this.soundBuffer = soundBuffer;
		if (this.toStream && this.filenameURL != null) {
			this.codec = SoundSystemConfig.getCodec(this.filenameURL.getFilename());
		}
	}

	public Source(AudioFormat audioFormat, boolean bl, String string, float f, float g, float h, int i, float j) {
		this.logger = SoundSystemConfig.getLogger();
		this.priority = (boolean)bl;
		this.toStream = true;
		this.toLoop = false;
		this.sourcename = string;
		this.filenameURL = null;
		this.soundBuffer = null;
		this.position = new Vector3D(f, g, h);
		this.attModel = i;
		this.distOrRoll = j;
		this.temporary = false;
		this.rawDataStream = true;
		this.rawDataFormat = audioFormat;
	}

	public void cleanup() {
		if (this.codec != null) {
			this.codec.cleanup();
		}

		synchronized (this.soundSequenceLock) {
			if (this.soundSequenceQueue != null) {
				this.soundSequenceQueue.clear();
			}

			this.soundSequenceQueue = null;
		}

		this.sourcename = null;
		this.filenameURL = null;
		this.position = null;
		this.soundBuffer = null;
		this.codec = null;
	}

	public void queueSound(FilenameURL filenameURL) {
		if (!this.toStream) {
			this.errorMessage("Method 'queueSound' may only be used for streaming and MIDI sources.");
		} else if (filenameURL == null) {
			this.errorMessage("File not specified in method 'queueSound'");
		} else {
			synchronized (this.soundSequenceLock) {
				if (this.soundSequenceQueue == null) {
					this.soundSequenceQueue = new LinkedList();
				}

				this.soundSequenceQueue.add(filenameURL);
			}
		}
	}

	public void dequeueSound(String string) {
		if (!this.toStream) {
			this.errorMessage("Method 'dequeueSound' may only be used for streaming and MIDI sources.");
		} else if (string != null && !string.equals("")) {
			synchronized (this.soundSequenceLock) {
				if (this.soundSequenceQueue != null) {
					this.soundSequenceQueue.remove(string);
				}
			}

			synchronized (this.soundSequenceLock) {
				if (this.soundSequenceQueue != null) {
					ListIterator listIterator = this.soundSequenceQueue.listIterator();

					while (listIterator.hasNext()) {
						if (((FilenameURL)listIterator.next()).getFilename().equals(string)) {
							listIterator.remove();
							break;
						}
					}
				}
			}
		} else {
			this.errorMessage("Filename not specified in method 'dequeueSound'");
		}
	}

	public void fadeOut(FilenameURL filenameURL, long l) {
		if (!this.toStream) {
			this.errorMessage("Method 'fadeOut' may only be used for streaming and MIDI sources.");
		} else if (l < 0L) {
			this.errorMessage("Miliseconds may not be negative in method 'fadeOut'.");
		} else {
			this.fadeOutMilis = l;
			this.fadeInMilis = 0L;
			this.fadeOutGain = 1.0F;
			this.lastFadeCheck = System.currentTimeMillis();
			synchronized (this.soundSequenceLock) {
				if (this.soundSequenceQueue != null) {
					this.soundSequenceQueue.clear();
				}

				if (filenameURL != null) {
					if (this.soundSequenceQueue == null) {
						this.soundSequenceQueue = new LinkedList();
					}

					this.soundSequenceQueue.add(filenameURL);
				}
			}
		}
	}

	public void fadeOutIn(FilenameURL filenameURL, long l, long m) {
		if (!this.toStream) {
			this.errorMessage("Method 'fadeOutIn' may only be used for streaming and MIDI sources.");
		} else if (filenameURL == null) {
			this.errorMessage("Filename/URL not specified in method 'fadeOutIn'.");
		} else if (l >= 0L && m >= 0L) {
			this.fadeOutMilis = l;
			this.fadeInMilis = m;
			this.fadeOutGain = 1.0F;
			this.lastFadeCheck = System.currentTimeMillis();
			synchronized (this.soundSequenceLock) {
				if (this.soundSequenceQueue == null) {
					this.soundSequenceQueue = new LinkedList();
				}

				this.soundSequenceQueue.clear();
				this.soundSequenceQueue.add(filenameURL);
			}
		} else {
			this.errorMessage("Miliseconds may not be negative in method 'fadeOutIn'.");
		}
	}

	public boolean checkFadeOut() {
		if (!this.toStream) {
			return false;
		}

		if (this.fadeOutGain == -1.0F && this.fadeInGain == 1.0F) {
			return false;
		}

		long l = System.currentTimeMillis();
		long m = l - this.lastFadeCheck;
		this.lastFadeCheck = l;
		if (this.fadeOutGain >= 0.0F) {
			if (this.fadeOutMilis == 0L) {
				this.fadeOutGain = 0.0F;
				this.fadeInGain = 0.0F;
				if (!this.incrementSoundSequence()) {
					this.stop();
				}

				this.positionChanged();
				this.preLoad = true;
				return false;
			} else {
				float f = (float)m / (float)this.fadeOutMilis;
				this.fadeOutGain -= f;
				if (this.fadeOutGain <= 0.0F) {
					this.fadeOutGain = -1.0F;
					this.fadeInGain = 0.0F;
					if (!this.incrementSoundSequence()) {
						this.stop();
					}

					this.positionChanged();
					this.preLoad = true;
					return false;
				} else {
					this.positionChanged();
					return true;
				}
			}
		} else if (this.fadeInGain < 1.0F) {
			this.fadeOutGain = -1.0F;
			if (this.fadeInMilis == 0L) {
				this.fadeOutGain = -1.0F;
				this.fadeInGain = 1.0F;
			} else {
				float g = (float)m / (float)this.fadeInMilis;
				this.fadeInGain += g;
				if (this.fadeInGain >= 1.0F) {
					this.fadeOutGain = -1.0F;
					this.fadeInGain = 1.0F;
				}
			}

			this.positionChanged();
			return true;
		} else {
			return false;
		}
	}

	public boolean incrementSoundSequence() {
		if (!this.toStream) {
			this.errorMessage("Method 'incrementSoundSequence' may only be used for streaming and MIDI sources.");
			return false;
		}

		synchronized (this.soundSequenceLock) {
			if (this.soundSequenceQueue != null && this.soundSequenceQueue.size() > 0) {
				this.filenameURL = (FilenameURL)this.soundSequenceQueue.remove(0);
				if (this.codec != null) {
					this.codec.cleanup();
				}

				this.codec = SoundSystemConfig.getCodec(this.filenameURL.getFilename());
				return true;
			} else {
				return false;
			}
		}
	}

	public void setTemporary(boolean bl) {
		this.temporary = (boolean)bl;
	}

	public void listenerMoved() {
	}

	public void setPosition(float f, float g, float h) {
		this.position.x = f;
		this.position.y = g;
		this.position.z = h;
	}

	public void positionChanged() {
	}

	public void setPriority(boolean bl) {
		this.priority = (boolean)bl;
	}

	public void setLooping(boolean bl) {
		this.toLoop = (boolean)bl;
	}

	public void setAttenuation(int i) {
		this.attModel = i;
	}

	public void setDistOrRoll(float f) {
		this.distOrRoll = f;
	}

	public float getDistanceFromListener() {
		return this.distanceFromListener;
	}

	public void setPitch(float f) {
		float f2 = f;
		if (f2 < 0.5F) {
			f2 = 0.5F;
		} else if (f2 > 2.0F) {
			f2 = 2.0F;
		}

		this.pitch = f2;
	}

	public float getPitch() {
		return this.pitch;
	}

	public boolean reverseByteOrderRequired() {
		return this.reverseByteOrder;
	}

	public void changeSource(
		boolean bl, boolean bl2, boolean bl3, String string, FilenameURL filenameURL, SoundBuffer soundBuffer, float f, float g, float h, int i, float j, boolean bl4
	) {
		this.priority = (boolean)bl;
		this.toStream = (boolean)bl2;
		this.toLoop = (boolean)bl3;
		this.sourcename = string;
		this.filenameURL = filenameURL;
		this.soundBuffer = soundBuffer;
		this.position.x = f;
		this.position.y = g;
		this.position.z = h;
		this.attModel = i;
		this.distOrRoll = j;
		this.temporary = (boolean)bl4;
	}

	public int feedRawAudioData(Channel channel, byte[] bs) {
		if (!this.active(false, false)) {
			this.toPlay = true;
			return -1;
		}

		if (this.channel != channel) {
			this.channel = channel;
			this.channel.close();
			this.channel.setAudioFormat(this.rawDataFormat);
			this.positionChanged();
		}

		this.stopped(true, false);
		this.paused(true, false);
		return this.channel.feedRawAudioData(bs);
	}

	public void play(Channel channel) {
		if (!this.active(false, false)) {
			if (this.toLoop) {
				this.toPlay = true;
			}
		} else {
			if (this.channel != channel) {
				this.channel = channel;
				this.channel.close();
			}

			this.stopped(true, false);
			this.paused(true, false);
		}
	}

	public boolean stream() {
		if (this.channel == null) {
			return false;
		}

		if (this.preLoad) {
			if (!this.rawDataStream) {
				return this.preLoad();
			}

			this.preLoad = false;
		}

		if (this.rawDataStream) {
			if (this.stopped() || this.paused()) {
				return true;
			}

			if (this.channel.buffersProcessed() > 0) {
				this.channel.processBuffer();
			}
		} else {
			if (this.codec == null) {
				return false;
			}

			if (this.stopped()) {
				return false;
			}

			if (this.paused()) {
				return true;
			}

			int i = this.channel.buffersProcessed();
			Object object = null;

			for (int j = 0; j < i; j++) {
				object = this.codec.read();
				if (object != null) {
					if (((SoundBuffer)object).audioData != null) {
						this.channel.queueBuffer(((SoundBuffer)object).audioData);
					}

					((SoundBuffer)object).cleanup();
					object = null;
				}

				if (this.codec.endOfStream()) {
					return false;
				}
			}
		}

		return true;
	}

	public boolean preLoad() {
		if (this.channel == null) {
			return false;
		}

		if (this.codec == null) {
			return false;
		}

		URL uRL = this.filenameURL.getURL();
		this.codec.initialize(uRL);
		Object object = null;

		for (int i = 0; i < SoundSystemConfig.getNumberStreamingBuffers(); i++) {
			object = this.codec.read();
			if (object != null) {
				if (this.soundBuffer.audioData != null) {
					this.channel.queueBuffer(this.soundBuffer.audioData);
				}

				((SoundBuffer)object).cleanup();
				object = null;
			}
		}

		return true;
	}

	public void pause() {
		this.toPlay = false;
		this.paused(true, true);
		if (this.channel != null) {
			this.channel.pause();
		} else {
			this.errorMessage("Channel null in method 'pause'");
		}
	}

	public void stop() {
		this.toPlay = false;
		this.stopped(true, true);
		this.paused(true, false);
		if (this.channel != null) {
			this.channel.stop();
		} else {
			this.errorMessage("Channel null in method 'stop'");
		}
	}

	public void rewind() {
		if (this.paused(false, false)) {
			this.stop();
		}

		if (this.channel != null) {
			int i = this.playing();
			this.channel.rewind();
			if (this.toStream && i != 0) {
				this.stop();
				this.play(this.channel);
			}
		} else {
			this.errorMessage("Channel null in method 'rewind'");
		}
	}

	public void flush() {
		if (this.channel != null) {
			this.channel.flush();
		} else {
			this.errorMessage("Channel null in method 'flush'");
		}
	}

	public void cull() {
		if (this.active(false, false)) {
			if (this.playing() && this.toLoop) {
				this.toPlay = true;
			}

			if (this.rawDataStream) {
				this.toPlay = true;
			}

			this.active(true, false);
			if (this.channel != null) {
				this.channel.close();
			}

			this.channel = null;
		}
	}

	public void activate() {
		this.active(true, true);
	}

	public boolean active() {
		return this.active(false, false);
	}

	public boolean playing() {
		if (this.channel == null || this.channel.attachedSource != this) {
			return false;
		} else {
			return !this.paused() && !this.stopped() ? this.channel.playing() : false;
		}
	}

	public boolean stopped() {
		return this.stopped(false, false);
	}

	public boolean paused() {
		return this.paused(false, false);
	}

	private synchronized boolean active(boolean bl, boolean bl2) {
		if (bl) {
			this.active = (boolean)bl2;
		}

		return this.active;
	}

	private synchronized boolean stopped(boolean bl, boolean bl2) {
		if (bl) {
			this.stopped = (boolean)bl2;
		}

		return this.stopped;
	}

	private synchronized boolean paused(boolean bl, boolean bl2) {
		if (bl) {
			this.paused = (boolean)bl2;
		}

		return this.paused;
	}

	public String getClassName() {
		String string = SoundSystemConfig.getLibraryTitle(this.libraryType);
		return string.equals("No Sound") ? "Source" : "Source" + string;
	}

	protected void message(String string) {
		this.logger.message(string, 0);
	}

	protected void importantMessage(String string) {
		this.logger.importantMessage(string, 0);
	}

	protected boolean errorCheck(boolean bl, String string) {
		return this.logger.errorCheck((boolean)bl, this.getClassName(), string, 0);
	}

	protected void errorMessage(String string) {
		this.logger.errorMessage(this.getClassName(), string, 0);
	}

	protected void printStackTrace(Exception exception) {
		this.logger.printStackTrace(exception, 1);
	}
}
