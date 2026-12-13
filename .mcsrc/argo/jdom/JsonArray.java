package argo.jdom;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class JsonArray extends JsonRootNode {
	private final List<JsonNode> elements;

	JsonArray(Iterable iterable) {
		this.elements = asList(iterable);
	}

	@Override
	public JsonNodeType getType() {
		return JsonNodeType.ARRAY;
	}

	@Override
	public List getElements() {
		return new ArrayList<>(this.elements);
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
	public boolean equals(Object object) {
		if (this == object) {
			return true;
		} else if (object != null && this.getClass() == object.getClass()) {
			JsonArray jsonArray = (JsonArray)object;
			return this.elements.equals(jsonArray.elements);
		} else {
			return false;
		}
	}

	@Override
	public int hashCode() {
		return this.elements.hashCode();
	}

	@Override
	public String toString() {
		return "JsonArray elements:[" + this.elements + "]";
	}

	private static List<JsonNode> asList(Iterable<JsonNode> iterable) {
		return new ArrayList<JsonNode>() {
			{
				for (JsonNode jsonNode : iterable) {
					arrayList0.add(jsonNode);
				}
			}
		};
	}
}
