package paulscode.sound;

import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SoundSystem {
	private static final boolean GET = false;
	private static final boolean SET = true;
	private static final boolean XXX = false;
	protected SoundSystemLogger logger;
	protected Library soundLibrary;
	protected List commandQueue;
	private List sourcePlayList;
	protected CommandThread commandThread;
	public Random randomNumberGenerator;
	protected String className = "SoundSystem";
	private static Class currentLibrary = null;
	private static boolean initialized = false;
	private static SoundSystemException lastException = null;

	public SoundSystem() {
		this.logger = SoundSystemConfig.getLogger();
		if (this.logger == null) {
			this.logger = new SoundSystemLogger();
			SoundSystemConfig.setLogger(this.logger);
		}

		this.linkDefaultLibrariesAndCodecs();
		LinkedList linkedList = SoundSystemConfig.getLibraries();
		if (linkedList != null) {
			for (Class class : linkedList) {
				try {
					this.init(class);
					return;
				} catch (SoundSystemException soundSystemException5) {
					this.logger.printExceptionMessage(soundSystemException5, 1);
				}
			}
		}

		try {
			this.init(Library.class);
		} catch (SoundSystemException soundSystemException3) {
			this.logger.printExceptionMessage(soundSystemException3, 1);
		}
	}

	public SoundSystem(Class class_) {
		this.logger = SoundSystemConfig.getLogger();
		if (this.logger == null) {
			this.logger = new SoundSystemLogger();
			SoundSystemConfig.setLogger(this.logger);
		}

		this.linkDefaultLibrariesAndCodecs();
		this.init(class_);
	}

	protected void linkDefaultLibrariesAndCodecs() {
	}

	protected void init(Class class_) {
		this.message("", 0);
		this.message("Starting up " + this.className + "...", 0);
		this.randomNumberGenerator = new Random();
		this.commandQueue = new LinkedList();
		this.sourcePlayList = new LinkedList();
		this.commandThread = new CommandThread(this);
		this.commandThread.start();
		snooze(200L);
		this.newLibrary(class_);
		this.message("", 0);
	}

	public void cleanup() {
		int i = 0;
		this.message("", 0);
		this.message(this.className + " shutting down...", 0);

		try {
			this.commandThread.kill();
			this.commandThread.interrupt();
		} catch (Exception exception2) {
			i = 1;
		}

		if (i == 0) {
			for (int j = 0; j < 50 && this.commandThread.alive(); j++) {
				snooze(100L);
			}
		}

		if (i != 0 || this.commandThread.alive()) {
			this.errorMessage("Command thread did not die!", 0);
			this.message("Ignoring errors... continuing clean-up.", 0);
		}

		initialized(true, false);
		currentLibrary(true, null);

		try {
			if (this.soundLibrary != null) {
				this.soundLibrary.cleanup();
			}
		} catch (Exception exception4) {
			this.errorMessage("Problem during Library.cleanup()!", 0);
			this.message("Ignoring errors... continuing clean-up.", 0);
		}

		try {
			if (this.commandQueue != null) {
				this.commandQueue.clear();
			}
		} catch (Exception exception5) {
			this.errorMessage("Unable to clear the command queue!", 0);
			this.message("Ignoring errors... continuing clean-up.", 0);
		}

		try {
			if (this.sourcePlayList != null) {
				this.sourcePlayList.clear();
			}
		} catch (Exception exception6) {
			this.errorMessage("Unable to clear the source management list!", 0);
			this.message("Ignoring errors... continuing clean-up.", 0);
		}

		this.randomNumberGenerator = null;
		this.soundLibrary = null;
		this.commandQueue = null;
		this.sourcePlayList = null;
		this.commandThread = null;
		this.importantMessage("Author: Paul Lamb, www.paulscode.com", 1);
		this.message("", 0);
	}

	public void interruptCommandThread() {
		if (this.commandThread == null) {
			this.errorMessage("Command Thread null in method 'interruptCommandThread'", 0);
		} else {
			this.commandThread.interrupt();
		}
	}

	public void loadSound(String string) {
		this.CommandQueue(new CommandObject(2, new FilenameURL(string)));
		this.commandThread.interrupt();
	}

	public void loadSound(URL uRL, String string) {
		this.CommandQueue(new CommandObject(2, new FilenameURL(uRL, string)));
		this.commandThread.interrupt();
	}

	public void unloadSound(String string) {
		this.CommandQueue(new CommandObject(4, string));
		this.commandThread.interrupt();
	}

	public void queueSound(String string, String string2) {
		this.CommandQueue(new CommandObject(5, string, new FilenameURL(string2)));
		this.commandThread.interrupt();
	}

	public void queueSound(String string, URL uRL, String string2) {
		this.CommandQueue(new CommandObject(5, string, new FilenameURL(uRL, string2)));
		this.commandThread.interrupt();
	}

	public void dequeueSound(String string, String string2) {
		this.CommandQueue(new CommandObject(6, string, string2));
		this.commandThread.interrupt();
	}

	public void fadeOut(String string, String string2, long l) {
		Object object = null;
		if (string2 != null) {
			object = new FilenameURL(string2);
		}

		this.CommandQueue(new CommandObject(7, string, object, l));
		this.commandThread.interrupt();
	}

	public void fadeOut(String string, URL uRL, String string2, long l) {
		Object object = null;
		if (uRL != null && string2 != null) {
			object = new FilenameURL(uRL, string2);
		}

		this.CommandQueue(new CommandObject(7, string, object, l));
		this.commandThread.interrupt();
	}

	public void fadeOutIn(String string, String string2, long l, long m) {
		this.CommandQueue(new CommandObject(8, string, new FilenameURL(string2), l, m));
		this.commandThread.interrupt();
	}

	public void fadeOutIn(String string, URL uRL, String string2, long l, long m) {
		this.CommandQueue(new CommandObject(8, string, new FilenameURL(uRL, string2), l, m));
		this.commandThread.interrupt();
	}

	public void checkFadeVolumes() {
		this.CommandQueue(new CommandObject(9));
		this.commandThread.interrupt();
	}

	public void backgroundMusic(String string, String string2, boolean bl) {
		this.CommandQueue(new CommandObject(12, true, true, (boolean)bl, string, new FilenameURL(string2), 0.0F, 0.0F, 0.0F, 0, 0.0F, false));
		this.CommandQueue(new CommandObject(21, string));
		this.commandThread.interrupt();
	}

	public void backgroundMusic(String string, URL uRL, String string2, boolean bl) {
		this.CommandQueue(new CommandObject(12, true, true, (boolean)bl, string, new FilenameURL(uRL, string2), 0.0F, 0.0F, 0.0F, 0, 0.0F, false));
		this.CommandQueue(new CommandObject(21, string));
		this.commandThread.interrupt();
	}

	public void newSource(boolean bl, String string, String string2, boolean bl2, float f, float g, float h, int i, float j) {
		this.CommandQueue(new CommandObject(10, (boolean)bl, false, (boolean)bl2, string, new FilenameURL(string2), f, g, h, i, j));
		this.commandThread.interrupt();
	}

	public void newSource(boolean bl, String string, URL uRL, String string2, boolean bl2, float f, float g, float h, int i, float j) {
		this.CommandQueue(new CommandObject(10, (boolean)bl, false, (boolean)bl2, string, new FilenameURL(uRL, string2), f, g, h, i, j));
		this.commandThread.interrupt();
	}

	public void newStreamingSource(boolean bl, String string, String string2, boolean bl2, float f, float g, float h, int i, float j) {
		this.CommandQueue(new CommandObject(10, (boolean)bl, true, (boolean)bl2, string, new FilenameURL(string2), f, g, h, i, j));
		this.commandThread.interrupt();
	}

	public void newStreamingSource(boolean bl, String string, URL uRL, String string2, boolean bl2, float f, float g, float h, int i, float j) {
		this.CommandQueue(new CommandObject(10, (boolean)bl, true, (boolean)bl2, string, new FilenameURL(uRL, string2), f, g, h, i, j));
		this.commandThread.interrupt();
	}

	public void rawDataStream(AudioFormat audioFormat, boolean bl, String string, float f, float g, float h, int i, float j) {
		this.CommandQueue(new CommandObject(11, audioFormat, (boolean)bl, string, f, g, h, i, j));
		this.commandThread.interrupt();
	}

	public String quickPlay(boolean bl, String string, boolean bl2, float f, float g, float h, int i, float j) {
		String string9 = "Source_" + this.randomNumberGenerator.nextInt() + "_" + this.randomNumberGenerator.nextInt();
		this.CommandQueue(new CommandObject(12, (boolean)bl, false, (boolean)bl2, string9, new FilenameURL(string), f, g, h, i, j, true));
		this.CommandQueue(new CommandObject(21, string9));
		this.commandThread.interrupt();
		return string9;
	}

	public String quickPlay(boolean bl, URL uRL, String string, boolean bl2, float f, float g, float h, int i, float j) {
		String string10 = "Source_" + this.randomNumberGenerator.nextInt() + "_" + this.randomNumberGenerator.nextInt();
		this.CommandQueue(new CommandObject(12, (boolean)bl, false, (boolean)bl2, string10, new FilenameURL(uRL, string), f, g, h, i, j, true));
		this.CommandQueue(new CommandObject(21, string10));
		this.commandThread.interrupt();
		return string10;
	}

	public String quickStream(boolean bl, String string, boolean bl2, float f, float g, float h, int i, float j) {
		String string9 = "Source_" + this.randomNumberGenerator.nextInt() + "_" + this.randomNumberGenerator.nextInt();
		this.CommandQueue(new CommandObject(12, (boolean)bl, true, (boolean)bl2, string9, new FilenameURL(string), f, g, h, i, j, true));
		this.CommandQueue(new CommandObject(21, string9));
		this.commandThread.interrupt();
		return string9;
	}

	public String quickStream(boolean bl, URL uRL, String string, boolean bl2, float f, float g, float h, int i, float j) {
		String string10 = "Source_" + this.randomNumberGenerator.nextInt() + "_" + this.randomNumberGenerator.nextInt();
		this.CommandQueue(new CommandObject(12, (boolean)bl, true, (boolean)bl2, string10, new FilenameURL(uRL, string), f, g, h, i, j, true));
		this.CommandQueue(new CommandObject(21, string10));
		this.commandThread.interrupt();
		return string10;
	}

	public void setPosition(String string, float f, float g, float h) {
		this.CommandQueue(new CommandObject(13, string, f, g, h));
		this.commandThread.interrupt();
	}

	public void setVolume(String string, float f) {
		this.CommandQueue(new CommandObject(14, string, f));
		this.commandThread.interrupt();
	}

	public float getVolume(String string) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			return this.soundLibrary != null ? this.soundLibrary.getVolume(string) : 0.0F;
		}
	}

	public void setPitch(String string, float f) {
		this.CommandQueue(new CommandObject(15, string, f));
		this.commandThread.interrupt();
	}

	public float getPitch(String string) {
		return this.soundLibrary != null ? this.soundLibrary.getPitch(string) : 1.0F;
	}

	public void setPriority(String string, boolean bl) {
		this.CommandQueue(new CommandObject(16, string, (boolean)bl));
		this.commandThread.interrupt();
	}

	public void setLooping(String string, boolean bl) {
		this.CommandQueue(new CommandObject(17, string, (boolean)bl));
		this.commandThread.interrupt();
	}

	public void setAttenuation(String string, int i) {
		this.CommandQueue(new CommandObject(18, string, i));
		this.commandThread.interrupt();
	}

	public void setDistOrRoll(String string, float f) {
		this.CommandQueue(new CommandObject(19, string, f));
		this.commandThread.interrupt();
	}

	public void feedRawAudioData(String string, byte[] bs) {
		this.CommandQueue(new CommandObject(22, string, bs));
		this.commandThread.interrupt();
	}

	public void play(String string) {
		this.CommandQueue(new CommandObject(21, string));
		this.commandThread.interrupt();
	}

	public void pause(String string) {
		this.CommandQueue(new CommandObject(23, string));
		this.commandThread.interrupt();
	}

	public void stop(String string) {
		this.CommandQueue(new CommandObject(24, string));
		this.commandThread.interrupt();
	}

	public void rewind(String string) {
		this.CommandQueue(new CommandObject(25, string));
		this.commandThread.interrupt();
	}

	public void flush(String string) {
		this.CommandQueue(new CommandObject(26, string));
		this.commandThread.interrupt();
	}

	public void cull(String string) {
		this.CommandQueue(new CommandObject(27, string));
		this.commandThread.interrupt();
	}

	public void activate(String string) {
		this.CommandQueue(new CommandObject(28, string));
		this.commandThread.interrupt();
	}

	public void setTemporary(String string, boolean bl) {
		this.CommandQueue(new CommandObject(29, string, (boolean)bl));
		this.commandThread.interrupt();
	}

	public void removeSource(String string) {
		this.CommandQueue(new CommandObject(30, string));
		this.commandThread.interrupt();
	}

	public void moveListener(float f, float g, float h) {
		this.CommandQueue(new CommandObject(31, f, g, h));
		this.commandThread.interrupt();
	}

	public void setListenerPosition(float f, float g, float h) {
		this.CommandQueue(new CommandObject(32, f, g, h));
		this.commandThread.interrupt();
	}

	public void turnListener(float f) {
		this.CommandQueue(new CommandObject(33, f));
		this.commandThread.interrupt();
	}

	public void setListenerAngle(float f) {
		this.CommandQueue(new CommandObject(34, f));
		this.commandThread.interrupt();
	}

	public void setListenerOrientation(float f, float g, float h, float i, float j, float k) {
		this.CommandQueue(new CommandObject(35, f, g, h, i, j, k));
		this.commandThread.interrupt();
	}

	public void setMasterVolume(float f) {
		this.CommandQueue(new CommandObject(36, f));
		this.commandThread.interrupt();
	}

	public float getMasterVolume() {
		return SoundSystemConfig.getMasterGain();
	}

	public ListenerData getListenerData() {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			return this.soundLibrary.getListenerData();
		}
	}

	public boolean switchLibrary(Class class_) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			initialized(true, false);
			Object object3 = null;
			Object object5 = null;
			int i = 0;
			Object object8 = null;
			Object object10 = null;
			String string = "";
			int j = 1;
			if (this.soundLibrary != null) {
				currentLibrary(true, null);
				object3 = this.copySources(this.soundLibrary.getSources());
				object5 = this.soundLibrary.getListenerData();
				object8 = this.soundLibrary.getMidiChannel();
				if (object8 != null) {
					i = 1;
					j = ((MidiChannel)object8).getLooping();
					string = ((MidiChannel)object8).getSourcename();
					object10 = ((MidiChannel)object8).getFilenameURL();
				}

				this.soundLibrary.cleanup();
				this.soundLibrary = null;
			}

			this.message("", 0);
			this.message("Switching to " + SoundSystemConfig.getLibraryTitle(class_), 0);
			this.message("(" + SoundSystemConfig.getLibraryDescription(class_) + ")", 1);

			try {
				this.soundLibrary = (Library)class_.newInstance();
			} catch (InstantiationException instantiationException) {
				this.errorMessage("The specified library did not load properly", 1);
			} catch (IllegalAccessException illegalAccessException) {
				this.errorMessage("The specified library did not load properly", 1);
			} catch (ExceptionInInitializerError exceptionInInitializerError) {
				this.errorMessage("The specified library did not load properly", 1);
			} catch (SecurityException securityException) {
				this.errorMessage("The specified library did not load properly", 1);
			}

			if (this.errorCheck(this.soundLibrary == null, "Library null after initialization in method 'switchLibrary'", 1)) {
				SoundSystemException soundSystemException18 = new SoundSystemException(
					this.className + " did not load properly.  " + "Library was null after initialization.", 4
				);
				lastException(true, soundSystemException18);
				initialized(true, true);
				throw soundSystemException18;
			}

			try {
				this.soundLibrary.init();
			} catch (SoundSystemException soundSystemException19) {
				lastException(true, soundSystemException19);
				initialized(true, true);
				throw soundSystemException19;
			}

			this.soundLibrary.setListenerData((ListenerData)object5);
			if (i != 0) {
				if (object8 != null) {
					((MidiChannel)object8).cleanup();
				}

				object8 = new MidiChannel((boolean)j, string, (FilenameURL)object10);
				this.soundLibrary.setMidiChannel((MidiChannel)object8);
			}

			this.soundLibrary.copySources((HashMap)object3);
			this.message("", 0);
			lastException(true, null);
			initialized(true, true);
			return true;
		}
	}

	public boolean newLibrary(Class class_) {
		initialized(true, false);
		this.CommandQueue(new CommandObject(37, class_));
		this.commandThread.interrupt();

		for (int i = 0; !initialized(false, false) && i < 100; i++) {
			snooze(400L);
			this.commandThread.interrupt();
		}

		if (!initialized(false, false)) {
			SoundSystemException soundSystemException3 = new SoundSystemException(this.className + " did not load after 30 seconds.", 4);
			lastException(true, soundSystemException3);
			throw soundSystemException3;
		} else {
			SoundSystemException soundSystemException5 = lastException(false, null);
			if (soundSystemException5 != null) {
				throw soundSystemException5;
			} else {
				return true;
			}
		}
	}

	private void CommandNewLibrary(Class class_) {
		initialized(true, false);
		String string = "Initializing ";
		if (this.soundLibrary != null) {
			currentLibrary(true, null);
			string = "Switching to ";
			this.soundLibrary.cleanup();
			this.soundLibrary = null;
		}

		this.message(string + SoundSystemConfig.getLibraryTitle(class_), 0);
		this.message("(" + SoundSystemConfig.getLibraryDescription(class_) + ")", 1);

		try {
			this.soundLibrary = (Library)class_.newInstance();
		} catch (InstantiationException instantiationException) {
			this.errorMessage("The specified library did not load properly", 1);
		} catch (IllegalAccessException illegalAccessException) {
			this.errorMessage("The specified library did not load properly", 1);
		} catch (ExceptionInInitializerError exceptionInInitializerError) {
			this.errorMessage("The specified library did not load properly", 1);
		} catch (SecurityException securityException) {
			this.errorMessage("The specified library did not load properly", 1);
		}

		if (this.errorCheck(this.soundLibrary == null, "Library null after initialization in method 'newLibrary'", 1)) {
			lastException(true, new SoundSystemException(this.className + " did not load properly.  " + "Library was null after initialization.", 4));
			this.importantMessage("Switching to silent mode", 1);

			try {
				this.soundLibrary = new Library();
			} catch (SoundSystemException soundSystemException7) {
				lastException(true, new SoundSystemException("Silent mode did not load properly.  Library was null after initialization.", 4));
				initialized(true, true);
				return;
			}
		}

		try {
			this.soundLibrary.init();
		} catch (SoundSystemException soundSystemException8) {
			lastException(true, soundSystemException8);
			initialized(true, true);
			return;
		}

		lastException(true, null);
		initialized(true, true);
	}

	private void CommandInitialize() {
		try {
			if (this.errorCheck(this.soundLibrary == null, "Library null after initialization in method 'CommandInitialize'", 1)) {
				SoundSystemException soundSystemException1 = new SoundSystemException(
					this.className + " did not load properly.  " + "Library was null after initialization.", 4
				);
				lastException(true, soundSystemException1);
				throw soundSystemException1;
			}

			this.soundLibrary.init();
		} catch (SoundSystemException soundSystemException2) {
			lastException(true, soundSystemException2);
			initialized(true, true);
		}
	}

	private void CommandLoadSound(FilenameURL filenameURL) {
		if (this.soundLibrary != null) {
			this.soundLibrary.loadSound(filenameURL);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandLoadSound'", 0);
		}
	}

	private void CommandUnloadSound(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.unloadSound(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandLoadSound'", 0);
		}
	}

	private void CommandQueueSound(String string, FilenameURL filenameURL) {
		if (this.soundLibrary != null) {
			this.soundLibrary.queueSound(string, filenameURL);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandQueueSound'", 0);
		}
	}

	private void CommandDequeueSound(String string, String string2) {
		if (this.soundLibrary != null) {
			this.soundLibrary.dequeueSound(string, string2);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandDequeueSound'", 0);
		}
	}

	private void CommandFadeOut(String string, FilenameURL filenameURL, long l) {
		if (this.soundLibrary != null) {
			this.soundLibrary.fadeOut(string, filenameURL, l);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandFadeOut'", 0);
		}
	}

	private void CommandFadeOutIn(String string, FilenameURL filenameURL, long l, long m) {
		if (this.soundLibrary != null) {
			this.soundLibrary.fadeOutIn(string, filenameURL, l, m);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandFadeOutIn'", 0);
		}
	}

	private void CommandCheckFadeVolumes() {
		if (this.soundLibrary != null) {
			this.soundLibrary.checkFadeVolumes();
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandCheckFadeVolumes'", 0);
		}
	}

	private void CommandNewSource(boolean bl, boolean bl2, boolean bl3, String string, FilenameURL filenameURL, float f, float g, float h, int i, float j) {
		if (this.soundLibrary != null) {
			if (filenameURL.getFilename().matches(".*[mM][iI][dD][iI]?$") && !SoundSystemConfig.midiCodec()) {
				this.soundLibrary.loadMidi((boolean)bl3, string, filenameURL);
			} else {
				this.soundLibrary.newSource((boolean)bl, (boolean)bl2, (boolean)bl3, string, filenameURL, f, g, h, i, j);
			}
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandNewSource'", 0);
		}
	}

	private void CommandRawDataStream(AudioFormat audioFormat, boolean bl, String string, float f, float g, float h, int i, float j) {
		if (this.soundLibrary != null) {
			this.soundLibrary.rawDataStream(audioFormat, (boolean)bl, string, f, g, h, i, j);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandRawDataStream'", 0);
		}
	}

	private void CommandQuickPlay(
		boolean bl, boolean bl2, boolean bl3, String string, FilenameURL filenameURL, float f, float g, float h, int i, float j, boolean bl4
	) {
		if (this.soundLibrary != null) {
			if (filenameURL.getFilename().matches(".*[mM][iI][dD][iI]?$") && !SoundSystemConfig.midiCodec()) {
				this.soundLibrary.loadMidi((boolean)bl3, string, filenameURL);
			} else {
				this.soundLibrary.quickPlay((boolean)bl, (boolean)bl2, (boolean)bl3, string, filenameURL, f, g, h, i, j, (boolean)bl4);
			}
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandQuickPlay'", 0);
		}
	}

	private void CommandSetPosition(String string, float f, float g, float h) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setPosition(string, f, g, h);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandMoveSource'", 0);
		}
	}

	private void CommandSetVolume(String string, float f) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setVolume(string, f);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetVolume'", 0);
		}
	}

	private void CommandSetPitch(String string, float f) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setPitch(string, f);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetPitch'", 0);
		}
	}

	private void CommandSetPriority(String string, boolean bl) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setPriority(string, (boolean)bl);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetPriority'", 0);
		}
	}

	private void CommandSetLooping(String string, boolean bl) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setLooping(string, (boolean)bl);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetLooping'", 0);
		}
	}

	private void CommandSetAttenuation(String string, int i) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setAttenuation(string, i);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetAttenuation'", 0);
		}
	}

	private void CommandSetDistOrRoll(String string, float f) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setDistOrRoll(string, f);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetDistOrRoll'", 0);
		}
	}

	private void CommandPlay(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.play(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandPlay'", 0);
		}
	}

	private void CommandFeedRawAudioData(String string, byte[] bs) {
		if (this.soundLibrary != null) {
			this.soundLibrary.feedRawAudioData(string, bs);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandFeedRawAudioData'", 0);
		}
	}

	private void CommandPause(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.pause(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandPause'", 0);
		}
	}

	private void CommandStop(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.stop(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandStop'", 0);
		}
	}

	private void CommandRewind(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.rewind(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandRewind'", 0);
		}
	}

	private void CommandFlush(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.flush(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandFlush'", 0);
		}
	}

	private void CommandSetTemporary(String string, boolean bl) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setTemporary(string, (boolean)bl);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetActive'", 0);
		}
	}

	private void CommandRemoveSource(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.removeSource(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandRemoveSource'", 0);
		}
	}

	private void CommandMoveListener(float f, float g, float h) {
		if (this.soundLibrary != null) {
			this.soundLibrary.moveListener(f, g, h);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandMoveListener'", 0);
		}
	}

	private void CommandSetListenerPosition(float f, float g, float h) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setListenerPosition(f, g, h);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetListenerPosition'", 0);
		}
	}

	private void CommandTurnListener(float f) {
		if (this.soundLibrary != null) {
			this.soundLibrary.turnListener(f);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandTurnListener'", 0);
		}
	}

	private void CommandSetListenerAngle(float f) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setListenerAngle(f);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetListenerAngle'", 0);
		}
	}

	private void CommandSetListenerOrientation(float f, float g, float h, float i, float j, float k) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setListenerOrientation(f, g, h, i, j, k);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetListenerOrientation'", 0);
		}
	}

	private void CommandCull(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.cull(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandCull'", 0);
		}
	}

	private void CommandActivate(String string) {
		if (this.soundLibrary != null) {
			this.soundLibrary.activate(string);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandActivate'", 0);
		}
	}

	private void CommandSetMasterVolume(float f) {
		if (this.soundLibrary != null) {
			this.soundLibrary.setMasterVolume(f);
		} else {
			this.errorMessage("Variable 'soundLibrary' null in method 'CommandSetMasterVolume'", 0);
		}
	}

	protected void ManageSources() {
	}

	public boolean CommandQueue(CommandObject commandObject) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (commandObject != null) {
				if (this.commandQueue == null) {
					return false;
				}

				this.commandQueue.add(commandObject);
				return true;
			} else {
				int i = 0;

				while (this.commandQueue != null && this.commandQueue.size() > 0) {
					CommandObject commandObject4 = (CommandObject)this.commandQueue.remove(0);
					if (commandObject4 != null) {
						switch (commandObject4.Command) {
							case 1:
								this.CommandInitialize();
								break;
							case 2:
								this.CommandLoadSound((FilenameURL)commandObject4.objectArgs[0]);
							case 3:
							case 20:
							default:
								break;
							case 4:
								this.CommandUnloadSound(commandObject4.stringArgs[0]);
								break;
							case 5:
								this.CommandQueueSound(commandObject4.stringArgs[0], (FilenameURL)commandObject4.objectArgs[0]);
								break;
							case 6:
								this.CommandDequeueSound(commandObject4.stringArgs[0], commandObject4.stringArgs[1]);
								break;
							case 7:
								this.CommandFadeOut(commandObject4.stringArgs[0], (FilenameURL)commandObject4.objectArgs[0], commandObject4.longArgs[0]);
								break;
							case 8:
								this.CommandFadeOutIn(commandObject4.stringArgs[0], (FilenameURL)commandObject4.objectArgs[0], commandObject4.longArgs[0], commandObject4.longArgs[1]);
								break;
							case 9:
								this.CommandCheckFadeVolumes();
								break;
							case 10:
								this.CommandNewSource(
									commandObject4.boolArgs[0],
									commandObject4.boolArgs[1],
									commandObject4.boolArgs[2],
									commandObject4.stringArgs[0],
									(FilenameURL)commandObject4.objectArgs[0],
									commandObject4.floatArgs[0],
									commandObject4.floatArgs[1],
									commandObject4.floatArgs[2],
									commandObject4.intArgs[0],
									commandObject4.floatArgs[3]
								);
								break;
							case 11:
								this.CommandRawDataStream(
									(AudioFormat)commandObject4.objectArgs[0],
									commandObject4.boolArgs[0],
									commandObject4.stringArgs[0],
									commandObject4.floatArgs[0],
									commandObject4.floatArgs[1],
									commandObject4.floatArgs[2],
									commandObject4.intArgs[0],
									commandObject4.floatArgs[3]
								);
								break;
							case 12:
								this.CommandQuickPlay(
									commandObject4.boolArgs[0],
									commandObject4.boolArgs[1],
									commandObject4.boolArgs[2],
									commandObject4.stringArgs[0],
									(FilenameURL)commandObject4.objectArgs[0],
									commandObject4.floatArgs[0],
									commandObject4.floatArgs[1],
									commandObject4.floatArgs[2],
									commandObject4.intArgs[0],
									commandObject4.floatArgs[3],
									commandObject4.boolArgs[3]
								);
								break;
							case 13:
								this.CommandSetPosition(commandObject4.stringArgs[0], commandObject4.floatArgs[0], commandObject4.floatArgs[1], commandObject4.floatArgs[2]);
								break;
							case 14:
								this.CommandSetVolume(commandObject4.stringArgs[0], commandObject4.floatArgs[0]);
								break;
							case 15:
								this.CommandSetPitch(commandObject4.stringArgs[0], commandObject4.floatArgs[0]);
								break;
							case 16:
								this.CommandSetPriority(commandObject4.stringArgs[0], commandObject4.boolArgs[0]);
								break;
							case 17:
								this.CommandSetLooping(commandObject4.stringArgs[0], commandObject4.boolArgs[0]);
								break;
							case 18:
								this.CommandSetAttenuation(commandObject4.stringArgs[0], commandObject4.intArgs[0]);
								break;
							case 19:
								this.CommandSetDistOrRoll(commandObject4.stringArgs[0], commandObject4.floatArgs[0]);
								break;
							case 21:
								this.sourcePlayList.add(commandObject4);
								break;
							case 22:
								this.sourcePlayList.add(commandObject4);
								break;
							case 23:
								this.CommandPause(commandObject4.stringArgs[0]);
								break;
							case 24:
								this.CommandStop(commandObject4.stringArgs[0]);
								break;
							case 25:
								this.CommandRewind(commandObject4.stringArgs[0]);
								break;
							case 26:
								this.CommandFlush(commandObject4.stringArgs[0]);
								break;
							case 27:
								this.CommandCull(commandObject4.stringArgs[0]);
								break;
							case 28:
								i = 1;
								this.CommandActivate(commandObject4.stringArgs[0]);
								break;
							case 29:
								this.CommandSetTemporary(commandObject4.stringArgs[0], commandObject4.boolArgs[0]);
								break;
							case 30:
								this.CommandRemoveSource(commandObject4.stringArgs[0]);
								break;
							case 31:
								this.CommandMoveListener(commandObject4.floatArgs[0], commandObject4.floatArgs[1], commandObject4.floatArgs[2]);
								break;
							case 32:
								this.CommandSetListenerPosition(commandObject4.floatArgs[0], commandObject4.floatArgs[1], commandObject4.floatArgs[2]);
								break;
							case 33:
								this.CommandTurnListener(commandObject4.floatArgs[0]);
								break;
							case 34:
								this.CommandSetListenerAngle(commandObject4.floatArgs[0]);
								break;
							case 35:
								this.CommandSetListenerOrientation(
									commandObject4.floatArgs[0],
									commandObject4.floatArgs[1],
									commandObject4.floatArgs[2],
									commandObject4.floatArgs[3],
									commandObject4.floatArgs[4],
									commandObject4.floatArgs[5]
								);
								break;
							case 36:
								this.CommandSetMasterVolume(commandObject4.floatArgs[0]);
								break;
							case 37:
								this.CommandNewLibrary(commandObject4.classArgs[0]);
						}
					}
				}

				if (i != 0) {
					this.soundLibrary.replaySources();
				}

				while (this.sourcePlayList != null && this.sourcePlayList.size() > 0) {
					CommandObject commandObject5 = (CommandObject)this.sourcePlayList.remove(0);
					if (commandObject5 != null) {
						switch (commandObject5.Command) {
							case 21:
								this.CommandPlay(commandObject5.stringArgs[0]);
								break;
							case 22:
								this.CommandFeedRawAudioData(commandObject5.stringArgs[0], commandObject5.buffer);
						}
					}
				}

				return this.commandQueue != null && this.commandQueue.size() > 0;
			}
		}
	}

	public void removeTemporarySources() {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (this.soundLibrary != null) {
				this.soundLibrary.removeTemporarySources();
			}
		}
	}

	public boolean playing(String string) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (this.soundLibrary == null) {
				return false;
			}

			Source source = (Source)this.soundLibrary.getSources().get(string);
			return source == null ? false : source.playing();
		}
	}

	public boolean playing() {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (this.soundLibrary == null) {
				return false;
			}

			HashMap hashMap = this.soundLibrary.getSources();
			if (hashMap == null) {
				return false;
			}

			for (String string : hashMap.keySet()) {
				Source source = (Source)hashMap.get(string);
				if (source != null && source.playing()) {
					return true;
				}
			}

			return false;
		}
	}

	private HashMap copySources(HashMap hashMap) {
		Set set = hashMap.keySet();
		Iterator iterator = set.iterator();
		HashMap hashMap6 = new HashMap();

		while (iterator.hasNext()) {
			String string = (String)iterator.next();
			Source source = (Source)hashMap.get(string);
			if (source != null) {
				hashMap6.put(string, new Source(source, null));
			}
		}

		return hashMap6;
	}

	public static boolean libraryCompatible(Class class_) {
		SoundSystemLogger soundSystemLogger = SoundSystemConfig.getLogger();
		if (soundSystemLogger == null) {
			soundSystemLogger = new SoundSystemLogger();
			SoundSystemConfig.setLogger(soundSystemLogger);
		}

		soundSystemLogger.message("", 0);
		soundSystemLogger.message("Checking if " + SoundSystemConfig.getLibraryTitle(class_) + " is compatible...", 0);
		int i = SoundSystemConfig.libraryCompatible(class_);
		if (i != 0) {
			soundSystemLogger.message("...yes", 1);
		} else {
			soundSystemLogger.message("...no", 1);
		}

		return (boolean)i;
	}

	public static Class currentLibrary() {
		return currentLibrary(false, null);
	}

	public static boolean initialized() {
		return initialized(false, false);
	}

	public static SoundSystemException getLastException() {
		return lastException(false, null);
	}

	public static void setException(SoundSystemException soundSystemException) {
		lastException(true, soundSystemException);
	}

	private static boolean initialized(boolean bl, boolean bl2) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (bl) {
				initialized = (boolean)bl2;
			}

			return initialized;
		}
	}

	private static Class currentLibrary(boolean bl, Class class_) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (bl) {
				currentLibrary = class_;
			}

			return currentLibrary;
		}
	}

	private static SoundSystemException lastException(boolean bl, SoundSystemException soundSystemException) {
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			if (bl) {
				lastException = soundSystemException;
			}

			return lastException;
		}
	}

	protected static void snooze(long l) {
		try {
			Thread.sleep(l);
		} catch (InterruptedException var3) {
		}
	}

	protected void message(String string, int i) {
		this.logger.message(string, i);
	}

	protected void importantMessage(String string, int i) {
		this.logger.importantMessage(string, i);
	}

	protected boolean errorCheck(boolean bl, String string, int i) {
		return this.logger.errorCheck((boolean)bl, this.className, string, i);
	}

	protected void errorMessage(String string, int i) {
		this.logger.errorMessage(this.className, string, i);
	}
}
