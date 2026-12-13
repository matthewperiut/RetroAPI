package paulscode.sound;

import java.net.URL;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FilenameURL {
	private SoundSystemLogger logger;
	private String filename = null;
	private URL url = null;

	public FilenameURL(URL uRL, String string) {
		this.logger = SoundSystemConfig.getLogger();
		this.filename = string;
		this.url = uRL;
	}

	public FilenameURL(String string) {
		this.logger = SoundSystemConfig.getLogger();
		this.filename = string;
		this.url = null;
	}

	public String getFilename() {
		return this.filename;
	}

	public URL getURL() {
		if (this.url != null) {
			return this.url;
		}

		if (this.filename.matches("^[hH][tT][tT][pP]://.*")) {
			try {
				this.url = new URL(this.filename);
				return this.url;
			} catch (Exception exception) {
				this.errorMessage("Unable to access online URL in method 'getURL'");
				this.printStackTrace(exception);
				return null;
			}
		} else {
			this.url = this.getClass().getClassLoader().getResource(SoundSystemConfig.getSoundFilesPackage() + this.filename);
			return this.url;
		}
	}

	private void errorMessage(String string) {
		this.logger.errorMessage("MidiChannel", string, 0);
	}

	private void printStackTrace(Exception exception) {
		this.logger.printStackTrace(exception, 1);
	}
}
