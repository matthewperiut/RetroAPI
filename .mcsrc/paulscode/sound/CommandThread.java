package paulscode.sound;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class CommandThread extends SimpleThread {
	protected SoundSystemLogger logger;
	private SoundSystem soundSystem;
	protected String className = "CommandThread";

	public CommandThread(SoundSystem soundSystem) {
		this.logger = SoundSystemConfig.getLogger();
		this.soundSystem = soundSystem;
	}

	@Override
	protected void cleanup() {
		this.kill();
		this.logger = null;
		this.soundSystem = null;
		super.cleanup();
	}

	@Override
	public void run() {
		long l = System.currentTimeMillis();
		if (this.soundSystem == null) {
			this.errorMessage("SoundSystem was null in method run().", 0);
			this.cleanup();
		} else {
			this.snooze(3600000L);

			while (!this.dying()) {
				this.soundSystem.ManageSources();
				this.soundSystem.CommandQueue(null);
				long m = System.currentTimeMillis();
				if (!this.dying() && m - l > 10000L) {
					l = m;
					this.soundSystem.removeTemporarySources();
				}

				if (!this.dying()) {
					this.snooze(3600000L);
				}
			}

			this.cleanup();
		}
	}

	protected void message(String string, int i) {
		this.logger.message(string, i);
	}

	protected void importantMessage(String string, int i) {
		this.logger.importantMessage(string, i);
	}

	protected boolean errorCheck(boolean bl, String string) {
		return this.logger.errorCheck((boolean)bl, this.className, string, 0);
	}

	protected void errorMessage(String string, int i) {
		this.logger.errorMessage(this.className, string, i);
	}
}
