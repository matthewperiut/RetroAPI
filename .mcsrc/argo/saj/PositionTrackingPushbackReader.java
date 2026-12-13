package argo.saj;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class PositionTrackingPushbackReader implements ThingWithPosition {
	private final PushbackReader pushbackReader;
	private int characterCount = 0;
	private int lineCount = 1;
	private boolean lastCharacterWasCariageReturn = false;

	public PositionTrackingPushbackReader(Reader reader) {
		this.pushbackReader = new PushbackReader(reader);
	}

	public void unread(char c) throws IOException {
		this.characterCount--;
		if (this.characterCount < 0) {
			this.characterCount = 0;
		}

		this.pushbackReader.unread(c);
	}

	public void uncount(char[] cs) {
		this.characterCount -= cs.length;
		if (this.characterCount < 0) {
			this.characterCount = 0;
		}
	}

	public int read() throws IOException {
		int i = this.pushbackReader.read();
		this.updateCharacterAndLineCounts(i);
		return i;
	}

	public int read(char[] cs) throws IOException {
		int i = this.pushbackReader.read(cs);

		for (int l : cs) {
			this.updateCharacterAndLineCounts(l);
		}

		return i;
	}

	private void updateCharacterAndLineCounts(int i) {
		if (13 == i) {
			this.characterCount = 0;
			this.lineCount++;
			this.lastCharacterWasCariageReturn = true;
		} else {
			if (10 == i && !this.lastCharacterWasCariageReturn) {
				this.characterCount = 0;
				this.lineCount++;
			} else {
				this.characterCount++;
			}

			this.lastCharacterWasCariageReturn = false;
		}
	}

	@Override
	public int getColumn() {
		return this.characterCount;
	}

	@Override
	public int getRow() {
		return this.lineCount;
	}
}
