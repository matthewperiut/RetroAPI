package argo.jdom;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class JsonObject extends JsonRootNode {
	private final Map<JsonStringNode, JsonNode> fields;

	JsonObject(Map map) {
		this.fields = new HashMap<>(map);
	}

	@Override
	public Map getFields() {
		return new HashMap<>(this.fields);
	}

	@Override
	public JsonNodeType getType() {
		return JsonNodeType.OBJECT;
	}

	@Override
	public String getText() {
		throw new IllegalStateException("Attempt to get text on a JsonNode without text.");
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
			JsonObject jsonObject = (JsonObject)object;
			return this.fields.equals(jsonObject.fields);
		} else {
			return false;
		}
	}

	@Override
	public int hashCode() {
		return this.fields.hashCode();
	}

	@Override
	public String toString() {
		return "JsonObject fields:[" + this.fields + "]";
	}
}
