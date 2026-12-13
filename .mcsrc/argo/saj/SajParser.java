package argo.saj;

import java.io.IOException;
import java.io.Reader;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class SajParser {
	public void parse(Reader reader, JsonListener jsonListener) throws IOException, InvalidSyntaxException {
		PositionTrackingPushbackReader positionTrackingPushbackReader = new PositionTrackingPushbackReader(reader);
		int i = (char)positionTrackingPushbackReader.read();
		switch (i) {
			case 91:
				positionTrackingPushbackReader.unread((char)i);
				jsonListener.startDocument();
				this.arrayString(positionTrackingPushbackReader, jsonListener);
				break;
			case 123:
				positionTrackingPushbackReader.unread((char)i);
				jsonListener.startDocument();
				this.objectString(positionTrackingPushbackReader, jsonListener);
				break;
			default:
				throw new InvalidSyntaxException("Expected either [ or { but got [" + i + "].", positionTrackingPushbackReader);
		}

		int j = this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		if (j != -1) {
			throw new InvalidSyntaxException("Got unexpected trailing character [" + (char)j + "].", positionTrackingPushbackReader);
		}

		jsonListener.endDocument();
	}

	private void arrayString(PositionTrackingPushbackReader positionTrackingPushbackReader, JsonListener jsonListener) throws IOException, InvalidSyntaxException {
		int i = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		if (i != 91) {
			throw new InvalidSyntaxException("Expected object to start with [ but got [" + i + "].", positionTrackingPushbackReader);
		}

		jsonListener.startArray();
		int j = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		positionTrackingPushbackReader.unread((char)j);
		if (j != 93) {
			this.aJsonValue(positionTrackingPushbackReader, jsonListener);
		}

		int k = 0;

		while (k == 0) {
			int l = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
			switch (l) {
				case 44:
					this.aJsonValue(positionTrackingPushbackReader, jsonListener);
					break;
				case 93:
					k = 1;
					break;
				default:
					throw new InvalidSyntaxException("Expected either , or ] but got [" + l + "].", positionTrackingPushbackReader);
			}
		}

		jsonListener.endArray();
	}

	private void objectString(PositionTrackingPushbackReader positionTrackingPushbackReader, JsonListener jsonListener) throws IOException, InvalidSyntaxException {
		int i = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		if (i != 123) {
			throw new InvalidSyntaxException("Expected object to start with { but got [" + i + "].", positionTrackingPushbackReader);
		}

		jsonListener.startObject();
		int j = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		positionTrackingPushbackReader.unread((char)j);
		if (j != 125) {
			this.aFieldToken(positionTrackingPushbackReader, jsonListener);
		}

		int k = 0;

		while (k == 0) {
			int l = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
			switch (l) {
				case 44:
					this.aFieldToken(positionTrackingPushbackReader, jsonListener);
					break;
				case 125:
					k = 1;
					break;
				default:
					throw new InvalidSyntaxException("Expected either , or } but got [" + l + "].", positionTrackingPushbackReader);
			}
		}

		jsonListener.endObject();
	}

	private void aFieldToken(PositionTrackingPushbackReader positionTrackingPushbackReader, JsonListener jsonListener) throws IOException, InvalidSyntaxException {
		int i = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		if (34 != i) {
			throw new InvalidSyntaxException("Expected object identifier to begin with [\"] but got [" + i + "].", positionTrackingPushbackReader);
		}

		positionTrackingPushbackReader.unread((char)i);
		jsonListener.startField(this.stringToken(positionTrackingPushbackReader));
		int j = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		if (j != 58) {
			throw new InvalidSyntaxException("Expected object identifier to be followed by : but got [" + j + "].", positionTrackingPushbackReader);
		}

		this.aJsonValue(positionTrackingPushbackReader, jsonListener);
		jsonListener.endField();
	}

	private void aJsonValue(PositionTrackingPushbackReader positionTrackingPushbackReader, JsonListener jsonListener) throws IOException, InvalidSyntaxException {
		int i = (char)this.readNextNonWhitespaceChar(positionTrackingPushbackReader);
		switch (i) {
			case 34:
				positionTrackingPushbackReader.unread((char)i);
				jsonListener.stringValue(this.stringToken(positionTrackingPushbackReader));
				break;
			case 45:
			case 48:
			case 49:
			case 50:
			case 51:
			case 52:
			case 53:
			case 54:
			case 55:
			case 56:
			case 57:
				positionTrackingPushbackReader.unread((char)i);
				jsonListener.numberValue(this.numberToken(positionTrackingPushbackReader));
				break;
			case 91:
				positionTrackingPushbackReader.unread((char)i);
				this.arrayString(positionTrackingPushbackReader, jsonListener);
				break;
			case 102:
				char[] ds = new char[4];
				int k = positionTrackingPushbackReader.read(ds);
				if (k != 4 || ds[0] != 'a' || ds[1] != 'l' || ds[2] != 's' || ds[3] != 'e') {
					positionTrackingPushbackReader.uncount(ds);
					throw new InvalidSyntaxException("Expected 'f' to be followed by [[a, l, s, e]], but got [" + Arrays.toString(ds) + "].", positionTrackingPushbackReader);
				}

				jsonListener.falseValue();
				break;
			case 110:
				char[] es = new char[3];
				int l = positionTrackingPushbackReader.read(es);
				if (l != 3 || es[0] != 'u' || es[1] != 'l' || es[2] != 'l') {
					positionTrackingPushbackReader.uncount(es);
					throw new InvalidSyntaxException("Expected 'n' to be followed by [[u, l, l]], but got [" + Arrays.toString(es) + "].", positionTrackingPushbackReader);
				}

				jsonListener.nullValue();
				break;
			case 116:
				char[] cs = new char[3];
				int j = positionTrackingPushbackReader.read(cs);
				if (j != 3 || cs[0] != 'r' || cs[1] != 'u' || cs[2] != 'e') {
					positionTrackingPushbackReader.uncount(cs);
					throw new InvalidSyntaxException("Expected 't' to be followed by [[r, u, e]], but got [" + Arrays.toString(cs) + "].", positionTrackingPushbackReader);
				}

				jsonListener.trueValue();
				break;
			case 123:
				positionTrackingPushbackReader.unread((char)i);
				this.objectString(positionTrackingPushbackReader, jsonListener);
				break;
			default:
				throw new InvalidSyntaxException("Invalid character at start of value [" + i + "].", positionTrackingPushbackReader);
		}
	}

	private String numberToken(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = (char)positionTrackingPushbackReader.read();
		if (45 == i) {
			stringBuilder.append('-');
		} else {
			positionTrackingPushbackReader.unread((char)i);
		}

		stringBuilder.append(this.nonNegativeNumberToken(positionTrackingPushbackReader));
		return stringBuilder.toString();
	}

	private String nonNegativeNumberToken(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = (char)positionTrackingPushbackReader.read();
		if (48 == i) {
			stringBuilder.append('0');
			stringBuilder.append(this.possibleFractionalComponent(positionTrackingPushbackReader));
			stringBuilder.append(this.possibleExponent(positionTrackingPushbackReader));
		} else {
			positionTrackingPushbackReader.unread((char)i);
			stringBuilder.append(this.nonZeroDigitToken(positionTrackingPushbackReader));
			stringBuilder.append(this.digitString(positionTrackingPushbackReader));
			stringBuilder.append(this.possibleFractionalComponent(positionTrackingPushbackReader));
			stringBuilder.append(this.possibleExponent(positionTrackingPushbackReader));
		}

		return stringBuilder.toString();
	}

	private char nonZeroDigitToken(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		int k = (char)positionTrackingPushbackReader.read();
		switch (k) {
			case 49:
			case 50:
			case 51:
			case 52:
			case 53:
			case 54:
			case 55:
			case 56:
			case 57:
				return (char)k;
			default:
				throw new InvalidSyntaxException("Expected a digit 1 - 9 but got [" + k + "].", positionTrackingPushbackReader);
		}
	}

	private char digitToken(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		int k = (char)positionTrackingPushbackReader.read();
		switch (k) {
			case 48:
			case 49:
			case 50:
			case 51:
			case 52:
			case 53:
			case 54:
			case 55:
			case 56:
			case 57:
				return (char)k;
			default:
				throw new InvalidSyntaxException("Expected a digit 1 - 9 but got [" + k + "].", positionTrackingPushbackReader);
		}
	}

	private String digitString(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = 0;

		while (i == 0) {
			int j = (char)positionTrackingPushbackReader.read();
			switch (j) {
				case 48:
				case 49:
				case 50:
				case 51:
				case 52:
				case 53:
				case 54:
				case 55:
				case 56:
				case 57:
					stringBuilder.append((char)j);
					break;
				default:
					i = 1;
					positionTrackingPushbackReader.unread((char)j);
			}
		}

		return stringBuilder.toString();
	}

	private String possibleFractionalComponent(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = (char)positionTrackingPushbackReader.read();
		if (i == 46) {
			stringBuilder.append('.');
			stringBuilder.append(this.digitToken(positionTrackingPushbackReader));
			stringBuilder.append(this.digitString(positionTrackingPushbackReader));
		} else {
			positionTrackingPushbackReader.unread((char)i);
		}

		return stringBuilder.toString();
	}

	private String possibleExponent(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = (char)positionTrackingPushbackReader.read();
		if (i != 46 && i != 69) {
			positionTrackingPushbackReader.unread((char)i);
		} else {
			stringBuilder.append('E');
			stringBuilder.append(this.possibleSign(positionTrackingPushbackReader));
			stringBuilder.append(this.digitToken(positionTrackingPushbackReader));
			stringBuilder.append(this.digitString(positionTrackingPushbackReader));
		}

		return stringBuilder.toString();
	}

	private String possibleSign(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = (char)positionTrackingPushbackReader.read();
		if (i != 43 && i != 45) {
			positionTrackingPushbackReader.unread((char)i);
		} else {
			stringBuilder.append((char)i);
		}

		return stringBuilder.toString();
	}

	private String stringToken(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		StringBuilder stringBuilder = new StringBuilder();
		int i = (char)positionTrackingPushbackReader.read();
		if (34 != i) {
			throw new InvalidSyntaxException("Expected [\"] but got [" + i + "].", positionTrackingPushbackReader);
		}

		int j = 0;

		while (j == 0) {
			int k = (char)positionTrackingPushbackReader.read();
			switch (k) {
				case 34:
					j = 1;
					break;
				case 92:
					int l = this.escapedStringChar(positionTrackingPushbackReader);
					stringBuilder.append((char)l);
					break;
				default:
					stringBuilder.append((char)k);
			}
		}

		return stringBuilder.toString();
	}

	private char escapedStringChar(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		int s = (char)positionTrackingPushbackReader.read();
		int i;
		switch (s) {
			case 34:
				i = 34;
				break;
			case 47:
				i = 47;
				break;
			case 92:
				i = 92;
				break;
			case 98:
				i = 8;
				break;
			case 102:
				i = 12;
				break;
			case 110:
				i = 10;
				break;
			case 114:
				i = 13;
				break;
			case 116:
				i = 9;
				break;
			case 117:
				i = (char)this.hexadecimalNumber(positionTrackingPushbackReader);
				break;
			default:
				throw new InvalidSyntaxException("Unrecognised escape character [" + s + "].", positionTrackingPushbackReader);
		}

		return (char)i;
	}

	private int hexadecimalNumber(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException, InvalidSyntaxException {
		char[] cs = new char[4];
		int i = positionTrackingPushbackReader.read(cs);
		if (i != 4) {
			throw new InvalidSyntaxException(
				"Expected a 4 digit hexidecimal number but got only [" + i + "], namely [" + String.valueOf(cs, 0, i) + "].", positionTrackingPushbackReader
			);
		}

		try {
			return Integer.parseInt(String.valueOf(cs), 16);
		} catch (NumberFormatException numberFormatException) {
			positionTrackingPushbackReader.uncount(cs);
			throw new InvalidSyntaxException(
				"Unable to parse [" + String.valueOf(cs) + "] as a hexidecimal number.", numberFormatException, positionTrackingPushbackReader
			);
		}
	}

	private int readNextNonWhitespaceChar(PositionTrackingPushbackReader positionTrackingPushbackReader) throws IOException {
		int j = 0;

		int i;
		do {
			i = positionTrackingPushbackReader.read();
			switch (i) {
				case 9:
				case 10:
				case 13:
				case 32:
					break;
				default:
					j = 1;
			}
		} while (j == 0);

		return i;
	}
}
