package argo.jdom;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class JsonNumberNode extends JsonNode {
	private static final Pattern PATTERN = Pattern.compile("(-?)(0|([1-9]([0-9]*)))(\\.[0-9]+)?((e|E)(\\+|-)?[0-9]+)?");
	private final String value;

	JsonNumberNode(String string) {
		if (string == null) {
			throw new NullPointerException("Attempt to construct a JsonNumber with a null value.");
		}

		if (!PATTERN.matcher(string).matches()) {
			throw new IllegalArgumentException("Attempt to construct a JsonNumber with a String [" + string + "] that does not match the JSON number specification.");
		}

		this.value = string;
	}

	@Override
	public JsonNodeType getType() {
		return JsonNodeType.NUMBER;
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
			JsonNumberNode jsonNumberNode = (JsonNumberNode)object;
			return this.value.equals(jsonNumberNode.value);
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
		return "JsonNumberNode value:[" + this.value + "]";
	}
}
