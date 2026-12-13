package paulscode.sound;

import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SoundBuffer {
	public byte[] audioData;
	public AudioFormat audioFormat;

	public SoundBuffer(byte[] bs, AudioFormat audioFormat) {
		this.audioData = bs;
		this.audioFormat = audioFormat;
	}

	public void cleanup() {
		this.audioData = null;
		this.audioFormat = null;
	}

	public void trimData(int i) {
		if (this.audioData != null && i != 0) {
			if (this.audioData.length > i) {
				byte[] bs = new byte[i];
				System.arraycopy(this.audioData, 0, bs, 0, i);
				this.audioData = bs;
			}
		} else {
			this.audioData = null;
		}
	}
}
