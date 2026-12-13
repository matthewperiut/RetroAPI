package paulscode.sound;

import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class StreamThread extends SimpleThread {
	private SoundSystemLogger logger;
	private List streamingSources;
	private final Object listLock = new Object();

	public StreamThread() {
		this.logger = SoundSystemConfig.getLogger();
		this.streamingSources = new LinkedList();
	}

	@Override
	protected void cleanup() {
		this.kill();
		super.cleanup();
	}

	@Override
	public void run() {
		try {
			this.snooze(3600000L);

			while (!this.dying()) {
				while (!this.dying() && !this.streamingSources.isEmpty()) {
					synchronized (this.listLock) {
						ListIterator listIterator1 = this.streamingSources.listIterator();

						while (!this.dying() && listIterator1.hasNext()) {
							Source source = (Source)listIterator1.next();
							if (source == null) {
								listIterator1.remove();
							} else if (source.stopped()) {
								if (!source.rawDataStream) {
									listIterator1.remove();
								}
							} else if (!source.active()) {
								if (source.toLoop || source.rawDataStream) {
									source.toPlay = true;
								}

								listIterator1.remove();
							} else if (!source.paused()) {
								source.checkFadeOut();
								if (!source.stream() && !source.rawDataStream && (source.channel == null || !source.channel.processBuffer())) {
									if (source.toLoop) {
										if (!source.playing()) {
											if (source.checkFadeOut()) {
												source.preLoad = true;
											} else {
												source.incrementSoundSequence();
												source.preLoad = true;
											}
										}
									} else if (!source.playing() && !source.checkFadeOut()) {
										if (source.incrementSoundSequence()) {
											source.preLoad = true;
										} else {
											listIterator1.remove();
										}
									}
								}
							}
						}
					}

					if (!this.dying() && !this.streamingSources.isEmpty()) {
						this.snooze(20L);
					}
				}

				if (!this.dying() && this.streamingSources.isEmpty()) {
					this.snooze(3600000L);
				}
			}
		} finally {
			this.cleanup();
		}
	}

	public void watch(Source source) {
		if (source != null) {
			if (!this.streamingSources.contains(source)) {
				synchronized (this.listLock) {
					ListIterator listIterator2 = this.streamingSources.listIterator();

					while (listIterator2.hasNext()) {
						Source source4 = (Source)listIterator2.next();
						if (source4 == null) {
							listIterator2.remove();
						} else if (source.channel == source4.channel) {
							source4.stop();
							listIterator2.remove();
						}
					}

					this.streamingSources.add(source);
				}
			}
		}
	}

	private void message(String string) {
		this.logger.message(string, 0);
	}

	private void importantMessage(String string) {
		this.logger.importantMessage(string, 0);
	}

	private boolean errorCheck(boolean bl, String string) {
		return this.logger.errorCheck((boolean)bl, "StreamThread", string, 0);
	}

	private void errorMessage(String string) {
		this.logger.errorMessage("StreamThread", string, 0);
	}
}
