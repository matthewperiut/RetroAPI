package argo.jdom;

import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonStringNode extends JsonNode implements Comparable<JsonStringNode> {
	private final String value;

	JsonStringNode(String string) {
		if (string == null) {
			throw new NullPointerException("Attempt to construct a JsonString with a null value.");
		}

		this.value = string;
	}

	@Override
	public JsonNodeType getType() {
		return JsonNodeType.STRING;
	}

	@Override
	public String getText() {
		return this.value;
	}

	@Override
	public Map getFields() {
		throw new IllegalStateException("Attempt to get fields on a JsonNode without fields.");
	}

	@Override
	public List getElements() {
		throw new IllegalStateException("Attempt to get elements on a JsonNode without elements.");
	}

	@Override
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		} else if (object != null && this.getClass() == object.getClass()) {
			JsonStringNode jsonStringNode = (JsonStringNode)object;
			return this.value.equals(jsonStringNode.value);
		} else {
			return false;
		}
	}

	@Override
	public int hashCode() {
		return this.value.hashCode();
	}

	@Override
	public String toString() {
		return "JsonStringNode value:[" + this.value + "]";
	}

	public int compareTo(JsonStringNode jsonStringNode) {
		return this.value.compareTo(jsonStringNode.value);
	}
}
