package paulscode.sound;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Library {
	private SoundSystemLogger logger;
	protected ListenerData listener;
	protected HashMap bufferMap = null;
	protected HashMap sourceMap;
	private MidiChannel midiChannel;
	protected List streamingChannels;
	protected List normalChannels;
	private String[] streamingChannelSourceNames;
	private String[] normalChannelSourceNames;
	private int nextStreamingChannel = 0;
	private int nextNormalChannel = 0;
	protected StreamThread streamThread;

	public Library() {
		this.logger = SoundSystemConfig.getLogger();
		this.bufferMap = new HashMap();
		this.sourceMap = new HashMap();
		this.listener = new ListenerData(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F, 0.0F);
		this.streamingChannels = new LinkedList();
		this.normalChannels = new LinkedList();
		this.streamingChannelSourceNames = new String[SoundSystemConfig.getNumberStreamingChannels()];
		this.normalChannelSourceNames = new String[SoundSystemConfig.getNumberNormalChannels()];
		this.streamThread = new StreamThread();
		this.streamThread.start();
	}

	public void cleanup() {
		this.streamThread.kill();
		this.streamThread.interrupt();

		for (int i = 0; i < 50 && this.streamThread.alive(); i++) {
			try {
				Thread.sleep(100L);
			} catch (Exception var6) {
			}
		}

		if (this.streamThread.alive()) {
			this.errorMessage("Stream thread did not die!");
			this.message("Ignoring errors... continuing clean-up.");
		}

		if (this.midiChannel != null) {
			this.midiChannel.cleanup();
			this.midiChannel = null;
		}

		Object object2 = null;
		if (this.streamingChannels != null) {
			while (!this.streamingChannels.isEmpty()) {
				object2 = (Channel)this.streamingChannels.remove(0);
				((Channel)object2).close();
				((Channel)object2).cleanup();
				object2 = null;
			}

			this.streamingChannels.clear();
			this.streamingChannels = null;
		}

		if (this.normalChannels != null) {
			while (!this.normalChannels.isEmpty()) {
				object2 = (Channel)this.normalChannels.remove(0);
				((Channel)object2).close();
				((Channel)object2).cleanup();
				object2 = null;
			}

			this.normalChannels.clear();
			this.normalChannels = null;
		}

		for (String string : this.sourceMap.keySet()) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.cleanup();
			}
		}

		this.sourceMap.clear();
		this.sourceMap = null;
		this.listener = null;
		this.streamThread = null;
	}

	public void init() {
		Object object = null;

		for (int i = 0; i < SoundSystemConfig.getNumberStreamingChannels(); i++) {
			object = this.createChannel(1);
			if (object == null) {
				break;
			}

			this.streamingChannels.add(object);
		}

		for (int var5 = 0; var5 < SoundSystemConfig.getNumberNormalChannels(); var5++) {
			object = this.createChannel(0);
			if (object == null) {
				break;
			}

			this.normalChannels.add(object);
		}
	}

	public static boolean libraryCompatible() {
		return true;
	}

	protected Channel createChannel(int i) {
		return null;
	}

	public boolean loadSound(FilenameURL filenameURL) {
		return true;
	}

	public void unloadSound(String string) {
		this.bufferMap.remove(string);
	}

	public void rawDataStream(AudioFormat audioFormat, boolean bl, String string, float f, float g, float h, int i, float j) {
		this.sourceMap.put(string, new Source(audioFormat, (boolean)bl, string, f, g, h, i, j));
	}

	public void newSource(boolean bl, boolean bl2, boolean bl3, String string, FilenameURL filenameURL, float f, float g, float h, int i, float j) {
		this.sourceMap.put(string, new Source((boolean)bl, (boolean)bl2, (boolean)bl3, string, filenameURL, null, f, g, h, i, j, false));
	}

	public void quickPlay(boolean bl, boolean bl2, boolean bl3, String string, FilenameURL filenameURL, float f, float g, float h, int i, float j, boolean bl4) {
		this.sourceMap.put(string, new Source((boolean)bl, (boolean)bl2, (boolean)bl3, string, filenameURL, null, f, g, h, i, j, (boolean)bl4));
	}

	public void setTemporary(String string, boolean bl) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.setTemporary((boolean)bl);
		}
	}

	public void setPosition(String string, float f, float g, float h) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.setPosition(f, g, h);
		}
	}

	public void setPriority(String string, boolean bl) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.setPriority((boolean)bl);
		}
	}

	public void setLooping(String string, boolean bl) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.setLooping((boolean)bl);
		}
	}

	public void setAttenuation(String string, int i) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.setAttenuation(i);
		}
	}

	public void setDistOrRoll(String string, float f) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.setDistOrRoll(f);
		}
	}

	public int feedRawAudioData(String string, byte[] bs) {
		if (string == null || string.equals("")) {
			this.errorMessage("Sourcename not specified in method 'feedRawAudioData'");
			return -1;
		}

		if (this.midiSourcename(string)) {
			this.errorMessage("Raw audio data can not be fed to the MIDI channel.");
			return -1;
		}

		Source source = (Source)this.sourceMap.get(string);
		if (source == null) {
			this.errorMessage("Source '" + string + "' not found in " + "method 'feedRawAudioData'");
		}

		return this.feedRawAudioData(source, bs);
	}

	public int feedRawAudioData(Source source, byte[] bs) {
		if (source == null) {
			this.errorMessage("Source parameter null in method 'feedRawAudioData'");
			return -1;
		}

		if (!source.toStream) {
			this.errorMessage("Only a streaming source may be specified in method 'feedRawAudioData'");
			return -1;
		}

		if (!source.rawDataStream) {
			this.errorMessage("Streaming source already associated with a file or URL in method'feedRawAudioData'");
			return -1;
		}

		if (source.playing() && source.channel != null) {
			return source.feedRawAudioData(source.channel, bs);
		}

		Channel channel4;
		if (source.channel != null && source.channel.attachedSource == source) {
			channel4 = source.channel;
		} else {
			channel4 = this.getNextChannel(source);
		}

		int i = source.feedRawAudioData(channel4, bs);
		channel4.attachedSource = source;
		this.streamThread.watch(source);
		this.streamThread.interrupt();
		return i;
	}

	public void play(String string) {
		if (string != null && !string.equals("")) {
			if (this.midiSourcename(string)) {
				this.midiChannel.play();
			} else {
				Source source = (Source)this.sourceMap.get(string);
				if (source == null) {
					this.errorMessage("Source '" + string + "' not found in " + "method 'play'");
				}

				this.play(source);
			}
		} else {
			this.errorMessage("Sourcename not specified in method 'play'");
		}
	}

	public void play(Source source) {
		if (source != null) {
			if (!source.rawDataStream) {
				if (source.active()) {
					if (!source.playing()) {
						Channel channel = this.getNextChannel(source);
						if (source != null && channel != null) {
							if (source.channel != null && source.channel.attachedSource != source) {
								source.channel = null;
							}

							channel.attachedSource = source;
							source.play(channel);
							if (source.toStream) {
								this.streamThread.watch(source);
								this.streamThread.interrupt();
							}
						}
					}
				}
			}
		}
	}

	public void stop(String string) {
		if (string != null && !string.equals("")) {
			if (this.midiSourcename(string)) {
				this.midiChannel.stop();
			} else {
				Source source = (Source)this.sourceMap.get(string);
				if (source != null) {
					source.stop();
				}
			}
		} else {
			this.errorMessage("Sourcename not specified in method 'stop'");
		}
	}

	public void pause(String string) {
		if (string != null && !string.equals("")) {
			if (this.midiSourcename(string)) {
				this.midiChannel.pause();
			} else {
				Source source = (Source)this.sourceMap.get(string);
				if (source != null) {
					source.pause();
				}
			}
		} else {
			this.errorMessage("Sourcename not specified in method 'stop'");
		}
	}

	public void rewind(String string) {
		if (this.midiSourcename(string)) {
			this.midiChannel.rewind();
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.rewind();
			}
		}
	}

	public void flush(String string) {
		if (this.midiSourcename(string)) {
			this.errorMessage("You can not flush the MIDI channel");
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.flush();
			}
		}
	}

	public void cull(String string) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.cull();
		}
	}

	public void activate(String string) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.activate();
			if (source.toPlay) {
				this.play(source);
			}
		}
	}

	public void setMasterVolume(float f) {
		SoundSystemConfig.setMasterGain(f);
		if (this.midiChannel != null) {
			this.midiChannel.resetGain();
		}
	}

	public void setVolume(String string, float f) {
		if (this.midiSourcename(string)) {
			this.midiChannel.setVolume(f);
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				float f4 = f;
				if (f4 < 0.0F) {
					f4 = 0.0F;
				} else if (f4 > 1.0F) {
					f4 = 1.0F;
				}

				source.sourceVolume = f4;
				source.positionChanged();
			}
		}
	}

	public float getVolume(String string) {
		if (this.midiSourcename(string)) {
			return this.midiChannel.getVolume();
		}

		Source source = (Source)this.sourceMap.get(string);
		return source != null ? source.sourceVolume : 0.0F;
	}

	public void setPitch(String string, float f) {
		if (!this.midiSourcename(string)) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				float f4 = f;
				if (f4 < 0.5F) {
					f4 = 0.5F;
				} else if (f4 > 2.0F) {
					f4 = 2.0F;
				}

				source.setPitch(f4);
				source.positionChanged();
			}
		}
	}

	public float getPitch(String string) {
		if (!this.midiSourcename(string)) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				return source.getPitch();
			}
		}

		return 1.0F;
	}

	public void moveListener(float f, float g, float h) {
		this.setListenerPosition(this.listener.position.x + f, this.listener.position.y + g, this.listener.position.z + h);
	}

	public void setListenerPosition(float f, float g, float h) {
		this.listener.setPosition(f, g, h);

		for (String string : this.sourceMap.keySet()) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.positionChanged();
			}
		}
	}

	public void turnListener(float f) {
		this.setListenerAngle(this.listener.angle + f);
	}

	public void setListenerAngle(float f) {
		this.listener.setAngle(f);

		for (String string : this.sourceMap.keySet()) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.positionChanged();
			}
		}
	}

	public void setListenerOrientation(float f, float g, float h, float i, float j, float k) {
		this.listener.setOrientation(f, g, h, i, j, k);

		for (String string : this.sourceMap.keySet()) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.positionChanged();
			}
		}
	}

	public void setListenerData(ListenerData listenerData) {
		this.listener.setData(listenerData);
	}

	public void copySources(HashMap hashMap) {
		if (hashMap != null) {
			Set set = hashMap.keySet();
			Iterator iterator = set.iterator();
			this.sourceMap.clear();

			while (iterator.hasNext()) {
				String string = (String)iterator.next();
				Source source = (Source)hashMap.get(string);
				if (source != null) {
					this.loadSound(source.filenameURL);
					this.sourceMap.put(string, new Source(source, null));
				}
			}
		}
	}

	public void removeSource(String string) {
		Source source = (Source)this.sourceMap.get(string);
		if (source != null) {
			source.cleanup();
		}

		this.sourceMap.remove(string);
	}

	public void removeTemporarySources() {
		Set set = this.sourceMap.keySet();
		Iterator iterator = set.iterator();

		while (iterator.hasNext()) {
			String string = (String)iterator.next();
			Source source = (Source)this.sourceMap.get(string);
			if (source != null && source.temporary && !source.playing()) {
				source.cleanup();
				iterator.remove();
			}
		}
	}

	private Channel getNextChannel(Source source) {
		if (source == null) {
			return null;
		}

		String string2 = source.sourcename;
		if (string2 == null) {
			return null;
		}

		int k;
		List list7;
		String[] strings10;
		if (source.toStream) {
			k = this.nextStreamingChannel;
			list7 = this.streamingChannels;
			strings10 = this.streamingChannelSourceNames;
		} else {
			k = this.nextNormalChannel;
			list7 = this.normalChannels;
			strings10 = this.normalChannelSourceNames;
		}

		int j = list7.size();

		for (int i = 0; i < j; i++) {
			if (string2.equals(strings10[i])) {
				return (Channel)list7.get(i);
			}
		}

		int m = k;

		for (int var11 = 0; var11 < j; var11++) {
			String string11 = strings10[m];
			Source source15;
			if (string11 == null) {
				source15 = null;
			} else {
				source15 = (Source)this.sourceMap.get(string11);
			}

			if (source15 == null || !source15.playing()) {
				if (source.toStream) {
					this.nextStreamingChannel = m + 1;
					if (this.nextStreamingChannel >= j) {
						this.nextStreamingChannel = 0;
					}
				} else {
					this.nextNormalChannel = m + 1;
					if (this.nextNormalChannel >= j) {
						this.nextNormalChannel = 0;
					}
				}

				strings10[m] = string2;
				return (Channel)list7.get(m);
			}

			if (++m >= j) {
				m = 0;
			}
		}

		m = k;

		for (int var12 = 0; var12 < j; var12++) {
			String string12 = strings10[m];
			Source source17;
			if (string12 == null) {
				source17 = null;
			} else {
				source17 = (Source)this.sourceMap.get(string12);
			}

			if (source17 == null || !source17.playing() || !source17.priority) {
				if (source.toStream) {
					this.nextStreamingChannel = m + 1;
					if (this.nextStreamingChannel >= j) {
						this.nextStreamingChannel = 0;
					}
				} else {
					this.nextNormalChannel = m + 1;
					if (this.nextNormalChannel >= j) {
						this.nextNormalChannel = 0;
					}
				}

				strings10[m] = string2;
				return (Channel)list7.get(m);
			}

			if (++m >= j) {
				m = 0;
			}
		}

		return null;
	}

	public void replaySources() {
		for (String string : this.sourceMap.keySet()) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null && source.toPlay && !source.playing()) {
				this.play(string);
				source.toPlay = false;
			}
		}
	}

	public void queueSound(String string, FilenameURL filenameURL) {
		if (this.midiSourcename(string)) {
			this.midiChannel.queueSound(filenameURL);
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.queueSound(filenameURL);
			}
		}
	}

	public void dequeueSound(String string, String string2) {
		if (this.midiSourcename(string)) {
			this.midiChannel.dequeueSound(string2);
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.dequeueSound(string2);
			}
		}
	}

	public void fadeOut(String string, FilenameURL filenameURL, long l) {
		if (this.midiSourcename(string)) {
			this.midiChannel.fadeOut(filenameURL, l);
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.fadeOut(filenameURL, l);
			}
		}
	}

	public void fadeOutIn(String string, FilenameURL filenameURL, long l, long m) {
		if (this.midiSourcename(string)) {
			this.midiChannel.fadeOutIn(filenameURL, l, m);
		} else {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.fadeOutIn(filenameURL, l, m);
			}
		}
	}

	public void checkFadeVolumes() {
		if (this.midiChannel != null) {
			this.midiChannel.resetGain();
		}

		for (int i = 0; i < this.streamingChannels.size(); i++) {
			Channel channel = (Channel)this.streamingChannels.get(i);
			if (channel != null) {
				Source source = channel.attachedSource;
				if (source != null) {
					source.checkFadeOut();
				}
			}
		}

		Object object2 = null;
		Object object4 = null;
	}

	public void loadMidi(boolean bl, String string, FilenameURL filenameURL) {
		if (filenameURL == null) {
			this.errorMessage("Filename/URL not specified in method 'loadMidi'.");
		} else if (!filenameURL.getFilename().matches(".*[mM][iI][dD][iI]?$")) {
			this.errorMessage("Filename/identifier doesn't end in '.mid' or'.midi' in method loadMidi.");
		} else {
			if (this.midiChannel == null) {
				this.midiChannel = new MidiChannel((boolean)bl, string, filenameURL);
			} else {
				this.midiChannel.switchSource((boolean)bl, string, filenameURL);
			}
		}
	}

	public void unloadMidi() {
		if (this.midiChannel != null) {
			this.midiChannel.cleanup();
		}

		this.midiChannel = null;
	}

	public boolean midiSourcename(String string) {
		if (this.midiChannel == null || string == null) {
			return false;
		} else {
			return this.midiChannel.getSourcename() == null || string.equals("") ? false : string.equals(this.midiChannel.getSourcename());
		}
	}

	public Source getSource(String string) {
		return (Source)this.sourceMap.get(string);
	}

	public MidiChannel getMidiChannel() {
		return this.midiChannel;
	}

	public void setMidiChannel(MidiChannel midiChannel) {
		if (this.midiChannel != null && this.midiChannel != midiChannel) {
			this.midiChannel.cleanup();
		}

		this.midiChannel = midiChannel;
	}

	public void listenerMoved() {
		for (String string : this.sourceMap.keySet()) {
			Source source = (Source)this.sourceMap.get(string);
			if (source != null) {
				source.listenerMoved();
			}
		}
	}

	public HashMap getSources() {
		return this.sourceMap;
	}

	public ListenerData getListenerData() {
		return this.listener;
	}

	public static String getTitle() {
		return "No Sound";
	}

	public static String getDescription() {
		return "Silent Mode";
	}

	public String getClassName() {
		return "Library";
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
