package argo.saj;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface JsonListener {
	void startDocument();

	void endDocument();

	void startArray();

	void endArray();

	void startObject();

	void endObject();

	void startField(String string);

	void endField();

	void stringValue(String string);

	void numberValue(String string);

	void trueValue();

	void falseValue();

	void nullValue();
}
