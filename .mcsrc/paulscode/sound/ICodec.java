package paulscode.sound;

import java.net.URL;
import javax.sound.sampled.AudioFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface ICodec {
	void reverseByteOrder(boolean bl);

	boolean initialize(URL uRL);

	boolean initialized();

	SoundBuffer read();

	SoundBuffer readAll();

	boolean endOfStream();

	void cleanup();

	AudioFormat getAudioFormat();
}
