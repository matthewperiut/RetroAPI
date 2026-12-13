package argo.jdom;

import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class JsonConstants extends JsonNode {
	static final JsonConstants NULL = new JsonConstants(JsonNodeType.NULL);
	static final JsonConstants TRUE = new JsonConstants(JsonNodeType.TRUE);
	static final JsonConstants FALSE = new JsonConstants(JsonNodeType.FALSE);
	private final JsonNodeType jsonNodeType;

	private JsonConstants(JsonNodeType jsonNodeType) {
		this.jsonNodeType = jsonNodeType;
	}

	@Override
	public JsonNodeType getType() {
		return this.jsonNodeType;
	}

	@Override
	public String getText() {
		throw new IllegalStateException("Attempt to get text on a JsonNode without text.");
	}

	@Override
	public Map getFields() {
		throw new IllegalStateException("Attempt to get fields on a JsonNode without fields.");
	}

	@Override
	public List getElements() {
		throw new IllegalStateException("Attempt to get elements on a JsonNode without elements.");
	}
}
