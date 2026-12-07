package com.periut.retroapi.sound.sync;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Wire format of the four server-to-client sound packets (one OSL channel each, see
 * {@code RetroAPINetworking.SOUND_*_CHANNEL}). Plain {@code java.io} so it can be tested offline and so
 * singleplayer can run the exact same bytes through the same decoder without a network hop.
 *
 * <pre>
 * START  key:UTF soundId:UTF x,y,z:double volume:float pitch:float loop:bool fadeTicks:int
 * UPDATE key:UTF mask:byte [x,y,z:double if mask&1] [volume:float if mask&2] [pitch:float if mask&4] fadeTicks:int
 * STOP   key:UTF fadeTicks:int
 * SYNC   prefixCount:int prefix:UTF* stateCount:int (key soundId x y z volume pitch loop)*
 * </pre>
 */
public final class SoundSyncCodec {
	public static final int START = 0;
	public static final int UPDATE = 1;
	public static final int STOP = 2;
	public static final int SYNC = 3;

	public static final int MASK_POSITION = 1;
	public static final int MASK_VOLUME = 2;
	public static final int MASK_PITCH = 4;

	/** Receiver of decoded packets (the client's {@link ClientSoundSync}). */
	public interface Handler {
		void onStart(SoundState state, int fadeTicks);

		void onUpdate(String key, int mask, double x, double y, double z, float volume, float pitch, int fadeTicks);

		void onStop(String key, int fadeTicks);

		void onSync(List<String> ownedPrefixes, List<SoundState> states);
	}

	private SoundSyncCodec() {
	}

	@FunctionalInterface
	private interface Body {
		void write(DataOutputStream out) throws IOException;
	}

	private static byte[] encode(Body body) {
		try {
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			DataOutputStream out = new DataOutputStream(bytes);
			body.write(out);
			out.flush();
			return bytes.toByteArray();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void writeState(DataOutputStream out, SoundState s) throws IOException {
		out.writeUTF(s.key);
		out.writeUTF(s.soundId);
		out.writeDouble(s.x);
		out.writeDouble(s.y);
		out.writeDouble(s.z);
		out.writeFloat(s.volume);
		out.writeFloat(s.pitch);
		out.writeBoolean(s.loop);
	}

	private static SoundState readState(DataInputStream in) throws IOException {
		return new SoundState(in.readUTF(), in.readUTF(), in.readDouble(), in.readDouble(), in.readDouble(),
			in.readFloat(), in.readFloat(), in.readBoolean());
	}

	public static byte[] start(SoundState s, int fadeTicks) {
		return encode(out -> {
			writeState(out, s);
			out.writeInt(fadeTicks);
		});
	}

	public static byte[] update(String key, int mask, double x, double y, double z, float volume, float pitch, int fadeTicks) {
		return encode(out -> {
			out.writeUTF(key);
			out.writeByte(mask);
			if ((mask & MASK_POSITION) != 0) {
				out.writeDouble(x);
				out.writeDouble(y);
				out.writeDouble(z);
			}
			if ((mask & MASK_VOLUME) != 0) {
				out.writeFloat(volume);
			}
			if ((mask & MASK_PITCH) != 0) {
				out.writeFloat(pitch);
			}
			out.writeInt(fadeTicks);
		});
	}

	public static byte[] stop(String key, int fadeTicks) {
		return encode(out -> {
			out.writeUTF(key);
			out.writeInt(fadeTicks);
		});
	}

	public static byte[] sync(Collection<String> ownedPrefixes, Collection<SoundState> states) {
		return encode(out -> {
			out.writeInt(ownedPrefixes.size());
			for (String p : ownedPrefixes) {
				out.writeUTF(p);
			}
			out.writeInt(states.size());
			for (SoundState s : states) {
				writeState(out, s);
			}
		});
	}

	/** Decodes one packet of the given type and hands it to {@code handler}. */
	public static void decode(int type, byte[] data, Handler handler) {
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
			switch (type) {
				case START -> {
					SoundState s = readState(in);
					handler.onStart(s, in.readInt());
				}
				case UPDATE -> {
					String key = in.readUTF();
					int mask = in.readByte();
					double x = 0, y = 0, z = 0;
					float volume = 0, pitch = 0;
					if ((mask & MASK_POSITION) != 0) {
						x = in.readDouble();
						y = in.readDouble();
						z = in.readDouble();
					}
					if ((mask & MASK_VOLUME) != 0) {
						volume = in.readFloat();
					}
					if ((mask & MASK_PITCH) != 0) {
						pitch = in.readFloat();
					}
					handler.onUpdate(key, mask, x, y, z, volume, pitch, in.readInt());
				}
				case STOP -> handler.onStop(in.readUTF(), in.readInt());
				case SYNC -> {
					int n = in.readInt();
					List<String> prefixes = new ArrayList<>(n);
					for (int i = 0; i < n; i++) {
						prefixes.add(in.readUTF());
					}
					int m = in.readInt();
					List<SoundState> states = new ArrayList<>(m);
					for (int i = 0; i < m; i++) {
						states.add(readState(in));
					}
					handler.onSync(prefixes, states);
				}
				default -> throw new IllegalArgumentException("unknown sound packet type " + type);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
